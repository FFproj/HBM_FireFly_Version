// Check model parents/textures that point into minecraft: against the actual
// client-extra.jar. Catches mistakes like minecraft:block/template_ladder, which
// do not exist in 1.20.1 and make the client log "Unable to load model".
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const ROOT = path.resolve(process.argv[2] ?? '.');
const JAR = process.argv[3] ?? 'C:/Users/Administrator/.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client-extra.jar';
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const NS = ['hbm1201machine', 'hbm1201nuclear', 'hbm1201resource'];

if (!fs.existsSync(JAR)) {
  console.error(`client-extra.jar not found: ${JAR}`);
  process.exit(2);
}
const listing = execFileSync('unzip', ['-l', JAR], { encoding: 'utf8', maxBuffer: 64 * 1024 * 1024 });
const models = new Set();
const textures = new Set();
for (const m of listing.matchAll(/assets\/minecraft\/models\/(\S+)\.json/g)) models.add(m[1]);
for (const m of listing.matchAll(/assets\/minecraft\/textures\/(\S+)\.png/g)) textures.add(m[1]);

const walk = (d) => fs.existsSync(d)
  ? fs.readdirSync(d, { withFileTypes: true }).flatMap((e) =>
      e.isDirectory() ? walk(path.join(d, e.name)) : [path.join(d, e.name)])
  : [];

const bad = [];
for (const ns of NS) {
  for (const f of walk(path.join(RES, 'assets', ns, 'models'))) {
    if (!f.endsWith('.json')) continue;
    let m;
    try { m = JSON.parse(fs.readFileSync(f, 'utf8')); } catch { continue; }
    const file = path.relative(RES, f);
    if (typeof m.parent === 'string' && !m.parent.startsWith('builtin/')) {
      const p = m.parent.includes(':') ? m.parent : `minecraft:${m.parent}`;
      const [pns, pn] = p.split(':');
      if (pns === 'minecraft' && !models.has(pn)) bad.push(`${file}: parent ${m.parent}`);
    }
    for (const [k, v] of Object.entries(m.textures ?? {})) {
      if (typeof v !== 'string' || v.startsWith('#')) continue;
      let t = v.includes(':') ? v : `minecraft:${v}`;
      const [tns, tn] = t.split(':');
      if (tns === 'minecraft' && !textures.has(tn)) bad.push(`${file}: texture ${k}=${v}`);
    }
  }
}

console.log(`vanilla models=${models.size} textures=${textures.size} missing refs=${bad.length}`);
for (const b of bad.slice(0, 40)) console.log('  ' + b);
process.exit(bad.length ? 1 : 0);
