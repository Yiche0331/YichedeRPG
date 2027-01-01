import {workshop} from './functional-workshop.mjs';
import {emitPixels} from './functional-art.mjs';
import fs from 'node:fs';
import assert from 'node:assert/strict';
import {equipmentAtlas,equipmentPalette} from './equipment-materials.mjs';
export const machines=['spirit_stone_grinding_table','herb_essence_extractor','spirit_energy_furnace','psynergy_compressor','spirit_stone_liquefier','spirit_ore_washer'];
export const tools=['spirit_fluid_wrench','spirit_vein_compass','chaos_gourd','low_chaos_gourd','mid_chaos_gourd','high_chaos_gourd'];
const check=process.argv.includes('--check'),root='src/main/resources/assets/yichederrpg';
function emit(file,value){const data=typeof value==='string'?value:JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n'),data,file);else{fs.mkdirSync(file.slice(0,file.lastIndexOf('/')),{recursive:true});fs.writeFileSync(file,data);}}
function buildTool(id){
 const palette=equipmentPalette(id.includes('gourd')?'astral_staff':'abyss_echo_trident'),elements=[];
 let bone='body';
 const box=(name,x,y,z,w,h,d,role='metal',angle=0,axis='y')=>{
  const e={name:bone+':'+name,from:[x-w/2,y-h/2,z-d/2],to:[x+w/2,y+h/2,z+d/2],faces:Object.fromEntries(['down','up','north','south','east','west'].map(f=>[f,{uv:palette[role].uv,texture:'#layer0'}]))};
  if(angle)e.rotation={origin:[x,y,z],axis,angle,rescale:false};elements.push(e);
 };
 const oct=(name,x,y,z,r,h,role='metal')=>{box(name,x,y,z,r*1.84,h,r*.76,role);box(name,x,y,z,r*.76,h,r*1.84,role);box(name,x,y,z,r*1.3,h,r*1.3,role,45);};
 const ring=(name,x,y,z,r,role='gold')=>{for(let i=0;i<8;i++){const a=i*Math.PI/4;box(name,x+Math.sin(a)*r,y,z+Math.cos(a)*r,r*.83,.5,.5,role,i*45);}};
 function core(x,y,z,r=1){bone='power';box('spirit_stone',x,y,z,r*1.3,r*2.6,r*1.3,'glow',45,'z');box('crystal_facet',x,y,z-.35,r*.6,r*2.3,r*.85,'edge');bone='body';oct('stone_socket',x,y-r*1.55,z,r*1.1,.6,'gold');}
 if(id==='spirit_fluid_wrench'){
  box('shaft',8,7.5,8,1.25,12,1.2,'metal');box('wrapped_grip',8,3,8,1.9,5.8,1.6,'leather');
  oct('heel',8,.4,8,1.2,.65,'gold');box('jaw_bridge',8,13,8,5,1.4,1.5,'metal');
  for(const x of [5.6,10.4])box('open_jaw',x,15,8,1.2,4,1.6,'edge',x<8?-12:12,'z');
  core(8,9,7.4,.55);box('spirit_conduit',8,6.5,7.3,.3,3,.18,'glow');
 }else if(id==='spirit_vein_compass'){
  oct('compass_case',8,7.5,8,5.5,1.6,'gold');oct('jade_dial',8,8.4,8,4.8,.3,'dark');ring('dial_ring',8,8.65,8,4.1);
  for(let i=0;i<8;i++){const a=i*Math.PI/4;box('dial_mark',8+Math.sin(a)*3.5,8.65,8+Math.cos(a)*3.5,.3,.15,1,'edge',i*45);}
  box('needle',8,8.95,8,.6,.3,6,'glow',30);oct('needle_hub',8,9.2,8,.8,.35,'gold');
  box('wrist_loop',8,7.5,14,2,.6,1,'leather');
 }else{
  const tier=id.startsWith('low_')?0:id.startsWith('mid_')?1:id.startsWith('high_')?2:3;
  oct('lower_gourd',8,4.5,8,3.9,5.5,'wood');oct('lower_shoulder',8,7.5,8,3.2,.8,'wood');
  oct('waist',8,8.2,8,1.9,.9,'gold');oct('upper_gourd',8,10.3,8,2.6,3.4,'wood');
  oct('neck',8,12.4,8,1.1,1.2,'wood');oct('stopper',8,13.3,8,1.45,.7,'dark');
  for(let i=0;i<=tier;i++)box('tier_seal',8,3+i*1.1,4.35,.85,.7,.2,'rune');
  box('binding',8,8.3,5.9,4.4,.65,.5,'leather');box('talisman',10.6,6.5,6,1.15,3.4,.35,'rune',-12,'z');
  if(tier>0)core(8,10.3,5.5,.4+tier*.1);
 }
 const model={credit:'YichedeRPG spirit-stone workshop 1.1.157',textures:{layer0:`yichederrpg:item/spirit_machine_surface/${id}`,particle:'#layer0'},elements,
  display:{gui:{rotation:[id.includes('compass')?65:12,-20,-15],scale:[.85,.85,.85]},firstperson_righthand:{rotation:[0,-30,0],translation:[1,1,0],scale:[.7,.7,.7]},firstperson_lefthand:{rotation:[0,30,0],translation:[1,1,0],scale:[.7,.7,.7]},thirdperson_righthand:{rotation:[0,0,0],scale:[.65,.65,.65]},thirdperson_lefthand:{rotation:[0,0,0],scale:[.65,.65,.65]},ground:{translation:[0,3,0],scale:[.4,.4,.4]}}};
 return model;
}
const manifest=[];
for(const id of [...machines,...tools]){
 const machine=machines.includes(id),k=machine?workshop(id):null,model=machine?k.model(213,29):buildTool(id);
 if(!machine&&process.argv.includes('--functional'))continue;
 emit(`${root}/models/${machine?'block':'item'}/${id}.json`,model);
 if(machine)emitPixels(emit,k.location,k.material());
 else emit(`src/main/texture_sources/item/spirit_machine_surface/${id}.txt`,equipmentAtlas(id.includes('gourd')?'astral_staff':'abyss_echo_trident'));
 if(machine){
  emit(`${root}/models/item/${id}.json`,{parent:`yichederrpg:block/${id}`});
  const bones=['body','power','motion'].map(name=>({name,pivot:[0,0,0],cubes:[]}));
  for(const e of model.elements){const cube={origin:[8-e.to[0],e.from[1],e.from[2]-8],size:e.to.map((v,i)=>v-e.from[i]),uv:{}};
   for(const [f,v] of Object.entries(e.faces))cube.uv[f]={uv:v.uv.slice(0,2),uv_size:[v.uv[2]-v.uv[0],v.uv[3]-v.uv[1]]};
   if(e.rotation){cube.pivot=[8-e.rotation.origin[0],e.rotation.origin[1],e.rotation.origin[2]-8];cube.rotation=[0,0,0];cube.rotation['xyz'.indexOf(e.rotation.axis)]=e.rotation.angle*(e.rotation.axis==='z'?1:-1);}
   bones.find(b=>b.name===e.name.split(':')[0]).cubes.push(cube);
  }
  const pivot=id==='spirit_stone_grinding_table'?[0,6.8,1]:id==='spirit_energy_furnace'?[0,13.2,1]:id==='spirit_stone_liquefier'?[1.8,13,1]:[0,0,0];
  bones.find(b=>b.name==='motion').pivot=pivot;
  emit(`${root}/geo/block/${id}.geo.json`,{format_version:'1.12.0','minecraft:geometry':[{description:{identifier:'geometry.'+id,texture_width:16,texture_height:16,visible_bounds_width:2,visible_bounds_height:2,visible_bounds_offset:[0,.5,0]},bones}]});
  const rotating=['spirit_stone_grinding_table','spirit_energy_furnace','spirit_stone_liquefier'].includes(id);
  const motion=rotating?{rotation:{'0.0':[0,0,0],'3.0':[0,360,0]}}:{position:{'0.0':[0,0,0],'1.5':[0,id==='spirit_ore_washer'?.18:-1,0],'3.0':[0,0,0]}};
  emit(`${root}/animations/block/${id}.animation.json`,{format_version:'1.8.0',animations:{
   [`animation.yichederrpg.${id}.idle`]:{loop:true,animation_length:3,bones:{motion:{rotation:[0,0,0],position:[0,0,0]},power:{scale:[1,1,1]}}},
   [`animation.yichederrpg.${id}.working`]:{loop:true,animation_length:3,bones:{motion,power:{scale:{'0.0':[1,1,1],'1.5':[1.04,1.04,1.04],'3.0':[1,1,1]}}}}
  }});
 }
 manifest.push({id,machine,elements:model.elements.length});
}
fs.mkdirSync('build/reports',{recursive:true});fs.writeFileSync('build/reports/spirit-machines.json',JSON.stringify(manifest,null,2));
console.log(`${check?'Verified':'Generated'} six spirit-stone machines, six tools, native/Gecko geometry and twelve animations`);
