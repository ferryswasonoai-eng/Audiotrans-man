#!/usr/bin/env python3
"""Menambah step ke Zia dari berkas teks ringkas. Format: .claude/skills/zia-add-lessons/SKILL.md"""
import random
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java/com/ferry/zia"
PER_FILE = 19  # batas aman 64 KB per metode JVM


def parse(path):
    out = []
    for no, line in enumerate(Path(path).read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip():
            continue
        kind, parts = line[0], line[2:].split("|")
        bad = lambda why: sys.exit(f"{path}:{no}: {why}: {line}")
        if kind == "#":
            if len(parts) != 3: bad("judul butuh 3 bagian")
            out.append(dict(head=parts, v=[], d=[], q=[]))
            continue
        if not out: bad("harus diawali baris '#'")
        if kind == "v":
            if len(parts) != 3: bad("kosakata butuh 3 bagian")
            out[-1]["v"].append(parts)
        elif kind in "zb":
            if len(parts) != 1: bad("dialog tidak boleh memuat '|'")
            out[-1]["d"].append(("Zia" if kind == "z" else "Ben", parts[0]))
        elif kind == "q":
            if len(parts) != 5 or len(set(parts[1:])) != 4: bad("soal butuh 4 pilihan berbeda")
            out[-1]["q"].append(parts)
        else:
            bad("awalan tidak dikenal")
    for l in out:
        if len(l["v"]) != 8 or len(l["q"]) != 5 or len(l["d"]) < 5:
            sys.exit(f"{l['head'][1]}: butuh 8 kosakata, 5 soal, dan minimal 5 baris dialog")
    return out


def esc(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'


def render(n, l):
    rnd = random.Random(n)  # hasil sama setiap kali dijalankan
    s = f"    Lesson(\n        {n}, {', '.join(map(esc, l['head']))},\n        vocab = listOf(\n"
    s += "".join(f"            Vocab({', '.join(map(esc, v))}),\n" for v in l["v"])
    s += "        ),\n        dialogue = listOf(\n"
    s += "".join(f"            Line({esc(a)}, {esc(b)}),\n" for a, b in l["d"])
    s += "        ),\n        quiz = listOf(\n"
    pos = [0, 1, 2, 3, rnd.randrange(4)]
    rnd.shuffle(pos)
    for q, a in zip(l["q"], pos):
        opts = q[2:]
        rnd.shuffle(opts)
        opts.insert(a, q[1])
        s += f"            Question({esc(q[0])}, listOf({', '.join(map(esc, opts))}), {a}),\n"
    return s + "        ),\n    ),\n"


def main():
    if len(sys.argv) != 2:
        sys.exit("pakai: add_lessons.py <berkas.txt>")
    new = parse(sys.argv[1])
    if not new:
        sys.exit("berkas kosong")
    old = "".join(p.read_text(encoding="utf-8") for p in sorted(SRC.glob("Data*.kt")))
    found = re.findall(r'Lesson\(\s*(\d+), "[^"]*", "((?:[^"\\]|\\.)*)"', old)
    last = max(int(n) for n, _ in found)
    if len(found) != last:
        sys.exit(f"data lama tidak utuh: {len(found)} step, nomor terakhir {last}")
    titles = [t for _, t in found] + [esc(l["head"][1])[1:-1] for l in new]
    dup = {t for t in titles if titles.count(t) > 1}
    if dup:
        sys.exit(f"judul sudah ada: {dup}")

    data = SRC / "Data.kt"
    text = data.read_text(encoding="utf-8").rstrip()
    readme = ROOT / "README.md"
    doc = readme.read_text(encoding="utf-8")
    row = re.search(rf"^\| {last} \|.*$", doc, re.M)
    if "val lessons: List<Lesson> =" not in text or not row:
        sys.exit("Data.kt atau README.md tidak sesuai pola yang diharapkan")

    for i in range(0, len(new), PER_FILE):
        part = new[i:i + PER_FILE]
        a, b = last + 1 + i, last + i + len(part)
        body = "".join(render(a + j, l) for j, l in enumerate(part))
        (SRC / f"Data{a:03d}.kt").write_text(
            f"package com.ferry.zia\n\ninternal val lessons{a}to{b} = listOf(\n{body})\n", encoding="utf-8")
        text += f" +\n        lessons{a}to{b}"
    data.write_text(text + "\n", encoding="utf-8")

    total = last + len(new)
    rows = "".join(f"\n| {last + 1 + j} | {l['head'][1]} | {l['head'][2]} |" for j, l in enumerate(new))
    doc = doc[:row.end()] + rows + doc[row.end():]
    readme.write_text(doc.replace(f"### {last} Step kursus", f"### {total} Step kursus"), encoding="utf-8")
    print(f"Step {last + 1}–{total} ditambahkan.")


if __name__ == "__main__":
    main()
