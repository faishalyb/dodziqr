#!/usr/bin/env python3
"""Ekstraksi bacaan dzikir dari docs/*.html menjadi JSON untuk aplikasi.

Teks Arab dan terjemahan disalin apa adanya dari dokumen sumber: tidak ada
normalisasi Unicode, tidak ada penghapusan harakat. Satu-satunya perubahan
adalah merapikan spasi/baris baru menjadi satu spasi.

Setiap kali dijalankan, hasil ekstraksi diverifikasi terhadap sumbernya:
  1. Jumlah setiap karakter Arab (huruf, harakat, tanda waqaf, ﷺ, dll.) di
     JSON harus sama persis dengan di dokumen sumber.
  2. Setiap teks di JSON (Arab, terjemahan, catatan) harus muncul utuh di
     dokumen sumber.
Jika struktur HTML tidak dikenali, skrip berhenti dengan error alih-alih
menebak.

Pemakaian:
  python3 tools/extract_dzikir.py          # tulis ulang file JSON
  python3 tools/extract_dzikir.py --check  # gagal jika JSON belum diperbarui
"""

import html
import json
import re
import sys
from collections import Counter
from html.parser import HTMLParser
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets" / "dzikir"

# (file sumber, id kategori, file keluaran). Sumber yang belum ada dilewati.
SOURCES = [
    ("docs/dzikir-setelah-shalat-fardhu.html", "setelah-shalat", "setelah-shalat.json"),
    ("docs/dzikir-pagi.html", "pagi", "pagi.json"),
    ("docs/dzikir-petang.html", "petang", "petang.json"),
]

SCHEMA_VERSION = 1

ARABIC_CHAR = re.compile(
    "[؀-ۿݐ-ݿࢠ-ࣿﭐ-﷿ﹰ-﻿]"
)

WAKTU_SHALAT = ["shubuh", "dzuhur", "ashar", "maghrib", "isya"]

VOID_TAGS = {"br", "meta", "img", "hr", "input", "link", "wbr"}


class ExtractError(Exception):
    pass


# ---------------------------------------------------------------------------
# DOM mini (html.parser bawaan Python, tanpa dependensi luar)
# ---------------------------------------------------------------------------

class Node:
    def __init__(self, tag, attrs, parent=None):
        self.tag = tag
        self.attrs = dict(attrs)
        self.parent = parent
        self.children = []  # campuran Node dan str

    @property
    def classes(self):
        return set((self.attrs.get("class") or "").split())

    def has_class(self, *names):
        return all(n in self.classes for n in names)

    def elements(self):
        return [c for c in self.children if isinstance(c, Node)]

    def find_all(self, pred):
        out = []
        for c in self.elements():
            if pred(c):
                out.append(c)
            out.extend(c.find_all(pred))
        return out

    def find(self, pred):
        found = self.find_all(pred)
        return found[0] if found else None

    def describe(self):
        cls = self.attrs.get("class")
        return "<%s%s>" % (self.tag, ' class="%s"' % cls if cls else "")


class TreeBuilder(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.root = Node("#root", [])
        self.cur = self.root

    def handle_starttag(self, tag, attrs):
        node = Node(tag, attrs, self.cur)
        self.cur.children.append(node)
        if tag not in VOID_TAGS:
            self.cur = node

    def handle_startendtag(self, tag, attrs):
        self.cur.children.append(Node(tag, attrs, self.cur))

    def handle_endtag(self, tag):
        if tag in VOID_TAGS:
            return
        node = self.cur
        while node is not self.root and node.tag != tag:
            node = node.parent
        if node is self.root:
            raise ExtractError("Tag penutup </%s> tanpa pembuka" % tag)
        self.cur = node.parent

    def handle_data(self, data):
        self.cur.children.append(data)


def parse_html(text):
    builder = TreeBuilder()
    builder.feed(text)
    builder.close()
    return builder.root


# ---------------------------------------------------------------------------
# Helper teks
# ---------------------------------------------------------------------------

def norm_ws(s):
    return re.sub(r"\s+", " ", s).strip()


def raw_text(node, skip=lambda n: False):
    parts = []
    for c in node.children:
        if isinstance(c, str):
            parts.append(c)
        elif c.tag == "br":
            parts.append("\n")
        elif not skip(c):
            parts.append(raw_text(c, skip))
    return "".join(parts)


def text(node, skip=lambda n: False):
    return norm_ws(raw_text(node, skip))


def inline_html(node, skip=lambda n: False):
    """Serialisasi isi node; hanya <b>, <i>, <br> yang dipertahankan."""

    def walk(n):
        parts = []
        for c in n.children:
            if isinstance(c, str):
                parts.append(html.escape(c, quote=False))
            elif skip(c):
                continue
            elif c.tag == "br":
                parts.append("<br>")
            elif c.tag in ("b", "i"):
                parts.append("<%s>%s</%s>" % (c.tag, walk(c), c.tag))
            elif c.tag == "span" and not c.classes:
                parts.append(walk(c))
            else:
                raise ExtractError(
                    "Elemen %s di dalam teks catatan belum didukung" % c.describe()
                )
        return "".join(parts)

    s = norm_ws(walk(node))
    s = re.sub(r"\s*<br>\s*", "<br>", s)
    # Rapikan spasi yang terjebak di dalam/di luar tag.
    s = re.sub(r"<(b|i)>\s+", r" <\1>", s)
    s = re.sub(r"\s+</(b|i)>", r"</\1> ", s)
    return norm_ws(s)


def html_to_plain(s):
    return norm_ws(html.unescape(re.sub(r"<br>", "\n", re.sub(r"</?(b|i)>", "", s))))


def parse_jumlah(label):
    m = re.search(r"(\d+)\s*[x×]", label)
    if not m:
        raise ExtractError("Tidak bisa membaca jumlah dari %r" % label)
    return int(m.group(1))


def waktu_dari_label(label):
    if not label:
        return []
    lower = label.lower()
    found = [(lower.index(w), w) for w in WAKTU_SHALAT if w in lower]
    return [w for _, w in sorted(found)]


# ---------------------------------------------------------------------------
# Ekstraksi
# ---------------------------------------------------------------------------

def new_bacaan(arab):
    return {"arab": arab, "terjemah": None, "jumlah": None, "keteranganJumlah": None}


def set_jumlah(bacaan, label):
    if bacaan["jumlah"] is not None:
        raise ExtractError("Jumlah ganda untuk bacaan %r" % bacaan["arab"])
    bacaan["jumlah"] = parse_jumlah(label)
    bacaan["keteranganJumlah"] = label


def extract_dzikir_item(item):
    head = item.find(lambda n: n.has_class("head"))
    nomor = int(text(head.find(lambda n: n.has_class("num"))))
    label_node = head.find(lambda n: n.has_class("label"))
    label = text(label_node) if label_node else None

    bacaan = []
    catatan = None
    pending_tr = []  # bacaan yang menunggu terjemahan

    for el in item.elements():
        if el.has_class("head"):
            continue
        if el.has_class("box", "ar"):
            counts = el.find_all(lambda n: n.has_class("count"))
            bas = el.find(lambda n: n.has_class("basmalah"))
            b = new_bacaan(text(el, skip=lambda n: n.has_class("count") or n.has_class("basmalah")))
            if bas is not None:
                # Basmalah di blok tersendiri (mis. surah pendek) — disimpan terpisah agar
                # tidak menempel ke ayat pertama saat teks diratakan.
                b["basmalah"] = text(bas)
            b["_jumlahDalamTeks"] = [parse_jumlah(text(c)) for c in counts]
            bacaan.append(b)
            pending_tr = [b]
        elif el.has_class("box"):
            tasbih = el.find(lambda n: n.has_class("tasbih"))
            if tasbih is None:
                raise ExtractError("Box non-Arab tanpa .tasbih di item %d" % nomor)
            pending_tr = []
            for t in tasbih.elements():
                if t.has_class("ar"):
                    b = new_bacaan(text(t))
                    bacaan.append(b)
                    pending_tr.append(b)
                elif t.has_class("badge"):
                    set_jumlah(pending_tr[-1], text(t))
                else:
                    raise ExtractError("Elemen tasbih tak dikenal %s" % t.describe())
        elif el.has_class("tr"):
            lines = [norm_ws(x) for x in raw_text(el).split("\n") if x.strip()]
            if len(lines) != len(pending_tr):
                raise ExtractError(
                    "Item %d: %d baris terjemahan untuk %d bacaan"
                    % (nomor, len(lines), len(pending_tr))
                )
            for b, line in zip(pending_tr, lines):
                # Terjemahan tasbih memuat penanda "[Dibaca 33x]" -> pindahkan ke jumlah.
                m = re.match(r"^(.*?)\s*\[(Dibaca[^\]]*)\]$", line)
                if m:
                    line = m.group(1)
                    if b["jumlah"] is None:
                        set_jumlah(b, m.group(2))
                    elif parse_jumlah(m.group(2)) != b["jumlah"]:
                        raise ExtractError("Item %d: jumlah tidak konsisten" % nomor)
                b["terjemah"] = line
        elif el.has_class("badge"):
            if not pending_tr:
                raise ExtractError("Item %d: badge tanpa bacaan" % nomor)
            set_jumlah(pending_tr[-1], text(el))
        elif el.has_class("note"):
            catatan = inline_html(el)
        else:
            raise ExtractError("Item %d: elemen tak dikenal %s" % (nomor, el.describe()))

    for b in bacaan:
        dalam_teks = b.pop("_jumlahDalamTeks", [])
        for j in dalam_teks:
            if j != b["jumlah"]:
                raise ExtractError(
                    "Item %d: jumlah di teks (%d) beda dengan badge (%s)"
                    % (nomor, j, b["jumlah"])
                )
        if not b["arab"] or not b["terjemah"]:
            raise ExtractError("Item %d: bacaan tanpa teks Arab/terjemahan" % nomor)

    return {
        "jenis": "dzikir",
        "nomor": nomor,
        "label": label,
        "waktuShalat": waktu_dari_label(label),
        "bacaan": bacaan,
        "catatanHtml": catatan,
    }


def extract_surah_group(item):
    petunjuk = None
    catatan = None
    for el in item.elements():
        if el.has_class("para"):
            # Lewati keterangan "(Teks lengkap ada di Lampiran.)": di aplikasi
            # teks surah ditampilkan langsung di bagian ini.
            petunjuk = inline_html(el, skip=lambda n: n.tag == "span" and "style" in n.attrs)
        elif el.has_class("note"):
            catatan = inline_html(el)
        else:
            raise ExtractError("Elemen tak dikenal di grup surah %s" % el.describe())
    return {
        "jenis": "surah",
        "petunjukHtml": petunjuk,
        "catatanHtml": catatan,
        "surah": [],  # diisi dari lampiran
    }


def extract_penjelasan(warn):
    segmen = []
    buf = Node("#buf", [])

    def flush():
        if any(isinstance(c, str) and c.strip() or isinstance(c, Node) for c in buf.children):
            segmen.append({"tipe": "teks", "html": inline_html(buf)})
        buf.children = []

    for c in warn.children:
        if isinstance(c, Node) and c.has_class("ar"):
            flush()
            segmen.append({"tipe": "arab", "teks": text(c)})
        else:
            buf.children.append(c)
    flush()
    return {"jenis": "penjelasan", "segmen": segmen}


def extract_appendix(appendix):
    sub = appendix.find(lambda n: n.tag == "p" and n.has_class("sub"))
    jumlah = parse_jumlah(re.search(r"dibaca\s*\d+\s*x", text(sub), re.I).group(0))
    out = []
    for s in appendix.find_all(lambda n: n.has_class("surah")):
        judul = text(s.find(lambda n: n.tag == "h3"))
        box = s.find(lambda n: n.has_class("box", "ar"))
        bas = box.find(lambda n: n.has_class("basmalah"))
        out.append({
            "judul": judul,
            "basmalah": text(bas) if bas else None,
            "arab": text(box, skip=lambda n: n.has_class("basmalah")),
            "jumlah": jumlah,
        })
    return out


def extract(source_text, kategori_id, source_rel):
    root = parse_html(source_text)
    title = text(root.find(lambda n: n.tag == "title"))
    body = root.find(lambda n: n.tag == "body")

    sumber = None
    konten = []
    lampiran = None

    for el in body.elements():
        if el.tag == "h1":
            continue
        if el.tag == "p" and el.has_class("sub"):
            sumber = text(el)
        elif el.has_class("item"):
            if el.find(lambda n: n.has_class("num")):
                konten.append(extract_dzikir_item(el))
            else:
                konten.append(extract_surah_group(el))
        elif el.has_class("warn"):
            konten.append(extract_penjelasan(el))
        elif el.tag == "p" and el.has_class("para"):
            konten.append({"jenis": "paragraf", "html": inline_html(el)})
        elif el.has_class("appendix"):
            lampiran = extract_appendix(el)
        else:
            raise ExtractError("Elemen tingkat atas tak dikenal %s" % el.describe())

    groups = [k for k in konten if k["jenis"] == "surah"]
    if lampiran:
        if len(groups) != 1:
            raise ExtractError("Lampiran surah ada, tapi grup surah = %d" % len(groups))
        groups[0]["surah"] = lampiran
    elif groups:
        raise ExtractError("Grup surah tanpa lampiran teks surah")

    nomor = [k["nomor"] for k in konten if k["jenis"] == "dzikir"]
    if nomor != list(range(1, len(nomor) + 1)):
        raise ExtractError("Nomor dzikir tidak berurutan: %s" % nomor)

    data = {
        "skemaVersi": SCHEMA_VERSION,
        "id": kategori_id,
        "judul": title,
        "sumber": sumber,
        "dibuatDari": source_rel,
        "konten": konten,
    }
    verify(data, body)
    return data


# ---------------------------------------------------------------------------
# Verifikasi
# ---------------------------------------------------------------------------

TEXT_FIELDS = {"arab", "terjemah", "basmalah", "teks", "judul", "label", "keteranganJumlah", "sumber"}
HTML_FIELDS = {"catatanHtml", "petunjukHtml", "html"}


def json_strings(obj, key=None):
    """Semua teks konten di JSON, dalam bentuk teks polos."""
    if isinstance(obj, dict):
        for k, v in obj.items():
            yield from json_strings(v, k)
    elif isinstance(obj, list):
        for v in obj:
            yield from json_strings(v, key)
    elif isinstance(obj, str):
        if key in TEXT_FIELDS:
            yield obj
        elif key in HTML_FIELDS:
            yield html_to_plain(obj)


def verify(data, body):
    source_plain = text(body)

    # 1. Setiap teks di JSON harus ada utuh di sumber.
    for s in json_strings(data["konten"]):
        if s not in source_plain:
            raise ExtractError("Teks tidak ditemukan di sumber:\n  %r" % s)

    # 2. Inventaris karakter Arab harus identik.
    src = Counter(ARABIC_CHAR.findall(source_plain))
    out = Counter()
    for s in json_strings(data["konten"]):
        out.update(ARABIC_CHAR.findall(s))
    if src != out:
        missing = src - out
        extra = out - src
        raise ExtractError(
            "Karakter Arab tidak cocok dengan sumber.\n  hilang: %s\n  berlebih: %s"
            % (
                {"U+%04X" % ord(c): n for c, n in missing.items()},
                {"U+%04X" % ord(c): n for c, n in extra.items()},
            )
        )


# ---------------------------------------------------------------------------
# CLI
# ---------------------------------------------------------------------------

def render(data):
    return json.dumps(data, ensure_ascii=False, indent=2) + "\n"


def main(argv):
    check = "--check" in argv
    stale = []
    for source_rel, kategori_id, out_name in SOURCES:
        src = ROOT / source_rel
        if not src.exists():
            print("lewati  %s (belum ada)" % source_rel)
            continue
        data = extract(src.read_text(encoding="utf-8"), kategori_id, source_rel)
        out_path = ASSETS / out_name
        content = render(data)
        rel_out = out_path.relative_to(ROOT)
        if check:
            current = out_path.read_text(encoding="utf-8") if out_path.exists() else None
            if current != content:
                stale.append(str(rel_out))
            else:
                print("ok      %s" % rel_out)
        else:
            out_path.parent.mkdir(parents=True, exist_ok=True)
            out_path.write_text(content, encoding="utf-8")
            n = sum(1 for k in data["konten"] if k["jenis"] == "dzikir")
            print("tulis   %s (%d dzikir bernomor, terverifikasi)" % (rel_out, n))
    if stale:
        print("JSON belum diperbarui, jalankan: python3 tools/extract_dzikir.py")
        for s in stale:
            print("  - %s" % s)
        return 1
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main(sys.argv[1:]))
    except ExtractError as e:
        print("GAGAL: %s" % e, file=sys.stderr)
        sys.exit(2)
