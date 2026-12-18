"""One explicit remote restart: stop owned watcher, wait, start once.

Uses only authenticated local desktop API through an injected request function.
No account client, order retry, ledger mutation, or persistent credentials.
"""
import threading
import time

LOCK=threading.RLock()
JOBS={}
WAIT_SECONDS=45
POLL_SECONDS=.25

class ControlError(ValueError):pass

def view(root):
    with LOCK:
        job=JOBS.get(str(root))
        return {key:job[key] for key in ('active','phase','message')} if job else {'active':False}

def guard_start(status):
    if any(type(status.get(k)) is not bool for k in ('process_running','pending','external_runner')):raise ControlError('Laufstatus nicht eindeutig bestätigt; kein neuer Start.')
    if status.get('external_runner'):raise ControlError('Bisheriger Terminal-Lauf aktiv. Neustart kann nur den eigenen Watcher bedienen.')
    if status.get('pending'):raise ControlError('Ungeklärte Order: zuerst abgleichen. Neustart sendet diese Order nicht erneut.')
    if status.get('state_error'):raise ControlError('LIVE-Status nicht lesbar; kein Neustart.')
    if status.get('process_running') and status.get('process_kind')!='watch':raise ControlError('Eine Kontoprüfung läuft noch. Zuerst ihren Abschluss abwarten.')

def begin(root,body,request):
    key=str(root)
    options={k:body.get(k,True) for k in ('auto_fees','auto_rewards')}
    if any(type(v) is not bool for v in options.values()):raise ControlError('Ungültige Neustartoptionen.')
    with LOCK:
        if JOBS.get(key,{}).get('active'):raise ControlError('Neustart läuft bereits.')
        current=request(root,'status');guard_start(current)
        job={'active':True,'phase':'stopping','message':'Neustart: bisherigen Watcher stoppen …','cancel':threading.Event()}
        JOBS[key]=job
        try:
            if current.get('process_running'):request(root,'stop',{})
        except Exception:
            job.update(active=False,phase='failed',message='Stopp nicht bestätigt. Kein neuer Start angefordert.')
            raise ControlError(job['message']) from None
        def worker():
            deadline=time.monotonic()+WAIT_SECONDS
            try:
                while True:
                    with LOCK:
                        if job['cancel'].is_set():return
                    status=request(root,'status')
                    guard_start(status)
                    if not status.get('process_running'):break
                    if time.monotonic()>=deadline:raise ControlError('Watcherstopp nicht innerhalb von 45 Sekunden bestätigt. Kein neuer Start; Ablauf prüfen.')
                    if job['cancel'].wait(POLL_SECONDS):return
                with LOCK:
                    if job['cancel'].is_set():return
                    guard_start(status)
                    job.update(phase='starting',message='Neustart: neuen Watcher einmalig starten …')
                    request(root,'start',options)
                    job.update(phase='requested',message='Neuer Start angefordert. Laufstatus und Kontoprüfung beachten.')
            except ControlError as error:job.update(phase='failed',message=str(error))
            except Exception:job.update(phase='failed',message='Neustart nicht vollständig bestätigt. Laufstatus unbekannt; keine Wiederholung.')
            finally:
                with LOCK:job['active']=False
        threading.Thread(target=worker,daemon=True,name='jarvis-bees-restart').start()
        return {'ok':True,'restart_requested':True}

def cancel(root):
    with LOCK:
        job=JOBS.get(str(root))
        if job and job.get('active'):
            job['cancel'].set();job.update(phase='cancelled',message='Neustart abgebrochen. Stopp angefordert.')

def busy(root):return view(root).get('active',False)

def clear(root):
    with LOCK:JOBS.pop(str(root),None)
