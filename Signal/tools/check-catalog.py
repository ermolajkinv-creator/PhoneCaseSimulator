"""Audit active album IDs, normalized model names, redirects and sourced additions."""
from collections import Counter
import csv
from pathlib import Path
import re
import unicodedata

root = Path(__file__).resolve().parents[1]
names = []
for source in ("Catalog", "AdditionalPhones", "CollectionExpansion"):
    names += re.findall(r'^\s*Phone\("((?:[^"\\]|\\.)*)"', (root / f"src/{source}.kt").read_text(), re.M)
assert len(names) == 5000
archive = list(csv.reader((root/"web/archive.tsv").open(), delimiter="\t"))
assert all(len(row) == 6 for row in archive)
names.extend(row[0] for row in archive)
redirects = dict((int(i),int(j)) for i,j in re.findall(r'^\s*(\d+) to (\d+),',
    (root/"src/MergedCards.kt").read_text(), re.M))
assert all(1 <= i <= len(names) and 1 <= j <= len(names) and j not in redirects for i,j in redirects.items())
def key(name):
    value = unicodedata.normalize("NFKC", name).casefold()
    return "".join(ch for ch in value if ch.isalnum() or ch in "+#")
active = Counter(key(n) for i,n in enumerate(names,1) if i not in redirects)
duplicates = [name for name,count in active.items() if count > 1]
assert not duplicates, duplicates
source_ids = set()
with (root/"web/verified-models.tsv").open() as f:
    for row in csv.DictReader(f, delimiter="\t"):
        i = int(row["album_id"])
        assert names[i-1] == row["model"] and i not in redirects and i not in source_ids
        assert row["source"].startswith("https://github.com/matomo-org/device-detector/blob/")
        assert re.search(r"/Tests/fixtures/[^/]+\.yml#L[1-9]\d*$", row["source"])
        assert row["cross_reference"] in {"Google Play", "TAC"} and row["device_code"].strip()
        if row["cross_reference"] == "TAC":
            assert re.fullmatch(r"[0-9]{8}", row["device_code"])
        source_ids.add(i)
print(f"{len(active)} active models, {len(redirects)} redirects, {len(source_ids)} sourced additions, {len(duplicates)} normalized duplicates.")
