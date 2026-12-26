"""Generate local release resources from the matching public Android client JSON. Does not sign or build."""
import json
import sys
from pathlib import Path
from urllib.parse import urlparse
from xml.etree import ElementTree as ET

if len(sys.argv) != 2:
    raise SystemExit("Usage: python3 scripts/configure-modxflix-release-firebase.py /path/to/google-services.json")
try:
    cfg = json.loads(Path(sys.argv[1]).read_text())
    p = cfg["project_info"]
    if p["project_id"] != "cineflix-cs":
        raise ValueError("Wrong project")
    c = next(x for x in cfg["client"] if x["client_info"]["android_client_info"]["package_name"] == "com.modx.flix")
    values = {
        "google_app_id": c["client_info"]["mobilesdk_app_id"],
        "google_api_key": c["api_key"][0]["current_key"],
        "project_id": p["project_id"],
        "firebase_database_url": p["firebase_url"],
        "gcm_defaultSenderId": p["project_number"],
    }
    if not all(isinstance(v,str) and v.strip() for v in values.values()):
        raise ValueError("Missing value")
    url = urlparse(values["firebase_database_url"])
    if url.scheme != "https" or not url.hostname or url.username or url.password:
        raise ValueError("Invalid database URL")
except (OSError, ValueError, KeyError, TypeError, IndexError, StopIteration):
    raise SystemExit("Invalid release client configuration: use com.modx.flix in cineflix-cs with Realtime Database URL.") from None
root = ET.Element("resources")
for name, value in values.items():
    ET.SubElement(root, "string", name=name, translatable="false").text = value
path = Path("app/src/stableRelease/res/values/cineflix_firebase_config.xml")
path.parent.mkdir(parents=True, exist_ok=True)
ET.ElementTree(root).write(path, encoding="utf-8", xml_declaration=True)
print("ModxFlix release client resources generated locally.")
