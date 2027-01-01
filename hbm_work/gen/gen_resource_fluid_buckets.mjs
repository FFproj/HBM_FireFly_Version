// Bucket item models/lang for the ported fluids.
// Uses the vanilla bucket base + Forge's white fluid mask, tinted by the fluid color.
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const BD=RES+'/src/main/resources/assets/hbm1201resource';
const FLUIDS=ROOT+'/hbm_work/ports/old_fluids.tsv';
const MODEL={
  parent:'minecraft:item/generated',
  textures:{
    layer0:'minecraft:item/bucket',
    layer1:'forge:item/mask/bucket_fluid'
  }
};

const ids=fs.readFileSync(FLUIDS,'utf8').trim().split('\n').slice(1)
  .map(l=>l.split('\t')[0]).filter(id=>id!=='none');
const en=JSON.parse(fs.readFileSync(BD+'/lang/en_us.json','utf8'));
const zh=JSON.parse(fs.readFileSync(BD+'/lang/zh_cn.json','utf8'));
fs.mkdirSync(BD+'/models/item',{recursive:true});

const report=[['id','model','en','zh']];
let missingName=0;
for(const id of ids){
  if(id==='water'||id==='lava') continue; // vanilla buckets
  const itemId=id+'_bucket';
  fs.writeFileSync(BD+'/models/item/'+itemId+'.json',JSON.stringify(MODEL,null,2)+'\n');
  const enFluid=en['fluid.hbm1201resource.'+id];
  const zhFluid=zh['fluid.hbm1201resource.'+id];
  if(!enFluid||!zhFluid) missingName++;
  const enName='Bucket of '+(enFluid||id);
  const zhName=(zhFluid||enFluid||id)+'桶';
  en['item.hbm1201resource.'+itemId]=enName;
  zh['item.hbm1201resource.'+itemId]=zhName;
  report.push([itemId,'minecraft:item/bucket+forge:item/mask/bucket_fluid',enName,zhName]);
}
fs.writeFileSync(BD+'/lang/en_us.json',JSON.stringify(en,null,2)+'\n');
fs.writeFileSync(BD+'/lang/zh_cn.json',JSON.stringify(zh,null,2)+'\n');
fs.writeFileSync(ROOT+'/hbm_work/ports/fluid_bucket_report.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({buckets:report.length-1,missingName});
