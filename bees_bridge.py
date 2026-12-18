"""Explicit UI bridge to the authenticated, loopback-only Bees desktop service.

No imports from the trading project, account calls, AI tools, or persisted keys.
"""
import json
import bees_controls
import bees_review_status
import os
from pathlib import Path
import re
import stat
import subprocess
import sys
import threading
import urllib.error
import urllib.request

ACTIONS=frozenset(('start','stop','fees','check','rewards','credentials','service-start','restart'))
LOCK=threading.Lock()
CHILD=None

class BridgeError(ValueError):pass

class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self,req,fp,code,msg,headers,newurl):
        raise BridgeError('Weiterleitung des Bees-Dienstes abgelehnt.')

def session(root):
    path=Path(root)/'data/live_bees/desktop/session.json'
    fd=os.open(path,os.O_RDONLY|os.O_NOFOLLOW|os.O_NONBLOCK)
    with os.fdopen(fd) as handle:
        info=os.fstat(handle.fileno())
        if not stat.S_ISREG(info.st_mode) or info.st_uid!=os.getuid() or info.st_mode&0o077 or info.st_size>16384:
            raise BridgeError('Lokale Bees-Sitzung ist nicht geschützt.')
        data=json.load(handle)
    if not isinstance(data,dict):raise BridgeError('Lokale Bees-Sitzung ist ungültig.')
    port,token=data.get('port'),data.get('token')
    if type(port) is not int or not 1<=port<=65535 or not isinstance(token,str) or not re.fullmatch('[0-9a-f]{64}',token):
        raise BridgeError('Lokale Bees-Sitzung ist ungültig.')
    return port,token

def request(root,path,body=None):
    port,token=session(root)
    payload=None if body is None else json.dumps(body).encode()
    if payload is not None and len(payload)>16384:raise BridgeError('Zu viele Zugangsdaten.')
    headers={'Authorization':'Bearer '+token,'Content-Type':'application/json'}
    req=urllib.request.Request(f'http://127.0.0.1:{port}/api/'+path,data=payload,headers=headers)
    # No environment proxy or redirects may receive the loopback bearer/credentials.
    opener=urllib.request.build_opener(urllib.request.ProxyHandler({}),NoRedirect())
    try:
        with opener.open(req,timeout=4 if body is None else 120) as response:
            raw=response.read(262145)
            if len(raw)>262144:raise BridgeError('Bees-Antwort zu gross.')
            data=json.loads(raw)
    except urllib.error.HTTPError as error:
        try:message=json.loads(error.read(16384)).get('error')
        except (ValueError,AttributeError):message=None
        raise BridgeError(message if isinstance(message,str) else 'Bees-Aktion abgelehnt.') from None
    if not isinstance(data,dict):raise BridgeError('Ungültige Bees-Antwort.')
    if path=='status' and data.get('application')!='jev-bees-desktop-v1':raise BridgeError('Falscher lokaler Dienst.')
    return data

def status(root):
    try:return {**request(root,'status'),'connected':True,'review_details':bees_review_status.summaries(root),'control':bees_controls.view(root)}
    except (OSError,ValueError,TypeError):
        return {'connected':False,'message':'Bees-Dienst ist nicht verbunden. Gespeicherte Werte bleiben unten sichtbar.'}

def action(root,name,body):
    global CHILD
    if name not in ACTIONS:raise BridgeError('Unbekannte Bees-Aktion.')
    if not isinstance(body,dict):raise BridgeError('JSON-Objekt erforderlich.')
    if name=='restart':
        try:return bees_controls.begin(root,body,request)
        except bees_controls.ControlError as error:raise BridgeError(str(error)) from None
        except (OSError,TypeError):raise BridgeError('Neustart nicht angefordert. Laufstatus prüfen.') from None
    with bees_controls.LOCK:
        if name=='stop':bees_controls.cancel(root)
        elif bees_controls.busy(root):raise BridgeError('Neustart läuft bereits. Mit Stopp kann er abgebrochen werden.')
        result=_action(root,name,body)
        if name=='start':bees_controls.clear(root)
        return result

def _action(root,name,body):
    global CHILD
    if name!='service-start':
        try:return request(root,name,body)
        except (OSError,TypeError):raise BridgeError('Bees-Dienst nicht erreichbar. Status neu laden.') from None
    with LOCK:
        if status(root)['connected']:return {'ok':True}
        if CHILD is not None and CHILD.poll() is None:return {'ok':True,'starting':True}
        root=Path(root).resolve();script=root/'bees_desktop.py';python=root/'.venv/bin/python'
        if not script.is_file():raise BridgeError('Trading-Projekt zuerst aktualisieren; bees_desktop.py fehlt.')
        CHILD=subprocess.Popen([str(python) if python.is_file() else sys.executable,str(script),'--no-open'],
            cwd=root,stdin=subprocess.DEVNULL,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,start_new_session=True)
        return {'ok':True,'starting':True}
