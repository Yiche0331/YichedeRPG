import {device,ember,jade,water,root,emitPixels,indexed,shades,noise} from './functional-art.mjs';

const types={
 // body, rim, refractory stone, alchemical flame
 rough:['ad6241','91502b','62453e',ember],
 bronze:['529082','d89852','344742','49f8c6'],
 black_iron:['505565','b96234','282834','ff7333'],
 spirit:['def0d6','d1a15b','19616a',water],
 heavenly:['31558b','f8ce65','2c3157','ffe299'],
 chaos:['6d315f','b87845','36223f','f669db']
};
export const furnaces=Object.keys(types).map(t=>t+'_alchemy_furnace');
const signs=[-1,1];
export function alchemy(emit){
 for(const [style,[coat,edge,base,flame]] of Object.entries(types)){
  const id=style+'_alchemy_furnace';
  const k=device(id,'block/functional/'+id,{
   body:[style==='rough'?'stone':'metal',coat],rim:['gold',edge],foot:['metal',base],ink:['iron',base],
   fire:['fire',ember],stone:['crystal',flame],hot:['fire',flame],cloud:['metal',coat],
   ash:['vent',base],metal:['metal','b4b8b8'],glaze:['glass',coat],gilt:['gold','ffc860']
  });
  const {box:b,slab:s,ring:r,sprite}=k;
  // Cloud meander on the lid. The uninterrupted 10 x 7 waist accepts all damage decals.
  sprite('cloud',['...xxx..........','..x...x.....xxx.','.x..x..x...x...x','.x..xxx.x..x.x.x',
   '..x.....x..x.xx.','...xxxx.x..x....','.......x....xxxx'],{x:'rim.4'},0,4);
  for(const x of [3.5,12.5])for(const z of [3.5,12.5]){
   b('claw',x,.78,z,2.94,1.56,2.94,'foot');
   b('foot_ferrule',x,2.29,z,2.55,1.52,2.55,'rim');
  }
  s('firebox',8,2.84,8,10,1.7,10,1.99,'foot');
  s('cauldron',8,7.68,8,10,7.96,10,1.58,'body');
  s('underside',8,3.98,8,10.35,.87,10.35,1.75,'rim');
  b('coal_hatch',8,6.73,2.77,5.26,4.12,.71,'foot');
  b('flame',8,6.79,2.32,4.2,3.14,.29,style==='rough'?'fire':'hot');
  for(const x of [6.9,8,9.1])b('grate',x,5.75,2.1,.3,1.28,.26,'ink');
  s('lip',8,11.62,8,10.49,.87,10.49,1.71,'rim');
  switch(style){
   case 'rough':
    s('terracotta_lid',8,12.54,8,11.54,1.01,11.54,2.15,'body');
    s('clay_dome',8,13.4,8,8,.79,8,1.55,'body');
    b('handle',8,14.48,8,2.5,1.41,2.5,'foot');
    for(const a of signs)b('lugs',8+6.14*a,9.37,8,2.56,1.68,3.92,'rim');
    break;
   case 'bronze':
    s('patina_lid',8,12.57,8,12,1.07,12,2.7,'cloud');
    s('valance',8,13.38,8,9.43,.62,9.43,2,'rim');
    r('lid_ring',8,14.59,8,1.09,.52,1.13,'rim','z');
    for(const a of signs){
     b('bracket',8+5.79*a,9.74,8,1.99,1.26,1.35,'foot');
     r('swing_handle',8+6.81*a,8.94,8,1.61,.66,1.03,'rim','x');
    }
    break;
   case 'black_iron':
    b('cap',8,12.85,8,11.6,1.72,11.6,'ink',0,'y',{up:'ash'});
    b('smoke_vent',8,14.6,8,5.91,1.85,4.72,'foot',0,'y',{north:'ash',south:'ash',up:'hot'});
    for(const a of signs){
     b('ear',8+6.16*a,9.15,8,2.71,2.91,5.78,'foot');
     b('iron_plate',8+7.56*a,9.15,8,.78,3.69,3.68,'rim',45,'x');
     for(const t of signs)b('rivet',8+3.89*a,12.39,8+t*3.89,1.54,2.59,1.54,'metal');
    }
    break;
   case 'spirit':
    s('porcelain_lid',8,12.76,8,11.93,1.5,11.93,2.49,'cloud');
    s('lotus',8,13.72,8,7.9,.52,7.9,2.25,'rim');
    b('seed',8,14.39,8,2.17,2.17,2.17,'stone',45,'z');
    for(const a of signs){
     b('tusk',8+5.98*a,8.99,8,2.38,1.1,2.81,'foot');
     b('tusk_tip',8+6.95*a,9.74,8,1.02,2.41,2.7,'glaze',-a*24,'z');
     for(const t of signs)b('petal',8+1.86*a,14.34,8+t*1.86,1.53,2.07,1.82,'body',-a*17,'z');
    }
    break;
   case 'heavenly':
    s('roof',8,12.57,8,12,1.12,12,1.06,'cloud');
    s('golden_tile',8,13.42,8,9.47,.61,9.47,1.55,'gilt');
    b('spire',8,14.23,8,5.2,1.12,5.2,'body');
    b('pearl',8,15.32,8,1.98,1.24,1.98,'stone',45);
    for(const a of signs){
     for(const t of signs)b('eave',8+a*4.6,13.43,8+t*4.6,1.95,1.07,1.99,'rim');
     for(let i=0;i<3;i++)b('wing',8+a*(5.4+i*.98),8.11+i*.74,8,1.19,1.42,5.78-i*1.17,i===1?'body':'gilt');
    }
    break;
   case 'chaos':
    s('basalt',8,12.57,8,11.86,1.14,11.86,2.5,'foot');
    r('sink',8,13.36,8,3.86,.71,.94,'rim');
    b('void',8,13.36,8,5.27,.54,5.27,'ink',45);
    b('singularity',8,14.69,8,1.79,1.79,1.79,'stone',45,'z');
    for(const a of signs){
     b('horn',8+a*6.26,8.64,8,3.05,1.69,3.27,'rim',a*25,'z');
     b('thorn',8+a*7,9.8,8,1.21,2.51,2.21,'foot',a*12,'z');
     for(const z of [6.2,9.8])b('fang',8+a*2,14.57,z,1.26,2.45,1.59,'body',a*18,'z');
    }
    break;
  }
  b('front_rune',8,10.06,2.78,1.65,1.65,.39,'stone',45,'z');
  emit(root+'/models/block/'+id+'.json',k.model(207,22));
  emitPixels(emit,k.location,k.material());
  effects(emit,id+'_reworked',flame,edge);
 }
 cracks(emit);
}

export function effects(emit,name,light=jade,rim='ffcb6c'){
 const a=shades(light),b=shades(rim);
 const rows=Array.from({length:32},(_,y)=>Array.from({length:32},(_,x)=>{
  const t=(x+y)%7,hot=x>=10&&x<=24&&y>=10&&y<16;
  return 'ff'+(hot||y>18||x>21?a:b)[hot?Math.max(2,6-Math.floor((y-10)*.74)):t===0?6:t<3?5:3+noise(x,y)%2];
 }));
 emitPixels(emit,'block/'+name,indexed(rows));
}
function cracks(emit){
 const lines=[[[6,0],[6,6],[10,10],[9,14],[14,17]],[[10,10],[15,9],[18,6],[21,6],[26,0]],
  [[14,17],[11,20],[11,24],[5,30]],[[20,6],[20,11],[26,15],[31,13]],
  [[14,17],[21,18],[24,22],[22,28],[24,31]],[[11,24],[5,21],[0,23]],[[24,22],[28,20],[31,23]]];
 for(let i=1;i<=3;i++){
  const id='alchemy_furnace_crack'+i;
  const pixels=Array.from({length:32},()=>Array(32).fill('00000000'));
  for(const path of lines.slice(0,[0,1,4,7][i]))for(let j=1;j<path.length;j++){
   const [x,y]=path[j-1],[a,b]=path[j],n=Math.max(Math.abs(a-x),Math.abs(b-y));
   for(let l=0;l<=n;l++){
    const u=Math.round(x+(a-x)*l/n),v=Math.round(y+(b-y)*l/n);
    if(u<31)pixels[v][u+1]=i===3?'ffff9b45':'ffbb8565';
    pixels[v][u]='ff150f1d';
    if(u&&i===3)pixels[v][u-1]='ff331721';
   }
  }
  emitPixels(emit,'block/functional/'+id,indexed(pixels));
  const textures={particle:'yichederrpg:block/functional/'+id};
  const elements=['north','south','west','east'].map((f,n)=>{
   const q=n%2?13.025:2.975;
   return {from:n<2?[4.65,4.45,q]:[q,4.45,4.65],to:n<2?[11.35,11.13,q]:[q,11.13,11.35],
    shade:false,faces:{[f]:{texture:'#particle',uv:[0,0,16,16]}}};
  });
  emit(root+'/models/block/'+id+'.json',{ambientocclusion:false,render_type:'minecraft:cutout',textures,elements});
 }
}
