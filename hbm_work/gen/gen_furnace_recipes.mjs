// Furnace-iron batch: vanilla smelting recipes for legacy ores (old SmeltingRecipes mapping).
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const OUT=RES+'/src/main/resources/data/hbm1201resource/recipes';
const MODELS=RES+'/src/main/resources/assets/hbm1201resource/models/item';
const DS=ROOT+'/hbm_work/ports/deepslate_ore_report.tsv';
fs.mkdirSync(OUT,{recursive:true});

// base ore -> [result, experience]
const map={
  ore_thorium:['hbm1201resource:ingot_th232',3.0],
  ore_uranium:['hbm1201resource:ingot_uranium',6.0],
  ore_uranium_scorched:['hbm1201resource:ingot_uranium',6.0],
  ore_nether_uranium:['hbm1201resource:ingot_uranium',12.0],
  ore_nether_uranium_scorched:['hbm1201resource:ingot_uranium',12.0],
  ore_gneiss_uranium:['hbm1201resource:ingot_uranium',12.0],
  ore_gneiss_uranium_scorched:['hbm1201resource:ingot_uranium',12.0],
  ore_nether_plutonium:['hbm1201resource:ingot_plutonium',24.0],
  ore_titanium:['hbm1201resource:ingot_titanium',3.0],
  ore_copper:['hbm1201resource:ingot_copper',2.5],
  ore_gneiss_copper:['hbm1201resource:ingot_copper',5.0],
  ore_tungsten:['hbm1201resource:ingot_tungsten',6.0],
  ore_nether_tungsten:['hbm1201resource:ingot_tungsten',12.0],
  ore_aluminium:['hbm1201resource:chunk_ore_cryolite',2.5],
  ore_lead:['hbm1201resource:ingot_lead',3.0],
  ore_beryllium:['hbm1201resource:ingot_beryllium',2.0],
  ore_schrabidium:['hbm1201resource:ingot_schrabidium',128.0],
  ore_nether_schrabidium:['hbm1201resource:ingot_schrabidium',256.0],
  ore_gneiss_schrabidium:['hbm1201resource:ingot_schrabidium',256.0],
  ore_cobalt:['hbm1201resource:ingot_cobalt',2.0],
  ore_nether_cobalt:['hbm1201resource:ingot_cobalt',2.0],
  ore_gneiss_iron:['minecraft:iron_ingot',5.0],
  ore_gneiss_gold:['minecraft:gold_ingot',5.0],
};
const ds=new Map();
if(fs.existsSync(DS)){
  for(const line of fs.readFileSync(DS,'utf8').trim().split('\n').slice(1)){
    const [dsId,base]=line.split('\t'); ds.set(base,dsId);
  }
}
const report=[['input','result','experience','cookingtime']];
const write=(input,result,xp)=>{
  if(result.startsWith('hbm1201resource:') && !fs.existsSync(MODELS+'/'+result.split(':')[1]+'.json')){
    report.push([input,result+' (MISSING RESULT)','','']);
    return;
  }
  const id=input.replace(':','_').replace(/\//g,'_');
  fs.writeFileSync(OUT+'/smelting_'+id+'.json',JSON.stringify({
    type:'minecraft:smelting',category:'misc',
    ingredient:{item:input},result,experience:xp,cookingtime:200
  },null,2)+'\n');
  report.push([input,result,xp,200]);
};
for(const [ore,[result,xp]] of Object.entries(map)){
  write('hbm1201resource:'+ore,result,xp);
  if(ds.has(ore)) write('hbm1201resource:'+ds.get(ore),result,xp);
}
fs.writeFileSync(ROOT+'/hbm_work/ports/furnace_iron_recipes.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({recipes:report.length-1,missing:report.filter(r=>String(r[1]).includes('MISSING')).length});
