#!/usr/bin/env python3
"""Build MarkazSunnah hadith -> syarah-article mapping.

Input:
  * MarkazSunnah article API (list + detail)
  * server/hadith_index.json.gz: hadith_id -> normalized Arabic text
  * server/hadith_meta.json.gz:  hadith_id -> collection/book/number

Output:
  * <out-dir>/syarah/links.json
  * <out-dir>/inventory/versions/resources_versions.json (adds "syarah": N)

Matching works on every Arabic passage in an article, not only the longest
one. That matters because many articles put the matn after a long explanation
or quote several hadiths. A passage only matches a hadith when it is largely
contained in that hadith (>= 75% of the passage words) and at least 10 words
are shared.

Articles whose title explicitly numbers them as part of a known syarah series
("HADIS KE-N AL-ARBAIN") are additionally linked to the hadith with that
number in the series. This is a data rule derived from the article title and
the canonical hadith number, not a hand-written mapping: the link is only
created when the article's Arabic text really overlaps that hadith. It makes
series links complete and prevents a long compilation article that quotes the
same matn from outranking the dedicated article.

Articles without hadith text (for example general 'ilmu hadis' pieces) are
ignored and stay ordinary articles in the app.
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
USER_AGENT = "MarkazSunnah-SyarahMapper/1.1 (+https://markazsunnah.com)"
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

# Arabic passages that share a token with more than this many hadiths are
# treated as common phrasing and are not used to generate candidates. They are
# still included when scoring a candidate found through a rarer token.
MAX_TOKEN_DOC_FREQ = 600

# Shared tokens that occur in at most this many hadiths are "distinctive".
# A match may skip the coverage floor only when it shares at least a few of
# them, so narrator chains and common phrases cannot create links on their own.
RARE_TOKEN_DOC_FREQ = 150

# Series whose article titles carry the hadith number. Only books with unique
# numbers are used, and the article text must overlap the hadith.
SERIES_BOOKS = {
    "arbain": "forty_bnawawi40",
    "arbain-qudsi": "forty_bqudsi40",
}

UNITS = {
    "satu": 1,
    "dua": 2,
    "tiga": 3,
    "empat": 4,
    "lima": 5,
    "enam": 6,
    "tujuh": 7,
    "delapan": 8,
    "sembilan": 9,
}
SPECIAL_ORDINALS = {"pertama": 1}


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


def load_hadith_meta(path: str) -> dict[str, dict]:
    if not path or not os.path.isfile(path):
        return {}
    with gzip.open(path, "rb") as fh:
        return json.loads(fh.read().decode("utf-8"))


def load_overrides(path: str) -> dict[str, dict]:
    if not path or not os.path.isfile(path):
        return {}
    with open(path, encoding="utf-8") as fh:
        return json.load(fh)


def build_number_index(hadith_meta: dict[str, dict]) -> dict[tuple[str, int], list[str]]:
    index: dict[tuple[str, int], list[str]] = {}
    for hadith_id, row in hadith_meta.items():
        book = row.get("b") or ""
        number = row.get("n") or ""
        if not book or not number.isdigit():
            continue
        index.setdefault((book, int(number)), []).append(hadith_id)
    return index


def parse_ordinal(text: str) -> int | None:
    """Parse an Indonesian ordinal from a title fragment.

    Accepts digits ("KE-35", "31") and number words ("KETIGA PULUH SATU").
    """
    match = re.search(r"\b(\d{1,3})\b", text)
    if match:
        return int(match.group(1))

    tokens = re.findall(r"[A-Za-z]+", text.lower())
    values: list[int | str] = []
    for token in tokens:
        if token in SPECIAL_ORDINALS:
            values.append(SPECIAL_ORDINALS[token])
        elif token in UNITS:
            values.append(UNITS[token])
        elif token == "sepuluh":
            values.append(10)
        elif token == "sebelas":
            values.append(11)
        elif token == "puluh":
            values.append("tens")
        elif token == "belas":
            values.append("teens")
        elif token.startswith("ke") and token[2:] in UNITS:
            values.append(UNITS[token[2:]])
        elif token.startswith("ke") and token[2:] == "sepuluh":
            values.append(10)
        elif token.startswith("ke") and token[2:] == "sebelas":
            values.append(11)
        else:
            break

    if not values:
        return None

    total = 0
    current = 0
    for value in values:
        if value == "tens":
            current = (current or 1) * 10
        elif value == "teens":
            current += 10
        else:
            current += value
    total += current
    return total if 1 <= total <= 400 else None


def series_ordinal(title: str) -> tuple[str, int] | None:
    """Return (book_id, hadith_number) when the title names a series entry."""
    match = re.search(r"HADIS\s+KE[-\s]*(.+?)\s+AL[-\s]?ARBA", title, re.IGNORECASE)
    if not match:
        return None
    number = parse_ordinal(match.group(1))
    if not number:
        return None
    if re.search(r"AL[-\s]?ARBA'?IN\s+AL[-\s]?QUDSI", title, re.IGNORECASE):
        return SERIES_BOOKS["arbain-qudsi"], number
    return SERIES_BOOKS["arbain"], number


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
            page_meta = payload.get("meta") or {}
            if not page_meta.get("has_more") or not items:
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


def load_details(articles, base_url: str, cache_path: str | None) -> dict[str, dict]:
    if cache_path and os.path.isfile(cache_path):
        with open(cache_path, encoding="utf-8") as fh:
            cached = json.load(fh)
        print(f"article details loaded from cache: {cache_path}")
        return cached

    details: dict[str, dict] = {}
    for summary in articles:
        article_id = summary.get("id")
        if not article_id:
            continue
        detail = fetch_detail(base_url, article_id)
        if detail:
            details[article_id] = detail

    if cache_path:
        directory = os.path.dirname(os.path.abspath(cache_path))
        os.makedirs(directory, exist_ok=True)
        with open(cache_path, "w", encoding="utf-8") as fh:
            json.dump(details, fh, ensure_ascii=False)
        print(f"article details cached: {cache_path}")
    return details


def token_doc_freq(index: dict[str, set[str]]) -> dict[str, int]:
    freq: dict[str, int] = {}
    for hadith_words in index.values():
        for token in hadith_words:
            freq[token] = freq.get(token, 0) + 1
    return freq


def build_candidate_index(
    index: dict[str, set[str]], freq: dict[str, int]
) -> dict[str, list[str]]:
    candidates: dict[str, list[str]] = {}
    for hadith_id, hadith_words in index.items():
        for token in hadith_words:
            if freq[token] <= MAX_TOKEN_DOC_FREQ:
                candidates.setdefault(token, []).append(hadith_id)
    return candidates


def run_overlap(run_words: set[str], hadith_words: set[str]):
    shared = len(run_words & hadith_words)
    if not shared:
        return None
    contained = shared / len(run_words)
    coverage = shared / len(hadith_words)
    f1 = 2 * contained * coverage / (contained + coverage)
    return f1, shared, contained, coverage


def best_run_overlap(
    runs: list[set[str]], hadith_words: set[str]
) -> tuple[float, int, float, float]:
    best = (0.0, 0, 0.0, 0.0)
    for run_words in runs:
        if len(run_words) < 5:
            continue
        overlap = run_overlap(run_words, hadith_words)
        if overlap is None:
            continue
        if overlap[0] > best[0]:
            best = overlap
    return best


def build_mapping(
    details: dict[str, dict],
    hadith_index: dict[str, set[str]],
    hadith_meta: dict[str, dict],
    threshold: float,
    min_shared: int,
    min_run_words: int,
    min_coverage: float,
    min_rare_shared: int,
    short_min_run_words: int,
    short_min_shared: int,
    short_threshold: float,
    short_min_coverage: float,
    focus_weight: float,
    series_min_shared: int,
    series_min_ca: float,
    series_min_coverage: float,
    use_series: bool,
):
    freq = token_doc_freq(hadith_index)
    candidate_index = build_candidate_index(hadith_index, freq)
    number_index = build_number_index(hadith_meta)

    # Pre-parse articles once. Several articles can share an id across sections;
    # the detail payload's own section is authoritative.
    prepared = []
    for article_id, detail in details.items():
        body = detail.get("body") or ""
        runs = [set(words(run)) for run in ARABIC_RUN.findall(body)]
        runs = [run for run in runs if run]
        if not runs:
            continue
        title = detail.get("title") or ""
        url = detail.get("url") or ""
        if not url:
            slug = detail.get("slug") or ""
            url = f"https://markazsunnah.com/{slug}/" if slug else ""
        prepared.append(
            {
                "id": article_id,
                "title": title,
                "url": url,
                "section": detail.get("section") or "",
                "runs": runs,
                "all_words": set().union(*runs),
                "priority": SECTION_PRIORITY.get(detail.get("section") or "", 0.0),
            }
        )

    # 1. Explicit series entries. The title number and the canonical hadith
    # number must agree, and the article must actually quote the hadith.
    forced: dict[str, tuple[float, dict]] = {}
    if use_series:
        for article in prepared:
            series = series_ordinal(article["title"])
            if not series:
                continue
            book, number = series
            hadith_ids = number_index.get((book, number), [])
            if len(hadith_ids) != 1:
                continue
            hadith_id = hadith_ids[0]
            overlap = best_run_overlap(article["runs"], hadith_index[hadith_id])
            f1, shared, contained, coverage = overlap
            if (
                shared < series_min_shared
                or contained < series_min_ca
                or coverage < series_min_coverage
            ):
                continue
            previous = forced.get(hadith_id)
            if previous is None or f1 > previous[0]:
                forced[hadith_id] = (f1, article)

    best: dict[str, tuple[float, dict]] = {
        hadith_id: (10.0 + value[0], value[1]) for hadith_id, value in forced.items()
    }

    # 2. Text matching over every Arabic passage in every article.
    for article in prepared:
        for run_words in article["runs"]:
            if len(run_words) < short_min_run_words:
                continue

            candidate_ids: set[str] = set()
            for token in run_words:
                for hadith_id in candidate_index.get(token, ()):
                    candidate_ids.add(hadith_id)

            for hadith_id in candidate_ids:
                if hadith_id in forced:
                    continue
                hadith_words = hadith_index[hadith_id]
                overlap = run_overlap(run_words, hadith_words)
                if overlap is None:
                    continue
                f1, shared, contained, coverage = overlap
                rare_shared = sum(
                    1
                    for token in (run_words & hadith_words)
                    if freq.get(token, sys.maxsize) <= RARE_TOKEN_DOC_FREQ
                )
                run_size = len(run_words)
                long_match = (
                    run_size >= min_run_words
                    and shared >= min_shared
                    and contained >= threshold
                    and (coverage >= min_coverage or rare_shared >= min_rare_shared)
                )
                short_match = (
                    short_min_run_words <= run_size < min_run_words
                    and shared >= short_min_shared
                    and contained >= short_threshold
                    and coverage >= short_min_coverage
                    and rare_shared >= min_rare_shared
                )
                if not (long_match or short_match):
                    continue

                focus = (
                    len(hadith_words & article["all_words"]) / len(article["all_words"])
                    if article["all_words"]
                    else 0.0
                )
                score = f1 + focus_weight * focus + article["priority"]
                previous = best.get(hadith_id)
                if previous is None or score > previous[0]:
                    best[hadith_id] = (score, article)

    def payload(article: dict) -> dict:
        return {
            "id": article_id_number(article["id"]),
            "title": article["title"],
            "url": article["url"],
        }

    result = {hadith_id: payload(value[1]) for hadith_id, value in best.items()}
    print(f"articles with Arabic text: {len(prepared)}")
    print(f"series links: {len(forced)}")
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
    parser.add_argument(
        "--index", default=os.path.join(os.path.dirname(__file__), "hadith_index.json.gz")
    )
    parser.add_argument(
        "--meta", default=os.path.join(os.path.dirname(__file__), "hadith_meta.json.gz")
    )
    parser.add_argument("--sections", default=DEFAULT_SECTIONS)
    parser.add_argument("--overrides", help="default: <out-dir>/syarah/overrides.json")
    parser.add_argument("--limit", type=int, default=100)
    parser.add_argument("--max-pages", type=int, default=None)
    parser.add_argument("--threshold", type=float, default=0.75)
    parser.add_argument("--min-shared", type=int, default=10)
    parser.add_argument("--min-run-words", type=int, default=20)
    parser.add_argument("--min-coverage", type=float, default=0.20)
    parser.add_argument("--min-rare-shared", type=int, default=3)
    parser.add_argument("--short-min-words", type=int, default=8)
    parser.add_argument("--short-min-shared", type=int, default=6)
    parser.add_argument("--short-threshold", type=float, default=0.85)
    parser.add_argument("--short-min-coverage", type=float, default=0.50)
    parser.add_argument("--focus-weight", type=float, default=0.15)
    parser.add_argument("--series-min-shared", type=int, default=5)
    parser.add_argument("--series-min-ca", type=float, default=0.70)
    parser.add_argument("--series-min-coverage", type=float, default=0.15)
    parser.add_argument("--no-series", action="store_true")
    parser.add_argument("--details-cache", help="read/write fetched article details")
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()

    sections = [part.strip() for part in args.sections.split(",") if part.strip()]
    manifest_path = args.manifest or os.path.join(
        args.out_dir, "inventory", "versions", "resources_versions.json"
    )
    overrides_path = args.overrides or os.path.join(args.out_dir, "syarah", "overrides.json")
    links_path = os.path.join(args.out_dir, "syarah", "links.json")
    info_path = os.path.join(args.out_dir, "syarah", "meta.json")

    print(f"loading hadith index: {args.index}")
    hadith_index = load_hadith_index(args.index)
    print(f"hadiths in index: {len(hadith_index)}")

    print(f"loading hadith metadata: {args.meta}")
    hadith_meta = load_hadith_meta(args.meta)
    if not hadith_meta and not args.no_series:
        print(
            "warning: hadith metadata missing; series links are disabled",
            file=sys.stderr,
        )

    print(f"fetching articles from {args.base_url}")
    articles = collect_articles(args.base_url, sections, args.limit, args.max_pages)
    print(f"articles found: {len(articles)}")

    details = load_details(articles, args.base_url, args.details_cache)
    print(f"article details: {len(details)}")

    mapping = build_mapping(
        details,
        hadith_index,
        hadith_meta,
        args.threshold,
        args.min_shared,
        args.min_run_words,
        args.min_coverage,
        args.min_rare_shared,
        args.short_min_words,
        args.short_min_shared,
        args.short_threshold,
        args.short_min_coverage,
        args.focus_weight,
        args.series_min_shared,
        args.series_min_ca,
        args.series_min_coverage,
        not args.no_series and bool(hadith_meta),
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
        info_path,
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
