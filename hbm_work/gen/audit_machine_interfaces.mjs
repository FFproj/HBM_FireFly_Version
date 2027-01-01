// Audit of power/item/fluid interfaces on already-implemented machines.
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OUT=ROOT+'/hbm_work/audit/machine_interfaces.tsv';
const machines=[
  {id:'heater_electric', role:'CONSUMER', behavior:'HeaterElectricBehavior', energy:'IEnergyStorage + EnergyNet', item:'none', itemSide:'n/a', fluid:'none', fluidMode:'n/a', menu:'yes', ports:'1 (0,0,2)', gaps:'无物品/流体（机器不需要）；能量 capability 侧向不区分'},
  {id:'pump_electric', role:'CONSUMER', behavior:'PumpElectricBehavior', energy:'IEnergyStorage + EnergyNet', item:'1 battery slot', itemSide:'no', fluid:'water OUTPUT 1,000 mB/t', fluidMode:'OUTPUT', menu:'yes', ports:'4 sides', gaps:'电池槽任何方向可抽；无输入物品；流体侧向不区分（靠端口/管道连接）'},
  {id:'machine_fluidtank', role:'PASSIVE', behavior:'FluidTankBehavior', energy:'none', item:'none', itemSide:'n/a', fluid:'256,000 mB BOTH, all fluids', fluidMode:'BOTH', menu:'yes', ports:'4 corners', gaps:'无物品接口（老版也无）；流体侧向由端口/管道决定'},
  {id:'machine_stirling', role:'SOURCE', behavior:'StirlingBehavior', energy:'IEnergyStorage + EnergyNet', item:'none', itemSide:'n/a', fluid:'none', fluidMode:'n/a', menu:'no', ports:'4 sides (old table)', gaps:'无物品/流体/菜单（老版无）；热输入来自下方 IHeatSource'},
  {id:'machine_stirling_steel', role:'SOURCE', behavior:'StirlingBehavior', energy:'IEnergyStorage + EnergyNet', item:'none', itemSide:'n/a', fluid:'none', fluidMode:'n/a', menu:'no', ports:'4 sides (old table)', gaps:'同上'},
  {id:'machine_stirling_creative', role:'STORAGE', behavior:'CreativeSourceBehavior', energy:'IEnergyStorage + EnergyNet', item:'none', itemSide:'n/a', fluid:'none', fluidMode:'n/a', menu:'no', ports:'4 sides (old table)', gaps:'测试源；无 UI'},
  {id:'furnace_iron', role:'PASSIVE', behavior:'FurnaceIronBehavior', energy:'none (solid fuel)', item:'5 slots', itemSide:'no', fluid:'none', fluidMode:'n/a', menu:'yes', ports:'no explicit table', gaps:'任何方向可插/抽输入、燃料、升级、输出；输出槽可被管道抽，输入/燃料也可被抽'},
  {id:'furnace_steel', role:'PASSIVE', behavior:'FurnaceSteelBehavior', energy:'none (heat)', item:'6 slots', itemSide:'no', fluid:'none', fluidMode:'n/a', menu:'yes', ports:'no explicit table', gaps:'3 输入/3 输出任何方向可插/抽；无 side guard'},
  {id:'heater_firebox', role:'PASSIVE', behavior:'HeaterFireboxBehavior', energy:'none (solid fuel)', item:'2 fuel slots', itemSide:'no', fluid:'none', fluidMode:'n/a', menu:'yes', ports:'8 sides (old table)', gaps:'燃料槽任何方向可插/抽'},
  {id:'machine_arc_furnace', role:'CONSUMER', behavior:'ArcFurnaceBehavior', energy:'IEnergyStorage + EnergyNet', item:'30 slots', itemSide:'no', fluid:'none (solid first)', fluidMode:'n/a', menu:'yes', ports:'old table 140 cells? (footprint)', gaps:'输入/输出/电极/电池/升级任何方向可插/抽；输出槽可被抽，输入也可被抽；无液体接口'},
  {id:'machine_wood_burner', role:'SOURCE', behavior:'WoodBurnerBehavior', energy:'IEnergyStorage + EnergyNet', item:'6 slots', itemSide:'no', fluid:'none (liquid mode deferred)', fluidMode:'n/a', menu:'yes', ports:'1 (0,0,-1)', gaps:'燃料/灰/电池任何方向可插/抽；无液体接口'},
  {id:'generator (prototype)', role:'SOURCE', behavior:'GeneratorBlockEntity', energy:'IEnergyStorage + EnergyNet', item:'none', itemSide:'n/a', fluid:'none', fluidMode:'n/a', menu:'no', gaps:'手右键塞燃料，无 IItemHandler/自动化；无 GUI'},
  {id:'electric_furnace (prototype)', role:'CONSUMER', behavior:'ElectricFurnaceBlockEntity', energy:'IEnergyStorage + EnergyNet', item:'none', itemSide:'n/a', fluid:'none', fluidMode:'n/a', menu:'no', gaps:'手右键塞物品，无 IItemHandler/自动化；无 GUI；输出掉地上'},
  {id:'crusher (prototype)', role:'CONSUMER', behavior:'CrusherBlockEntity', energy:'IEnergyStorage + EnergyNet', item:'none', itemSide:'n/a', fluid:'none', fluidMode:'n/a', menu:'no', gaps:'手右键塞物品，无 IItemHandler/自动化；无 GUI；输出掉地上'},
];
const header=['machine','role','behavior','energy','item','item_side_aware','fluid','fluid_mode','menu','ports','gaps'];
const rows=[header.join('\t')].concat(machines.map(m=>[m.id,m.role,m.behavior,m.energy,m.item,m.itemSide,m.fluid,m.fluidMode,m.menu,m.ports,m.gaps].join('\t')));
fs.mkdirSync(ROOT+'/hbm_work/audit',{recursive:true});
fs.writeFileSync(OUT,rows.join('\n')+'\n');
console.log({machines:machines.length});
