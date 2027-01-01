// M4: 1.20.1 worldgen JSON for legacy ores.
// Approximates the old HbmWorldGen calls: count/size/minY/maxY from DungeonToolbox.generateOre.
// Gneiss strata and depth deposits are approximated with blob features (old code used perlin / spheres).
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const DATA=ROOT+'/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201resource';
const CFG=DATA+'/worldgen/configured_feature';
const PLACED=DATA+'/worldgen/placed_feature';
const MODS=DATA+'/forge/biome_modifier';
for(const d of [CFG,PLACED,MODS]) fs.mkdirSync(d,{recursive:true});

const OW='#minecraft:is_overworld', NE='#minecraft:is_nether', EN='#minecraft:is_end';
const stoneTarget={predicate_type:'minecraft:tag_match',tag:'minecraft:stone_ore_replaceables'};
const blockTarget=block=>({predicate_type:'minecraft:block_match',block:'minecraft:'+block});
const modTarget=block=>({predicate_type:'minecraft:block_match',block:'hbm1201resource:'+block});

// {id, dim, target, count, size, minY, maxY, rarity?, extraSuffix?}
const specs=[
  // overworld, stone
  {id:'ore_uranium',dim:OW,target:stoneTarget,count:7,size:5,minY:5,maxY:24},
  {id:'ore_thorium',dim:OW,target:stoneTarget,count:7,size:5,minY:5,maxY:29},
  {id:'ore_titanium',dim:OW,target:stoneTarget,count:8,size:6,minY:5,maxY:34},
  {id:'ore_sulfur',dim:OW,target:stoneTarget,count:5,size:8,minY:5,maxY:34},
  {id:'ore_aluminium',dim:OW,target:stoneTarget,count:7,size:6,minY:5,maxY:44},
  {id:'ore_copper',dim:OW,target:stoneTarget,count:12,size:6,minY:5,maxY:49},
  {id:'ore_fluorite',dim:OW,target:stoneTarget,count:6,size:4,minY:5,maxY:49},
  {id:'ore_niter',dim:OW,target:stoneTarget,count:6,size:6,minY:5,maxY:34},
  {id:'ore_tungsten',dim:OW,target:stoneTarget,count:10,size:8,minY:5,maxY:34},
  {id:'ore_lead',dim:OW,target:stoneTarget,count:6,size:9,minY:5,maxY:34},
  {id:'ore_beryllium',dim:OW,target:stoneTarget,count:6,size:4,minY:5,maxY:34},
  {id:'ore_rare',dim:OW,target:stoneTarget,count:6,size:5,minY:5,maxY:24},
  {id:'ore_lignite',dim:OW,target:stoneTarget,count:2,size:24,minY:35,maxY:59},
  {id:'ore_asbestos',dim:OW,target:stoneTarget,count:2,size:4,minY:16,maxY:31},
  {id:'ore_cinnebar',dim:OW,target:stoneTarget,count:1,size:4,minY:8,maxY:23},
  {id:'ore_cobalt',dim:OW,target:stoneTarget,count:2,size:4,minY:4,maxY:11},
  {id:'ore_alexandrite',dim:OW,target:stoneTarget,count:1,size:3,minY:10,maxY:12,rarity:100},
  // gneiss host + ores
  {id:'stone_gneiss',block:'stone_gneiss',dim:OW,target:stoneTarget,count:1,size:16,minY:20,maxY:40},
  {id:'ore_gneiss_iron',dim:OW,target:modTarget('stone_gneiss'),count:25,size:6,minY:30,maxY:39},
  {id:'ore_gneiss_gold',dim:OW,target:modTarget('stone_gneiss'),count:10,size:6,minY:30,maxY:39},
  {id:'ore_gneiss_uranium',dim:OW,target:modTarget('stone_gneiss'),count:21,size:6,minY:30,maxY:39},
  {id:'ore_gneiss_copper',dim:OW,target:modTarget('stone_gneiss'),count:36,size:6,minY:30,maxY:39},
  {id:'ore_gneiss_asbestos',dim:OW,target:modTarget('stone_gneiss'),count:6,size:6,minY:30,maxY:39},
  {id:'ore_gneiss_lithium',dim:OW,target:modTarget('stone_gneiss'),count:6,size:6,minY:30,maxY:39},
  {id:'ore_gneiss_rare',dim:OW,target:modTarget('stone_gneiss'),count:6,size:6,minY:30,maxY:39},
  {id:'ore_gneiss_gas',dim:OW,target:modTarget('stone_gneiss'),count:15,size:10,minY:30,maxY:39},
  // depth host + ores (overworld): old y=0..3 rebased to the 1.20 world bottom (above_bottom)
  {id:'stone_depth',block:'stone_depth',dim:OW,target:stoneTarget,count:1,size:8,minY:0,maxY:3,aboveBottom:true},
  {id:'ore_depth_cinnebar',dim:OW,target:modTarget('stone_depth'),count:1,size:4,minY:0,maxY:3,rarity:16,aboveBottom:true},
  {id:'ore_depth_zirconium',dim:OW,target:modTarget('stone_depth'),count:1,size:4,minY:0,maxY:3,rarity:16,aboveBottom:true},
  {id:'ore_depth_borax',dim:OW,target:modTarget('stone_depth'),count:1,size:4,minY:0,maxY:3,rarity:16,aboveBottom:true},
  // nether
  {id:'ore_nether_uranium',dim:NE,target:blockTarget('netherrack'),count:8,size:6,minY:0,maxY:127},
  {id:'ore_nether_tungsten',dim:NE,target:blockTarget('netherrack'),count:10,size:10,minY:0,maxY:127},
  {id:'ore_nether_sulfur',dim:NE,target:blockTarget('netherrack'),count:26,size:12,minY:0,maxY:127},
  {id:'ore_nether_fire',dim:NE,target:blockTarget('netherrack'),count:24,size:6,minY:0,maxY:127},
  {id:'ore_nether_coal',dim:NE,target:blockTarget('netherrack'),count:8,size:32,minY:16,maxY:111},
  {id:'ore_nether_cobalt',dim:NE,target:blockTarget('netherrack'),count:2,size:6,minY:100,maxY:125},
  {id:'stone_depth_nether',block:'stone_depth_nether',dim:NE,target:blockTarget('netherrack'),count:1,size:8,minY:0,maxY:3},
  {id:'stone_depth_nether',block:'stone_depth_nether',dim:NE,target:blockTarget('netherrack'),count:1,size:8,minY:125,maxY:127,suffix:'high'},
  {id:'ore_depth_nether_neodymium',dim:NE,target:modTarget('stone_depth_nether'),count:1,size:4,minY:0,maxY:3,rarity:16,suffix:'low'},
  {id:'ore_depth_nether_neodymium',dim:NE,target:modTarget('stone_depth_nether'),count:1,size:4,minY:125,maxY:127,rarity:16,suffix:'high'},
  // end
  {id:'ore_tikite',dim:EN,target:blockTarget('end_stone'),count:8,size:6,minY:0,maxY:127},
];

// CE twinVein list (batch 1071): only these overworld ores get a deepslate twin. Coltan is
// omitted because the port still does not generate base ore_coltan (old coltan deposit deferred;
// CE's coltan random spawn is also off by default). Keep in sync with DeepslateOreData.
const DEEPSLATE_TWINS = new Set([
  'ore_uranium','ore_thorium','ore_titanium','ore_sulfur','ore_aluminium','ore_copper',
  'ore_fluorite','ore_niter','ore_tungsten','ore_lead','ore_beryllium','ore_rare',
  'ore_cinnebar','ore_cobalt','ore_lignite','ore_asbestos',
]);

const report=[['feature','dim','target','count','size','minY','maxY','suffix']];
const seen=new Set();
const gatedMod=(dim,features)=>JSON.stringify({type:'hbm1201machine:gated_add_features',biomes:dim,features:'hbm1201resource:'+features,step:'underground_ores',flag:'ores'},null,2)+'\n';
for(const s of specs){
  const featureId=(s.block||s.id);
  const cfgId=featureId;
  const target=s.target;
  const state={Name:'hbm1201resource:'+(s.block||s.id)};
  const deepslate = s.dim===OW && target===stoneTarget && DEEPSLATE_TWINS.has(s.id);
  const targets=[{target,state}];
  if (s.id === 'stone_depth') {
    // 1.20's world bottom is deepslate; depth rock must replace both stone and deepslate.
    targets.push({
      target:{predicate_type:'minecraft:tag_match',tag:'minecraft:deepslate_ore_replaceables'},
      state
    });
  }
  if(deepslate){
    targets.push({
      target:{predicate_type:'minecraft:tag_match',tag:'minecraft:deepslate_ore_replaceables'},
      state:{Name:'hbm1201resource:'+s.id+'_deepslate'}
    });
  }
  const config={type:'minecraft:ore',config:{size:s.size,discard_chance_on_air_exposure:0.0,targets}};
  fs.writeFileSync(CFG+'/'+cfgId+'.json',JSON.stringify(config,null,2)+'\n');

  const suffix=s.suffix?('_'+s.suffix):'';
  const placedId=(s.block||s.id)+suffix;
  const placement=[];
  if(s.rarity) placement.push({type:'minecraft:rarity_filter',chance:s.rarity});
  else placement.push({type:'minecraft:count',count:s.count});
  placement.push({type:'minecraft:in_square'});
  placement.push({type:'minecraft:height_range',height:{type:'minecraft:uniform',
    min_inclusive:s.aboveBottom?{above_bottom:s.minY}:{absolute:s.minY},
    max_inclusive:s.aboveBottom?{above_bottom:s.maxY}:{absolute:s.maxY}}});
  placement.push({type:'minecraft:biome'});
  fs.writeFileSync(PLACED+'/'+placedId+'.json',JSON.stringify({feature:'hbm1201resource:'+cfgId,placement},null,2)+'\n');

  const modId='add_'+placedId;
  fs.writeFileSync(MODS+'/'+modId+'.json',gatedMod(s.dim,placedId));

  // CE twinVein: the same band measured from the world's bottom, same count.
  // (floor(0) is not possible here: every twin's base count is >= 1.)
  if(deepslate && !s.suffix){
    const dsId=(s.block||s.id)+'_deepslate';
    const dsMinY=s.minY-64, dsMaxY=s.maxY-64;
    if(dsMinY < -64 || dsMaxY > 0) throw new Error('deepslate twin band out of range: '+dsId+' '+dsMinY+'..'+dsMaxY);
    const dsPlacement=[
      {type:'minecraft:count',count:s.count},
      {type:'minecraft:in_square'},
      {type:'minecraft:height_range',height:{type:'minecraft:uniform',min_inclusive:{above_bottom:s.minY},max_inclusive:{above_bottom:s.maxY}}},
      {type:'minecraft:biome'}
    ];
    fs.writeFileSync(PLACED+'/'+dsId+'.json',JSON.stringify({feature:'hbm1201resource:'+cfgId,placement:dsPlacement},null,2)+'\n');
    fs.writeFileSync(MODS+'/add_'+dsId+'.json',gatedMod(s.dim,dsId));
    report.push([cfgId,s.dim,JSON.stringify(target),s.count,s.size,dsMinY,dsMaxY,'deepslate']);
  }
  report.push([cfgId,s.dim,JSON.stringify(target),s.count,s.size,s.minY,s.maxY,suffix||'-']);
  seen.add(cfgId);
}
fs.writeFileSync(ROOT+'/hbm_work/ports/ore_worldgen_report.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({specs:specs.length,configured:seen.size});
