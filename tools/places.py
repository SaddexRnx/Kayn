"""Makes app/src/main/assets/useful.tsv from OpenStreetMap: the useful places of Algeria, small enough to ship.

Run:  python3 tools/places.py algeria-latest.osm.pbf useful.tsv     (needs: pip install osmium)
Data: https://download.geofabrik.de/africa/algeria.html, (c) OpenStreetMap contributors, ODbL.
"""
import re, sys
import osmium

GENDARME = re.compile(r"gendarm|درك|brigade", re.I)
# A clinic that isn't one: dentists, vets and laboratories have their own tags or names.
OTHER = re.compile(r"dent|vétér|veter|بيطر|أسنان|labo|مخبر|optic", re.I)


def kind(t):
    a, h, e = t.get("amenity"), t.get("healthcare"), t.get("emergency")
    names = " ".join(v for k, v in t.items() if k.startswith(("name", "operator", "official_name")))
    if a == "hospital" or h == "hospital":
        return "HOSPITAL"
    if a == "pharmacy" or h == "pharmacy":
        return "PHARMACY"
    if a in ("clinic", "doctors") or h in ("clinic", "centre", "doctor"):
        return None if OTHER.search(names) else "CLINIC"
    if a == "fire_station" or e in ("fire_station", "ambulance_station"):
        return "RESCUE"
    if a == "police":
        return "GENDARMERIE" if GENDARME.search(names) else "POLICE"
    if a == "fuel":
        return "FUEL"
    if h == "blood_donation" or h == "blood_bank":
        return "BLOOD"


def clean(s):
    return re.sub(r"\s+", " ", s or "").strip()[:80]


def main(source, target):
    found, seen = [], set()
    for o in osmium.FileProcessor(source).with_areas().with_filter(osmium.filter.KeyFilter("amenity", "healthcare", "emergency")):
        t = {x.k: x.v for x in o.tags}
        if any(k in t for k in ("disused", "abandoned", "demolished")):
            continue
        k = kind(t)
        if not k:
            continue
        try:
            if o.is_node():
                lat, lng = o.location.lat, o.location.lon
            elif o.is_area():
                ring = [n for n in next(iter(o.outer_rings()))]
                lat, lng = sum(n.lat for n in ring) / len(ring), sum(n.lon for n in ring) / len(ring)
            else:
                continue
        except Exception:
            continue
        ar = clean(t.get("name:ar") or (t.get("name") if re.search("[\u0600-\u06ff]", t.get("name", "")) else ""))
        fr = clean(t.get("name:fr") or t.get("name:en") or (t.get("name") if not re.search("[\u0600-\u06ff\u2d30-\u2d7f]", t.get("name", "")) else ""))
        phone = re.split("[;,/]", t.get("phone") or t.get("contact:phone") or "")[0]
        phone = re.sub(r"[^\d+]", "", phone)
        phone = phone if 3 <= len(phone.lstrip("+")) <= 14 else ""
        always = 1 if t.get("opening_hours") == "24/7" or t.get("emergency") == "yes" and k == "HOSPITAL" else 0
        # The same place is often drawn twice, as a point and as a building.
        key = (k, round(lat, 3), round(lng, 3))
        if key in seen:
            continue
        seen.add(key)
        found.append([k, round(lat, 5), round(lng, 5), fr, ar, phone, always])
    found.sort(key=lambda p: (p[0], p[1], p[2]))
    with open(target, "w", encoding="utf8") as out:
        for *p, day_and_night in found:
            out.write("\t".join([str(x).replace("\t", " ") for x in p] + ["1" if day_and_night else ""]) + "\n")
    kinds = sorted({p[0] for p in found})
    for k in kinds:
        l = [p for p in found if p[0] == k]
        print(k, len(l), "named", sum(bool(p[3] or p[4]) for p in l), "arabic", sum(bool(p[4]) for p in l), "phone", sum(bool(p[5]) for p in l), "24h", sum(p[6] for p in l))


main(*sys.argv[1:])
