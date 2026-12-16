import json
import unittest
from unittest.mock import Mock, patch

import server


class PhoneInterpretTest(unittest.TestCase):
    def test_only_apps_present_in_phone_catalog_can_be_opened(self):
        handler = Mock()
        request = {"text": "Mach mir d'Spotify uf", "apps": ["Spotify"]}
        with patch.object(server, "settings", return_value={"model": "local", "ai_mode":"local"}), patch.object(server, "ollama") as ollama:
            for model_app, expected in (("Spotify", "open"), ("Banking", "answer")):
                with self.subTest(model_app=model_app):
                    ollama.return_value = {"message": {"content": json.dumps(
                        {"action": "open", "app": model_app, "text": ""})}}
                    server.Handler.phone_interpret(handler, request)
                    self.assertEqual(handler.send.call_args.args[0]["action"], expected)
                    self.assertEqual(ollama.call_args.args[1]["model"], "local")
