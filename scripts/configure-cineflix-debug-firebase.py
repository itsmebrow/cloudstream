"""Generate public Firebase Android client resources for the debug variant only."""
import json
import os
from pathlib import Path
from urllib.parse import urlparse
from xml.etree import ElementTree as ET

raw = os.environ.get("CINEFLIX_DEBUG_FIREBASE_JSON", "")
if not raw.strip():
    print("Firebase debug configuration absent; local profile fallback remains available.")
    raise SystemExit(0)
try:
    config = json.loads(raw)
    project = config["project_info"]
    if project["project_id"] != "cineflix-cs":
        raise ValueError("Wrong Firebase project")
    client = next(
        item for item in config["client"]
        if item["client_info"]["android_client_info"]["package_name"] == "com.modx.flix.debug"
    )
    values = {
        "google_app_id": client["client_info"]["mobilesdk_app_id"],
        "google_api_key": client["api_key"][0]["current_key"],
        "project_id": project["project_id"],
        "firebase_database_url": project["firebase_url"],
        "gcm_defaultSenderId": project["project_number"],
    }
    if not all(isinstance(v, str) and v.strip() for v in values.values()):
        raise ValueError("Missing client values")
    url = urlparse(values["firebase_database_url"])
    if url.scheme != "https" or not url.hostname or url.username or url.password:
        raise ValueError("Invalid database URL")
except (ValueError, KeyError, TypeError, IndexError, StopIteration):
    raise SystemExit("Invalid Firebase Android debug configuration or package mismatch.") from None

resources = ET.Element("resources")
for name, value in values.items():
    node = ET.SubElement(resources, "string", name=name, translatable="false")
    node.text = value
path = Path("app/src/stableDebug/res/values/cineflix_firebase_config.xml")
path.parent.mkdir(parents=True, exist_ok=True)
ET.ElementTree(resources).write(path, encoding="utf-8", xml_declaration=True)
print("Firebase debug client configuration generated.")
