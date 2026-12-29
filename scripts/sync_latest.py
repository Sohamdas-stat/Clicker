"""Validate the stable release before updating either downloads tree."""
from pathlib import Path
import hashlib
import re
import subprocess
import sys
import tempfile
import zipfile

def gh(*args):
    return subprocess.check_output(["gh", *args], text=True).strip()

tag = gh("release", "view", "--json", "tagName", "--jq", ".tagName")
if not re.fullmatch(r"v[0-9]+\.[0-9]+\.[0-9]+", tag):
    sys.exit("Expected a stable vMAJOR.MINOR.PATCH release")
version = tag[1:]
files = {"android": f"Clicker-{version}.apk", "ios": f"Clicker-{version}-unsigned.ipa"}
payload = {"web/Install latest Clicker.url": b"[InternetShortcut]\r\nURL=https://sohamdas-stat.github.io/clicker-pwa/install.html\r\n"}
with tempfile.TemporaryDirectory() as tmp:
    gh("release", "download", tag, "--dir", tmp, "-p", "SHA256SUMS.txt",
       "-p", files["android"], "-p", files["ios"])
    sums = (Path(tmp)/"SHA256SUMS.txt").read_text().splitlines()
    for platform, name in files.items():
        path = Path(tmp)/name
        data = path.read_bytes()
        rel = platform + "/" + name
        if hashlib.sha256(data).hexdigest()+"  "+rel not in sums:
            sys.exit("Checksum mismatch for " + name)
        with zipfile.ZipFile(path) as package:
            expected = "AndroidManifest.xml" if platform == "android" else "Payload/Clicker.app/Info.plist"
            if expected not in package.namelist():
                sys.exit("Unexpected package " + name)
        payload[rel] = data

for root in map(Path, sys.argv[1:]):
    for rel, data in payload.items():
        dest = root/rel
        if root.is_symlink() or dest.parent.is_symlink() or dest.is_symlink():
            sys.exit("Unexpected symlink: " + str(dest))
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_bytes(data)
    for platform, pattern in [("android","Clicker-*.apk"),("ios","Clicker-*.ipa")]:
        for old in (root/platform).glob(pattern):
            if old.name != files[platform]:
                old.unlink()
    print(root, tag)
