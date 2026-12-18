import copy
from pathlib import Path
import threading
import time
import unittest
from unittest.mock import patch
import bees_controls as controls

class RestartTests(unittest.TestCase):
    def setUp(self):
        controls.JOBS.clear();self.root=Path('/test-trading');self.calls=[]
        self.state={'process_running':True,'process_kind':'watch','pending':False,'external_runner':False}
    def request(self,root,path,body=None):
        self.calls.append((path,body))
        if path=='status':return copy.deepcopy(self.state)
        if path=='stop':self.state['process_running']=False
        if path=='start':self.state['process_running']=True
        return {'ok':True}
    def finish(self):
        deadline=time.monotonic()+2
        while controls.view(self.root).get('active') and time.monotonic()<deadline:time.sleep(.005)
        self.assertFalse(controls.view(self.root).get('active'))
    def test_stop_confirmation_precedes_one_start_with_same_options(self):
        controls.begin(self.root,{'auto_rewards':False},self.request);self.finish()
        self.assertEqual([p for p,b in self.calls],['status','stop','status','start'])
        self.assertEqual(self.calls[-1][1],{'auto_fees':True,'auto_rewards':False})
        self.assertEqual(controls.view(self.root)['phase'],'requested')
    def test_idle_halted_restart_requests_one_start_without_stop(self):
        self.state['process_running']=False
        controls.begin(self.root,{},self.request);self.finish()
        self.assertNotIn('stop',[p for p,b in self.calls]);self.assertEqual([p for p,b in self.calls].count('start'),1)
    def test_pending_external_manual_job_and_unknown_status_never_start_or_stop(self):
        for change in ({'pending':True},{'external_runner':True},{'process_kind':'fees'},{'process_running':None},{'state_error':'bad'}):
            self.calls=[];state={**self.state,**change}
            def request(root,path,body=None):self.calls.append((path,body));return state
            with self.subTest(change=change),self.assertRaises(controls.ControlError):controls.begin(self.root,{},request)
            self.assertEqual([p for p,b in self.calls],['status'])
    def test_duplicate_request_and_stop_cancellation_never_start(self):
        stopped=threading.Event()
        def request(root,path,body=None):
            self.calls.append((path,body))
            if path=='stop':stopped.set()
            return copy.deepcopy(self.state)
        controls.begin(self.root,{},request);self.assertTrue(stopped.wait(.5))
        with self.assertRaises(controls.ControlError):controls.begin(self.root,{},request)
        controls.cancel(self.root);self.finish()
        self.assertFalse(any(p=='start' for p,b in self.calls));self.assertEqual(controls.view(self.root)['phase'],'cancelled')
    def test_stop_timeout_and_new_pending_fail_without_start(self):
        def stuck(root,path,body=None):
            self.calls.append((path,body));return copy.deepcopy(self.state)
        with patch.object(controls,'WAIT_SECONDS',0):controls.begin(self.root,{},stuck);self.finish()
        self.assertEqual(controls.view(self.root)['phase'],'failed');self.assertFalse(any(p=='start' for p,b in self.calls))
        controls.JOBS.clear();self.calls=[]
        def unsettled(root,path,body=None):
            result=self.request(root,path,body)
            if path=='stop':self.state['pending']=True
            return result
        controls.begin(self.root,{},unsettled);self.finish()
        self.assertFalse(any(p=='start' for p,b in self.calls));self.assertIn('Ungeklärte Order',controls.view(self.root)['message'])
    def test_unconfirmed_start_is_not_repeated(self):
        def failed(root,path,body=None):
            if path=='start':self.calls.append((path,body));raise OSError('untrusted secret')
            return self.request(root,path,body)
        controls.begin(self.root,{},failed);self.finish()
        self.assertEqual([p for p,b in self.calls].count('start'),1)
        self.assertEqual(controls.view(self.root)['phase'],'failed');self.assertNotIn('untrusted',str(controls.view(self.root)))

if __name__=='__main__':unittest.main()
