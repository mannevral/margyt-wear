#!/usr/bin/env python3
"""Merge the Wear UI DEX into a user-supplied MargyTPlus APK and patch its manifest."""
import argparse
import re
import struct
import zipfile
import os
import shutil
import subprocess

NO = 0xFFFFFFFF
ANDROID_NS = "http://schemas.android.com/apk/res/android"

def dec8(b, p):
    n = b[p]; p += 1
    if n & 0x80:
        n = ((n & 0x7F) << 8) | b[p]; p += 1
    return n, p

def dec16(b, p):
    n = struct.unpack_from("<H", b, p)[0]; p += 2
    if n & 0x8000:
        n = ((n & 0x7FFF) << 16) | struct.unpack_from("<H", b, p)[0]; p += 2
    return n, p

def enc8(n):
    return bytes([n]) if n < 128 else bytes([(n >> 8) | 0x80, n & 255])

def enc16(n):
    return struct.pack("<H", n) if n < 0x8000 else struct.pack("<HH", (n >> 16) | 0x8000, n & 0xFFFF)

def parse_pool(chunk):
    _, hs, size = struct.unpack_from("<HHI", chunk, 0)
    count, style_count, flags, strings_start, styles_start = struct.unpack_from("<IIIII", chunk, 8)
    utf8 = bool(flags & 0x100)
    offsets = struct.unpack_from("<" + "I" * count, chunk, hs) if count else ()
    style_pos = hs + count * 4
    style_offsets = struct.unpack_from("<" + "I" * style_count, chunk, style_pos) if style_count else ()
    strings = []
    for off in offsets:
        p = strings_start + off
        if utf8:
            _, p = dec8(chunk, p)
            n, p = dec8(chunk, p)
            strings.append(chunk[p:p+n].decode("utf-8", "replace"))
        else:
            n, p = dec16(chunk, p)
            strings.append(chunk[p:p+n*2].decode("utf-16le", "replace"))
    styles = chunk[styles_start:size] if styles_start else b""
    return strings, utf8, flags, list(style_offsets), styles

def build_pool(strings, utf8, flags, style_offsets, styles):
    hs = 28
    offsets, blobs, pos = [], [], 0
    for s in strings:
        raw = s.encode("utf-8" if utf8 else "utf-16le")
        blob = (enc8(len(s)) + enc8(len(raw)) + raw + b"\0") if utf8 else (enc16(len(raw)//2) + raw + b"\0\0")
        offsets.append(pos); blobs.append(blob); pos += len(blob)
    data = b"".join(blobs)
    n, ns = len(strings), len(style_offsets)
    arrays = hs + 4*n + 4*ns
    strings_start = (arrays + 3) & ~3
    pad = b"\0" * (strings_start - arrays)
    styles_start = ((strings_start + len(data) + 3) & ~3) if styles else 0
    style_pad = b"\0" * (styles_start - strings_start - len(data)) if styles else b""
    size = styles_start + len(styles) if styles else strings_start + len(data)
    size = (size + 3) & ~3
    out = bytearray(struct.pack("<HHI", 1, hs, size))
    out += struct.pack("<IIIII", n, ns, flags, strings_start, styles_start)
    if offsets: out += struct.pack("<" + "I"*n, *offsets)
    if style_offsets: out += struct.pack("<" + "I"*ns, *style_offsets)
    out += pad + data + style_pad + styles
    out += b"\0" * (size - len(out))
    return bytes(out)

def idx(strings, value):
    if value not in strings: strings.append(value)
    return strings.index(value)

def chunks(xml):
    out, p = [], 8
    while p < len(xml):
        typ, hs, size = struct.unpack_from("<HHI", xml, p)
        if size < hs or p + size > len(xml): raise ValueError("Malformed binary XML chunk")
        out.append((typ, xml[p:p+size])); p += size
    if p != len(xml): raise ValueError("Malformed binary XML length")
    return out

def attr(chunk, strings, wanted):
    ast, asz, count = struct.unpack_from("<HHH", chunk, 24)
    p = 16 + ast
    for _ in range(count):
        _, name, raw = struct.unpack_from("<III", chunk, p)
        _, _, typ, data = struct.unpack_from("<HBBI", chunk, p+12)
        if strings[name] == wanted:
            if raw != NO: return strings[raw]
            if typ == 3: return strings[data]
            if typ == 0x12: return bool(data)
            return data
        p += asz
    return None

def start(strings, ns, element, attrs=()):
    name = idx(strings, element)
    encoded = bytearray()
    for attr_name, value, kind in attrs:
        ai = idx(strings, attr_name)
        if kind == "string":
            vi = idx(strings, value); raw, typ, data = vi, 3, vi
        else:
            raw, typ, data = NO, 0x12, (NO if value else 0)
        encoded += struct.pack("<IIIHBBI", ns, ai, raw, 8, 0, typ, data)
    ext = struct.pack("<IIHHHHHH", NO, name, 20, 20, len(attrs), 0, 0, 0)
    size = 16 + len(ext) + len(encoded)
    return struct.pack("<HHIII", 0x0102, 16, size, 1, NO) + ext + encoded

def end(strings, element):
    return struct.pack("<HHIIIII", 0x0103, 16, 24, 1, NO, NO, idx(strings, element))

def patch_manifest(xml):
    items = chunks(xml)
    pool_i = next(i for i, (t, _) in enumerate(items) if t == 1)
    strings, utf8, flags, style_offsets, styles = parse_pool(items[pool_i][1])
    ns = idx(strings, ANDROID_NS)
    for s in ("uses-feature", "required", "android.hardware.type.watch",
              "com.google.android.wearable.standalone",
              "dev.mannevral.margytwear.MainActivity", "MargyT Wear"):
        idx(strings, s)

    map_i = next(i for i, (t, _) in enumerate(items) if t == 0x0180)
    old = items[map_i][1]
    _, rhs, rsize = struct.unpack_from("<HHI", old, 0)
    ids = list(struct.unpack_from("<" + "I"*((rsize-rhs)//4), old, rhs))
    req = strings.index("required")
    if len(ids) <= req: ids.extend([0] * (req + 1 - len(ids)))
    ids[req] = 0x0101028E
    new_map = struct.pack("<HHI", 0x0180, 8, 8 + 4*len(ids)) + struct.pack("<" + "I"*len(ids), *ids)

    rebuilt, inserted = [], False
    main_hidden = False
    for typ, chunk in items:
        if typ == 1:
            rebuilt.append((typ, chunk)); continue
        if typ == 0x0180:
            rebuilt.append((typ, new_map)); continue
        if typ == 0x0102:
            name_i = struct.unpack_from("<I", chunk, 20)[0]
            element = strings[name_i]
            if element == "activity" and attr(chunk, strings, "name") == "cat.narezany.margytplus.MainActivity":
                b = bytearray(chunk)
                ast, asz, count = struct.unpack_from("<HHH", b, 24)
                p = 16 + ast
                for _ in range(count):
                    _, an, _ = struct.unpack_from("<III", b, p)
                    if strings[an] == "exported":
                        struct.pack_into("<I", b, p+16, 0); main_hidden = True; break
                    p += asz
                chunk = bytes(b)
            if element == "application" and not inserted:
                rebuilt.append((typ, chunk))
                rebuilt.extend([
                    (0x0102, start(strings, ns, "meta-data", [
                        ("name", "com.google.android.wearable.standalone", "string"),
                        ("value", True, "bool")])),
                    (0x0103, end(strings, "meta-data")),
                    (0x0102, start(strings, ns, "activity", [
                        ("name", "dev.mannevral.margytwear.MainActivity", "string"),
                        ("label", "MargyT Wear", "string"),
                        ("exported", True, "bool")])),
                    (0x0102, start(strings, ns, "intent-filter")),
                    (0x0102, start(strings, ns, "action", [
                        ("name", "android.intent.action.MAIN", "string")])),
                    (0x0103, end(strings, "action")),
                    (0x0102, start(strings, ns, "category", [
                        ("name", "android.intent.category.LAUNCHER", "string")])),
                    (0x0103, end(strings, "category")),
                    (0x0103, end(strings, "intent-filter")),
                    (0x0103, end(strings, "activity")),
                ])
                inserted = True
                continue
        rebuilt.append((typ, chunk))

    final, feature = [], False
    for typ, chunk in rebuilt:
        if typ == 0x0102 and strings[struct.unpack_from("<I", chunk, 20)[0]] == "application" and not feature:
            final.extend([
                (0x0102, start(strings, ns, "uses-feature", [
                    ("name", "android.hardware.type.watch", "string"),
                    ("required", True, "bool")])),
                (0x0103, end(strings, "uses-feature")),
            ])
            feature = True
        final.append((typ, chunk))
    if not (inserted and feature and main_hidden):
        raise ValueError(f"Manifest patch incomplete: app={inserted}, watch={feature}, old launcher hidden={main_hidden}")
    pool = build_pool(strings, utf8, flags, style_offsets, styles)
    body = b"".join(pool if t == 1 else c for t, c in final)
    return struct.pack("<HHI", 3, 8, 8 + len(body)) + body

def merge(base_apk, dex_zip, output):
    with zipfile.ZipFile(base_apk) as base, zipfile.ZipFile(dex_zip) as payload:
        names = base.namelist()
        original_dex = [n for n in names if n.startswith("classes") and n.endswith(".dex")]
        if len(original_dex) != 3: raise ValueError(f"Expected 3 base DEX files, found {original_dex}")
        if "classes4.dex" in names: raise ValueError("Base APK already has classes4.dex")
        manifest = patch_manifest(base.read("AndroidManifest.xml"))
        dex_names = sorted(
            (n for n in payload.namelist() if re.fullmatch(r"classes(?:[0-9]+)?\.dex", n)),
            key=lambda n: 1 if n == "classes.dex" else int(re.search(r"classes([0-9]+)", n).group(1))
        )
        if not dex_names: raise ValueError("DEX payload archive contains no classes*.dex files")
        dex_files = []
        for offset, name in enumerate(dex_names, start=4):
            dex = payload.read(name)
            if not dex.startswith(b"dex\n"): raise ValueError(f"{name} is not a DEX file")
            dex_files.append((f"classes{offset}.dex", dex))
        with zipfile.ZipFile(output, "w", compression=zipfile.ZIP_DEFLATED) as out:
            for info in base.infolist():
                name = info.filename
                upper = name.upper()
                if name == "AndroidManifest.xml":
                    out.writestr(info, manifest)
                elif upper == "META-INF/MANIFEST.MF" or (upper.startswith("META-INF/") and upper.endswith((".RSA", ".DSA", ".EC", ".SF"))):
                    continue
                else:
                    out.writestr(info, base.read(name))
            for name, dex in dex_files:
                out.writestr(name, dex, compress_type=zipfile.ZIP_STORED)

    # Rewriting the ZIP changes local-header offsets. Android cannot reliably
    # extract uncompressed .so files unless the final APK is zipaligned again.
    # Align native libraries to 16 KiB for modern Android page sizes.
    has_native_libs = any(n.startswith("lib/") and n.endswith(".so") for n in names)
    zipalign = shutil.which("zipalign")
    if has_native_libs and not zipalign:
        raise RuntimeError(
            "Base APK contains native libraries, but zipalign was not found. "
            "Install Android SDK Build-Tools and add zipalign to PATH, then rerun."
        )
    if zipalign:
        aligned = output + ".aligned"
        subprocess.run([zipalign, "-P", "16", "-f", "4", output, aligned], check=True)
        subprocess.run([zipalign, "-c", "-P", "16", "-v", "4", aligned], check=True)
        os.replace(aligned, output)

    total = sum(len(dex) for _, dex in dex_files)
    print(f"Merged 3 original DEX files + {len(dex_files)} Wear DEX file(s) ({total:,} bytes): {output}")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-apk", required=True)
    parser.add_argument("--dex-zip", required=True)
    parser.add_argument("--output", required=True)
    args = parser.parse_args()
    merge(args.base_apk, args.dex_zip, args.output)
