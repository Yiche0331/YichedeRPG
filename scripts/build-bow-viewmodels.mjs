import fs from 'node:fs';
import assert from 'node:assert/strict';
import {bowIds,bowModel} from './bow-models.mjs';
const check=process.argv.includes('--check');
function emit(path,value){const data=JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(path,'utf8').replace(/\r\n/g,'\n'),data,path);else{fs.mkdirSync(path.slice(0,path.lastIndexOf('/')),{recursive:true});fs.writeFileSync(path,data);}}
for(const id of bowIds){
 const m=bowModel(id,0,true).model;
 const bones=[{name:'root',pivot:[0,0,0]},...['body','upper','lower','arrow','string_upper','string_lower'].map(name=>({name,parent:'root',pivot:name==='upper'?[0,2.5,0]:name==='lower'?[0,-2.5,0]:[0,0,0],cubes:[]}))];
 for(const e of m.elements){
  if(e.name==='string_1'||e.name==='string_-1')continue;
  const group=e.name.startsWith('string_tip_')?(e.name.endsWith('_1')?'upper':'lower'):e.name.includes(':')?e.name.split(':')[0]:'arrow';
  const cube={origin:[8-e.to[0],e.from[1]-8,e.from[2]-8],size:e.to.map((v,i)=>v-e.from[i]),uv:{}};
  for(const [f,v] of Object.entries(e.faces))cube.uv[f]={uv:v.uv.slice(0,2),uv_size:[v.uv[2]-v.uv[0],v.uv[3]-v.uv[1]]};
  if(e.rotation){cube.pivot=[8-e.rotation.origin[0],e.rotation.origin[1]-8,e.rotation.origin[2]-8];cube.rotation=[-e.rotation.angle,0,0];}
  bones.find(b=>b.name===group).cubes.push(cube);
 }
 const face=m.elements.find(e=>e.name==='string_1').faces;
 for(const name of ['string_upper','string_lower'])bones.find(b=>b.name===name).cubes.push({origin:[-.065,-.5,-.065],size:[.13,1,.13],uv:Object.fromEntries(Object.entries(face).map(([f,v])=>[f,{uv:v.uv.slice(0,2),uv_size:[v.uv[2]-v.uv[0],v.uv[3]-v.uv[1]]}]))});
 emit(`src/main/resources/assets/yichederrpg/geo/bow/${id}.geo.json`,{format_version:'1.12.0','minecraft:geometry':[{description:{identifier:'geometry.'+id,texture_width:16,texture_height:16,visible_bounds_width:4,visible_bounds_height:4,visible_bounds_offset:[0,0,0]},bones}]});
}
// Legal no-op resource; real draw poses are applied in code, not by an animation controller.
emit('src/main/resources/assets/yichederrpg/animations/bow/viewmodel.animation.json',{format_version:'1.8.0',animations:{'animation.yichederrpg.bow.reference':{loop:true,animation_length:1,bones:{}}}});
console.log(`${check?'Verified':'Generated'} eight GeckoLib bows with articulated limbs, continuous strings and arrow bones`);
