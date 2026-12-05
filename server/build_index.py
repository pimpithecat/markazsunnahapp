#!/usr/bin/env python3
"""Regenerate the canonical hadith text/meta indexes from the app corpus.

Requires `protoc` (the same .proto is in the app module). Run from the repo
root:

    python3 server/build_index.py

Outputs:
  * server/hadith_index.json.gz: hadith_id -> normalized Arabic matn tokens
  * server/hadith_meta.json.gz:  hadith_id -> {c, b, n} (collection/book/number)

The text index contains only `matn` blocks. Including the sanad made articles
match on narrator chains alone, which produced false links. Hadiths without a
matn block are left out of the text index. Metadata covers every hadith row,
so series matching can resolve a hadith number even when that hadith has no
Arabic matn.
"""
from __future__ import annotations

import glob
import gzip
import json
import os
import re
import subprocess
import sys

from syarah_mapper import normalize, words

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CORPUS_GLOB = os.path.join(ROOT, "app", "src", "main", "assets", "prebuilt-hadiths", "*", "corpus.pb.gz")
PROTO_DIR = os.path.join(ROOT, "app", "src", "main", "proto")
PROTO = os.path.join(PROTO_DIR, "sunnahapp", "deliverable", "v1", "deliverable.proto")
PROTO_REL = "sunnahapp/deliverable/v1/deliverable.proto"
MESSAGE = "sunnahapp.deliverable.v1.CorpusBundle"
INDEX_OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "hadith_index.json.gz")
META_OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "hadith_meta.json.gz")

ESCAPES = {"n": "\n", "t": "\t", "r": "\r", '"': '"', "\\": "\\", "'": "'"}


def unescape_textproto(value: str) -> str:
    """Decode a textproto string literal (octal bytes are UTF-8 encoded)."""
    out = bytearray()
    i = 0
    while i < len(value):
        char = value[i]
        if char != "\\":
            out.extend(char.encode("utf-8"))
            i += 1
            continue
        i += 1
        if i >= len(value):
            out.append(ord("\\"))
            break
        code = value[i]
        if code in ESCAPES:
            out.extend(ESCAPES[code].encode("utf-8"))
            i += 1
        elif code in "01234567":
            digits = code
            i += 1
            while i < len(value) and len(digits) < 3 and value[i] in "01234567":
                digits += value[i]
                i += 1
            out.append(int(digits, 8))
        elif code == "x" and i + 2 < len(value):
            out.append(int(value[i + 1 : i + 3], 16))
            i += 3
        else:
            out.extend(code.encode("utf-8"))
            i += 1
    return out.decode("utf-8", errors="replace")


def iter_blocks(text: str):
    """Yield (name, body_lines) for top-level textproto blocks."""
    lines = text.splitlines()
    i = 0
    while i < len(lines):
        line = lines[i]
        if line.endswith(" {") and not line.startswith(" "):
            name = line[:-2]
            start = i + 1
            depth = 1
            i += 1
            while i < len(lines) and depth > 0:
                current = lines[i]
                if current == "}":
                    depth -= 1
                elif current.endswith("{"):
                    depth += 1
                i += 1
            yield name, lines[start : i - 1]
        else:
            i += 1


def field(body, name: str) -> str | None:
    pattern = re.compile(r'^\s+' + re.escape(name) + r':\s*"(.*)"$')
    for line in body:
        match = pattern.match(line)
        if match:
            return match.group(1)
    return None


def main() -> int:
    if not os.path.isfile(PROTO):
        print(f"proto not found: {PROTO}", file=sys.stderr)
        return 1

    meta: dict[str, dict] = {}
    contents: dict[str, str] = {}

    for path in sorted(glob.glob(CORPUS_GLOB)):
        print(f"decoding {os.path.relpath(path, ROOT)}")
        with gzip.open(path, "rb") as fh:
            decoded = subprocess.run(
                ["protoc", f"--proto_path={PROTO_DIR}", f"--decode={MESSAGE}", PROTO_REL],
                input=fh.read(),
                capture_output=True,
                check=True,
            ).stdout.decode("utf-8")

        for name, body in iter_blocks(decoded):
            if name == "hadiths":
                hadith_id = field(body, "id")
                if not hadith_id:
                    continue
                meta[hadith_id] = {
                    "c": field(body, "collection_id") or "",
                    "b": field(body, "book_id") or "",
                    "n": field(body, "number") or "",
                }
            elif name == "hadith_contents":
                hadith_id = field(body, "hadith_id")
                lang = field(body, "lang")
                blocks_json = field(body, "blocks_json")
                if not hadith_id or lang != "ar" or not blocks_json:
                    continue
                try:
                    blocks = json.loads(unescape_textproto(blocks_json))
                except json.JSONDecodeError as exc:
                    print(f"warning: bad blocks_json for {hadith_id}: {exc}", file=sys.stderr)
                    continue
                text = " ".join(
                    block.get("text", "")
                    for block in blocks
                    if block.get("type") == "matn" and block.get("text")
                )
                if text.strip():
                    contents[hadith_id] = " ".join(words(text))

    if not meta or not contents:
        print("no corpus data decoded", file=sys.stderr)
        return 1

    with gzip.open(INDEX_OUT, "wb", compresslevel=9) as fh:
        fh.write(
            json.dumps(contents, ensure_ascii=False, separators=(",", ":")).encode("utf-8")
        )
    with gzip.open(META_OUT, "wb", compresslevel=9) as fh:
        fh.write(json.dumps(meta, ensure_ascii=False, separators=(",", ":")).encode("utf-8"))

    print(f"wrote {len(contents)} Arabic hadiths -> {os.path.basename(INDEX_OUT)}")
    print(f"wrote {len(meta)} hadith rows      -> {os.path.basename(META_OUT)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
