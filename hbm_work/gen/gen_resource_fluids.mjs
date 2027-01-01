import fs from 'node:fs';
import path from 'node:path';
const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const TSV=ROOT+'/hbm_work/ports/old_fluids.tsv';
const TRAITS=ROOT+'/hbm_work/ports/old_fluid_traits.tsv';
const ICONS='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/gui/fluids';

const rows=fs.readFileSync(TSV,'utf8').trim().split('\n').slice(1)
  .filter(l=>!l.startsWith('none\t')).map(l=>l.split('\t'));
const traitHeader=fs.readFileSync(TRAITS,'utf8').trim().split('\n')[0].split('\t');
const traitRows=new Map();
for(const line of fs.readFileSync(TRAITS,'utf8').trim().split('\n').slice(1)){
  const c=line.split('\t'); const o={}; traitHeader.forEach((h,i)=>o[h]=c[i]??''); traitRows.set(o.id,o);
}
const num=(v,d=0)=>{const n=Number(String(v||'').replace(/_/g,'')); return Number.isFinite(n)?n:d;};
const hex=v=>v? '0xFF'+String(v).replace(/^0x/i,'').toUpperCase() : '-1';

const FLAG=[['gaseous','GASEOUS'],['gaseousArt','GASEOUS_ART'],['liquid','LIQUID'],['viscous','VISCOUS'],
  ['plasma','PLASMA'],['antimatter','ANTIMATTER'],['leadContainer','LEAD_CONTAINER'],['noContainer','NO_CONTAINER'],
  ['noId','NO_ID'],['unsiphonable','UNSIPHONABLE'],['delicious','DELICIOUS'],['poison','POISON'],
  ['poisonWithering','POISON_WITHERING'],['polluting','POLLUTING'],['heatable','HEATABLE'],
  ['coolable','COOLABLE'],['toxin','TOXIN']];

const texDir=RES+'/src/main/resources/assets/hbm1201resource/textures/fluid'; fs.mkdirSync(texDir,{recursive:true});
const lines=[]; let missing=0, noTraits=0;
for(const [id,name,color] of rows){
  const t=traitRows.get(id);
  if(!t){noTraits++; console.warn('no traits for',id);}
  const mask=FLAG.filter(([col])=>num(t?.[col])===1).map(([,name])=>`FluidInfo.${name}`).join(' | ')||'0';
  const f=v=>`${num(v).toFixed(3).replace(/0+$/,'').replace(/\.$/,'.0')}F`;
  const d=v=>`${num(v).toFixed(2).replace(/0+$/,'').replace(/\.$/,'.0')}D`;
  const grade=t?.combustibleGrade&&/^[A-Z]+$/.test(t.combustibleGrade)?t.combustibleGrade:'NONE';
  lines.push(`        new FluidInfo("${id}", "${name}", 0xFF${color.toUpperCase()}, ${num(t?.temp,20)}, ${mask}, `
    +`${num(t?.flammableEnergy)}L, FluidInfo.FuelGrade.${grade}, ${num(t?.combustibleEnergy)}L, `
    +`${num(t?.corrosive)}, ${num(t?.poisonLevel)}, ${f(t?.ventRadiation)}, ${d(t?.pwrModerator)}, ${num(t?.pheromone)}, `
    +`${hex(t?.canisterColor)}, ${hex(t?.gasBottleColor)}, ${hex(t?.gasLabelColor)})`);
  const src=path.join(ICONS,id+'.png');
  if(fs.existsSync(src)) fs.copyFileSync(src,path.join(texDir,id+'_still.png'));
  else { missing++; fs.copyFileSync(path.join(ICONS,'water.png'),path.join(texDir,id+'_still.png')); }
}
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/fluid/FluidData.java',
`package org.ffp.hbm1201resource.common.fluid;\n\nimport java.util.List;\n\n/** Generated from hbm_work/ports/old_fluids.tsv + old_fluid_traits.tsv — do not edit by hand. */\npublic final class FluidData {\n\n    public static final List<FluidInfo> ALL = List.of(\n${lines.join(',\n')}\n    );\n\n    private FluidData() {}\n}\n`);

// Sanity report for the audit.
const report=['id\ttemp\ttraits\tflammable\tgrade\tcombustible\tcorrosive\tradiation\tpwr\tpheromone\tcanister\tgasBottle\tgasLabel'];
for(const [id] of rows){
  const t=traitRows.get(id)||{};
  const mask=FLAG.filter(([col])=>num(t[col])===1).map(([,name])=>name).join('+')||'0';
  report.push([id,num(t.temp,20),mask,num(t.flammableEnergy),t.combustibleGrade||'NONE',num(t.combustibleEnergy),num(t.corrosive),num(t.ventRadiation),num(t.pwrModerator),num(t.pheromone),t.canisterColor||'',t.gasBottleColor||'',t.gasLabelColor||''].join('\t'));
}
fs.writeFileSync(ROOT+'/hbm_work/ports/fluid_trait_report.tsv',report.join('\n')+'\n');
console.log({fluids:rows.length,missingIcons:missing,noTraits,canister:rows.filter(r=>traitRows.get(r[0])?.canisterColor).length,gasTank:rows.filter(r=>traitRows.get(r[0])?.gasBottleColor).length,tanks:rows.filter(r=>num(traitRows.get(r[0])?.noContainer)===0).length});
