import {device,ember,jade,water,radians} from './functional-art.mjs';

const signs=[-1,1];
const tiers=['low','middle','high','peak','heavenly'];
const nacelles=['9b6444','617986','386484','713f81','b08c56'];
const exhaust=[ember,water,jade,'be74ff','fff19b'];
function shipKit(id,casing,energy){
 const k=device(id,'block/warship_surface/'+id,{
  iron:['iron','65718a'],dark:['metal','293043'],steel:['metal','9aa8b2'],trim:['gold','e3ac50'],
  coat:['metal',casing],wood:['wood','a65932'],ribs:['vent','5f7084'],copper:['gold','c67738'],
  cell:['crystal',energy],beam:['glass',energy],dial:['dial',energy],wind:['ring',energy],
  silk:['cloth','c73438'],stripe:['metal','f3d69a'],nozzle:['ring','635d69'],fluid:['liquid',energy]
 });
 k.paint('nozzle',(x,y,c)=>{
  const l=Math.hypot(x-7.5,y-7.5);
  if(l<3.5)return c.dark[l<2?0:2];
  if(l<5)return c.cell[4];
 });
 return k;
}
export function vessel(id){
 const tier=tiers.indexOf(id.replace('spirit_warship_engine_',''));
 const colors={
  warship_dock_marker:['bf532b','ffdf64'],warship_dock_support:['925534',water],
  spirit_warship_core:['1b506b',water],spirit_warship_helm:['28606b',jade],
  warship_fuel_tank:['187d88',water],warship_fuel_rack:['644b41',jade],
  warship_shield_generator:['59488b','af92ff'],warship_shield_generator_part:['4d487e','ab8eff']
 };
 const [main,power]=tier<0?colors[id]:[nacelles[tier],exhaust[tier]];
 const k=shipKit(id,main,power);
 const {box:b,slab:s,ring:r,sprite}=k;
 switch(id){
  case 'warship_dock_marker':
   s('survey_pin',8,.88,8,10,1.75,10,1.9,'iron');
   for(const [x,z] of [[2.94,8],[13.06,8],[8,2.94],[8,13.06]])
    b('survey_tick',x,1,z,1.31,1.73,1.31,'stripe');
   b('pole',6,8.16,8,1.56,12.92,1.56,'coat');
   for(const y of [2.62,6.34,10.42,14.29])b('survey_mark',6,y,8,1.65,1.31,1.65,'stripe');
   b('lantern',6,15.14,8,1.95,1.71,1.95,'cell');
   b('check_flag',9.13,12.18,8,5,4.24,.58,'silk');
   b('flag_tip',12.65,12.17,7.66,2.22,2.89,.55,'silk',17);
   b('flag_tip',14.33,12.21,7.38,1.24,1.51,.58,'silk');
   for(const z of [7.66,8.34])b('emblem',9,12.18,z,1.76,1.76,.15,'stripe',45,'z');
   b('bolster',6,2.12,8,3,.74,3,'trim');
   break;
  case 'warship_dock_support':
   // Open truss: no invisible side occluders. Shoes and deck touch neighbouring blocks.
   b('deck',8,15.02,8,16,1.96,16,'iron',0,'y',{up:'ribs'});
   b('shoe',8,.97,8,16,1.94,16,'dark');
   for(const a of signs){
    const v=8+a*6.82;
    for(const t of signs){
     b('brace_x',8+t*3.26,8,v,1.23,13.38,t<0?1.62:1.7,'trim',-t*27,'z');
     b('brace_z',v,8,8+t*3.26,t<0?1.57:1.65,13.38,1.22,'trim',t*27,'x');
    }
    b('bolt',8,2.29,v,3.86,2.42,1.98,'steel');
    b('bolt',v,2.29,8,1.98,2.42,3.86,'steel');
    for(const t of signs)b('post',v,8,8+t*6.82,1.88,12.25,1.86,'iron');
   }
   b('hydraulic_jack',8,8,8,4.32,12.11,4.32,'steel');
   b('sleeve',8,5.2,8,5.36,6.68,5.36,'coat');
   break;
  case 'spirit_warship_core':
   // An exposed levitating heart suspended in a split orrery.
   s('reactor_bed',8,1.47,8,15.5,2.94,15.5,2.46,'coat');
   s('inlay',8,3.19,8,12.9,.64,12.9,2.68,'trim');
   b('suspension',8,3.69,8,7.98,.5,7.98,'wind');
   for(const a of signs){
    b('mount',8+6.09*a,6.11,8,1.78,8.22,3.89,'iron');
    b('bearing',8+6.16*a,9.45,8,2.53,3.04,3.52,'trim');
    b('hub',8+7.49*a,9.45,8,.76,1.79,2,'beam');
   }
   r('meridian',8,9.61,8,5.31,.76,1.1,'coat','z');
   r('equator',8,9.6,8,5.33,.73,.74,'trim');
   r('horizon',8,9.58,8,4.58,.56,.68,'steel','x');
   b('spirit_heart',8,9.57,8,5.42,5.42,4.15,'cell',45,'z');
   for(const a of signs){
    b('heart_facet',8,9.57,8+a*2.19,2.65,2.65,.61,'beam',45,'z');
    b('port',8,1.55,8+a*7.68,7.85,1.98,.42,'ribs');
   }
   break;
  case 'spirit_warship_helm':
   // Negative Z faces the helmsman. The horizontal state remains the placement authority.
   b('footboard',8,.87,8,14,1.74,12,'wood');
   for(const x of [2.1,13.9])b('edge',x,.94,8,1.03,1.86,12.48,'trim');
   b('binnacle',7,5.44,9.73,5.21,7.53,4.07,'coat');
   b('console',7,10.03,10.39,10.83,2.7,5.83,'dark',-12,'x');
   b('compass',7,11.49,10.44,5.02,.3,4.62,'dial',-12,'x');
   b('axle',7,8.68,6.41,2.66,2.67,5.63,'copper');
   r('helm_wheel',7,8.64,4.12,4.57,.89,1.08,'wood','z');
   for(let i=0;i<8;i++){
    const a=i*45,u=-Math.sin(radians(a)),v=Math.cos(radians(a));
    b('spoke',7+u*2.78,8.64+v*2.78,4.12,.61,3.85,.76,'trim',a,'z');
    b('grip',7+u*5.46,8.64+v*5.46,4.12,.88,1.78,1.28,'wood',a,'z');
   }
   b('boss',7,8.64,3.83,2.33,2.33,1.49,'trim',45,'z');
   b('hub',7,8.64,2.99,1.52,1.52,.41,'cell',45,'z');
   b('throttle_gate',13.96,4.35,8.45,2.68,5.33,5.5,'iron');
   b('lever',14,8.58,8.55,.78,4.61,.75,'steel',-25,'x');
   b('knob',14,10.36,7.71,1.9,1.28,1.38,'silk');
   break;
  case 'warship_fuel_tank':
   s('pressure_foot',8,1.12,8,14.77,2.23,14.77,2.55,'iron');
   s('vessel',8,7.52,8,12.69,10.76,12.69,2.63,'coat');
   for(const y of [2.72,12.13])s('hoop',8,y,8,13.76,1.21,13.76,2.95,'copper');
   for(const a of signs){
    b('fluid_window',8,7.37,8+a*6.38,6.41,8,.31,'fluid:full');
    b('port',8+a*6.54,7.43,8,1.87,5.89,5.94,'iron',0,'y',{east:'nozzle',west:'nozzle'});
    for(const t of signs)b('guard',8+3.65*t,7.33,8+a*6.54,.9,8.61,.81,'steel');
    for(let i=0;i<5;i++)b('gauge',9.9+(i%2?0:.4),4.5+i*1.43,8+6.59*a,i%2?2.31:1.5,.3,.35,'stripe');
   }
   s('shoulder',8,13.34,8,10.89,1.35,10.89,2.35,'steel');
   b('valve',8,14.69,8,2.46,1.64,2.46,'dark');
   r('shutoff',8,15.27,8,2.48,.65,.79,'silk');
   b('wheel_bar',8,15.21,8,4.89,.55,.44,'silk');
   break;
  case 'warship_fuel_rack':
   for(const x of [1.46,14.54])b('rack_post',x,7.75,8,1.91,15.5,11,'iron');
   for(const y of [.93,7.49,14.28])b('rail',8,y,8,12,1.58,11.94,'coat');
   for(const y of [4.16,10.84])for(const x of [4.24,8,11.76]){
    b('cartridge',x,y,8,3.18,4.6,10.63,'copper');
    for(const t of signs){
     b('guard',x,y,8+5.54*t,3.51,4.92,.9,'dark');
     b('fuel_rod',x,y,8+6.39*t,1.95,2.97,.91,'cell');
    }
   }
   for(const x of [1.4,14.6])for(const y of [1.6,13.9])b('bracket',x,y,8,2.28,1.43,12.51,'trim');
   break;
  case 'warship_shield_generator':
   s('aegis_base',8,1.43,8,15.6,2.86,15.6,2.94,'coat');
   s('lens',8,3.24,8,10.43,1.06,10.43,2.24,'wind');
   for(const t of signs)for(const a of signs){
    b('emitter',8+t*5.59,7.26,8+a*5.59,1.8,10.37,1.93,'iron',t*7,'z');
    b('cusp',8+t*5,12.64,8+a*5.59,2.23,2.71,2.54,'trim');
    b('arc',8+t*4.85,14.61,8+a*5.59,1.64,2.05,1.56,'beam');
   }
   r('shield_braid',8,7.88,8,5.39,.68,1.1,'trim');
   b('shield_field',8,10,8,6.71,6.71,4.91,'cell',45,'z');
   sprite('coat',['.....++.....','..++++++++..','++........++','++..++++..++','++...++...++','++...++...++',
    '++...++...++','.++......++.','..++....++..','...++..++...','....++++....','.....++.....'],{'+':'beam.6'},2,2);
   for(const t of signs)b('crest',8,10,8+t*2.53,5.87,5.88,.25,'coat:full');
   break;
  case 'warship_shield_generator_part':
   // A repeated cell occupies 26 blocks: only three through-rails, collars and a knot.
   b('field_x',8,8,8,16,.69,.69,'beam');
   b('field_y',8,8,8,.72,16,.72,'beam');
   b('field_z',8,8,8,.76,.76,16,'beam');
   b('intersection',8,8,8,3.28,3.28,3.28,'coat',45);
   for(const y of [6.46,9.54])b('conductor',8,y,8,3.85,.68,3.85,'trim',45);
   b('inset',8,8,8,2.56,2.12,4.12,'cell');
   break;
  default:engine(k,tier);
 }
 return k;
}

function engine(k,tier){
 const {box:b,slab:s,ring:r}=k;
 b('intake',8,8,1.76,10+Math.min(tier,3),10,3.5,'iron',0,'y',{north:'ribs'});
 b('turbine',8,8,6.5,11.81,10.41,6.5,'coat');
 for(const t of signs){
  b('binding',8+t*5.96,8,6,1.41,8.43,7.41,'dark');
  b('heat_exchanger',8+6.72*t,8,5.87,.56,5.52,5.91,'ribs');
 }
 for(let i=0;i<=tier;i++){
  b('tier_trace',8+(i-tier/2)*1.69,13.33,6.5,.89,.4,4.44,'beam');
 }
 // The mouth is always south in the north-facing model, opposite the inlet.
 const jet=(x,y,z,radius)=>{
  const w=radius*2;
  b('duct',x,y,(9.7+z)/2,w*1.8,w*1.8,z-9.7,'dark');
  b('throat',x,y,z,w*1.71,w*1.71,.43,'nozzle:full');
  r('nozzle',x,y,z+.72,w,.98,1.67,'steel','z');
  r('hot_lip',x,y,z+1.49,w*.82,.47,.96,'beam','z');
 };
 switch(tier){
  case 0:
   jet(8,8,13.63,2.28);
   for(const z of [4.19,8.31])b('copper_wrap',8,8,z,12.23,11.71,.88,'copper');
   break;
  case 1:
   for(const t of signs){
    jet(8+t*3.57,8,13.78,1.48);
    b('rudder',8+t*4.96,12.27,9.31,1.21,4.86,7.97,'coat');
   }
   break;
  case 2:
   jet(8,11.6,13.91,1.48);
   for(const t of signs){
    jet(8+t*3.66,5.47,13.15,1.56);
    b('aerofoil',8+t*6.65,8,9.67,1.12,12.84,4.37,'trim');
   }
   break;
  case 3:
   jet(8,8,13.92,2.69);
   for(const t of signs){
    b('inductor',8+t*6.48,8,9.5,1.22,11.65,3.01,'trim');
    for(const a of signs)b('claw',8+t*5.69,8+a*5.69,11.71,2.71,2.71,6.6,'coat',45,'z');
   }
   r('accelerator',8,8,12.56,6.5,.88,1.01,'trim','z');
   break;
  case 4:
   for(const t of signs)for(const a of signs)jet(8+t*3.81,8+a*3.81,13.94,1.53);
   b('hub',8,8,12.32,3.51,3.51,6.72,'trim',45,'z');
   b('jewel',8,8,15.74,2.41,2.41,.44,'cell',45,'z');
   for(const x of [1.3,14.7])b('winglet',x,8,9.8,1.28,15.87,4.9,'trim');
   break;
  default:throw Error(k.id);
 }
}

export function shipWeapon(type,c){
 const [coat,energy]={
  railgun:['24576c',water],pulse_cannon:['4e3883','bf88ff'],missile_launcher:['a03e2a',ember],point_defense:['6a817e',jade]
 }[type];
 const k=shipKit('warship_'+type,coat,energy),{box:b,slab:s,ring:r,bone}=k;
 const [_,h,end]=c.muzzle;
 bone('base');
 switch(type){
  case 'railgun':
   s('turntable',0,4,9,72,8,49,10,'dark');
   s('azimuth',0,10,9,64,4,42,8,'copper');
   b('pedestal',0,17,8,45,11,31,'iron');
   for(const t of signs){
    b('bridge',t*23,32,15,9,34,23,'coat');
    b('axle',t*28,41,16,3,13,13,'trim',45,'x');
    b('pivot',t*30,41,16,2,8,8,'wind');
   }
   bone('barrel');
   b('breech',0,h,15,35,26,36,'dark');
   b('accelerator_well',0,h-9,103,24,4,154,'iron');
   b('plasma_trace',0,h-6.7,106,5,1.2,146,'beam');
   for(const t of signs){
    b('accelerator_rail',t*12,h,106.83,8,16,153.66,'coat');
    b('guide',t*9,h+8,106.75,3,1.6,151.35,'trim');
    b('capacitor',t*12,h+9.5,19,12,8,40,'ribs');
    for(const z of [41,71,101,131,161]){
     b('coil',t*17,h,z,5.5,20,11,'dark');
     b('coil_tap',t*20,h,z,1.3,14,5,'beam');
     b('bridge',t*14,h+10,z,11,2.4,7,'trim');
    }
   }
   r('induction_mouth',0,h,end-2,11,2,4,'trim','z');
   break;
  case 'pulse_cannon':
   s('wide_mount',0,3.34,10,37,6.68,33,8,'coat');
   r('bearing',0,7,10,12,3,3,'trim');
   b('reactor',0,13,10,14,11,16,'iron');
   for(const t of signs){
    b('arched_fork',t*14,19,12,4,24,16,'steel',t*-10,'z');
    b('coupler',t*16,28,12,4,9,9,'cell');
   }
   bone('barrel');
   b('emitter',0,h,14,24,21,30,'coat');
   b('condenser',0,h,30,14,14,5,'wind');
   b('focus_gem',0,h,38,9,9,8,'cell',45,'z');
   for(const t of signs){
    b('resonator',t*11,h,44,4,6,39,'trim');
    b('prong',t*12,h,55,4,14,24,'coat');
    b('luminous_prism',t*12,h,67.5,3.9,9,3.9,'beam');
    b('scallop',0,h+t*11,39,8,5,26,'dark');
   }
   for(const [z,radius,material] of [[34,12,'copper'],[48,10,'beam'],[58,8,'trim'],[68.5,8.9,'beam']])
    r('pulse_lens',0,h,z,radius,1.82,3,material,'z');
   break;
  case 'missile_launcher':
   b('low_loader',0,4,10,42,8,31,'iron');
   b('lift',0,11,10,30,6,23,'dark');
   for(const t of signs){
    b('hydraulic',t*20,18,12,4,24,10,'steel');
    b('hinge',t*21,27,12,5,8,8,'trim');
   }
   bone('barrel');
   b('magazine',0,h,16,38,28,20,'coat');
   for(const t of signs)for(const a of signs){
    const x=t*11,y=h+a*8;
    b('reserve_pod',x,y,32,14,13,30,'iron');
    b('pod_armour',x,y+a*6.39,30,12,2,30,'coat');
    b('hatch',x,y,47.13,11.51,11.51,1.4,'nozzle');
    b('round',x,y,48.46,6,6,1.7,'stripe',45,'z');
    b('warhead',x,y,49.9,3.11,3.11,1.63,'silk',45,'z');
   }
   b('launch_tube',0,h,34,9.2,9.2,27,'dark');
   b('live_round',0,h,48,5,5,4,'cell',45,'z');
   r('launch_aperture',0,h,end-1,5,1.9,2,'trim','z');
   break;
  case 'point_defense':
   b('foot',0,3,10,33,6,25,'dark');
   s('powerpack',0,10,10,24,8,21,5,'coat');
   b('turret_yoke',0,17,12,29,8,16,'iron');
   for(const t of signs)b('elevation_drive',t*12,23,12,6,13,9,'copper');
   bone('barrel');
   b('receiver',0,h,14,19,15,23,'coat');
   for(const t of signs){
    b('feed',t*10,h-1,22,6,11,22,'dark');
    b('coolant',t*12,h,26,3,7,17,'ribs');
    b('rail',t*4,h,39,2,3,26,'steel');
   }
   b('cannon',0,h,38,6,6,34,'iron',0,'y',{south:'nozzle:full'});
   for(const z of [29,40,49,56.5])r('flash_hider',0,h,z,4,1.78,3,z===56.5?'trim':'dark','z');
   b('radar_mast',0,h+10,11,4,7,4,'steel');
   b('radar',0,h+15,11,18,7,3,'coat',-15,'x');
   b('search_array',0,h+15,12.47,15,5,1,'beam',-15,'x');
   b('rangefinder',0,h+7,23,8,6,7,'dark');
   b('lens',0,h+7,26.7,5,3,1,'cell');
   break;
  default:throw Error(type);
 }
 const large=type==='railgun';
 bone('energy_ring');
 r('levitation_band',...c.ring,large?22:type==='missile_launcher'?21:16,large?1.5:.89,1.5,'beam');
 bone('recoil');
 b('breech_slide',0,h,large?-6:1,large?25:13,large?20:11,large?20:13,'steel');
 b('breech_seal',0,h,large?-16:-5.5,large?14:8,large?14:8,1.2,'cell',45,'z');
 return k;
}
