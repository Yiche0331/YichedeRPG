import fs from 'node:fs';
import {createRequire} from 'node:module';
import {renderSurface} from './render-firearm-surfaces.mjs';
const sharp=createRequire(import.meta.url)(process.env.SHARP_MODULE||'sharp');
const rows=JSON.parse(fs.readFileSync('build/reports/remaining-visuals.json'));
const lang=JSON.parse(fs.readFileSync('build/resources/main/assets/yichederrpg/lang/zh_tw.json'));
// Descriptive preview labels for resource aliases that do not have independently registered translations.
for(const [id,name]of Object.entries({skill_book_starburst_stream:'星爆氣流斬技能書',broken_alchemy_formula:'破損丹方',pill_guard_jade:'護丹玉',potato_starch_gel:'馬鈴薯澱粉膠',hub_barrier_anchor:'結界錨',psynergy_turret:'靈能弩塔',psynergy_teleport_array:'靈能傳送陣',barrier_dew:'結界露',hub_barrier_upgrade_core:'結界擴充核心',spirit_tide_shard:'靈潮碎片'}))lang['item.yichederrpg.'+id]??=name;
const {version,counts}=JSON.parse(fs.readFileSync('scripts/remaining-remake-manifest.json'));
const root='build/resources/main/assets/yichederrpg',out=`build/reports/remaining-${version}`;fs.mkdirSync(out,{recursive:true});
const textures=new Map();
const load=name=>sharp(`${root}/textures/${name}.png`).ensureAlpha().raw().toBuffer({resolveWithObject:true});
for(const r of rows){
 if(!r.parent){textures.set(r.id,await load((r.materialScheme==='facility'?'block/functional/':'item/remaining_surface/')+r.id));continue;}
 const slots=r.materials??JSON.parse(fs.readFileSync(`${root}/models/${r.parent}.json`)).textures,materials=new Map();
 for(const [slot,path] of Object.entries(slots))if(!path.startsWith('#'))materials.set('#'+slot,await load(path.slice('yichederrpg:'.length)));
 textures.set(r.id,materials);
}
const escape=s=>s.replaceAll('&','&amp;').replaceAll('<','&lt;');
const sheets=[];
for(const batch of [3,4,5,6,7]){
 const selected=rows.filter(r=>r.batch===batch);
 for(let page=0;page<Math.ceil(selected.length/20);page++)for(const mode of ['color','rear','silhouette']){
  const entries=selected.slice(page*20,page*20+20),width=1600,height=90+Math.ceil(entries.length/5)*290,layers=[],labels=[];
  for(const [i,r]of entries.entries()){
   const x=i%5*320,y=90+Math.floor(i/5)*290;
   const block=r.block||r.scope==='inventory_only',angle=mode==='rear'?2.7:block?-.7:-.3;
   let faces=r.faces;if(block){const a=.35;faces=faces.map(f=>({...f,vertices:f.vertices.map(([x,y,z,...uv])=>[x,8+(y-8)*Math.cos(a)+(z-8)*Math.sin(a),8-(y-8)*Math.sin(a)+(z-8)*Math.cos(a),...uv])}));}
   let pixels;
   if(r.generated){const t=textures.get(r.id);let sprite=sharp(t.data,{raw:{width:16,height:16,channels:4}});if(mode==='rear')sprite=sprite.flop();pixels=await sprite.resize(225,225,{kernel:'nearest'}).extend({left:32,right:33,top:0,bottom:0,background:'#00000000'}).raw().toBuffer();}
   else pixels=renderSurface(faces,textures.get(r.id),290,225,{angle});
   if(mode==='silhouette')for(let p=0;p<pixels.length;p+=4)if(pixels[p+3])pixels[p]=pixels[p+1]=pixels[p+2]=235;
   layers.push({input:await sharp(pixels,{raw:{width:290,height:225,channels:4}}).png().toBuffer(),left:x+15,top:y+54});
   labels.push(`<rect x="${x+3}" y="${y+3}" width="314" height="282" rx="5" fill="none" stroke="#40535d"/><text x="${x+10}" y="${y+25}" font-size="17">${escape(lang['item.yichederrpg.'+r.id]||lang['block.yichederrpg.'+r.id]||r.id)}</text><text x="${x+10}" y="${y+44}" font-size="10">${r.id}</text>`);
  }
  layers.push({input:Buffer.from(`<svg width="${width}" height="${height}"><g font-family="Microsoft JhengHei,sans-serif" fill="#e5edf0"><text x="18" y="34" font-size="25">材質與造型修訂 · ${version} · 類別 ${batch} / ${page+1} · ${mode}</text><text x="18" y="66" font-size="15">原生模型／像素蛋與實際貼圖離線預覽；各格獨立縮放，非遊戲截圖。</text>${labels.join('')}</g></svg>`),left:0,top:0});
  const file=`batch-${batch}-${page+1}-${mode}.png`;await sharp({create:{width,height,channels:4,background:'#172630'}}).composite(layers).png().toFile(out+'/'+file);sheets.push(file);
 }
}
fs.writeFileSync(out+'/index.html',`<!doctype html><html lang="zh-Hant"><meta charset="utf-8"><title>${version} 已重製物品總覽</title><style>body{background:#172630;color:#e5edf0;font:18px sans-serif;margin:24px}img{width:100%;max-width:1600px}details{margin:24px 0}a{color:#8ee3e9}</style><h1>${version} · ${rows.filter(r=>!r.generated).length} 件原生模型＋${rows.filter(r=>r.generated).length} 件像素物品</h1><p>歷次重製結果總覽，本版修訂 ${rows.filter(r=>r.version===version).length} 件。另有 ${counts.reviewedPreserved} 件保留項目。非遊戲截圖；尚需玩家實機與外觀驗收。</p>${sheets.filter(s=>s.endsWith('-color.png')).map(s=>`<section><h2>${s.replace('-color.png','')}</h2><img loading="lazy" src="${s}"><details><summary>背面與輪廓</summary><img loading="lazy" src="${s.replace('-color','-rear')}"><img loading="lazy" src="${s.replace('-color','-silhouette')}"></details></section>`).join('')}</html>`);
console.log(`Rendered ${rows.length} native meshes / ${sheets.length} contact sheets to ${out}`);
