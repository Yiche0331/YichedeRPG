// Run checkFunctionalVisuals and checkSpiritWorkshopVisuals first. No game bootstrap or external assets.
import fs from 'node:fs';
import {createRequire} from 'node:module';
import {renderSurface} from './render-firearm-surfaces.mjs';
import {radians} from './functional-art.mjs';
import {chests} from './functional-chests.mjs';
import {furnaces} from './functional-alchemy.mjs';
import {veins} from './functional-landmarks.mjs';

const sharp=createRequire(import.meta.url)(process.env.SHARP_MODULE||'sharp');
const root='build/resources/main/assets/',assets=root+'yichederrpg/';
const output=process.env.FACILITY_PREVIEWS||'build/reports/functional';
const read=file=>JSON.parse(fs.readFileSync(file,'utf8'));
const samples=read('build/reports/functional-visuals.json');
const lang=Object.assign({},...fs.readdirSync(root).map(d=>root+d+'/lang/zh_tw.json').filter(f=>fs.existsSync(f)).map(read));
const cache=new Map();
fs.mkdirSync(output,{recursive:true});
function sample(id){
 return samples['item/'+id]??samples['block/'+id]??samples['chest/'+id+'/single0']??samples[id];
}
function merge(parts){
 const slots={},faces=[];
 for(const [id,dx=0,dy=0,dz=0] of parts){
  const part=sample(id);
  if(!part)throw Error(id);
  for(const f of part.faces){
   const key=part.slots[f.texture];slots[key]=key;
   faces.push({texture:key,vertices:f.vertices.map(([x,y,z,u,v])=>[x+dx,y+dy,z+dz,u,v])});
  }
 }
 return {faces,slots};
}
function project(yaw,pitch){
 const a=radians(yaw),b=radians(pitch);
 return ([x,y,z,u,v])=>{
  const X=x*Math.cos(a)+z*Math.sin(a),Z=-x*Math.sin(a)+z*Math.cos(a);
  return [X,y*Math.cos(b)-Z*Math.sin(b),-y*Math.sin(b)-Z*Math.cos(b),u,v];
 };
}
async function render(data,width,height,yaw,pitch){
 const maps=new Map();
 for(const [k,path] of Object.entries(data.slots)){
  if(!cache.has(path))cache.set(path,await sharp(assets+'textures/'+path+'.png').ensureAlpha().raw().toBuffer({resolveWithObject:true}));
  maps.set(k,cache.get(path));
 }
 const [b,a]=data.display?.rotation||[26,213,0];
 const raw=renderSurface(data.faces,maps,width*2,height*2,{project:project(yaw??a,pitch??b)});
 return sharp(raw,{raw:{width:width*2,height:height*2,channels:4}}).resize(width,height).png().toBuffer();
}
function board(w,h,title,sub){
 const gfx=[],layers=[];
 const rect=(x,y,width,height,fill)=>gfx.push(`<rect x="${x}" y="${y}" width="${width}" height="${height}" fill="${fill}"/>`);
 const label=(x,y,s,size,c='#eff3ee',anchor='start',weight=500)=>gfx.push(`<text x="${x}" y="${y}" fill="${c}" font-size="${size}" text-anchor="${anchor}" font-weight="${weight}">${s}</text>`);
 const view=async(data,x,y,ww,hh,yaw,pitch)=>layers.push({input:await render(data,ww,hh,yaw,pitch),left:x,top:y});
 rect(0,0,w,h,'#101a25');rect(26,29,6,29,'#53d6bb');
 label(50,54,title,29,'#f5e7c7','start',700);label(28,86,sub,16,'#a7c4cb');
 label(w-29,51,'YichedeRPG    /    1.1.209',18,'#9cc8cf','end');
 async function save(name){
  const svg=Buffer.from(`<svg width="${w}" height="${h}"><g font-family="Microsoft JhengHei,Segoe UI,sans-serif">${gfx.join('')}</g></svg>`);
  await sharp(svg).composite(layers).png().toFile(output+'/'+name+'.png');
 }
 return {rect,label,view,save};
}
const nameOf=id=>lang['block.yichederrpg.'+id]||lang['item.yichederrpg.'+id]||id;
async function sheet(file,title,sub,list,cols,fh=246,fw=281){
 const {rect,label,view,save}=board(40+cols*fw,126+Math.ceil(list.length/cols)*fh,title,sub);
 for(const [i,entry] of list.entries()){
  const x=26+(i%cols)*fw,y=110+Math.floor(i/cols)*fh;
  const [id,name,yaw,pitch]=Array.isArray(entry)?entry:[entry];
  const data=typeof id==='string'?sample(id):id;
  if(!data)throw Error('Preview unavailable: '+id);
  rect(x,y,fw-12,fh-12,'#1c2c39');
  label(x+14,y+25,String(i+1).padStart(2,'0'),14,'#72939b');
  await view(data,x+9,y+5,fw-30,fh-60,yaw,pitch);
  label(x+Math.floor((fw-12)/2),y+fh-34,name||nameOf(id),20,'#f7e8ce','middle',650);
 }
 await save(file);
}
const workshop=['spirit_stone_grinding_table','herb_essence_extractor','spirit_energy_furnace',
 'psynergy_compressor','spirit_stone_liquefier','spirit_ore_washer','spirit_forging_anvil',
 'spirit_talisman_altar','spirit_gathering_platform','spirit_vein_stabilizer','spirit_farmland_infuser','spirit_fluid_pump'];
const devices=['animal_docking_anchor','psynergy_turret','hub_barrier_anchor','five_domain_altar','spirit_guiding_array',
 'spirit_guiding_relay','spirit_guiding_stake','spirit_fluid_pipe','psynergy_teleport_array','broken_psynergy_teleport_array',
 'dungeon_event_core',['hub_raid_core','公會靈脈核心 · 靜態底座',216,38]];
const ship=['warship_dock_marker','warship_dock_support','spirit_warship_core','spirit_warship_helm',
 'warship_fuel_tank','warship_fuel_rack','warship_shield_generator','warship_shield_generator_part'];
const eng=['low','middle','high','peak','heavenly'].map(t=>'spirit_warship_engine_'+t);
const guns=['railgun','pulse_cannon','missile_launcher','point_defense'].map(t=>'warship_'+t);
const catalog=[...workshop,...devices.slice(0,10),'spirit_farmland',...furnaces,...chests,...ship.slice(0,7),...eng,...guns];
if(catalog.length!==52||new Set(catalog).size!==52||catalog.some(id=>!fs.existsSync(assets+'items/'+id+'.json')))
 throw Error('Functional item catalog is incomplete');
await sheet('catalog','功能方塊圖鑑','52 款物品外觀　／　依工坊、設施、煉丹、儲物與戰艦排列，非遊戲截圖',
 catalog.map(id=>chests.includes(id)?['chest/'+id+'/single0',nameOf(id),45,30]:id),4,208,254);
await sheet('workshop','靈能工坊','研磨、萃取、煉製與灌注　／　實際模型和像素貼圖的離線投影',workshop,4);
const working=[];
const motions=['轉動上磨盤','壓下搗杵','旋轉感應環','壓板下壓','旋轉熔煉環','抬起篩網'];
for(const row of read('build/reports/spirit-workshop-visuals.json').filter(r=>r.machine)){
 const n=workshop.indexOf(row.id);
 const pose=i=>({slots:{material:'block/functional/'+row.id},faces:row.frames[i].map(f=>({...f,texture:'material'}))});
 const yaw=[205,215,208,196,214,225][n],pitch=[34,22,38,9,38,30][n];
 working.push([pose(0),nameOf(row.id),yaw,pitch],[pose(2),motions[n],yaw,pitch],[pose(2),'背側',yaw+180,29]);
}
await sheet('machines','工坊機件動作','左：待機　／　中：工作第 1.5 秒　／　右：運轉背側　　以 GeckoLib 骨架離線取樣',working,3,242,328);
await sheet('facilities','陣法與防衛','地面導引、空島設施與傳送裝置　／　僅顯示靜態結構，不含懸浮特效',devices,4);
await sheet('alchemy','六階丹爐','由左至右、由上而下　／　爐身、爐耳與爐蓋的離線投影',furnaces,3,322,348);
await sheet('vessel','戰艦設備','船塢、操舵、燃料及護盾　／　右下為單格框架局部',ship,4,281);
await sheet('artillery','艦載武器','四種砲座　／　以背包模型放大顯示，非場景等比例',guns,2,340,507);
await sheet('engines','靈能引擎','上排：噴口　／　下排：進氣口與散熱結構',[...eng,...eng.map(id=>[id,nameOf(id),211,27])],5,234,238);
const storage=[];
for(const id of chests){
 const c='chest/'+id+'/';
 storage.push([c+'single0',nameOf(id),-28,24],[c+'single5','開蓋',-37,24],
  [merge([[c+'right0'],[c+'left0',16]]),'雙箱',-23,25],[merge([[c+'right8'],[c+'left8',16]]),'雙箱開蓋',-23,27]);
}
await sheet('storage','乾坤、須彌與芥子','同一箱體的單箱、雙箱與開蓋動畫取樣　／　使用遊戲原生箱蓋與鎖扣轉軸',storage,4,221,271);
const states=[];
for(const id of ['psynergy_teleport_array','broken_psynergy_teleport_array']){
 const parts=[];
 for(let x=0;x<3;x++)for(let z=0;z<3;z++)parts.push([id+'_tile_'+x+'_'+z,x*16,0,z*16]);
 states.push([merge(parts),nameOf(id),198,65]);
}
states.push(['spirit_fluid_pump','流體泵 · 停機'],['spirit_fluid_pump_active','流體泵 · 運轉']);
for(const i of [0,2,5,7])states.push(['spirit_farmland'+(i?'_'+i:''),'靈田土 · '+i,213,37]);
for(const i of [0,2,5,7])states.push(['spirit_pool_liquid_level'+i,'靈液 · '+i,213,30]);
for(const i of [0,1,2,3])states.push([merge([['bronze_alchemy_furnace'],...(i?[['alchemy_furnace_crack'+i]]:[])]),'青銅丹爐 · 損傷 '+i,329,17]);
await sheet('states','狀態與拼接','傳送陣全圖、運轉、含水量、液面及丹爐裂紋　／　各格獨立放大',states,4,232,275);
const pipe=(directions,x=0,y=0,z=0)=>['core',...directions].map(dir=>['block/spirit_fluid_pipe_'+dir,x,y,z]);
const plumbing=[
 [merge(pipe([])),'未接管'],[merge(pipe(['east','west'])),'直通'],
 [merge(pipe(['east','up'])),'彎管'],[merge(pipe(['up','west','east'])),'三通'],
 [merge(pipe(['north','south','east','west'])),'水平四通'],
 [merge(pipe(['north','south','east','west','up','down'])),'六面接管'],
 [merge([...pipe(['east']),...pipe(['west','up'],16),...pipe(['down'],16,16)]),'連接轉角'],
 [merge([['spirit_fluid_pump_active'],...pipe(['west','east'],16),...pipe(['west','south'],32)]),'泵與管線接合']
].map(([mesh,name])=>[mesh,name,208,28]);
await sheet('pipes','靈液導管','管接頭、中央流道及多格銜接　／　僅顯示空管結構，不含動態靈液',plumbing,4,270,294);
await sheet('springs','靈脈與聚靈池','晶簇階級、蓄水與引流　／　不含動態流體效果',
 [...veins.map((key,i)=>['spirit_vein_node_'+key,['下品','中品','上品','極品','天品'][i]+'靈脈節點']),
 'spirit_pool_frame',['spirit_pool_core','聚靈池 · 泉眼',212,42],['spirit_pool_liquid_level7','聚靈池 · 滿水']],4);
console.log(output);
