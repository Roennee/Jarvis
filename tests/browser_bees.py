"""Desktop and Pixel integration smoke test; synthetic data, no trading/accounts."""
import importlib.util
import os
from pathlib import Path
import sys
import tempfile
import threading
from http.server import ThreadingHTTPServer
from playwright.sync_api import sync_playwright

ROOT=Path(__file__).resolve().parents[1];sys.path.insert(0,str(ROOT))
with tempfile.TemporaryDirectory() as directory:
    os.environ['JARVIS_DATA_DIR']=directory
    spec=importlib.util.spec_from_file_location('bees_ui_test',ROOT/'server.py')
    app=importlib.util.module_from_spec(spec);spec.loader.exec_module(app);app.init()
    app.ollama=lambda *a,**k:{'models':[{'name':'qwen3:1.7b'}]}
    calls=[];state={'application':'jev-bees-desktop-v1','connected':True,'demo':False,'process_running':False,
        'process_kind':None,'runtime':{'phase':'stopped'},'credentials':{'kraken_saved':True,'backend':'file'},
        'equity':'889.16','net':'-110.84','cash':'864.99','fees':'31.0261','pending':False,
        'last_analysis':'2026-12-12T13:47:43Z','last_mark':'2026-12-12T13:47:43Z',
        'fee':{'valid':True,'expires':'2026-12-19T00:28:18+01:00'},'days':[{'day':f'2026-12-{i:02d}','equity':str(900-i)} for i in range(1,13)],
        'bees':[{'name':name,'equity':'226.73','net':'-73.27','cash':'224.82','orders':95,'assets':['SPACE','VSN'],'review':'KEEP','strategy':'s123'} for name in ('trend','rebound','adaptive','parrondo')],
        'messages':['Synthetische Testdaten · keine echten Orders.']}
    app.bees_bridge.status=lambda root:state
    def action(root,name,body):
        calls.append((name,body))
        if name=='start':state.update(process_running=True,process_kind='watch')
        if name=='stop':state.update(process_running=False,process_kind=None)
        return {'ok':True}
    app.bees_bridge.action=action
    http=ThreadingHTTPServer(('127.0.0.1',0),app.Handler);url=f'http://127.0.0.1:{http.server_port}'
    app.HOSTS={url.split('//')[1]};app.ORIGINS={url}
    threading.Thread(target=http.serve_forever,daemon=True).start()
    try:
        with sync_playwright() as p:
            options={'executable_path':os.environ['CHROMIUM_PATH']} if os.environ.get('CHROMIUM_PATH') else {}
            browser=p.chromium.launch(headless=True,**options)
            page=browser.new_page(viewport={'width':1440,'height':1050});errors=[]
            page.on('pageerror',lambda error:errors.append(str(error)))
            page.goto(url+'/#invest');page.wait_for_selector('.bees-card')
            assert len(calls)==0,'Opening dashboard must not start service/account/trading'
            assert page.locator('.bees-card').count()==4
            page.screenshot(path='/tmp/bees-jarvis-desktop.png',full_page=True)
            page.locator('#beesStart').click();page.wait_for_function("document.getElementById('beesStop').hidden === false")
            assert calls[-1]==('start',{'auto_fees':True,'auto_rewards':True})
            page.locator('#beesStop').click();page.wait_for_function("document.getElementById('beesStart').hidden === false")
            page.locator('#beesSettings').click()
            page.locator('[name=BEES_LIVE_API_KEY]').fill('example-only')
            page.locator('[name=BEES_LIVE_API_SECRET]').fill('ZXhhbXBsZQ==')
            page.locator('#beesCredentials button[type=submit]').click()
            page.wait_for_function("document.getElementById('toast').textContent==='Aktion angefordert.'")
            assert page.locator('[name=BEES_LIVE_API_KEY]').input_value()==''
            page.set_viewport_size({'width':412,'height':915});page.locator('#beesSettings').click()
            assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
            page.screenshot(path='/tmp/bees-jarvis-pixel.png',full_page=True)
            assert not errors,errors
            browser.close()
    finally:http.shutdown();http.server_close()
print('Desktop + Pixel: rendering, start/stop, transient credentials, no automatic action, no overflow or JS errors passed.')
