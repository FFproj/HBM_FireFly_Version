// M2 legacy content: crystals, powders, dust, chunks, scraps (flat parts).
// Source of truth: hbm_work/ports/old_items.tsv + old ModItems metadata variants.
// 1.20.1 has no item metadata, so every old variant becomes its own registry id.
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const OLD_ITEMS=ROOT+'/hbm_work/ports/old_items.tsv';
const OLD_MATERIALS=ROOT+'/hbm_work/ports/old_materials.tsv';
const M1_REPORT=ROOT+'/hbm_work/ports/legacy_m1_report.tsv';
const OLD_TEX='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/items';
const OLD_LANG='C:/Users/Administrator/hbm_jar_x/assets/hbm/lang';

const readLang=file=>{
  const map={};
  for(const line of fs.readFileSync(file,'utf8').split(/\r?\n/)){
    const m=line.match(/^item\.([a-zA-Z0-9_.]+)\.name=(.*)$/);
    if(m) map[m[1]]=m[2].trim();
  }
  return map;
};
const enOld=readLang(OLD_LANG+'/en_US.lang');
const zhOld=readLang(OLD_LANG+'/zh_CN.lang');

const old=fs.readFileSync(OLD_ITEMS,'utf8').trim().split('\n').slice(1).map(l=>l.split('\t'));
const matRows=fs.readFileSync(OLD_MATERIALS,'utf8').trim().split('\n').slice(1);
const prefix={FRAGMENT:'fragment',DUST:'powder',DUSTTINY:'dust_tiny',NUGGET:'nugget',WIRE:'wire',BOLT:'bolt',BILLET:'billet',INGOT:'ingot',GEM:'gem',CRYSTAL:'crystal',PLATE:'plate',CASTPLATE:'plate_cast',WELDEDPLATE:'plate_welded',SHELL:'shell',PIPE:'pipe',DENSEWIRE:'wire_dense',BLOCK:'block'};

// Every id that already exists in the resource module (autogen materials + hand-written + M1).
const existing=new Set(['raw_uranium','raw_thorium','dust_uranium','dust_thorium','ingot_uranium','ingot_thorium','steel_ingot','steel_plate','iron_plate','copper_plate','copper_wire']);
for(const r of matRows){
  const c=r.split('\t'); const id=c[0], shapes=c[6];
  if(!shapes) continue;
  for(const s of shapes.split('+')) existing.add(prefix[s]+'_'+id);
}
for(const line of fs.readFileSync(M1_REPORT,'utf8').trim().split('\n').slice(1)) existing.add(line.split('\t')[0]);

const isFlatM2=r=>!existing.has(r[0]) && (
  r[0].startsWith('crystal_') ||
  (r[0].startsWith('powder_') && r[0]!=='powder_ash' && r[0]!=='powder_tetraneutronium') ||
  r[0]==='dust' || r[0]==='dust_tiny' ||
  ['scrap','scrap_plastic','scrap_oil','scrap_nuclear','ore_density_scanner'].includes(r[0])
);

const pretty=id=>id.replace(/_/g,' ').replace(/\b\w/g,c=>c.toUpperCase());
const texFiles=new Set(fs.readdirSync(OLD_TEX));
const fallbackTex=id=>id.startsWith('crystal_')?'crystal_thorium.png':id.startsWith('powder_')?'dust.png':'dust.png';

const entries=[];
for(const [id,cls,tex,unloc] of old.filter(isFlatM2)){
  const category=id.startsWith('crystal_')?'crystal':id.startsWith('powder_')?'powder':id.startsWith('dust_')?'dust':id.startsWith('scrap')?'scrap':'utility';
  let src=tex&&texFiles.has(tex+'.png')?tex+'.png':fallbackTex(id);
  if(!texFiles.has(src)) src='dust.png';
  const en=enOld[unloc]||enOld[id]||pretty(id);
  const zh=zhOld[unloc]||zhOld[id]||en;
  entries.push({id,category,src,en,zh,fallback:!tex||!texFiles.has(tex+'.png')});
}

// Old metadata variants -> flat ids (1.20.1 has no metadata).
const variantGroups=[
  {category:'ash',suffixes:['wood','coal','misc','fly','soot','fullerene'],file:s=>'powder_ash.'+s+'.png',key:s=>'powder_ash.'+s,idPrefix:'powder_ash_'},
  {category:'chunk',suffixes:['rare','malachite','cryolite','moonstone','ilmenite'],file:s=>'chunk_ore.'+s+'.png',key:s=>'chunk_ore.'+s,idPrefix:'chunk_ore_'},
];
for(const g of variantGroups){
  for(const s of g.suffixes){
    const id=g.idPrefix+s;
    if(existing.has(id)) continue;
    const src=g.file(s);
    if(!texFiles.has(src)) throw new Error('missing variant texture '+src);
    const en=enOld[g.key(s)]||pretty(s);
    const zh=zhOld[g.key(s)]||en;
    entries.push({id,category:g.category,src,en,zh,fallback:false});
  }
}

// Explosive/gas pellets: old ItemCustomLore parts used only by the multi purpose bomb.
for(const id of ['pellet_cluster','pellet_gas']){
  if(existing.has(id)) continue;
  const row=old.find(r=>r[0]===id);
  if(!row) continue;
  const src=row[2]+'.png';
  if(!texFiles.has(src)) throw new Error('missing pellet texture '+src);
  const en=enOld[row[3]]||enOld[id]||pretty(id);
  const zh=zhOld[row[3]]||zhOld[id]||en;
  entries.push({id,category:'pellet',src,en,zh,fallback:false});
}

const bd=RES+'/src/main/resources/assets/hbm1201resource';
fs.mkdirSync(bd+'/models/item',{recursive:true});
fs.mkdirSync(bd+'/textures/item',{recursive:true});
const enPath=bd+'/lang/en_us.json', zhPath=bd+'/lang/zh_cn.json';
const en=JSON.parse(fs.readFileSync(enPath,'utf8')), zh=JSON.parse(fs.readFileSync(zhPath,'utf8'));

const data=[], report=[['id','category','texture','en','zh']];
for(const e of entries){
  fs.copyFileSync(OLD_TEX+'/'+e.src,bd+'/textures/item/'+e.id+'.png');
  fs.writeFileSync(bd+'/models/item/'+e.id+'.json',
    JSON.stringify({parent:'minecraft:item/generated',textures:{layer0:'hbm1201resource:item/'+e.id}},null,2)+'\n');
  const key='item.hbm1201resource.'+e.id;
  en[key]=e.en; zh[key]=e.zh;
  data.push(`        new LegacyItemData.LegacyItemInfo("${e.id}", "${e.category}", "${e.en.replace(/"/g,'\\"')}")`);
  report.push([e.id,e.category,e.src,e.en,e.zh]);
}

// Backfill Chinese names for M1 items from the old zh_CN.lang (M1 shipped English for zh_cn).
const byId=new Map(old.map(r=>[r[0],r]));
let zhBackfilled=0;
for(const line of fs.readFileSync(M1_REPORT,'utf8').trim().split('\n').slice(1)){
  const id=line.split('\t')[0];
  const r=byId.get(id);
  if(!r) continue;
  const z=zhOld[r[3]]||zhOld[id];
  if(z){ zh['item.hbm1201resource.'+id]=z; zhBackfilled++; }
}

const pkg='package org.ffp.hbm1201resource.common.item;\n\nimport java.util.List;\n\n'
  +'/** Generated from hbm_work/ports/old_items.tsv — M2 legacy crystals/powders/chunks/scraps. */\n'
  +'public final class LegacyM2ItemData {\n\n'
  +'    public static final List<LegacyItemData.LegacyItemInfo> ALL = List.of(\n'
  +data.join(',\n')+'\n    );\n\n'
  +'    private LegacyM2ItemData() {}\n'
  +'}\n';
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/item/LegacyM2ItemData.java',pkg);
fs.writeFileSync(enPath,JSON.stringify(en,null,2)+'\n');
fs.writeFileSync(zhPath,JSON.stringify(zh,null,2)+'\n');
fs.writeFileSync(ROOT+'/hbm_work/ports/legacy_m2_report.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');

const deferred=[
  ['scraps','missing','ItemScraps: metadata = material id + NBT amount; depends on foundry/molten material system'],
  ['ore_byproduct','missing','@Deprecated ItemByproduct (14 metadata colors); old bedrock chain'],
  ['ore_bedrock','missing','@Deprecated ItemBedrockOre; replaced by new ItemBedrockOreNew type x grade (分析/43)'],
  ['ore_centrifuged','missing','@Deprecated ItemBedrockOre; old bedrock chain'],
  ['ore_cleaned','missing','@Deprecated ItemBedrockOre; old bedrock chain'],
  ['ore_separated','missing','@Deprecated ItemBedrockOre; old bedrock chain'],
  ['ore_purified','missing','@Deprecated ItemBedrockOre; old bedrock chain'],
  ['ore_nitrated','missing','@Deprecated ItemBedrockOre; old bedrock chain'],
  ['ore_nitrocrystalline','missing','@Deprecated ItemBedrockOre; old bedrock chain'],
  ['ore_deepcleaned','missing','@Deprecated ItemBedrockOre; old bedrock chain'],
  ['ore_seared','missing','@Deprecated ItemBedrockOre; old bedrock chain'],
  ['ore_enriched','missing','@Deprecated ItemBedrockOre; old bedrock chain'],
  ['powder_tetraneutronium','dead','ModItems field never initialized: no texture, no lang, no registration'],
  ['powder_ash','split','old metadata item -> 6 flat ids (powder_ash_*)'],
  ['chunk_ore','split','old metadata item -> 5 flat ids (chunk_ore_*)'],
];
fs.writeFileSync(ROOT+'/hbm_work/ports/legacy_m2_deferred.tsv',
  'id\tkind\treason\n'+deferred.map(r=>r.join('\t')).join('\n')+'\n');

const byCat={}; for(const e of entries) byCat[e.category]=(byCat[e.category]||0)+1;
console.log({items:entries.length,byCategory:byCat,fallbackTextures:entries.filter(e=>e.fallback).map(e=>e.id),zhBackfilled});
