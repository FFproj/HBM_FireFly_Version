// M4: legacy ore drop items (flat items that were not part of M1/M2).
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const BD=RES+'/src/main/resources/assets/hbm1201resource';
const OLD_TEX='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/items';

const items=[
  ['fluorite','fluorite','Fluorite','氟石粉'],
  ['niter','salpeter','Niter','硝石粉'],
  ['sulfur','sulfur','Sulfur','硫粉'],
  ['lignite','lignite','Lignite','褐煤'],
  ['cinnebar','cinnebar','Cinnabar','朱砂'],
  ['oil_tar','oil_tar.crude','Oil Tar','焦油'],
  ['coal_infernal','coal_infernal','Infernal Coal','地狱煤炭'],
];

fs.mkdirSync(BD+'/models/item',{recursive:true});
fs.mkdirSync(BD+'/textures/item',{recursive:true});
const enPath=BD+'/lang/en_us.json', zhPath=BD+'/lang/zh_cn.json';
const en=JSON.parse(fs.readFileSync(enPath,'utf8')), zh=JSON.parse(fs.readFileSync(zhPath,'utf8'));
const report=[['id','texture','en','zh']];
for(const [id,tex,enName,zhName] of items){
  const src=OLD_TEX+'/'+tex+'.png';
  if(!fs.existsSync(src)) throw new Error('missing texture '+src);
  fs.copyFileSync(src,BD+'/textures/item/'+id+'.png');
  fs.writeFileSync(BD+'/models/item/'+id+'.json',
    JSON.stringify({parent:'minecraft:item/generated',textures:{layer0:'hbm1201resource:item/'+id}},null,2)+'\n');
  en['item.hbm1201resource.'+id]=enName;
  zh['item.hbm1201resource.'+id]=zhName;
  report.push([id,tex+'.png',enName,zhName]);
}
fs.writeFileSync(enPath,JSON.stringify(en,null,2)+'\n');
fs.writeFileSync(zhPath,JSON.stringify(zh,null,2)+'\n');
fs.writeFileSync(ROOT+'/hbm_work/ports/ore_drop_items.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({items:items.length});
