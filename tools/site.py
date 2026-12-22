"""Writes the pages of the website, in every language of tools/site-text.

    python3 tools/site.py website [https://address.of.the.site]

With the address, pages also get what search engines and previews in other apps need in absolute
form: canonical links, links between the languages, sitemap.xml, robots.txt and the preview picture.
Without it, every link is relative and the same files work anywhere, including on an onion service.

The words are in tools/site-text (see tools/sitegen.py); this file holds the facts. English pages are
at the top of the site and every other language in a folder of its own, such as fr/.

Pictures are made smaller with cwebp (brew install webp). The results are kept next to the originals.
"""
import shutil
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
import sitegen  # noqa: E402

OUT = Path(sys.argv[1])
BASE = sys.argv[2].rstrip("/") + "/" if len(sys.argv) > 2 else None
COMPANY = "Onion Search Engine LLC"

# For a new release, change the first three. The certificate stays the same.
VERSION = "0.20.3-beta"
APK_SHA256 = "d6d21f99bdb65853650beefdc4801db8da85936191eb33f9bf4e0ab6c14ad25e"
APK_SIZE = "62 MB"
CERTIFICATE_SHA256 = "5d3c7677d043073d7c15a943c4e63682c9e7b9990921f153da6a19f844666d20"
REPOSITORY = "https://github.com/Onion-Search-Engine/onionmessenger"

FACTS = {
    "version": VERSION,
    "apk_sha256": APK_SHA256,
    "apk_size": APK_SIZE,
    "certificate_sha256": CERTIFICATE_SHA256,
    "repository": REPOSITORY,
    "release": f"{REPOSITORY}/releases/tag/v{VERSION}",
    "apk": f"{REPOSITORY}/releases/download/v{VERSION}/onion-messenger-{VERSION}.apk",
    "play": "https://play.google.com/store/apps/details?id=com.onionmessenger.app",
    "company": COMPANY,
    "street": "244 Madison Avenue #1031",
    "email": "info@onionsearchengine.com",
}


def small_pictures():
    if not shutil.which("cwebp"):
        sys.exit("cwebp is missing: brew install webp")
    for source in [OUT / "logo.png", OUT / "icon.png", *sorted((OUT / "screenshots").glob("*.png"))]:
        target = source.with_suffix(".webp")
        if not target.exists() or target.stat().st_mtime < source.stat().st_mtime:
            size = ["-resize", "96", "96"] if source.name == "icon.png" else []
            subprocess.run(["cwebp", "-quiet", "-q", "84", *size, source, "-o", target], check=True)


small_pictures()
languages = sitegen.build(OUT, BASE, FACTS)
print(f"{len(languages)} languages: {' '.join(languages)}")
