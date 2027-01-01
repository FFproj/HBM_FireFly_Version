import fs from 'node:fs';
import path from 'node:path';

const ROOT='C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES=ROOT+'/hbm1.20.1_machine/hbm1201machine';
const TSV=ROOT+'/hbm_work/ports/old_materials.tsv';
const OLD_ITEMS='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/items';
const OLD_BLOCKS='C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/blocks';
const OLD_LANG='C:/Users/Administrator/hbm_jar_x/assets/hbm/lang';

const rows=fs.readFileSync(TSV,'utf8').trim().split('\n').slice(1).map(l=>l.split('\t'));
const shapePrefix={FRAGMENT:'fragment',DUST:'powder',DUSTTINY:'dust_tiny',NUGGET:'nugget',WIRE:'wire',BOLT:'bolt',BILLET:'billet',INGOT:'ingot',GEM:'gem',CRYSTAL:'crystal',PLATE:'plate',CASTPLATE:'plate_cast',WELDEDPLATE:'plate_welded',SHELL:'shell',PIPE:'pipe',DENSEWIRE:'wire_dense',BLOCK:'block'};
const shapeDisplay={FRAGMENT:'Fragment',DUST:'Dust',DUSTTINY:'Tiny Dust',NUGGET:'Nugget',WIRE:'Wire',BOLT:'Bolt',BILLET:'Billet',INGOT:'Ingot',GEM:'Gem',CRYSTAL:'Crystal',PLATE:'Plate',CASTPLATE:'Cast Plate',WELDEDPLATE:'Welded Plate',SHELL:'Shell',PIPE:'Pipe',DENSEWIRE:'Dense Wire',BLOCK:'Block'};

const itemFiles=new Set(fs.readdirSync(OLD_ITEMS));
const blockFiles=new Set(fs.readdirSync(OLD_BLOCKS));
const firstWithPrefix=p=>[...itemFiles].filter(f=>f.startsWith(p+'_')&&f.endsWith('.png')).sort()[0];
const fallbackBase={FRAGMENT:'fragment_iron.png',DUST:'dust.png',DUSTTINY:'dust.png',NUGGET:'nugget.png',WIRE:'wire_fine.png',BOLT:'bolt.png',BILLET:'billet_uranium.png',INGOT:'ingot_raw.png',GEM:'gem_alexandrite.png',CRYSTAL:'crystal_thorium.png',PLATE:'plate_steel.png',CASTPLATE:'plate_cast.png',WELDEDPLATE:'plate_welded.png',SHELL:'shell.png',PIPE:'pipe.png',DENSEWIRE:'wire_dense.png'};

const itemModelDir=RES+'/src/main/resources/assets/hbm1201resource/models/item';
const blockModelDir=RES+'/src/main/resources/assets/hbm1201resource/models/block';
const blockstateDir=RES+'/src/main/resources/assets/hbm1201resource/blockstates';
const itemTexDir=RES+'/src/main/resources/assets/hbm1201resource/textures/item';
const blockTexDir=RES+'/src/main/resources/assets/hbm1201resource/textures/block';
for(const d of [itemModelDir,blockModelDir,blockstateDir,itemTexDir,blockTexDir]) fs.mkdirSync(d,{recursive:true});

let items=0,blocks=0,missingTex=0;
const dataLines=[];
const report=[['id','material','type','kind','texture']];
for(const r of rows){
  const [id,legacy,light,dark,molten,type,shapesS]=r;
  const shapes=shapesS?shapesS.split('+'):[];
  const color=c=>'0x'+String(c).replace(/^FF/,'').toUpperCase();
  dataLines.push(`        new MaterialInfo("${id}", ${legacy}, ${color(light)}, ${color(dark)}, ${color(molten)}, ${type==='metal'}, List.of(${shapes.map(s=>`MaterialShape.${s}`).join(', ')}))`);
  for(const s of shapes){
    const prefix=shapePrefix[s];
    const itemId=prefix+'_'+id;
    if(s==='BLOCK'){
      blocks++;
      const exact='block_'+id+'.png';
      const src=blockFiles.has(exact)?path.join(OLD_BLOCKS,exact):path.join(OLD_BLOCKS,'block_steel.png');
      if(!blockFiles.has(exact)) missingTex++;
      fs.copyFileSync(src,path.join(blockTexDir,itemId+'.png'));
      fs.writeFileSync(path.join(blockstateDir,itemId+'.json'),JSON.stringify({variants:{'':{model:'hbm1201resource:block/'+itemId}}},null,2)+'\n');
      fs.writeFileSync(path.join(blockModelDir,itemId+'.json'),JSON.stringify({parent:'minecraft:block/cube_all',textures:{all:'hbm1201resource:block/'+itemId}},null,2)+'\n');
      fs.writeFileSync(path.join(itemModelDir,itemId+'.json'),JSON.stringify({parent:'hbm1201resource:block/'+itemId},null,2)+'\n');
      report.push([id,id,s,'block',exact]);
    } else {
      items++;
      const exact=prefix+'_'+id+'.png';
      let tex=null;
      if(itemFiles.has(exact)) tex=exact;
      else { tex=firstWithPrefix(prefix)||fallbackBase[s]; missingTex++; }
      fs.copyFileSync(path.join(OLD_ITEMS,tex),path.join(itemTexDir,itemId+'.png'));
      fs.writeFileSync(path.join(itemModelDir,itemId+'.json'),JSON.stringify({parent:'minecraft:item/generated',textures:{layer0:'hbm1201resource:item/'+itemId}},null,2)+'\n');
      report.push([id,id,s,'item',tex]);
    }
  }
}

const pkg='package org.ffp.hbm1201resource.common.material;\n\nimport com.fireflytech.core.api.material.MaterialShape;\n\nimport java.util.List;\n\n/** Generated from hbm_work/ports/old_materials.tsv — do not edit by hand. */\npublic final class MaterialData {\n\n    public static final List<MaterialInfo> ALL = List.of(\n';
fs.writeFileSync(RES+'/src/main/java/org/ffp/hbm1201resource/common/material/MaterialData.java',pkg+dataLines.join(',\n')+'\n    );\n\n    private MaterialData() {}\n}\n');

// Lang
const enPath=RES+'/src/main/resources/assets/hbm1201resource/lang/en_us.json';
const zhPath=RES+'/src/main/resources/assets/hbm1201resource/lang/zh_cn.json';
const en=JSON.parse(fs.readFileSync(enPath,'utf8')); const zh=JSON.parse(fs.readFileSync(zhPath,'utf8'));
const oldLang=fs.readFileSync(path.join(OLD_LANG,'en_US.lang'),'utf8');
const matNames={}; for(const m of oldLang.matchAll(/^hbmmat\.([a-z0-9_]+)=(.*)$/gim)) matNames[m[1].toLowerCase()]=m[2].trim();
const title=s=>s.split('_').map(w=>w.charAt(0).toUpperCase()+w.slice(1)).join(' ');
for(const r of rows){
  const id=r[0]; const display=matNames[id]||title(id);
  const shapes=r[6]?r[6].split('+'):[];
  for(const s of shapes){
    const prefix=shapePrefix[s]; const itemId=prefix+'_'+id;
    if(s==='BLOCK'){ en['block.hbm1201resource.'+itemId]=display+' Block'; zh['block.hbm1201resource.'+itemId]=display+'块'; }
    else { en['item.hbm1201resource.'+itemId]=display+' '+shapeDisplay[s]; zh['item.hbm1201resource.'+itemId]=display+shapeDisplay[s]; }
  }
}
fs.writeFileSync(enPath,JSON.stringify(en,null,2)+'\n'); fs.writeFileSync(zhPath,JSON.stringify(zh,null,2)+'\n');
fs.writeFileSync(ROOT+'/hbm_work/ports/material_content_report.tsv',report.map(r=>r.join('\t')).join('\n')+'\n');
console.log({materials:rows.length,items,blocks,missingTex});
