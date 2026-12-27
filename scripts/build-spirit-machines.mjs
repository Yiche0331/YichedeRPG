import fs from 'node:fs';
import assert from 'node:assert/strict';
import {equipmentAtlas,equipmentPalette} from './equipment-materials.mjs';
export const machines=['spirit_stone_grinding_table','herb_essence_extractor','spirit_energy_furnace','psynergy_compressor','spirit_stone_liquefier','spirit_ore_washer'];
export const tools=['spirit_fluid_wrench','spirit_vein_compass','chaos_gourd','low_chaos_gourd','mid_chaos_gourd','high_chaos_gourd'];
const check=process.argv.includes('--check'),root='src/main/resources/assets/yichederrpg';
function emit(file,value){const data=typeof value==='string'?value:JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n'),data,file);else{fs.mkdirSync(file.slice(0,file.lastIndexOf('/')),{recursive:true});fs.writeFileSync(file,data);}}
function build(id,machine){
 const palette=equipmentPalette(id.includes('gourd')?'astral_staff':'abyss_echo_trident'),elements=[];
 let bone='body';
 const box=(name,x,y,z,w,h,d,role='metal',angle=0,axis='y')=>{
  const e={name:bone+':'+name,from:[x-w/2,y-h/2,z-d/2],to:[x+w/2,y+h/2,z+d/2],faces:Object.fromEntries(['down','up','north','south','east','west'].map(f=>[f,{uv:palette[role].uv,texture:'#layer0'}]))};
  if(angle)e.rotation={origin:[x,y,z],axis,angle,rescale:false};elements.push(e);
 };
 const oct=(name,x,y,z,r,h,role='metal')=>{box(name,x,y,z,r*1.84,h,r*.76,role);box(name,x,y,z,r*.76,h,r*1.84,role);box(name,x,y,z,r*1.3,h,r*1.3,role,45);};
 const ring=(name,x,y,z,r,role='gold')=>{for(let i=0;i<8;i++){const a=i*Math.PI/4;box(name,x+Math.sin(a)*r,y,z+Math.cos(a)*r,r*.83,.5,.5,role,i*45);}};
 function core(x,y,z,r=1){bone='power';box('spirit_stone',x,y,z,r*1.3,r*2.6,r*1.3,'glow',45,'z');box('crystal_facet',x,y,z-.35,r*.6,r*2.3,r*.85,'edge');bone='body';oct('stone_socket',x,y-r*1.55,z,r*1.1,.6,'gold');}
 if(machine){
  box('foundation',8,1,8,14,2,14,'dark');box('jade_plinth',8,2.2,8,13.5,.6,13.5,'metal');
  for(const x of [2,14])for(const z of [2,14])box('bronze_foot',x,1.8,z,1.7,3.6,1.7,'gold');
  // A front-mounted spirit-stone cartridge and visible traces connect the source to the mechanism.
  core(8,4.1,1.8,.8);
  for(const x of [3,13]){box('spirit_bus',x,2.6,8,.3,.25,10,'glow');box('bus_bracket',x,2.7,4,1,.3,.7,'gold');}
  box('front_conduit',8,2.6,3,10,.25,.28,'glow');
  if(id==='spirit_stone_grinding_table'){
   oct('stone_basin',8,4.2,9,5.5,2.7,'metal');ring('bronze_rim',8,5.8,9,5.1);
   bone='motion';oct('rotating_millstone',8,6.8,9,4.45,1.55,'dark');
   for(let i=0;i<4;i++)box('mill_groove',8,7.61,9,7,.12,.23,'gold',i*45);
   bone='body';box('feed_bridge',8,9.3,9,11,.7,1.1,'gold');box('feed_hopper',8,10,9,2.8,1.4,2.8,'wood');
   for(const x of [3,13])box('bridge_support',x,7.5,9,.8,3.2,.9,'gold');
   box('powder_chute',12.8,5,12.2,3.5,.6,3.5,'wood');box('powder_tray',13,3.2,13,3.5,.7,3,'dark');
  }else if(id==='herb_essence_extractor'){
   oct('press_basin',7.5,4.3,9,4.5,2.4,'wood');ring('basin_hoop',7.5,5.3,9,4.2);
   for(const x of [3.5,11.5]){box('press_column',x,9,11.8,1.2,12,1.2,'wood');box('column_trim',x,9,11.1,.3,11,.25,'gold');}
   box('press_crossbeam',7.5,14,11.8,10,1.3,2,'gold');
   bone='motion';box('press_shaft',7.5,10.2,9,.9,6,.9,'gold');oct('press_plate',7.5,7.5,9,3.3,1,'metal');bone='body';
   box('filter_bed',7.5,6,9,5.2,.3,5.2,'rune');box('outlet',12,5,9,3,.6,.6,'gold');
   oct('collection_bottle',13,4.1,9,1.1,2.5,'glow');oct('bottle_lip',13,5.6,9,.8,.4,'gold');
  }else if(id==='spirit_energy_furnace'){
   oct('furnace_shell',8,7.7,9,5.6,9,'metal');oct('bronze_crown',8,12.3,9,5.8,.8,'gold');
   box('furnace_mouth',8,7.6,3.65,6,4.9,.5,'dark');
   for(const x of [5.3,10.7])box('door_jamb',x,7.6,3.25,.65,5.6,.6,'gold');
   box('mouth_lintel',8,10.2,3.25,6.2,.6,.6,'gold');box('hot_hearth',8,6.2,3.3,4,.45,.45,'glow');
   for(let i=0;i<4;i++)box('grate',6.2+i*1.2,7.5,3.1,.25,2.7,.4,'metal');
   bone='motion';ring('spirit_induction_ring',8,13.2,9,4.5);bone='body';core(8,13.7,9,.75);
  }else if(id==='psynergy_compressor'){
   box('press_bed',8,4.1,9,9,1.2,8,'dark');box('compression_seal',8,4.75,9,5,.15,5,'rune');
   for(const x of [3.5,12.5])for(const z of [5.5,12.5]){box('pillar',x,9,z,1.1,11,1.1,'metal');box('pillar_cap',x,14.6,z,1.7,.7,1.7,'gold');}
   box('upper_yoke',8,14.3,9,11,1.5,9.5,'dark');box('yoke_inscription',8,14.4,4.2,5,.8,.2,'rune');
   bone='motion';box('ram',8,11,9,1.6,5,1.6,'gold');box('compression_plate',8,8.5,9,7.8,1.3,7,'metal');bone='body';
   ring('pressure_seal',8,5.2,9,3.6);core(8,15.3,9,.55);
  }else if(id==='spirit_stone_liquefier'){
   oct('reaction_vessel',6.2,7.7,9,3.9,8.7,'metal');oct('vessel_base',6.2,3.9,9,4.15,.8,'gold');oct('vessel_lid',6.2,12.1,9,4.15,1,'gold');
   box('reaction_window',6.2,8.5,5.1,3.8,5,.35,'dark');core(6.2,8.4,4.75,1.05);
   oct('receiving_tank',12.4,6.5,10,1.65,6.4,'glow');for(const y of [3.5,9.5])ring('tank_hoop',12.4,y,10,1.6);
   box('outflow_pipe',10.2,5.5,10,3.5,.9,.9,'gold');box('port',14.2,5.5,10,1,1.8,1.8,'dark');
   bone='motion';ring('condensation_ring',6.2,13,9,3,'gold');bone='body';
  }else{
   box('wash_basin_floor',8,4,9,11,1.2,9,'metal');
   for(const x of [2.5,13.5])box('basin_side',x,6.3,9,.8,4.5,10,'dark');
   for(const z of [4.5,13.5])box('basin_end',8,6.3,z,11.5,4.5,.8,'dark');
   box('water_surface',8,5.4,9,10,.2,8,'glow');
   bone='motion';for(let i=0;i<6;i++)box('sieve_rail',3.8+i*1.7,7.1,9,.25,.4,7.4,'gold');
   for(const z of [5.5,12.5])box('sieve_frame',8,7.1,z,10,.5,.5,'gold');bone='body';
   box('feed_hopper',8,10.2,12.5,5,2.2,3.4,'wood');box('feed_opening',8,11.35,12.5,3.7,.1,2,'dark');
   for(const x of [4,12])box('ore_chute',x,6.1,2.9,2.8,.5,2,'metal');
   core(2,10,9,.55);box('water_inlet',14,6,11,1.7,1.2,1.2,'gold');
  }
 }else if(id==='spirit_fluid_wrench'){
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
  display:machine?{gui:{rotation:[30,225,0],scale:[.65,.65,.65]},ground:{translation:[0,3,0],scale:[.25,.25,.25]},fixed:{scale:[.5,.5,.5]},thirdperson_righthand:{rotation:[75,45,0],scale:[.375,.375,.375]}}:
  {gui:{rotation:[id.includes('compass')?65:12,-20,-15],scale:[.85,.85,.85]},firstperson_righthand:{rotation:[0,-30,0],translation:[1,1,0],scale:[.7,.7,.7]},firstperson_lefthand:{rotation:[0,30,0],translation:[1,1,0],scale:[.7,.7,.7]},thirdperson_righthand:{rotation:[0,0,0],scale:[.65,.65,.65]},thirdperson_lefthand:{rotation:[0,0,0],scale:[.65,.65,.65]},ground:{translation:[0,3,0],scale:[.4,.4,.4]}}};
 return model;
}
const manifest=[];
for(const id of [...machines,...tools]){
 const machine=machines.includes(id),model=build(id,machine);
 emit(`${root}/models/${machine?'block':'item'}/${id}.json`,model);
 emit(`src/main/texture_sources/item/spirit_machine_surface/${id}.txt`,equipmentAtlas(id.includes('gourd')?'astral_staff':'abyss_echo_trident'));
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
