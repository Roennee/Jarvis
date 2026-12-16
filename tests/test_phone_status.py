import unittest
from unittest.mock import patch
import server

class PhoneStatusTest(unittest.TestCase):
    def test_heartbeat_distinguishes_configured_active_and_last_without_network(self):
        cfg={'ai_mode':'cloud','cloud_model':'example/free','model':'qwen3:1.7b','speech_profile':'base','cloud_voice':True}
        with patch.object(server,'settings',return_value=cfg),patch.object(server,'stt_ready',return_value=False),patch.object(server,'speech_ready',return_value=False),patch.object(server,'ollama',side_effect=AssertionError('No network on heartbeat')),patch.dict(server.ACTIVE_INFERENCE,{},clear=True),patch.dict(server.LAST_INFERENCE,{'provider':'local','model':'old','time':'yesterday'},clear=True):
            status=server.phone_status()
            self.assertEqual(status['configured']['model'],'example/free')
            self.assertEqual(status['active'],{})
            self.assertEqual(status['last']['model'],'old')
            self.assertFalse(status['speech']['ready'])
            self.assertEqual(status['csrf'],server.CSRF)
            self.assertNotIn('settings',status)

    def test_failed_generation_clears_active_and_preserves_last_success(self):
        with patch.object(server,'settings',return_value={'ai_mode':'local','model':'test'}),patch.object(server,'ollama',side_effect=OSError('offline')),patch.dict(server.ACTIVE_INFERENCE,{},clear=True),patch.dict(server.LAST_INFERENCE,{'model':'previous'},clear=True):
            with self.assertRaises(OSError):server.generate('/api/chat',{'model':'test'})
            self.assertEqual(server.ACTIVE_INFERENCE,{})
            self.assertEqual(server.LAST_INFERENCE['model'],'previous')
