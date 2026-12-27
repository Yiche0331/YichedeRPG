import fs from 'node:fs';
import assert from 'node:assert/strict';
import {equipmentAtlas} from './equipment-materials.mjs';
import {designs,accessoryModel} from './accessory-designs.mjs';
const root='src/main/resources/assets/yichederrpg',check=process.argv.includes('--check');
function emit(file,value){const data=typeof value==='string'?value:JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n'),data,file);else{fs.mkdirSync(file.slice(0,file.lastIndexOf('/')),{recursive:true});fs.writeFileSync(file,data);}}
const manifest=[];
for(const [id,design]of Object.entries(designs)){
 const model=accessoryModel(id);emit(`${root}/models/item/${id}.json`,model);emit(`src/main/texture_sources/item/accessory_surface/${id}.txt`,equipmentAtlas(design.theme));
 manifest.push({id,kind:id.endsWith('_necklace')?'necklace':'ring',concept:design.concept,cubes:model.elements.length});
}
emit('scripts/accessory-remake-manifest.json',{version:'1.1.162',batch:1,revision:2,items:manifest});
console.log(`${check?'Verified':'Generated'} ${manifest.length} individually constructed accessories / ${manifest.reduce((n,r)=>n+r.cubes,0)} cuboids`);
