"""Checks the translations of the website against the English source.

    python3 tools/sitecheck.py            every language
    python3 tools/sitecheck.py fr de      only these

A translation must have the same keys as English, the same words in braces (such as {version}) and the
same HTML: the same tags with the same attributes, in the same blocks. Only the words between the
tags change. A language with problems is left out of the website until they are fixed.
"""
import json
import re
import sys
from collections import Counter
from pathlib import Path

TEXT = Path(__file__).parent / "site-text"
SOURCE = "en"
PAGES = ["index.html", "download.html", "app.html", "architecture.html", "security.html", "roadmap.html",
         "contact.html", "privacy.html"]
TAG = re.compile(r"<(/?)([a-zA-Z0-9]+)([^>]*)>")
PLACEHOLDER = re.compile(r"\{([a-z0-9_]+)\}")
BLOCKS = {"p", "li", "h1", "h2", "dt", "dd", "details", "summary", "td", "th", "tr", "ol", "ul", "section",
          "div", "dl", "table", "thead", "tbody", "figure", "figcaption", "address"}


def tags(text):
    """Every tag with the attributes that matter, as (closing, name, attributes)."""
    found = []
    for closing, name, rest in TAG.findall(text):
        attributes = tuple(sorted(re.findall(r'(href|class|id|open|hreflang)(?:="([^"]*)")?', rest)))
        found.append((closing, name.lower(), attributes))
    return found


def compare(where, source, translated):
    problems = []
    if Counter(PLACEHOLDER.findall(source)) != Counter(PLACEHOLDER.findall(translated)):
        problems.append(f"{where}: words in braces differ: {sorted(set(PLACEHOLDER.findall(source)) ^ set(PLACEHOLDER.findall(translated)))}")
    a, b = tags(source), tags(translated)
    if [t for t in a if t[1] in BLOCKS] != [t for t in b if t[1] in BLOCKS]:
        problems.append(f"{where}: the blocks (paragraphs, lists, headings) differ from English")
    elif Counter(a) != Counter(b):
        problems.append(f"{where}: the tags inside the text differ from English: {list((Counter(a) - Counter(b)) + (Counter(b) - Counter(a)))[:4]}")
    if translated.strip() == "" and source.strip() != "":
        problems.append(f"{where}: empty")
    return problems


def walk(where, source, translated):
    if isinstance(source, dict):
        if not isinstance(translated, dict):
            return [f"{where}: should be an object"]
        problems = [f"{where}: missing {key}" for key in source if key not in translated]
        problems += [f"{where}: unknown {key}" for key in translated if key not in source]
        for key in source:
            if key in translated:
                problems += walk(f"{where}.{key}", source[key], translated[key])
        return problems
    if isinstance(source, list):
        if not isinstance(translated, list) or len(source) != len(translated):
            return [f"{where}: should be a list of {len(source)}"]
        return [p for i, (s, t) in enumerate(zip(source, translated)) for p in walk(f"{where}[{i}]", s, t)]
    if not isinstance(translated, str):
        return [f"{where}: should be text"]
    return compare(where, source, translated)


def problems(code):
    folder, english = TEXT / code, TEXT / SOURCE
    try:
        strings = json.loads((folder / "strings.json").read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        return [f"strings.json: {error}"]
    found = walk("strings", json.loads((english / "strings.json").read_text(encoding="utf-8")), strings)
    for page in PAGES:
        try:
            text = (folder / page).read_text(encoding="utf-8")
        except OSError as error:
            found.append(f"{page}: {error}")
            continue
        found += compare(page, (english / page).read_text(encoding="utf-8"), text)
        # The pages with headings beside their text are cut at each heading.
        if text.count("\n    <h2>") != (english / page).read_text(encoding="utf-8").count("\n    <h2>"):
            found.append(f"{page}: every <h2> must start a line, indented by four spaces, as in English")
    return found


if __name__ == "__main__":
    codes = sys.argv[1:] or sorted(p.name for p in TEXT.iterdir() if p.is_dir() and p.name != SOURCE)
    bad = 0
    for code in codes:
        found = problems(code)
        print(f"{code}: {'ok' if not found else str(len(found)) + ' problem(s)'}")
        for problem in found:
            print("   ", problem)
        bad += bool(found)
    sys.exit(1 if bad else 0)
