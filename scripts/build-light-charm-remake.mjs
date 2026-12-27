import fs from 'node:fs';
import assert from 'node:assert/strict';
import {lightDesigns,utilityDesigns,charmModel,charmAtlas} from './light-charm-designs.mjs';
const check=process.argv.includes('--check'),items=[];
function emit(file,value){const data=typeof value==='string'?value:JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n'),data,file);else{fs.mkdirSync(file.slice(0,file.lastIndexOf('/')),{recursive:true});fs.writeFileSync(file,data);}}
function write(id,family,design,stable){const model=charmModel(id);emit(`src/main/resources/assets/yichederrpg/models/item/${id}.json`,model);emit(`src/main/texture_sources/item/light_charm_surface/${id}.txt`,charmAtlas(design.theme));items.push({id,family,stable,concept:design.concept,cubes:model.elements.length});}
for(const [family,design]of Object.entries(lightDesigns))for(const stable of [false,true])write(`${stable?'stable_':''}${family}_charm`,family,design,stable);
for(const [id,design]of Object.entries(utilityDesigns))write(id,id,design,false);
emit('scripts/light-charm-remake-manifest.json',{version:'1.1.163',batch:'2.1',familyPolicy:'Only the base charm and stable upgrade of the same light source share a scaffold. Different light sources have independently authored full constructions.',items});
console.log(`${check?'Verified':'Generated'} ${items.length} light charms / ${items.reduce((n,r)=>n+r.cubes,0)} cuboids`);
