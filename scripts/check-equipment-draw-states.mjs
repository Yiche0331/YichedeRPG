import fs from 'node:fs';
import assert from 'node:assert/strict';
import {transformVertex} from './model-preview-geometry.mjs';
const assets='build/resources/main/assets/yichederrpg';
const manifest=JSON.parse(fs.readFileSync('build/reports/named-equipment-models.json'));
const model=name=>JSON.parse(fs.readFileSync(`${assets}/models/item/${name}.json`));
const center=e=>e.from.map((v,i)=>(v+e.to[i])/2);
const endpoints=(e,axis)=>[e.from[axis],e.to[axis]].map(v=>transformVertex(center(e).map((x,i)=>i===axis?v:x),e));
const close=(a,b)=>Math.hypot(...a.map((v,i)=>v-b[i]))<.0001;
function resolve(node,{pull=0,using=false,charge='none'}={}){
 switch(node.type){
  case 'minecraft:model':return node.model.split('/').at(-1);
  case 'minecraft:condition':return resolve(using?node.on_true:node.on_false,{pull,using,charge});
  case 'minecraft:select':return resolve(node.cases.find(c=>c.when===charge)?.model??node.fallback,{pull,using,charge});
  case 'minecraft:range_dispatch':return resolve(node.entries.filter(e=>pull>=e.threshold).at(-1)?.model??node.fallback,{pull,using,charge});
  default:throw Error('Unexpected state '+node.type);
 }
}
let states=0,assertions=0;
const client=fs.readFileSync('src/main/java/com/yichede/yichederrpg/client/ClientSetup.java','utf8');
for(const {id,kind} of manifest.filter(r=>r.kind==='bow'||r.kind==='crossbow')){
 const definition=JSON.parse(fs.readFileSync(`${assets}/items/${id}.json`)).model;
 const using=kind==='bow'?definition:definition.fallback;
 assert.equal(using.property,`yichederrpg:${kind}_pulling`);
 assert.equal(using.on_true.property,`yichederrpg:${kind}_pull`);
 assert(client.includes(`"${kind}_pulling"`)&&client.includes(`"${kind}_pull"`),'use registered RPG/virtual-weapon charge properties');
 for(const pull of [0,.6499,.65,.8999,.9,1,2]){
  assert.equal(resolve(definition,{pull}),id);
  assert.equal(resolve(definition,{pull,using:true}),id+'_pulling_'+(pull>=.9?2:pull>=.65?1:0));assertions+=2;
 }
 if(kind==='crossbow')for(const [charge,suffix] of [['arrow','arrow'],['rocket','firework']])for(const using of [false,true]){
  assert.equal(resolve(definition,{charge,using,pull:1}),id+'_'+suffix);assertions++;
 }
 const names=[id,...[0,1,2].map(i=>id+'_pulling_'+i),...(kind==='crossbow'?['arrow','firework'].map(s=>id+'_'+s):[])];
 for(const name of names){
  const m=model(name),prefix=kind==='bow'?'string_':'cross_string_',axis=kind==='bow'?1:2;
  const strings=[-1,1].map(s=>m.elements.find(e=>e.name===prefix+s));assert(strings.every(Boolean));
  const ends=strings.map(s=>endpoints(s,axis));
  const common=ends[0].find(a=>ends[1].some(b=>close(a,b)));assert(common,'connected nock '+name);
  for(const [i,s] of [-1,1].entries()){
   const tip=kind==='bow'?m.elements.find(e=>e.name==='string_tip_'+s):m.elements.filter(e=>e.name==='limb_tip')[i];
   assert(ends[i].some(v=>close(v,center(tip))),'string attached to limb '+name);
  }
  if(kind==='bow'&&name!==id){
   const arrow=m.elements.find(e=>e.name==='nocked_arrow');assert(arrow);
   assert(endpoints(arrow,2).some(v=>close(v,common)),'arrow nock follows string '+name);
  }
  if(kind==='crossbow'){
   assert.equal(m.elements.some(e=>e.name==='loaded_bolt'),name.endsWith('_arrow'),'bolt only when loaded');
   assert.equal(m.elements.some(e=>e.name==='firework_body'),name.endsWith('_firework'),'rocket only when loaded');
   if(name.endsWith('_arrow'))assert(endpoints(m.elements.find(e=>e.name==='loaded_bolt'),2).some(v=>close(v,common)),'bolt nock follows string');
  }
  states++;
 }
}
assert.equal(states,38);
console.log(`PASS: ${states} bow/crossbow states, ${assertions} charge selection assertions, joined strings/nocks and distinct loaded ammunition`);
