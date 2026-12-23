#!/usr/bin/env python3
"""Check that every original MargyTPlus type/method referenced by the Wear DEX exists in the base APK."""
import argparse
import re
import struct
import zipfile

def parse_dex(data, label):
    if not data.startswith(b"dex\n"):
        raise ValueError(f"{label}: not a DEX file")
    u16 = lambda off: struct.unpack_from("<H", data, off)[0]
    u32 = lambda off: struct.unpack_from("<I", data, off)[0]

    def read_uleb(pos):
        value = shift = 0
        while True:
            byte = data[pos]
            pos += 1
            value |= (byte & 0x7F) << shift
            if byte < 0x80:
                return value, pos
            shift += 7

    string_count, string_off = u32(56), u32(60)
    type_count, type_off = u32(64), u32(68)
    proto_count, proto_off = u32(72), u32(76)
    method_count, method_off = u32(88), u32(92)
    class_count, class_off = u32(96), u32(100)

    strings = []
    for i in range(string_count):
        off = u32(string_off + 4*i)
        _, pos = read_uleb(off)
        end = data.index(0, pos)
        strings.append(data[pos:end].decode("utf-8", "replace"))

    types = [strings[u32(type_off + 4*i)] for i in range(type_count)]
    protos = []
    for i in range(proto_count):
        base = proto_off + 12*i
        return_type = types[u32(base + 4)]
        params_off = u32(base + 8)
        params = ()
        if params_off:
            count = u32(params_off)
            params = tuple(types[u16(params_off + 4 + 2*j)] for j in range(count))
        protos.append((return_type, params))

    methods = set()
    for i in range(method_count):
        base = method_off + 8*i
        owner = types[u16(base)]
        return_type, params = protos[u16(base + 2)]
        name = strings[u32(base + 4)]
        methods.add((owner, name, return_type, params))

    classes = set()
    for i in range(class_count):
        classes.add(types[u32(class_off + 32*i)])
    return classes, methods, set(types)

def main(base_apk, payload_zip):
    with zipfile.ZipFile(base_apk) as base:
        base_dex = sorted(n for n in base.namelist() if re.fullmatch(r"classes(?:[0-9]+)?\.dex", n))
        base_classes, base_methods = set(), set()
        for name in base_dex:
            classes, methods, _ = parse_dex(base.read(name), name)
            base_classes |= classes
            base_methods |= methods

    with zipfile.ZipFile(payload_zip) as payload:
        payload_dex = sorted(n for n in payload.namelist() if re.fullmatch(r"classes(?:[0-9]+)?\.dex", n))
        payload_classes, payload_methods, payload_types = set(), set(), set()
        for name in payload_dex:
            classes, methods, types = parse_dex(payload.read(name), name)
            payload_classes |= classes
            payload_methods |= methods
            payload_types |= types

    prefix = "Lcat/narezany/margytplus/"
    referenced_classes = {t for t in payload_types if t.startswith(prefix)}
    referenced_methods = {m for m in payload_methods if m[0].startswith(prefix)}
    missing_classes = sorted(referenced_classes - base_classes)
    missing_methods = sorted(referenced_methods - base_methods, key=str)
    leaked_stubs = sorted(c for c in payload_classes if c.startswith(prefix))

    print(f"Base: {len(base_dex)} DEX files, {len(base_classes)} classes")
    print(f"Payload: {len(payload_dex)} DEX files, {len(payload_classes)} classes")
    print(f"References: {len(referenced_classes)} original classes, {len(referenced_methods)} original methods")
    if missing_classes:
        print("Missing classes:", *missing_classes, sep="\n  ")
    if missing_methods:
        print("Missing methods:", *missing_methods, sep="\n  ")
    if leaked_stubs:
        print("Packaged stubs:", *leaked_stubs, sep="\n  ")
    if missing_classes or missing_methods or leaked_stubs:
        raise SystemExit(1)
    if "Ldev/mannevral/margytwear/MainActivity;" not in payload_classes:
        raise SystemExit("Wear MainActivity is missing")
    print("PASS: all original class/method references resolve; no stubs packaged.")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-apk", required=True)
    parser.add_argument("--dex-zip", required=True)
    args = parser.parse_args()
    main(args.base_apk, args.dex_zip)
