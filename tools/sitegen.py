"""Builds the pages of the website in every language found in tools/site-text.

tools/site.py holds the facts (version, hashes, addresses) and calls build(). The words are in
tools/site-text/<language>/: strings.json for short texts, and one HTML fragment for the body of each
page. English is the source. The other languages are translations of it, and a language is published
only if tools/sitecheck.py finds nothing wrong with it. Words in braces, such as {version}, are filled
in here and must stay as they are in every language.

English pages are at the top of the site; every other language has a folder of its own, such as fr/.
"""
import html
import json
import re
from pathlib import Path

TEXT = Path(__file__).parent / "site-text"
SOURCE = "en"

# Folder name: (name in the language itself, value of lang= and hreflang=, written right to left)
LANGUAGES = {
    "en": ("English", "en", False),
    "fr": ("Français", "fr", False),
    "de": ("Deutsch", "de", False),
    "es": ("Español", "es", False),
    "pt": ("Português", "pt", False),
    "it": ("Italiano", "it", False),
    "nl": ("Nederlands", "nl", False),
    "pl": ("Polski", "pl", False),
    "ro": ("Română", "ro", False),
    "hu": ("Magyar", "hu", False),
    "el": ("Ελληνικά", "el", False),
    "sq": ("Shqip", "sq", False),
    "sr": ("Srpski", "sr-Latn", False),
    "mk": ("Македонски", "mk", False),
    "bg": ("Български", "bg", False),
    "ru": ("Русский", "ru", False),
    "uk": ("Українська", "uk", False),
    "tr": ("Türkçe", "tr", False),
    "zh": ("简体中文", "zh-Hans", False),
    "zh-tw": ("繁體中文", "zh-Hant", False),
    "zh-hk": ("繁體中文（香港）", "zh-Hant-HK", False),
    "yue": ("粵語", "yue-Hant", False),
    "ja": ("日本語", "ja", False),
    "ko": ("한국어", "ko", False),
    "id": ("Bahasa Indonesia", "id", False),
    "vi": ("Tiếng Việt", "vi", False),
    "th": ("ไทย", "th", False),
    "my": ("မြန်မာ", "my", False),
    "tl": ("Filipino", "fil", False),
    "hi": ("हिन्दी", "hi", False),
    "bn": ("বাংলা", "bn", False),
    "he": ("עברית", "he", True),
    "ur": ("اردو", "ur", True),
    "ar": ("العربية", "ar", True),
    "fa": ("فارسی", "fa", True),
    "cs": ("Čeština", "cs", False),
    "sk": ("Slovenčina", "sk", False),
    "hr": ("Hrvatski", "hr", False),
    "bs": ("Bosanski", "bs", False),
    "sl": ("Slovenščina", "sl", False),
    "sv": ("Svenska", "sv", False),
    "da": ("Dansk", "da", False),
    "no": ("Norsk bokmål", "nb", False),
    "is": ("Íslenska", "is", False),
    "fi": ("Suomi", "fi", False),
    "lt": ("Lietuvių", "lt", False),
    "lv": ("Latviešu", "lv", False),
    "et": ("Eesti", "et", False),
    "ca": ("Català", "ca", False),
    "eu": ("Euskara", "eu", False),
    "gl": ("Galego", "gl", False),
    "cy": ("Cymraeg", "cy", False),
    "ga": ("Gaeilge", "ga", False),
    "lb": ("Lëtzebuergesch", "lb", False),
    "be": ("Беларуская", "be", False),
    "kk": ("Қазақ тілі", "kk", False),
    "ky": ("Кыргызча", "ky", False),
    "tg": ("Тоҷикӣ", "tg", False),
    "mn": ("Монгол", "mn", False),
    "uz": ("Oʻzbekcha", "uz-Latn", False),
    "tk": ("Türkmençe", "tk", False),
    "az": ("Azərbaycanca", "az", False),
    "ka": ("ქართული", "ka", False),
    "hy": ("Հայերեն", "hy", False),
    "ku": ("Kurdî (Kurmancî)", "kmr", False),
    "ckb": ("کوردی (سۆرانی)", "ckb", True),
    "ms": ("Bahasa Melayu", "ms", False),
    "km": ("ខ្មែរ", "km", False),
    "lo": ("ລາວ", "lo", False),
    "ta": ("தமிழ்", "ta", False),
    "ne": ("नेपाली", "ne", False),
    "si": ("සිංහල", "si", False),
    "bo": ("བོད་ཡིག", "bo", False),
    "sw": ("Kiswahili", "sw", False),
    "am": ("አማርኛ", "am", False),
    "ha": ("Hausa", "ha", False),
    "so": ("Soomaali", "so", False),
    "ps": ("پښتو", "ps", True),
    "ug": ("ئۇيغۇرچە", "ug", True),
}

PAGES = ["index.html", "download.html", "app.html", "architecture.html", "security.html", "roadmap.html",
         "contact.html", "privacy.html"]
# Pages whose headings sit beside their text on wide screens.
SPLIT = {"download.html", "architecture.html", "security.html", "roadmap.html", "contact.html", "privacy.html"}

# The screens of the gallery, in sections. Their captions are in strings.json.
SHOTS = [
    ["welcome", "my-code", "add-contact", "requests", "invitation", "verify"],
    ["chats", "chat", "send-file", "open-file", "emoji", "chats-dark", "contact", "disappearing", "voice", "call",
     "video-call"],
    ["privacy", "disguise", "lock"],
    ["settings", "connections", "profile", "background", "data", "check", "guide", "backup", "share-app",
     "calculator", "cover", "updates", "chats-arabic"],
]

PLACEHOLDER = re.compile(r"\{([a-z0-9_]+)\}")


def load(code):
    folder = TEXT / code
    strings = json.loads((folder / "strings.json").read_text(encoding="utf-8"))
    bodies = {page: (folder / page).read_text(encoding="utf-8") for page in PAGES}
    return strings, bodies


def available():
    """The source, and every translation with all its files."""
    found = [code for code in LANGUAGES if (TEXT / code / "strings.json").exists()
             and all((TEXT / code / page).exists() for page in PAGES)]
    assert SOURCE in found
    return found


def fill(text, values):
    def one(match):
        if match.group(1) not in values:
            raise KeyError(f"unknown placeholder {{{match.group(1)}}}")
        return values[match.group(1)]
    return PLACEHOLDER.sub(one, text)


def attribute(text):
    return html.escape(text, quote=True)


def build(out, base, facts):
    """Writes every page in every available language into out. base is the site's address or None."""
    from sitecheck import problems  # next to this file
    languages = []
    for code in available():
        found = problems(code) if code != SOURCE else []
        if found:
            print(f"{code}: left out, {len(found)} problem(s); run python3 tools/sitecheck.py {code}")
        else:
            languages.append(code)
    for code in languages:
        strings, bodies = load(code)
        folder = out if code == SOURCE else out / code
        folder.mkdir(parents=True, exist_ok=True)
        for file in PAGES:
            (folder / file).write_text(page(code, file, strings, bodies[file], languages, base, facts),
                                       encoding="utf-8")
    strings, _ = load(SOURCE)
    missing = page(SOURCE, "404.html", strings, strings["not_found"]["body"], [SOURCE], None, facts,
                   title=strings["not_found"]["title"], description=strings["not_found"]["description"])
    # Shown by the web server at any address, so its links have to start from the top of the site.
    (out / "404.html").write_text(
        missing.replace("<head>", '<head>\n  <base href="/">\n  <meta name="robots" content="noindex">', 1),
        encoding="utf-8")
    if base:
        urls = "".join(f"  <url><loc>{base}{path(code, file)}</loc></url>\n" for code in languages for file in PAGES)
        (out / "sitemap.xml").write_text(
            '<?xml version="1.0" encoding="UTF-8"?>\n'
            f'<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n{urls}</urlset>\n', encoding="utf-8")
        (out / "robots.txt").write_text(f"User-agent: *\nAllow: /\n\nSitemap: {base}sitemap.xml\n", encoding="utf-8")
    return languages


def path(code, file):
    """Where a page is, from the top of the site."""
    name = "" if file == "index.html" else file
    return name if code == SOURCE else f"{code}/{name}"


def page(code, file, strings, body, languages, base, facts, title=None, description=None):
    name, lang, rtl = LANGUAGES[code]
    up = "" if code == SOURCE or file == "404.html" else "../"

    def shot(picture, alt):
        return (f'<img src="{up}screenshots/{picture}.webp" alt="{attribute(alt)}" width="540" height="1200" '
                'loading="lazy">')

    def gallery():
        parts = []
        captions = strings["shots"]["captions"]
        for section, pictures in zip(strings["shots"]["sections"], SHOTS):
            figures = "".join(f"""
        <figure>
          {shot(picture, strings["shot_alt"].replace("{caption}", captions[picture][0]))}
          <figcaption><strong>{captions[picture][0]}</strong> {captions[picture][1]}</figcaption>
        </figure>""" for picture in pictures)
            parts.append(f"""
    <section class="wide">
      <h2>{section["title"]}</h2>
      <p class="lead">{section["lead"]}</p>
      <div class="shots">{figures}
      </div>
    </section>""")
        return "".join(parts)

    rings = f"""<svg class="rings" viewBox="0 0 640 640" role="img" aria-labelledby="rings-title">
          <title id="rings-title">{strings["rings_title"]}</title>
          <defs>
            <path id="r1" d="M56,320 A264,264 0 0 1 584,320"/>
            <path id="r2" d="M121,320 A199,199 0 0 1 519,320"/>
            <path id="r3" d="M186,320 A134,134 0 0 1 454,320"/>
          </defs>
          <circle class="ring1" cx="320" cy="320" r="304"/>
          <circle class="ring2" cx="320" cy="320" r="238"/>
          <circle class="ring3" cx="320" cy="320" r="173"/>
          <circle class="core" cx="320" cy="320" r="112"/>
          <text><textPath href="#r1" startOffset="50%">{strings["rings_network"]}</textPath></text>
          <text><textPath href="#r2" startOffset="50%">X25519 + ML-KEM-768</textPath></text>
          <text><textPath href="#r3" startOffset="50%">Double Ratchet</textPath></text>
          <image href="{up}logo.webp" x="216" y="212" width="208" height="208"/>
        </svg>"""
    alts = strings["phones"]
    values = dict(facts) | {
        "warning": f'<p class="warning">{strings["warning"]}</p>',
        "rings": rings,
        "phones": "\n        ".join(shot(picture, alts[picture]) for picture in ("chats", "chat", "connections")),
        "gallery": gallery(),
    }
    content = fill(body, values)
    if file == "privacy.html" and code != SOURCE:
        content = content.replace("</p>", f'</p>\n    <p class="note">{strings["translation_note"]}</p>', 1)
    if file in SPLIT:
        content = in_sections(content)
    if title is None:
        title, description = strings["pages"][file]["title"], strings["pages"][file]["description"]

    nav = "\n".join(
        f'        <a href="{target}"{" aria-current=\"page\"" if target == file else ""}>{strings["nav"][target]}</a>'
        for target in ("index.html", "download.html", "app.html", "architecture.html", "security.html",
                       "roadmap.html", "contact.html"))
    root = "" if file == "404.html" else up
    choices = "\n".join(
        f'            <li><a href="{(root + path(other, file if file != "404.html" else "index.html")) or "./"}" '
        f'lang="{LANGUAGES[other][1]}" hreflang="{LANGUAGES[other][1]}"'
        f'{" aria-current=\"true\"" if other == code else ""}>{LANGUAGES[other][0]}</a></li>'
        for other in languages)
    switcher = "" if len(languages) < 2 else f"""
      <details class="languages">
        <summary aria-label="{attribute(strings["language_label"])}"><span aria-hidden="true">🌐</span> {name}</summary>
        <ul>
{choices}
        </ul>
      </details>"""

    extra = ""
    if base:
        url = base + path(code, file)
        extra = (f'  <link rel="canonical" href="{url}">\n  <meta property="og:url" content="{url}">\n'
                 f'  <meta property="og:image" content="{base}social.png">\n'
                 '  <meta property="og:image:width" content="1200">\n  <meta property="og:image:height" content="630">\n'
                 '  <meta name="twitter:card" content="summary_large_image">\n')
        extra += "".join(f'  <link rel="alternate" hreflang="{LANGUAGES[other][1]}" href="{base}{path(other, file)}">\n'
                         for other in languages)
        extra += f'  <link rel="alternate" hreflang="x-default" href="{base}{path(SOURCE, file)}">\n'
    if file == "index.html" and code == SOURCE:
        extra += structured_data(base, facts, description)
    footer = fill(strings["footer"], facts)
    return f"""<!DOCTYPE html>
<html lang="{lang}"{' dir="rtl"' if rtl else ""}>
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>{title}</title>
  <meta name="description" content="{attribute(description)}">
  <meta name="theme-color" content="#16132a">
  <meta property="og:type" content="website">
  <meta property="og:site_name" content="Onion Messenger">
  <meta property="og:title" content="{attribute(title)}">
  <meta property="og:description" content="{attribute(description)}">
{extra}  <link rel="icon" href="{root}icon.png" type="image/png">
  <link rel="apple-touch-icon" href="{root}icon.png">
  <link rel="stylesheet" href="{root}style.css">
</head>
<body>
  <a class="skip" href="#content">{strings["skip"]}</a>
  <header>
    <div class="bar">
      <a class="brand" href="{root}{"" if code == SOURCE or file == "404.html" else code + "/"}index.html"><img src="{root}icon.webp" alt="" width="44" height="44">Onion Messenger</a>
      <nav aria-label="{attribute(strings["nav_label"])}">
{nav}
      </nav>{switcher}
    </div>
  </header>
  <main id="content">{content}  </main>
  <footer>
    <div class="bar">
{footer}
    </div>
  </footer>
</body>
</html>
"""


def in_sections(body):
    """Each heading beside its text, so that wide screens are used and lines stay readable."""
    head, *rest = re.split(r"(?=    <h2>)", body.strip("\n"))
    parts = [f'    <div class="page-head">{head.strip()}</div>']
    for part in rest:
        heading, text = part.split("</h2>", 1)
        parts.append(f'    <section class="split">\n{heading}</h2>\n      <div>{text.rstrip()}\n      </div>\n    </section>')
    return "\n" + "\n".join(parts) + "\n"


def structured_data(base, facts, description):
    """Facts for search engines, in a block that browsers do not run."""
    address = {"@type": "PostalAddress", "streetAddress": facts["street"], "addressLocality": "New York",
               "addressRegion": "NY", "postalCode": "10016", "addressCountry": "US"}
    data = {"@context": "https://schema.org", "@type": "SoftwareApplication", "name": "Onion Messenger",
            "applicationCategory": "CommunicationApplication", "operatingSystem": "Android 8.0 or later",
            "description": description, "license": "https://www.gnu.org/licenses/gpl-3.0.html",
            "publisher": {"@type": "Organization", "name": facts["company"], "address": address}}
    if base:
        data |= {"url": base, "image": base + "social.png", "screenshot": base + "screenshots/chat.webp"}
    return f'  <script type="application/ld+json">{json.dumps(data)}</script>\n'
