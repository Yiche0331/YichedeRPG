// Editable GeckoLib geometry and indexed material sources; existing rigs/animations stay intact.
import fs from 'node:fs';
import assert from 'node:assert/strict';
const root='src/main/resources/assets/yichederrpg',check=process.argv.includes('--check');
const rigs=JSON.parse(fs.readFileSync('scripts/monster-rig-contracts.json'));
export const roster=Object.keys(rigs).filter(id=>id!=='five_domain_guardian');
const roles=['skin','plate','cloth','trim','eye','dark','bone','rune','wrap','hair','blade','gem'];
const themes={
 mummy:['I','I','R','T','E'],mummy_captain:['I','Q','R','Y','C'],
 nest_elite_brute:['M','R','F','T','O'],nest_elite_void_caster:['V','V','Z','Y','H'],
 nest_elite_storm_hunter:['I','Q','A','S','C'],nest_elite_frost_golem:['C','A','Z','W','C'],
 five_domain_guardian_plains:['M','G','R','Y','E'],five_domain_guardian_frost:['S','A','Z','W','C'],
 five_domain_guardian_desert:['T','I','Q','Y','C'],five_domain_guardian_nether:['F','F','N','O','O'],
 five_domain_guardian_end:['V','V','Z','S','H'],hub_raid_boss:['R','Z','V','Y','H'],
 ancient_cave_lord:['I','Q','A','Y','C'],world_boss_avatar:['I','S','Z','Y','H']};
function emit(path,data){data=typeof data==='string'?data:JSON.stringify(data,null,2)+'\n';if(check)assert.equal(fs.readFileSync(path,'utf8').replace(/\r\n/g,'\n'),data,path);else{fs.mkdirSync(path.slice(0,path.lastIndexOf('/')),{recursive:true});fs.writeFileSync(path,data);}}
function atlas(id){
 const t=themes[id],base=[t[0],t[1],t[2],t[3],t[4],'N','I',t[4],'I','N','S',t[4]],p=Array.from({length:64},()=>Array(64).fill('N'));
 for(let i=0;i<roles.length;i++)for(let y=0;y<16;y++)for(let x=0;x<16;x++){
  const X=Math.max(2,Math.min(13,x)),Y=Math.max(2,Math.min(13,y));let c=base[i];
  if(i===0)c=Y>11?t[2]:X===3?t[3]:base[i];
  if(i===1)c=Y===2||X===2?'S':Y===13||X===13?'N':base[i];
  if(i===2)c=X%5===0?'N':Y===13?t[3]:base[i];
  if(i===3)c=Y<4?'I':Y>11?'M':base[i];
  if(i===4||i===11)c=Math.abs(X-7.5)+Math.abs(Y-7.5)<4?'W':base[i];
  if(i===5)c=Y===2?'Z':'N';
  if(i===6)c=X===3?'W':X>10?'T':'I';
  if(i===7)c=(X===7&&Y>3&&Y<12)||(Y===5&&X>4&&X<11)||(Y===10&&X>5&&X<10)?t[4]:t[2];
  if(i===8)c=(Y+Math.floor(X/5))%5===0?'T':Y%5===1?'W':'I';
  if(i===9)c=X%4===0?'Z':'N';
  if(i===10)c=X<5?'W':X>10?'A':'S';
  p[Math.floor(i/4)*16+y][i%4*16+x]=c;
 }
 return p.map(r=>r.join('')).join('\n')+'\n';
}
function build(id){
 const key=id==='five_domain_guardian'?'five_domain_guardian_plains':id;
 const rig=structuredClone(rigs[id]),bones=rig.bones.map(b=>({...b,cubes:[]})),by=Object.fromEntries(bones.map(b=>[b.name,b]));
 const box=(b,name,x,y,z,w,h,d,role='plate',rot=0)=>{
  assert(by[b],id+' missing bone '+b);const tile=roles.indexOf(role),uv={};assert(tile>=0);
  for(const f of ['north','south','east','west','up','down'])uv[f]={uv:[tile%4*16+2,Math.floor(tile/4)*16+2],uv_size:[12,12]};
  const cube={origin:[x-w/2,y-h/2,z-d/2],size:[w,h,d],uv};
  if(rot){cube.pivot=[x,y,z];cube.rotation=[0,0,rot];}
  by[b].cubes.push(cube);
 };
 const mummy=key.startsWith('mummy'),captain=key==='mummy_captain',elite=key.startsWith('nest_'),golem=key.endsWith('golem'),brute=key.endsWith('brute');
 const plains=key.endsWith('plains'),frost=key.endsWith('frost'),desert=key.endsWith('desert'),nether=key.endsWith('nether'),end=key.endsWith('_end');
 const raid=key==='hub_raid_boss',lord=key==='ancient_cave_lord',king=key==='world_boss_avatar',caster=key.endsWith('caster'),hunter=key.endsWith('hunter');
 const headY=mummy?28:by.head.pivot[1]+1;
 const chestY=Math.max(by.right_arm.pivot[1]+1,headY-4.3);
 const legY=by.right_leg?.pivot[1]||13;
 const width=mummy?7:brute||golem?11:desert||nether||raid?16:plains?12:end?7:10;
 const depth=mummy?4:brute||golem||raid?7:6,half=width/2;
 const headW=mummy?7:desert?9:nether||raid?8:end?6:7,headD=mummy?6:7;
 // The actual face is modeled, so it remains readable at more than one texture resolution.
 box('body','torso',0,(chestY+legY)/2,0,width,chestY-legY,depth,mummy?'wrap':golem?'plate':'cloth');
 box('body','neck',0,(chestY+headY-4)/2,0,3,Math.max(1,headY-4-chestY),3,'skin');
 box('head','skull',0,headY,0,headW,7.8,headD,mummy?'wrap':caster?'dark':golem||desert?'plate':'skin');
 const faceZ=-headD/2-.25;
 box('head','eye_recess',0,headY+.7,faceZ,headW-1,1.7,.6,'dark');
 for(const s of [-1,1]){box('head','eye',s*1.65,headY+.8,faceZ-.36,1.35,.72,.22,'eye');box('head','brow',s*1.75,headY+2,faceZ-.15,2.5,.55,.65,mummy?'wrap':'plate',s*8);}
 if(!caster&&!golem&&!end)box('head','nose',0,headY-.1,faceZ-.5,.9,1.3,1,'skin');
 if(!caster&&!golem)box('head','mouth',0,headY-1.8,faceZ,3.2,.65,.5,'dark');
 box('head','jaw',0,headY-3.1,faceZ+.5,headW-1.6,1.3,1.6,mummy?'wrap':caster?'dark':'plate');
 if(brute||nether||raid)for(const s of [-1,1])box('head','tusk',s*2.4,headY-1.8,faceZ-.8,.7,2.2,.7,'bone',s*15);
 box('body','belt',0,legY+1.7,-.1,width+.5,1.8,depth+.7,mummy?'wrap':'trim');
 box('body','buckle',0,legY+1.7,-depth/2-.65,2.2,2.2,.7,'rune');
 if(!mummy&&!caster&&!lord&&!king){
  box('body','breastplate',0,chestY-3,-depth/2-.3,width-1.4,5,.9,'plate');
  box('body','spirit_seal',0,chestY-3,-depth/2-.95,2.3,3.3,.6,'gem',lord||king?45:0);
  for(const s of [-1,1])box('body','collar',s*2.8,chestY-.4,-depth/2-.2,1.2,4,.8,'trim',s*24);
 }
 if(caster||lord||king){
  for(const s of [-1,1])box('body','crossed_lapel',s*1.9,chestY-4,-depth/2-.35,1.2,8,.75,'trim',s*22);
  box('body','waist_talisman',0,legY-.5,-depth/2-.8,2,5,.7,'rune');
 }
 for(const [bone,s] of [['right_arm',-1],['left_arm',1]]){
  const [px,py]=by[bone].pivot,aw=mummy?3:brute||golem||raid||nether?5.4:3.8,ax=px+s*(mummy?.5:1);
  if(!mummy){const gap=Math.max(.7,Math.abs(ax)-half);box('body','shoulder_join',s*(half+gap/2-.25),py,0,gap+1,3,depth*.7,caster||lord||king?'cloth':'plate');}
  box(bone,'upper_arm',ax,py-3,0,aw,7,depth*.74,mummy?'wrap':'cloth');
  box(bone,'forearm',ax,py-9,0,aw+.6,5.5,depth*.82,mummy?'wrap':'plate');
  box(bone,'fist',ax,py-12, -.3,aw,2.3,depth*.72,mummy?'skin':'dark');
  if(!mummy||captain){box(bone,'pauldron',ax,py+.2,0,aw+(caster||lord?1:2),caster||lord?1.4:2.8,depth+1,caster||lord?'cloth':'plate');box(bone,'cuff',ax,py-8.5,-depth*.44,aw+.7,.8,.5,'trim');}
  if(mummy)for(let k=0;k<3;k++)box(bone,'loose_wrap',ax,py-2-k*3,-depth*.4,aw+.3,.7,.45,'bone',s*8);
  if(brute||nether||raid)for(let i=0;i<2;i++)box(bone,'shoulder_spike',ax+s*i*1.8,py+2.6+i*.3,1,1.2,4,1.4,'bone',s*(20+i*12));
  if(golem||frost){box(bone,'ice_fist',ax,py-10,-1,aw+1.3,4.5,depth*.9,'blade');box(bone,'ice_shard',ax+s*2,py+.8,0,1.8,5,1.8,'gem',s*28);}
  if(desert){box(bone,'stone_bracer',ax,py-8.5,-3,aw+1,6,2,'plate');box(bone,'carved_seal',ax,py-8.5,-4.1,2,4,.4,'rune');}
 }
 for(const [bone,s] of [['right_leg',-1],['left_leg',1]])if(by[bone]){
  const px=by[bone].pivot[0],lw=mummy?3.4:brute||golem||desert||nether||raid?5:3.6;
  box(bone,'leg',px,legY/2,0,lw,legY,depth*.68,mummy?'wrap':'cloth');
  box(bone,'foot',px,1.6,-1,lw+.9,3.2,depth*.8+1,mummy?'wrap':'plate');
  if(!mummy)box(bone,'kneecap',px,legY-2,-depth*.36,lw+.3,2.3,1,'plate');
 }
 const ring=(b,r,role='trim',count=12)=>{const [x,y,z]=by[b].pivot;for(let i=0;i<count;i++){let a=i*2*Math.PI/count;box(b,'ring',x+Math.sin(a)*r,y+Math.cos(a)*r,z,r*.54,.8,.8,role,-i*360/count);}};
 const sword=(b,x,y,z,length=14,angle=0)=>{
  // A blade, guard and grip share a rotation pivot, keeping the silhouette coherent.
  const from=by[b].cubes.length;
  box(b,'blade',x,y+length*.25,z,1.5,length*.72,.7,'blade');box(b,'blade_tip',x,y+length*.64,z,.85,length*.16,.6,'gem');
  box(b,'guard',x,y-length*.16,z,5,.8,1.2,'trim');box(b,'grip',x,y-length*.33,z,1.1,length*.27,1.1,'cloth');
  for(const c of by[b].cubes.slice(from))if(angle){c.pivot=[x,y,z];c.rotation=[0,0,angle];}
 };
 if(mummy){
  for(let y=legY+4;y<chestY;y+=3)box('body','torn_wrap',0,y,-2.2,7.3,.8,.5,'bone',y%2?8:-8);
  box('head','forehead_band',0,headY+3,-3.2,7.5,1,.7,'wrap',-7);
  box('loose_bandage','hanging_bandage',1,15,-2.7,1.3,7,.35,'wrap',12);
  if(captain){
   box('head_band','circlet',0,30,0,8,1.5,7,'trim');box('head_band','crest',0,32,-3.4,2,3.5,1,'gem');
   box('chest_plate','cuirass',0,18,-2.6,6.4,6,.8,'plate');box('chest_plate','scarab',0,18,-3.2,2.3,2.5,.6,'gem');
   for(const s of [-1,1]){const b=s<0?'right_shoulder':'left_shoulder';box(b,'rank_plate',s*6,22,0,5,2.6,6,'trim');}
  }
 }else if(brute){
  box('head','helmet',0,headY+3.3,.6,9,2.2,8,'plate');
  for(const s of [-1,1])box('head','horn',s*4.4,headY+4.4,0,1.3,4,1.5,'bone',s*25);
  box('weapon','maul_handle',-8,10,-4.5,1.3,18,1.3,'cloth');box('weapon','maul_head',-8,18,-4.5,8,5,5,'plate');box('weapon','maul_seal',-8,18,-7.15,3,3,.5,'rune');
 }else if(caster){
  for(const s of [-1,1])box('head','hood_side',s*3.8,headY,.7,1.6,9.5,8.4,'cloth');box('head','hood_peak',0,headY+4.3,1,8,1.7,8,'cloth');
  for(const s of [-1,1])box('body','split_robe',s*3,5,1,4,9,5,'cloth',s*6);
  box('weapon','staff',-7,13,0,1.1,26,1.1,'trim');box('weapon','staff_crystal',-7,26,0,2.8,4.5,2.8,'gem',30);
  for(const s of [-1,1])box('weapon','staff_prong',-7+s*2.1,25,0,.7,5,1,'trim',s*20);ring('halo',6,'rune');
 }else if(hunter){
  box('head','hood_back',0,headY+1,3.6,8,8,1.5,'cloth');for(const s of [-1,1])box('head','hood_rim',s*3.8,headY+1,0,1.2,8,8,'cloth');
  box('head','hood_peak',0,headY+4.5,-1,8,1.6,8,'plate');box('head','mask',0,headY-2,-4,5,2.6,.9,'cloth');
  box('body','short_cape',0,16,4,9,11,.7,'cloth');
  box('bow','grip',8,14,0,1.5,5,1.8,'trim');
  for(const s of [-1,1]){box('bow','limb',8+s*0,14+s*6,-1,1.3,8,1.3,'plate',s*-18);box('bow','tip',9.3,14+s*11,-1,1,3,1,'blade',s*20);}
  box('bow','bowstring',10.2,14,-1,.18,22,.18,'bone');
  box('quiver','case',-4,14,4,3.5,10,3.5,'cloth',-12);for(let i=0;i<3;i++){box('quiver','arrow',-5+i,22,4,.35,9,.35,'trim');box('quiver','fletching',-5+i,25,4,.8,2,.7,'bone');}
 }else if(golem){
  box('head','ice_brow',0,headY+3,0,9,2,8,'blade');
  for(let i=-1;i<=1;i++)box('back_crystals','dorsal_crystal',i*3,23+Math.abs(i)*-2,4.6,2.2,8,2.2,'gem',-i*20);
 }else if(plains){
  // A rooted bark sentinel with branching antlers, not a recolored ice golem.
  for(const s of [-1,1]){
   box('head','antler_trunk',s*4.3,headY+5,0,1.4,8,1.4,'skin',s*20);box('head','antler_branch',s*6.5,headY+7,0,4,.9,1,'skin',s*25);
   box('body','leaf_mantle',s*6,chestY+1,1,6,2,7,'plate',s*12);
   for(let i=0;i<2;i++)box(s<0?'right_leg':'left_leg','root_toe',s*4+(i-.5)*2,.8,-3,1.2,1.5,4,'skin',s*8);
  }ring('halo',10,'rune',8);
 }else if(frost){
  for(let i=-2;i<=2;i++)box('head','ice_crown',i*1.6,headY+5-Math.abs(i)*.6,0,1.2,4-Math.abs(i)*.4,1.3,'gem',-i*10);
  for(const s of [-1,1])box('body','fur_shoulder',s*5.5,chestY+.5,1,5,2.5,7,'bone');ring('halo',10,'blade',8);
 }else if(desert){
  box('head','headdress_top',0,headY+4,1,11,2.4,8,'trim');
  for(const s of [-1,1]){box('head','headdress_lappet',s*4.8,headY-1,0,2.2,11,7,'cloth');for(let j=0;j<4;j++)box('head','gold_stripe',s*4.8,headY+2-j*2,-3.7,2.4,.6,.5,'trim');}
  box('head','royal_beard',0,headY-4.2,-4,1.8,3.3,1.5,'trim');ring('halo',9,'trim',12);
 }else if(nether){
  for(const s of [-1,1]){box('head','demon_horn',s*4.5,headY+5,0,2,7,2,'dark',s*28);box('head','horn_tip',s*6.3,headY+7.7,0,1.1,3,1.1,'bone',s*15);}
  for(let i=0;i<3;i++)box('body','magma_rib',0,chestY-6-i*2.3,-4,9-i,.55,.5,'gem');ring('halo',11,'eye',8);
 }else if(end){
  box('head','split_mask',0,headY-1,-4.3,3,5,1,'bone');box('head','forehead_gem',0,headY+3,-3.8,2,2,1,'gem',45);
  for(const s of [-1,1])box('body','floating_mantle',s*5,18,1,2,17,5,'cloth',s*10);ring('halo',11,'rune',8);
 }else if(raid){
  box('head','war_helm',0,headY+3,.5,10,3,8,'plate');box('head','crest',0,headY+6,1,2,5,5,'trim');
  for(let i=-1;i<=1;i++)box('back_spikes','reactor_spine',i*5,27-Math.abs(i)*2,7,2.3,10,2,'gem',-i*22);
  ring('rift_ring',13,'trim',12);for(const s of [-1,1])box('body','hip_guard',s*6,10,0,5,7,8,'plate',s*8);
 }else if(lord||king){
  const b=lord?'robe':'mantle';
  for(const s of [-1,1]){box(b,'robe_panel',s*3.5,7,0,6,13,7,'cloth',s*5);box(b,'embroidered_hem',s*4,1.4,-3.9,5,1.3,.6,'trim');box('head','hair_lock',s*3.5,headY-1,3.8,1.7,12,1.5,'hair');}
  box('head','hair_back',0,headY,3.8,6,9,1.6,'hair');
  if(lord){
   box('head','dao_crown',0,headY+4.5,0,5,2,5,'trim');box('head','topknot',0,headY+6,1,2.5,3,2.5,'hair');box('head','hairpin',0,headY+6,1,7,.6,.6,'trim');
   ring('sword_halo',11,'trim',12);for(const [x,y,a] of [[-17,26,-18],[17,26,18],[-9,40,-12],[9,40,12],[0,45,0]])sword('flying_swords',x,y,8,13,a);
  }else{
   box('crown','diadem',0,headY+4,0,8,1.4,7,'trim');for(let i=-2;i<=2;i++)box('crown','crown_point',i*1.5,headY+6.2-Math.abs(i)*.3,-2,1,4.2-Math.abs(i)*.5,1,'trim');
   for(const [b,s] of [['upper_right_arm',-1],['upper_left_arm',1]]){box(b,'spectral_arm',s*10,19,3,3,12,3,'plate');box(b,'spectral_hand',s*10,12,3,3.3,2.5,3.3,'gem');}
   ring('halo',13,'rune',12);for(let i=0;i<6;i++){let a=i*Math.PI/3;sword('sword_wheel',Math.sin(a)*17,29+Math.cos(a)*17,10,11,-i*60);}
  }
 }
 for(const b of bones)assert(b.cubes.length>0,id+' empty '+b.name);
 rig.description.texture_width=64;rig.description.texture_height=64;
 return {format_version:'1.12.0','minecraft:geometry':[{description:rig.description,bones}]};
}
const report=[];
for(const id of Object.keys(rigs)){
 const key=id==='five_domain_guardian'?'five_domain_guardian_plains':id,geo=build(id);
 emit(`${root}/geo/entity/${id}.geo.json`,geo);
 emit(`src/main/texture_sources/entity/monster_surface/${id}.txt`,atlas(key));
 const bones=geo['minecraft:geometry'][0].bones;
 report.push({id,active:id!=='five_domain_guardian',bones:bones.length,cubes:bones.reduce((n,b)=>n+b.cubes.length,0),texture:`entity/monster_surface/${id}.png`});
}
fs.mkdirSync('build/reports',{recursive:true});fs.writeFileSync('build/reports/monster-remake-manifest.json',JSON.stringify(report,null,2));
console.log(`${check?'Verified':'Generated'} 14 monster appearances + guardian compatibility model; ${report.reduce((n,r)=>n+r.cubes,0)} cuboids`);
