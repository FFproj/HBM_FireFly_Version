// Extract legacy FluidType traits/temperature/container colors from Fluids.java.
// Output: hbm_work/ports/old_fluid_traits.tsv
import fs from 'node:fs';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const SRC=ROOT+'/_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm/inventory/fluid/Fluids.java';
const OUT=ROOT+'/hbm_work/ports/old_fluid_traits.tsv';
const src=fs.readFileSync(SRC,'utf8');

/** Find the index just after the matching close paren for an opening paren at `open`. */
function closeParen(text, open){
  let depth=0, inStr=false, inChr=false, esc=false;
  for(let i=open;i<text.length;i++){
    const c=text[i];
    if(esc){esc=false;continue;}
    if(c==='\\'){esc=true;continue;}
    if(inStr){if(c==='"')inStr=false;continue;}
    if(inChr){if(c==="'")inChr=false;continue;}
    if(c==='"'){inStr=true;continue;}
    if(c==="'"){inChr=true;continue;}
    if(c==='(')depth++;
    else if(c===')'){depth--; if(depth===0)return i;}
  }
  return -1;
}
function splitTop(text){
  const out=[]; let depth=0,start=0,inStr=false,esc=false;
  for(let i=0;i<text.length;i++){
    const c=text[i];
    if(esc){esc=false;continue;}
    if(c==='\\'){esc=true;continue;}
    if(inStr){if(c==='"')inStr=false;continue;}
    if(c==='"'){inStr=true;continue;}
    if(c==='('||c==='['||c==='{')depth++;
    else if(c===')'||c===']'||c==='}')depth--;
    else if(c===','&&depth===0){out.push(text.slice(start,i).trim());start=i+1;}
  }
  out.push(text.slice(start).trim());
  return out.filter(Boolean);
}
const num=s=>Number(String(s).replace(/_/g,'').replace(/[fF]$/,''));

const traits={
  gaseous:0,gaseousArt:0,liquid:0,viscous:0,plasma:0,antimatter:0,leadContainer:0,
  noContainer:0,noId:0,unsiphonable:0,delicious:0,poison:0,poisonWithering:0,
  polluting:0,ventRadiation:0,
  flammableEnergy:0,combustibleGrade:'NONE',combustibleEnergy:0,corrosive:0,poisonLevel:0,
  heatable:0,coolable:0,toxin:0,pheromone:0,pwrModerator:0,heatSteps:'',coolTarget:'',coolHeat:0
};
const rows=[];
// Each definition is `NAME = new FluidType(...)` at the start of a line in init().
const defRe=/^[ \t]*([A-Z0-9_]+)[ \t]*=[ \t]*new FluidType\(/gm;
let m;
while((m=defRe.exec(src))){
  // Extract the whole statement up to the terminating semicolon (paren-aware).
  const start=m.index;
  let end=start, depth=0, inStr=false, esc=false;
  for(let i=start;i<src.length;i++){
    const c=src[i];
    if(esc){esc=false;continue;}
    if(c==='\\'){esc=true;continue;}
    if(inStr){if(c==='"')inStr=false;continue;}
    if(c==='"'){inStr=true;continue;}
    if(c==='(')depth++;
    else if(c===')')depth--;
    else if(c===';'&&depth===0){end=i;break;}
  }
  const stmt=src.slice(start,end+1);
  const open=stmt.indexOf('(');
  const ctorClose=closeParen(stmt,open);
  if(ctorClose<0) continue;
  const ctorArgs=splitTop(stmt.slice(open+1,ctorClose));
  // Constructor: (name,color,p,f,r,symbol) or (id,name,color,p,f,r,symbol)
  let name=null;
  for(const a of ctorArgs){
    if(/^".*"$/.test(a)){name=a.slice(1,-1);break;}
  }
  if(!name) continue;
  const id=name.toLowerCase();
  const t={...traits};
  let temp=20, canister=-1, gasBottle=-1, gasLabel=-1;
  // Walk chained calls after the constructor.
  let i=ctorClose+1;
  while(i<stmt.length){
    const dot=stmt.indexOf('.',i);
    if(dot<0) break;
    const pm=stmt.slice(dot).match(/^\.([A-Za-z0-9_]+)\(/);
    if(!pm) break;
    const popen=dot+pm[0].length-1;
    const pclose=closeParen(stmt,popen);
    if(pclose<0) break;
    const args=splitTop(stmt.slice(popen+1,pclose));
    switch(pm[1]){
      case 'setTemp':
        if(args[0]!==undefined) temp=num(args[0]);
        break;
      case 'addContainers':
        for(const a of args){
          let cm=a.match(/new\s+CD_Canister\(\s*([^)]*)\)/);
          if(cm){canister=num(cm[1]);continue;}
          cm=a.match(/new\s+CD_Gastank\(\s*([^,]+),\s*([^)]*)\)/);
          if(cm){gasBottle=num(cm[1]);gasLabel=num(cm[2]);}
        }
        break;
      case 'addTraits':
        for(const a of args) applyTrait(a,t);
        break;
    }
    i=pclose+1;
  }
  rows.push({id,name,temp,canister,gasBottle,gasLabel,...t});
  defRe.lastIndex=end;
}

function applyTrait(arg,t){
  const a=arg.trim();
  const aliases={
    GASEOUS:'gaseous',EVAP:'gaseousArt',LIQUID:'liquid',VISCOUS:'viscous',PLASMA:'plasma',
    ANTI:'antimatter',LEADCON:'leadContainer',NOCON:'noContainer',NOID:'noId',
    UNSIPHONABLE:'unsiphonable',DELICIOUS:'delicious'
  };
  if(aliases[a]){t[aliases[a]]=1;return;}
  if(/^P_(OIL|FUEL|FUEL_LEADED|GAS|LIQUID_GAS)$/.test(a)){t.polluting=1;return;}
  let x=a.match(/^new\s+FT_Flammable\(([^)]*)\)/);
  if(x){t.flammableEnergy=num(x[1]);return;}
  x=a.match(/^new\s+FT_Combustible\(\s*FuelGrade\.([A-Z]+)\s*,\s*([^)]*)\)/);
  if(x){t.combustibleGrade=x[1];t.combustibleEnergy=num(x[2]);return;}
  x=a.match(/^new\s+FT_Corrosive\(([^)]*)\)/);
  if(x){t.corrosive=num(x[1]);return;}
  x=a.match(/^new\s+FT_Poison\(([^,]+),\s*([^)]*)\)/);
  if(x){t.poison=1;t.poisonWithering=x[1].trim()==='true'?1:0;t.poisonLevel=num(x[2]);return;}
  x=a.match(/^new\s+FT_VentRadiation\(([^)]*)\)/);
  if(x){t.ventRadiation=num(x[1]);return;}
  if(/^new\s+FT_Polluting\(/.test(a)){t.polluting=1;return;}
  x=a.match(/^new\s+FT_Pheromone\(([^)]*)\)/);
  if(x){t.pheromone=num(x[1]);return;}
  x=a.match(/^new\s+FT_PWRModerator\(([^)]*)\)/);
  if(x){t.pwrModerator=num(x[1]);return;}
  if(/^new\s+FT_Heatable\(/.test(a)){t.heatable=1;return;}
  if(/^new\s+FT_Coolable\(/.test(a)){t.coolable=1;return;}
  if(/^new\s+FT_Toxin\(/.test(a)){t.toxin=1;return;}
  // Unknown trait (Heat/Cool/PWR/Pheromone/Toxin) is out of M3 scope.
  t.unknown=(t.unknown?t.unknown+',':'')+a;
}

// Traits added by `FLUID.addTraits(...)` after the definitions (heat/cool/turbine/PWR/toxin/pheromone).
const byName=new Map(rows.map(r=>[r.name,r]));
const mutRe=/^[ \t]*([A-Z0-9_]+)\.addTraits\(/gm;
let mm;
while((mm=mutRe.exec(src))){
  const row=byName.get(mm[1]); if(!row) continue;
  const open=src.indexOf('(',mm.index);
  const close=closeParen(src,open);
  if(close<0) continue;
  const args=splitTop(src.slice(open+1,close));
  for(const a of args){
    if(/^new\s+FT_Heatable\(/.test(a)){
      row.heatable=1;
      const steps=[];
      for(const s of a.matchAll(/\.addStep\(\s*([^,]+),\s*([^,]+),\s*([A-Z0-9_]+),\s*([^)]+)\)/g))
        steps.push(`${num(s[1])}:${num(s[2])}:${s[3]}:${num(s[4])}`);
      row.heatSteps=steps.join(';');
    } else if(/^new\s+FT_Coolable\(/.test(a)){
      row.coolable=1;
      const x=a.match(/^new\s+FT_Coolable\(\s*([A-Z0-9_]+)\s*,\s*([^,]+),\s*([^,]+),\s*([^)]+)\)/);
      if(x){row.coolTarget=x[1];row.coolHeat=num(x[4]);}
    } else if(/^new\s+FT_PWRModerator\(/.test(a)){
      const x=a.match(/\(([^)]*)\)/); if(x) row.pwrModerator=num(x[1]);
    } else if(/^new\s+FT_Toxin\(/.test(a)){
      row.toxin=1;
    } else if(/^new\s+FT_Pheromone\(/.test(a)){
      const x=a.match(/\(([^)]*)\)/); if(x) row.pheromone=num(x[1]);
    }
  }
  mutRe.lastIndex=close+1;
}

const header=['id','name','temp','gaseous','gaseousArt','liquid','viscous','plasma','antimatter','leadContainer','noContainer','noId','unsiphonable','delicious','poison','poisonWithering','poisonLevel','polluting','ventRadiation','flammableEnergy','combustibleGrade','combustibleEnergy','corrosive','canisterColor','gasBottleColor','gasLabelColor','heatable','coolable','toxin','pheromone','pwrModerator','heatSteps','coolTarget','coolHeat','unknown'];
const lines=[header.join('\t')];
for(const r of rows){
  const c=v=>v<0?'': '0x'+v.toString(16).toUpperCase();
  lines.push([r.id,r.name,r.temp,r.gaseous,r.gaseousArt,r.liquid,r.viscous,r.plasma,r.antimatter,r.leadContainer,r.noContainer,r.noId,r.unsiphonable,r.delicious,r.poison,r.poisonWithering,r.poisonLevel,r.polluting,r.ventRadiation,r.flammableEnergy,r.combustibleGrade,r.combustibleEnergy,r.corrosive,c(r.canister),c(r.gasBottle),c(r.gasLabel),r.heatable,r.coolable,r.toxin,r.pheromone,r.pwrModerator,r.heatSteps,r.coolTarget,r.coolHeat,r.unknown||''].join('\t'));
}
fs.writeFileSync(OUT,lines.join('\n')+'\n');
const summary={
  fluids:rows.length,
  canister:rows.filter(r=>r.canister>=0).length,
  gasTank:rows.filter(r=>r.gasBottle>=0).length,
  genericTank:rows.filter(r=>!r.noContainer).length,
  leadTank:rows.filter(r=>!r.noContainer).length,
  flammable:rows.filter(r=>r.flammableEnergy>0).length,
  combustible:rows.filter(r=>r.combustibleGrade!=='NONE').length,
  corrosive:rows.filter(r=>r.corrosive>0).length,
  radioactive:rows.filter(r=>r.ventRadiation>0).length,
  polluting:rows.filter(r=>r.polluting).length,
  withUnknown:rows.filter(r=>r.unknown).length
};
console.log(summary);
const unk=rows.filter(r=>r.unknown).slice(0,10).map(r=>r.name+': '+r.unknown);
console.log('unknown sample',unk);
