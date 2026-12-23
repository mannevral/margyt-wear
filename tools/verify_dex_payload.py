#!/usr/bin/env python3
"""Verify the DEX payload contains the Wear entry point and no compile-only stubs."""
import struct
import sys

def uleb(data, pos):
    value = shift = 0
    while True:
        byte = data[pos]
        pos += 1
        value |= (byte & 0x7F) << shift
        if byte < 0x80:
            return value, pos
        shift += 7

def class_descriptors(path):
    data = open(path, "rb").read()
    if not data.startswith(b"dex\n"):
        raise ValueError(f"{path}: not a DEX file")
    u32 = lambda off: struct.unpack_from("<I", data, off)[0]
    string_count, string_off = u32(56), u32(60)
    type_count, type_off = u32(64), u32(68)
    class_count, class_off = u32(96), u32(100)
    strings = []
    for i in range(string_count):
        off = u32(string_off + 4*i)
        _, pos = uleb(data, off)
        end = data.index(0, pos)
        strings.append(data[pos:end].decode("utf-8", "replace"))
    types = [u32(type_off + 4*i) for i in range(type_count)]
    result = []
    for i in range(class_count):
        class_idx = u32(class_off + 32*i)
        descriptor_idx = types[class_idx]
        result.append(strings[descriptor_idx])
    return result

paths = sys.argv[1:]
if not paths:
    raise SystemExit("usage: verify_dex_payload.py classes*.dex ...")
all_classes = []
for path in paths:
    found = class_descriptors(path)
    print(f"{path}: {len(found)} class definitions")
    all_classes.extend(found)
entry = "Ldev/mannevral/margytwear/MainActivity;"
if entry not in all_classes:
    raise SystemExit(f"missing required Wear entry point: {entry}")
stubs = [name for name in all_classes if name.startswith("Lcat/narezany/margytplus/")]
if stubs:
    raise SystemExit("compile-only MargyTPlus stubs leaked into payload: " + ", ".join(stubs[:10]))
print("DEX payload verified: Wear entry point present; no original-class stubs packaged.")
