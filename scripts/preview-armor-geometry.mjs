// Offline rasterization of actual baked polygons/UVs, including deformation and child rotations.
// Requires sharp (SHARP_MODULE may point to a bundled installation). Does not start Minecraft.
import fs from 'node:fs';
import path from 'node:path';
import {createRequire} from 'node:module';
import {fileURLToPath} from 'node:url';
const sharp=createRequire(import.meta.url)(process.env.SHARP_MODULE || 'sharp');
const sets=JSON.parse(fs.readFileSync('build/reports/named-armor-geometry.json'));
const textureRoot='build/resources/main/assets/yichederrpg/textures/entity/equipment';
const names=JSON.parse(fs.readFileSync('src/main/resources/assets/yichederrpg/lang/zh_tw.json'));
const version=fs.readFileSync('build.gradle','utf8').match(/version = '([^']+)'/)[1];
const escape=s=>s.replaceAll('&','&amp;').replaceAll('<','&lt;');
const textures=new Map();
async function texture(id,slot){
 const key=id+slot;
 if(textures.has(key))return textures.get(key);
 const folder=slot==='legs'?'humanoid_leggings':'humanoid';
 const files=fs.readdirSync(path.join(textureRoot,folder));
 const file=files.find(f=>f===(id==='myriad_sovereign'?'world_boss_myriad.png':'')||f.endsWith('_'+id+'.png'));
 if(!file){if(id!=='training')throw Error('Missing texture '+key);return null;}
 const tex=await sharp(path.join(textureRoot,folder,file)).ensureAlpha().raw().toBuffer({resolveWithObject:true});
 textures.set(key,tex);return tex;
}
function project([x,y,z,u,v],angle){
 const c=Math.cos(angle),s=Math.sin(angle),xx=c*x+s*z,zz=-s*x+c*z;
 return [xx,.985*y+.174*zz,-.174*y+.985*zz,u,v];
}
function mannequin(){
 const result=[];
 for(const [x,y,z,w,h,d] of [[0,4,0,8,8,8],[0,-6,0,8,12,4],[-6,-4,0,4,12,4],[6,-4,0,4,12,4],[-1.9,-18,0,4,12,4],[1.9,-18,0,4,12,4]]){
  const v=[[x-w/2,y-h/2,z-d/2],[x+w/2,y-h/2,z-d/2],[x+w/2,y+h/2,z-d/2],[x-w/2,y+h/2,z-d/2],[x-w/2,y-h/2,z+d/2],[x+w/2,y-h/2,z+d/2],[x+w/2,y+h/2,z+d/2],[x-w/2,y+h/2,z+d/2]];
  for(const inds of [[0,1,2,3],[4,5,6,7],[0,4,7,3],[1,5,6,2],[3,2,6,7],[0,1,5,4]])result.push({slot:'skin',color:y===4||Math.abs(x)===6?[196,147,112,255]:[58,68,82,255],vertices:inds.map(i=>[...v[i],0,0])});
 }
 // Preview-only face markers: these are never written to game textures.
 function face(x,y,w,h,color,z=-4.025){result.push({slot:'skin',color:[...color,255],vertices:[[x-w/2,y-h/2,z,0,0],[x+w/2,y-h/2,z,0,0],[x+w/2,y+h/2,z,0,0],[x-w/2,y+h/2,z,0,0]]});}
 for(const x of [-2,2]){face(x,4.7,1.8,.9,[231,224,208]);face(x+.2,4.7,.65,.9,[43,63,72],-4.04);}
 face(0,1.6,1.9,.4,[122,70,59]);face(0,3.1,.7,.8,[166,113,83]);
 face(0,7.25,8,1.5,[66,44,32]);
 for(const x of [-3.5,3.5])face(x,5.9,1,1.3,[66,44,32]);
 return result;
}
function cross(a,b,c){return (b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);}
export async function render(set,w,h,angle,options={}){
 const buf=Buffer.alloc(w*h*4),depth=new Float64Array(w*h).fill(Infinity);
 const all=[...(options.mannequin===false?[]:mannequin()),...set.faces];
 let scale=(h-30)/41,ox=w/2,oy=h*.38;
 if(options.fit){
  const p=all.flatMap(f=>f.vertices.map(v=>project(v,angle))),xs=p.map(v=>v[0]),ys=p.map(v=>v[1]);
  const minX=Math.min(...xs),maxX=Math.max(...xs),minY=Math.min(...ys),maxY=Math.max(...ys);
  scale=Math.min((w-8)/Math.max(.1,maxX-minX),(h-8)/Math.max(.1,maxY-minY));
  ox=w/2-(minX+maxX)/2*scale;oy=h/2+(minY+maxY)/2*scale;
 }
 for(const f of all){
  const tex=f.slot==='skin'?null:await texture(f.textureId||set.id,f.slot);
  const projected=f.vertices.map(v=>project(v,angle));
  const a=projected[0],b=projected[1],c=projected[2];
  const ab=b.map((v,i)=>v-a[i]),ac=c.map((v,i)=>v-a[i]);
  const n=[ab[1]*ac[2]-ab[2]*ac[1],ab[2]*ac[0]-ab[0]*ac[2],ab[0]*ac[1]-ab[1]*ac[0]];
  const length=Math.hypot(...n)||1;
  const shade=.64+.36*Math.abs((n[0]*-.3+n[1]*.6+n[2]*-.74)/length);
  const p=projected.map(([x,y,z,u,v])=>[ox+x*scale,oy-y*scale,z,u,v]);
  for(const inds of [[0,1,2],[0,2,3]]){
   const [a,b,c]=inds.map(i=>p[i]),area=cross(a,b,c);if(Math.abs(area)<1e-7)continue;
   const minX=Math.max(0,Math.floor(Math.min(a[0],b[0],c[0]))),maxX=Math.min(w-1,Math.ceil(Math.max(a[0],b[0],c[0])));
   const minY=Math.max(0,Math.floor(Math.min(a[1],b[1],c[1]))),maxY=Math.min(h-1,Math.ceil(Math.max(a[1],b[1],c[1])));
   for(let y=minY;y<=maxY;y++)for(let x=minX;x<=maxX;x++){
    const pos=[x+.5,y+.5],wa=cross(b,c,pos)/area,wb=cross(c,a,pos)/area,wc=1-wa-wb;
    if(Math.min(wa,wb,wc)<-1e-6)continue;
    const z=a[2]*wa+b[2]*wb+c[2]*wc,index=y*w+x;if(z>=depth[index])continue;
    let color=f.slot==='skin'?f.color:[153,164,174,255];
    if(tex){
     const u=a[3]*wa+b[3]*wb+c[3]*wc,v=a[4]*wa+b[4]*wb+c[4]*wc;
     const tx=Math.max(0,Math.min(tex.info.width-1,Math.floor(u*tex.info.width))),ty=Math.max(0,Math.min(tex.info.height-1,Math.floor(v*tex.info.height)));
     const ti=(ty*tex.info.width+tx)*4;
     color=[...tex.data.subarray(ti,ti+4)];if(color[3]<128)continue;
    }
    depth[index]=z;for(let i=0;i<3;i++)buf[index*4+i]=Math.round(color[i]*shade);buf[index*4+3]=255;
   }
  }
 }
 return sharp(buf,{raw:{width:w,height:h,channels:4}}).png().toBuffer();
}
function label(set){
 return set.id==='myriad_sovereign'?'萬象至尊':set.id==='training'?'見習訓練護甲':names['first_job_series.yichederrpg.'+set.id] || names['job_armor_series.yichederrpg.'+set.id] || set.id;
}
async function sheet(selected,columns,cellW,cellH,file,pair){
 const rows=Math.ceil(selected.length/columns),width=columns*cellW,height=90+rows*cellH+35;
 const svg=[`<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}"><rect width="100%" height="100%" fill="#0b121d"/><g font-family="Microsoft JhengHei, sans-serif"><text x="24" y="35" font-size="23" fill="#e0edf5">護甲造型重整 · ${version}</text><text x="24" y="63" font-size="14" fill="#8fa7bc">實際烘焙幾何與既有貼圖 · 中性人台 · 離線預覽（非遊戲驗收）</text>`];
 const overlays=[];
 for(let i=0;i<selected.length;i++){
  const set=selected[i],x=i%columns*cellW,y=90+Math.floor(i/columns)*cellH;
  svg.push(`<rect x="${x+5}" y="${y}" width="${cellW-10}" height="${cellH-8}" rx="10" fill="#182330"/><text x="${x+15}" y="${y+cellH-44}" font-size="17" fill="#e6e9df">${escape(label(set))}</text><text x="${x+15}" y="${y+cellH-23}" font-size="10" fill="#8fa7bc">${set.id}</text>`);
  const w=pair?Math.floor((cellW-10)/2):cellW-10,h=cellH-62;
  overlays.push({input:await render(set,w,h,.4),left:x+5,top:y});
  if(pair)overlays.push({input:await render(set,w,h,Math.PI+.4),left:x+5+w,top:y});
 }
 svg.push(`<text x="24" y="${height-12}" font-size="12" fill="#8fa7bc">保留各套配色；訓練裝採灰模示意（遊戲沿用原版鐵甲貼圖）。前／後視角僅供造型檢查。</text></g></svg>`);
 await sharp(Buffer.from(svg.join(''))).composite(overlays).png().toFile(file);
 console.log(file);
}
if(process.argv[1] && path.resolve(process.argv[1])===fileURLToPath(import.meta.url)) {
const wanted=['warrior_dragonbone','assassin_bloodshadow','hunter_thunderfeather','spirit_gunner_starcaliber','mage_heavenbook','shadow_dancer_eclipse','archmage_astral','myriad_sovereign'];
await sheet(wanted.map(id=>sets.find(s=>s.id===id)),4,400,380,`build/reports/armor-${version}-preview.png`,true);
await sheet(sets,5,250,330,`build/reports/armor-${version}-all.png`,false);

const previousPath='build/reports/named-armor-geometry-1.1.152.json';
if(fs.existsSync(previousPath)){
 const previous=JSON.parse(fs.readFileSync(previousPath));
 const ids=['warrior_dragonbone','assassin_bloodshadow','hunter_thunderfeather','spirit_gunner_starcaliber','mage_heavenbook','myriad_sovereign'];
 const width=1500,height=1000,overlays=[];
 const svg=[`<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}"><rect width="100%" height="100%" fill="#0b121d"/><g font-family="Microsoft JhengHei,sans-serif"><text x="24" y="35" font-size="25" fill="#e0edf5">護甲輪廓對照 · 1.1.152 → ${version}</text><text x="24" y="65" font-size="15" fill="#a9bdcb">兩版使用相同臉部標記、光照、角度與比例；人台五官僅供預覽，非護甲貼圖。</text>`];
 for(let i=0;i<ids.length;i++){
  const old=previous.find(s=>s.id===ids[i]),now=sets.find(s=>s.id===ids[i]),x=i%3*500,y=85+Math.floor(i/3)*440;
  svg.push(`<rect x="${x+5}" y="${y}" width="490" height="430" rx="10" fill="#182330"/><text x="${x+18}" y="${y+27}" font-size="19" fill="#e6e9df">${escape(label(now))}</text><text x="${x+58}" y="${y+412}" font-size="16" fill="#9eafbd">1.1.152 舊版</text><text x="${x+296}" y="${y+412}" font-size="16" fill="#86dbc2">${version} 新版</text>`);
  overlays.push({input:await render(old,245,365,.4),left:x+5,top:y+30},{input:await render(now,245,365,.4),left:x+250,top:y+30});
 }
 svg.push('<text x="24" y="987" font-size="14" fill="#a9bdcb">實際模型與既有貼圖的離線渲染；未啟動 runClient，遊戲內動作仍待驗收。</text></g></svg>');
 const file=`build/reports/armor-${version}-comparison.png`;
 await sharp(Buffer.from(svg.join(''))).composite(overlays).png().toFile(file);console.log(file);
}
}
