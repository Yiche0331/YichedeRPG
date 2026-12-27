// Editable indexed-pixel atlas, compiled by the project's existing generateIndexedTextures task.
// Every tile has a two-pixel gutter; UVs stay inside it to avoid neighboring-material bleed.
const colors={
 '0':[24,31,40],'1':[41,51,63],'2':[65,78,92],'3':[100,115,131],
 '4':[147,163,179],'5':[199,210,217],
 N:[16,19,25],A:[41,78,102],C:[88,191,201],E:[77,183,121],G:[61,112,68],
 Q:[40,105,103],R:[69,44,28],M:[116,72,39],T:[148,100,52],L:[196,134,77],
 I:[173,164,138],V:[50,32,72],P:[116,64,176],H:[189,99,182],Y:[201,157,61],W:[220,229,227]
};
const roles=['metal','dark','trim','edge','glow','rubber','inset','metal_top',
 'jade','copper','wood','rune','ivory','crystal','coil','seal'];
function theme(id){
 if(id==='starpath_spirit_gun')return ['V','P','H','H'];
 if(id==='spirit_revolver')return ['R','T','L','E'];
 if(id==='spirit_shotgun')return ['R','M','L','E'];
 if(id==='spirit_grenade_launcher')return ['R','T','Y','C'];
 if(id==='spirit_sniper')return ['A','3','5','C'];
 if(id==='spirit_machine_gun')return ['1','G','I','E'];
 if(id==='spirit_pistol')return ['1','2','4','E'];
 if(id==='spirit_smg')return ['1','A','C','C'];
 return ['1','2','3','E'];
}
export function firearmPalette(id){
 const t=theme(id),base=[t[1],'1',t[1],'4',t[3],'1','0',t[2],
 'Q','T','M','Y','I',t[3],'A','R'];
 return Object.fromEntries(roles.map((r,i)=>{const x=(i%4)*16,y=Math.floor(i/4)*16;
  return [r,{uv:[(x+2)/4,(y+2)/4,(x+14)/4,(y+14)/4],rgb:colors[base[i]]}];}));
}
export function firearmAtlas(id){
 const t=theme(id),pixels=Array.from({length:64},()=>Array(64).fill('0'));
 const row=(i,x,y,c)=>pixels[Math.floor(i/4)*16+y][i%4*16+x]=c;
 for(let i=0;i<roles.length;i++)for(let y=0;y<16;y++)for(let x=0;x<16;x++){
  const X=Math.max(2,Math.min(13,x)),Y=Math.max(2,Math.min(13,y));let c;
  switch(roles[i]){
   case 'metal': c=Y===2?t[2]:Y===13?t[0]:(Y===5&&X>9)||(Y===10&&X<4)?t[2]:t[1];break;
   case 'metal_top':c=Y===2?'5':Y===13?t[0]:(X+Y*3)%37===0?'5':t[2];break;
   case 'dark':c=Y===2?'3':Y===13?'0':Y===7&&X>5&&X<11?'1':'2';break;
   case 'trim':c=Y===2?t[2]:Y===13?t[0]:((Y===5||Y===9)&&X>4&&X<12)?t[0]:t[1];break;
   case 'edge':c=Y<4?'5':Y>11?'3':'4';break;
   case 'glow':c=(Math.abs(X-7.5)+Math.abs(Y-7.5)<4)?'W':t[3];break;
   case 'rubber':c=Y===2?'2':Y%4===0?'0':'1';break;
   case 'inset':c=(X===3||X===12||Y===3||Y===12)?'2':'0';break;
   case 'jade':c=X+Y<10?'E':X+Y>21?'A':(X===5&&Y<10)||(X===9&&Y>8)?'E':'Q';break;
   case 'copper':c=Y<4?'L':Y>11?'R':X===3?'Y':'T';break;
   case 'wood':c=(X===4&&Y<10)||(X===9&&Y>5)?'T':X===7&&Y>7?'R':'M';break;
   // Deliberate twelve-pixel seal strokes, not random noise or pretend text.
   case 'rune':c='1';if((Y===4&&X>=4&&X<=11)||(X===7&&Y>=4&&Y<=11)||
     (Y===7&&X>=5&&X<=10)||(Y===10&&X>=7&&X<=11)||(X===10&&Y>=8&&Y<=10))c='Y';break;
   case 'ivory':c=Y<4?'W':Y>11?'3':X===3?'5':'I';break;
   case 'crystal':c=X+Y<11?'W':X+Y<17?t[3]:id==='starpath_spirit_gun'?'P':'Q';break;
   case 'coil':c=Y%4===0?'Y':Y%4===1?'T':Y%4===2?'A':'0';break;
   case 'seal':c='R';if((X===3||X===12||Y===3||Y===12))c='T';
     if((X===7&&Y>=5&&Y<=10)||(Y===6&&X>=5&&X<=10)||(Y===9&&X>=7&&X<=10))c='L';break;
  }
  row(i,x,y,c);
 }
 return pixels.map(r=>r.join('')).join('\n')+'\n';
}
