// Executes the arithmetic/drawing subset of the actual Java screen sources against
// a rectangle/text recorder. No game bootstrap, world, window or invented layout.
import fs from 'node:fs';
import assert from 'node:assert/strict';
const base='src/main/java/com/yichede/yichederrpg/';
const screens=['SpiritStoneGrindingTable','HerbEssenceExtractor','SpiritEnergyFurnace','PsynergyCompressor','SpiritStoneLiquefier','SpiritOreWasher'];
const lang=JSON.parse(fs.readFileSync('src/main/resources/assets/yichederrpg/lang/zh_tw.json'));
const common=fs.readFileSync(base+'client/gui/SpiritWorkshopScreen.java','utf8');
function method(src,name){const m=new RegExp('(?:void|Component|int) '+name+'\\(([^)]*)\\)\\s*\\{').exec(src);assert(m,'missing method '+name);let start=m.index+m[0].length,end=start,d=1;for(;d;end++){if(src[end]==='{')d++;if(src[end]==='}')d--;}return {args:m[1].split(',').map(x=>x.trim().split(/\s+/).at(-1)).join(','),body:src.slice(start,end-1)};}
function js(src){return src.replace(/for\(int side:new int\[\]\{([^}]+)\}\)/g,'for(const side of [$1])').replace(/\bint\s+/g,'let ').replace(/\bfloat\s+/g,'let ');}
function constants(src){return [...src.matchAll(/(?:private|protected|public) static final int ([^;]+);/g)].map(m=>'const '+m[1]+';').join('\n');}
const escapes=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;');
let totalRects=0;const panels=[];
for(const name of screens){
 const source=fs.readFileSync(base+'client/gui/screen/'+name+'Screen.java','utf8');
 const [w,h]=source.match(/super\(menu, inventory, title, (\d+), (\d+)\)/).slice(1).map(Number);
 assert(source.includes('extends SpiritWorkshopScreen<'));
 const rects=[],texts=[],font={width:s=>[...String(s)].reduce((n,c)=>n+(c.charCodeAt(0)>127?9:6),0)};
 const g={fill:(x,y,X,Y,color)=>{assert([x,y,X,Y].every(Number.isFinite),name+' finite rectangle');assert(x>=0&&y>=0&&X<=w&&Y<=h&&X>=x&&Y>=y,name+' rectangle bounds '+[x,y,X,Y]);rects.push({x,y,w:X-x,h:Y-y,color:'#'+(color>>>0).toString(16).slice(-6)});},drawString:(_,text,x,y,color)=>{texts.push({text:String(text),x,y,color:'#'+(color>>>0).toString(16).slice(-6)});}};
 const menu=new Proxy({}, {get:(_,key)=>key==='capacity'?()=>name==='SpiritOreWasher'?16000:250000:key==='amount'?()=>125000:key==='water'||key==='spirit'?()=>8000:key==='status'?()=>1:width=>Math.floor(width*.6)});
 const Component={literal:s=>String(s),translatable:k=>lang[k]||({'block.minecraft.water':'水'}[k])||k};
 // Java inherited helpers resolve constants in the declaring class, not the subclass.
 const scopeBase=s=>s.replace(/\b(PANEL|PANEL_DARK|SLOT_BG)\b/g,'BASE_$1');
 const localConstants=constants(source),baseConstants=scopeBase(constants(common));
 const helpers=['drawWorkshopBackdrop','drawPanel','drawSlot','drawBar','drawTank','drawProgressBar','drawEnergyBar','drawFuelFlame','drawCentered'];
 const helperCode=helpers.map(n=>{const m=method(common,n);return `function ${n}(${m.args}){${scopeBase(js(m.body))}}`;}).join('\n')+
  'function drawPlayerInventorySlots(g,x,y,rows=3){for(let r=0;r<rows;r++)for(let c=0;c<9;c++)drawSlot(g,x+c*18,y+r*18);}';
 const bg=method(source,'renderBg'),labels=method(source,'renderLabels');
 const dependencies={};
 if(name==='SpiritOreWasher'){
  const menuSource=fs.readFileSync(base+'menu/SpiritOreWasherMenu.java','utf8');
  dependencies.SpiritOreWasherMenu=Object.fromEntries([...menuSource.matchAll(/public static final int (\w+) = (\d+);/g)].map(m=>[m[1],Number(m[2])]));
 }
 dependencies.SpiritStoneLiquefierBlockEntity={STATUS_WORKING:1};
 const title=lang['block.yichederrpg.'+name.replace(/[A-Z]/g,(c,i)=>(i?'_':'')+c.toLowerCase())]||name;
 new Function('g','graphics','font','menu','Component','title',...Object.keys(dependencies),`
 const leftPos=0,topPos=0,imageWidth=${w},imageHeight=${h},playerInventoryTitle='物品欄';
 const mouseX=-1,mouseY=-1,partialTick=0;
 ${baseConstants}${localConstants}${helperCode}
 function statusText(){return '運作中';}function statusColor(){return 0xFF7FE0AF;}
 {${js(bg.body)}}{${js(labels.body)}}
 `)(g,g,font,menu,Component,title,...Object.values(dependencies));
 totalRects+=rects.length;panels.push({name,title,w,h,rects,texts});
}
fs.writeFileSync('build/reports/spirit-workshop-ui.json',JSON.stringify(panels));
const width=1550,height=760;
let svg=`<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}"><rect width="100%" height="100%" fill="#0d1d1d"/><g font-family="Microsoft JhengHei,sans-serif"><text x="18" y="28" fill="#e2eee5" font-size="21">六台工坊介面 · 實際繪製程式座標檢查（非遊戲截圖）</text><text x="18" y="52" fill="#aac5b9" font-size="13">示例數值；文字使用系統字型。原生按鈕／物品與懸停提示須在遊戲內驗收。</text>`;
panels.forEach((p,i)=>{const scale=1.2,x=12+(i%3)*515,y=85+Math.floor(i/3)*330;svg+=`<g transform="translate(${x},${y}) scale(${scale})">`;
 for(const r of p.rects)svg+=`<rect x="${r.x}" y="${r.y}" width="${r.w}" height="${r.h}" fill="${r.color}"/>`;
 for(const t of p.texts)svg+=`<text x="${t.x}" y="${t.y+8}" fill="${t.color}" font-size="9">${escapes(t.text)}</text>`;
 svg+='</g>';});svg+='</g></svg>';
fs.writeFileSync('build/reports/spirit-workshop-1.1.157-ui.svg',svg);
console.log(`PASS: six production renderBg/renderLabels sources, ${totalRects} in-bounds rectangles; exported offline UI drawing preview`);
