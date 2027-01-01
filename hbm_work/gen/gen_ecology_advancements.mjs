#!/usr/bin/env node
// 876: a small advancement tree for the ecology content.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const NS = 'hbm1201nuclear';
const BASE = path.join(RES, 'data', NS, 'advancements', 'ecology');

function write(file, value) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
}

function advance(id, parent, icon, titleEn, titleZh, descEn, descZh) {
  const key = `${NS}.${id.replaceAll('/', '_')}`;
  const display = {
    icon: { item: icon },
    title: { translate: `advancements.${key}.title` },
    description: { translate: `advancements.${key}.description` },
    frame: parent ? 'task' : 'task',
    show_toast: true,
    announce_to_chat: true,
    hidden: false,
  };
  if (!parent) display.background = 'minecraft:textures/block/coarse_dirt.png';
  const json = {
    display,
    parent: parent ? `${NS}:ecology/${parent}` : undefined,
    criteria: {
      has_item: {
        trigger: 'minecraft:inventory_changed',
        conditions: { items: [{ items: [icon] }] },
      },
    },
    requirements: [['has_item']],
    rewards: { experience: parent ? 10 : 5 },
  };
  if (!json.parent) delete json.parent;
  write(path.join(BASE, `${id}.json`), json);
  return {
    [`advancements.${key}.title`]: titleEn,
    [`advancements.${key}.description`]: descEn,
    [`advancements.${key}.title.zh`]: titleZh,
    [`advancements.${key}.description.zh`]: descZh,
  };
}

const en = {};
const zh = {};
function add(result) {
  for (const [k, v] of Object.entries(result)) {
    if (k.endsWith('.zh')) zh[k.slice(0, -3)] = v;
    else en[k] = v;
  }
}

add(advance('root', null, `${NS}:dirt_dead`,
  'Wasteland Ecology', '废土生态',
  'Obtain dead dirt and begin the wasteland succession.', '获得死土，开始废土演替。'));
add(advance('plants', 'root', `${NS}:plant_tobacco`,
  'Mutant Flora', '变异植物',
  'Harvest a mutant plant fiber.', '收获变异植物纤维。'));
add(advance('amethyst', 'root', `${NS}:radiant_amethyst_shard`,
  'Radiant Crystal', '辐射水晶',
  'Obtain a radiant amethyst shard.', '获得辐射紫水晶碎片。'));
add(advance('sculk', 'root', `${NS}:resonant_sculk_cell`,
  'Resonant Sculk', '共振幽匿',
  'Obtain a resonant sculk cell.', '获得共振幽匿细胞。'));
add(advance('giant', 'root', `${NS}:giant_apple`,
  'Giant Harvest', '巨型收获',
  'Craft a giant apple.', '合成巨型苹果。'));
add(advance('frozen', 'root', `${NS}:frozen_oak_log`,
  'Permafrost Wood', '永冻木材',
  'Obtain frozen wood.', '获得永冻木材。'));
add(advance('sa_flame', 'root', `${NS}:sa_flame`,
  'Blue Flame', '蓝色火焰',
  'Place an SA flame.', '放置 SA 火焰。'));

function addLang(file, entries) {
  if (!fs.existsSync(file)) return;
  let text = fs.readFileSync(file, 'utf8');
  const missing = Object.entries(entries).filter(([key]) => !text.includes(`"${key}"`));
  if (missing.length === 0) return;
  const close = text.lastIndexOf('}');
  let head = text.slice(0, close).replace(/\s*$/, '');
  if (!head.endsWith('{')) head += ',';
  const body = missing.map(([key, value]) => `  ${JSON.stringify(key)}: ${JSON.stringify(value)}`)
    .join(',\n');
  fs.writeFileSync(file, `${head}\n${body}\n${text.slice(close)}`);
}

addLang(path.join(RES, 'assets', NS, 'lang/en_us.json'), en);
addLang(path.join(RES, 'assets', NS, 'lang/zh_cn.json'), zh);
console.log(`[ecology-advancements] ${Object.keys(en).length / 2} entries`);
