// Original 32px Minecraft item art. Ink, fibres, tears and folds are pixels on
// paper, not raised cuboids. These three declared stationery families are explicit.
const palette={'.':'00000000',o:'FF594434',d:'FF9B7951',s:'FFC09A64',p:'FFE4C995',l:'FFF3DFB4',h:'FFFFEDC9',f:'FFD5B580',i:'FF514B40',j:'FF817158',r:'FF9D403A',R:'FFD07651',b:'FF335F77',B:'FF6493A0',g:'FF506A44',G:'FF839965',v:'FF655277',V:'FF9C83AA',t:'FF3D7773',T:'FF72ACA0',k:'FFBD863C',K:'FFE3B95B',w:'FFCDC9AF'};
function canvas(){
 const a=Array.from({length:32},()=>Array(32).fill('.'));
 const put=(x,y,c)=>{if(x>=0&&y>=0&&x<32&&y<32)a[y][x]=c;};
 const rect=(x,y,w,h,c)=>{for(let Y=y;Y<y+h;Y++)for(let X=x;X<x+w;X++)put(X,Y,c);};
 const line=(x0,y0,x1,y1,c)=>{const n=Math.max(Math.abs(x1-x0),Math.abs(y1-y0));for(let q=0;q<=n;q++)put(Math.round(x0+(x1-x0)*q/(n||1)),Math.round(y0+(y1-y0)*q/(n||1)),c);};
 const poly=(points,c)=>{for(let y=0;y<32;y++)for(let x=0;x<32;x++){let inside=false;for(let n=0,m=points.length-1;n<points.length;m=n++){const [X,Y]=points[n],[M,N]=points[m];if((Y>y+.5)!==(N>y+.5)&&x+.5<(M-X)*(y+.5-Y)/(N-Y)+X)inside=!inside;}if(inside)put(x,y,c);}};
 const paper=(points,seed=0)=>{poly(points,'p');const mask=a.map(row=>row.map(c=>c==='p'));for(let y=0;y<32;y++)for(let x=0;x<32;x++)if(mask[y][x]){
  const inside=(X,Y)=>mask[Y]?.[X]||false;
  if(!inside(x+1,y)||!inside(x,y+1))put(x,y,'d');
  else if(!inside(x-1,y)||!inside(x,y-1))put(x,y,'h');
  else{const n=(x*19+y*37+seed*13)%43;put(x,y,n<4?'f':n<8?'l':n===9?'s':'p');}
 }};
 const stamp=(rows,x,y,c)=>rows.forEach((row,dy)=>[...row].forEach((s,dx)=>{if(s!==' ')put(x+dx,y+dy,c);}));
 const text=(x,y,length,seed=0,c='j')=>{for(let n=0;n<length;n++)if((n+seed)%5!==3)put(x+n,y,c);};
 return {a,put,rect,line,poly,paper,stamp,text};
}
const symbols={
 warrior:['       ##','      ###','     ### ','    ###  ','   ###   ','# ###    ',' ###     ','#####    ',' # ##    ','##  #    '],
 assassin:['      #  ','     ##  ','    ##   ','   ##    ','  ##     ',' ###     ','#####    ','  #      ',' ##      '],
 hunter:['  ##     ',' #  #    ',' #   #   ',' #    #  ','#########',' #    # #',' #   #   ',' #  #    ','  ##     '],
 mage:['   ###   ','  # # #  ','   ###   ','    #    ','    #    ','    #    ','   ##    ','   #     ','   #     ','  ##     '],
 spirit_gunner:['  #######','#########','####   ##','  ###    ','  ###    ','  ##     ',' ###     '],
 common:['## ## ## ','#  #  #  ','## ## ## ','         ','### #### ',' #  #  # ','### ## # ','         ','## ###   ']
};
export const paperPixelDesigns={};
function finish(id,family,concept,c){
 const rows=c.a.map(r=>r.join(''));
 paperPixelDesigns[id]={family,theme:'vanilla_pixels',version:'1.1.171',materialScheme:'ink_on_fibrous_paper',concept,generated:true,spriteSize:32,texture:rows.join('\n')+'\n',palette,model:{parent:'minecraft:item/generated',textures:{layer0:'yichederrpg:item/remaining_surface/'+id}}};
}
// Different tears and missing corners per discipline; related skill pages share a paper language only.
const pages=[
 ['warrior','r',[[6,3],[24,3],[27,7],[26,13],[24,14],[26,17],[25,28],[20,27],[18,30],[14,28],[11,29],[5,26],[5,17],[3,15],[5,13]],'近戰技能殘頁：磨破羊皮紙、朱砂劍術圖與手寫註記'],
 ['assassin','v',[[8,2],[25,5],[25,11],[22,13],[24,14],[23,27],[19,26],[17,29],[13,26],[7,27],[7,20],[5,18],[6,10]],'刺殺技能殘頁：窄長缺角密箋、匕首圖、紫墨與刀痕'],
 ['hunter','g',[[5,5],[20,3],[24,4],[27,6],[25,12],[27,14],[26,24],[23,24],[23,27],[14,28],[12,26],[5,27],[4,21],[6,18],[4,12]],'射擊技能殘頁：弓箭手札、草綠墨跡與不規則毛邊'],
 ['mage','b',[[7,2],[21,2],[27,8],[26,18],[24,19],[25,22],[24,29],[18,27],[16,29],[7,28],[4,24],[6,20],[5,9]],'魔導技能殘頁：折角泛黃術式紙、靛藍法杖圖與術文'],
 ['spirit_gunner','t',[[4,6],[10,4],[17,5],[20,3],[27,5],[27,23],[24,24],[25,28],[16,27],[12,29],[8,27],[4,28],[5,18],[3,16]],'靈槍技能殘頁：橫向槍械剖面墨稿、青色能源註記與破邊'],
 ['common','i',[[6,3],[25,3],[25,8],[23,10],[25,12],[26,26],[23,28],[19,26],[16,29],[12,27],[8,28],[4,24],[6,22],[5,14]],'通用技能殘頁：殘缺古籍頁、縱向手寫字與紅色藏書章']
];
pages.forEach(([key,ink,shape,concept],i)=>{
 const c=canvas();c.paper(shape,i);c.text(9,7,12,i,ink);c.stamp(symbols[key],10,10,ink);
 c.text(8,22,14,i);c.text(8,24,10,i+2);c.text(9,26,7,i+3);
 c.rect(21,21,3,3,'r');c.put(22,22,'p');
 c.line(7,9,7,19,'f');c.put(6,11,'d');c.put(6,17,'d');
 if(key==='warrior'){c.put(17,10,'R');c.put(16,11,'R');c.put(15,12,'R');}
 if(key==='mage'){c.poly([[21,2],[27,8],[21,8]],'f');c.line(21,3,21,7,'h');c.put(13,11,'B');}
 if(key==='assassin'){c.line(19,15,21,18,'d');c.line(20,15,22,18,'l');}
 if(key==='hunter'){c.line(10,19,21,9,'f');c.put(18,14,'G');}
 if(key==='spirit_gunner'){c.line(10,19,22,19,'j');c.line(10,18,10,20,'t');c.line(22,18,22,20,'t');c.put(14,11,'T');}
 finish(key+'_skill_page','class_skill_pages',concept,c);
});
{
 const c=canvas();c.paper([[7,3],[24,5],[26,27],[5,29]],1);c.paper([[5,5],[25,5],[25,27],[5,27]],3);
 c.poly([[5,5],[15,16],[25,5]],'f');c.line(5,6,15,16,'d');c.line(24,6,15,16,'l');
 c.poly([[5,27],[14,18],[25,27]],'s');c.line(6,26,14,18,'l');c.text(8,23,13,1,'j');
 c.rect(11,13,9,7,'v');c.rect(13,12,5,9,'v');c.stamp([' ### ','#   #','   # ','  #  ','     ','  #  '],13,13,'K');
 finish('random_skill_page_pack','skill_page_packs','隨機殘頁包：封口紙袋、三角折痕與紫蠟問號封印',c);
}
{
 const c=canvas();c.paper([[4,8],[25,5],[28,25],[7,28]],4);c.paper([[5,5],[23,4],[26,24],[7,26]],6);c.paper([[7,3],[23,3],[24,24],[8,25]],1);
 for(let y=6;y<23;y+=3)c.text(10,y,10,y,'j');
 c.rect(5,13,22,5,'r');c.line(6,13,25,13,'R');c.line(8,15,24,15,'k');c.rect(14,14,4,3,'K');
 c.line(14,18,10,23,'r');c.line(17,18,21,22,'r');
 finish('sp_skill_page_pack','skill_page_packs','SP 殘頁包：參差紙束、朱紅布帶、黃銅束扣與垂落繫帶',c);
}
{
 const c=canvas();c.paper([[4,9],[8,5],[25,5],[28,9],[27,27],[5,27]],7);
 c.poly([[5,9],[15,18],[27,9],[24,5],[8,5]],'l');c.line(5,9,15,18,'f');c.line(15,18,27,9,'d');
 c.rect(6,21,20,4,'b');c.line(7,21,25,21,'B');c.text(10,25,12,3,'j');
 c.stamp(['  ###  ',' ##### ','#######',' ##### ','  ###  '],13,14,'b');c.put(16,15,'B');c.put(16,17,'h');
 finish('mp_skill_page_pack','skill_page_packs','MP 殘頁包：寬型折封信袋、藍墨封口與水滴蠟章',c);
}
{
 const c=canvas();c.paper([[3,10],[8,4],[23,4],[27,9],[27,27],[4,28]],2);c.paper([[7,2],[22,3],[24,19],[6,19]],3);
 c.text(10,5,9,2);c.stamp(symbols.warrior,10,7,'j');
 c.poly([[4,12],[12,14],[16,19],[24,13],[28,11],[27,28],[5,29]],'s');c.line(5,13,16,20,'l');c.line(16,20,27,12,'d');
 c.rect(15,11,2,18,'g');c.line(14,12,14,27,'G');c.rect(20,23,5,3,'p');c.text(21,24,3,0,'i');
 finish('class_skill_page_pack','skill_page_packs','武器類型殘頁包：開口分類紙夾、露出的劍術頁與綠色繩結',c);
}
{
 const c=canvas();c.paper([[6,2],[24,2],[26,4],[26,12],[24,14],[26,16],[26,27],[24,29],[6,29],[4,27],[4,16],[6,14],[4,12],[4,4]],2);
 c.rect(7,4,16,3,'r');c.line(7,7,22,7,'k');
 c.stamp(['###########',' ######### ','   #####   ','    ###    ','   #####   ',' ######### '],9,10,'i');c.line(9,10,18,10,'j');
 c.text(8,18,15,0,'r');for(let x=7;x<24;x+=3)c.put(x,21,'d');c.text(8,24,14,1,'i');c.text(10,26,10,2,'j');
 finish('enhancement_ticket','enhancement_ticket','裝備強化票券：直式紅頭硬紙工票、鐵砧墨印與下方可撕票根',c);
}
{
 const c=canvas();c.paper([[3,7],[27,7],[29,9],[29,13],[27,15],[29,17],[29,23],[3,23],[1,21],[1,17],[3,15],[1,13],[1,9]],4);
 c.rect(3,9,4,12,'g');c.line(3,9,6,9,'G');for(let y=9;y<22;y+=3)c.put(9,y,'d');
 c.stamp([' ####### ','##     ##','#########','#   #   #','#   #   #','#########'],13,10,'g');c.line(14,10,18,10,'G');
 c.text(12,18,14,0,'i');c.text(12,20,9,2,'j');c.rect(24,18,2,3,'r');
 finish('supply_ticket','supply_ticket','物資兌換票券：橫式綠邊糧票、貨箱印章、左側打孔票根',c);
}
{
 const c=canvas();c.paper([[2,6],[28,6],[30,8],[30,25],[2,25],[1,23],[1,8]],6);
 c.rect(3,8,25,3,'r');c.line(3,8,27,8,'R');c.text(5,9,19,0,'h');
 c.rect(3,13,9,8,'k');c.rect(4,14,7,6,'w');c.line(5,19,10,14,'j');c.line(4,18,9,13,'l');
 c.stamp(['###  #  ###','# # ##    #','# #  #  ###','# #  #  #  ','### ### ###'],14,14,'b');
 c.text(5,23,20,1,'j');for(let y=12;y<23;y+=3)c.put(27,y,'d');
 finish('mai_lottery','mai_lottery','麥樂透彩券：紅色抬頭、銀灰刮獎塗層、藍色號碼與流水票碼',c);
}
