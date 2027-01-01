// M4 deepslate ore variants: blocks/assets/lang/data class.
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const BD=RES+'/src/main/resources/assets/hbm1201resource';
const TEX_IN=ROOT+'/hbm_work/textures_work/deepslate_ores';
const ORE_DATA=RES+'/src/main/java/org/ffp/hbm1201resource/common/ore/OreData.java';
const IDS=[
  'ore_uranium','ore_titanium','ore_sulfur','ore_thorium','ore_niter','ore_copper',
  'ore_tungsten','ore_aluminium','ore_fluorite','ore_lead','ore_beryllium','ore_rare',
  'ore_cobalt','ore_cinnebar','ore_lignite','ore_asbestos',
];

const LANG='C:/Users/Administrator/hbm_jar_x/assets/hbm/lang';
const oldLang=file=>{
  const map={};
  for(const line of fs.readFileSync(file,'utf8').split(/\r?\n/)){
    const m=line.match(/^tile\.([a-z0-9_]+)\.name=(.*)$/);
    if(m) map[m[1]]=m[2].trim();
  }
  return map;
};
const oldEn=oldLang(LANG+'/en_US.lang');
const oldZh=oldLang(LANG+'/zh_CN.lang');

const oreProps=new Map();
for(const m of fs.readFileSync(ORE_DATA,'utf8').matchAll(/new OreInfo\("([a-z0-9_]+)",\s*"[^"]*",\s*([\d.]+)F,\s*([\d.]+)F\)/g)){
  oreProps.set(m[1],{hard:parseFloat(m[2]),res:parseFloat(m[3])});
}
for(const d of ['blockstates','models/block','models/item','textures/block']) fs.mkdirSync(BD+'/'+d,{recursive:true});
const en=JSON.parse(fs.readFileSync(BD+'/lang/en_us.json','utf8'));
const zh=JSON.parse(fs.readFileSync(BD+'/lang/zh_cn.json','utf8'));
// Prune the old non-CE deepslate_ore_* keys (renamed to ore_*_deepslate in batch 1071).
for(const k of Object.keys(en)) if(k.startsWith('block.hbm1201resource.deepslate_ore_')) delete en[k];
for(const k of Object.keys(zh)) if(k.startsWith('block.hbm1201resource.deepslate_ore_')) delete zh[k];
const report=[['id','base','hardness','resistance','texture','en','zh']];
const data=[];
for(const base of IDS){
  if(!oreProps.has(base)) throw new Error('unknown ore '+base);
  const p=oreProps.get(base);
  const id=base+'_deepslate';
  const hard=p.hard*1.5;
  const src=TEX_IN+'/'+base+'_deepslate.png';
  if(!fs.existsSync(src)) throw new Error('missing deepslate texture '+src);
  fs.copyFileSync(src,BD+'/textures/block/'+id+'.png');
  fs.writeFileSync(BD+'/models/block/'+id+'.json',JSON.stringify({parent:'minecraft:block/cube_all',textures:{all:'hbm1201resource:block/'+id}},null,2)+'\n');
  fs.writeFileSync(BD+'/blockstates/'+id+'.json',JSON.stringify({variants:{'':{model:'hbm1201resource:block/'+id}}},null,2)+'\n');
  fs.writeFileSync(BD+'/models/item/'+id+'.json',JSON.stringify({parent:'hbm1201resource:block/'+id},null,2)+'\n');
  const enBase=oldEn[base]||en['block.hbm1201resource.'+base]||base.replace(/_/g,' ');
  const zhBase=oldZh[base]||zh['block.hbm1201resource.'+base]||enBase;
  const enName='Deepslate '+enBase;
  const zhName='深板岩'+zhBase;
  // Also backfill the base ore's Chinese name (P4o used English fallback).
  en['block.hbm1201resource.'+base]=enBase;
  zh['block.hbm1201resource.'+base]=zhBase;
  en['block.hbm1201resource.'+id]=enName;
  zh['block.hbm1201resource.'+id]=zhName;
  data.push(`        new Info("${id}", "${base}", ${hard}F, ${p.res}F)`);
  report.push([id,base,hard,p.res,base+'_deepslate.png',enName,zhName]);
}
const pkg='package org.ffp.hbm1201resource.common.ore;\n\nimport java.util.List;\n\n'
  +'/** Generated CE-style deepslate twins (ore_<mat>_deepslate), hardness x1.5 — do not edit by hand. */\n'
  +'public final class DeepslateOreData {\n\n'
  +'    public record Info(String id, String baseOre, float hardness, float resistance) {}\n\n'
  +'    public static final List<Info> ALL = List.of(\n'+data.join(',\n')+'\n    );\n\n'
  +'    private DeepslateOreData() {}\n}\n';
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/ore/DeepslateOreData.java',pkg);
fs.writeFileSync(BD+'/lang/en_us.json',JSON.stringify(en,null,2)+'\n');
fs.writeFileSync(BD+'/lang/zh_cn.json',JSON.stringify(zh,null,2)+'\n');
fs.writeFileSync(ROOT+'/hbm_work/ports/deepslate_ore_report.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({variants:IDS.length});
