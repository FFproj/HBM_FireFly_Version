// M5 machine-parts gap inventory. Reads old_items.tsv + current item models.
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OLD=ROOT+'/hbm_work/ports/old_items.tsv';
const CURRENT=ROOT+'/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/models/item';
const OUT=ROOT+'/hbm_work/ports/m5_gap.tsv';

const oldRows=fs.readFileSync(OLD,'utf8').trim().split('\n').slice(1).map(l=>l.split('\t'));
const old=new Map(oldRows.map(r=>[r[0],r]));
const cur=new Set(fs.readdirSync(CURRENT).filter(f=>f.endsWith('.json')).map(f=>f.slice(0,-5)));

const lower=s=>s.toLowerCase();
const flat=(category,ids,note='')=>ids.map(id=>({category,family:id.split('_')[0],oldId:id,proposed:[id],note}));
const family=(category,oldId,subtypes,proposedPrefix,note='')=>({category,family:oldId,oldId,subtypes,proposedPrefix,note});

const families=[];
// --- M5a circuits / electronics ---
families.push(family('circuit','circuit',
  ['vacuum_tube','capacitor','capacitor_tantalium','pcb','silicon','chip','chip_bismoid','analog','basic','advanced','capacitor_board','bismoid','controller_chassis','controller','controller_advanced','quantum','chip_quantum','controller_quantum','atomic_clock','numitron','crystal'],
  'circuit_','EnumCircuitType；CRYSTAL 在 old jar 无贴图'));
families.push(...flat('circuit',['magnetron']));
// secret StarControl circuits
families.push(family('circuit_secret','circuit_star_piece',
  ['board_blank','board_transistor','board_converter','bridge_north','bridge_south','bridge_io','bridge_bus','bridge_chipset','bridge_cmos','bridge_bios','cpu_register','cpu_clock','cpu_logic','cpu_cache','cpu_ext','cpu_socket','mem_socket','mem_16k_a','mem_16k_b','mem_16k_c','mem_16k_d','card_board','card_processor'],
  'circuit_star_piece_','隐藏 StarControl 内容，建议延后'));
families.push(family('circuit_secret','circuit_star_component',['chipset','cpu','ram','card'],'circuit_star_component_','隐藏内容'));
families.push(...flat('circuit_secret',['circuit_star']));

// --- M5b upgrades ---
for(const kind of ['speed','effect','power','fortune','afterburn','overdrive'])
  for(let i=1;i<=3;i++) families.push({category:'upgrade',family:kind,oldId:'upgrade_'+kind+'_'+i,proposed:[`upgrade_${kind}_${i}`],note:'ItemMachineUpgrade'});
for(const kind of ['stack','ejector'])
  for(let i=1;i<=3;i++) families.push({category:'upgrade',family:kind,oldId:'upgrade_'+kind+'_'+i,proposed:[`upgrade_${kind}_${i}`],note:'ItemMetaUpgrade 3 级'});
for(const id of ['upgrade_radius','upgrade_health','upgrade_smelter','upgrade_shredder','upgrade_centrifuge','upgrade_crystallizer','upgrade_nullifier','upgrade_screm','upgrade_gc_speed','upgrade_5g','upgrade_muffler','upgrade_template'])
  families.push({category:'upgrade',family:id.split('_')[1],oldId:id,proposed:[id],note:'单件升级/工具'});

// --- M5c drivetrain / mechanical parts ---
families.push(...flat('drivetrain',['motor','motor_desh','motor_bismuth']));
families.push(...flat('drivetrain',['coil_copper','coil_copper_torus','coil_tungsten','coil_magnetized_tungsten','coil_gold','coil_gold_torus']));
families.push(family('drivetrain','gear_large',['','_steel'],'gear_large','2 个变体；steel 贴图缺失'));
families.push(...flat('drivetrain',['piston_selenium','pipes_steel']));
families.push(family('drivetrain','piston_set',['steel','dura','desh','starmetal'],'piston_set_','4 种燃料效率'));
families.push(family('drivetrain','part_generic',
  ['piston_pneumatic','piston_hydraulic','piston_electric','low_density_element','heavy_duty_element','glass_polarized','plate_alclad_generic'],
  'part_generic_','plate_alclad_generic 贴图缺失'));

// --- M5d batteries ---
families.push(family('battery','battery_pack',
  ['redstone','lead','lithium','sodium','schrabidium','quantum','capacitor_copper','capacitor_gold','capacitor_niobium','capacitor_tantalum','capacitor_bismuth','capacitor_spark'],
  'battery_','ItemBatteryPack 12 变体；贴图在 textures/models/machines/'));
families.push(family('battery','battery_sc',
  ['empty','waste','ra226','tc99','co60','pu238','po210','au198','pb209','am241'],
  'battery_sc_','ItemBatterySC 10 变体（自充电）'));
for(const id of ['battery_creative','battery_potato','battery_potatos','battery_spark','battery_trixite'])
  families.push({category:'battery',family:id.split('_')[1],oldId:id,proposed:[id],note:''});

// --- M5e drills ---
families.push(...flat('drill',['drill_titanium']));
families.push(family('drill','drillbit',
  ['steel','steel_diamond','hss','hss_diamond','desh','desh_diamond','tcalloy','tcalloy_diamond','ferro','ferro_diamond'],
  'drillbit_','10 种钻头（speed/tier/fortune/vein/silk）'));

// --- excluded / deferred families ---
families.push(family('tool_deferred','hand_drill',['','_desh'],'hand_drill','手持钻，工具批次',));
families.push(...flat('tool_deferred',['screwdriver','screwdriver_desh','pipette','pipette_boron','pipette_laboratory']));
families.push(family('tool_deferred','stamp',['stone_circuit','iron_circuit','steel_circuit','titanium_circuit','obsidian_circuit','desh_circuit'],'stamp_','电路冲压工具'));
families.push(family('gun_deferred','part',['barrel_light','barrel_heavy','receiver_light','receiver_heavy','mechanism','stock','grip'],'part_','枪械零件（材料变体），枪械批次'));
families.push(...flat('gun_deferred',['casing','casing_bag','assembly_nuke']));
families.push(family('armor_deferred','servo_set',['','_desh'],'servo_set','护甲改装件'));
families.push(family('nuclear_deferred','rod',['empty','dual_empty','quad_empty','zirnox_empty','zirnox_les_fuel_depleted','zirnox_mox_fuel_depleted','zirnox_natural_uranium_fuel_depleted','zirnox_plutonium_fuel_depleted','zirnox_thorium_fuel_depleted','zirnox_u233_fuel_depleted','zirnox_u235_fuel_depleted','zirnox_uranium_fuel_depleted','zirnox_zfb_mox_depleted','zirnox_tritium'],'rod_','核燃料棒，N4/核能批次'));
families.push(...flat('misc_deferred',['part_lithium','part_beryllium','part_carbon','part_copper','part_plutonium','blueprints','blueprint_folder','template_folder']));

const rows=[['category','family','old_id','class','texture','name','subtype_count','proposed_count','status','proposed_example','note']];
const summary={};
for(const f of families){
  const oldRow=old.get(f.oldId)||old.get('upgrade_'+f.family)||['','','','',''];
  const count=f.subtypes?f.subtypes.length:1;
  const proposed=f.subtypes?f.subtypes.map(s=>f.proposedPrefix+(s||'')):f.proposed;
  const status=cur.has(f.oldId)?'HAVE':'MISS';
  rows.push([f.category,f.family,f.oldId,oldRow[1],oldRow[2],oldRow[5]||'',count,proposed.length,status,proposed.slice(0,3).join(' / ')+(proposed.length>3?' …':''),f.note||'']);
  summary[f.category]=summary[f.category]||{families:0,oldFields:0,proposed:0,have:0};
  summary[f.category].families++;
  summary[f.category].oldFields++;
  summary[f.category].proposed+=proposed.length;
  if(status==='HAVE') summary[f.category].have++;
}
fs.writeFileSync(OUT,rows.map(r=>r.join('\t')).join('\n')+'\n');
console.log(JSON.stringify(summary,null,2));
console.log('rows',rows.length-1,'proposedTotal',Object.values(summary).reduce((a,s)=>a+s.proposed,0));
