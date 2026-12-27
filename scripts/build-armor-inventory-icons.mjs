// Deterministic inventory art rendered directly from the accepted native armor geometry.
// Does not edit existing bitmap art: new assets have their own texture path.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import {createRequire} from 'node:module';
import {render} from './preview-armor-geometry.mjs';
const sharp=createRequire(import.meta.url)(process.env.SHARP_MODULE||'sharp');
const sets=JSON.parse(fs.readFileSync('build/reports/named-armor-geometry.json'));
const output='src/generated/resources/assets/yichederrpg/textures/item/armor_inventory';
const models='src/main/resources/assets/yichederrpg/models/item';
fs.mkdirSync(output,{recursive:true});
const slots={head:'helmet',chest:'chestplate',legs:'leggings',feet:'boots'},manifest=[],previews=[];
for(const set of sets)for(const [slot,suffix] of Object.entries(slots)){
 const candidate=set.id==='myriad_sovereign'?'myriad_sovereign_'+suffix:
  set.id==='training'?'first_job_training_'+suffix:
  fs.readdirSync(models).find(f=>f.endsWith('_'+set.id+'_'+suffix+'.json'))?.slice(0,-5);
 if(!candidate)throw Error('Missing item model '+set.id+suffix);
 let faces=set.faces.filter(f=>f.slot===slot);
 if(slot==='legs')faces=faces.filter(f=>f.part.startsWith('/left_leg')||f.part.startsWith('/right_leg'));
 if(slot==='feet')faces=faces.map(f=>({...f,vertices:f.vertices.map(v=>[v[0]+(f.part.startsWith('/left_leg')?1.2:-1.2),Math.min(v[1],-18),...v.slice(2)])}));
 const png=await render({id:set.id,faces},64,64,.35,{mannequin:false,fit:true});
 const raw=await sharp(png).ensureAlpha().raw().toBuffer();
 const visible=Array.from({length:64*64},(_,i)=>raw[i*4+3]>127?1:0).reduce((a,b)=>a+b,0);
 if(visible<30||visible>3700)throw Error('Invalid icon coverage '+candidate+': '+visible);
 fs.writeFileSync(path.join(output,candidate+'.png'),png);
 manifest.push({item:candidate,slot,pixels:visible,sha256:crypto.createHash('sha256').update(png).digest('hex')});
 previews.push({input:png,left:20+(manifest.length-1)%16*76,top:60+Math.floor((manifest.length-1)/16)*82});
}
if(manifest.length!==148)throw Error('Incomplete armor icon coverage');
fs.writeFileSync('build/reports/armor-inventory-icons.json',JSON.stringify(manifest,null,2));
const width=16*76+40,height=80+Math.ceil(148/16)*82;
await sharp(Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}"><rect width="100%" height="100%" fill="#172333"/><text x="20" y="30" fill="#dceafa" font-size="22" font-family="Microsoft JhengHei">148 件護甲背包圖示 · 每套依序：頭／胸／腿／靴</text></svg>`)).composite(previews).png().toFile('build/reports/armor-inventory-contact.png');
console.log('Generated '+manifest.length+' native-geometry inventory icons; source icons untouched.');
