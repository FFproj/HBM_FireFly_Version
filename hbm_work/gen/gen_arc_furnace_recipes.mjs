// Arc-furnace solid recipes in standard datapack JSON (D25).
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OUT=ROOT+'/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const DS=ROOT+'/hbm_work/ports/deepslate_ore_report.tsv';
fs.mkdirSync(OUT,{recursive:true});

// Same ore->ingot mapping as the furnace batch; arc furnace uses the same testable inputs.
const map={
  ore_thorium:'ingot_th232', ore_uranium:'ingot_uranium', ore_uranium_scorched:'ingot_uranium',
  ore_nether_uranium:'ingot_uranium', ore_nether_uranium_scorched:'ingot_uranium',
  ore_gneiss_uranium:'ingot_uranium', ore_gneiss_uranium_scorched:'ingot_uranium',
  ore_nether_plutonium:'ingot_plutonium', ore_titanium:'ingot_titanium', ore_copper:'ingot_copper',
  ore_gneiss_copper:'ingot_copper', ore_tungsten:'ingot_tungsten', ore_nether_tungsten:'ingot_tungsten',
  ore_lead:'ingot_lead', ore_beryllium:'ingot_beryllium', ore_schrabidium:'ingot_schrabidium',
  ore_nether_schrabidium:'ingot_schrabidium', ore_gneiss_schrabidium:'ingot_schrabidium',
  ore_cobalt:'ingot_cobalt', ore_nether_cobalt:'ingot_cobalt',
};
const ds=new Map();
if(fs.existsSync(DS)){
  for(const line of fs.readFileSync(DS,'utf8').trim().split('\n').slice(1)){
    const [dsId,base]=line.split('\t'); ds.set(base,dsId);
  }
}
const report=[['input','output','energy','time']];
const write=(input,output,count=1)=>{
  const id=input.replace(/[:/]/g,'_');
  fs.writeFileSync(OUT+'/arc_furnace_'+id+'.json',JSON.stringify({
    type:'hbm1201machine:arc_furnace',
    ingredient:{item:input},
    result:{item:'hbm1201resource:'+output,count},
    energy:1000,processingTime:400
  },null,2)+'\n');
  report.push([input,'hbm1201resource:'+output,1000,400]);
};
for(const [ore,result] of Object.entries(map)){
  write('hbm1201resource:'+ore,result);
  if(ds.has(ore)) write('hbm1201resource:'+ds.get(ore),result);
}
// Modern raw-ore equivalents (batch 1042): the same ingot outputs from raw material items.
const rawMap={
  'hbm1201resource:raw_thorium':'ingot_th232', 'hbm1201resource:raw_uranium':'ingot_uranium',
  'hbm1201resource:raw_plutonium':'ingot_plutonium', 'hbm1201resource:raw_titanium':'ingot_titanium',
  'minecraft:raw_copper':'ingot_copper', 'hbm1201resource:raw_tungsten':'ingot_tungsten',
  'hbm1201resource:raw_lead':'ingot_lead', 'hbm1201resource:raw_beryllium':'ingot_beryllium',
  'hbm1201resource:raw_schrabidium':'ingot_schrabidium', 'hbm1201resource:raw_cobalt':'ingot_cobalt',
};
for(const [raw,result] of Object.entries(rawMap)) write(raw,result);
// One non-ore recipe for smoke-testing the JSON type.
write('minecraft:sand','nugget_silicon',1);
fs.writeFileSync(ROOT+'/hbm_work/ports/arc_furnace_recipes.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({recipes:report.length-1});
