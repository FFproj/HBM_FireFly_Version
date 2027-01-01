// M5 machine parts: circuits, upgrades, drivetrain parts, batteries, drillbits.
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const BD=RES+'/src/main/resources/assets/hbm1201resource';
const ITEM_TEX='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/items';
const LANG='C:/Users/Administrator/hbm_jar_x/assets/hbm/lang';

function readItemLang(file){
  const map={};
  for(const line of fs.readFileSync(file,'utf8').split(/\r?\n/)){
    const m=line.match(/^item\.([a-zA-Z0-9_.]+)\.name=(.*)$/);
    if(m) map[m[1]]=m[2].trim();
  }
  return map;
}
const enOld=readItemLang(LANG+'/en_US.lang');
const zhOld=readItemLang(LANG+'/zh_CN.lang');
const pretty=s=>s.replace(/[_.]/g,' ').replace(/\b\w/g,c=>c.toUpperCase());
const nameFor=(keys,fallback)=>{
  for(const k of keys){ if(enOld[k]) return {en:enOld[k],zh:zhOld[k]||enOld[k]}; }
  return {en:fallback,zh:zhOld[keys[0]]||fallback};
};

const entries=[]; // {id,category,kind,name,en,zh,texture,extra}
const add=(e)=>entries.push(e);

// --- circuits ---
const circuits=['vacuum_tube','capacitor','capacitor_tantalium','pcb','silicon','chip','chip_bismoid','analog','basic','advanced','capacitor_board','bismoid','controller_chassis','controller','controller_advanced','quantum','chip_quantum','controller_quantum','atomic_clock','numitron','crystal'];
for(const t of circuits){
  const id='circuit_'+t;
  const n=nameFor(['circuit.'+t,'circuit_'+t],pretty(t)+' Circuit');
  add({id,category:'circuit',kind:'flat',name:n.en,en:n.en,zh:n.zh,texture:fs.existsSync(ITEM_TEX+'/circuit.'+t+'.png')?'circuit.'+t:'circuit'});
}
{
  const id='magnetron'; const n=nameFor([id],'Magnetron');
  add({id,category:'circuit',kind:'flat',name:n.en,en:n.en,zh:n.zh,texture:'magnetron_alt'});
}

// --- upgrades ---
const upgradeDefs=[];
for(const type of ['speed','effect','power','fortune','afterburn','overdrive'])
  for(let tier=1;tier<=3;tier++) upgradeDefs.push({id:`upgrade_${type}_${tier}`,type:type.toUpperCase(),tier,stack:1});
for(const type of ['stack','ejector'])
  for(let tier=1;tier<=3;tier++) upgradeDefs.push({id:`upgrade_${type}_${tier}`,type:type.toUpperCase(),tier,stack:1});
for(const type of ['radius','health','smelter','shredder','centrifuge','crystallizer','nullifier','screm','gc_speed','5g','muffler','template'])
  upgradeDefs.push({id:'upgrade_'+type,type:type.toUpperCase(),tier:0,stack:(type==='radius'||type==='health')?16:1});
for(const u of upgradeDefs){
  const n=nameFor([u.id],pretty(u.id));
  add({id:u.id,category:'upgrade',kind:'upgrade',name:n.en,en:n.en,zh:n.zh,texture:u.id,type:u.type,tier:u.tier,stack:u.stack});
}

// --- drivetrain ---
const flatDrive=['motor','motor_desh','motor_bismuth','coil_copper','coil_copper_torus','coil_tungsten','coil_magnetized_tungsten','coil_gold','coil_gold_torus','piston_selenium','pipes_steel'];
for(const id of flatDrive){
  const n=nameFor([id],pretty(id));
  add({id,category:'drivetrain',kind:'flat',name:n.en,en:n.en,zh:n.zh,texture:id});
}
for(const [id,tex] of [['gear_large','gear_large'],['gear_large_steel','gear_large']]){
  const n=nameFor([id],pretty(id));
  add({id,category:'drivetrain',kind:'flat',name:n.en,en:n.en,zh:n.zh,texture:tex});
}
for(const t of ['steel','dura','desh','starmetal']){
  const id='piston_set_'+t; const n=nameFor(['piston_set_'+t,id],pretty(id));
  add({id,category:'drivetrain',kind:'flat',name:n.en,en:n.en,zh:n.zh,texture:'piston_set_'+(t==='steel'?'steel':t)});
}
const partTypes=['piston_pneumatic','piston_hydraulic','piston_electric','low_density_element','heavy_duty_element','glass_polarized','plate_alclad_generic'];
for(const t of partTypes){
  const id='part_generic_'+t;
  const n=nameFor(['part_generic.'+t,id],pretty(t));
  const tex=fs.existsSync(ITEM_TEX+'/'+t+'.png')?t:'plate_steel';
  add({id,category:'drivetrain',kind:'flat',name:n.en,en:n.en,zh:n.zh,texture:tex});
}

// --- control / machine-specific ---
{
  const id='catalytic_converter'; const n=nameFor([id],'Catalytic Converter');
  add({id,category:'control',kind:'flat',name:n.en,en:n.en,zh:n.zh,texture:id});
}
// --- coke (coker output; old item.coke.<type>) ---
for (const t of ['coal', 'lignite', 'petroleum']) {
  const id = 'coke_' + t;
  const n = nameFor(['coke.' + t, id], pretty(t) + ' Coke');
  add({id, category:'fuel', kind:'flat', name:n.en, en:n.en, zh:n.zh, texture:'coke.' + t});
}

// --- batteries ---
const batteryPacks=[
  ['battery_redstone',100,false],['battery_lead',1000,false],['battery_lithium',10000,false],
  ['battery_sodium',50000,false],['battery_schrabidium',250000,false],['battery_quantum',1000000,false],
  ['capacitor_copper',1000,true],['capacitor_gold',10000,true],['capacitor_niobium',100000,true],
  ['capacitor_tantalum',500000,true],['capacitor_bismuth',2500000,true],['capacitor_spark',10000000,true],
];
for(const [id,rate,capacitor] of batteryPacks){
  const n=nameFor(['battery_pack.'+id,id],pretty(id));
  const capacity=capacitor?rate*20*30:rate*20*60*15;
  const maxReceive=capacitor?rate:rate*10;
  add({id,category:'battery',kind:'battery',name:n.en,en:n.en,zh:n.zh,texture:'battery_creative_new',capacity,maxReceive,maxExtract:rate,selfCharging:false,creative:false});
}
const sc= [['empty',0],['waste',150],['ra226',200],['tc99',500],['co60',750],['pu238',1000],['po210',1250],['au198',1500],['pb209',2000],['am241',2500]];
for(const [t,power] of sc){
  const id='battery_sc_'+t; const n=nameFor(['battery_sc.'+t,id],pretty(t)+' Self-Charging Battery');
  add({id,category:'battery',kind:'battery',name:n.en,en:n.en,zh:n.zh,texture:'battery_sc.'+t,capacity:power,maxReceive:0,maxExtract:power,selfCharging:true,creative:false});
}
{
  const n=nameFor(['battery_creative'],'Creative Battery');
  add({id:'battery_creative',category:'battery',kind:'battery',name:n.en,en:n.en,zh:n.zh,texture:'battery_creative_new',capacity:Number.MAX_SAFE_INTEGER,maxReceive:Number.MAX_SAFE_INTEGER,maxExtract:Number.MAX_SAFE_INTEGER,selfCharging:false,creative:true});
}
for(const [id,cap,dis] of [['battery_potato',1000,100],['battery_potatos',500000,100]]){
  const n=nameFor([id],pretty(id));
  add({id,category:'battery',kind:'battery',name:n.en,en:n.en,zh:n.zh,texture:id,capacity:cap,maxReceive:0,maxExtract:dis,selfCharging:false,creative:false});
}
for(const id of ['battery_spark','battery_trixite']){
  const n=nameFor([id],pretty(id));
  add({id,category:'battery',kind:'flat',name:n.en,en:n.en,zh:n.zh,texture:id});
}

// --- drills ---
{
  const n=nameFor(['drill_titanium'],'Titanium Drill');
  add({id:'drill_titanium',category:'drill',kind:'flat',name:n.en,en:n.en,zh:n.zh,texture:'drill_titanium'});
}
const drillbits=[
  ['steel',1.0,1,0,false,false],['steel_diamond',1.0,1,2,false,true],
  ['hss',1.2,2,0,true,false],['hss_diamond',1.2,2,3,true,true],
  ['desh',1.5,3,1,true,true],['desh_diamond',1.5,3,4,true,true],
  ['tcalloy',2.0,4,1,true,true],['tcalloy_diamond',2.0,4,4,true,true],
  ['ferro',2.5,5,1,true,true],['ferro_diamond',2.5,5,4,true,true],
];
for(const [t,speed,tier,fortune,vein,silk] of drillbits){
  const id='drillbit_'+t; const n=nameFor(['drillbit_'+t,id],pretty(t)+' Drillbit');
  add({id,category:'drill',kind:'drill',name:n.en,en:n.en,zh:n.zh,texture:id,speed,tier,fortune,vein,silk});
}

// --- assets/models/lang ---
for(const d of ['models/item','textures/item']) fs.mkdirSync(BD+'/'+d,{recursive:true});
const en=JSON.parse(fs.readFileSync(BD+'/lang/en_us.json','utf8'));
const zh=JSON.parse(fs.readFileSync(BD+'/lang/zh_cn.json','utf8'));
const report=[['id','category','kind','texture','en','zh']];
for(const e of entries){
  const src=ITEM_TEX+'/'+e.texture+'.png';
  if(!fs.existsSync(src)) throw new Error('missing texture '+src+' for '+e.id);
  fs.copyFileSync(src,BD+'/textures/item/'+e.id+'.png');
  fs.writeFileSync(BD+'/models/item/'+e.id+'.json',
    JSON.stringify({parent:'minecraft:item/generated',textures:{layer0:'hbm1201resource:item/'+e.id}},null,2)+'\n');
  en['item.hbm1201resource.'+e.id]=e.en;
  zh['item.hbm1201resource.'+e.id]=e.zh;
  report.push([e.id,e.category,e.kind,e.texture,e.en,e.zh]);
}
fs.writeFileSync(BD+'/lang/en_us.json',JSON.stringify(en,null,2)+'\n');
fs.writeFileSync(BD+'/lang/zh_cn.json',JSON.stringify(zh,null,2)+'\n');

// --- Java data ---
const esc=s=>s.replace(/"/g,'\\"');
const flat=entries.filter(e=>e.kind==='flat');
const upgrades=entries.filter(e=>e.kind==='upgrade');
const batteries=entries.filter(e=>e.kind==='battery');
const drills=entries.filter(e=>e.kind==='drill');
const pkg=(name,doc,body)=>`package org.ffp.hbm1201resource.common.item;\n\nimport java.util.List;\n\n/** ${doc} */\npublic final class ${name} {\n\n${body}\n\n    private ${name}() {}\n}\n`;

const m5Body='    public record Info(String id, String category, String name) {}\n\n'
 +'    public static final List<Info> ALL = List.of(\n'
 +flat.map(e=>`        new Info("${e.id}", "${e.category}", "${esc(e.name)}")`).join(',\n')
 +'\n    );\n';
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/item/LegacyM5ItemData.java',
  pkg('LegacyM5ItemData','Generated M5 flat items — do not edit by hand.',m5Body));

const upBody='    public record Info(String id, String name, String type, int tier, int stackSize) {}\n\n'
 +'    public static final List<Info> ALL = List.of(\n'
 +upgrades.map(e=>`        new Info("${e.id}", "${esc(e.name)}", "${e.type}", ${e.tier}, ${e.stack})`).join(',\n')
 +'\n    );\n';
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/item/LegacyUpgradeData.java',
  pkg('LegacyUpgradeData','Generated M5 machine upgrades — do not edit by hand.',upBody));

const batBody='    public record Info(String id, String name, long capacity, long maxReceive, long maxExtract, boolean selfCharging, boolean creative) {}\n\n'
 +'    public static final List<Info> ALL = List.of(\n'
 +batteries.map(e=>`        new Info("${e.id}", "${esc(e.name)}", ${e.capacity}L, ${e.maxReceive}L, ${e.maxExtract}L, ${e.selfCharging}, ${e.creative})`).join(',\n')
 +'\n    );\n';
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/item/LegacyBatteryData.java',
  pkg('LegacyBatteryData','Generated M5 battery items — do not edit by hand.',batBody));

const drillBody='    public record Info(String id, String name, double speed, int tier, int fortune, boolean vein, boolean silk) {}\n\n'
 +'    public static final List<Info> ALL = List.of(\n'
 +drills.map(e=>`        new Info("${e.id}", "${esc(e.name)}", ${e.speed}D, ${e.tier}, ${e.fortune}, ${e.vein}, ${e.silk})`).join(',\n')
 +'\n    );\n';
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/item/LegacyDrillData.java',
  pkg('LegacyDrillData','Generated M5 drillbits — do not edit by hand.',drillBody));

fs.writeFileSync(ROOT+'/hbm_work/ports/m5_content_report.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({total:entries.length,flat:flat.length,upgrades:upgrades.length,batteries:batteries.length,drills:drills.length});
