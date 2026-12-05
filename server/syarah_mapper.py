#!/usr/bin/env python3
"""Build MarkazSunnah hadith -> syarah-article mapping.

Input:
  * MarkazSunnah article API (list + detail)
  * server/hadith_index.json.gz: hadith_id -> normalized Arabic text

Output:
  * <out-dir>/syarah/links.json
  * <out-dir>/inventory/versions/resources_versions.json (adds "syarah": N)

Only articles whose Arabic text overlaps a hadith matn strongly enough are
mapped. Articles without hadith text (for example general 'ilmu hadis' pieces)
are ignored and stay ordinary articles in the app.
"""
from __future__ import annotations

import argparse
import gzip
import json
import os
import re
import sys
import tempfile
import time
import urllib.parse
import urllib.request
from datetime import datetime, timezone

DEFAULT_BASE = "https://db.markazsunnah.com"
DEFAULT_SECTIONS = "syarah-hadis,syarah-kitab,fikih-hadis,tematik,forty"
USER_AGENT = "MarkazSunnah-SyarahMapper/1.0 (+https://markazsunnah.com)"
ARABIC_RUN = re.compile(r"[\u0600-\u06FF][\u0600-\u06FF\s\.،؛:!؟«»”“\"'()\-]*")
ARABIC_WORD = re.compile(r"[\u0600-\u06FF]+")

SECTION_PRIORITY = {
    "syarah-hadis": 0.10,
    "syarah-kitab": 0.08,
    "forty": 0.10,
    "fikih-hadis": 0.06,
    "tematik": 0.04,
}
MARK_CHARS = set(range(0x064B, 0x0660)) | {0x0670, 0x0640} | set(range(0x06D6, 0x06EE))


def normalize(text: str) -> str:
    out = []
    for ch in text:
        code = ord(ch)
        if code in MARK_CHARS:
            continue
        if ch in "أإآٱ":
            ch = "ا"
        elif ch == "ى":
            ch = "ي"
        elif ch == "ة":
            ch = "ه"
        elif ch == "ؤ":
            ch = "و"
        elif ch == "ئ":
            ch = "ي"
        elif ch == "ک":
            ch = "ك"
        elif ch == "ی":
            ch = "ي"
        out.append(ch.lower())
    return "".join(out)


def words(text: str) -> list[str]:
    return ARABIC_WORD.findall(normalize(text))


def fetch_json(url: str) -> dict:
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(request, timeout=45) as response:
        return json.loads(response.read().decode("utf-8"))


def article_id_number(article_id: str) -> int:
    if article_id.startswith("post:"):
        try:
            return int(article_id.split(":", 1)[1])
        except ValueError:
            return 0
    return 0


def load_hadith_index(path: str) -> dict[str, set[str]]:
    with gzip.open(path, "rb") as fh:
        raw = json.loads(fh.read().decode("utf-8"))
    return {hadith_id: set(text.split()) for hadith_id, text in raw.items()}


def load_overrides(path: str) -> dict[str, dict]:
    if not path or not os.path.isfile(path):
        return {}
    with open(path, encoding="utf-8") as fh:
        return json.load(fh)


def collect_articles(base_url: str, sections: list[str], limit: int, max_pages: int | None):
    seen = set()
    articles = []
    for section in sections:
        page = 1
        while True:
            if max_pages is not None and page > max_pages:
                break
            query = urllib.parse.urlencode(
                {"source": "markaz", "section": section, "limit": limit, "page": page}
            )
            try:
                payload = fetch_json(f"{base_url}/v1/articles?{query}")
            except Exception as exc:  # noqa: BLE001 - skip a bad section
                print(f"warning: cannot list section {section}: {exc}", file=sys.stderr)
                break
            items = payload.get("items") or []
            for item in items:
                article_id = item.get("id")
                if not article_id or article_id in seen:
                    continue
                seen.add(article_id)
                articles.append(item)
            meta = payload.get("meta") or {}
            if not meta.get("has_more") or not items:
                break
            page += 1
            time.sleep(0.05)
    return articles


def fetch_detail(base_url: str, article_id: str) -> dict | None:
    encoded = urllib.parse.quote(article_id, safe="")
    try:
        return fetch_json(f"{base_url}/v1/articles/{encoded}")
    except Exception as exc:  # noqa: BLE001 - one bad article must not stop the run
        print(f"warning: cannot fetch {article_id}: {exc}", file=sys.stderr)
        return None


def build_mapping(articles, hadith_index, threshold=0.75, min_shared=10, min_article_words=20):
    best: dict[str, tuple[float, str, dict]] = {}
    processed_with_text = 0

    for summary in articles:
        article_id = summary.get("id")
        if not article_id:
            continue
        detail = fetch_detail(args.base_url, article_id)
        if not detail:
            continue

        body = detail.get("body") or ""
        runs = ARABIC_RUN.findall(body)
        if not runs:
            continue
        main_run = max(runs, key=lambda run: len(words(run)))
        article_words = set(words(main_run))
        if len(article_words) < min_article_words:
            continue
        processed_with_text += 1

        title = detail.get("title") or summary.get("title") or ""
        url = detail.get("url") or ""
        if not url:
            slug = detail.get("slug") or ""
            url = f"https://markazsunnah.com/{slug}/" if slug else ""
        section = detail.get("section") or summary.get("section") or ""
        priority = SECTION_PRIORITY.get(section, 0.0)

        for hadith_id, hadith_words in hadith_index.items():
            shared = len(article_words & hadith_words)
            if shared < min_shared:
                continue
            score = shared / len(article_words)
            if score < threshold:
                continue
            adjusted = score + priority
            previous = best.get(hadith_id)
            if previous is None or adjusted > previous[0]:
                best[hadith_id] = (
                    adjusted,
                    title,
                    {
                        "id": article_id_number(article_id),
                        "title": title,
                        "url": url,
                    },
                )

    result = {hadith_id: value[2] for hadith_id, value in best.items()}
    print(f"articles with Arabic matn: {processed_with_text}")
    print(f"mapped hadiths: {len(result)}")
    return result


def atomic_write(path: str, content: str):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    fd, temp = tempfile.mkstemp(prefix=".syarah-", dir=os.path.dirname(path))
    try:
        with os.fdopen(fd, "w", encoding="utf-8") as fh:
            fh.write(content)
        os.replace(temp, path)
    finally:
        if os.path.exists(temp):
            os.unlink(temp)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default=DEFAULT_BASE)
    parser.add_argument("--out-dir", required=True, help="resource host root")
    parser.add_argument("--manifest", help="default: <out-dir>/inventory/versions/resources_versions.json")
    parser.add_argument("--index", default=os.path.join(os.path.dirname(__file__), "hadith_index.json.gz"))
    parser.add_argument("--sections", default=DEFAULT_SECTIONS)
    parser.add_argument("--overrides", help="default: <out-dir>/syarah/overrides.json")
    parser.add_argument("--limit", type=int, default=100)
    parser.add_argument("--max-pages", type=int, default=None)
    parser.add_argument("--threshold", type=float, default=0.75)
    parser.add_argument("--min-shared", type=int, default=10)
    parser.add_argument("--min-article-words", type=int, default=20)
    parser.add_argument("--dry-run", action="store_true")
    global args
    args = parser.parse_args()

    sections = [part.strip() for part in args.sections.split(",") if part.strip()]
    manifest_path = args.manifest or os.path.join(
        args.out_dir, "inventory", "versions", "resources_versions.json"
    )
    overrides_path = args.overrides or os.path.join(args.out_dir, "syarah", "overrides.json")
    links_path = os.path.join(args.out_dir, "syarah", "links.json")
    meta_path = os.path.join(args.out_dir, "syarah", "meta.json")

    print(f"loading hadith index: {args.index}")
    hadith_index = load_hadith_index(args.index)
    print(f"hadiths in index: {len(hadith_index)}")

    print(f"fetching articles from {args.base_url}")
    articles = collect_articles(args.base_url, sections, args.limit, args.max_pages)
    print(f"articles found: {len(articles)}")

    mapping = build_mapping(
        articles,
        hadith_index,
        args.threshold,
        args.min_shared,
        args.min_article_words,
    )

    overrides = load_overrides(overrides_path)
    if overrides:
        mapping.update(overrides)
        print(f"manual overrides applied: {len(overrides)}")

    payload = json.dumps(mapping, ensure_ascii=False, sort_keys=True, separators=(",", ":")) + "\n"

    if args.dry_run:
        print(f"dry run: would write {len(mapping)} links to {links_path}")
        return

    previous = ""
    if os.path.isfile(links_path):
        with open(links_path, encoding="utf-8") as fh:
            previous = fh.read()

    changed = payload != previous
    version = 0
    manifest = {}
    if os.path.isfile(manifest_path):
        with open(manifest_path, encoding="utf-8") as fh:
            manifest = json.load(fh)
    version = int(manifest.get("syarah", 0))

    if changed:
        version += 1
        atomic_write(links_path, payload)
        manifest["syarah"] = version
        atomic_write(
            manifest_path,
            json.dumps(manifest, ensure_ascii=False, separators=(",", ":")) + "\n",
        )

    atomic_write(
        meta_path,
        json.dumps(
            {
                "version": version,
                "count": len(mapping),
                "generated_at": datetime.now(timezone.utc).isoformat(),
                "changed": changed,
            },
            ensure_ascii=False,
            indent=2,
        )
        + "\n",
    )
    print(f"links: {len(mapping)}, changed: {changed}, version: {version}")


if __name__ == "__main__":
    main()
