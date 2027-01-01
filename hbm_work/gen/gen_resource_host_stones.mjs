// M4: host stones for gneiss/depth ores.
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const BD=RES+'/src/main/resources/assets/hbm1201resource';
const OLD='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/blocks';
const stones=[
  ['stone_gneiss','stone_gneiss','Graphitic Schist','石墨页岩'],
  ['stone_depth','stone_depth','Depth Rock','深层岩石'],
  ['stone_depth_nether','stone_depth_nether','Nether Depth Rock','下界深层岩石'],
];
for(const d of ['blockstates','models/block','models/item','textures/block']) fs.mkdirSync(BD+'/'+d,{recursive:true});
const en=JSON.parse(fs.readFileSync(BD+'/lang/en_us.json','utf8'));
const zh=JSON.parse(fs.readFileSync(BD+'/lang/zh_cn.json','utf8'));
for(const [id,tex,enName,zhName] of stones){
  fs.copyFileSync(OLD+'/'+tex+'.png',BD+'/textures/block/'+id+'.png');
  fs.writeFileSync(BD+'/models/block/'+id+'.json',JSON.stringify({parent:'minecraft:block/cube_all',textures:{all:'hbm1201resource:block/'+id}},null,2)+'\n');
  fs.writeFileSync(BD+'/blockstates/'+id+'.json',JSON.stringify({variants:{'':{model:'hbm1201resource:block/'+id}}},null,2)+'\n');
  fs.writeFileSync(BD+'/models/item/'+id+'.json',JSON.stringify({parent:'hbm1201resource:block/'+id},null,2)+'\n');
  en['block.hbm1201resource.'+id]=enName;
  zh['block.hbm1201resource.'+id]=zhName;
}
fs.writeFileSync(BD+'/lang/en_us.json',JSON.stringify(en,null,2)+'\n');
fs.writeFileSync(BD+'/lang/zh_cn.json',JSON.stringify(zh,null,2)+'\n');
console.log({stones:stones.length});
