// Backfill fluid display names from the legacy hbmfluid.* lang keys.
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const BD=RES+'/src/main/resources/assets/hbm1201resource';
const LANG='C:/Users/Administrator/hbm_jar_x/assets/hbm/lang';

function readFluidLang(file){
  const map={};
  for(const line of fs.readFileSync(file,'utf8').split(/\r?\n/)){
    const m=line.match(/^hbmfluid\.([a-z0-9_]+)=(.*)$/);
    if(m) map[m[1]]=m[2].trim();
  }
  return map;
}
const enOld=readFluidLang(LANG+'/en_US.lang');
const zhOld=readFluidLang(LANG+'/zh_CN.lang');
const ids=fs.readFileSync(ROOT+'/hbm_work/ports/old_fluids.tsv','utf8').trim().split('\n').slice(1)
  .map(l=>l.split('\t')[0]).filter(id=>id!=='none');
const en=JSON.parse(fs.readFileSync(BD+'/lang/en_us.json','utf8'));
const zh=JSON.parse(fs.readFileSync(BD+'/lang/zh_cn.json','utf8'));
let translated=0, fallback=0;
for(const id of ids){
  const key='fluid.hbm1201resource.'+id;
  const enName=enOld[id]||en[key]||id;
  en[key]=enName;
  const zhName=zhOld[id]||enName;
  if(zhOld[id]) translated++; else fallback++;
  zh[key]=zhName;
}
fs.writeFileSync(BD+'/lang/en_us.json',JSON.stringify(en,null,2)+'\n');
fs.writeFileSync(BD+'/lang/zh_cn.json',JSON.stringify(zh,null,2)+'\n');
console.log({fluids:ids.length,translated,fallback});
