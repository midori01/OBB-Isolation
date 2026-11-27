#!/usr/bin/env python3
"""Fetch and verify the compile-only libxposed API; never package it in the APK."""
import hashlib
import io
import urllib.request
import zipfile
from pathlib import Path

root = Path(__file__).resolve().parent.parent
cache = root / "build" / "dependencies"
cache.mkdir(parents=True, exist_ok=True)
url = "https://repo.maven.apache.org/maven2/io/github/libxposed/api/102.0.0/api-102.0.0.aar"
expected = "423484a6e1807e7a423c4b88fcd8176d104318259d91791877fed88fe91479d0"
aar = cache / "libxposed-api-102.0.0.aar"
data = aar.read_bytes() if aar.exists() else urllib.request.urlopen(url, timeout=60).read()
if hashlib.sha256(data).hexdigest() != expected:
    raise SystemExit("libxposed API checksum mismatch")
aar.write_bytes(data)
with zipfile.ZipFile(io.BytesIO(data)) as archive:
    (cache / "libxposed-api-102.0.0.jar").write_bytes(archive.read("classes.jar"))
