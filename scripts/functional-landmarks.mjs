import {device,root,emitPixels,water,jade,noise,indexed,dirs} from './functional-art.mjs';

function fixture(emit,id,materials,design){
 const k=device(id,'block/functional/'+id,materials);
 design(k);
 emitPixels(emit,k.location,k.material());
 emit(root+'/models/block/'+id+'.json',k.model());
}
export const veins=['low','mid','high','peak','heavenly'];
export function landmarks(emit){
 for(const [tier,key] of veins.entries()){
  const gem=[jade,water,'c267f2','ffbb42','ff494c'][tier];
  fixture(emit,'spirit_vein_node_'+key,{
   basalt:['stone','686373'],quartz:['metal','9594ac'],crystal:['crystal',gem],facet:['glass',gem],rock:['stone','383b50']
  },({box:b,slab:s})=>{
   s('bedrock',8,1.36,8,16,2.72,16,2.24,'rock');
   s('host',8,3.22,8,14,1.56,14,2.86,'basalt');
   s('geode',8,5.22,8,11.78,2.56,11.78,2.44,'rock');
   s('inclusion',8,6.57,8,8.9,.83,8.9,2.01,'quartz');
   const width=3.45+tier*.46,top=13+tier*.72;
   b('spire',8,6.9+(top-8.95)/2,8,width,top-8.95,width,'facet',45);
   b('crown',8,top-1.54,8,width*.76,1.16,width*.76,'crystal',45);
   b('point',8,top-.51,8,width*.44,1.12,width*.44,'facet',45);
   // Smaller shoulders grow into a crystal cluster, rather than a stack of wider cubes.
   for(const side of [-1,1]){
    b('splinter',8+side*2.73,8.21+tier*.36,8+side*1.8,1.27,3.74+tier*.45,1.37,'crystal',-side*11,'z');
   }
   for(let i=0;i<4;i++){
    const x=[0,1,0,-1][i],z=[-1,0,1,0][i],h=(i+tier)%3+2.34+tier*.37;
    b('vein',8+x*5.21,4.35,8+z*5.21,x?4.11:1,.78,z?4.11:1,'facet');
    b('shard',8+x*6.1,5.8+h/2,8+z*6.1,2.28,h,2.26,'crystal',x?-x*11:z*11,x?'z':'x');
    b('outcrop',8+x*5.96,4.79,8+z*5.96,3.81,2.06,3.83,'basalt');
   }
   for(let i=0;i<=tier;i++)b('growth_band',8,7.35+i*1.04,8,width+.16,.36,width+.16,'crystal',45);
  });
 }
 fixture(emit,'dungeon_event_core',{
  slate:['brick','53485e'],clasp:['gold','d79852'],iron:['metal','32273d'],rune:['metal','a44836'],
  prism:['crystal','ff7845'],seal:['cloth','8b2f33'],fire:['fire','ffb661']
 },({box:b,slab:s,sprite})=>{
  // Temple doorway on the seal, readable from both sides of an exit.
  sprite('seal',['XXXXXXXXXXXX','X..........X','X.XXXXXXXX.X','..XX....XX..','..XX....XX..',
   '..XX..X.XX..','..XX.XX.XX..','..XX....XX..','..XX....XX..','..XX....XX..','.XXX.XX.XXX.','XXXXXXXXXXXX'],{X:'clasp.5'},2,2);
  s('basalt_seal',8,1.34,8,15.94,2.68,15.94,2.54,'slate');
  b('doorstep',8,3.23,8,11,1.18,9.48,'clasp');
  for(const x of [3,13]){
   b('guardian',x,8.52,8,2.32,10.92,5.29,'iron');
   for(const z of [5.27,10.73])b('old_runes',x,8.61,z,1.08,6.61,.46,'fire');
   for(const y of [4.5,12.42])b('band',x,y,8,3.03,1.21,6.03,'clasp');
  }
  b('seal_stone',8,8.75,8,5.21,5.21,3.12,'prism',45,'z');
  for(const z of [6.31,9.69])b('gate',8,8.75,z,3.98,4.38,.41,'seal');
  b('lintel',8,14.01,8,15.51,1.94,7.39,'slate');
  b('crest',8,15.39,8,7.36,.98,5.19,'rune');
 });
 fixture(emit,'hub_raid_core',{
  marble:['stone','9487aa'],crown:['gold','efbf68'],dusk:['metal','302656'],rune:['glass','b183fa'],gate:['ring',water]
 },({box:b,slab:s,ring:r})=>{
  s('guild_plinth',8,1.28,8,13.29,2.56,13.29,2.97,'marble');
  s('violet_steps',8,3.06,8,10.6,1.09,10.6,2.22,'dusk');
  r('focus',8,3.96,8,4.59,.66,.74,'crown');
  b('well',8,3.79,8,6.88,.46,6.88,'gate');
  for(const x of [4.13,11.87])for(const z of [4.13,11.87]){
   b('star',x,3.6,z,1.89,2.3,1.89,'crown',45);
   b('channel',x,5,z,1.31,.89,1.31,'rune',45);
  }
  // The tall crystal, two halos and rune base remain the original animated renderer.
 });
 fixture(emit,'spirit_pool_core',{
  white:['stone','acb9c8'],jade:['glass',jade],flow:['liquid',water],gold:['gold','f2bf69'],slate:['metal','2d4a65']
 },({box:b,slab:s,ring:r})=>{
  b('bath',8,1,8,16,2,16,'white');
  s('lotus',8,2.56,8,9.86,1.14,9.86,2,'slate');
  r('inlet',8,3.35,8,3.94,.67,1.15,'gold');
  b('spring',8,3.35,8,5.39,.53,5.39,'flow',45);
  for(const a of [-1,1])for(const d of [-1,1]){
   b('rill',8+5.43*a,2.011,8+5.43*d,1.64,.12,5.56,'jade',45*d*a);
   b('bud',8+2*a,3.72,8+2*d,1.46,.46,1.49,'jade',45);
  }
 });
 fixture(emit,'spirit_pool_frame',{
  block:['brick','6e8692'],cap:['stone','b8c9bf'],trim:['metal','368073'],edging:['gold','d1a353'],wave:['glass',water]
 },({box:b,paint})=>{
  paint('cap',(x,y,c)=>{
   const l=Math.min(x,15-x,y,15-y);
   if(l===0)return c.block[1];
   if(l===2)return c.trim[3];
   if(l===3&&x%5===2)return c.edging[3];
  });
  paint('trim',(x,y,c)=>{
   if(y===0||y===15)return c.edging[3];
   if(Math.abs(8+Math.floor(3.1*Math.sin(x*Math.PI/4))-y)<2)return c.wave[4];
  });
  const base=b('masonry',8,5.5,8,16,11,16,'block',0,'y',{up:false});
  const trim=b('wave_frieze',8,12.5,8,16,3,16,'trim:full',0,'y',{up:false,down:false});
  const cap=b('capstone',8,15,8,16,2,16,'cap',0,'y',{down:false});
  for(const layer of [base,trim,cap])for(const [d,face] of Object.entries(layer.faces))face.cullface=d;
 });
 const path='block/functional/spirit_pool_liquid';
 const rows=Array.from({length:32},(_,z)=>Array.from({length:32},(_,x)=>{
  const shift=Math.round(1.6*Math.sin(x*Math.PI/8)+1.2*Math.cos((z-x)*Math.PI/8));
  const wave=(z+shift+32)%8,spot=noise(x,z);
  if(wave===0&&noise(x>>2,z>>2)>36)return 'bd'+water[5];
  if(spot>98)return 'df'+water[6];
  return (wave<3?'a5':'91')+water[wave<2?4:wave>5?2:3];
 }));
 emitPixels(emit,path,indexed(rows));
 for(let level=0;level<8;level++){
  const h=2+2*level;
  const faces=Object.fromEntries(dirs.map(d=>[d,{texture:'#pool',uv:['up','down'].includes(d)?[0,0,16,16]:[0,16-h,16,16],
   ...(d==='up'&&level<7?{}:{cullface:d})}]));
  emit(root+'/models/block/spirit_pool_liquid_level'+level+'.json',{
   ambientocclusion:false,render_type:'minecraft:translucent',textures:{pool:'yichederrpg:'+path,particle:'#pool'},
   elements:[{from:[0,0,0],to:[16,h,16],shade:false,faces}]
  });
 }
}
