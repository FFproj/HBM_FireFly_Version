// Press-family stamps: flat/plate/wire/circuit in 6 materials + 4 calibers (+ desh variants).
// Old source: ModItems stamp_* registrations (ItemStamp durability + StampType).
import fs from 'node:fs';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine';
const BD = RES + '/src/main/resources/assets/hbm1201resource';
const ITEM_TEX = 'C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/items';
const LANG = 'C:/Users/Administrator/hbm_jar_x/assets/hbm/lang';

function readLang(file) {
  const map = {};
  for (const line of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
    const m = line.match(/^item\.([a-zA-Z0-9_.]+)\.name=(.*)$/);
    if (m) map[m[1]] = m[2].trim();
  }
  return map;
}
const enOld = readLang(LANG + '/en_US.lang');
const zhOld = readLang(LANG + '/zh_CN.lang');

const entries = [];
const add = (id, type, durability, texture) => {
  entries.push({
    id, type, durability: durability, texture,
    en: enOld[id] || id, zh: zhOld[id] || enOld[id] || id
  });
};

const mats = [
  ['stone', 32], ['iron', 64], ['steel', 192],
  ['titanium', 256], ['obsidian', 512], ['desh', 0]
];
for (const [mat, durability] of mats) {
  for (const type of ['flat', 'plate', 'wire', 'circuit']) {
    const id = `stamp_${mat}_${type}`;
    add(id, type.toUpperCase(), durability, id);
  }
}
const calibers = [
  ['stamp_357', 'C357', 'stamp_357'],
  ['stamp_44', 'C44', 'stamp_44'],
  ['stamp_9', 'C9', 'stamp_9'],
  ['stamp_50', 'C50', 'stamp_50'],
  ['stamp_desh_357', 'C357', 'stamp_357_desh'],
  ['stamp_desh_44', 'C44', 'stamp_44_desh'],
  ['stamp_desh_9', 'C9', 'stamp_9_desh'],
  ['stamp_desh_50', 'C50', 'stamp_50_desh']
];
for (const [id, type, texture] of calibers) {
  add(id, type, id.startsWith('stamp_desh_') ? 0 : 1000, texture);
}

for (const d of ['models/item', 'textures/item']) fs.mkdirSync(BD + '/' + d, { recursive: true });
const en = JSON.parse(fs.readFileSync(BD + '/lang/en_us.json', 'utf8'));
const zh = JSON.parse(fs.readFileSync(BD + '/lang/zh_cn.json', 'utf8'));
const report = [['id', 'type', 'durability', 'texture', 'en', 'zh'].join('\t')];
for (const e of entries) {
  const src = `${ITEM_TEX}/${e.texture}.png`;
  if (!fs.existsSync(src)) throw new Error(`missing texture ${src} for ${e.id}`);
  fs.copyFileSync(src, `${BD}/textures/item/${e.id}.png`);
  fs.writeFileSync(`${BD}/models/item/${e.id}.json`,
    JSON.stringify({ parent: 'minecraft:item/generated', textures: { layer0: `hbm1201resource:item/${e.id}` } }, null, 2) + '\n');
  en[`item.hbm1201resource.${e.id}`] = e.en;
  zh[`item.hbm1201resource.${e.id}`] = e.zh;
  report.push([e.id, e.type, e.durability, e.texture, e.en, e.zh].join('\t'));
}
fs.writeFileSync(BD + '/lang/en_us.json', JSON.stringify(en, null, 2) + '\n');
fs.writeFileSync(BD + '/lang/zh_cn.json', JSON.stringify(zh, null, 2) + '\n');

const esc = s => s.replace(/\\/g, '\\\\').replace(/"/g, '\\"');
const data = `package org.ffp.hbm1201resource.common.item;

import java.util.List;

/** Generated press-family stamps — do not edit by hand. */
public final class LegacyStampData {

    public record Info(String id, String name, StampType type, int durability) {}

    public static final List<Info> ALL = List.of(
${entries.map(e => `        new Info("${e.id}", "${esc(e.en)}", StampType.${e.type}, ${e.durability})`).join(',\n')}
    );

    private LegacyStampData() {}
}
`;
fs.writeFileSync(RES + '/src/main/java/org/ffp/hbm1201resource/common/item/LegacyStampData.java', data);
fs.writeFileSync(ROOT + '/hbm_work/ports/stamps_report.tsv', report.join('\n') + '\n');
console.log({ total: entries.length });
