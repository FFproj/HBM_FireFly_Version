import fs from 'node:fs';
const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const SRC=ROOT+'/_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm/blocks/ModBlocks.java';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const TEX='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/blocks';
const LANG='C:/Users/Administrator/hbm_jar_x/assets/hbm/lang/en_US.lang';
const src=fs.readFileSync(SRC,'utf8');
const texFiles=new Set(fs.readdirSync(TEX));
const names={}; const lang=fs.readFileSync(LANG,'utf8'); for(const m of lang.matchAll(/^tile\.(ore_[a-z0-9_]+)\.name=(.*)$/gim)) names[m[1]]=m[2].trim();
const rows=[];
for(const line of src.split(/\r?\n/)){
  const m=line.match(/^\s*(ore_[a-z0-9_]+)\s*=\s*new\s+(\w+)/); if(!m) continue;
  const id=m[1], cls=m[2];
  const tm=line.match(/setBlockTextureName\(RefStrings\.MODID \+ ":\s*([^"]+)"\)/); if(!tm) continue;
  const tex=tm[1];
  if(!texFiles.has(tex+'.png')) continue;
  if(cls==='BlockMeteorOre'||cls==='BlockOreBasalt'||cls==='BlockFissure'||cls==='BlockSellafieldOre') continue;
  const hm=line.match(/setHardness\(([0-9.]+)F?\)/); const rm=line.match(/setResistance\(([0-9.]+)F?\)/);
  rows.push({id,tex,cls,hard:hm?parseFloat(hm[1]):5,res:rm?parseFloat(rm[1]):10});
}
// unique by id
const seen=new Set(); const uniq=rows.filter(r=>!seen.has(r.id)&&seen.add(r.id));
const pkg='package org.ffp.hbm1201resource.common.ore;\n\nimport java.util.List;\n\n/** Generated from legacy ore blocks — do not edit by hand. */\npublic final class OreData {\n\n    public record OreInfo(String id, String texture, float hardness, float resistance) {}\n\n    public static final List<OreInfo> ALL = List.of(\n';
const lines=uniq.map(r=>`        new OreInfo("${r.id}", "${r.tex}", ${r.hard}F, ${r.res}F)`);
fs.mkdirSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/ore',{recursive:true});
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/ore/OreData.java',pkg+lines.join(',\n')+'\n    );\n\n    private OreData() {}\n}\n');
const bd=RES+'/src/main/resources/assets/hbm1201resource';
for(const d of ['blockstates','models/block','models/item','textures/block']) fs.mkdirSync(bd+'/'+d,{recursive:true});
const enPath=bd+'/lang/en_us.json', zhPath=bd+'/lang/zh_cn.json';
const en=JSON.parse(fs.readFileSync(enPath,'utf8')), zh=JSON.parse(fs.readFileSync(zhPath,'utf8'));
for(const r of uniq){
  fs.copyFileSync(TEX+'/'+r.tex+'.png',bd+'/textures/block/'+r.id+'.png');
  fs.writeFileSync(bd+'/models/block/'+r.id+'.json',JSON.stringify({parent:'minecraft:block/cube_all',textures:{all:'hbm1201resource:block/'+r.id}},null,2)+'\n');
  fs.writeFileSync(bd+'/blockstates/'+r.id+'.json',JSON.stringify({variants:{'':{model:'hbm1201resource:block/'+r.id}}},null,2)+'\n');
  fs.writeFileSync(bd+'/models/item/'+r.id+'.json',JSON.stringify({parent:'hbm1201resource:block/'+r.id},null,2)+'\n');
  const lt=RES+'/src/main/resources/data/hbm1201resource/loot_tables/blocks';
  fs.mkdirSync(lt,{recursive:true});
  fs.writeFileSync(lt+'/'+r.id+'.json',JSON.stringify({type:'minecraft:block',pools:[{rolls:1,entries:[{type:'minecraft:item',name:'hbm1201resource:'+r.id}],conditions:[{condition:'minecraft:survives_explosion'}]}]},null,2)+'\n');
  const disp=names[r.id]||r.id.replace(/_/g,' ').replace(/\b\w/g,c=>c.toUpperCase());
  en['block.hbm1201resource.'+r.id]=disp; zh['block.hbm1201resource.'+r.id]=disp;
}
fs.writeFileSync(enPath,JSON.stringify(en,null,2)+'\n'); fs.writeFileSync(zhPath,JSON.stringify(zh,null,2)+'\n');
fs.writeFileSync(ROOT+'/hbm_work/ports/ore_content_report.tsv','id\ttexture\tclass\thardness\tresistance\n'+uniq.map(r=>[r.id,r.tex,r.cls,r.hard,r.res].join('\t')).join('\n')+'\n');
console.log('ores',uniq.length); console.log(uniq.map(r=>r.id).join('\n'));
