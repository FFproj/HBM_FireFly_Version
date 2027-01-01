import fs from 'node:fs';
const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const CAT=ROOT+'/hbm_work/ports/old_items.tsv';
const OLD_TEX='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/items';
const cats=['ingot_','nugget_','billet_','plate_','wire_','fragment_','gem_'];
const old=fs.readFileSync(CAT,'utf8').trim().split('\n').slice(1).map(l=>l.split('\t'));
// existing generated material ids
const rows=fs.readFileSync(ROOT+'/hbm_work/ports/old_materials.tsv','utf8').trim().split('\n').slice(1);
const prefix={FRAGMENT:'fragment',DUST:'powder',DUSTTINY:'dust_tiny',NUGGET:'nugget',WIRE:'wire',BOLT:'bolt',BILLET:'billet',INGOT:'ingot',GEM:'gem',CRYSTAL:'crystal',PLATE:'plate',CASTPLATE:'plate_cast',WELDEDPLATE:'plate_welded',SHELL:'shell',PIPE:'pipe',DENSEWIRE:'wire_dense',BLOCK:'block'};
const ours=new Set(['raw_uranium','raw_thorium','dust_uranium','dust_thorium','ingot_uranium','ingot_thorium','steel_ingot','steel_plate','iron_plate','copper_plate','copper_wire']);
for(const r of rows){const id=r.split('\t')[0]; const sh=r.split('\t')[6]; if(!sh)continue; for(const s of sh.split('+')) ours.add(prefix[s]+'_'+id);}
const missing=old.filter(r=>cats.some(c=>r[0].startsWith(c))&&!ours.has(r[0]));
const texFiles=new Set(fs.readdirSync(OLD_TEX));
const fallback={ingot_:'ingot_steel.png',nugget_:'nugget_gold.png',billet_:'billet_uranium.png',plate_:'plate_steel.png',wire_:'wire_copper.png',fragment_:'fragment_iron.png',gem_:'gem_alexandrite.png'};
const fallbackOk={}; for(const [k,v] of Object.entries(fallback)) fallbackOk[k]=texFiles.has(v);
const bd=RES+'/src/main/resources/assets/hbm1201resource'; fs.mkdirSync(bd+'/models/item',{recursive:true}); fs.mkdirSync(bd+'/textures/item',{recursive:true});
const enPath=bd+'/lang/en_us.json', zhPath=bd+'/lang/zh_cn.json'; const en=JSON.parse(fs.readFileSync(enPath,'utf8')), zh=JSON.parse(fs.readFileSync(zhPath,'utf8'));
const data=[]; let missingTex=0; const report=[['id','category','texture','name']];
for(const [id,cls,tex,unloc,tab,name] of missing){
  const cat=cats.find(c=>id.startsWith(c));
  let src=tex&&texFiles.has(tex+'.png')?tex+'.png':fallback[cat];
  if(!texFiles.has(src)) src='dust.png';
  if(!tex||!texFiles.has(tex+'.png')) missingTex++;
  fs.copyFileSync(OLD_TEX+'/'+src,bd+'/textures/item/'+id+'.png');
  fs.writeFileSync(bd+'/models/item/'+id+'.json',JSON.stringify({parent:'minecraft:item/generated',textures:{layer0:'hbm1201resource:item/'+id}},null,2)+'\n');
  const disp=name||id.replace(/_/g,' ').replace(/\b\w/g,c=>c.toUpperCase());
  data.push(`        new LegacyItemInfo("${id}", "${cat}", "${disp.replace(/"/g,'\\"')}")`);
  en['item.hbm1201resource.'+id]=disp; zh['item.hbm1201resource.'+id]=disp;
  report.push([id,cat,src,disp]);
}
const pkg='package org.ffp.hbm1201resource.common.item;\n\nimport java.util.List;\n\n/** Generated from hbm_work/ports/old_items.tsv — M1 legacy material items. */\npublic final class LegacyItemData {\n\n    public record LegacyItemInfo(String id, String category, String name) {}\n\n    public static final List<LegacyItemInfo> ALL = List.of(\n'+data.join(',\n')+'\n    );\n\n    private LegacyItemData() {}\n}\n';
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/item/LegacyItemData.java',pkg);
fs.writeFileSync(enPath,JSON.stringify(en,null,2)+'\n'); fs.writeFileSync(zhPath,JSON.stringify(zh,null,2)+'\n');
fs.writeFileSync(ROOT+'/hbm_work/ports/legacy_m1_report.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({missing:missing.length,missingTex});
