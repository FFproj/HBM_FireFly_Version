// Arc furnace electrodes: 4 fresh + 4 burnt items (1.20.1 split of EnumElectrodeType metadata).
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const BD=RES+'/src/main/resources/assets/hbm1201resource';
const OLD_TEX='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/items';
const LANG='C:/Users/Administrator/hbm_jar_x/assets/hbm/lang';

const readLang=file=>{
  const map={};
  for(const line of fs.readFileSync(file,'utf8').split(/\r?\n/)){
    const m=line.match(/^item\.([a-zA-Z0-9_.]+)\.name=(.*)$/);
    if(m) map[m[1]]=m[2].trim();
  }
  return map;
};
const enOld=readLang(LANG+'/en_US.lang');
const zhOld=readLang(LANG+'/zh_CN.lang');
const types=[
  ['graphite',10,'Graphite Electrode','Molten Graphite Electrode'],
  ['lanthanium',100,'Lanthanium Electrode','Molten Lanthanium Electrode'],
  ['desh',500,'Desh Electrode','Molten Desh Electrode'],
  ['saturnite',1500,'Saturnite Electrode','Molten Saturnite Electrode'],
];
for(const d of ['models/item','textures/item']) fs.mkdirSync(BD+'/'+d,{recursive:true});
const en=JSON.parse(fs.readFileSync(BD+'/lang/en_us.json','utf8'));
const zh=JSON.parse(fs.readFileSync(BD+'/lang/zh_cn.json','utf8'));
const report=[['id','burnt','type','durability','en','zh']];
const data=[];
for(const [type,dura,enFallback,burntFallback] of types){
  const id='arc_electrode_'+type;
  const burnt='arc_electrode_burnt_'+type;
  const freshTex=type==='graphite'?'arc_electrode.graphite':'arc_electrode.'+type;
  const burntTex='arc_electrode_burnt.'+type;
  if(!fs.existsSync(OLD_TEX+'/'+freshTex+'.png')) throw new Error('missing '+freshTex);
  if(!fs.existsSync(OLD_TEX+'/'+burntTex+'.png')) throw new Error('missing '+burntTex);
  fs.copyFileSync(OLD_TEX+'/'+freshTex+'.png',BD+'/textures/item/'+id+'.png');
  fs.copyFileSync(OLD_TEX+'/'+burntTex+'.png',BD+'/textures/item/'+burnt+'.png');
  for(const item of [id,burnt]){
    fs.writeFileSync(BD+'/models/item/'+item+'.json',
      JSON.stringify({parent:'minecraft:item/generated',textures:{layer0:'hbm1201resource:item/'+item}},null,2)+'\n');
  }
  const enName=enOld['arc_electrode.'+type]||enOld['arc_electrode']||enFallback;
  const zhName=zhOld['arc_electrode.'+type]||zhOld['arc_electrode']||enName;
  const enBurnt=enOld['arc_electrode_burnt.'+type]||enOld['arc_electrode_burnt']||burntFallback;
  const zhBurnt=zhOld['arc_electrode_burnt.'+type]||zhOld['arc_electrode_burnt']||enBurnt;
  en['item.hbm1201resource.'+id]=enName;
  zh['item.hbm1201resource.'+id]=zhName;
  en['item.hbm1201resource.'+burnt]=enBurnt;
  zh['item.hbm1201resource.'+burnt]=zhBurnt;
  data.push(`        new Info("${id}", "${burnt}", "${type}", ${dura}, "${enName.replace(/"/g,'\\"')}", "${enBurnt.replace(/"/g,'\\"')}")`);
  report.push([id,burnt,type,dura,enName,zhName]);
}
const pkg='package org.ffp.hbm1201resource.common.item;\n\nimport java.util.List;\n\n'
 +'/** Generated arc-furnace electrodes (fresh + burnt) — do not edit by hand. */\n'
 +'public final class LegacyArcElectrodeData {\n\n'
 +'    public record Info(String id, String burntId, String type, int maxDurability, String name, String burntName) {}\n\n'
 +'    public static final List<Info> ALL = List.of(\n'+data.join(',\n')+'\n    );\n\n'
 +'    private LegacyArcElectrodeData() {}\n}\n';
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/item/LegacyArcElectrodeData.java',pkg);
fs.writeFileSync(BD+'/lang/en_us.json',JSON.stringify(en,null,2)+'\n');
fs.writeFileSync(BD+'/lang/zh_cn.json',JSON.stringify(zh,null,2)+'\n');
fs.writeFileSync(ROOT+'/hbm_work/ports/arc_electrode_report.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({electrodes:types.length,items:types.length*2});
