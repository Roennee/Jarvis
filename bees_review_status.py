"""Allowlisted saved review summaries. No trading imports, credentials or network."""
from datetime import datetime
import json
import math
import os
from pathlib import Path
import re
import stat
import threading
import time

BEES=('trend','rebound','adaptive')
STAGES={
 'missing_model_keys':'Modellzugang fehlt', 'model_keys':'Modellzugang nicht lesbar',
 'analyst_request':'Analysten-Anfrage konnte nicht erstellt werden',
 'analyst_http':'Analyst nicht erreichbar', 'analyst_validation':'Analysten-Ausgabe ungültig',
 'analyst_launch':'Analyst konnte nicht gestartet werden',
 'analyst_deadline':'Prüfauftrag hat seine Gültigkeitsdauer überschritten',
 'analyst_job_discarded':'Veralteter oder ungültiger Prüfauftrag verworfen',
 'jev_request':'Jev-Anfrage konnte nicht erstellt werden', 'jev_http':'Jev nicht erreichbar',
 'jev_validation':'Jev-Ausgabe ungültig'}
VALIDATIONS={'proposal_step_exceeds_bounds','proposal_target_outside_bounds','output_validation_failed',
 'invalid_json','unknown_strategy_setting','unsupported_horizon','invalid_guidance',
 'invalid_proposal','invalid_rollback','invalid_jev_choice'}
CACHE={};LOCK=threading.Lock()

def number(value):
    return type(value) in (int,float) and math.isfinite(value) and 0<=value<=253402300799

def read(path,limit=1_000_000):
    if path.parent.is_symlink():raise ValueError('symlink')
    fd=os.open(path,os.O_RDONLY|os.O_NOFOLLOW|os.O_NONBLOCK)
    with os.fdopen(fd) as handle:
        info=os.fstat(handle.fileno())
        if not stat.S_ISREG(info.st_mode) or info.st_size>limit:raise ValueError('file')
        value=json.load(handle)
    if not isinstance(value,dict):raise ValueError('object')
    return value

def safe_time(value):
    if not isinstance(value,str) or len(value)>40:return None
    try:
        stamp=datetime.fromisoformat(value.replace('Z','+00:00'))
        if stamp.tzinfo is None or not number(stamp.timestamp()):return None
        return stamp.isoformat()
    except (ValueError,OverflowError):return None

def project(row):
    stage=row.get('failure_stage');outcome=row.get('outcome')
    summary={'time':safe_time(row.get('time_utc')),'stage':stage if stage in STAGES else None}
    if outcome=='review_failed_current_preserved':
        summary['message']=STAGES.get(stage,'Prüfung fehlgeschlagen; Details nicht im alten Bericht gespeichert')
    elif outcome in ('KEEP','NO_CHANGE_PROPOSED'):summary['message']='Prüfung abgeschlossen · Strategie beibehalten'
    elif outcome in ('ADOPT_PROPOSAL','RESTORE_PREVIOUS'):summary['message']='Prüfung abgeschlossen · Strategie geändert'
    elif outcome in ('started','analyst_pending'):summary['message']='Prüfung wurde gestartet'
    else:summary['message']='Gespeicherter Prüfbericht'
    model=row.get('analyst_model_requested')
    if isinstance(model,str) and re.fullmatch('[A-Za-z0-9][A-Za-z0-9._-]{0,119}',model):summary['model']=model
    attempts=row.get('api_attempts',[])
    safe=[]
    for attempt in attempts[-6:] if isinstance(attempts,list) else []:
        if not isinstance(attempt,dict) or attempt.get('provider') not in ('Strategy analyst','Jev'):continue
        item={'provider':attempt['provider']};code=attempt.get('http_status')
        if type(code) is int and 100<=code<=599:item['http']=code
        if attempt.get('network_error') is True:item['network_error']=True
        if attempt.get('network_error_kind') in ('timeout','dns','tls','tls_certificate','connection_refused','connection_reset','other'):
            item['network_kind']=attempt['network_error_kind']
        if attempt.get('provider_message_hint')=='model_overloaded':item['overloaded']=True
        safe.append(item)
    summary['attempts']=safe
    if safe and outcome=='review_failed_current_preserved':
        last=safe[-1]
        if last.get('network_kind')=='timeout':summary['message']='Zeitlimit beim Analysten erreicht' if stage=='analyst_http' else 'Zeitlimit bei Jev erreicht'
        elif last.get('overloaded'):summary['message']='Modellanbieter überlastet'
        elif last.get('http'):summary['message']+=' · HTTP '+str(last['http'])
    detail=row.get('validation_diagnostic')
    if isinstance(detail,dict) and detail.get('code') in VALIDATIONS:summary['validation']=detail['code']
    if type(row.get('distinct_change_offered')) is bool:summary['alternative_offered']=row['distinct_change_offered']
    selection=row.get('analyst_selection',{})
    if isinstance(selection,dict) and selection.get('reason') in ('previously_validated_after_transient_failure','no_verified_alternative','fallback_disabled','history_unavailable'):
        summary['analyst_selection']=selection['reason']
    timeout=row.get('analyst_socket_timeout_seconds')
    if type(timeout) is int and 1<=timeout<=180:summary['timeout_seconds']=timeout
    return summary

def summaries(root,now=None):
    now=time.time() if now is None else now;root=Path(root);key=str(root)
    with LOCK:
        cached=CACHE.get(key)
        if cached and 0<=now-cached[0]<15:return cached[1]
        latest={};unreadable=0
        try:
            folder=root/'data/live_bees/strategy_reviews'
            if folder.is_symlink():raise ValueError('symlink')
            files=[p for p in folder.glob('*.json') if re.fullmatch('[a-f0-9]{32}\\.json',p.name)]
            candidates=sorted(files,key=lambda p:p.lstat().st_mtime_ns,reverse=True)[:64]
            for path in candidates:
                try:
                    row=read(path);name=row.get('bee');stamp=safe_time(row.get('time_utc'))
                    if name not in BEES or not stamp:continue
                    rank=datetime.fromisoformat(stamp).timestamp()
                    if name not in latest or rank>latest[name][0]:latest[name]=(rank,project(row))
                except (ValueError,OSError,TypeError,OverflowError):unreadable+=1
        except (ValueError,OSError,TypeError):unreadable+=1
        values={name:item[1] for name,item in latest.items()}
        try:
            state=read(root/'data/live_bees/state.json',2_000_000)
            for name,node in state.get('strategy_governance',{}).get('bees',{}).items():
                if name not in BEES or not isinstance(node,dict):continue
                row=values.setdefault(name,{'message':'Noch kein lesbarer Prüfbericht'})
                retry=node.get('delivery_retry',{});when=retry.get('not_before_unix') if isinstance(retry,dict) else None
                if number(when):row['retry_not_before_unix']=when
                attempts=node.get('review_attempts_unix',[])
                if isinstance(attempts,list):row['reservations_24h']=sum(number(t) and now-86400<t<=now for t in attempts)
                row['saved_status']=node.get('status') if node.get('status') in ('KEEP','NO_CHANGE_PROPOSED','ADOPT_PROPOSAL','RESTORE_PREVIOUS','review_failed_current_preserved','analyst_pending') else None
        except (ValueError,OSError,TypeError,AttributeError):unreadable+=1
        result={'bees':values,'unreadable':unreadable,'saved_reports_only':True}
        CACHE[key]=(now,result)
        if len(CACHE)>8:CACHE.pop(next(iter(CACHE)))
        return result
