// Offline view of actual native faces and decoded cutouts. Run checkRemainingVisuals first.
import fs from 'node:fs';
import {createRequire} from 'node:module';
import {renderSurface} from './render-firearm-surfaces.mjs';
import {herbs} from './medicinal-herbs.mjs';
const sharp=createRequire(import.meta.url)(process.env.SHARP_MODULE || 'sharp');
const input=process.env.HERB_ASSET_ROOT || 'build/resources/main/assets/yichederrpg';
const output=process.env.HERB_PREVIEW_DIR || 'build/reports/medicinal-herbs';
const read=f=>JSON.parse(fs.readFileSync(f,'utf8'));
const lang=read(input+'/lang/zh_tw.json');
const reports=read('build/reports/remaining-visuals.json');
const rows=[];
for(const id of herbs.keys()){
  const row=reports.find(v=>v.id===id);
  const materials=new Map();
  for(const [key,path] of Object.entries(row.materials)){
    if(path.startsWith('#'))continue;
    const png=input+'/textures/'+path.slice('yichederrpg:'.length)+'.png';
    materials.set('#'+key,await sharp(png).ensureAlpha().raw().toBuffer({resolveWithObject:true}));
  }
  rows.push({...row,name:lang['item.yichederrpg.'+id],materials});
}
fs.mkdirSync(output,{recursive:true});

function project(row,name,angle=-.68,pitch=.4){
  return ([x,y,z,u,v])=>{
    if(name==='field'){
      const X=Math.cos(angle)*(x-8)+Math.sin(angle)*(z-8);
      const Z=-Math.sin(angle)*(x-8)+Math.cos(angle)*(z-8);
      return [X,(y-7)*Math.cos(pitch)-Z*Math.sin(pitch),-Z*Math.cos(pitch)-(y-7)*Math.sin(pitch),u,v];
    }
    const m=row.poses[name];
    const [X,Y,Z]=[0,1,2].map(i=>x*m[i]+y*m[i+4]+z*m[i+8]+16*m[i+12]);
    if(name.startsWith('third'))return [X,.309017*Y+.951057*Z,.951057*Y-.309017*Z,u,v];
    if(name.startsWith('first')){
      const side=name.includes('left')?-1:1, d=11.52-Z;
      return [(X+8.96*side)/d,(Y-8.32)/d,d/14,u,v];
    }
    return [X,Y,-Z,u,v];
  };
}
async function render(row,name,size,angle,pitch){
  const options={project:project(row,name,angle,pitch)};
  if(name==='gui')Object.assign(options,{scale:size/16,bounds:[-8,8,-8,8]});
  const pixels=renderSurface(row.faces,row.materials,size,size,options);
  return sharp(pixels,{raw:{width:size,height:size,channels:4}}).png().toBuffer();
}
function sheet(w,h,title,subtitle){
  const gfx=[],ls=[];
  const rect=(x,y,width,height,color,r=0)=>gfx.push(`<rect x="${x}" y="${y}" width="${width}" height="${height}" rx="${r}" fill="${color}"/>`);
  const label=(x,y,s,size,color='#e8f6f0',anchor='start',weight=400)=>gfx.push(`<text x="${x}" y="${y}" fill="${color}" font-size="${size}" text-anchor="${anchor}" font-weight="${weight}">${s}</text>`);
  rect(0,0,w,h,'#0e1d24');rect(26,24,5,27,'#66e5b9');
  label(48,46,title,28,'#ffedc5','start',700);label(28,78,subtitle,16,'#c0d8d6');
  label(w-28,44,'YichedeRPG   /   '+rows[0].version,17,'#afc2c5','end');
  const add=(input,left,top)=>ls.push({input,left:Math.round(left),top:Math.round(top)});
  async function save(name){
    const svg=Buffer.from(`<svg width="${w}" height="${h}"><g font-family="Microsoft JhengHei,Segoe UI,sans-serif">${gfx.join('')}</g></svg>`);
    await sharp(svg).composite(ls).png().toFile(output+'/'+name+'.png');
  }
  return {rect,label,add,save};
}
{
  const {rect,label,add,save}=sheet(1152,850,'十二味靈草','背包圖示放大　／　各自沿用田裡的成熟模型與貼圖　·　離線預覽');
  for(const [i,row] of rows.entries()){
    const x=24+(i%4)*278,y=98+Math.floor(i/4)*244;
    rect(x,y,268,232,'#1b343b',8);
    label(x+15,y+24,String(i+1).padStart(2,'0'),14,'#89a8a7');
    add(await render(row,'gui',176),x+46,y+7);
    label(x+134,y+212,row.name,23,'#f6eed8','middle',650);
    rect(x+220,y+185,36,36,'#596c6f',2);
    add(await render(row,'gui',32),x+222,y+187);
  }
  await save('herbs');
}
{
  const {rect,label,add,save}=sheet(1128,1444,'從新芽到採收','生長階段 0 至 7　／　同一列使用同一種藥草的實際像素素材　·　最右欄可採收');
  for(let age=0;age<8;age++)label(201+age*118,116,age===7?'7  成熟':String(age),16,age===7?'#ffdf92':'#90baa9','middle');
  for(const [i,row] of rows.entries()){
    const y=130+i*108;
    rect(22,y,1082,103,i%2?'#19323c':'#203842',5);rect(972,y+2,115,99,'#375044',5);
    label(44,y+56,row.name,20,'#f7e8c5');
    for(let n=0;n<8;n++){
      const file=input+'/textures/block/herbs/'+row.id+'/'+n+'.png';
      add(await sharp(file).resize(96,96,{kernel:'nearest'}).png().toBuffer(),154+n*118,y+2);
    }
  }
  await save('growth');
}
{
  const names=[['field','田間'],['field','俯視'],['gui','背包'],['firstperson_lefthand','第一人稱・左手'],['firstperson_righthand','第一人稱・右手'],['thirdperson_righthand','第三人稱']];
  const {rect,label,add,save}=sheet(1234,1784,'採收前後　／　視角對照','原生模型與物品顯示矩陣　·　各視角獨立放大，未模擬角色手臂、光照與晃動');
  for(const [j,[,name]] of names.entries())label(215+j*177,116,name,16,'#b3d9c4','middle');
  for(const [i,row] of rows.entries()){
    const y=130+i*136;
    rect(22,y,1190,132,i%2?'#19323c':'#203842',5);
    label(42,y+74,row.name,20,'#f7e8c5');
    for(const [j,[name]] of names.entries()){
      add(await render(row,name,128,j===0?-.52:.16,j===0?.32:1.24),151+j*177,y+2);
    }
  }
  await save('harvest');
}
console.log('Rendered '+rows.length+' medicinal plants in '+output);
