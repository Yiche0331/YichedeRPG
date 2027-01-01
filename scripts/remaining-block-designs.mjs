import {device,ember,jade,water} from './functional-art.mjs';
import {arrayMiniature} from './functional-portals.mjs';

export const blockDesigns={};
function add(id,concept,swatches,build,yaw=207,pitch=28){
 const k=device(id,'block/functional/'+id,swatches,128);
 build(k);
 blockDesigns[id]={family:id,theme:'crafted',block:true,concept,version:'1.1.209',
  native:k.model(yaw,pitch),pixels:k.material()};
}

add('animal_docking_anchor','接駁定位點：馬蹄鐵標誌、實木繫馬欄與拴繩索圈',{
 wood:['wood','b97c43'],bark:['wood','7b4c34'],iron:['iron','8297a6'],rope:['gold','edb560'],
 top:['metal','376a64'],loop:['metal','a3adac'],pavers:['brick','8c847c'],red:['cloth','cd4832']
},({box:b,ring:r,sprite})=>{
 sprite('top',['WW.......WW','WW.......WW','WW.......WW','WW.......WW','WW.......WW','.WW.....WW.',
  '.WW.....WW.','..WWW.WWW..','...WWWWW...'],{W:'rope.5'},2,3);
 b('paving',8,1,8,16,2,16,'pavers');
 for(const x of [3.5,12.5]){
  b('hitching_post',x,7.75,9.5,3.6,11.5,3.75,'bark');
  b('shoe',x,3.25,9.5,4.6,2.51,4.7,'iron');
  b('end_grain',x,14.06,9.5,3.2,1.2,3.25,'wood');
  for(const y of [9.35,10.28,11.21])b('lasso',x,y,9.5,4.04,.8,4.25,'rope');
 }
 b('rail',8,12.32,9,15.5,2.38,3.39,'wood');
 b('horse_sign',8,9.61,7.23,4.8,5.5,.77,'top:full');
 b('cloth_runner',8,2.11,5,4.9,.22,5.9,'red');
 r('lead_loop',12.5,9.54,6.93,1.53,.56,.6,'loop','z');
 b('tether',12.5,11.25,7.39,.89,.87,1.65,'iron');
 for(const z of [2.2,13.8])for(const x of [2,14])b('spike',x,2.22,z,.86,.46,.86,'iron');
},205,23);

add('five_domain_altar','五域祭壇：四方五色祭玉、白石重階，紫玉供盞托起祭品',{
 marble:['stone','dfd7bc'],step:['brick','b9adaa'],ink:['metal','42425d'],gold:['gold','e0ab4d'],
 south:['crystal',ember],west:['crystal','f5ea9e'],east:['crystal',jade],north:['crystal',water],centre:['crystal','ac62fa']
},({slab:s,box:b})=>{
 s('marble_dais',8,1.1,8,16,2.2,16,1.6,'step');
 s('gold_cornice',8,2.59,8,15,.78,15,2.3,'gold');
 s('second_step',8,4.33,8,11.8,2.72,11.8,1.8,'marble');
 s('third_step',8,7.14,8,7.95,2.95,7.95,1.5,'ink');
 s('crown',8,8.81,8,8,.38,8,1.45,'gold');
 for(const [x,z,colour] of [[0,-1,'north'],[0,1,'south'],[-1,0,'west'],[1,0,'east']]){
  b('votive_socket',8+x*4.99,5.82,8+z*4.99,1.92,.36,1.92,'gold');
  b('guardian_jade',8+x*4.99,5.98,8+z*4.99,1.61,.12,1.61,colour);
  b('procession',8+x*6.89,2.91,8+z*6.89,1.89,.18,1.89,colour);
  b('domain_seal',8+x*3.93,7.21,8+z*3.93,x?.21:1.9,2.2,z?.21:1.9,colour);
 }
 b('reliquary',8,10.6,8,2.7,3.2,2.7,'centre',45);
 b('offering_bowl',8,12.73,8,4,1.11,4,'gold');
 b('heart_jade',8,13.41,8,3.33,.71,3.33,'centre');
 for(const x of [6.45,9.55])for(const z of [6.45,9.55])b('petal',x,13.53,z,.87,.94,.87,'gold');
},212,33);

add('hub_barrier_anchor','結界錨樁：有爪地錨、盾紋晶壁與展開的結界翼',{
 rock:['stone','747087'],casing:['metal','39335f'],rim:['gold','d6aa54'],wing:['glass','7864cd'],
 field:['crystal','b997fd'],sigil:['metal','392768'],light:['glass','73eeff']
},({slab:s,box:b,sprite})=>{
 sprite('sigil',['.....++.....','..++++++++..','++...++...++','++...++...++','++++++++++++','++...++...++',
  '.++..++..++.','.++..++..++.','..++.++..+..','...++++++...','....++++....','.....++.....'],{'+':'light.5'},2,2);
 s('earth_anchor',8,1,8,10,2,10,2,'rock');
 for(const a of [-1,1]){
  b('ground_claw',8+3.4*a,1.06,8,1.56,1.85,6.17,'rim');
  b('armour',8+a*2.36,7.4,8,1.17,9.2,4,'casing');
  b('barrier_blade',8+a*2.95,13.42,8,1.29,2.59,4.28,'wing',-a*17,'z');
  b('blade_gilt',8+a*2.53,12.48,8,2.5,.94,5,'rim');
 }
 b('buried_pike',8,7.1,8,3.55,10.2,3.55,'wing');
 for(const z of [5.49,10.51]){
  b('shield_crest',8,9.39,z,5,4.85,.9,'sigil:full');
  b('shield_tip',8,6.82,z,2.91,2.91,.85,'casing',45,'z');
  b('keel',8,4.09,z,1.2,4.15,.71,'rim');
 }
 b('diadem',8,12.34,8,4,.68,4,'casing');
 b('beacon',8,13.74,8,2.6,2.35,2.6,'field',45);
},200,18);

add('spirit_forging_anvil','靈鍛砧：階縮砧角、凹腰鍛鐵與燒紅的坯料，爐心置於側面',{
 black:['iron','47445a'],steel:['metal','8d90a1'],heel:['metal','424456'],ember:['fire',ember],
 gold:['gold','d9893a'],gem:['crystal',ember],rock:['stone','786055']
},({box:b,slab:s})=>{
 s('foundation',8,1.02,8,14,2.04,12,1.62,'rock');
 b('cast_foot',8,2.49,8,11,.99,9,'black');
 b('neck',8,5.52,8,5,5.1,5.96,'heel');
 for(const a of [-1,1]){
  b('haunch',8+a*2.44,3.91,8,1.09,1.66,5.63,'black',a*32,'z');
  b('gusset',8+a*2.4,7.21,8,.94,1.58,5.52,'black',-a*29,'z');
  b('collar',8,5.58,8+a*2.93,2.89,2.89,.46,'gold',45,'z');
  b('coal_heart',8,5.58,8+a*3.18,2.05,2.05,.32,'gem',45,'z');
 }
 b('heel',9.14,9.2,8,9.69,2.42,8.22,'black');
 b('hardened_face',9.04,10.86,8,9.91,.91,9.43,'steel');
 b('step',14.98,10.01,8,2,1.85,5.96,'heel');
 for(const [x,w,d,h] of [[3.2,2.22,5.96,2],[1.49,1.24,3.54,1.52],[.44,.88,1.9,.9]])b('tapered_horn',x,10.97-h/2+x*.04,8,w,h,d,'steel');
 b('billet',8.72,11.64,8,7.63,.68,2.6,'ember:full',-13);
},198,22);

add('spirit_vein_stabilizer','靈脈調律器：指針儀表、調頻旋鈕和懸晶音叉',{
 wood:['wood','89432e'],case:['metal','275960'],brass:['gold','cc9853'],nickel:['metal','b8c9cd'],
 dark:['iron','454859'],dial:['dial','75b8a1'],gem:['crystal',jade],wire:['gold','bc6234']
},({box:b,slab:s})=>{
 b('casework',8,1.4,8,13.7,2.8,11.8,'wood');
 for(const x of [2.12,13.88])b('corner',x,1.46,8,1.14,2.91,12.16,'brass');
 b('resonance_coil',8,5.38,8,9.92,5.27,9.66,'case');
 for(const x of [4.34,11.66])for(let i=0;i<4;i++)b('winding',x,3.95+i,8,1.52,.53,10,'wire');
 b('instrument',8,5.5,3.12,4.98,4.98,.42,'dial:full');
 for(const x of [5,11])b('trim',x,1.61,1.93,1.31,1.31,1.61,'nickel',45,'z');
 s('soundboard',8,8.52,8,12,1.1,12,2.95,'brass');
 b('fork_bridge',8,9.52,8,6,1,2.1,'nickel');
 for(const x of [5.72,10.28]){
  b('tuning_fork',x,12.44,8,1.43,5.04,1.98,'nickel');
  b('slug',x,13.12,8,1.57,1.23,2.41,'dark');
 }
 b('resonator',8,12.42,8,2.07,2.07,1.92,'gem',45,'z');
},202,19);

add('spirit_guiding_array','導引陣：刻有九宮羅盤、螺旋引氣紋與指北針的陣盤',{
 slate:['stone','516177'],inscription:['metal','303454'],gold:['gold','eac463'],mint:['crystal',water],
 red:['metal','cc4230'],bone:['metal','fcf0c2']
},({box:b,slab:s,paint,ring:r})=>{
 paint('inscription',(x,y,c)=>{
  const a=x-15.5,d=y-15.5,l=Math.hypot(a,d),p=Math.atan2(d,a)+Math.PI;
  if(l>12&&l<15&&Math.cos(16*p)>.2)return c.gold[4];
  if(l<11&&(l-(p*1.1)+14)%7<1.4)return c.mint[4];
  if(l>11&&l<12)return c.gold[3];
 });
 s('octagonal_floor',8,.5,8,15.9,1,15.9,3.1,'slate');
 b('compass',8,1.19,8,9.9,.38,9.9,'inscription:full');
 r('compass_rim',8,1.35,8,4.64,.53,.61,'gold');
 for(const a of [-1,1]){
  b('needle',8+a*.77,1.51,8+a*1.85,.96,.41,3.88,a===1?'bone':'red',22.5);
  for(const v of [0,1])b('bearing',8+a*v*6.25,.946,8+a*(1-v)*6.25,1.9,.2,1.9,'mint',45);
 }
 b('central_pin',8,1.75,8,1.69,.5,1.69,'mint',45);
},190,51);

add('spirit_guiding_relay','導引中繼陣：十字接線座、成對線圈和四向接頭',{
 iron:['iron','647289'],ceramic:['metal','cedac8'],spool:['gold','eb833b'],node:['crystal',jade],trace:['glass','54face']
},({box:b})=>{
 b('north_bus',8,.46,8,4,.92,16,'iron');
 for(const x of [3,13])b('lateral_bus',x,.44,8,6,.88,4,'iron');
 b('junction',8,.8,8,9.6,.8,8.68,'iron');
 for(const a of [-1,1]){
  for(const v of [0,1]){
   const x=8+a*v*6.63,z=8+a*(1-v)*6.63;
   b('contact',x,.85,z,v?2.7:3.2,.3,v?3.2:2.7,'spool');
   b('terminal',x,.986,z,1.5,.12,1.5,'trace');
  }
  b('porcelain',8+3*a,1.46,8,2.22,.56,7.4,'ceramic');
  for(let i=0;i<5;i++)b('copper_wind',8+3*a,1.52,5.36+i*1.32,2.78,.92,.69,'spool');
 }
 b('bus_bar',8,1.23,8,1.23,.37,9.8,'trace');
 b('junction_jewel',8,1.69,8,2.56,.59,2.56,'node',45);
},205,52);

add('spirit_guiding_stake','引靈樁：木樁束銅、纏結朱繩、垂下符籤與頂端引靈晶',{
 wood:['wood','834327'],foot:['stone','6d6674'],gold:['gold','d99739'],knot:['cloth','bd272d'],crystal:['crystal',jade],
 sign:['metal','f9d573'],black:['metal','422338']
},({box:b,slab:s,sprite})=>{
 sprite('sign',['..XX.X..','XXXXXX..','...XX...','XXXXX.XX','..X.X.X.','.XX.XXX.','..XX....','..X.XX..','XX..X...','...XXX..','.XX..XXX'],{X:'knot.3'},4,2);
 s('ground_stone',8,1,8,8,2,8,2,'foot');
 b('timber',8,7.38,8,3.98,10.76,3.98,'wood');
 for(const y of [5.5,6.54,11.54,12.53])b('binding',8,y,8,5.38,.89,5.38,'gold');
 b('cord',8,7.39,8,4.2,.52,4.19,'knot');
 b('prayer_slip',8,8.84,5.79,1.94,4.22,.19,'sign:full');
 b('knot',8,10.54,5.57,.7,.7,.45,'knot',45,'z');
 b('socket',8,13.29,8,3.89,.75,3.91,'wood');
 b('waylight',8,14.73,8,2.36,2.44,2.36,'crystal',45);
},205,18);

add('psynergy_turret','靈能弩塔：反曲弓臂、繃弦、弩床與蓄能箭簇',{
 wood:['wood','af5e32'],steel:['metal','868fa2'],gold:['gold','e6ac51'],stone:['brick','818697'],
 string:['metal','fff2dc'],cell:['crystal',water],sight:['glass','52b3ce'],dark:['iron','393a51']
},({box:b,slab:s,ring:r})=>{
 s('battlement',8,1,8,12,2,12,2.15,'stone');
 s('turntable',8,3.54,8,7.9,3.13,7.9,1.74,'dark');
 r('azimuth',8,5.47,8,3.25,.92,.86,'gold');
 b('pivot',8,6.26,8,4.79,2.36,4.73,'wood');
 b('stock',8,8.16,8,3.23,1.66,14,'wood');
 for(const d of [-1,1]){
  b('limb',8+d*3.32,8.45,6.96,5.33,1.35,.96,'wood',-d*17);
  b('tip',8+d*6.28,8.56,8.36,2.1,.94,.98,'gold',-d*40);
  b('string',8+d*3.42,8.96,10.99,7.76,.19,.22,'string',d*30);
  b('rail',8+d*1.29,9.2,7.97,.47,.54,12.31,'steel');
  b('winder',8+d*2.14,10.4,9.44,.88,3.98,1.86,'gold');
 }
 b('arrow',8,9.82,6.9,.61,.61,11.9,'steel');
 b('muzzle',8,10,.69,1.24,1.24,1.38,'cell',45,'z');
 b('arrowhead',8,9.94,1.83,1.95,.76,.96,'cell');
 b('latch',8,9.74,13.18,2.36,1.87,1.34,'dark');
 b('sight',8,12.12,9.45,4.97,.65,2.26,'wood');
 b('lens',8,13.45,9.4,2.05,2.05,2,'sight',45,'z');
},220,32);

for(const broken of [false,true]){
 const id=(broken?'broken_':'')+'psynergy_teleport_array';
 const k=arrayMiniature(broken);
 blockDesigns[id]={family:'teleport_arrays',theme:broken?'void':'tempest',block:false,scope:'inventory_only',version:'1.1.209',
  concept:broken?'碎裂的傳送石盤與缺損的環路，沿用現場斷紋':'九塊方磚拼成的傳送陣圖，與場地陣紋共用圖稿',
  native:k.model(197,54),pixels:k.material()};
}
