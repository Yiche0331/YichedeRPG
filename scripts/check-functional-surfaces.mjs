import fs from 'node:fs';
import assert from 'node:assert/strict';
import {root,dirs} from './functional-art.mjs';
import {coplanar} from './functional-plane-check.mjs';

const read=(path)=>JSON.parse(fs.readFileSync(root+'/'+path+'.json','utf8'));
const model=name=>read('models/block/'+name);
const gathered=new Map();
function collect(ref){
 if(gathered.has(ref))return;
 const path=ref.slice('yichederrpg:'.length);
 const data=read('models/'+path);
 gathered.set(ref,data);
 if(data.parent?.startsWith('yichederrpg:'))collect(data.parent);
 if(data.elements?.length){
  assert.deepEqual(coplanar(data.elements),[],path+' has overlapping exterior faces');
 }
}
const blocks=[];
for(const f of fs.readdirSync(root+'/blockstates')){
 if(!f.endsWith('.json'))continue;
 const id=f.slice(0,-5);
 const state=read('blockstates/'+id);
 if(/chaos_fruit_tree|chaos_dao_fruit_block|stone_ore$|dungeon_reward_chest/.test(id)||JSON.stringify(state).includes('stage0'))continue;
 blocks.push(id);
 for(const part of state.multipart?.map(p=>p.apply)??Object.values(state.variants))collect(part.model);
 if(fs.existsSync(root+'/models/item/'+id+'.json'))collect('yichederrpg:item/'+id);
}
assert.equal(blocks.length,61);
const pipe=dir=>model('spirit_fluid_pipe_'+dir).elements;
let combinations=0;
for(let mask=0;mask<64;mask++){
 const parts=pipe('core').concat(...dirs.filter((dir,n)=>mask&(1<<n)).map(pipe));
 assert.deepEqual(coplanar(parts),[],'pipe seams '+mask);
 for(const e of parts){
  for(let i=0;i<3;i++){
   // The BER draws a 3.5-pixel bore. Never put an opaque bar through this volume.
   const clear=[0,1,2].some(axis=>axis!==i&&(e.to[axis]<=6.25||e.from[axis]>=9.75));
   assert(clear,'obstructed pipe '+mask+' '+e.name);
  }
 }
 combinations++;
}
for(const id of ['psynergy_teleport_array','broken_psynergy_teleport_array']){
 const whole=[];
 for(let x=0;x<3;x++)for(let z=0;z<3;z++){
  const tile=model(id+'_tile_'+x+'_'+z);
  const top=tile.elements.at(-1);
  assert.deepEqual(top.faces.up.uv,[x*4,z*4,x*4+4,z*4+4]);
  for(const e of tile.elements){
   assert(e.from[1]>=0&&e.to[1]<=4&&e.to[1]>e.from[1]);
   const offset=p=>[p[0]+16*x,p[1],p[2]+16*z];
   whole.push({...e,from:offset(e.from),to:offset(e.to)});
  }
 }
 assert.deepEqual(coplanar(whole),[]);
}
for(let i=0;i<8;i++){
 const liquid=model('spirit_pool_liquid_level'+i);
 assert.equal(liquid.elements[0].to[1],2+i*2);
 assert.equal(liquid.render_type,'minecraft:translucent');
}
console.log('PASS '+gathered.size+' native model links, no overlapping exterior planes; '+combinations+' pipe combinations, 18 array tiles, 8 pool states.');
