import {device,ember,water,jade} from './functional-art.mjs';

// Each machine is both a native inventory mesh and the source of its three-bone Gecko rig.
export function workshop(id){
 const k=device(id,'block/functional/'+id,{
  iron:['iron','5e7384'],steel:['metal','a0b3bd'],bronze:['gold','dd8842'],brass:['gold','eebe62'],
  wood:['wood','a76036'],dark:['metal','303441'],stone:['stone','939396'],fire:['fire',ember],
  gem:['crystal',id==='herb_essence_extractor'?jade:id==='psynergy_compressor'?ember:water],
  glass:['glass',water],flow:['liquid',water],leaf:['metal','6cbb45'],vent:['vent','70665d'],
  dial:['dial','b05132'],paint:['iron',id==='psynergy_compressor'?'bd542a':'277b79'],brew:['liquid',jade]
 },64,'layer0');
 const {bone,box:b,slab:s,ring:r}=k;
 const sides=[-1,1];bone('body');
 switch(id){
  case 'spirit_stone_grinding_table':{
   // Hardwood trestle, two granite millstones, outboard handle, floured wooden chute.
   for(const x of [3,13]){
    b('oak_runner',x,1,8.8,2,2,13.6,'wood');
    for(const z of [4,13])b('foot_binding',x,1.08,z,2.2,2.04,.8,'bronze');
   }
   b('mill_bench',8,2.75,9,15,1.5,13,'wood');
   b('front_sill',8,2.6,2.4,15.18,.62,.55,'bronze');
   s('bedstone',8,4.65,9,13,2.3,13,2.65,'stone');
   s('binder',8,5.85,9,12.5,.26,12.5,2.5,'dark');
   b('meal_tray',8,2.23,1.3,5,.45,2.6,'wood');
   for(const x of [5.8,10.2])b('chute_rail',x,3,1.48,.68,1.25,2.93,'wood');
   b('chute',8,3.55,1.84,3.88,.42,2.97,'iron',-25,'x');
   b('flour',8,3.88,1.86,2.6,.35,2.65,'flow',-25,'x');
   bone('motion');
   s('runner_stone',8,7.52,9,12,3,12,2.45,'stone');
   s('iron_tyres',8,7.4,9,12.16,.8,12.16,2.5,'iron');
   r('milling_groove',8,9.07,9,4.8,.5,.12,'dark');
   for(let i=0;i<8;i++){
    const a=i*Math.PI/4;
    b('dressing',8+Math.sin(a)*3.5,9.12,9+Math.cos(a)*3.5,.45,.17,2,'steel',45*i);
   }
   b('spindle',8,10.16,9,3.6,2.3,3.6,'bronze');
   b('crank',10.45,11.85,9,6.95,1.1,1.55,'wood');
   b('handle',13.1,13.87,9,1.35,3,1.35,'wood');
   b('grip',13.1,14.3,9,1.56,1.8,1.56,'bronze');
   bone('power');b('azurite',8,13.36,9,2.2,2.2,2.2,'gem',45,'z');break;
  }
  case 'herb_essence_extractor':{
   // A copper still full of leaves, with a separate receiving flask and descending plunger.
   b('worktop',8,1,8,15,2,11,'wood');
   for(const x of [2,14])b('binding',x,1.12,8,.86,1.95,11.26,'bronze');
   s('firepot',5,3.28,8,8.6,2.55,8.6,1.7,'dark');
   b('embers',5,3.22,3.55,3.9,1.5,.32,'fire');
   s('still',5,6.72,8,8,4.38,8,1.65,'bronze');
   s('crimp',5,9.1,8,8.85,.7,8.85,1.82,'brass');
   b('mash',5,9.5,8,5.7,.35,5.7,'brew');
   for(const sign of sides){
    b('veined_leaf',5+sign*2.59,10.78,7,1.05,4,1.9,'leaf',-sign*37,'z');
    b('curled_leaf',5+sign*2.38,10.15,9,1.18,2.85,1.66,'paint',-sign*30,'z');
   }
   b('riser',9.9,9.85,10.75,1,7.9,1,'bronze');
   b('swan_neck',11.34,14.3,10.75,3.9,1,1,'bronze');
   b('condenser',12.8,14.3,8.95,1,1,2.6,'bronze');
   b('nozzle',12.8,13.43,7.25,1.2,2.75,1.3,'brass');
   b('drop',12.8,11.53,7.25,.5,1.05,.5,'brew');
   b('flask_foot',12.8,2.45,7.25,4.9,.9,4.9,'brass');
   b('phial',12.8,5.1,7.25,4.5,4.45,4.5,'brew');
   b('glass_lip',12.8,7.62,7.25,4.25,.65,4.25,'glass');
   b('mouth',12.8,8.86,7.25,2,1.85,2,'glass');
   b('collar',12.8,9.92,7.25,2.5,.6,2.5,'brass');
   b('stud',5,7,3.85,2.9,2.9,.6,'dark',45,'z');
   bone('power');b('emerald',5,7,3.38,2.2,2.2,.64,'gem',45,'z');
   bone('motion');b('pestle',5,12.46,8,1.78,5.55,1.78,'wood');
   b('stopper',5,15.12,8,3.25,1.45,3.25,'brass');
   break;
  }
  case 'spirit_energy_furnace':{
   s('ash_pit',8,1.3,8,15,2.6,14,1.75,'dark');
   b('ash_grate',8,1.4,.92,6,1.72,.55,'vent');
   b('kiln',8,6.73,9,13.6,8.3,11,'paint');
   for(const x of [2.2,13.8]){
    b('firebrick',x,6.7,2.72,2.6,8.5,2.85,'iron');
    b('binding',x,8.9,2.52,2.95,1.1,3.1,'bronze');
    b('flue',x,12,12.7,2.45,4.6,3.65,'dark');
    b('smokestack',x,14.72,12.7,3.18,1.15,4.29,'bronze');
    b('chimney_top',x,15.32,12.7,1.85,.12,2.9,'vent');
   }
   b('forge',8,6.3,3.15,8.96,7.46,.85,'fire');
   b('arched_lintel',8,10.89,3.4,10,1.45,3.6,'bronze');
   for(const d of sides)b('arch',8+d*3.8,9.33,2.05,2.82,1.28,1.4,'bronze',-45*d,'z');
   b('grate',8,3.05,1.9,9.4,.9,2.7,'iron');
   for(let i=0;i<5;i++)b('bars',4.5+i*1.75,4.8,1.23,.5,2.9,.55,'steel');
   s('vault',8,11.17,9,10,1.65,10,2,'iron');
   bone('motion');r('induction',8,13.2,9,3.55,.86,1.14,'brass');
   bone('power');b('furnace_heart',8,13.8,9,2.5,2.5,2.5,'gem',45,'z');
   break;
  }
  case 'psynergy_compressor':{
   b('die_bed',8,1.7,8,15,3.4,12,'iron');
   b('hot_die',8,3.83,8,7.75,.96,7.25,'fire');
   for(const x of [2.15,13.85]){
    b('frame',x,8.95,9.25,2.85,11.3,7.2,'paint');
    b('rail',x,8.4,4.35,1.45,10.31,1.5,'steel');
    for(const y of [4,12])b('guide',x,y,4.86,2.39,1.3,3.18,'dark');
    for(const y of [6,7.3,8.6,9.9])b('windings',x,y,4.35,1.92,.6,1.95,'bronze');
   }
   b('yoke',8,13.87,8,15,3.26,12.25,'paint');
   b('pressure_dial',8,13.8,1.79,3,3,.37,'dial');
   for(const x of [3,13])b('cooler',x,15.69,8,3.1,.55,7.35,'vent');
   b('piston_collar',8,11.85,8,6,1.5,6,'dark');
   for(const s of [-1,1])for(const x of [1.8,3.8,5.8])b('caution',8+s*x,1.69,1.88,.9,2.8,.36,'brass',s*24,'z');
   bone('motion');b('ram',8,10.02,8,3.7,4.63,3.7,'steel');
   b('hot_press',8,7.61,8,8.25,1.62,7.4,'iron');
   b('platen',8,6.59,8,7.5,.5,7,'bronze');
   bone('power');b('compressed_shard',8,4.96,8,1.22,1.22,1.9,'gem',45,'z');
   break;
  }
  case 'spirit_stone_liquefier':{
   b('reservoir',8,1.5,8,15,3,12,'paint');
   b('manifold',8,1.55,1.82,11,1.36,.47,'bronze');
   for(const x of [4,8,12])b('level',x,1.55,1.44,2.5,.8,.34,'glass');
   s('copper_boiler',6.2,5.22,9,9,4.55,9,1.65,'bronze');
   b('viewing_slot',6.2,5.35,4.29,4,2.6,.55,'fire');
   s('vat',6.2,9.17,9,8.7,3.45,8.7,1.75,'iron');
   s('pool',6.2,11.04,9,8,.36,8,1.7,'flow');
   r('lip',6.2,11.39,9,4.19,.74,.96,'brass');
   b('spout',10.92,10.52,7.5,4.2,.93,1.32,'bronze');
   b('stream',13,9.46,7.5,.76,1.6,.77,'flow');
   b('receiver',13,6,7.5,3.85,6,3.85,'glass');
   for(const y of [3.48,8.66])b('band',13,y,7.5,4.22,.85,4.22,'brass');
   b('cooling_rack',13,5.4,12,3.5,4.85,3.9,'vent');
   bone('motion');r('flux_loop',6.2,13,9,2.88,.6,.63,'steel');
   for(const x of [3.32,9.08])b('coupler',x,13,9,.95,1.49,1,'brass');
   bone('power');b('melting_crystal',6.2,13.32,9,2.75,2.75,2.75,'gem',45,'z');
   b('drip',6.2,11.75,9,.62,1.46,.62,'flow');break;
  }
  case 'spirit_ore_washer':{
   for(const x of [2.45,13.55]){
    b('stand',x,2.75,8,2.2,5.5,12,'wood');
    b('basin_side',x,5.8,8,2.65,3.6,13.8,'paint');
    for(const z of [3,12])b('strap',x,5.9,z,3.04,3.86,1,'bronze');
   }
   b('tank',8,3.22,8,10,3.7,11.78,'dark');
   b('water',8,5.37,8,9,.72,11.1,'flow');
   b('sluice',8,4.75,1.64,8,.72,3.12,'steel',-21,'x');
   b('runoff',8,5.16,1.73,5,.39,3.05,'flow',-21,'x');
   b('filter',8,8.4,13.72,11.19,8.53,2.54,'iron');
   for(const x of [3.5,12.5])b('feed',x,11.38,13.7,2,5.45,2.9,'bronze');
   b('header',8,13.8,12.18,12.8,2.6,4.4,'paint');
   b('outlet',8,12.37,10.58,7,1,2,'brass');
   b('cascade',8,9.36,10.31,6,5.18,.8,'flow');
   b('socket',8,13.8,9.96,2.75,2.75,.6,'dark');
   bone('power');b('power_crystal',8,13.8,9.55,1.72,1.72,.67,'gem',45,'z');
   bone('motion');
   for(let i=0;i<7;i++)b('screen',8,6.18+i*.14,3+i*1.19,9.55,.57,.86,'steel');
   for(const x of [4,12])b('sifter_edge',x,7.04,6.55,.51,1.16,8.7,'wood',-7,'x');
   for(const [x,y,z,m] of [[6,7.33,5,'brass'],[8.4,7.44,6.82,'stone'],[9.6,7.11,3.45,'gem'],[5.6,7.71,8,'stone']])
    b('ore',x,y,z,1.76,1.4,1.6,m,x*2);
   break;
  }
  default:throw Error(id);
 }
 return k;
}
