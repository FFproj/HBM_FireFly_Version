// Extract old ModItems fields + texture + lang into a catalog TSV.
import fs from 'node:fs';
const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const SRC=ROOT+'/_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm/items/ModItems.java';
const LANG='C:/Users/Administrator/hbm_jar_x/assets/hbm/lang/en_US.lang';
const src=fs.readFileSync(SRC,'utf8');
const lang=fs.readFileSync(LANG,'utf8');
const langMap={}; for(const m of lang.matchAll(/^item\.([a-zA-Z0-9_.]+)\.name=(.*)$/gim)) langMap[m[1]]=m[2].trim();
const fields=[...src.matchAll(/public static Item ([a-zA-Z0-9_]+);/g)].map(m=>m[1]);
const init={};
for(const line of src.split(/\r?\n/)){
  const m=line.match(/^\s*([a-zA-Z0-9_]+)\s*=\s*(?:\([^)]*\)\s*)?new\s+([A-Za-z0-9_]+)/); if(!m) continue;
  const id=m[1]; const cls=m[2];
  const tm=line.match(/setTextureName\(RefStrings\.MODID \+ ":\s*([^"]+)"\)/);
  const um=line.match(/setUnlocalizedName\("([^"]+)"\)/);
  const cm=line.match(/setCreativeTab\((MainRegistry\.[a-zA-Z0-9_]+)\)/);
  init[id]={cls, tex:tm?tm[1]:'', unloc:um?um[1]:id, tab:cm?cm[1]:''};
}
const rows=[];
for(const id of fields){
  const i=init[id]||{cls:'',tex:'',unloc:id,tab:''};
  const name=langMap[i.unloc]||langMap[id]||'';
  rows.push([id,i.cls,i.tex,i.unloc,i.tab,name].join('\t'));
}
fs.mkdirSync(ROOT+'/hbm_work/ports',{recursive:true});
fs.writeFileSync(ROOT+'/hbm_work/ports/old_items.tsv','id\tclass\ttexture\tunlocalized\ttab\tname\n'+rows.join('\n')+'\n');
const withTex=rows.filter(r=>r.split('\t')[2]).length;
console.log({fields:fields.length,initialized:rows.filter(r=>r.split('\t')[1]).length,withTexture:withTex});
