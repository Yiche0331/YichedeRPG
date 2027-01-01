import {device,jade} from './functional-art.mjs';
import {equipmentAtlas,equipmentPalette} from './equipment-materials.mjs';

// Shared material vocabulary, not a universal object template.
const extra=['paper','ink','jade','stone','silk','scarlet','ivory'];
export function talismanAtlas(theme,paperOnly=false){
 const p=equipmentAtlas(theme).trimEnd().split('\n').map(r=>r.split(''));
 for(let i=0;i<7;i++)for(let y=0;y<16;y++)for(let x=0;x<16;x++){
  const n=i+9,base='pijskrv'[i],edge='dFQ2IVI'[i];
  const writingSurface=[0,4,6].includes(i);
  p[Math.floor(n/4)*16+y][n%4*16+x]=writingSurface?
   (paperOnly?((x===5&&y===7)||(x===10&&y===11)?({0:'b',4:'u',6:'n'})[i]:base):((x<3||y>12)?edge:base)):
   ((x<3||y>12)?edge:(x===4&&y<7?'W':(x+y*3)%31===0?edge:base));
 }
 return p.map(r=>r.join('')).join('\n')+'\n';
}
const tierDesigns={
 low:{theme:'heaven',concept:'下品黃符紙：細長單張、微翹紙頭、略不齊的裁邊',build(k,active){
  k.box('paper_body',8,7.4,8,4.4,10.8,.08,'paper');
  k.box('paper_curl',8,13.14,8.047,4.4,.7,.08,'paper',8,'x');
  k.box('paper_cut_edge',7.88,1.8,8,4.16,.4,.08,'paper');
  k.box('ink_tier_mark',8,12,7.949,.9,.16,.014,'ink');
  if(active){k.path('ink_spell_crown',[[6.8,10.9],[9.1,10.9],[8.1,10.1]],7.949,.23,.014,'ink');k.path('ink_spell_trunk',[[8.1,10.1],[8.1,3.5],[6.8,4.1]],7.949,.25,.014,'ink');k.line('ink_spell_cross',[6.6,8.7],[9.4,8.7],7.938,.24,.014,'ink');k.line('ink_spell_branch',[8.1,6.7],[9.3,5.7],7.938,.23,.014,'ink');}
 }},
 mid:{theme:'tempest',concept:'中品素符紙：單張米白紙、整齊裁邊、微翹紙腳與三點朱砂品記',build(k,active){
  k.box('paper_body',8,7.9,8,4.8,11.3,.08,'ivory');
  k.box('paper_curl',8,1.977,8.026,4.8,.55,.08,'ivory',-6,'x');
  k.box('paper_cut_edge',7.8,13.7,8,4.4,.3,.08,'ivory');
  for(const x of [7.3,8,8.7])k.box('ink_tier_mark',x,12.5,7.949,.22,.22,.014,'ink');
  if(active){k.path('ink_spell_head',[[7,11.5],[8,10.7],[9,11.5]],7.949,.22,.014,'ink');k.path('ink_spell_trunk',[[8,10.7],[8,3.7],[6.9,4.3]],7.949,.26,.014,'ink');k.path('ink_spell_left',[[6.6,9.4],[8,8.8],[6.7,7.8]],7.938,.22,.014,'ink');k.path('ink_spell_right',[[9.4,8.2],[8,7.4],[9.1,6]],7.938,.22,.014,'ink');k.line('ink_spell_cross',[6.5,5.3],[9.4,5.3],7.927,.22,.014,'ink');}
 }},
 high:{theme:'heaven',concept:'上品精製符紙：淡金紙質、切角單張、五點朱砂品記與精細符膽',build(k,active){
  k.box('paper_body',8,7.8,8,5.1,11.8,.08,'silk');
  k.box('paper_cut_edge',7.75,13.85,8,4.6,.3,.08,'silk');
  k.box('paper_lower_edge',8.15,1.75,8,4.8,.3,.08,'silk');
  for(let i=0;i<5;i++)k.box('ink_tier_mark',6.7+i*.65,12.7,7.949,.18,.2,.014,'ink');
  if(active){k.path('ink_spell_crown',[[6.5,11.5],[7.1,12],[8,11.3],[8.9,12],[9.5,11.5]],7.949,.21,.014,'ink');k.path('ink_spell_head',[[6.8,10.6],[8,11.3],[9.2,10.6],[8,9.9],[6.8,10.6]],7.949,.22,.014,'ink');k.path('ink_spell_trunk',[[8,9.9],[8,4.1],[6.8,4.6]],7.949,.26,.014,'ink');k.path('ink_spell_left',[[6.5,9.3],[6.5,8.2],[8,7.8]],7.938,.21,.014,'ink');k.path('ink_spell_right',[[9.5,8.7],[9.5,7.7],[8,7.2]],7.938,.21,.014,'ink');k.line('ink_spell_cross',[6.4,6.3],[9.6,6.3],7.927,.22,.014,'ink');k.path('ink_spell_seal',[[9,3.4],[9.7,3.4],[9.7,4.1],[9,4.1],[9,3.4]],7.949,.15,.014,'ink');}
 }}
};
export const designs={};
for(const [tier,d]of Object.entries(tierDesigns))for(const active of [false,true])designs[`${active?'':'blank_'}skill_talisman_${tier}`]={...d,family:`skill_talisman_${tier}`,active,tier,build:k=>d.build(k,active)};
designs.skill_rune={theme:'arcane',family:'five_domain_rune',concept:'五域技能符文：厚石碑、五色嵌晶與分岔導紋',build(k){
 k.box('rune_stone',8,7,8,6.5,8.6,2,'stone');k.box('stone_crown',8,11.8,8,4.8,1.1,1.7,'stone');k.box('stone_foot',8,2.3,8,4.9,.8,1.7,'stone');
 k.path('etched_fork',[[6.2,9],[8,7.6],[9.8,9]],6.85,.28,.12,'gold');k.path('etched_trunk',[[8,7.6],[8,4.4],[6.6,5.2]],6.85,.3,.12,'gold');
 for(const [x,y,role]of[[8,11,'glow'],[5.6,9.7,'jade'],[10.4,9.7,'scarlet'],[5.6,4.3,'gold'],[10.4,4.3,'ivory']])k.box('domain_crystal',x,y,6.8,.85,1.2,.65,role,45);
 k.box('central_socket',8,7.4,6.6,1.3,1.3,.35,'dark',45);k.box('rune_core',8,7.4,6.32,.8,.8,.3,'glow',45);
 // Rear grooves ensure that this is a carved stone, not a flat badge.
 k.line('back_groove',[6,10],[10,4.5],9.04,.3,.12,'dark');
}};
designs.hub_barrier_repair_charm={theme:'tempest',family:'barrier_repair',concept:'結界修復符：裂開的盾形雙玉片，由金線縫合',build(k){
 k.box('left_jade',6.2,8.7,8,2.7,6.4,.85,'jade',-6);k.box('right_jade',9.8,8.7,8,2.7,6.4,.85,'jade',6);
 k.line('shield_point_left',[4.8,6],[8,2.7],8,1.65,.9,'jade');k.line('shield_point_right',[11.2,6],[8,2.7],8,1.65,.9,'jade');
 k.path('seam',[[7,11],[9,9.8],[7,8.6],[9,7.4],[7,6.2]],7.35,.32,.28,'gold');
 k.box('top_clamp',8,12.2,8,7.8,.65,1.4,'dark');k.path('knot',[[6.8,12.4],[6.8,14],[9.2,14],[9.2,12.4]],8,.35,.45,'scarlet');
 k.box('repair_seal',8,4.8,7.24,1.4,1.4,.24,'gold',45);k.box('restored_light',8,4.8,7.04,.7,.7,.18,'glow',45);
}};
designs.spirit_talisman_altar={theme:'tempest',family:'imprint_altar',block:true,concept:'靈符烙印檯：紅木檯案，朱砂硯、黃紙、長柄玉印和毛筆'};
export function sealPress(){
 const k=device('spirit_talisman_altar','block/functional/spirit_talisman_altar',{
  wood:['wood','a0412f'],ink:['metal','25212f'],gold:['gold','e4b357'],jade:['crystal',jade],
  paper:['metal','ffca57'],silk:['cloth','a12828'],red:['metal','d32e23'],ivory:['metal','fff3c5']
 });
 const {box:b,sprite}=k;
 sprite('paper',['..X..XX.','X.XXXX.X','..X.X...','XXXXXXX.','...XX..X','...X..X.','XXXXX.X.',
  '.X.XXX..','.X..X.XX','.X.X.X..','..XX.X..','.X.X..XX','X..X....','...X....'],{X:'red.3'},4,1);
 for(const x of [2,14])for(const z of [2,14]){
  b('foot',x,.46,z,1.98,.92,1.98,'gold');
  b('leg',x,1.56,z,1.55,1.33,1.55,'wood');
 }
 b('desk',8,2.56,8,14,.87,14,'wood');
 b('cabinet',8,4.14,8.3,10,2.31,9,'ink');
 b('drawer',8,4.08,3.72,8.8,1.78,.35,'wood');
 b('pull',8,4.05,3.4,2,.66,.38,'gold');
 b('lacquer',8,5.62,8,12,.75,12,'wood');
 b('desk_mat',8,6.16,8,8,.32,8,'silk');
 b('talisman_paper',8,6.39,7.78,3.46,.14,7.28,'paper:full');
 b('brush',5.35,6.55,8.67,.49,.48,5.69,'gold');
 b('bristle',5.35,6.57,5.39,.54,.53,1.13,'ivory');
 b('point',5.35,6.56,4.67,.32,.28,.56,'ink');
 b('inkstone',10.86,6.64,6.08,1.97,.64,3.31,'ink');
 b('cinnabar',10.86,6.99,6.08,1.37,.07,2.61,'red');
 b('press_foot',8,7.13,10.69,3.56,1.37,1.82,'gold');
 b('fulcrum',8,9.8,10.02,1.87,4.63,1.88,'wood');
 b('seal',8,8.47,6.73,2.8,.65,2.72,'red');
 b('jade_knob',8,9.83,6.73,2.27,2.12,2.28,'jade');
 b('imprint_rod',8,11.63,6.73,1.34,1.66,1.25,'gold');
 b('lever',8,12.62,8,1.51,1.22,9.96,'wood');
 b('brass_pin',8,12.31,10.19,2,1.39,1.38,'gold');
 b('handle',8,12.69,4.09,1.8,1.62,2.12,'jade');
 return k;
}

export function talismanModel(id){
 if(id==='spirit_talisman_altar')return sealPress().model(240,31);
 const design=designs[id],palette=equipmentPalette(design.theme),elements=[];
 extra.forEach((role,i)=>{const n=i+9,x=n%4*16,y=Math.floor(n/4)*16;palette[role]={uv:[(x+2)/4,(y+2)/4,(x+14)/4,(y+14)/4]};});
 const box=(name,x,y,z,w,h,d,role='gold',angle=0,axis='z')=>{const e={name,from:[x-w/2,y-h/2,z-d/2],to:[x+w/2,y+h/2,z+d/2],faces:Object.fromEntries(['up','down','north','south','east','west'].map(f=>[f,{uv:palette[role].uv,texture:'#surface'}]))};if(angle)e.rotation={origin:[x,y,z],axis,angle,rescale:false};elements.push(e);};
 const line=(name,a,b,z,w,d,role)=>{const dx=b[0]-a[0],dy=b[1]-a[1];box(name,(a[0]+b[0])/2,(a[1]+b[1])/2,z,w,Math.hypot(dx,dy)+.015,d,role,-Math.atan2(dx,dy)*180/Math.PI);};
 const path=(name,p,z,w,d,role)=>{for(let i=1;i<p.length;i++)line(name,p[i-1],p[i],z,w,d,role);};
 design.build({box,line,path});
 return {credit:design.tier?'YichedeRPG paper talismans / 1.1.165':'YichedeRPG talisman workshop / 1.1.164',...(design.block?{parent:'minecraft:block/block'}:{}),textures:{surface:`yichederrpg:item/talisman_surface/${id}`,particle:'#surface'},elements,
  display:{gui:{rotation:[8,-18,0],scale:[.92,.92,.92]},ground:{translation:[0,3,0],scale:[.35,.35,.35]},fixed:{scale:[.65,.65,.65]},firstperson_righthand:{rotation:[0,-20,0],translation:[0,1,0],scale:[.5,.5,.5]},firstperson_lefthand:{rotation:[0,20,0],translation:[0,1,0],scale:[.5,.5,.5]},thirdperson_righthand:{scale:[.4,.4,.4]},thirdperson_lefthand:{scale:[.4,.4,.4]}}};
}
