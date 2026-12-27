// Native geometry and editable indexed materials, matching the established equipment pipeline.
import fs from 'node:fs';
import assert from 'node:assert/strict';
import {equipmentAtlas,equipmentPalette} from './equipment-materials.mjs';
const root='src/main/resources/assets/yichederrpg',check=process.argv.includes('--check');
const emit=(file,value)=>{const data=typeof value==='string'?value:JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n'),data,file);else{fs.mkdirSync(file.slice(0,file.lastIndexOf('/')),{recursive:true});fs.writeFileSync(file,data);}};
const blocks=['warship_dock_marker','warship_dock_support','spirit_warship_core','spirit_warship_helm','warship_fuel_tank','warship_fuel_rack','warship_shield_generator',...['low','middle','high','peak','heavenly'].map(t=>'spirit_warship_engine_'+t),'warship_shield_generator_part'];
const weapons=['railgun','pulse_cannon','missile_launcher','point_defense'];
const ammo=['warship_railgun_shell','warship_missile'];
const contracts={railgun:{barrel:[0,44,20],ring:[0,42,48],muzzle:[0,44,186],width:15,height:7,offset:[0,2.5,5.5]},pulse_cannon:{barrel:[0,28,12],ring:[0,28,25],muzzle:[0,28,70],width:7,height:4,offset:[0,1.5,2]},missile_launcher:{barrel:[0,29,12],ring:[0,26,22],muzzle:[0,30,52],width:6,height:4,offset:[0,1.5,1.5]},point_defense:{barrel:[0,27,12],ring:[0,27,20],muzzle:[0,27,58],width:6,height:4,offset:[0,1.5,1.5]}};
function theme(id){return /heavenly|railgun|shell/.test(id)?'heavenstring_bow':/high|peak|shield|pulse/.test(id)?'void_draw_bow':/missile/.test(id)?'pyro_staff':'abyss_echo_trident';}
function kit(id){
 const elements=[],palette=equipmentPalette(theme(id));let bone='base';
 const box=(name,x,y,z,w,h,d,role='metal',angle=0,axis='y')=>{
  const e={name:bone+':'+name,from:[x-w/2,y-h/2,z-d/2],to:[x+w/2,y+h/2,z+d/2],faces:Object.fromEntries(['down','up','north','south','east','west'].map(f=>[f,{uv:palette[role].uv,texture:'#surface'}]))};
  if(angle)e.rotation={origin:[x,y,z],axis,angle,rescale:false};elements.push(e);
 };
 const ring=(name,x,y,z,r,thickness=.6,role='gold',axis='y')=>{
  for(let i=0;i<8;i++){const a=i*Math.PI/4;
   if(axis==='y')box(name,x+Math.sin(a)*r,y,z+Math.cos(a)*r,r*.83,thickness,thickness,role,i*45,'y');
   else box(name,x+Math.sin(a)*r,y+Math.cos(a)*r,z,r*.83,thickness,thickness,role,-i*45,'z');
  }
 };
 const crystal=(name,x,y,z,r=1)=>{box(name,x,y,z,r,r*2.4,r,'glow',45,'z');box(name+'_facet',x,y,z-r*.53,r*.34,r*1.9,.18,'edge');};
 const base=()=>{box('iron_foot',8,1,8,15,2,15,'dark');box('bronze_seal',8,2.15,8,13,.3,13,'gold');};
 const model=()=>({credit:'YichedeRPG spirit warship remake 1.1.160',ambientocclusion:false,textures:{surface:`yichederrpg:block/warship_surface/${id}`,particle:'#surface'},elements,
  display:{gui:{rotation:[30,225,0],scale:[.62,.62,.62]},ground:{translation:[0,3,0],scale:[.25,.25,.25]},fixed:{scale:[.5,.5,.5]},thirdperson_righthand:{rotation:[75,45,0],scale:[.375,.375,.375]},thirdperson_lefthand:{rotation:[75,45,0],scale:[.375,.375,.375]},firstperson_righthand:{rotation:[0,45,0],scale:[.45,.45,.45]},firstperson_lefthand:{rotation:[0,225,0],scale:[.45,.45,.45]}}});
 return {elements,box,ring,crystal,base,model,bone:name=>bone=name};
}
function equipment(id){
 const k=kit(id),{box,ring,crystal,base}=k;
 if(id==='warship_dock_marker'){
  base();box('survey_pillar',8,7,8,3,10,3,'metal');box('inscribed_face',8,7,6.4,1.5,6,.3,'rune');
  ring('survey_crown',8,12,8,3.2);crystal('beacon',8,13.3,8,1.35);
  for(const [x,z,w,d] of [[8,3,1,5],[3,8,5,1],[8,13,1,5],[13,8,5,1]])box('crosshair_trace',x,2.4,z,w,.2,d,'glow');
 }else if(id==='warship_dock_support'){
  box('anchor_plate',8,1,8,14,2,14,'dark');box('load_plate',8,14.6,8,16,2.8,16,'metal');box('steel_column',8,7.5,8,4,12,4,'dark');
  for(const x of [3,13]){box('strut',x,8,8,1.5,11,2,'gold',x<8?-22.5:22.5,'z');box('load_rib',x,15.9,8,1,.2,14,'gold');}
  for(const z of [3,13])box('plate_bolt',8,15.95,z,1,.1,1,'edge');
 }else if(id==='spirit_warship_core'){
  base();box('reactor_socket',8,4,8,9,3.5,9,'metal');ring('lower_seal',8,6,8,5);ring('upper_seal',8,13.5,8,5);
  crystal('large_spirit_stone',8,9.3,8,3);
  for(const x of [3,13])for(const z of [3,13]){box('reactor_pillar',x,8.8,z,1.1,10,1.1,'dark');box('energy_conduit',x,9,z-.6,.35,7,.2,'glow');}
  box('control_panel',8,4,2.9,4.5,2,.35,'rune');
 }else if(id==='spirit_warship_helm'){
  base();box('console_column',8,6.2,10,4,8,4,'dark');box('console_desk',8,9.6,8,13,1.5,8,'metal');
  box('screen_bezel',8,12,10,8,5,1,'gold',-22.5,'x');box('navigation_dial',8,12,9.35,6.8,3.8,.25,'rune',-22.5,'x');
  for(const x of [3,13]){box('control_stick',x,11.1,5.5,.65,3,.65,'dark',x<8?-22.5:22.5,'z');box('stick_grip',x+(x<8?.35:-.35),12.5,5.5,1.3,.7,1.1,'gold');}
  crystal('console_power',8,9.5,3.7,.65);
 }else if(id==='warship_fuel_tank'){
  base();box('liquid_reservoir',8,8,8,8,10,8,'glow');
  for(const x of [3,13])for(const z of [3,13])box('tank_cage',x,8,z,1.2,12,1.2,'dark');
  ring('bottom_hoop',8,3,8,5.5);ring('top_hoop',8,13.5,8,5.5);box('tank_lid',8,14.5,8,10,1,10,'metal');
  box('filler_socket',8,15.4,8,3,1.2,3,'gold');box('level_gauge',11,8,3.7,.7,8,.3,'dark');
  for(let y=5;y<=11;y+=2)box('gauge_mark',11,y,3.45,1.2,.25,.2,'edge');
  box('liquid_port',8,4,1.8,3,3,2.5,'gold');box('port_bore',8,4,.5,1.4,1.4,.2,'dark');
 }else if(id==='warship_fuel_rack'){
  base();box('rack_back',8,8.75,11.5,13,12.5,1,'dark');for(const x of [2,14])box('upright',x,9.25,8,1,13.5,7,'metal');
  for(const y of [2.7,6.7,10.7,14.7])box('rack_shelf',8,y,8,11,.7,7,'gold');
  for(const x of [4,8,12])for(const y of [4.7,8.7,12.7]){box('stone_cartridge',x,y,8.5,3,3.3,4,'dark');crystal('fuel_stone',x,y,6.2,1);}
 }else if(id==='warship_shield_generator'){
  base();box('generator_body',8,5,8,10,5,10,'dark');ring('seal_platform',8,8,8,5.8);crystal('shield_keystone',8,11,8,2.7);
  for(const x of [2,14]){box('projector_arm',x,8,8,1.5,10,2,'metal');box('projector_tip',x,13.5,8,2.3,2,2.3,'glow');}
  box('talisman_panel',8,5,2.9,5,2.5,.3,'rune');
 }else if(id==='warship_shield_generator_part'){
  // Identical modular parts repeat throughout the reserved 3x3x3 volume.
  // Thin three-axis energy links and suspended seal nodes read as a field, not scaffolding.
  box('field_link_x',8,8,8,16,.18,.18,'glow');
  box('field_link_y',8,8,8,.18,16,.18,'glow');
  box('field_link_z',8,8,8,.18,.18,16,'glow');
  box('seal_cross_x',8,7.1,8,3.6,.4,.65,'gold');
  box('seal_cross_z',8,7.1,8,.65,.4,3.6,'gold');
  crystal('field_node',8,8.5,8,.9);
 }else{
  const tier=['low','middle','high','peak','heavenly'].indexOf(id.split('_').at(-1));
  box('engine_mount',8,8,2,13,12,3,'dark');box('jade_pressure_vessel',8,8,7,11,10,8,'metal');
  for(const x of [2,14]){box('armor_flank',x,8,7,1.2,9,9,'dark');for(let z=4;z<=10;z+=2)box('cooling_fin',x,8,z,1.8,10,.55,'gold');}
  box('spirit_window',8,13.3,7,5,.3,5,'rune');crystal('engine_stone',8,13.9,7,.75);
  const ports=tier===0?[[8,8]]:tier===1?[[5,8],[11,8]]:[[4.5,6],[11.5,6],[8,11.5]];
  for(const [x,y] of ports){box('nozzle_housing',x,y,12.6,5,5,4,'dark');ring('exhaust_rim',x,y,15.1,2,.6,tier>1?'gold':'edge','z');box('recessed_exhaust',x,y,14.8,2.8,2.8,.25,'dark');box('ignition_crystal',x,y,14.96,1.2,1.2,.15,'glow');}
  // Exhaust is +Z for default facing=north, exactly matching outletDirection().
  for(let i=0;i<=tier;i++)box('tier_insignia',5+i*1.5,8,.35,.6,2.5,.3,'gold');
  if(tier>=3){box('crown_bridge',8,15.2,7,12,.7,1.5,'gold');for(const x of [3,13])box('crown_tooth',x,14,7,.7,2,.7,'gold');}
  if(tier===4)for(const x of [.7,15.3])box('celestial_stabilizer',x,8,6,.8,14,7,'edge');
 }
 return k.model();
}
function weapon(type){
 const id='warship_'+type,k=kit(id),{box,ring,crystal,bone}=k,c=contracts[type],large=type==='railgun',w=large?72:42,h=c.muzzle[1],end=c.muzzle[2];
 box('deck_anchor',0,3,10,w,6,32,'dark');box('bearing_seal',0,7,12,w*.82,2,27,'gold');
 box('pivot_pedestal',0,13,12,w*.62,10,22,'metal');
 for(const x of [-1,1]){box('trunnion',x*w*.33,h-6,15,5,large?35:18,12,'dark');box('bronze_hub',x*w*.35,h-3,15,1.3,9,9,'gold');box('cartridge_socket',x*w*.32,8,0,5,4,9,'gold');crystal('power_cartridge',x*w*.32,12,-3,2);}
 bone('energy_ring');ring('cultivation_seal',...c.ring,large?17:8,large?1.3:.7,'gold');
 bone('barrel');
 if(type==='railgun'){
  box('rail_bed',0,h-9,96,34,7,164,'dark');box('upper_bridge',0,h+9,91,34,4,150,'metal');
  for(const x of [-13,13]){box('accelerator_rail',x,h,103,6,12,166,'metal');box('gold_rail_edge',x*.78,h+3,107,1.6,2,158,'gold');box('spirit_trace',x*.79,h-2,107,.7,1.2,158,'glow');}
  for(const z of [42,72,102,132,162])for(const x of [-22,22]){box('coil_housing',x,h,z,6,20,8,'dark');box('coil_seal',x,h,z+.1,6.5,12,3,'rune');}
  // Open muzzle collar ends exactly at the authoritative muzzle pivot.
  ring('muzzle_collar',0,h,end-1.2,12,2.4,'gold','z');
 }else if(type==='pulse_cannon'){
  box('emitter_body',0,h,30,22,19,34,'metal');
  for(const z of [37,48,59,68.8])ring('focusing_coil',0,h,z,10,2.4,z===68.8?'gold':'dark','z');
  for(const x of [-6,6]){box('emitter_rail',x,h,47,2,3,40,'glow');box('side_capacitor',x*2.5,h,24,6,12,23,'dark');box('capacitor_inscription',x*3,h,24,.4,7,17,'rune');}
  box('aperture_back',0,h,33,13,13,1,'dark');crystal('focused_stone',0,h,35,3);
 }else if(type==='missile_launcher'){
  box('launcher_spine',0,h-3,25,38,27,27,'dark');
  for(const x of [-11,11])for(const y of [h-8,h+8]){
   box('sealed_reserve_pod',x,y,30,12,12,30,'metal');box('pod_lid',x,y,45.4,9,9,.8,'dark');box('pod_rune',x,y,45.9,4,4,.2,'rune');
  }
  // One real central firing throat matches the existing single authoritative muzzle.
  for(const z of [18,35,51])ring('launch_throat',0,h,z,5,2,'gold','z');
  box('missile_feed',0,h,27,5,5,25,'dark');box('chamber_nose',0,h,42,2.5,2.5,3,'glow');
 }else{
  box('receiver',0,h,21,24,15,20,'metal');
  for(const x of [-9,9]){box('coolant_pod',x,h-2,26,5.4,10,27,'dark');box('heat_trace',x,h+3.25,28,1,.4,22,'glow');}
  box('central_barrel',0,h,39,7,7,34,'dark');
  for(const z of [28,37,46,57])ring('barrel_jacket',0,h,z,4,2,'edge','z');
  box('optic_housing',0,h+9,24,10,6,10,'dark');box('optic_lens',0,h+9,29.1,6,3,.3,'glow');
  box('sensor_mast',15,h+3,12,1,15,1,'gold');box('sensor_head',15,h+11,12,6,2,2,'metal');
 }
 bone('recoil');box('breech_slide',0,h,12,large?22:12,large?16:9,12,'dark');box('breech_seal',0,h+5,12,large?12:7,.5,7,'rune');
 return k.model();
}
function ammunition(id){const k=kit(id),{box,ring}=k;
 box('projectile_body',8,7,8,3,10,3,'metal');box('nose_shoulder',8,12.5,8,2.5,2,2.5,'gold');box('penetrator_tip',8,14,8,1.2,1.4,1.2,'edge');
 for(const y of [3,9])ring('charge_band',8,y,8,1.8,.5,'gold');box('energy_charge',8,7,6.4,.7,5,.2,'glow');
 if(id.endsWith('missile'))for(const x of [-1,1]){box('fin_x',8+x*2,3,8,2,3,.5,'dark');box('fin_z',8,3,8+x*2,.5,3,2,'dark');}
 else box('shell_base',8,1.5,8,4,.8,4,'gold');return k.model();}
function itemFit(model){
 const m=structuredClone(model),all=m.elements.flatMap(e=>[e.from,e.to]),min=[0,1,2].map(i=>Math.min(...all.map(p=>p[i]))),max=[0,1,2].map(i=>Math.max(...all.map(p=>p[i]))),scale=14/Math.max(...max.map((v,i)=>v-min[i]));
 const tr=p=>p.map((v,i)=>8+(v-(min[i]+max[i])/2)*scale);
 for(const e of m.elements){e.from=tr(e.from);e.to=tr(e.to);if(e.rotation)e.rotation.origin=tr(e.rotation.origin);}
 m.display.gui={rotation:[25,225,0],scale:[1,1,1]};return m;
}
const manifest=[];
for(const id of blocks){const model=equipment(id);emit(`${root}/models/block/${id}.json`,model);if(!id.endsWith('_part'))emit(`${root}/models/item/${id}.json`,{parent:`yichederrpg:block/${id}`});manifest.push({id,kind:'block',cubes:model.elements.length});}
for(const type of weapons){
 const id='warship_'+type,model=weapon(type),c=contracts[type];
 const bones=[{name:'base',pivot:[0,0,0],cubes:[]},{name:'energy_ring',pivot:c.ring,cubes:[]},{name:'barrel',pivot:c.barrel,cubes:[]},{name:'recoil',parent:'barrel',pivot:c.barrel,cubes:[]},{name:'muzzle',parent:'barrel',pivot:c.muzzle}];
 for(const e of model.elements){const cube={origin:[-e.to[0],e.from[1],e.from[2]],size:e.to.map((v,i)=>v-e.from[i]),uv:{}};
  for(const [f,v] of Object.entries(e.faces))cube.uv[f]={uv:v.uv.slice(0,2),uv_size:[v.uv[2]-v.uv[0],v.uv[3]-v.uv[1]]};
  if(e.rotation){cube.pivot=[-e.rotation.origin[0],e.rotation.origin[1],e.rotation.origin[2]];cube.rotation=[0,0,0];cube.rotation['xyz'.indexOf(e.rotation.axis)]=e.rotation.angle*(e.rotation.axis==='z'?1:-1);}
  bones.find(b=>b.name===e.name.split(':')[0]).cubes.push(cube);
 }
 emit(`${root}/geo/warship/${type}.geo.json`,{format_version:'1.12.0','minecraft:geometry':[{description:{identifier:'geometry.yichederrpg.'+id,texture_width:16,texture_height:16,visible_bounds_width:c.width,visible_bounds_height:c.height,visible_bounds_offset:c.offset},bones}]});
 emit(`${root}/models/item/${id}.json`,itemFit(model));manifest.push({id,type,kind:'weapon',cubes:model.elements.length,contract:c});
}
for(const id of ammo){const model=ammunition(id);emit(`${root}/models/item/${id}.json`,model);manifest.push({id,kind:'ammo',cubes:model.elements.length});}
for(const row of manifest)emit(`src/main/texture_sources/block/warship_surface/${row.id}.txt`,equipmentAtlas(theme(row.id)));
emit(`${root}/animations/warship/warship_weapon.animation.json`,{format_version:'1.8.0',animations:{
 'animation.yichederrpg.warship_weapon.idle':{loop:true,animation_length:4,bones:{energy_ring:{rotation:{'0.0':[0,0,0],'4.0':[0,360,0]}}}},
 'animation.yichederrpg.warship_weapon.fire':{loop:false,animation_length:.45,bones:{recoil:{position:{'0.0':[0,0,0],'0.08':[0,0,-5],'0.45':[0,0,0]}}}}
}});
fs.mkdirSync('build/reports',{recursive:true});fs.writeFileSync('build/reports/warship-remake.json',JSON.stringify(manifest,null,2));
console.log(`${check?'Verified':'Generated'} 18 warship items + shield lattice; ${manifest.reduce((s,r)=>s+r.cubes,0)} cuboids; four preserved muzzle contracts`);
