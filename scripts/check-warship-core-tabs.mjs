// Production panel/label/slot arithmetic with offline font estimates; not Minecraft rendering.
import fs from 'node:fs';
import assert from 'node:assert/strict';
const base='src/main/java/com/yichede/yichederrpg/warship/';
const source=fs.readFileSync(base+'client/WarshipCoreScreen.java','utf8');
const layout=fs.readFileSync(base+'WarshipCoreLayout.java','utf8');
const menuSource=fs.readFileSync(base+'WarshipCoreMenu.java','utf8');
const core=fs.readFileSync(base+'WarshipCoreBlockEntity.java','utf8');
const dims=Object.fromEntries([...layout.matchAll(/public static final int (\w+) = (\d+);/g)].map(m=>[m[1],+m[2]]));
const data=Object.fromEntries([...core.matchAll(/(DATA_\w+) = (\d+)/g)].map(m=>[m[1],+m[2]]));
function method(name){const m=new RegExp('void '+name+'\\([^)]*\\)\\s*\\{').exec(source);assert(m,name);let a=m.index+m[0].length,b=a,d=1;for(;d;b++){if(source[b]==='{')d++;if(source[b]==='}')d--;}return source.slice(a,b-1);}
const js=s=>s.replace(/\bint\s+/g,'let ').replaceAll('.toLowerCase(Locale.ROOT)','.toLowerCase()');
for(const key of ['SLOT_X','FUEL_Y','INVENTORY_Y','HOTBAR_Y'])assert(menuSource.includes('WarshipCoreLayout.'+key));
assert(menuSource.includes('return tab == 1 && slotIndex < activeFuelSlots()'));
assert(source.includes('font.plainSubstrByWidth')&&source.includes('graphics.renderTooltip(font, hint.text'));
const overlap=(a,b)=>a.x<b.x+b.w&&a.x+a.w>b.x&&a.y<b.y+b.h&&a.y+a.h>b.y;
const statuses=[...fs.readFileSync(base+'WarshipScanResult.java','utf8').match(/public enum Status \{([^}]+)/s)[1].matchAll(/\b[A-Z_]+\b/g)].map(m=>({name:()=>m[0]}));
const layers=['STRUCTURE','NAVIGATION','EQUIPMENT'].map(n=>({name:()=>n}));
const panels=[];
for(const locale of ['zh_tw','en_us'])for(const max of [false,true])for(let tab=0;tab<4;tab++){
 const lang=JSON.parse(fs.readFileSync('src/main/resources/assets/yichederrpg_warship/lang/'+locale+'.json','utf8'));
 const rects=[],texts=[],slots=[],buttons=[];
 const width=s=>[...s].reduce((n,c)=>n+(c.charCodeAt(0)>127?9:6),0),font={width};
 const label=(key,...args)=>{key='screen.yichederrpg.warship_core.'+key;assert(lang[key],key);let i=0;return lang[key].replace(/%s/g,()=>String(args[i++]));};
 const g={fill(x,y,X,Y,c){assert(x>=0&&y>=0&&X<=dims.WIDTH&&Y<=dims.HEIGHT&&X>=x&&Y>=y,'rectangle bounds');rects.push({x,y,w:X-x,h:Y-y,color:'#'+(c>>>0).toString(16).slice(-6)});},drawString(font,text,x,y,c){texts.push({x,y,w:width(text),h:9,text,color:'#'+(c>>>0).toString(16).slice(-6)});},drawCenteredString(font,text,x,y,c){this.drawString(font,text,x-width(text)/2,y,c);}};
 const telemetry=i=>({[data.DATA_STATE]:max?3:-1,[data.DATA_INTEGRITY]:max?2147483647:0,[data.DATA_MAX_INTEGRITY]:2147483647,[data.DATA_SHIELD]:max?500000:0,[data.DATA_MAX_SHIELD]:500000,[data.DATA_REPORT_COUNT]:max?128:0,[data.DATA_REPORT_INDEX]:max?127:0,[data.DATA_REPORT_STATUS]:max?15:-1,[data.DATA_REPORT_LAYER]:max?2:-1,[data.DATA_REPORT_BLOCK]:max?1:0,[data.DATA_REPORT_X]:-29999999,[data.DATA_REPORT_Y]:319,[data.DATA_REPORT_Z]:29999999,[data.DATA_USABLE_ENERGY]:max?2147483647:0,[data.DATA_FLIGHT_DRAW]:160,[data.DATA_BOOST_DRAW]:320,[data.DATA_SHIELD_DRAW]:800,[data.DATA_WEAPON_DRAW]:6000,[data.DATA_ENDURANCE]:max?9999999:-1})[i]??0;
 const values={activeFuelSlots:max?45:9,fluidAmount:max?2500000:0,fluidCapacity:max?2500000:500000,tankCount:max?8:0,rackCount:max?4:0,mass:max?32768:0,thrust:max?2147483647:0,requiredThrust:max?32768:0,engines:max?999:0,scanStatus:max?-2:0,tab};
 const menu={...Object.fromEntries(Object.entries(values).map(([k,v])=>[k,()=>v])),telemetry};
 const line=(g,t,x,y,w,c)=>{let v=t;while(width(v)>w-18&&width(t)>w)v=v.slice(0,-1);if(v!==t)v+='...';assert(width(v)<=w);g.drawString(font,v,x,y,c);};
 const bindings={...dims,...data,TEXT:0xffe4f8ff,GOLD:0xffffd77a,leftPos:0,topPos:0,imageWidth:dims.WIDTH,imageHeight:dims.HEIGHT,
 title:locale==='zh_tw'?'靈能戰艦核心':'Spirit Warship Core',playerInventoryTitle:locale==='zh_tw'?'物品欄':'Inventory',
 WarshipScanResult:{Status:{values:()=>statuses},Layer:{values:()=>layers}},WarshipOperationalRules:{reserve:mass=>Math.max(1,Math.floor(mass/4096))*600},
 net:{minecraft:{world:{level:{block:{Block:{stateById:()=>({getBlock:()=>({getName:()=>locale==='zh_tw'?'靈能軌道主砲':'Spirit Railgun'})})}}}}}},
 font,g,menu,label,line,left:(g,t,y)=>line(g,t,14,y,160,0xffe4f8ff),right:(g,t,y)=>line(g,t,dims.RIGHT_X,y,dims.RIGHT_WIDTH,0xffe4f8ff),
 slot:(g,x,y,active)=>{slots.push({x:x-1,y:y-1,w:18,h:18});new Function('g','x','y','active',method('slot'))(g,x,y,active);}};
 new Function(...Object.keys(bindings),'{'+js(method('renderBg'))+'}{'+js(method('renderLabels'))+'}')(...Object.values(bindings));
 for(let i=0;i<4;i++)buttons.push({x:10+i*86,y:26,w:82,h:18,text:label('tab.'+i)});
 for(const match of source.matchAll(/addAction\((\d+), ([^,]+), ([^,]+), "([^"]+)"\);/g)){
  const id=+match[1],visible=id<=1?tab===3:id===2?tab===2||tab===3:id===3?tab===1:id===4?tab===0:tab===2||tab===3;
  if(!visible)continue;
  const evaluate=expression=>new Function(...Object.keys(dims),'return '+expression)(...Object.values(dims));
  buttons.push({x:evaluate(match[2]),y:evaluate(match[3]),w:dims.BUTTON_WIDTH,h:dims.BUTTON_HEIGHT,text:label(match[4])});
 }
 assert.equal(slots.length,tab===1?81:36);
 for(const b of buttons){assert(b.x>=0&&b.y>=0&&b.x+b.w<=dims.WIDTH&&b.y+b.h<=dims.HEIGHT);assert(width(b.text)<=b.w-4,'button label: '+b.text);}
 for(let i=0;i<slots.length;i++)for(let j=i+1;j<slots.length;j++)assert(!overlap(slots[i],slots[j]),'slot overlap');
 for(const t of texts){assert(t.x>=0&&t.y>=0&&t.x+t.w<=dims.WIDTH&&t.y+t.h<=dims.HEIGHT,'text bounds: '+t.text);for(const r of [...slots,...buttons])assert(!overlap(t,r),'text/slot/button overlap: '+t.text);}
 for(let i=0;i<texts.length;i++)for(let j=i+1;j<texts.length;j++)assert(!overlap(texts[i],texts[j]),'text overlap');
 for(const b of buttons)for(const s of slots)assert(!overlap(b,s),'button/slot overlap');
 for(let i=0;i<buttons.length;i++)for(let j=i+1;j<buttons.length;j++)assert(!overlap(buttons[i],buttons[j]),'button overlap');
 panels.push({locale,max,tab,rects,texts,buttons});
}
fs.mkdirSync('build/reports',{recursive:true});
fs.writeFileSync('build/reports/warship-core-ui-1.1.184.json',JSON.stringify(panels,null,2));
const esc=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;');
let svg='<svg xmlns="http://www.w3.org/2000/svg" width="1480" height="1210"><rect width="100%" height="100%" fill="#091016"/><g font-family="Microsoft JhengHei,sans-serif"><text x="16" y="26" font-size="18" fill="white">1.1.184 核心四頁離線版面預覽（示例數據，非遊戲截圖）</text>';
panels.filter(p=>p.locale==='zh_tw'&&p.max).forEach((p,i)=>{svg+=`<g transform="translate(${12+i%2*740},${48+Math.floor(i/2)*580}) scale(2)">`;for(const r of p.rects)svg+=`<rect x="${r.x}" y="${r.y}" width="${r.w}" height="${r.h}" fill="${r.color}"/>`;for(const b of p.buttons)svg+=`<rect x="${b.x}" y="${b.y}" width="${b.w}" height="${b.h}" fill="#314653"/><text x="${b.x+b.w/2}" y="${b.y+12}" text-anchor="middle" font-size="9" fill="white">${esc(b.text)}</text>`;for(const t of p.texts)svg+=`<text x="${t.x}" y="${t.y+8}" font-size="9" fill="${t.color}">${esc(t.text)}</text>`;svg+='</g>';});
fs.writeFileSync('build/reports/warship-core-ui-1.1.184.svg',svg+'</g></svg>');
console.log('PASS: 16 bilingual production GUI arithmetic cases; four tabs; hidden fuel-slot policy; no slot/label/button overlap. Offline font estimates.');
