// Individual construction recipes. Shared code draws primitives, never a common jewelry base.
import {equipmentPalette} from './equipment-materials.mjs';
export const designs={
 star_guard_ring:{theme:'abyss',concept:'六面護甲戒身，星芒嵌於承力上緣',build(k){
  k.path('armor_band',[[4,3.5],[12,3.5],[14,7.5],[11,12],[5,12],[2,7.5],[4,3.5]],8,1.35,3,'metal');
  k.path('inner_bevel',[[4.5,4.4],[11.5,4.4],[12.9,7.5],[10.5,11],[5.5,11],[3.1,7.5]],6.35,.3,.3,'edge');
  k.box('integrated_brow',8,12,8,5.8,1.8,3.1,'dark');k.star('ward_star',8,12,6.25,1.05,'gold');
  for(const x of [2.8,13.2])k.box('side_clasp',x,7.4,8,1.3,2.3,3.5,'gold',x<8?-25:25);
 }},
 flame_conqueror_ring:{theme:'pyro',concept:'不對稱開口焰環，戒臂直接延伸為火舌',build(k){
  k.arc('molten_shank',7.7,7.4,8,4.4,3.9,45,325,13,1.15,1.9,'metal');
  k.path('high_flame',[[11.9,5.4],[13,8],[12,10.4],[10.2,11.8],[10.7,14],[8.7,12.5],[8.6,10.4]],7.5,.85,1.5,'gold');
  k.path('low_flame',[[4,9.6],[4.7,11.3],[6.7,12.4],[6.2,10],[7.4,9]],8,.75,1.2,'glow');
  k.arc('hot_edge',7.7,7.4,6.9,3.7,3.2,125,300,8,.23,.22,'glow');
 }},
 frostmoon_arcana_ring:{theme:'frost',concept:'錯位開口雙月弧與懸尖冰晶',build(k){
  k.arc('outer_crescent',7.4,7.5,8.5,4.3,4.8,30,315,14,.65,1,'edge');
  k.arc('bypass_crescent',8.4,8,7,3.5,4.5,205,490,14,.48,.8,'metal');
  k.path('underfinger_join',[[4.5,4],[5.8,3.1],[8,3],[10,4]],7.8,.55,1.7,'edge');
  k.gem('ice_tip',9.6,12.5,6.8,.75,1.65,'glow');k.gem('small_tip',6.8,4.1,6.6,.55,1,'edge');
 }},
 windpiercer_ring:{theme:'tempest',concept:'斜掠翼形戒臂與鏤空羽脈',build(k){
  k.path('swept_shank',[[3.3,6],[4.3,3.8],[8.5,3],[12,5],[12.7,8.7],[11.7,11.4],[8.8,12.7],[5.8,11.5],[3.3,6]],8,.65,1.1,'edge');
  k.path('left_wing',[[3.5,6.2],[4.5,9.8],[7.5,13.8]],7.6,.75,1.4,'metal');
  for(let i=0;i<4;i++)k.line('quill',[4.2+i*.58,7.2+i*1.3],[7.2+i*.72,8.1+i*1.3],7.3,.35,.7,'edge');
  k.path('opposing_wing',[[12.4,6.6],[11.7,10.2],[9.7,12.3]],8.4,.65,1.3,'gold');
 }},
 abyss_siphon_ring:{theme:'void',concept:'粗暗鐵戒身捲成吸魂鉤',build(k){
  k.arc('deep_shank',7.6,7.8,8.3,4.2,4.7,95,360,12,1.6,2.6,'dark');
  k.path('curling_hook',[[11.8,7.8],[12.4,10.2],[11,12.6],[8.5,13.2],[6.4,12.1],[6.1,10.4],[7.4,9.5],[8.7,10.3]],7.5,.95,1.7,'metal');
  k.gem('captured_soul',8.1,11.2,6.5,.6,1.1,'glow');
  for(let i=0;i<3;i++)k.box('siphon_rib',4.1+i*.75,4.8-i*.48,6.85,.3,1.9,.3,'edge',-35-i*12);
 }},
 wanderer_luck_ring:{theme:'miasma',concept:'編結細繩與雙瓣鏤空戒身',build(k){
  k.path('woven_cord',[[4,5],[4.1,8],[5.5,10],[6,12.2],[8,13],[10,12.2],[10.5,10],[12,8],[12,5],[10,3.4],[6,3.4],[4,5]],8,.5,.7,'leather');
  k.path('jade_loop_left',[[8,9.2],[5.3,9.2],[4.7,11],[6,12],[8,9.2]],7,.55,.6,'glow');
  k.path('jade_loop_right',[[8,9.2],[10.7,9.2],[11.3,11],[10,12],[8,9.2]],7,.55,.6,'metal');
  k.line('binding',[6.4,8.3],[9.6,10.2],6.6,.4,.5,'gold');for(const x of [4,12])k.box('rope_knot',x,6,8,.9,1.3,1,'gold');
 }},
 arcane_circuit_ring:{theme:'arcane',concept:'雙層六角迴路戒套與側向導能橋',build(k){
  const p=[[4,4],[12,4],[14,8],[12,12],[4,12],[2,8],[4,4]];
  k.path('front_circuit',p,6.5,.55,.65,'gold');k.path('rear_circuit',p,9.5,.75,.9,'dark');
  for(const [x,y]of[[4,4],[12,4],[4,12],[12,12]])k.box('bridge',x,y,8,1.1,1.1,3.6,'metal');
  k.path('track',[[3.1,8],[4.7,5],[11.3,5],[12.9,8]],6.1,.2,.18,'glow');
  k.box('logic_channel',8,12.3,8,5.5,.6,3.1,'metal');k.box('logic_inset',8,12.67,8,3,.15,2.1,'rune');
 }},
 warbreaker_ring:{theme:'steel',concept:'厚重斷甲指虎戒，斷口為主輪廓',build(k){
  k.path('reinforced_u',[[3,11.5],[2.6,6],[4.5,3],[11.5,3],[13.4,6],[13,11.5]],8,1.7,3.7,'dark');
  k.box('left_jaw',5,11.7,8,4,2.7,4,'steel',12);k.box('right_jaw',11,11.7,8,4,2.7,4,'edge',-12);
  k.line('fracture_bridge',[6.7,10.8],[9.3,12.5],8,.65,2.8,'gold');for(const x of [3.3,12.7])k.box('impact_rib',x,7,8,1.8,1,4.2,'metal');
 }},
 space_ring:{theme:'void',concept:'縱橫交錯空間環，具有前後立體層次',build(k){
  k.arc('vertical_orbit',8,8,8,4.8,4.8,0,360,16,.55,.7,'metal');k.arcXZ('equatorial_orbit',8,8,8,4.5,4.5,0,360,16,.45,.65,'gold');
  k.arc('inner_orbit',8,8,7.1,3.2,3.2,30,295,12,.35,.45,'edge');
  for(const x of [3.3,12.7])k.box('portal_hinge',x,8,8,1.2,1.2,1.5,'dark');k.gem('rift_lens',8,11.1,6.8,.6,1.1,'glow');
 }},
 spirit_herb_ring:{theme:'miasma',concept:'藤蔓穿繞成戒身，葉片沿枝生長',build(k){
  k.path('main_vine',[[4,4.5],[3.4,7.3],[4.5,11],[7.6,12.8],[10.8,11.5],[12.4,8.3],[11.6,4.6],[8,3.1],[4,4.5]],8,.55,.75,'wood');
  k.path('climbing_vine',[[6,3.5],[9.2,4.2],[11.4,7],[10.8,9.5],[8,12.2],[5.5,11.2],[4.8,8]],7.2,.38,.5,'gold');
  for(const [x,y,a]of[[3.7,7.5,-30],[5.1,11.1,40],[9.6,12,-50],[12,7.3,25],[8.8,3.6,-55]])k.leaf('leaf',x,y,6.8,2,1.15,a,'metal');k.gem('dew',7.7,12.4,6.2,.4,.65,'glow');
 }},
 alchemy_storage_ring:{theme:'heaven',concept:'寬筒納戒，丹匣整合於戒壁',view:[38,-25,0],build(k){
  k.arcXZ('lower_cuff',8,5,8,4.2,4.2,0,360,12,.65,.6,'gold');k.arcXZ('upper_cuff',8,10,8,4.2,4.2,0,360,12,.65,.6,'gold');
  for(let i=0;i<8;i++){const a=i*Math.PI/4;k.box('pill_case',8+Math.cos(a)*4.2,7.5,8+Math.sin(a)*4.2,1.5,4.5,1.5,i%2?'metal':'dark');}
  k.box('seal_lock',8,8,3.25,2.8,2.8,.55,'rune');k.box('seal_pin',8,8,2.9,.5,1.5,.25,'gold');
 }},
 star_guard_necklace:{theme:'abyss',concept:'寬護領式星盾項鍊，護片分布整段前襟',build(k){
  k.path('collar_back',[[2.2,12.8],[4,14.2],[12,14.2],[13.8,12.8]],8,.5,.7,'gold');k.path('armored_collar',[[2.2,12.8],[3,9],[5,6.6],[8,4.8],[11,6.6],[13,9],[13.8,12.8]],8,1,1.5,'metal');
  for(const [x,y,a]of[[3,9,-20],[5,6.8,-35],[11,6.8,35],[13,9,20]])k.box('ward_plate',x,y,7,1.8,2.8,.85,'dark',a);
  k.path('shield',[[6,6],[10,6],[10,3.7],[8,2],[6,3.7],[6,6]],6.5,.65,1,'edge');k.star('emblem',8,4.5,6,1,'gold');
 }},
 flame_conqueror_necklace:{theme:'pyro',concept:'偏心焰墜，厚鍊與細索不對稱相接',build(k){
  k.path('fine_chain',[[3.3,13],[6,14.4],[12.2,13],[12.8,9.3],[10.5,6.5]],8,.3,.4,'gold');k.path('heavy_chain',[[3.3,13],[2.5,10],[4,7.5],[6,6]],8,.85,1.1,'dark');
  k.path('fire_drop',[[6,6],[4.8,4],[6.7,2],[9.7,2.6],[11,5],[9.5,8.5],[9.1,5.1],[7.7,4],[7.7,7.3],[6,6]],7,.9,1.3,'metal');k.gem('ember',8.1,3.6,6.1,.7,1.2,'glow');
 }},
 frostmoon_arcana_necklace:{theme:'frost',concept:'短束頸銀鍊與偏側月墜、垂落冰滴',build(k){
  k.path('choker',[[2,12],[3.4,14],[12.6,14],[14,12],[12.7,9.5],[3.3,9.5],[2,12]],8,.65,.7,'edge');k.line('suspension',[10.8,9.5],[10.8,7.8],7.8,.28,.4,'gold');
  k.arc('moon',9.4,5.7,7.3,2.7,3,50,315,11,.7,.8,'metal');
  for(const [x,y]of[[4.1,8.3],[6.4,7.9],[9.4,2.6]]){k.line('drop_link',[x,y+1.2],[x,y+.3],7.6,.2,.3,'edge');k.gem('frost_drop',x,y,7,.42,.8,'glow');}
 }},
 windpiercer_necklace:{theme:'tempest',concept:'長 Y 字束索，羽飾高低錯落',build(k){
  k.path('neck_cord',[[4,14],[7,14.5],[12.4,13.8],[12,11],[8.2,7.3],[4.6,10.8],[4,14]],8,.25,.4,'leather');k.line('long_tail',[8.2,7.3],[6.5,1.8],7.5,.25,.35,'gold');k.line('short_tail',[8.2,7.3],[10,4.2],8.2,.23,.3,'gold');
  k.leaf('long_feather',6.6,4.4,7,3.8,.65,-20,'edge');k.leaf('short_feather',9.8,5.5,7.5,2.4,.6,25,'metal');k.box('knot',8.2,7.3,7.4,.8,.8,.7,'gold',45);
 }},
 abyss_siphon_necklace:{theme:'void',concept:'雙股沉重頸鍊與空心獠牙深垂輪廓',build(k){
  k.path('outer_chain',[[3,14],[2.2,11],[3.5,7],[6,4.5],[10,4.5],[12.5,7],[13.8,11],[13,14]],8,.7,1,'dark');k.path('inner_chain',[[4,14],[3.9,11],[5,8],[8,6.2],[11,8],[12.1,11],[12,14]],7.5,.45,.7,'metal');
  k.path('left_fang',[[5,7],[4.3,4.8],[6.3,2.5],[7,3.9]],6.8,.75,1.2,'edge');k.path('right_fang',[[11,7],[11.7,4.8],[9.7,2.5],[9,3.9]],7,.75,1.2,'metal');k.gem('soul_drop',8,4.7,6.5,.75,1.5,'glow');
 }},
 wanderer_luck_necklace:{theme:'miasma',concept:'串珠旅行繩與偏心三枚銅錢',build(k){
  k.path('string',[[4,14],[2.5,11.4],[3,8.8],[5,6.8],[9,6],[12.5,8.7],[13,12.3],[10,14.3],[4,14]],8,.22,.25,'leather');
  for(const [x,y]of[[3.1,12.5],[2.7,10],[4,7.9],[6.4,6.5],[11.1,7.6],[12.8,10.2],[11.8,13.2]])k.box('jade_bead',x,y,8,.85,1,.9,'metal',25);
  for(const [x,y,r]of[[6.5,4.6,1.35],[9,3,1],[11,5.7,.8]]){k.line('coin_tie',[x,y+r],[x-.2,6.5],7.5,.22,.3,'leather');k.arc('coin',x,y,7,r,r,45,405,8,.4,.55,'gold');}
 }},
 steelheart_necklace:{theme:'steel',concept:'鋼製短鍊與折面護心甲，低寬厚實',build(k){
  k.path('steel_chain',[[3.5,13],[3.3,10],[5,8],[11,8],[12.7,10],[12.5,13]],8,.7,1.1,'edge');k.path('back_link',[[3.5,13],[5.5,14],[10.5,14],[12.5,13]],8,.4,.6,'dark');
  k.box('left_plate',6.4,6.7,7,3.2,4.4,1.5,'steel',-28);k.box('right_plate',9.6,6.7,7.12,3.2,4.4,1.5,'edge',28);k.box('keel',8,4,7,3.7,3.7,1.7,'dark',45);k.line('ridge',[8,3.1],[8,8.6],6,.4,.3,'gold');for(const x of [5.6,10.4])k.box('rivet',x,7.4,6,.5,.5,.4,'gold');
 }},
 timesand_necklace:{theme:'heaven',concept:'長方吊架與長短雙鍊，沙漏構成整個主體',build(k){
  k.path('suspension',[[5,10.8],[4,14.4],[12,14.4],[11,10.8]],8,.28,.45,'gold');k.line('secondary_strand',[4.5,13.6],[4.5,5],8.4,.2,.3,'dark');k.box('counterweight',4.5,4.5,8.3,.7,1.2,.8,'metal');
  for(const y of [3,10.5])k.box('endcap',8,y,7.5,5,.8,2,'gold');for(const x of [5.8,10.2])k.line('pillar',[x,3.3],[x,10.2],7.7,.35,.5,'dark');
  k.path('glass_left',[[6.3,9.8],[6.5,8.5],[7.7,6.7],[6.5,5],[6.3,3.7]],7.2,.35,.65,'edge');k.path('glass_right',[[9.7,9.8],[9.5,8.5],[8.3,6.7],[9.5,5],[9.7,3.7]],7.2,.35,.65,'edge');k.line('sand',[8,9],[8,4.2],7,.2,.25,'glow');k.box('sand_pile',8,4.1,7,2,.4,.8,'gold');
 }}
};
export function accessoryModel(id){
 const design=designs[id],palette=equipmentPalette(design.theme),elements=[];
 const box=(name,x,y,z,w,h,d,role='gold',angle=0,axis='z')=>{const e={name,from:[x-w/2,y-h/2,z-d/2],to:[x+w/2,y+h/2,z+d/2],faces:Object.fromEntries(['up','down','north','south','east','west'].map(f=>[f,{uv:palette[role].uv,texture:'#surface'}]))};if(angle)e.rotation={origin:[x,y,z],axis,angle,rescale:false};elements.push(e);};
 const line=(name,a,b,z,w,d,role)=>{const dx=b[0]-a[0],dy=b[1]-a[1];box(name,(a[0]+b[0])/2,(a[1]+b[1])/2,z,w,Math.hypot(dx,dy)+.025,d,role,-Math.atan2(dx,dy)*180/Math.PI);};
 const path=(name,p,z,w,d,role)=>{for(let i=1;i<p.length;i++)line(name,p[i-1],p[i],z,w,d,role);};
 const arc=(name,x,y,z,rx,ry,start,end,n,w,d,role)=>path(name,Array.from({length:n+1},(_,i)=>{const a=(start+(end-start)*i/n)*Math.PI/180;return[x+rx*Math.cos(a),y+ry*Math.sin(a)];}),z,w,d,role);
 const arcXZ=(name,x,y,z,rx,rz,start,end,n,w,h,role)=>{for(let i=0;i<n;i++){const a=(start+(end-start)*i/n)*Math.PI/180,b=(start+(end-start)*(i+1)/n)*Math.PI/180,dx=rx*(Math.cos(b)-Math.cos(a)),dz=rz*(Math.sin(b)-Math.sin(a));box(name,x+rx*(Math.cos(a)+Math.cos(b))/2,y,z+rz*(Math.sin(a)+Math.sin(b))/2,w,h,Math.hypot(dx,dz)+.025,role,Math.atan2(dx,dz)*180/Math.PI,'y');}};
 const gem=(name,x,y,z,w,h,role)=>{box(name,x,y,z,w,h,.7,role,45);box(name+'_facet',x-.1,y+.1,z-.4,w*.35,h*.35,.14,'edge',45);};
 const star=(name,x,y,z,r,role)=>{box(name,x,y,z,.35,2*r,.3,role);box(name,x,y,z-.02,2*r,.35,.3,role);box(name+'_heart',x,y,z-.25,.7,.7,.2,'glow',45);};
 const leaf=(name,x,y,z,length,width,angle,role)=>{
  const a=angle*Math.PI/180;
  for(const [t,h,w]of[[-.35,.3,.4],[0,.4,1],[.35,.3,.4]])box(name,x-Math.sin(a)*length*t,y+Math.cos(a)*length*t,z,width*w,length*h,.4,role,angle);
  box(name+'_vein',x,y,z-.28,.12,length*.85,.1,'gold',angle);
 };
 design.build({box,line,path,arc,arcXZ,gem,star,leaf});
 return {credit:'YichedeRPG individually constructed accessories / 1.1.162',textures:{surface:`yichederrpg:item/accessory_surface/${id}`,particle:'#surface'},elements,
  display:{gui:{rotation:design.view||[12,-18,0],scale:[.88,.88,.88]},ground:{translation:[0,3,0],scale:[.35,.35,.35]},fixed:{scale:[.6,.6,.6]},firstperson_righthand:{rotation:[0,-20,0],translation:[0,1,0],scale:[.5,.5,.5]},firstperson_lefthand:{rotation:[0,20,0],translation:[0,1,0],scale:[.5,.5,.5]},thirdperson_righthand:{scale:[.4,.4,.4]},thirdperson_lefthand:{scale:[.4,.4,.4]}}};
}
