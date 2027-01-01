// 1087: book_of_ / holotape_damaged / bdcl 3 recipes (+ mush in RbmkOutgasserRecipes.java)
import fs from 'node:fs';
import path from 'node:path';
const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const RECIPES=RES+'/data/hbm1201machine/recipes';
const ASSETS=RES+'/assets';
const S='hbm1201resource:';
function itemExists(id){ if(id.startsWith('minecraft:')) return true; const [ns,n]=id.split(':'); return fs.existsSync(path.join(ASSETS,ns,'models/item',n+'.json')); }
const item=id=>({item:id});
const recipes={};
recipes['crafting_materials/book_of_.json']={
  type:'minecraft:crafting_shapeless',
  ingredients:[item(S+'page_of_1'),item(S+'page_of_2'),item(S+'page_of_3'),item(S+'page_of_4'),item(S+'page_of_5'),item(S+'page_of_6'),item(S+'page_of_7'),item(S+'page_of_8'),item('hbm1201nuclear:egg_balefire')],
  result:{item:S+'book_of_',count:1},
};
recipes['crafting_materials/holotape_damaged.json']={
  type:'minecraft:crafting_shapeless',
  ingredients:[item(S+'holotape_image'),item(S+'upgrade_muffler'),item(S+'crt_display'),item(S+'gem_alexandrite')],
  result:{item:S+'holotape_damaged',count:1},
};
recipes['crafting_materials/bdcl.json']={
  type:'minecraft:crafting_shapeless',
  ingredients:[item(S+'oil_tar'),item('minecraft:water_bucket'),item('minecraft:white_dye')],
  result:{item:S+'bdcl',count:1},
};
for(const [rel,r] of Object.entries(recipes)){
  for(const ing of r.ingredients) if(ing.item && !itemExists(ing.item)) throw new Error(rel+' missing '+ing.item);
  if(!itemExists(r.result.item)) throw new Error(rel+' missing result');
}
let written=0,unchanged=0;
for(const [rel,r] of Object.entries(recipes)){
  const p=path.join(RECIPES,rel); const next=JSON.stringify(r,null,2)+'\n';
  if(fs.existsSync(p)){ if(fs.readFileSync(p,'utf8')===next){unchanged++;continue;} throw new Error('refusing overwrite '+rel); }
  fs.mkdirSync(path.dirname(p),{recursive:true}); fs.writeFileSync(p,next); written++;
}
const checks=Object.entries(recipes).map(([rel,r])=>({id:'hbm1201machine:'+rel.replace(/\.json$/,''),item:r.result.item,count:r.result.count}));
fs.writeFileSync(ROOT+'/hbm_work/ports/final_gaps_1087.json',JSON.stringify({written,unchanged,checks},null,2)+'\n');
console.log('1087',written,unchanged,checks.length);
