// Explicit full constructions. Only a base light source and its stable upgrade share a scaffold.
import {equipmentPalette,equipmentAtlas} from './equipment-materials.mjs';
const extraRoles=['amber','orange','cyan','green','pearl','red','stone'];
export function charmAtlas(theme){
 const pixels=equipmentAtlas(theme).trimEnd().split('\n').map(s=>s.split(''));
 for(let i=0;i<7;i++)for(let y=0;y<16;y++)for(let x=0;x<16;x++){
  const role=i+9,c='aocgprs'[i],rim=x<3||x>12||y<3||y>12;
  // Organic and luminous surfaces use their own shaded edge, never a shared metallic frame.
  pixels[Math.floor(role/4)*16+y][role%4*16+x]=rim?'htjvqfe'[i]:(x===4&&y>3&&y<7?'W':((x+2*y)%19===0?'I':c));
 }
 return pixels.map(p=>p.join('')).join('\n')+'\n';
}
export const lightDesigns={
 lantern:{theme:'pyro',concept:'銅框提燈：四柱包住暖光燈室，挑簷頂蓋與提環',build(k,s){
  k.box('lamp',8,7,8,4.8,5.2,4.8,'amber');
  for(const y of [3.7,10.2])k.box('copper_rim',8,y,8,6.5,.8,6.5,'gold');
  for(const x of [5.1,10.9])for(const z of [5.1,10.9])k.box('upright',x,7,z,.55,5.8,.55,'dark');
  k.box('hood',8,11,8,4.5,.7,4.5,'metal');k.path('handle',[[6,11.3],[6,13.4],[10,13.4],[10,11.3]],8,.55,.55,'dark');
  if(s){k.box('reservoir',8,2.6,8,5.2,1.4,5.2,'dark');k.box('reservoir_window',8,2.6,5.3,3.2,.6,.25,'cyan');k.path('bracing',[[5.3,4.3],[8,6],[10.7,4.3]],4.6,.4,.4,'gold');}
 }},
 soul_lantern:{theme:'tempest',concept:'靈魂囚燈：修長尖拱、青焰囊與三叉底座',build(k,s){
  k.box('soul_vessel',8,7.3,8,3.4,5.8,3.8,'cyan');k.box('lower_heart',8,4.3,8,2.1,1.2,2.5,'glow');
  k.path('arch_left',[[5.4,3.8],[4.7,9.3],[6.5,11.5],[8,12.8]],7.8,.65,.8,'dark');k.path('arch_right',[[10.6,3.8],[11.3,9.3],[9.5,11.5],[8,12.8]],7.8,.65,.8,'dark');
  k.box('backbone',8,7.4,10.3,.55,6.7,.65,'metal');k.box('foot',8,3.8,8,6,.6,4.8,'metal');
  for(const x of [5.8,8,10.2])k.box('prong',x,2.7,8,.6,1.8,.8,'edge');k.arc('bail',8,13.7,8,.65,.65,0,360,6,.25,.35,'edge');
  if(s){k.path('soul_guard',[[4.6,5],[3.3,7.5],[4.6,10]],7.8,.55,.7,'gold');k.path('soul_guard',[[11.4,5],[12.7,7.5],[11.4,10]],7.8,.55,.7,'gold');k.box('seal',8,3.4,5.2,1.8,1.5,.4,'rune');}
 }},
 torch:{theme:'pyro',concept:'木柄火把：纏繩柄與偏斜立體火舌',build(k,s){
  k.box('shaft',7.2,5.3,8,1.7,7.7,1.7,'wood',-12);for(const y of [6.6,7.4,8.2])k.box('wrap',7.7,y,8,2.3,.45,2.2,'leather',-12);
  k.box('flame_body',8.2,10,8,3,3.6,2.7,'orange',-12);k.box('flame_tip',9.1,12.3,8,1.4,2.5,1.5,'amber',-25);k.box('side_flame',6.7,10.9,8,1.3,2.9,1.7,'orange',20);k.box('hot_heart',8.1,9.7,6.45,1.1,2.2,.3,'amber',-12);
  k.arc('lanyard',6.2,2.4,8,1.6,1.1,25,340,8,.3,.4,'leather');
  if(s){k.box('fuel_sleeve',7.1,4.3,8,2.7,3.5,2.6,'dark',-12);k.box('sleeve_glyph',7.1,4.3,6.4,1.5,2,.25,'rune',-12);k.path('fire_basket',[[5.4,10.5],[6,8.7],[9.6,8.7],[11,10.5]],8,.5,2.3,'gold');}
 }},
 soul_torch:{theme:'tempest',concept:'靈魂火炬：黑曜雙叉托住偏心青焰，無木柄纏繩',build(k,s){
  k.box('obsidian_handle',8,4.7,8,1.35,6.5,1.9,'dark');k.box('pommel',8,1.5,8,2.1,.8,2.5,'metal');
  k.path('fork',[[5.8,10.8],[5.4,7.8],[8,6.4],[10.6,7.8],[10.2,10.8]],8,.65,1.9,'metal');
  k.box('soul_flame',8.1,10.3,8,2.4,3.5,2.5,'cyan',15);k.box('blue_tip',7.5,12.8,8,1.15,2,1.1,'glow',25);k.box('wick',8,8.1,8,.7,2,1,'edge');
  if(s){k.box('crossguard',8,5.9,8,6,.6,2.6,'gold');k.box('capacitor',8,3.5,9.6,2.4,3.4,1.2,'dark');k.box('seal',8,3.8,6.8,1.8,1.8,.35,'rune');}
 }},
 redstone_torch:{theme:'blood',concept:'紅石訊標：音叉電極包住紅晶，偏置線圈握柄',build(k,s){
  k.box('battery',7.5,5,8,2.6,6.5,2.4,'dark');for(const y of [3.2,4.4,5.6])k.box('winding',7.5,y,8,3,.4,2.8,'gold');
  k.path('left_terminal',[[6.4,7],[5.4,8.1],[5.4,12.4]],8,.65,1.1,'steel');k.path('right_terminal',[[8.7,7],[10.7,8.1],[10.7,12.4]],8,.65,1.1,'steel');
  k.box('red_crystal',8,10.6,8,2.3,3.2,2.3,'red',45);k.line('conductor',[7.5,7.5],[8,9.4],8,.55,1,'gold');
  if(s){k.box('cell_2',10,4.5,8,1.6,4.8,2,'metal');k.path('regulator_rail',[[11.8,2.3],[11.8,7],[10.8,8]],8,.5,.9,'gold');k.box('status',10,4.8,6.8,.65,2.5,.25,'red');}
 }},
 glowstone:{theme:'pyro',concept:'螢石原礦簇：不規則晶面與半包覆岩座，細銅線固定',build(k,s){
  k.box('rock_base',7.8,4.6,8,5.8,2.4,4.6,'stone',-9);k.box('main_ore',7.1,8.5,8,4.3,5.4,4.4,'amber',-15);k.box('right_ore',10.7,7.3,8,3.2,3.8,3.5,'orange',25);k.box('upper_ore',8.8,11,8.3,2.6,3.4,3.1,'amber',25);k.box('chip',4.2,7.2,8,1.9,2.6,2.5,'amber',-25);
  k.path('copper_tie',[[3.5,6.4],[5.2,4.6],[10.2,4.5],[12.6,7.2]],5.5,.35,.45,'gold');k.arc('hook',8.4,13.5,8,.85,1,25,340,7,.3,.45,'gold');
  if(s){k.box('cradle',8,3,8,7.4,.8,5.4,'dark');k.box('clamp_left',4.1,4.2,8,.8,2.9,3.3,'gold');k.box('clamp_right',11.9,4.2,8,.8,2.9,3.3,'gold');k.box('storage',8,2.1,8,4.6,1,3.8,'metal');}
 }},
 sea_lantern:{theme:'tempest',concept:'海晶立方：斜角框架與白色燈芯，潮汐雙鰭底托',build(k,s){
  k.box('sea_core',8,8.2,8,5.5,5.5,4.8,'cyan',45);k.path('prism_frame',[[8,13],[12.8,8.2],[8,3.4],[3.2,8.2],[8,13]],5.4,.6,.6,'edge');
  k.path('left_fin',[[8,3.2],[4.8,3.8],[2.6,6.2]],8,.65,2.7,'metal');k.path('right_fin',[[8,3.2],[11.2,3.8],[13.4,6.2]],8,.65,2.7,'metal');k.box('top_clasp',8,13.3,8,1.6,.9,2.6,'gold');k.box('pearl_window',8,8.2,5.25,2.9,2.9,.3,'edge',45);
  if(s){k.path('rear_frame',[[8,13.5],[13.3,8.2],[8,2.9],[2.7,8.2],[8,13.5]],10.8,.45,.55,'gold');k.box('wave_regulator',8,1.9,8,3.5,1,3.6,'dark');}
 }},
 ochre_froglight:{theme:'heaven',concept:'赭黃蛙明燈：短圓琥珀種莢，弧形肋骨與雙耳提扣',build(k,s){
  k.box('pod',8,7.2,8,5.6,5.7,4.7,'amber');k.box('pod_crown',8,10.4,8,4.1,.9,3.5,'amber');k.box('pod_base',8,4,8,4.1,.9,3.5,'amber');
  for(const x of [4.8,11.2])k.path('rib',[[8,3.2],[x,4.6],[x,9.8],[8,11.2]],8,.5,1,'gold');
  k.path('left_ear',[[6,11],[5.2,13],[7.3,13.4],[8,11.3]],8,.45,.6,'leather');k.path('right_ear',[[8,11.3],[8.7,13.4],[10.8,13],[10,11]],8,.45,.6,'leather');
  if(s){for(const x of [5.9,10.1])k.box('pod_buckle',x,6.8,5.15,.55,5.8,.65,'gold');k.box('lower_seal',8,3,8,2.7,1.1,3.7,'rune');}
 }},
 verdant_froglight:{theme:'miasma',concept:'翠綠蛙明燈：蓮座承露珠，寬葉向兩側展開',build(k,s){
  k.box('light_bud',8,9.2,8,3.8,4.5,3.8,'green');k.box('bud_tip',8,11.9,8,2.3,1.1,2.4,'green');
  k.box('leaf_left',4.6,6.9,8,2.5,4.8,2.1,'metal',35);k.box('leaf_right',11.4,6.9,8,2.5,4.8,2.1,'metal',-35);k.box('front_leaf',8,5.6,5.9,3.5,2.3,1.6,'steel',45);k.box('back_leaf',8,5.6,10,3.5,2.3,1.6,'metal',-45);
  k.path('root_hook',[[8,4.4],[7,2.8],[9.8,1.8],[11,3.3]],8,.55,.6,'wood');k.line('vein_left',[3.8,8.2],[6,4.8],6.7,.22,.3,'gold');k.line('vein_right',[12.2,8.2],[10,4.8],6.7,.22,.3,'gold');
  if(s){k.path('support_stem',[[4,10],[3,6.6],[5.8,3.7],[10.2,3.7],[13,6.6],[12,10]],9.7,.45,.5,'gold');k.box('reservoir_seed',8,3.5,8,1.8,1.5,1.8,'glow');}
 }},
 pearlescent_froglight:{theme:'void',concept:'珠光蛙明燈：貝扇外殼張開，中央包覆乳白光珠',build(k,s){
  for(let i=-2;i<=2;i++)k.box('shell_rib',8+i*1.35,8.2-Math.abs(i)*.55,9.3,1.9,7-Math.abs(i)*.5,1.2,'pearl',-i*17);
  for(const [dy,w,h,d]of[[-1.55,1.8,.6,1.5],[-.95,3.1,.6,2.6],[0,3.8,1.3,3.2],[.95,3.1,.6,2.6],[1.55,1.8,.6,1.5]])k.box('pearl_facet',8,7+dy,6.9,w,h,d,'pearl');
  k.box('hinge',8,3.5,8,3.5,1.4,3.3,'gold');k.path('bail',[[7,3],[6.6,1.7],[9.4,1.7],[9,3]],8,.4,.6,'gold');
  if(s){k.path('shell_mount',[[3.1,6],[5.3,3.1],[10.7,3.1],[12.9,6]],8,.65,1.2,'dark');k.box('pearl_seal',8,3.2,5.9,1.3,1.2,.5,'rune');}
 }},
 end_rod:{theme:'heaven',concept:'終界燭：細長白燭、紫晶足座與懸臂固定架',build(k,s){
  k.box('rod',8,8.1,8,1.3,10.8,1.3,'edge');k.box('crystal_foot',8,2.3,8,3.7,1.5,3.7,'metal');k.box('end_tip',8,13.7,8,1.8,.6,1.8,'glow');
  k.path('mount',[[6.8,3],[5,4.4],[5,8],[6.5,9.5]],8,.6,.85,'dark');k.box('cross_pin',8,3.3,8,5,.5,1.6,'gold');
  if(s){k.path('counter_arm',[[9.3,3],[11,4.4],[11,11],[9.3,12]],8,.5,.7,'gold');for(const y of [5.5,10.5])k.box('flux_collar',8,y,8,2.4,.55,2.4,'metal');}
 }},
 jack_o_lantern:{theme:'pyro',concept:'南瓜燈：隆起瓜瓣、雕刻鬼臉與捲曲瓜梗',build(k,s){
  k.box('pumpkin_center',8,6.6,8,5.2,7,5.6,'orange');k.box('left_lobe',4.8,6.6,8,2,5.6,4.6,'orange');k.box('right_lobe',11.2,6.6,8,2,5.6,4.6,'orange');
  for(const x of [5.8,10.2])k.box('groove',x,6.6,5.1,.25,5.7,.25,'wood');
  for(const x of [6.5,9.5]){k.box('eye_socket',x,7.8,5.05,1.55,1.55,.35,'dark',45);k.box('eye_fire',x,7.65,4.84,.65,.6,.18,'amber');}
  k.box('mouth',8,5.2,5.05,3.7,1.3,.35,'dark');for(const x of [6.8,9.2])k.box('tooth',x,5.7,4.82,.6,.7,.2,'orange');
  k.path('stem',[[8,10],[8,11.8],[6.2,12.8],[5.1,11.8]],8,.8,1,'wood');
  if(s){k.box('foot_ring',8,2.6,8,7.5,.7,5.8,'dark');k.path('swing_handle',[[3.5,7.8],[3.5,12],[5,14],[11,14],[12.5,12],[12.5,7.8]],8,.45,.55,'gold');}
 }},
 shroomlight:{theme:'pyro',concept:'蕈光體：偏心菌柄與層疊菌傘，傘下發光菌褶',build(k,s){
  k.box('stem',7,4.6,8,2.6,5.6,2.9,'wood',-8);k.box('cap_lower',8,7.8,8,9.1,1.4,6,'amber');k.box('cap_mid',8,9.1,8,8,1.5,5.4,'orange');k.box('cap_top',7.5,10.3,8,5.7,1.1,4.3,'orange');
  for(const x of [4.8,6.2,7.6,9,10.4])k.box('gill',x,6.8,8,.35,.8,4.9,'amber');for(const [x,y,z]of[[5.8,10.1,7],[8.4,11,8.2],[10.6,9.9,8.3]])k.box('spot',x,y,z,1,.2,1.2,'edge');
  k.path('root',[[6.7,2.1],[4.8,1.5],[3.9,2.2]],8,.6,.8,'wood');
  if(s){k.box('cultivation_cup',7,2.2,8,4.3,2.4,4.1,'dark');k.box('moisture_window',7,2.5,5.8,2.4,.7,.3,'green');k.path('cap_support',[[5,3],[3,6],[3.2,8]],9,.5,.7,'gold');}
 }}
};
export const utilityDesigns={
 shrinking_charm:{theme:'arcane',concept:'縮小掛飾：外張四爪向中央聚焦，側置縮尺滑軌',build(k){
  for(const [x,y,a]of[[4.1,11.5,-45],[11.9,11.5,45],[4.1,4.5,45],[11.9,4.5,-45]]){k.box('jaw',x,y,8,.8,4,1.3,'gold',a);}
  k.path('focus_frame',[[5.6,8],[8,10.4],[10.4,8],[8,5.6],[5.6,8]],8,.55,1.6,'metal');k.box('focus_crystal',8,8,7.8,1.6,1.6,1.8,'glow',45);
  for(const [a,b]of[[[4.1,11.5],[6.8,9.2]],[[11.9,11.5],[9.2,9.2]],[[4.1,4.5],[6.8,6.8]],[[11.9,4.5],[9.2,6.8]]])k.line('jaw_slide',a,b,8.4,.35,.55,'dark');
  k.box('ruler',2.1,8,8,.5,8,.8,'dark');for(const y of [5,7,9,11])k.box('tick',2.5,y,8,.65,.22,.9,'edge');k.box('slider',2.2,8.3,7.6,1.3,1,.5,'rune');
 }},
 broken_light_charm:{theme:'steel',concept:'破損掛飾：斷裂燈框、熄滅碎晶與歪斜底板',build(k){
  k.box('bent_base',8,4.4,8,6.5,.8,4.8,'stone',-12);k.path('left_frame',[[5.1,4.8],[4.5,9.5],[6.3,11.8]],8,.8,1.4,'dark');k.path('right_frame',[[10.4,4],[11.8,6.5],[11,8.1]],8,.8,1.4,'dark');
  k.box('dead_core',7.4,6.4,8,3,2.7,3.1,'stone',20);k.box('loose_shard',10,4.7,6,1.4,1.1,1.1,'edge',-25);k.line('dangling_wire',[6.3,11.8],[8,10.8],8,.25,.3,'gold');k.box('empty_socket',7,5.3,5.5,1,1.5,.5,'dark',20);
 }}
};
export function charmModel(id){
 const stable=id.startsWith('stable_'),base=id.replace(/^stable_/,'').replace(/_charm$/,''),design=utilityDesigns[id]||lightDesigns[base];
 if(!design)throw new Error('Unknown charm '+id);
 const palette=equipmentPalette(design.theme),elements=[];
 extraRoles.forEach((role,i)=>{const n=i+9,x=n%4*16,y=Math.floor(n/4)*16;palette[role]={uv:[(x+2)/4,(y+2)/4,(x+14)/4,(y+14)/4]};});
 const box=(name,x,y,z,w,h,d,role='gold',angle=0)=>{const e={name,from:[x-w/2,y-h/2,z-d/2],to:[x+w/2,y+h/2,z+d/2],faces:Object.fromEntries(['up','down','north','south','east','west'].map(f=>[f,{uv:palette[role].uv,texture:'#surface'}]))};if(angle)e.rotation={origin:[x,y,z],axis:'z',angle,rescale:false};elements.push(e);};
 const line=(name,a,b,z,w,d,role)=>{const dx=b[0]-a[0],dy=b[1]-a[1];box(name,(a[0]+b[0])/2,(a[1]+b[1])/2,z,w,Math.hypot(dx,dy)+.025,d,role,-Math.atan2(dx,dy)*180/Math.PI);};
 const path=(name,p,z,w,d,role)=>{for(let i=1;i<p.length;i++)line(name,p[i-1],p[i],z,w,d,role);};
 const arc=(name,x,y,z,rx,ry,start,end,n,w,d,role)=>path(name,Array.from({length:n+1},(_,i)=>{const a=(start+(end-start)*i/n)*Math.PI/180;return[x+rx*Math.cos(a),y+ry*Math.sin(a)];}),z,w,d,role);
 design.build({box,line,path,arc},stable);
 return {credit:'YichedeRPG light charms / 1.1.163 / '+base,textures:{surface:`yichederrpg:item/light_charm_surface/${id}`,particle:'#surface'},elements,
  display:{gui:{rotation:[12,-25,0],scale:[.9,.9,.9]},ground:{translation:[0,3,0],scale:[.35,.35,.35]},fixed:{scale:[.65,.65,.65]},firstperson_righthand:{rotation:[0,-20,0],translation:[0,1,0],scale:[.5,.5,.5]},firstperson_lefthand:{rotation:[0,20,0],translation:[0,1,0],scale:[.5,.5,.5]},thirdperson_righthand:{scale:[.4,.4,.4]},thirdperson_lefthand:{scale:[.4,.4,.4]}}};
}
