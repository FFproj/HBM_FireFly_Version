// M3 portable fluid containers: assets, language and report.
// Item registration lives in ModItems; this script only writes resources/lang.
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const OLD_TEX='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/items';
const OLD_LANG='C:/Users/Administrator/hbm_jar_x/assets/hbm/lang';
const BD=RES+'/src/main/resources/assets/hbm1201resource';

function readLang(file){
  const map={};
  for(const line of fs.readFileSync(file,'utf8').split(/\r?\n/)){
    const m=line.match(/^item\.([a-zA-Z0-9_.]+)\.name=(.*)$/);
    if(m) map[m[1]]=m[2].trim();
  }
  return map;
}
const enOld=readLang(OLD_LANG+'/en_US.lang');
const zhOld=readLang(OLD_LANG+'/zh_CN.lang');

const simple=[
  ['canister_empty','canister_empty'],
  ['canister_napalm','canister_napalm'],
  ['gas_empty','gas_empty'],
  ['fluid_tank_empty','fluid_tank'],
  ['fluid_tank_lead_empty','fluid_tank_lead'],
  ['cell_empty','cell_empty'],
  ['cell_uf6','cell_uf6'],
  ['cell_puf6','cell_puf6'],
  ['cell_deuterium','cell_deuterium'],
  ['cell_tritium','cell_tritium'],
  ['cell_sas3','cell_sas3'],
  ['cell_antimatter','cell_antimatter'],
  ['cell_anti_schrabidium','cell_anti_schrabidium'],
  ['cell_balefire','cell_balefire'],
];
const layered=[
  ['canister_full',['canister_empty','canister_overlay']],
  ['gas_full',['gas_empty','gas_bottle','gas_label']],
  ['fluid_tank_full',['fluid_tank','fluid_tank_overlay']],
  ['fluid_tank_lead_full',['fluid_tank_lead','fluid_tank_lead_overlay']],
];
const fullNames={
  canister_full:['Canister: %s','油桶：%s','Empty Canister','空油桶'],
  gas_full:['Gas Tank: %s','气体罐：%s','Empty Gas Tank','空气罐'],
  fluid_tank_full:['Universal Fluid Tank: %s','通用流体罐：%s','Empty Universal Fluid Tank','空通用流体罐'],
  fluid_tank_lead_full:['Hazardous Material Tank: %s','危险品罐：%s','Empty Hazardous Material Tank','空危险品罐'],
};

fs.mkdirSync(BD+'/models/item',{recursive:true});
fs.mkdirSync(BD+'/textures/item',{recursive:true});
const enPath=BD+'/lang/en_us.json', zhPath=BD+'/lang/zh_cn.json';
const en=JSON.parse(fs.readFileSync(enPath,'utf8')), zh=JSON.parse(fs.readFileSync(zhPath,'utf8'));

const report=[['id','kind','texture','en','zh']];
const copyTex=tex=>{
  const src=OLD_TEX+'/'+tex+'.png';
  if(!fs.existsSync(src)) throw new Error('missing container texture '+tex);
  fs.copyFileSync(src,BD+'/textures/item/'+tex+'.png');
};
const writeModel=(id,layers)=>{
  const obj={parent:'minecraft:item/generated',textures:{}};
  layers.forEach((t,i)=>obj.textures['layer'+i]='hbm1201resource:item/'+t);
  fs.writeFileSync(BD+'/models/item/'+id+'.json',JSON.stringify(obj,null,2)+'\n');
};
for(const [id,tex] of simple){
  copyTex(tex);
  writeModel(id,[tex]);
  const enName=enOld[id]||id.replace(/_/g,' ');
  const zhName=zhOld[id]||enName;
  en['item.hbm1201resource.'+id]=enName;
  zh['item.hbm1201resource.'+id]=zhName;
  report.push([id,'simple',tex+'.png',enName,zhName]);
}
for(const [id,layers] of layered){
  layers.forEach(copyTex);
  writeModel(id,layers);
  const [enName,zhName,enEmpty,zhEmpty]=fullNames[id];
  en['item.hbm1201resource.'+id]=enName;
  zh['item.hbm1201resource.'+id]=zhName;
  en['item.hbm1201resource.'+id+'.empty']=enEmpty;
  zh['item.hbm1201resource.'+id+'.empty']=zhEmpty;
  report.push([id,'layered',layers.map(t=>t+'.png').join('+'),enName,zhName]);
}

// Trait / tooltip labels (the legacy jar stored these in code, not in en_US.lang).
const labels={
  'hbm1201resource.trait.gaseous':['[Gaseous]','[气态]'],
  'hbm1201resource.trait.gaseous_art':['[Gaseous at Room Temperature]','[常温气态]'],
  'hbm1201resource.trait.liquid':['[Liquid]','[液态]'],
  'hbm1201resource.trait.viscous':['[Viscous]','[粘稠]'],
  'hbm1201resource.trait.corrosive':['[Corrosive]','[腐蚀性]'],
  'hbm1201resource.trait.corrosive_strong':['[Strongly Corrosive]','[强腐蚀性]'],
  'hbm1201resource.trait.poison':['[Poisonous]','[有毒]'],
  'hbm1201resource.trait.radioactive':['[Radioactive]','[放射性]'],
  'hbm1201resource.trait.polluting':['[Polluting]','[污染]'],
  'hbm1201resource.trait.unsiphonable':['[Unsiphonable]','[不可虹吸]'],
  'hbm1201resource.trait.antimatter':['[Antimatter]','[反物质]'],
  'hbm1201resource.trait.plasma':['[Plasma]','[等离子体]'],
  'hbm1201resource.trait.lead_container':['[Lead Container Required]','[需要铅容器]'],
  'hbm1201resource.trait.delicious':['[Delicious]','[美味]'],
  'hbm1201resource.trait.toxin':['[Toxic]','[剧毒]'],
  'hbm1201resource.tooltip.amount':['%s / %s mB','%s / %s mB'],
  'hbm1201resource.tooltip.flammable':['Provides %s TU per bucket','每桶提供 %s TU'],
  'hbm1201resource.tooltip.combustible':['Provides %s HE per bucket','每桶提供 %s HE'],
  'hbm1201resource.tooltip.fuel_grade':['Fuel grade: %s','燃料等级：%s'],
  'hbm1201resource.fuel.low':['Low','低'],
  'hbm1201resource.fuel.medium':['Medium','中'],
  'hbm1201resource.fuel.high':['High','高'],
  'hbm1201resource.fuel.aero':['Aviation','航空'],
  'hbm1201resource.fuel.gas':['Gaseous','气态'],
  'fluid.hbm1201resource.water':['Water','水'],
  'fluid.hbm1201resource.lava':['Lava','岩浆'],
};
for(const [k,[e,z]] of Object.entries(labels)){en[k]=e;zh[k]=z;}

fs.writeFileSync(enPath,JSON.stringify(en,null,2)+'\n');
fs.writeFileSync(zhPath,JSON.stringify(zh,null,2)+'\n');
fs.writeFileSync(ROOT+'/hbm_work/ports/fluid_container_report.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({simple:simple.length,layered:layered.length,total:simple.length+layered.length});
