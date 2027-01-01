import json, re, io, os, sys, collections

ROOT = r"C:\Users\Administrator\Desktop\HBM-1.20.1重置方案"
OLD = os.path.join(ROOT, "_old-hbm-src", "Hbm-s-Nuclear-Tech-GIT-master", "src", "main", "resources", "assets", "hbm", "lang")

def read_lang(p):
    d = {}
    with io.open(p, encoding="utf-8", errors="replace") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#") or "=" not in line:
                continue
            k, v = line.split("=", 1)
            d[k.strip()] = v.strip()
    return d

def read_json(p):
    with io.open(p, encoding="utf-8") as f:
        return json.load(f)

def norm(s):
    return re.sub(r"[^a-z0-9]", "", s.lower())

CATS = {"tile": "block"}

def split_key(k, old):
    parts = k.split(".", 2)
    if old:
        if len(parts) < 2: return None, None
        cat = parts[0]
        cat = CATS.get(cat, cat)
        name = parts[1]
        for suffix in (".name", ".desc"):
            if name.endswith(suffix):
                name = name[:-len(suffix)]
        return cat, norm(name)
    else:
        # block.hbm1201machine.rbmk_rod
        if len(parts) < 3: return None, None
        return parts[0], norm(parts[2])

old_en = read_lang(os.path.join(OLD, "en_US.lang"))
old_zh = read_lang(os.path.join(OLD, "zh_CN.lang"))
old_idx = {}
for k, v in old_en.items():
    cat, name = split_key(k, True)
    if cat and name:
        old_idx.setdefault((cat, name), []).append(k)

modules = {
 "machine": "hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/lang",
 "nuclear": "hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201nuclear/lang",
 "resource": "hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/lang",
 "core": "hbm1.20.1_core/hbm1201core/src/main/resources/assets/fireflytechcore/lang",
}
report = []
missing_zh = collections.Counter()
diff_en = []
diff_zh = []
ascii_zh = []
matched = 0
for mod, d in modules.items():
    en = read_json(os.path.join(ROOT, d, "en_us.json"))
    zh = read_json(os.path.join(ROOT, d, "zh_cn.json"))
    for k in en:
        if k not in zh:
            missing_zh[mod] += 1
    for k, zv in zh.items():
        if k in en and zv.strip() and not re.search(r"[\u4e00-\u9fff]", zv) and re.search(r"[A-Za-z]", zv):
            ascii_zh.append((mod, k, zv[:60]))
    for k, ev in en.items():
        cat, name = split_key(k, False)
        if not cat or not name: continue
        cands = old_idx.get((cat, name))
        if not cands: continue
        ok = cands[0]
        matched += 1
        oe = old_en.get(ok)
        oz = old_zh.get(ok)
        if oe is not None and ev.strip() != oe.strip():
            diff_en.append((mod, k, ok, ev[:49], oe[:49]))
        if oz is not None and k in zh and zh[k].strip() != oz.strip():
            diff_zh.append((mod, k, ok, zh[k][:49], oz[:49]))
print("matched", matched, "old_en", len(old_en), "old_zh", len(old_zh))
print("missing_zh", dict(missing_zh), "ascii_zh", len(ascii_zh))
print("diff_en", len(diff_en), "diff_zh", len(diff_zh))
out = os.path.join(ROOT, "hbm_work", "audit", "lang")
for name, rows, hdr in (("missing_zh.tsv", [(m,k) for m,c in missing_zh.items() for k in []], ""),):
    pass
with io.open(os.path.join(out, "diff_en.tsv"), "w", encoding="utf-8") as f:
    for r in diff_en: f.write("\t".join(r) + "\n")
with io.open(os.path.join(out, "diff_zh.tsv"), "w", encoding="utf-8") as f:
    for r in diff_zh: f.write("\t".join(r) + "\n")
with io.open(os.path.join(out, "ascii_zh.tsv"), "w", encoding="utf-8") as f:
    for r in ascii_zh: f.write("\t".join(r) + "\n")
with io.open(os.path.join(out, "missing_zh.tsv"), "w", encoding="utf-8") as f:
    for mod, d in modules.items():
        en = read_json(os.path.join(ROOT, d, "en_us.json"))
        zh = read_json(os.path.join(ROOT, d, "zh_cn.json"))
        for k in en:
            if k not in zh: f.write(mod + "\t" + k + "\n")
print("written to", out)
