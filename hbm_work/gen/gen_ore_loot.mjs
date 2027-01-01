// M4: legacy ore loot tables (drops, counts, fortune, silk touch).
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const LT=RES+'/src/main/resources/data/hbm1201resource/loot_tables/blocks';
const ORE_DATA=ROOT+'/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/ore/OreData.java';
fs.mkdirSync(LT,{recursive:true});

const ores=[...fs.readFileSync(ORE_DATA,'utf8').matchAll(/new OreInfo\("([a-z0-9_]+)"/g)].map(m=>m[1]);

// drop: {item|items:[{item,chance?}], min, max, fortune, silk, cap}
const raw=(item)=>({item,min:1,max:1,fortune:true,silk:true});
const drops={
  // Modern (1.17+) raw-ore drops: metal ores yield raw materials, silk touch keeps the block.
  ore_uranium:raw('raw_uranium'),
  ore_uranium_scorched:raw('raw_uranium'),
  ore_titanium:raw('raw_titanium'),
  ore_thorium:raw('raw_thorium'),
  ore_copper:raw('minecraft:raw_copper'),
  ore_tungsten:raw('raw_tungsten'),
  ore_aluminium:raw('raw_aluminium'),
  ore_lead:raw('raw_lead'),
  ore_schrabidium:raw('raw_schrabidium'),
  ore_beryllium:raw('raw_beryllium'),
  ore_nether_uranium:raw('raw_uranium'),
  ore_nether_uranium_scorched:raw('raw_uranium'),
  ore_nether_plutonium:raw('raw_plutonium'),
  ore_nether_tungsten:raw('raw_tungsten'),
  ore_nether_cobalt:raw('raw_cobalt'),
  ore_nether_schrabidium:raw('raw_schrabidium'),
  ore_gneiss_iron:raw('minecraft:raw_iron'),
  ore_gneiss_gold:raw('minecraft:raw_gold'),
  ore_gneiss_uranium:raw('raw_uranium'),
  ore_gneiss_uranium_scorched:raw('raw_uranium'),
  ore_gneiss_copper:raw('minecraft:raw_copper'),
  ore_gneiss_lithium:raw('raw_lithium'),
  ore_gneiss_schrabidium:raw('raw_schrabidium'),
  ore_cobalt:raw('raw_cobalt'),
  // Legacy HBM special drops (non-metal / pre-processed materials stay as-is).
  ore_fluorite:{item:'fluorite',min:2,max:4,fortune:true,silk:true},
  ore_niter:{item:'niter',min:2,max:4,fortune:true,silk:true},
  ore_sulfur:{item:'sulfur',min:2,max:4,fortune:true,silk:true},
  ore_nether_sulfur:{item:'sulfur',min:2,max:4,fortune:true,silk:true},
  ore_nether_fire:{items:[{item:'ingot_phosphorus',chance:0.1},{item:'powder_fire'}],min:1,max:1,fortune:true,silk:true},
  ore_rare:{item:'chunk_ore_rare',min:1,max:1,fortune:true,silk:true},
  ore_gneiss_rare:{item:'chunk_ore_rare',min:1,max:1,fortune:true,silk:true},
  ore_asbestos:{item:'ingot_asbestos',min:1,max:1,fortune:true,silk:true},
  ore_gneiss_asbestos:{item:'ingot_asbestos',min:1,max:1,fortune:true,silk:true},
  ore_lignite:{item:'lignite',min:1,max:1,fortune:true,silk:true},
  ore_cinnebar:{item:'cinnebar',min:1,max:1,fortune:true,silk:true},
  ore_coltan:{item:'fragment_coltan',min:1,max:1,fortune:true,silk:true},
  ore_oil:{item:'oil_tar',min:1,max:1,fortune:true,silk:false},
  ore_nether_coal:{item:'coal_infernal',min:1,max:1,fortune:true,silk:true},
  ore_nether_smoldering:{item:'powder_fire',min:1,max:1,fortune:false,silk:false},
  ore_depth_cinnebar:{item:'cinnebar',min:2,max:4,fortune:true,silk:false},
  ore_depth_zirconium:{item:'nugget_zirconium',min:2,max:3,fortune:true,silk:false},
  ore_depth_borax:{item:'powder_borax',min:1,max:1,fortune:true,silk:false},
  ore_alexandrite:{item:'gem_alexandrite',min:1,max:1,fortune:true,silk:false,cap:2},
  ore_depth_nether_neodymium:{item:'fragment_neodymium',min:2,max:3,fortune:true,silk:false},
};

const explosionDecay={function:'minecraft:explosion_decay'};
const silkCondition={condition:'minecraft:match_tool',predicate:{enchantments:[{enchantment:'minecraft:silk_touch',levels:{min:1}}]}};
const itemStack=(item,min,max,fortune,cap)=>{
  const functions=[];
  if(min!==1||max!==1) functions.push({function:'minecraft:set_count',count:{type:'minecraft:uniform',min,max}});
  if(fortune) functions.push({function:'minecraft:apply_bonus',enchantment:'minecraft:fortune',formula:'minecraft:ore_drops'});
  if(cap) functions.push({function:'minecraft:limit_count',limit:{min:0,max:cap}});
  functions.push(explosionDecay);
  const full = item.includes(':') ? item : 'hbm1201resource:' + item;
  return {type:'minecraft:item',name:full,functions};
};
const selfEntry=id=>({type:'minecraft:item',name:'hbm1201resource:'+id,functions:[explosionDecay]});
const report=[['id','drops','fortune','silk']];

function writeLoot(id, d, selfId) {
  let poolEntries;
  if (!d) {
    poolEntries = [selfEntry(selfId)];
    report.push([id, selfId, 'no', 'n/a']);
  } else {
    const children = [];
    if (d.silk) {
      children.push({ type: 'minecraft:item', name: 'hbm1201resource:' + selfId, conditions: [silkCondition], functions: [explosionDecay] });
    }
    if (d.items) {
      d.items.forEach(e => {
        const entry = itemStack(e.item, d.min, d.max, d.fortune, d.cap);
        if (e.chance !== undefined) entry.conditions = [{ condition: 'minecraft:random_chance', chance: e.chance }];
        children.push(entry);
      });
    } else {
      children.push(itemStack(d.item, d.min, d.max, d.fortune, d.cap));
    }
    poolEntries = children.length === 1 ? children : [{ type: 'minecraft:alternatives', children }];
    const names = d.items ? d.items.map(e => e.item).join('/') : d.item;
    report.push([id, names, d.fortune ? 'yes' : 'no', d.silk ? 'yes' : 'no']);
  }
  const table = { type: 'minecraft:block', pools: [{ rolls: 1, entries: poolEntries, conditions: [{ condition: 'minecraft:survives_explosion' }] }] };
  fs.writeFileSync(LT + '/' + id + '.json', JSON.stringify(table, null, 2) + '\n');
}

for (const id of ores) writeLoot(id, drops[id], id);

// Deepslate variants share the stone ore's drop spec, but silk/self-drop the deepslate block.
const dsReport = ROOT + '/hbm_work/ports/deepslate_ore_report.tsv';
let deepslate = 0;
if (fs.existsSync(dsReport)) {
  for (const line of fs.readFileSync(dsReport, 'utf8').trim().split('\n').slice(1)) {
    const [dsId, base] = line.split('\t');
    if (!ores.includes(base)) continue;
    writeLoot(dsId, drops[base], dsId);
    deepslate++;
  }
}
fs.writeFileSync(ROOT + '/hbm_work/ports/ore_loot_report.tsv', report.map(r => r.join('\t')).join('\n') + '\n');
console.log({ ores: ores.length, custom: Object.keys(drops).length, deepslate });
