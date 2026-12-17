import copy
import json
from pathlib import Path
import tempfile
import unittest
import bees_review_status as review

class ReviewStatusTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory();self.addCleanup(self.tmp.cleanup)
        self.root=Path(self.tmp.name);self.folder=self.root/'data/live_bees/strategy_reviews';self.folder.mkdir(parents=True)
        review.CACHE.clear()
    def save(self,name,row):
        path=self.folder/(name*32+'.json');path.write_text(json.dumps(row));return path
    def test_timeout_projection_hides_prompts_provider_text_and_credentials(self):
        self.save('a',{'bee':'trend','time_utc':'2026-12-17T08:00:00+00:00','outcome':'review_failed_current_preserved',
            'failure_stage':'analyst_http','analyst_model_requested':'gemini-3.8-flash','proposal_request':{'key':'NEVER-EXPOSE'},
            'analyst_socket_timeout_seconds':180,'api_attempts':[{'provider':'Strategy analyst','network_error':True,
            'network_error_kind':'timeout','network_error_phase':'connection_or_headers','raw_response':'NEVER-EXPOSE'}]})
        self.root.joinpath('data/live_bees/state.json').write_text(json.dumps({'secret':'NEVER-EXPOSE','strategy_governance':{'bees':{'trend':{
            'status':'review_failed_current_preserved','review_attempts_unix':[90000,100000],
            'delivery_retry':{'not_before_unix':110000}}}}}))
        result=review.summaries(self.root,now=100001);row=result['bees']['trend']
        self.assertEqual(row['message'],'Zeitlimit beim Analysten erreicht')
        self.assertEqual(row['timeout_seconds'],180);self.assertEqual(row['retry_not_before_unix'],110000)
        self.assertEqual(row['reservations_24h'],2);self.assertNotIn('NEVER-EXPOSE',json.dumps(result))
        self.assertTrue(result['saved_reports_only'])
    def test_keep_is_success_and_alternative_is_not_forced_adoption(self):
        row=review.project({'outcome':'KEEP','distinct_change_offered':True,
            'api_attempts':[{'provider':'Strategy analyst','http_status':200},{'provider':'Jev','http_status':200}]})
        self.assertIn('abgeschlossen',row['message']);self.assertTrue(row['alternative_offered'])
        self.assertEqual(row['attempts'][-1]['http'],200)
    def test_latest_saved_time_wins_and_broken_or_symlink_files_are_isolated(self):
        self.save('a',{'bee':'trend','time_utc':'2026-12-16T08:00:00Z','outcome':'KEEP'})
        self.save('b',{'bee':'trend','time_utc':'2026-12-17T08:00:00Z','outcome':'review_failed_current_preserved','failure_stage':'missing_model_keys'})
        self.folder.joinpath('c'*32+'.json').write_text('not-json')
        self.folder.joinpath('d'*32+'.json').symlink_to(self.folder/('a'*32+'.json'))
        result=review.summaries(self.root,now=100000)
        self.assertEqual(result['bees']['trend']['message'],'Modellzugang fehlt');self.assertEqual(result['unreadable'],3)
    def test_small_cache_expires_and_does_not_mask_new_report_forever(self):
        self.save('a',{'bee':'adaptive','time_utc':'2026-12-16T08:00:00Z','outcome':'KEEP'})
        first=review.summaries(self.root,now=100000)
        self.save('b',{'bee':'adaptive','time_utc':'2026-12-17T08:00:00Z','outcome':'review_failed_current_preserved'})
        self.assertEqual(review.summaries(self.root,now=100005),first)
        self.assertNotEqual(review.summaries(self.root,now=100016),first)
    def test_untrusted_labels_are_not_ui_text(self):
        row=review.project({'failure_stage':'secret-or-script','analyst_model_requested':'<script>secret</script>',
            'validation_diagnostic':{'code':'secret-or-script'},'api_attempts':[{'provider':'secret-or-script','http_status':True}]})
        self.assertNotIn('secret',json.dumps(row));self.assertNotIn('script',json.dumps(row))

if __name__=='__main__':unittest.main()
