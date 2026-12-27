// Editable 64px indexed atlases: material tiles, not single-pixel color sampling.
const colors={
 '0':[24,31,40],'1':[41,51,63],'2':[65,78,92],'3':[100,115,131],'4':[147,163,179],'5':[199,210,217],
 N:[16,19,25],A:[41,78,102],C:[88,191,201],E:[77,183,121],G:[61,112,68],Q:[40,105,103],
 R:[69,44,28],M:[116,72,39],T:[148,100,52],L:[196,134,77],I:[173,164,138],V:[50,32,72],
 P:[116,64,176],H:[189,99,182],Y:[201,157,61],W:[220,229,227],F:[132,45,42],O:[194,142,53]
};
const roles=['metal','dark','wood','edge','glow','leather','gold','rune','steel'];
export function equipmentTheme(id){
 if(/blood/.test(id))return ['F','R','H','F'];
 if(/venom|miasma/.test(id))return ['G','R','E','E'];
 if(/pyro/.test(id))return ['O','R','Y','O'];
 if(/thunder/.test(id))return ['A','V','Y','Y'];
 if(/frost/.test(id))return ['4','A','W','C'];
 if(/shadow|nightcrow|soulbreaker/.test(id))return ['2','V','P','P'];
 if(/void|phantom|rift_judicator/.test(id))return ['V','V','H','P'];
 if(/dawn|heaven|tribulation/.test(id))return ['I','R','W','Y'];
 if(/tempest|abyss/.test(id))return ['Q','A','C','C'];
 if(/astral|arcane|starfall/.test(id))return ['A','V','H','C'];
 return ['3','R','I','C'];
}
export function equipmentPalette(id){
 const t=equipmentTheme(id),base=[t[0],'1','T','5',t[3],t[1],'Y',t[3],t[0]];
 return Object.fromEntries(roles.map((r,i)=>{const x=i%4*16,y=Math.floor(i/4)*16;
  return[r,{uv:[(x+2)/4,(y+2)/4,(x+14)/4,(y+14)/4],rgb:colors[base[i]]}];}));
}
export function equipmentAtlas(id){
 const t=equipmentTheme(id),pixels=Array.from({length:64},()=>Array(64).fill('0'));
 for(let i=0;i<roles.length;i++)for(let y=0;y<16;y++)for(let x=0;x<16;x++){
  const X=Math.max(2,Math.min(13,x)),Y=Math.max(2,Math.min(13,y));let c;
  switch(roles[i]){
   case 'metal':c=Y===2?'4':Y===13?'2':X===3&&Y<8?'5':t[0];break;
   case 'dark':c=X===2||Y===2?'3':Y===13?'0':'1';break;
   case 'wood':c=X===2?'L':X===13?'R':(X+Math.floor(Y/4))%5===0?'M':'T';break;
   case 'edge':c=X<4?'W':X<7?'5':X<11?'4':'3';break;
   case 'glow':c=Math.abs(X-7.5)+Math.abs(Y-7.5)<3?'W':X+Y<12?t[2]:t[3];break;
   case 'leather':c=(X+Y*2)%7===0?'I':Y===2?'M':t[1];break;
   case 'gold':c=Y<4?'I':Y>11?'M':'Y';break;
   case 'rune':c=(X===7&&Y>3&&Y<12)||(Y===5&&X>4&&X<11)||(Y===10&&X>5&&X<10)?t[3]:t[1];break;
   // Continuous longitudinal sheen: no repeated horizontal bands along a blade.
   case 'steel':c=X===2?'4':X===13?'2':X===3?'3':t[0];break;
  }
  pixels[Math.floor(i/4)*16+y][i%4*16+x]=c;
 }
 return pixels.map(r=>r.join('')).join('\n')+'\n';
}
