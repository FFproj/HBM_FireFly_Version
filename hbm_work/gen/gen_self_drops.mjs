// Generate missing self-drop loot tables (analysis/843 X6).
// Rule: every blockstate that has an item model (i.e. a registered BlockItem) and no
// loot table gets one. Special cases: doors drop only the lower half; slabs drop two
// when double; mass_storage drops the item matching its variant state.
// Excluded: machine_part_* (SlicedMachinePartBlock has noLootTable + getDrops).
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(process.argv[2] ?? '.');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const NAMESPACES = ['hbm1201machine', 'hbm1201nuclear', 'hbm1201resource'];
const write = process.argv.includes('--write');

const walk = (d) => fs.existsSync(d)
  ? fs.readdirSync(d, { withFileTypes: true }).flatMap((e) =>
      e.isDirectory() ? walk(path.join(d, e.name)) : [path.join(d, e.name)])
  : [];

const existingLoot = new Set();
for (const ns of NAMESPACES) {
  const d = path.join(RES, 'data', ns, 'loot_tables/blocks');
  for (const f of walk(d)) existingLoot.add(`${ns}:${path.basename(f, '.json')}`);
}

const survives = { condition: 'minecraft:survives_explosion' };
const item = (name, extra = {}) => ({ type: 'minecraft:item', name, ...extra });

function selfLoot(id) {
  return { type: 'minecraft:block', pools: [{ rolls: 1, bonus_rolls: 0, entries: [item(id)], conditions: [survives] }] };
}

function doorLoot(id) {
  return {
    type: 'minecraft:block',
    pools: [{
      rolls: 1, bonus_rolls: 0,
      entries: [item(id, { conditions: [{ condition: 'minecraft:block_state_property', block: id, properties: { half: 'lower' } }] })],
      conditions: [survives],
    }],
  };
}

function slabLoot(id) {
  return {
    type: 'minecraft:block',
    pools: [{
      rolls: 1, bonus_rolls: 0,
      entries: [item(id, { functions: [{ function: 'minecraft:set_count', count: 2, conditions: [{ condition: 'minecraft:block_state_property', block: id, properties: { type: 'double' } }] }] })],
      conditions: [survives],
    }],
  };
}

function massStorageLoot(id) {
  const variants = ['wood', 'iron', 'steel', 'desh'];
  return {
    type: 'minecraft:block',
    pools: [{
      rolls: 1, bonus_rolls: 0,
      entries: variants.map((v) => item(`hbm1201machine:mass_storage_${v}`, {
        conditions: [{ condition: 'minecraft:block_state_property', block: id, properties: { variant: v } }],
      })),
      conditions: [survives],
    }],
  };
}

// True when a loot table is the trivial "drop the block item, keep on explosion" form.
function isSimpleSelfLoot(loot, id) {
  if (loot.type !== 'minecraft:block' || loot.pools?.length !== 1) return false;
  const pool = loot.pools[0];
  if (pool.rolls !== 1 || pool.entries?.length !== 1) return false;
  const e = pool.entries[0];
  return e.type === 'minecraft:item' && e.name === id && !e.functions && !e.conditions;
}

let created = 0, fixed = 0, skippedParts = 0;
const byKind = {};
for (const ns of NAMESPACES) {
  const dir = path.join(RES, 'assets', ns, 'blockstates');
  for (const f of walk(dir)) {
    if (!f.endsWith('.json')) continue;
    const name = path.basename(f, '.json');
    const id = `${ns}:${name}`;
    if (name.startsWith('machine_part_')) { skippedParts++; continue; }
    const itemModel = path.join(RES, 'assets', ns, 'models/item', `${name}.json`);
    if (!fs.existsSync(itemModel)) continue;

    const bs = JSON.parse(fs.readFileSync(f, 'utf8'));
    const props = new Set();
    for (const key of Object.keys(bs.variants ?? {})) {
      for (const pair of key.split(',')) props.add(pair.split('=')[0]);
    }
    for (const part of bs.multipart ?? []) {
      for (const key of Object.keys(part.when ?? {})) props.add(key);
    }

    let loot, kind;
    if (props.has('half') && props.has('hinge')) { loot = doorLoot(id); kind = 'door'; }
    else if (props.has('type')) { loot = slabLoot(id); kind = 'slab'; }
    else if (id === 'hbm1201machine:mass_storage') { loot = massStorageLoot(id); kind = 'mass_storage'; }
    else { loot = selfLoot(id); kind = 'self'; }

    const out = path.join(RES, 'data', ns, 'loot_tables/blocks', `${name}.json`);
    const exists = fs.existsSync(out);
    if (exists) {
      // Only repair the door/slab tables that were generated as a flat self drop.
      if (kind !== 'door' && kind !== 'slab') continue;
      let old;
      try { old = JSON.parse(fs.readFileSync(out, 'utf8')); } catch { continue; }
      if (!isSimpleSelfLoot(old, id)) continue;
      fixed++;
    } else {
      created++;
    }
    byKind[kind] = (byKind[kind] ?? 0) + 1;
    if (write) {
      fs.mkdirSync(path.dirname(out), { recursive: true });
      fs.writeFileSync(out, JSON.stringify(loot, null, 2) + '\n');
    }
  }
}

console.log(`${write ? 'created' : 'would create'}: ${created}, repaired: ${fixed} (${JSON.stringify(byKind)}), skipped machine_part_: ${skippedParts}`);
