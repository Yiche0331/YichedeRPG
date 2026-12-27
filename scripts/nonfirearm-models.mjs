import {equipmentPalette} from './equipment-materials.mjs';
import {bowModel} from './bow-models.mjs';

// Minecraft 26.2 native cuboids. Joined angled limbs/guards and faceted cores retain
// the game's pixel aesthetic; no external meshes, shaders or new particle types.
export function equipmentModel(id,kind,draw=0,loaded=null){
 if(kind==='bow')return bowModel(id,draw);
 const p=equipmentPalette(id),elements=[];
 const round=n=>Math.round(n*1e6)/1e6;
 function box(name,x,y,z,w,h,d,role='metal',angle=0,axis='z'){
  const e={name,from:[x-w/2,y-h/2,z-d/2].map(round),to:[x+w/2,y+h/2,z+d/2].map(round),
   faces:Object.fromEntries(['down','up','north','south','west','east'].map(f=>[f,{uv:p[role].uv,texture:'#layer0'}]))};
  if(angle)e.rotation={origin:[x,y,z].map(round),axis,angle:round(angle),rescale:false};
  elements.push(e);return e;
 }
 function line(name,a,b,width,depth,role='metal',plane='xy'){
  const fixed=plane==='xy'?2:1;
  if(Math.abs(a[fixed]-b[fixed])>1e-6)throw Error('Non-planar line endpoints: '+name);
  const axis=plane==='xy'?1:2,dx=b[0]-a[0],dy=b[axis]-a[axis],length=Math.hypot(dx,dy);
  const c=a.map((v,i)=>(v+b[i])/2);
  return plane==='xy'?box(name,...c,width,length,depth,role,-Math.atan2(dx,dy)*180/Math.PI)
   :box(name,...c,width,depth,length,role,Math.atan2(dx,dy)*180/Math.PI,'y');
 }
 function ring(name,x,y,z,r,role='gold',start=0,end=8){
  for(let i=start;i<end;i++){
   const a=i*Math.PI/4,b=(i+1)*Math.PI/4;
   line(name+'_'+i,[x+Math.cos(a)*r,y+Math.sin(a)*r,z],[x+Math.cos(b)*r,y+Math.sin(b)*r,z],.55,.8,role);
  }
 }
 function gem(name,x,y,z,r=1.3,role='glow'){
  box(name+'_facet',x,y,z,r*1.3,r*1.3,r*.85,role,45);
  box(name+'_ridge',x,y,z-.16,r*.62,r*1.72,r*.8,'edge');
 }
 function star(name,x,y,z,r){
  for(const a of [0,90])box(name+'_ray',x,y,z,.42,r*2,.45,'gold',a);
  gem(name+'_core',x,y,z-.2,r*.36);
 }
 function shaft(top=17,role='wood'){
  box('shaft',8,(top-5)/2,8,1.05,top+5,1.05,role);
  box('leather_grip',8,1,8,1.45,6,1.45,'leather');
  for(const y of [-4.5,-2.2,4.2,top-.5])box('shaft_ferrule',8,y,8,1.65,.6,1.65,'gold');
  box('pommel',8,-5,8,1.4,1,1.4,'metal',45,'y');
 }
 function taperedBlade(name,x,y,z,len,width,curve=0,role='metal'){
  // Straight swords use one continuous face and a diamond-cut point, not a staircase.
  if(curve===0&&width>1){
   const body=width*.8,end=y+len-width*.403;
   box(name+'_steel',x,(y+end)/2,z,body,end-y,.55,role==='metal'?'steel':role);
   for(const s of [-1,1])box(name+'_beveled_edge',x+s*(body/2-.08),(y+end)/2,z,.24,end-y,.24,'edge',s*45,'y');
   box(name+'_point',x,end,z,width*.57,width*.57,.5,'edge',45);
   return;
  }
  // Curved daggers keep their mass through the lower blade and taper near the tip.
  let last=[x,y,z];
  for(let i=0;i<8;i++){
   const t=(i+1)/8,m=(i+.5)/8,at=[x+curve*t*t,y+len*t,z],w=width*(1-.2*m-.78*Math.max(0,(m-.58)/.42));
   line(name+'_steel_'+i,last,at,w,.58,role==='metal'?'steel':role);
   const edge=-(w/2-.12);
   line(name+'_edge_'+i,[last[0]+edge,last[1],z-.03],[at[0]+edge,at[1],z-.03],.24,.64,'edge');
   last=at;
  }
 }
 if(['blade','dagger','stiletto','dual'].includes(kind)){
  const dual=kind==='dual',long=kind==='blade',needle=kind==='stiletto';
  for(const [index,x] of (dual?[4.6,11.4]:[8]).entries()){
   const mirror=index===1?-1:1,blood=id.includes('blood'),phantom=id.includes('phantom');
   box('wrapped_grip',x,1.1,8,1.2,5.8,1.3,'leather');
   box('grip_endcap',x,-2,8,1.7,.85,1.7,'gold',45,'y');
   const span=needle?1.6:long?3.4:2.1;
   for(const side of [-1,1])line('swept_guard',[x,4.4,8],[x+side*span,3.5,8],.65,1.5,id.includes('nightcrow')?'dark':'gold');
   gem('guard_stone',x,4.1,7.15,long?.78:.55);
   const curve=(/fang|shadowstep/.test(id)?2.4:blood?1.7:phantom?-1.5:0)*mirror;
   taperedBlade('blade',x,5,8,long?20:needle?13.5:11.5,needle?.95:long?3.2:2.45,curve);
   if(long){
    box('recessed_fuller',x,12.2,7.68,.42,13.6,.12,'dark');
    for(let i=0;i<(id.includes('tribulation')?5:3);i++)box('inscribed_seal',x,7+i*2.7,7.55,.55,1.35,.16,'rune');
    if(id.includes('tribulation')){
     for(const s of [-1,1])line('celestial_guard',[x+s*1.5,4.1,8],[x+s*4.1,6.6,8],.48,.7,'edge');
     ring('guard_halo',x,4.3,8,1.8,'gold');
    }else for(let i=0;i<3;i++)line('rift_inlay',[x+.55,8+i*3.8,7.6],[x+1.3,9+i*3.8,7.6],.24,.16,'glow');
   }
   if(id.includes('venom')){
    gem('venom_reservoir',x,6.3,7.4,.8);
    for(let i=0;i<3;i++)line('fang_barb',[x+1+i*.25,7+i*1.5,8],[x+2+i*.2,6.5+i*1.5,8],.5,.55,'metal');
   }
   if(id.includes('shadowstep'))ring('finger_ring',x,-2.6,8,1.15,'dark');
   if(id.includes('nightcrow'))for(const s of [-1,1])for(let i=0;i<3;i++)
    line('crow_feather',[x+s*.8,4,8],[x+s*(3.2-i*.5),2.8-i*.7,8],.48,.8,i===0?'edge':'dark');
   if(needle){ring('soul_cage',x,3.7,8,1.9,'metal',0,6);gem('soul_fragment',x,-2.6,8,.7);}
   if(blood)line('blood_groove',[x,5.7,7.63],[x+mirror*.65,12.2,7.63],.28,.12,'glow');
   if(phantom){
    line('spectral_inlay',[x,6.3,7.65],[x+curve*.48,12.2,7.65],.32,.16,'glow');
    if(!dual)line('recurved_fang',[x+1,6,8],[x+3,9.8,8],.55,.7,'edge');
    else ring('spectral_pommel',x,-2.4,8,.95,'gold',1,7);
   }
  }
 }else if(kind==='staff'){
  shaft(16,id==='apprentice_staff'?'wood':'dark');
  line('neck_left',[8,14.5,8],[6.7,17.5,8],.65,1,'gold');
  line('neck_right',[8,14.5,8],[9.3,17.5,8],.65,1,'gold');
  if(id==='apprentice_staff'){
   gem('raw_crystal',8,18.6,8,2.2);box('crystal_socket',8,16.5,8,2.5,.7,2.3,'wood');
   line('leather_tie',[7,15.8,7.2],[5.7,12.6,7.2],.48,.22,'leather');
  }else if(id==='pyrocore_staff'){
   gem('flame_heart',8,19.7,8,2.4);
   for(const s of [-1,1]){
    line('flame_cage_lower',[8,16,8],[8+s*3,18.7,8],.9,1.4,'metal');
    line('flame_cage_upper',[8+s*3,18.7,8],[8+s*2,22.5,8],.75,1.2,'metal');
    line('flame_tip',[8+s*2,22.5,8],[8+s*.9,24,8],.5,.7,'gold');
   }
  }else if(id==='thundercall_staff'){
   const bolt=[[9.7,24,8],[6.2,20.2,8],[9,20.2,8],[6.7,16.8,8]];
   for(let i=1;i<bolt.length;i++)line('lightning_conductor',bolt[i-1],bolt[i],.9,1.2,'glow');
   for(const s of [-1,1])line('fork_electrode',[8+s,16,8],[8+s*3.4,21,8],.75,1,'metal');
  }else if(id==='froststar_staff'){
   gem('ice_heart',8,20,8,1.7);
   for(let i=0;i<6;i++){
    const a=i*Math.PI/3,dx=Math.sin(a),dy=Math.cos(a);
    line('snowflake_arm',[8+dx,20+dy,8],[8+dx*4,20+dy*4,8],.5,.7,'edge');
    for(const s of [-1,1])line('ice_branch',[8+dx*2.5,20+dy*2.5,8],[8+dx*3.2+s*dy*.7,20+dy*3.2-s*dx*.7,8],.28,.45,'glow');
   }
  }else if(id==='tempest_staff'){
   ring('cyclone_outer',8,20,8,3.6,'metal',1,8);ring('cyclone_inner',8,20,7.8,2.25,'edge',-2,4);
   gem('storm_eye',8,20,7.5,1.15);
   line('wind_tail',[5.5,17.5,8],[4,16.5,8],.55,.7,'edge');
  }else if(id==='astral_staff'){
   ring('astrolabe',8,20,8,3.8,'gold');star('north_star',8,20,7.5,2.55);
   for(const s of [-1,1])gem('satellite',8+s*3.8,20,8,.75);
  }else{
   ring('arcane_seal',8,20,8,3.4,'gold');gem('arcane_heart',8,20,7.7,1.6);
   for(let i=0;i<3;i++){
    const a=-Math.PI/2+i*Math.PI*2/3,x=8+Math.cos(a)*4.5,y=20+Math.sin(a)*4.5;
    line('seal_spoke',[8+Math.cos(a)*3,20+Math.sin(a)*3,8],[x,y,8],.45,.6,'metal');
    box('three_phase_talisman',x,y,8,1.55,2.5,.65,'rune',-a*180/Math.PI-90);
   }
  }
 }else if(kind==='axe'||kind==='mace'||kind==='trident'){
  shaft(20);
  if(kind==='trident'){
   ring('echo_ring',8,15.3,8,2.1,'gold');
   for(const s of [-1,1]){
    line('swept_fork',[8,17.3,8],[8+s*4,19,8],1,1.5,'metal');
    line('outer_prong',[8+s*4,19,8],[8+s*4.5,22.5,8],.9,1.1,'metal');
    taperedBlade('outer_tine',8+s*4.5,22.5,8,3,1.1,-s*.35,'edge');
   }
   taperedBlade('central_spear',8,20,8,7,1.7,0,'metal');
   gem('abyss_pearl',8,17.6,7,1);
  }else if(kind==='mace'){
   box('hammer_core',8,19.4,8,7.6,5.2,4.5,'metal');
   box('hammer_top_bevel',8,21.8,8,6.7,.7,3.8,'edge');
   box('hammer_bottom_bevel',8,17,8,6.7,.7,3.8,'dark');
   for(const s of [-1,1]){
    box('striking_face',8+s*4.1,19.4,8,.9,4.8,5.2,'edge');
    for(const dz of [-1.6,1.6])box('impact_rib',8+s*4.65,19.4,8+dz,.35,4.2,.6,'dark');
   }
   box('gate_recess',8,19.4,5.7,3.7,3.8,.25,'dark');
   ring('gate_frame',8,19.4,5.4,1.65,'gold');star('starbreaker_core',8,19.4,5.15,1.1);
  }else{
   box('head_socket',8,18.9,8,2.5,5.7,2.8,'dark',45,'y');
   for(const s of id==='worldbreaker_axe'?[-1,1]:[1]){
    // A filled crescent cheek, with a separate connected cutting edge.
    const pts=[[8+s*1,21,8],[8+s*4.5,22.5,8],[8+s*6.3,20.5,8],[8+s*6.8,16.5,8],[8+s*4.7,14.7,8]];
    for(let i=0;i<8;i++){
     const y=15.2+i*.9,outer=y<16.5?4.7+(y-14.7)*2.1/1.8:y<20.5?6.8-(y-16.5)*.5/4:6.3-(y-20.5)*1.8/2;
     box('solid_axe_cheek',8+s*(1+outer)/2,y,8,outer-1,.93,1.3,'steel');
    }
    for(let i=1;i<pts.length;i++){
     line('crescent_edge',pts[i-1],pts[i],.6,.75,'edge');
    }
    line('fault_inlay',[8+s*1.4,19,7.27],[8+s*4.6,20.7,7.27],.4,.18,'glow');
   }
   if(id==='void_fault_axe')line('rear_pick',[6.8,20,8],[3,18.4,8],.85,1.2,'edge');
   taperedBlade('head_spike',8,21.6,8,3.3,1.3,0,'metal');
  }
 }else if(kind==='crossbow'){
  box('wood_stock',8,6.5,8.5,2.2,2.4,12,'wood');
  box('stock_cap',8,6.5,14.2,2.55,2.8,.8,'metal');
  box('stock_cheek',8,8,10,2.5,.65,5,'leather');
  box('grip',8,3.7,9,1.6,4,2,'leather',-15,'x');
  box('rail',8,8.2,2.6,1.3,.8,16,'metal');
  for(const s of [-1,1])box('rail_edge',8+s*.85,8.6,2.6,.25,.45,16,'gold');
  box('limb_socket',8,7.7,-2.5,4,2.1,2,'dark');
  const nock=[8,9,-1+draw*2.2];
  for(const s of [-1,1]){
   const pts=[[8+s*1.5,9,-3],[8+s*6,9,-4+draw*.2],[8+s*10,9,-1+draw*.35]];
   for(let i=1;i<pts.length;i++)line('cross_limb',pts[i-1],pts[i],1,1.2,'metal','xz');
   line('cross_string_'+s,nock,pts.at(-1),.13,.13,'edge','xz');
   box('limb_tip',...pts.at(-1),.65,.65,.65,'gold');
  }
  ring('trigger_guard',8,4.8,8,.9,'metal');
  box('judgment_seal',8,9,8,1.7,.35,2.2,'rune');
  if(loaded==='arrow'){
   line('loaded_bolt',[8,9,-6],[8,9,nock[2]],.25,.25,'wood','xz');
   box('bolt_point',8,9,-6,1,.3,1,'edge',45,'y');
   box('bolt_fletching',8,9,nock[2]-1.2,1,.22,1.5,'edge');
  }else if(loaded==='firework'){
   box('firework_body',8,9.1,0,1.1,1.1,4,'leather');
   box('firework_band',8,9.1,.8,1.18,1.18,.55,'gold');
   box('firework_tip',8,9.1,-2.4,.8,.8,.85,'glow');
   box('firework_stick',8,9.1,3.5,.22,.22,3,'wood');
  }
 }
 const display={
  firstperson_righthand:{rotation:[0,-30,0],translation:[1,1,0],scale:[.65,.65,.65]},
  firstperson_lefthand:{rotation:[0,30,0],translation:[1,1,0],scale:[.65,.65,.65]},
  thirdperson_righthand:{rotation:[0,0,0],translation:[0,2,0],scale:[.7,.7,.7]},
  thirdperson_lefthand:{rotation:[0,0,0],translation:[0,2,0],scale:[.7,.7,.7]},
  gui:{rotation:[10,-20,-30],translation:[0,-1,0],scale:[.57,.57,.57]},
  ground:{translation:[0,3,0],scale:[.35,.35,.35]},fixed:{rotation:[0,0,0],scale:[.6,.6,.6]}
 };
 return {model:{credit:'YichedeRPG 1.1.156 named weapon geometry and indexed material atlas',
  textures:{layer0:`yichederrpg:item/equipment_surface/${id}`,particle:'#layer0'},gui_light:'side',display,elements},palette:p};
}

export function equipmentItemDefinition(id,kind){
 const model=suffix=>({type:'minecraft:model',model:`yichederrpg:item/${id}${suffix}`});
 // Reuse the project's properties: equipment-slot weapons and draw-speed bonuses
 // must render the same charge as the existing client/server combat helpers.
 const pulling={type:'minecraft:range_dispatch',property:`yichederrpg:${kind}_pull`,
  fallback:model('_pulling_0'),entries:[
   {threshold:.65,model:model('_pulling_1')},{threshold:.9,model:model('_pulling_2')}]};
 const using={type:'minecraft:condition',property:`yichederrpg:${kind}_pulling`,on_true:pulling,on_false:model('')};
 if(kind==='bow')return {model:using};
 if(kind==='crossbow')return {model:{type:'minecraft:select',property:'minecraft:charge_type',
  cases:[{when:'arrow',model:model('_arrow')},{when:'rocket',model:model('_firework')}],fallback:using}};
 return {model:model('')};
}
