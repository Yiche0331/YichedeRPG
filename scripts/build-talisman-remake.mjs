import {emitPixels} from './functional-art.mjs';
import fs from 'node:fs';
import assert from 'node:assert/strict';
import {sealPress,designs,talismanModel,talismanAtlas} from './talisman-designs.mjs';
const check=process.argv.includes('--check'),items=[];
function emit(file,value){if(process.argv.includes('--functional')&&!file.includes('spirit_talisman_altar')&&!file.includes('manifest'))return;const data=typeof value==='string'?value:JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n'),data,file);else{fs.mkdirSync(file.slice(0,file.lastIndexOf('/')),{recursive:true});fs.writeFileSync(file,data);}}
for(const [id,d]of Object.entries(designs)){
 const model=talismanModel(id),modelPath=`${d.block?'block':'item'}/${id}`;
 emit(`src/main/resources/assets/yichederrpg/models/${modelPath}.json`,model);
 if(d.block){const k=sealPress();emitPixels(emit,k.location,k.material());}
 else emit(`src/main/texture_sources/item/talisman_surface/${id}.txt`,talismanAtlas(d.theme,!!d.tier));
 items.push({id,version:d.block?'1.1.209':d.tier?'1.1.165':'1.1.164',family:d.family,active:d.active??null,tier:d.tier??null,block:!!d.block,modelPath,concept:d.concept,cubes:model.elements.length});
}
emit('scripts/talisman-remake-manifest.json',{version:'1.1.209',batch:'2.2',revision:3,familyPolicy:'Six talismans belong to the same paper-talisman series. Each tier has matching blank and imprinted paper, never a frame or scroll.',items});
console.log(`${check?'Verified':'Generated'} ${items.length} talisman workshop assets / ${items.reduce((n,r)=>n+r.cubes,0)} cuboids`);
