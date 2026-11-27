#!/usr/bin/env python3
"""Check the packaged static scope and ensure framework API classes are not bundled."""
import struct
import sys
import zipfile

with zipfile.ZipFile(sys.argv[1]) as archive:
    assert "assets/xposed_init" not in archive.namelist(), "Legacy entry must be absent"
    assert archive.read("META-INF/xposed/scope.list").split() == [b"system"], "System scope only"
    props = dict(line.split("=", 1) for line in archive.read("META-INF/xposed/module.prop").decode().splitlines() if line)
    assert props["staticScope"] == "true", "Static scope must be enabled"
    assert props["minApiVersion"] == props["targetApiVersion"] == "102", "API version mismatch"
    assert archive.read("META-INF/xposed/java_init.list").split() == [b"com.midori.obbisolation.Entry"]
    dex = archive.read("classes.dex")
    def u32(offset):
        return struct.unpack_from("<I", dex, offset)[0]
    def string(index):
        offset = u32(u32(60) + index * 4)
        while dex[offset] & 0x80:
            offset += 1
        offset += 1
        return dex[offset:dex.index(b"\0", offset)].decode()
    def descriptor(index):
        return string(u32(u32(68) + index * 4))
    definitions = {descriptor(u32(u32(100) + i * 32)): descriptor(u32(u32(100) + i * 32 + 8))
                   for i in range(u32(96))}
    assert definitions["Lcom/midori/obbisolation/Entry;"] == "Lio/github/libxposed/api/XposedModule;"
    assert all(name.startswith("Lcom/midori/obbisolation/") for name in definitions), "Bundled framework API class"
print("PASS: fixed system scope, modern entry, compile-only API excluded")
