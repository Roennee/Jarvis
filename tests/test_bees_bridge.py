import json
from pathlib import Path
import tempfile
import threading
import unittest
from unittest.mock import patch
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import bees_bridge as bridge

class BridgeTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.root=Path(self.tmp.name)
        self.path=self.root/'data/live_bees/desktop/session.json';self.path.parent.mkdir(parents=True)
        self.requests=[];requests=self.requests
        class Handler(BaseHTTPRequestHandler):
            def log_message(self,*args):pass
            def do_GET(self):
                requests.append((self.path,self.headers.get('Authorization')))
                body=json.dumps({'application':'jev-bees-desktop-v1','process_running':False}).encode()
                self.send_response(200);self.end_headers();self.wfile.write(body)
            def do_POST(self):
                requests.append((self.path,json.loads(self.rfile.read(int(self.headers['Content-Length'])))))
                self.send_response(200);self.end_headers();self.wfile.write(b'{"ok":true}')
        self.server=ThreadingHTTPServer(('127.0.0.1',0),Handler)
        self.thread=threading.Thread(target=self.server.serve_forever,daemon=True);self.thread.start()
        self.path.write_text(json.dumps({'port':self.server.server_port,'token':'a'*64}));self.path.chmod(0o600)
    def tearDown(self):self.server.shutdown();self.server.server_close();self.thread.join();self.tmp.cleanup()
    def test_status_is_read_only_and_hides_bearer(self):
        with patch.object(bridge.subprocess,'Popen') as process:status=bridge.status(self.root)
        self.assertTrue(status['connected']);process.assert_not_called()
        self.assertNotIn('a'*64,json.dumps(status));self.assertEqual(self.requests,[('/api/status','Bearer '+'a'*64)])
    def test_fixed_actions_and_transient_credentials(self):
        result=bridge.action(self.root,'credentials',{'values':{'GEMINI_API_KEY':'example'},'backend':'keyring'})
        self.assertTrue(result['ok']);self.assertEqual(self.requests[0][0],'/api/credentials')
        self.assertEqual(len(list(self.root.rglob('*.json'))),1)
        for name in ('../AddOrder','service-stop','status','../credentials'):
            with self.assertRaises(bridge.BridgeError):bridge.action(self.root,name,{})
    def test_insecure_or_symlink_session_rejected(self):
        self.path.chmod(0o644);self.assertFalse(bridge.status(self.root)['connected'])
        self.path.chmod(0o600);target=self.path.with_suffix('.saved');self.path.rename(target);self.path.symlink_to(target)
        self.assertFalse(bridge.status(self.root)['connected']);self.assertEqual(self.requests,[])
    def test_invalid_port_and_token(self):
        for port,token in ((True,'a'*64),(0,'a'*64),(65536,'a'*64),(80,'secret')):
            self.path.write_text(json.dumps({'port':port,'token':token}))
            self.assertFalse(bridge.status(self.root)['connected'])
        self.assertFalse(self.requests)
    def test_connect_starts_only_service_once(self):
        self.path.unlink();(self.root/'bees_desktop.py').write_text('# service')
        with patch.object(bridge,'CHILD',None),patch.object(bridge.subprocess,'Popen') as process:
            process.return_value.poll.return_value=None
            self.assertTrue(bridge.action(self.root,'service-start',{})['starting']);bridge.action(self.root,'service-start',{})
            process.assert_called_once();args,kwargs=process.call_args
            self.assertEqual(args[0][-2:],[str(self.root/'bees_desktop.py'),'--no-open'])
            self.assertTrue(kwargs['start_new_session']);self.assertNotIn('shell',kwargs)
    def test_existing_service_is_reused(self):
        with patch.object(bridge.subprocess,'Popen') as process:bridge.action(self.root,'service-start',{})
        process.assert_not_called()
    def test_restart_and_stop_are_explicit_coordinator_actions(self):
        with patch.object(bridge.bees_controls,'begin',return_value={'ok':True}) as begin:
            self.assertTrue(bridge.action(self.root,'restart',{'auto_rewards':True})['ok'])
            begin.assert_called_once_with(self.root,{'auto_rewards':True},bridge.request)
        with patch.object(bridge.bees_controls,'cancel') as cancel:
            bridge.action(self.root,'stop',{})
            cancel.assert_called_once_with(self.root)

    def test_ui_uses_csrf_api_without_secret_storage(self):
        root=Path(__file__).resolve().parents[1]
        js=(root/'bees-dashboard.js').read_text();html=(root/'index.html').read_text()
        for unsafe in ('localStorage','sessionStorage','innerHTML'):self.assertNotIn(unsafe,js)
        self.assertLess(html.index('src="/bees-dashboard.js"'),html.index('src="/app.js"'))
        self.assertIn('/bees-dashboard.css',html)
        self.assertIn('JarvisBees.init({api,toast})',(root/'app.js').read_text())

if __name__=='__main__':unittest.main()
