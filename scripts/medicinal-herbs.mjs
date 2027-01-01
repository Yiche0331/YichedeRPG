// Hand-authored 32px sprites, in Minecraft's 0..16 model space. No image library at build time.
// A crop and its own harvested item constitute one series. Each species draws independent
// botanical structures, side views and growth landmarks; no palette-swapping of plant models.
import fs from 'node:fs';
import assert from 'node:assert/strict';

const plants = [];
const tone = (letters, colors) => {
  const values = colors.split(' ');
  assert.equal(letters.length, values.length);
  return Object.fromEntries([...letters].map((k,i)=>[k,'FF'+values[i]]));
};
const green = tone('abcde','143531 206249 409959 95cc59 e2f984');
const jade = tone('abcde','0d3440 156356 1fa283 4edfa7 c4ffe5');
const frost = tone('abcde','152746 235b78 2990ac 62d8dc c1fcf4');
const fern = tone('abcde','192741 20526a 368885 57c895 bcee9f');
const gold = tone('klmno','732940 c0522f f39138 ffd15a fff5b9');
const twig = tone('uvwxy','302236 633942 9d6250 d99c62 f4d790');
const P = (...colors) => Object.assign({'.':'00000000'},twig,gold,...colors);
const iris = tone('fghij','31245b 613898 a259ce d68fff fde3fd');
const sun = tone('fghij','661f37 b53628 ef6029 ffad32 fff58a');
const blue = tone('fghij','1d2b69 3355b3 5297ee 8febff efffff');
const coral = tone('fghij','5b1c3b a72749 e93151 ff8168 fff1b0');

// Bresenham strokes, stepped silhouettes and colour bands. Coordinates are pixel centres.
function canvas(){
  const grid=Array.from({length:32},()=>Array(32).fill('.'));
  function dot(c,x,y,r=0){
    x=Math.round(x);y=Math.round(y);
    for(let j=y-r;j<=y+r;j++)for(let i=x-r;i<=x+r;i++){
      if(j>=0&&j<32&&i>=0&&i<32)grid[j][i]=c;
    }
  }
  function line(c,...pts){
    for(let k=0;k<pts.length-2;k+=2){
      const [x,y,X,Y]=pts.slice(k,k+4);
      const n=Math.max(1,Math.abs(X-x),Math.abs(Y-y));
      for(let i=0;i<=n;i++)dot(c,x+(X-x)*i/n,y+(Y-y)*i/n);
    }
  }
  function stem(colors,...pts){
    for(const [dx,dy]of [[-1,0],[1,0],[0,1],[0,-1]])line(colors[0],...pts.map((p,i)=>p+(i%2?dy:dx)));
    line(colors[1],...pts);
    for(let i=0;i<pts.length;i+=2)dot(colors[2],pts[i],pts[i+1]);
  }
  function fill(c,...pts){
    const ys=pts.filter((v,i)=>i%2);
    for(let y=Math.min(...ys);y<=Math.max(...ys);y++){
      const xs=[];
      for(let i=0;i<pts.length;i+=2){
        const x=pts[i],a=pts[i+1],X=pts[(i+2)%pts.length],b=pts[(i+3)%pts.length];
        if((a<=y&&y<b)||(b<=y&&y<a))xs.push(x+((y-a)*(X-x))/(b-a));
      }
      xs.sort((a,b)=>a-b);
      for(let i=1;i<xs.length;i+=2)line(c,Math.round(xs[i-1]),y,Math.round(xs[i]),y);
    }
    line(c,...pts,...pts.slice(0,2));
  }
  function stamp(x,y,...rows){
    for(let j=0;j<rows.length;j++)for(let i=0;i<rows[j].length;i++)if(rows[j][i]!=='.')dot(rows[j][i],x+i,y+j);
  }
  function leaf(colors,x,y,tx,ty,w=3,bend=0){
    const [rim,back,main,lit,vein]=colors,dx=tx-x,dy=ty-y,d=Math.hypot(dx,dy)||1;
    const at=(t,h)=>[Math.round(x+dx*t-dy*(h+Math.sin(t*Math.PI)*bend)/d),Math.round(y+dy*t+dx*(h+Math.sin(t*Math.PI)*bend)/d)];
    const s=dx<0?-1:1;
    fill(rim,x,y,...at(.28,-w*.84*s),...at(.55,-w*s),...at(.8,-w*.55*s),tx,ty,...at(.61,w*.8*s),...at(.35,w*s));
    fill(back,...at(.13,0),...at(.28,(.9-w)*s),...at(.55,(.9-w)*s),...at(.9,0),...at(.4,(w-.9)*s));
    line(main,...at(.24,0),...at(.55,-.5*s),...at(.86,0));
    line(lit,...at(.2,0),...at(.46,(1-w)*s),...at(.62,(1-w)*.86*s),...at(.82,0));
    line(vein,...at(.42,0),...at(.66,0));
  }
  return {grid,dot,line,stem,fill,stamp,leaf};
}
const growth=[6,10,14,18,21,24,27,32];
function species(id,concept,palette,draw,form){
  const stages=[];
  for(let age=0;age<8;age++){
    const main=canvas(),side=canvas(),crown=canvas();
    draw(main,age,false,crown);
    if(age===7)draw(side,age,true,canvas());
    stages.push({main:main.grid,side:side.grid,crown:crown.grid});
  }
  plants.push({id,concept,palette,stages,form});
}

// Crimson bracts grow in pairs; the two smaller thorn buds only flush at harvest.
species('bloodbud_herb','血芽草：有刺的深綠鋸葉，成熟時主芽裂出亮紅芯與兩枚側芽。',P(green,coral),({stem,line,leaf,stamp,dot},a,side,top)=>{
  const y=[29,26,23,21,18,15,12,10][a];
  stem('afh',16,31,15,26,16,y);
  if(a===0)stamp(12,26,'..af...','..gh..a','..fiacb','ab.fdc.','.acfba.','..afa..');
  if(a>0)leaf('abcde',16,30,side?10:6,27,2,-1);
  if(a>1)leaf('abcde',16,28,side?22:27,23,2,1);
  if(a>2)leaf('abcde',16,26,side?8:3,19,3,1);
  if(a>3){
    leaf('abcde',16,24,side?24:28,16,3,-1);
    line('g',16,24,21,22,22,19);line('h',17,23,21,21);
    line('g',15,25,10,23,8,21);
  }
  if(a>=5&&!side){
    stem('fgi',16,22,10,17,7,15);stem('fgh',16,19,22,15,25,13);
    line('f',12,19,11,15);line('f',20,15,20,12);
    for(const [x,z]of [[4,10],[22,8]])stamp(x,z,...(a===7?
      ['..ff...','.fihf..','fgjihf.','fhihhf.','afgggf.','.afffa.','..aba..']:
      ['.......','..a....','.aga...','.bhba..','..aba..','...a...']));
  }
  if(a===7){
    stamp(10,1,'......f......','.....fhf.....','..f..fif..f..','..fgfhihfghf.','..fhiijhghf..',
      '.fhiijjihhhf.','.fhjjiihhhgf.','fghiiihhghhgf','fghhhhlhghhgf','.fghhmlhghgf.',
      '..fgghhgfgf..','..afggggfa...','...abffba....','....aba......');
    top.stamp(4,5,'.........fgff..........','........fghigff........','......ffghhhghf........',
      '...fffghhiijhggfff.....','..fghhhhiinnihhhggf....','.fhhhhiiiiooihhhgggf...',
      '..fggghihijjihgggff....','...ffghhihhihhhff......','.....ffggfhgggf........','.......ff.fggf.........','...........ff..........');
  }else if(a>=4){
    stamp(13,y-5,'...f...','..fgf..','.fgihf.','afhhgfa','abfgfba','.abbba.','...a...');
  }else{line('g',15,y,16,y-2);dot('i',16,y-2);}
},[15.5,15.75,14,8,7,7.72,10.85,6,5]);

// A bent neck carrying a pendant, scalloped flower. Dew appears below the open bell.
species('manadew_flower','魔露花：青藍彎頸下垂鐘花，花唇托著透明感的藍色露珠。',P(jade,blue),({stem,line,leaf,fill,stamp,dot},a,side)=>{
  if(a===0){stamp(12,26,'.....b.','....bdc','bb..be.','cdbac..','.acda..','..ab...');return;}
  const tip=[29,25,22,19,15,11,8,4][a],k=side?15:20;
  stem('acd',16,31,14,Math.max(tip+1,25),side?15:11,Math.max(tip,18),side?16:11,tip+2,side?16:14,tip,k,tip+1);
  leaf('abcde',15,30,side?19:22,Math.max(31-a,25),a<2?1:2,-1);
  if(a>1)leaf('abcde',14,28,side?8:4,24,2.5,1);
  if(a>2)leaf('abcde',14,25,side?23:25,21,3,-1);
  if(a>3&&!side)leaf('abcde',12,19,4,14,2.5,.5);
  if(a>4)leaf('abcde',side?16:11,tip+5,side?22:5,tip-1,2,-1);
  if(a===7){
    stamp(k-7,tip,'.....abca......','....abccba.....','...abdddcba....','...bcceecdb....',
      '..bddejjeddba..','..cejjeeeedca..','.bdeeieeieddb..','.ceeiidiiiddcb.','bdeiidcdiidcddb',
      'eeidchghdihgiie','diaafgggfaafgid','a.....i.......a');
    stamp(k-3,tip+11,'...i...','..gig..','..ijh..','.hjjih.','ghiihgg','ghihhgf','.ghhgf.','..fgf..');
    dot('j',k+4,tip+13);dot('i',k-4,tip+16);
  }else if(a>=4){
    const y=tip+1;
    stamp(k-2,y,'..a..','.bcb.','bdeeb','bdidb','.chc.','..b..');
    if(a===6)dot('i',k,y+6);
  }else{line('c',k-2,tip,k,tip-1);dot('e',k,tip-1);}
},[15.5,16,14,13,8]);

// Tapering, swept blades. Plumes bend with the stalk, rather than forming a radial flower.
species('windbreath_herb','風息草：順風彎曲的長葉與側向羽穗，成熟時穗頭泛白。',P(fern,tone('fghij','18595c 339b83 70dfab b0ffd2 f7ffe8')),({stem,leaf,line,stamp},a,side)=>{
  const y=32-growth[a],x=side?19:24;
  stem('bcd',16,31,15,29,side?15:13,Math.min(30,y+14),side?16:16,y+7>31?30:y+7,x-3,y+3);
  leaf('abcde',15,31,Math.max(4,13-a*2),Math.max(11,y+3),a<2?1:2,-1.5);
  if(a>0)leaf('abcde',16,31,side?21:Math.min(29,21+a),Math.max(17,y+2),2.1,1.5);
  if(a>2)leaf('bcdhi',15,31,side?11:8,Math.max(6,y+1),2.2,-3);
  if(a>3)leaf('abcde',17,30,side?26:29,10+Math.floor(y*.5),2.7,-2.1);
  if(a>4)leaf('bcdhi',14,27,side?12:16,Math.max(5,y+1),2.4,-3.8);
  if(a>5)leaf('abcde',16,31,side?10:1,21,2,3);
  if(a===7){
    stamp(x-8,1,'..........hiij','.......ghiij.','.....ggijj...','...ghiijih...','..ghjihi...','..ihhig....',
      '.ghihh....','fhgif.....','fih.......','fg........','g.........');
    line('h',x-9,13,x-4,6,x+3,2);
    if(!side)stamp(22,10,'.....gj','...ghi','.gihig','giihg.','hgig..','ghg...','b.....');
  }
},[16,16,14,15,14]);

species('spiritroot_herb','靈髓根：乳白分岔的參根、細長根鬚與頂部一簇朱紅小果。',P(green,tone('fghij','5c3035 995642 dba665 f5d994 fff6d4'),tone('pqr','982643 e44545 ffab5a')),({stem,leaf,line,stamp,dot},a,side)=>{
  const tip=[29,26,22,19,15,11,8,5][a],base=Math.max(18,tip+4);
  stem('acd',15,a<3?31:base+1,16,base,14,tip+4,16,tip);
  if(a>=3)stem('fhi',16,base+2,16,base+5,14,28,16,31);
  leaf('abcde',15,tip+3,side?10:Math.max(4,12-a*2),tip-1,Math.min(3,a+1),1);
  if(a>0)leaf('abcde',15,tip+4,side?22:Math.min(28,20+a*2),tip,Math.min(a+1,3),-1);
  if(a>=3){
    if(!side)leaf('abcde',15,tip+4,7,tip+8,2.6,1);
    leaf('abcde',16,tip+5,side?21:24,tip+9,2.5,-1);
    stamp(13,base-1,'..ff..','.ghig.','ghjihg','giiihf','ghhhgf','.ghgf.','..f...');
  }
  if(a>=5){
    stem('fhi',15,22,11,26,12,28);line('h',11,26,8,28,8,30);
    line('g',16,23,18,26,17,29);line('i',17,23,19,27,18,31);
    if(!side)line('g',17,21,22,23,24,27);
  }
  if(a===7){
    stamp(12,1,'...pq....','.pqrrpq..','pqrrpqrqp','.qpqqpqp.','..ppapp..','....a....');
    stamp(12,14,'...ff....','..ghhg...','.gijjhg..','.hjihggf.','fhhiiiig.','ghhhihgf.',
      '.gijihgf.','.hijihhgf','ghhghhig.','fggfgghf.','.f...fg..');
    line('h',13,19,9,21,6,25,3,26);line('i',6,25,6,28,4,29);
    line('i',19,20,23,21,25,24,28,24);line('h',25,24,25,28);
    line('g',13,22,9,25,8,31);line('j',12,25,10,29);
    line('h',19,23,22,27,23,31);dot('j',21,26);
  }
},[15,15.5,13,8,8]);

// A tiered bracket fungus with amber rings and pale gills, not a red flower on a green stem.
species('embercap_fungus','赤焰芝：赤金年輪沿扇形菌蓋擴散，成熟時長出第二層靈芝。',P(sun),({stem,stamp,line,fill},a,side,top)=>{
  const y=[30,28,25,22,20,17,13,9][a];
  const cap=(x,z,w)=>{
    for(let j=-4;j<=3;j++){
      const dx=Math.max(1,Math.round(w*[.35,.67,.84,.98,1,.94,.72,.36][j+4]));
      line('ffghihvf'[j+4],x-dx,z+j,x+dx,z+j);
      if(j===1)line('n',x-dx+2,z+j,x+dx-2,z+j);
      if(j===-2)line('m',x-dx+2,z+j,x+1,z+j);
      if(j===2)for(let k=x-dx+1;k<x+dx;k+=3)line('y',k,z+j,k+1,z+j);
    }
    line('j',x-w+1,z,x-w+3,z-1,x-2,z-1);line('g',x-2,z,x+1,z,x+3,z-1);
  };
  if(a<2){stamp(12,27-a*3,...(a?['...ff...','..fhif..','.ghihgf.','fhiihggf','gnyynnng','.ffxwf..','..vyxv..','..uwvu..']:['...ff...','..fhgf..','.gihhhg.','..fxyf..','..uwvu..']));return;}
  stem('vxy',15,31,17,26,16,y+5,side?17:13,y+2);
  stem('uwx',17,31,19,26,17,y+4);
  cap(side?16:14,y,a+3);
  if(a>4){
    stem('uwx',18,27,side?14:22,y+9);cap(side?12:23,y+7,a===7?7:4);
    line('x',15,30,12,30,9,31);
  }
  if(a===7){
    stem('uwx',17,29,side?20:11,27,side?21:9,23);cap(side?21:8,23,6);
    line('j',4,9,5,8,8,8);line('h',12,5,16,4,19,5);
    line('i',9,6,12,5,16,5);line('o',18,16,20,15,23,15);
    for(const [i,c] of [...'fnhgilmhgf'].entries()){
      for(let v=-11+i;v<=11-i;v++){
        const w=Math.round((14-i)*Math.sqrt(1-(v/(11.1-i))**2));
        top.line(c,15-w,15+v,15+w,15+v);
      }
    }
    top.line('o',5,10,9,7,13,6);
    top.fill('.',15,17,12,22,5,27,29,29,23,22);
    top.line('j',9,23,13,20,15,17,21,22);
    top.line('h',21,9,24,11,25,14);top.line('g',8,13,13,10,19,10);
    top.line('i',7,13,11,10,15,8);top.line('o',18,6,22,8,24,10);
  }
},[16,15,14,10,9,7.1,10.75,10.5,8.5]);

// A low lotus on floating blue-green pads. At maturity the top view has distinct radial petals.
species('frostlotus_flower','玄霜蓮：低矮蓮座、摺疊霜瓣和金蕊，俯視也可分辨開花。',P(frost,blue),({stem,line,leaf,stamp,fill},a,side,top)=>{
  const y=[29,27,25,24,21,19,16,13][a],w=3+a*1.45;
  stem('abc',16,31,15,y);
  leaf('abcde',16,31,Math.round(16-w),Math.max(24,29-a),1+Math.min(a/2,2.8),1);
  if(a>0)leaf('abcde',16,30,Math.round(17+w),26,Math.min(4,a),-1);
  if(a>2){
    leaf('abcde',16,29,side?5:2,29,2,-.7);leaf('abcde',16,30,side?26:29,30,2,.7);
    leaf('fghij',16,y+3,15,y-5,Math.min(a-1,4));
  }
  if(a>4){
    leaf('fghij',16,y+6,9,y-3,3,-1);leaf('fghij',16,y+6,22,y-4,3,1);
    line('i',14,y+7,15,y+3,18,y+6);
  }
  if(a===7){
    leaf('fghij',15,22,11,4,4,1);leaf('fghij',16,21,21,5,4,-1);leaf('ghijj',16,22,16,1,4,0);
    leaf('fghij',16,22,side?6:2,10,4,1);leaf('fghij',17,22,side?26:29,10,4,-1);
    stamp(11,12,'....o.....','..nonmnm..','.mnnononl.','..lmnml...','...kml....');
    leaf('ghijj',16,23,7,13,4,.7);leaf('ghijj',17,23,24,12,4,-1);
    leaf('ghijj',16,25,16,15,3,-.6);
    for(let ring=0;ring<2;ring++)for(let n=0;n<8;n++){
      const t=(n+ring*.5)*Math.PI/4,r=14-ring*5;
      top.leaf(ring?'ghijj':'fghij',16,16,16+Math.round(Math.cos(t)*r),16+Math.round(Math.sin(t)*r),4);
    }
    top.stamp(12,12,'..mnnm..','.mnonom.','mnnononm','nonmmnon','mnnmnnnm','.lmonnl.','..llll..');
  }
},[16,13.5,15,6,7,8,6.8,13,13]);

// Purple blades with erratic golden midribs and three branching electric whiskers.
species('thundervein_herb','雷紋草：鋸齒紫葉包覆折線金脈，成熟時岔梢亮起冰藍色。',P(iris,fern,tone('pqr','409ee2 6ef3fa f6ffef')),({stem,line,leaf,fill,stamp},a,side)=>{
  const t=[28,25,22,19,16,13,9,5][a];
  stem('fhi',15,31,16,Math.min(28,t+8),13,t+4,16,t);
  if(a>0)leaf('abcde',16,30,side?8:4,24,2.5,-1);
  if(a>1)leaf('fghij',16,31,side?24:28,21,3,1);
  if(a>2){
    leaf('fghij',16,29,side?10:6,t+1,3,-1);
    line('m',15,28,10,Math.round((t+27)/2),12,Math.round((t+24)/2),side?10:7,t+4);
  }
  if(a>3){
    leaf('fghij',17,28,side?21:26,t-1,3,1.6);
    line('n',17,26,22,20,20,20,side?21:25,t+2);
    line('g',14,23,14,18,11,18,16,t+2);
  }
  if(a>4)line('n',16,25,17,21,14,21,16,16,14,16,16,t);
  if(a===7){
    line('h',16,19,20,11,17,11,19,5);line('o',15,18,19,10,16,10,18,4);
    line('q',16,6,20,1,20,4,23,2);line('r',18,3,20,1);
    line('p',8,11,4,10,6,9,2,5);line('q',4,8,2,5,2,8);
    line('q',24,10,29,6,26,6,28,3);stamp(10,9,'..n..','.non.','..m..');
    line('n',11,16,6,13,8,12,5,9);
  }
},[15.3,16,14,14,11]);

// A folded night leaf: its silver rim and negative space suggest a crescent without a floating icon.
species('moonshade_leaf','月影葉：墨藍捲葉沿著銀色葉脈向內環抱，留出月牙形缺口。',P(frost,tone('fghij','19183d 37316b 615bb2 aaa8f2 f7eefe')),({leaf,stem,line,fill,stamp},a,side)=>{
  const y=[29,26,23,20,17,14,10,6][a],s=side?3:0;
  stem('abh',16,31,18,Math.max(y+3,24),12+s,y+2);
  leaf('fghij',16,30,Math.max(5,12-a*2),Math.max(20,y-1),Math.min(a+1,3.5),-1);
  if(a>0)leaf('abcde',17,30,26-s,Math.max(21,y),2.5,1.1);
  if(a>=3)leaf('fghij',17,24,8+s,y-3,4,-2.6);
  if(a>=4)leaf('abcde',16,26,24-s,y+2,3,2.3);
  if(a===7){
    fill('f',17,1,10+s,3,5+s,10,6+s,16,11,21,18,22,25-s,18,29-s,11,22-s,14,16,13,13+s,8);
    fill('g',15,3,10+s,5,6+s,11,8+s,17,14,20,21,20,26-s,14,21-s,15,15,14,12+s,9);
    fill('h',15,3,9+s,9,10+s,14,16,18,22,18,25-s,15,19,16,13+s,13,12+s,9);
    line('j',16,2,13+s,5,11+s,10,13+s,14,19,17,24-s,15,28-s,12);
    line('i',11+s,7,8+s,10,7+s,14);line('i',13,16,12,19);line('c',15,19,18,21);
    line('i',21,18,25-s,16);
  }
},[15,15.75,15,-12,-10]);

// Sunward asymmetric flower disk. The buds remain closed until age 7.
species('sunflare_blossom','日焰花：琥珀花盤與向外翻捲的橙金花瓣，下方是寬大的鋸齒葉。',P(green,sun),({stem,line,leaf,stamp,dot},a,side,top)=>{
  const y=[29,26,23,20,17,15,13,11][a];
  stem('acd',16,31,16,Math.max(26,y),14,Math.min(27,y+9),16,y);
  leaf('abcde',16,31,Math.max(4,12-2*a),Math.max(22,y-1),Math.min(4,a+1),1);
  if(a>1)leaf('abcde',16,29,side?22:28,Math.max(18,y),3.8,-2);
  if(a>2){
    leaf('abcde',15,25,side?9:3,17,3,1);
    stamp(12,y-3,'...aba...','..abmba..','.abcmlba.','.acmlhca.','..bcccb..','...aba...');
    if(a===6)stamp(12,y-5,'...fgf...','..ghihg..','.ghiijhg.','..hiihh..');
  }
  if(a===7){
    const disk=(ctx,cy,sx,sy)=>{
      for(let i=0;i<13;i++){
        const t=i*2*Math.PI/13,r=10+(i%3);
        const x=Math.round(16+sx*r*Math.cos(t)),z=Math.round(cy+sy*r*Math.sin(t));
        ctx.leaf(i%2?'fghij':'ghijn',16,cy,x,z,2.8,1.3);
      }
      ctx.stamp(11,cy-4,'...fggff...','.ffmonnmf..','.fmnimmmnf.','fnmkmlmlmf.',
          'fmmlklkmng.','flmkmkmmmf.','.glmllmnf..','..flmmff...','...ffff....');
      ctx.dot('o',14,cy-2);ctx.dot('n',18,cy+1);
    };
    disk({leaf,stamp,dot},11,side?.86:1,.86);disk(top,15,1,.93);
  }
},[16,16,15,12,10,8,10.15,10,5]);

// Low, crooked ginger-like rhizome with ochre bands and vertically pleated leaves.
species('earthmarrow_root','地髓根：土金色橫生塊根、節理和三簇捲葉，與靈髓根的細參鬚區分。',P(green,tone('fghij','39232b 724137 a85827 dc8a36 ffc967')),({stem,line,leaf,stamp,fill},a,side,top)=>{
  const y=[30,27,23,20,16,12,9,4][a];
  stem('gcx',16,31,16,Math.min(29,y+6),13,y);
  if(a>=1)leaf('abcde',16,28,side?9:4,Math.min(y,25),Math.min(4,a+1),1.3);
  if(a>=2)leaf('abcde',16,27,side?22:25,y-2,3.8,-2);
  if(a>=4){
    leaf('abcde',17,24,14,y-1,3,-.9);leaf('abcde',16,26,side?8:3,17,3.5,-.5);
    leaf('abcde',18,23,side?23:29,13,2.7,-1.7);
  }
  function knot(x,z){
    stamp(x,z,'..fffff...','.fgijjhf..','fhiiyjihf.','fijhhiiihf','ghhiiihhhf',
      'ghiiiigghf','.gghhhggf.','..fffff...');
  }
  if(a>=3)knot(11,24);else stamp(12,27,'..ff..','.fhjf.','fhijhf','fhgggf','.ffff.');
  if(a>=5){knot(side?10:6,24);knot(side?14:18,21);}
  if(a===7){
    knot(side?12:2,20);knot(12,19);knot(side?16:21,23);
    if(!side)line('x',6,27,5,30,3,31);line('w',12,28,11,31);line('i',20,27,20,31);
    line('n',14,22,16,21,18,21);if(!side)line('o',23,26,25,25);
    top.leaf('abcde',16,17,3,11,4);top.leaf('abcde',15,18,26,9,5);top.leaf('abcde',14,16,28,21,4);top.leaf('abcde',16,16,6,24,4);
  }
},[16,14,15,-13,-11,8,4.45,9,7]);

species('jadeheart_herb','玉心草：厚實的翠玉匙葉層層環抱，成熟後頂部雙葉舒展，現出淡金色葉心。',P(jade,tone('fghij','104749 0a826c 22c69a 73ebac e3ffb4')),({stem,stamp,leaf,line},a,side,top)=>{
  const y=[30,26,23,19,16,13,10,7][a];
  if(a===0){stamp(11,26,'...fhhf...','f..fihf..f','cc..gf..cc','.bdggggdb.','..affffa..','....ba....');return;}
  stem('acd',16,31,15,Math.min(29,y+5),16,y);
  for(let i=0;i<Math.min(3,1+Math.floor(a/2));i++){
    const j=Math.min(29,y+4+i*6),w=Math.min(13,4+a+i);
    leaf('abcde',16,j+2,side?8:16-w,j-4,Math.min(a+1,4),-.9);
    leaf('afghi',16,j+1,side?23:16+w,j-5,Math.min(a+1,4),1.2);
  }
  if(a>=3)leaf('fghij',15,y+6,15,y-3,3.6,0);
  if(a===7){
    stamp(6,2,'....ffff....ffff....','..fgiiigf..fgiiigf..','.fgiijjihffhiijjigf.',
      '.fijjihhgffghhhiihf.','fghjihhggfhggghhihgf','fghihhggfhifggghhhgf',
      '.fghhggfhjnihfgghgf.','..fghgfhjoojihfghf..','...fgfhjnonhjifgf...','....fghijniihggf....',
      '.....fghijihggf.....','......fgihhggf......','.......fahhaf.......','........fggf........','.........ff.........');
    for(let i=0;i<6;i++){
      const t=i*Math.PI/3;top.leaf('fghij',16,15,16+Math.round(13*Math.cos(t)),15+Math.round(13*Math.sin(t)),4.5,-2);
    }
    top.stamp(13,12,'..hi..','.hjjh.','hjonjh','hjnoih','.hiih.','..hh..');
  }
},[15.5,15,14,9,7,8,9.55,8,7]);

species('soulbloom_orchid','魂蘭：長弧花梗上交錯垂落的紫白蝶形蘭，花唇有一點金色。',P(frost,iris,tone('pqr','803769 d75897 ffaadb')),({stem,leaf,line,stamp},a,side)=>{
  const y=[28,26,23,20,16,11,7,4][a],x=side?16:21;
  if(a===0){stamp(12,26,'a.....b.','db...bc.','.ec.cd..','..hcda..','...bh...','...ab...');return;}
  stem('bch',16,31,13,Math.min(30,y+16),11,Math.min(30,y+9),14,y+3,x,y);
  leaf('abcde',16,31,side?9:3,Math.max(16,y-1),Math.min(a+1,2.5),-1.4);
  if(a>0)leaf('abcde',16,31,side?21:28,Math.max(14,y+1),2.4,-2.9);
  if(a>2)leaf('bcdde',15,30,9,Math.max(14,y-2),2.1,3.4);
  if(a>4){
    line('b',12,y+9,8,y+7,5,y+10);line('h',11,y+10,8,y+8,5,y+11);
    line('h',14,y+5,21,y+6,24,y+9);
    stamp(4,y+9,'.gh.','ghih','.gh.');stamp(23,y+8,'.gh.','ghi.','gh..');
  }
  if(a===7){
    stem('cde',13,22,11,16,12,11,16,6,x,5);
    stem('cde',12,13,9,11,side?11:6,15);
    stem('chj',13,10,18,9,side?19:24,14);
    const flower=(x,y)=>stamp(x-5,y-4,'.....g.....','.gh.gig.hg.','ghihijhihig','gijjjrjjihg',
      '.ghijojihg.','..ggrnprg..','..hprrpgh..','....gpg....','.....g.....');
    flower(x,5);flower(side?19:24,14);flower(side?11:6,15);
    if(!side){line('h',13,20,18,22,19,23);stamp(18,22,'.g..','ghig','gjh.','.r..');}
  }else if(a>=3)stamp(x-2,y-2,'..g..','.ghg.','ghjhg','.ghg.','..f..');
},[16,16,14,16,12]);

// These are actual top views, not copies of a stem laid across the flower.
// x, height, width, depth and pitch describe the attachment to that species' stem.
const foliage={
  manadew_flower:[7.4,3.15,9.5,8,-6,({leaf,line})=>{
    leaf('abcde',16,16,3,11,4,-1);leaf('abcde',16,16,10,28,4,1);
    leaf('abcde',15,16,29,17,4.5,-3);line('d',14,17,18,14);
  }],
  windbreath_herb:[8,3.6,11,10,-9,({leaf,line})=>{
    leaf('abcde',14,16,29,4,2.5,-3);leaf('bcdhi',14,16,29,15,2.5,-3);
    leaf('abcde',14,16,24,29,2.5,-2);leaf('abcde',15,16,4,24,2.5,-2);
    leaf('bcdhi',13,17,5,5,2.5,-1.5);line('h',18,10,22,7,25,6);
  }],
  spiritroot_herb:[7.6,10.3,11,9,9,({leaf,stamp})=>{
    for(const [x,y]of [[14,2],[3,11],[27,8],[25,23],[10,27]])leaf('abcde',16,15,x,y,3.5,1.2);
    stamp(13,12,'..qr...','.qrqqp.','pqrqprq','.pqpqp.','..ppp..');
  }],
  thundervein_herb:[8,3.15,10,9,5,({leaf,line})=>{
    leaf('fghij',16,17,10,1,3,2);leaf('fghij',16,17,30,11,3,-2);
    leaf('fghij',16,17,5,26,3,-2);leaf('abcde',16,17,24,29,3,1);
    line('n',10,22,17,15,15,15,21,12,20,10,25,9);line('i',15,13,13,7,13,5);
  }],
  moonshade_leaf:[8.15,4.1,10,7,-6,({leaf,line,fill})=>{
    leaf('fghij',16,19,26,8,4,3);leaf('fghij',16,19,4,6,5,3);
    fill('g',5,10,7,21,16,26,24,22,28,13,20,18,15,19);
    line('j',5,8,9,16,16,20,21,19,27,14);line('i',10,20,13,22,17,23);
  }],
  soulbloom_orchid:[7.45,3.15,9.5,8,-5,({leaf,stamp})=>{
    leaf('abcde',15,17,6,3,2.4,-3);leaf('abcde',15,17,3,21,2.5,-2);
    leaf('abcde',16,17,26,28,2,1);leaf('abcde',15,17,28,10,2.5,-2);leaf('abcde',15,17,10,29,2,-2);
  }]
};

for(const p of plants){
  const detail=foliage[p.id];
  if(!detail)continue;
  const top=canvas();
  detail[5](top);
  p.stages[7].crown=top.grid;
  p.form.push(...detail.slice(0,5));
}
const root='src/main/resources/assets/yichederrpg/models', source='src/main/texture_sources/block/herbs';
const round=n=>Number(n.toFixed(3));
function card(name,texture,width,height,turn,side=false){
  const min=round(8-width/2),max=round(8+width/2),y=round(height-1);
  const face=reverse=>({texture:'#'+texture,uv:reverse?[16,0,0,16]:[0,0,16,16]});
  return {
    name, from:side?[8,-1,min]:[min,-1,8],to:side?[8,y,max]:[max,y,8],
    rotation:{axis:'y',angle:turn,origin:[8,-1,8]},
    faces:side?{east:face(true),west:face(false)}:{south:face(false),north:face(true)}
  };
}
const shapes=['bush','bell','swept','roots','cap','rosette','fork','fan','disc','mound','shrine','wisp'];
function modelFor(p,age){
  const [width,height,depth,yaw,turn,x,y,w,d,pitch=0]=p.form;
  const mature=age===7;
  const tex='yichederrpg:block/herbs/'+p.id+'/';
  const textures={particle:'#crop',crop:tex+age};
  const elements=[card(p.id,'crop',width,height,yaw)];
  elements.push(card('profile',mature?'side':'crop',depth,height,turn,true));
  if(mature)textures.side=tex+'side';
  if(mature && w){
    textures.crown=tex+'crown';
    elements.push({name:'crown',from:[x-w/2,y,8-d/2],to:[x+w/2,y,8+d/2],
      ...(pitch?{rotation:{axis:'x',angle:pitch,origin:[x,y,8]}}:{}),
      faces:{up:{texture:'#crown',uv:[0,0,16,16]},down:{texture:'#crown',uv:[0,16,16,0]}}});
  }
  return {ambientocclusion:false,render_type:'minecraft:cutout',textures,elements};
}
function itemFor(p){
  const [,h,,yaw,turn,,,,,pitch=0]=p.form;
  // Look parallel to the two extra cards: no thin horizontal/vertical seams at 16 px.
  const rad=Math.PI/180;
  const tilt=round(Math.atan(-Math.cos(turn*rad)*Math.tan(pitch*rad))/rad);
  const front=[tilt,-turn,0];
  const pose=(rotation,y,s,z=0,x=0)=>({rotation,translation:[x,round(y),z],scale:[s,s,s]});
  const y=(18-h)/2;
  return {parent:'yichederrpg:block/'+p.id+'_stage7',gui_light:'front',display:{
    gui:pose(front,y,.95),
    // Minecraft mirrors display rotations but not the baked, species-specific card orientation.
    firstperson_righthand:pose([-12,-29-yaw,-5],3.18+y*.4,.385,-3.35,-.55),
    firstperson_lefthand:pose([-12,-29+yaw,-5],3.18+y*.4,.385,-3.35,-.55),
    thirdperson_righthand:pose([80,-12-yaw,2],2.5+y*.3,.39),
    thirdperson_lefthand:pose([80,-12+yaw,2],2.5+y*.3,.39),
    ground:pose([0,12,-7],3.45,.36),
    fixed:pose([-tilt,180-turn,0],y,.88),
    on_shelf:pose([-tilt,180-turn,0],y-.65,.84)
  }};
}

const json=value=>JSON.stringify(value,null,2)+'\n';
export const herbs=new Map();
export function sources(){
  const files=new Map();
  for(const [i,p] of plants.entries()){
    const id=p.id, folder=source+'/'+id+'/';
    const model=root+'/block/'+id,ref='yichederrpg:block/'+id;
    const form=modelFor(p,7),sprout=modelFor(p,0);
    files.set(folder+'herb.palette.json',json(p.palette));
    files.set(model+'.json',json(sprout));
    files.set(model+'_'+shapes[i]+'.json',json(form));
    files.set(root+'/item/'+id+'.json',json(itemFor(p)));
    function paint(key,grid){
      for(const row of grid)for(const c of row)assert(Object.hasOwn(p.palette,c),id+' unknown pigment '+c);
      files.set(folder+key+'.txt',grid.map(row=>row.join('')).join('\n')+'\n');
    }
    for(const [age,s] of p.stages.entries()){
      paint(age,s.main);
      const variant=age===7?{parent:ref+'_'+shapes[i]}:{parent:ref,textures:{crop:'yichederrpg:block/herbs/'+id+'/'+age}};
      files.set(model+'_stage'+age+'.json',JSON.stringify(variant)+'\n');
    }
    paint('side',p.stages[7].side);
    if(form.textures.crown)paint('crown',p.stages[7].crown);
  }
  return files;
}
for(const p of plants){
  herbs.set(p.id,{family:p.id,theme:'medicinal_garden',version:'1.1.208',
    concept:p.concept,parent:'block/'+p.id+'_stage7',elements:modelFor(p,7).elements.length});
}

export function checkHerbs(){
  for(const [file,value] of sources()){
    assert.equal(fs.readFileSync(file,'utf8').replaceAll('\r\n','\n'),value,file+' differs from herb artwork');
  }
}
