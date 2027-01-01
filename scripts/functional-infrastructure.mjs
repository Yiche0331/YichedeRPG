import {device,root,emitPixels,water,jade,shades,noise,indexed,mix,dirs} from './functional-art.mjs';
import {effects} from './functional-alchemy.mjs';

const signs=[-1,1];
const save=(emit,id,m)=>emit(root+'/models/block/'+id+'.json',m);
const variants=(emit,id,variants)=>emit(root+'/blockstates/'+id+'.json',{variants});
const facility=(id,mats)=>device(id,'block/functional/'+id,mats);

function farmland(emit){
 const states={},id='spirit_farmland';
 // Raised rows remain below y=15; plants and the original collision height remain unchanged.
 for(let level=0;level<=7;level++){
  const name=id+(level?'_'+level:'');
  states['moisture='+level]={model:'yichederrpg:block/'+name};
  const soil=shades(mix('aa6034','623b38',level/7));
  const pixels=Array.from({length:32},(_,v)=>Array.from({length:32},(_,u)=>{
   const x=u%16,z=v%16,n=noise(x,z),d=x%4;
   if(u<16&&v<16){
    if(d===0&&noise(Math.floor(x/4),Math.floor(z/2))<level*13)return 'ff'+water[n<53?2:3];
    if(d===2&&n>94)return 'ff'+jade[level>3?5:3];
    return 'ff'+soil[d===0?0:d===1?3+(n<50?1:0):d===2?2+(n<62?1:0):n<34?1:2];
   }
   if(u>=16&&v<16&&z<3)return 'ff'+soil[(x%4===0?1:3)-(z===2?1:0)];
   if(v<16&&z>2&&z<11&&((x+Math.round(Math.sin(z*1.12))+16)%8===1&&n>35||n>96))return 'ff'+jade[n%3+1];
   return 'ff'+soil[noise(x>>1,z>>1,2)%3+1+(n>90?1:0)];
  }));
  emitPixels(emit,'block/functional/'+name,indexed(pixels));
  const textures={surface:'yichederrpg:block/functional/'+name,particle:'#surface'};
  const elements=[];
  const faces={};
  for(const d of dirs)faces[d]={texture:'#surface',uv:d==='up'?[0,0,8,8]:d==='down'?[0,8,8,16]:[8,0,16,7.25],
   ...(d==='up'?{}:{cullface:d})};
  elements.push({from:[0,0,0],to:[16,14.5,16],faces});
  // Only the exposed half-pixel of the ridges needs geometry below their tops.
  for(let x=1;x<16;x+=4){
   const rim={up:{texture:'#surface',uv:[x/2,0,(x+3)/2,8]}};
   for(const d of ['east','west','north','south']){
    const end=d==='north'||d==='south';
    rim[d]={texture:'#surface',uv:end?[8+x/2,0,8+(x+3)/2,.5]:[8,.5,16,1],
     ...(end||d==='east'&&x===13?{cullface:d}:{})};
   }
   elements.push({from:[x,14.5,0],to:[x+3,15,16],faces:rim});
  }
  save(emit,name,{parent:'minecraft:block/block',textures,elements});
 }
 variants(emit,id,states);
}
function irrigation(emit){
 const k=facility('spirit_farmland_infuser',{
  body:['metal','336359'],oak:['wood','a76a3e'],copper:['gold','e8844d'],glass:['glass',jade],
  flow:['liquid',water],jade:['crystal',jade],iron:['iron','666572'],tip:['ring','79979c']
 });
 const {box:b,slab:s}=k;
 b('terrace',8,1.45,8,14,2.9,14,'oak');
 s('drum',8,5.02,8,11.36,4.34,11.36,2.51,'body');
 for(const y of [3.32,7.48])s('hoop',8,y,8,11.94,.98,11.94,2.58,'copper');
 for(const d of signs){
  b('cistern',8,5.43,8+d*5.72,4.77,3.07,.32,'flow:full');
  b('irrigation',8+d*5.79,5.51,8,.36,2.94,3,'tip');
 }
 b('riser',8,9.64,8,3.14,3.38,3.14,'glass');
 for(const a of signs){
  b('sprinkler',8+2.46*a,11.23,8,3.02,1.44,1.22,'copper',0,'y',{east:'tip',west:'tip'});
  b('sprinkler',8,11.23,8+2.46*a,1.22,1.45,3.02,'copper',0,'y',{north:'tip',south:'tip'});
 }
 b('collar',8,11.98,8,3.94,.91,3.94,'iron');
 b('dew',8,13.55,8,1.99,1.99,1.99,'jade',45,'z');
 emitPixels(emit,k.location,k.material());save(emit,k.id,k.model());
}

function pump(emit){
 const states={},id='spirit_fluid_pump';
 for(const active of [false,true]){
  const k=facility(id,{
   enamel:['metal','49659a'],black:['iron','39394f'],brass:['gold','edab5b'],steel:['metal','87a5af'],
   rotor:['ring',water],fan:['vent','676c80'],dial:['dial','99aaa1'],lit:['crystal',water],off:['glass','495874'],
   in:['metal','235560'],arrow:['metal','ffeb96']
  });
  k.sprite('in',['...XX...','...XX...','...XX...','...XX...','X..XX..X','XXXXXXXX','.XXXXXX.','..XXXX..','...XX...'],{X:'arrow.5'},4,3);
  const {box:b,slab:s,ring:r}=k;
  b('inlet_foot',8,1.01,8,13.57,2.02,12.84,'black',0,'y',{down:'rotor'});
  for(const x of [2.36,13.64])b('anchor',x,1.14,8,2.37,2.27,15.34,'steel');
  s('impeller',8,7.06,8.61,12.64,10.25,10.65,1.86,'enamel');
  b('scroll',8,7.91,3.11,8.87,8.93,.88,'black',0,'y',{north:'rotor'});
  r('flange',8,8,2.43,3.91,.84,1.2,'brass','z');
  b('intake',8,8,1.45,5.46,5.46,2.89,'steel',0,'y',{north:'in'});
  b('pressure',8,8,14.24,5.4,5.4,2.52,'dial');
  for(const x of [1.26,14.74]){
   b('output',x,8,8,2.49,6.07,6.07,'brass',0,'y',{east:'rotor',west:'rotor'});
   b('pipe_light',x,8,8,1.78,6.41,6.41,active?'lit':'off');
  }
  b('housing',8,12.66,8,8.96,1.07,8.96,'fan');
  r('windings',8,13.61,8,3.86,.92,1.19,'brass');
  b('shaft',8,14.47,8,3.91,2.83,3.91,active?'lit':'off');
  const name=id+(active?'_active':'');
  if(!active)emitPixels(emit,k.location,k.material());
  save(emit,name,k.model(217,24));
  for(const [i,d] of ['north','east','south','west'].entries())
   states['facing='+d+',lit='+active]={model:'yichederrpg:block/'+name,...(i?{y:i*90}:{})};
 }
 variants(emit,id,states);
}

function pipe(emit){
 const id='spirit_fluid_pipe';
 const k=facility(id,{rim:['gold','cb8139'],rail:['metal','63899c'],glass:['glass',water]});
 const {box:b,elements}=k;
 const parts={};
 const xyz=(axis,a,l,m)=>axis===0?[a,l,m]:axis===1?[l,a,m]:[l,m,a];
 const ends=[['west','east'],['down','up'],['north','south']];
 // A rail terminates inside an adjacent bar at both ends. Keep its four visible sides.
 const openBar=(axis,...args)=>b(...args,0,'y',Object.fromEntries(ends[axis].map(f=>[f,false])));
 // Keep the full 6.25..9.75 channel empty. The BER already draws the fluid, including branches.
 for(let axis=0;axis<3;axis++)for(const a of signs)for(const t of signs){
  const center=xyz(axis,8,8+a*2.54,8+t*2.54);
  if(axis===0)b('corner',...center,6,.92,.92,'rim');
  else openBar(axis,'corner',...center,...xyz(axis,4.16,.92,.92),'rim');
 }
 const savePart=name=>{
  const model=k.model();
  parts[name]=model.elements.splice(0);
  save(emit,id+'_'+name,{textures:model.textures,elements:parts[name]});
 };
 savePart('core');
 for(const [axis,pair] of ends.entries())for(const [i,dir] of pair.entries()){
  const sign=i?1:-1;
  for(const a of signs){
   for(const t of signs)
    openBar(axis,'rail',...xyz(axis,8+sign*4.975,8+a*2.48,8+t*2.48),...xyz(axis,3.95,.72,.72),'rail');
   const rim=b('socket',...xyz(axis,8+sign*7.475,8+2.53*a,8),...xyz(axis,1.05,.94,6),'rim');
   const collar=openBar(axis===0?1:0,'collar',...xyz(axis,8+sign*7.475,8,8+2.53*a),...xyz(axis,1.05,4.12,.94),'rim');
   for(const e of [rim,collar])e.faces[dir].cullface=dir;
  }
  savePart(dir);
 }
 for(const p of ['core','west','east','up'])elements.push(...parts[p]);
 b('sample',8,8,8,15.44,3.42,3.42,'glass');
 b('elbow',8,12.72,8,3.42,5.98,3.42,'glass');
 save(emit,id,k.model(213,26));
 emitPixels(emit,k.location,k.material());
}

function gathering(emit){
 const k=facility('spirit_gathering_platform',{
  ivory:['stone','d9dccb'],basalt:['metal','2f4d5b'],gold:['gold','e9bb67'],jade:['glass',jade],
  pearl:['crystal',water],vein:['metal','557e83']
 });
 const {box:b,ring:r,slab:s}=k;
 s('lotus_basin',8,1.05,8,14,2.1,14,2.82,'ivory');
 s('inlet',8,2.45,8,12.78,.78,12.78,2.6,'basalt');
 r('gold_channel',8,2.87,8,5.69,.66,.26,'gold');
 s('jade_pool',8,3.51,8,8.9,1.31,8.9,2,'jade');
 for(const a of signs){
  b('petal',8+3.28*a,4.48,8,1.26,2.94,3.47,'ivory',-a*30,'z');
  b('petal',8,4.48,8+3.28*a,3.47,2.94,1.26,'ivory',a*30,'x');
  for(const t of signs)b('gilt_tip',8+t*3.22,5.23,8+a*3.22,1.4,1.46,1.4,'gold',45);
 }
 s('chalice',8,5.64,8,5.96,2.97,5.96,1.23,'vein');
 b('stem',8,8.39,8,3.36,2.65,3.36,'jade',45);
 r('receptacle',8,9.49,8,2.25,.82,.76,'gold');
 b('needle',8,11.28,8,1.34,4.8,1.34,'pearl',45);
 save(emit,k.id,k.model(215,33));
 emitPixels(emit,k.location,k.material());
 effects(emit,'spirit_gathering_platform_effects');
}
export function infrastructure(emit){
 farmland(emit);irrigation(emit);pump(emit);pipe(emit);gathering(emit);
}
