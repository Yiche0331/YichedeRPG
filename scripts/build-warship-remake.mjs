import {vessel,shipWeapon} from './functional-vessel.mjs';
import {fit,corners,emitPixels} from './functional-art.mjs';
// Native geometry and editable indexed materials, matching the established equipment pipeline.
import fs from 'node:fs';
import assert from 'node:assert/strict';
import {equipmentAtlas,equipmentPalette} from './equipment-materials.mjs';
const root='src/main/resources/assets/yichederrpg',check=process.argv.includes('--check');
const emit=(file,value)=>{if(process.argv.includes('--functional')&&ammo.some(id=>file.includes('/'+id+'.')))return;const data=typeof value==='string'?value:JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n'),data,file);else{fs.mkdirSync(file.slice(0,file.lastIndexOf('/')),{recursive:true});fs.writeFileSync(file,data);}};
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
 const model=()=>({credit:'YichedeRPG spirit warship remake 1.1.160',ambientocclusion:false,textures:{surface:`yichederrpg:block/warship_surface/${id}`,particle:'#surface'},elements,
  display:{gui:{rotation:[30,225,0],scale:[.62,.62,.62]},ground:{translation:[0,3,0],scale:[.25,.25,.25]},fixed:{scale:[.5,.5,.5]},thirdperson_righthand:{rotation:[75,45,0],scale:[.375,.375,.375]},thirdperson_lefthand:{rotation:[75,45,0],scale:[.375,.375,.375]},firstperson_righthand:{rotation:[0,45,0],scale:[.45,.45,.45]},firstperson_lefthand:{rotation:[0,225,0],scale:[.45,.45,.45]}}});
 return {box,ring,model};
}
function ammunition(id){const k=kit(id),{box,ring}=k;
 box('projectile_body',8,7,8,3,10,3,'metal');box('nose_shoulder',8,12.5,8,2.5,2,2.5,'gold');box('penetrator_tip',8,14,8,1.2,1.4,1.2,'edge');
 for(const y of [3,9])ring('charge_band',8,y,8,1.8,.5,'gold');box('energy_charge',8,7,6.4,.7,5,.2,'glow');
 if(id.endsWith('missile'))for(const x of [-1,1]){box('fin_x',8+x*2,3,8,2,3,.5,'dark');box('fin_z',8,3,8+x*2,.5,3,2,'dark');}
 else box('shell_base',8,1.5,8,4,.8,4,'gold');return k.model();}
function itemFit(model){
 const m=structuredClone(model),all=m.elements.flatMap(corners),min=[0,1,2].map(i=>Math.min(...all.map(p=>p[i]))),max=[0,1,2].map(i=>Math.max(...all.map(p=>p[i]))),scale=14/Math.max(...max.map((v,i)=>v-min[i]));
 const tr=p=>p.map((v,i)=>8+(v-(min[i]+max[i])/2)*scale);
 for(const e of m.elements){e.from=tr(e.from);e.to=tr(e.to);if(e.rotation)e.rotation.origin=tr(e.rotation.origin);}
 m.display=fit(m.elements,-48,24);return m;
}
const manifest=[];
for(const id of blocks){const k=vessel(id),model=k.model(id.includes('_engine_')?-32:210,25);emitPixels(emit,k.location,k.material());emit(`${root}/models/block/${id}.json`,model);if(!id.endsWith('_part'))emit(`${root}/models/item/${id}.json`,{parent:`yichederrpg:block/${id}`});manifest.push({id,kind:'block',cubes:model.elements.length});}
for(const type of weapons){
 const id='warship_'+type,c=contracts[type],k=shipWeapon(type,c),model=k.model();
 emitPixels(emit,k.location,k.material());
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
for(const row of manifest.filter(r=>r.kind==='ammo'))emit(`src/main/texture_sources/block/warship_surface/${row.id}.txt`,equipmentAtlas(theme(row.id)));
emit(`${root}/animations/warship/warship_weapon.animation.json`,{format_version:'1.8.0',animations:{
 'animation.yichederrpg.warship_weapon.idle':{loop:true,animation_length:4,bones:{energy_ring:{rotation:{'0.0':[0,0,0],'4.0':[0,360,0]}}}},
 'animation.yichederrpg.warship_weapon.fire':{loop:false,animation_length:.45,bones:{recoil:{position:{'0.0':[0,0,0],'0.08':[0,0,-5],'0.45':[0,0,0]}}}}
}});
fs.mkdirSync('build/reports',{recursive:true});fs.writeFileSync('build/reports/warship-remake.json',JSON.stringify(manifest,null,2));
console.log(`${check?'Verified':'Generated'} 18 warship items + shield lattice; ${manifest.reduce((s,r)=>s+r.cubes,0)} cuboids; four preserved muzzle contracts`);
