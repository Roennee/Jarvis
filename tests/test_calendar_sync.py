import importlib.util
import json
from pathlib import Path
import sys
import types
import unittest
from unittest.mock import patch
spec=importlib.util.spec_from_file_location('calendar_adapter_test',Path(__file__).resolve().parents[1]/'calendar_sync.py')
adapter=importlib.util.module_from_spec(spec);spec.loader.exec_module(adapter)

class CalendarAdapterTests(unittest.TestCase):
    def test_timezone(self):
        self.assertEqual(adapter.timestamp('2026-11-14T14:00'),'2026-11-14T13:00:00+00:00')
        self.assertEqual(adapter.timestamp('2026-11-14T14:00','UTC'),'2026-11-14T14:00:00+00:00')

    def test_google_read_only_pages(self):
        calls=[]
        class API:
            def events(self):return self
            def list(self,**kw):calls.append(kw);return self
            def execute(self):
                if len(calls)==1:return {'items':[{'id':'one','summary':'Test','start':{'dateTime':'2026-11-14T14:00:00+01:00'},'end':{'dateTime':'2026-11-14T15:00:00+01:00'}}],'nextPageToken':'page2'}
                return {'items':[{'id':'cancelled','status':'cancelled'}]}
        discovery=types.ModuleType('googleapiclient.discovery');discovery.build=lambda *a,**kw:API()
        package=types.ModuleType('googleapiclient');package.discovery=discovery
        with patch.dict(sys.modules,{'googleapiclient':package,'googleapiclient.discovery':discovery}),patch.object(adapter,'google_credentials',return_value=object()):
            source,events=adapter.fetch_events('google')
        self.assertEqual(source,'Google live');self.assertEqual(len(events),1)
        self.assertEqual(calls[1]['pageToken'],'page2');self.assertTrue(events[0][2].startswith('2026-11-14T13:00'))

    def test_microsoft_read_only_and_safe_pagination(self):
        class Response:
            def __enter__(self):return self
            def __exit__(self,*a):pass
            def read(self):return json.dumps({'value':[{'id':'event','subject':'Business','start':{'dateTime':'2026-11-14T13:00:00'},'end':{'dateTime':'2026-11-14T14:00:00'}}]}).encode()
        with patch.object(adapter,'microsoft_token',return_value='test-token'),patch.object(adapter.urllib.request,'urlopen',return_value=Response()) as request:
            source,events=adapter.fetch_events('microsoft')
            self.assertEqual(request.call_count,1)
        self.assertEqual(source,'Outlook live');self.assertEqual(len(events),1);self.assertTrue(events[0][2].endswith('+00:00'))
        class BadResponse(Response):
            def read(self):return json.dumps({'value':[],'@odata.nextLink':'https://evil.example/steal-token'}).encode()
        with patch.object(adapter,'microsoft_token',return_value='test-token'),patch.object(adapter.urllib.request,'urlopen',return_value=BadResponse()) as request:
            with self.assertRaises(ValueError):adapter.fetch_events('microsoft')
            self.assertEqual(request.call_count,1)

    def test_microsoft_creation_has_stable_transaction_id_and_utc_time(self):
        event={'title':'Work','start':'2027-01-15T14:00:00+01:00','end':'2027-01-15T15:00:00+01:00'}
        class Response:
            def __enter__(self):return self
            def __exit__(self,*a):pass
            def read(self):return json.dumps({'id':'created-ms'}).encode()
        with patch.object(adapter,'microsoft_token',return_value='synthetic-token') as token,patch.object(adapter.urllib.request,'urlopen',return_value=Response()) as post:
            result=adapter.create_event('microsoft',event,'a'*32)
            request=post.call_args.args[0];body=json.loads(request.data)
            self.assertEqual(request.method,'POST');self.assertEqual(body['transactionId'],'a'*32)
            self.assertEqual(body['start'],{'dateTime':'2027-01-15T13:00:00','timeZone':'UTC'})
            self.assertNotIn('attendees',body);token.assert_called_once_with(write=True)
            self.assertEqual(result['external_id'],'created-ms')

    def test_google_creation_and_conflict_recovery_use_same_event_id(self):
        event={'title':'Training','start':'2027-01-15T14:00:00+01:00','end':'2027-01-15T15:00:00+01:00'}
        class HttpError(Exception):
            resp=types.SimpleNamespace(status=409)
        class API:
            def __init__(self,conflict):self.conflict=conflict;self.calls=[]
            def events(self):return self
            def insert(self,**kw):self.calls.append(('insert',kw));return self
            def get(self,**kw):self.calls.append(('get',kw));return self
            def execute(self):
                if self.conflict and self.calls[-1][0]=='insert':raise HttpError()
                return {'id':'b'*32}
        for conflict in (False,True):
            api=API(conflict)
            discovery=types.ModuleType('googleapiclient.discovery');discovery.build=lambda *a,**k:api
            errors=types.ModuleType('googleapiclient.errors');errors.HttpError=HttpError
            with patch.dict(sys.modules,{'googleapiclient':types.ModuleType('googleapiclient'),'googleapiclient.discovery':discovery,'googleapiclient.errors':errors}),patch.object(adapter,'google_credentials',return_value=object()) as credentials:
                result=adapter.create_event('google',event,'b'*32)
            self.assertEqual(api.calls[0][1]['calendarId'],'primary');self.assertEqual(api.calls[0][1]['body']['id'],'b'*32)
            self.assertEqual(result['external_id'],'b'*32);credentials.assert_called_once_with(write=True)
            if conflict:self.assertEqual(api.calls[1],('get',{'calendarId':'primary','eventId':'b'*32}))
