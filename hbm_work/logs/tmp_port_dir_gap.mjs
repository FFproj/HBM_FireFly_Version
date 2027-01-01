import fs from 'node:fs';
const R='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const I=R+'/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init';
const read=f=>fs.readFileSync(f,'utf8');
const ports=new Map();
for(const m of read(I+'/MachinePorts.java').matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)){
  const s=new Set(); for(const c of m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)) s.add(`${+c[1]},${+c[2]},${+c[3]}`);
  ports.set(m[1],s);
}
const dirs=new Map(); const src=read(I+'/MachinePortDirections.java');
for(const m of src.matchAll(/raw\.put\("([^"]+)",\s*"([^"]*)"\);/g)){const s=new Set(); for(const p of m[2].split(';')){const [c,d]=p.split('='); if(c&&d)s.add(c);} dirs.set(m[1],s);}
let missing=[]; let partial=[];
for(const [m,cells] of [...ports.entries()].sort()){
  const d=dirs.get(m); if(!d){missing.push(`${m}(${cells.size})`); continue;}
  const no=[...cells].filter(c=>!d.has(c)); if(no.length) partial.push(`${m}(${no.length}/${cells.size}: ${no.join(' ')})`);
}
console.log('machines with ports but no direction table:',missing.length); console.log(missing.join(', '));
console.log('\npartial direction gaps:',partial.length); console.log(partial.join('\n'));
