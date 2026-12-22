"""Generate a deliberately unusable Firebase Android client for debug verification only."""
import json
from pathlib import Path

destination = Path(__file__).resolve().parents[1] / "app/src/debug/google-services.json"
destination.parent.mkdir(parents=True, exist_ok=True)
config = {
    "project_info": {"project_number": "000000000000", "project_id": "demo-scrolla"},
    "client": [{
        "client_info": {
            "mobilesdk_app_id": "1:000000000000:android:0000000000000000",
            "android_client_info": {"package_name": "com.scrolla"},
        },
        "oauth_client": [{"client_id": "offline.invalid", "client_type": 3}],
        "api_key": [{"current_key": "INVALID-NONCREDENTIAL"}],
    }],
}
if destination.exists() and json.loads(destination.read_text()) != config:
    raise SystemExit("Existing debug configuration preserved. Use a clean checkout.")
destination.write_text(json.dumps(config, indent=2))
