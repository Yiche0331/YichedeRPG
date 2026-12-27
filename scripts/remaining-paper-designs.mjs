export const paperDesigns={};
const add=(id,family,theme,concept,build)=>paperDesigns[id]={family,theme,concept,build};
const pageSymbols={assassin:'blade',common:'star',hunter:'arrow',mage:'orbit',spirit_gunner:'bolt',warrior:'shield'};
for(const [i,[key,symbol]]of Object.entries(pageSymbols).entries())add(key+'_skill_page','class_skill_pages',key==='assassin'?'void':key==='mage'?'arcane':'heaven','同系列職業技能頁，薄紙、職業符記與頁腳索引',k=>{
 k.box('paper',8,8,8,7,10.6,.1,'paper');k.box('torn_corner',7.7,2.4,8,6.4,.6,.1,'paper');k.glyph(symbol,8,8.7,7.89,1.45,key==='mage'?'cyan':'dark');for(let j=0;j<=i;j++)k.box('folio',6+j*.7,3.8,7.88,.35,.18,.04,'red');
});
for(const [key,symbol,theme]of[['class','shield','heaven'],['mp','orbit','arcane'],['sp','leaf','miasma'],['random','question','void']])add(key+'_skill_page_pack','skill_page_packs',theme,'技能殘頁包：多層薄紙束與用途封簽',k=>{
 for(let i=0;i<3;i++)k.box('paper_stack',8+i*.25,7.8-i*.25,8-i*.25,6.8,9.2,.18,'paper');k.box('wrap_strip',8.2,7.5,7.25,7.4,2.6,.12,'leather');k.glyph(symbol,8.2,7.5,7.08,.65,'gold');k.box('folded_corner',10.9,11.6,6.9,.9,1.2,.12,'cream',-20);
});
add('adventure_handbook','adventure_handbook','heaven','旅行手冊：皮革筆記本、側綁繩、書籤與筆套',k=>{
 k.box('pages',8.3,8,8,7.5,10,1.3,'paper');for(const z of [7.1,8.9])k.box('cover',8,8,z,8.7,11,.35,'leather');k.box('spine',3.7,8,8,.8,11,2.1,'wood');for(const y of [4.2,6.8,9.4,12])k.box('stitch',3.8,y,6.85,.5,.35,.15,'gold');k.box('strap',9.5,8,6.7,1.1,11.2,.25,'wood');k.box('pen',12.8,7.8,8,.6,8,.6,'gold');k.box('bookmark',6,2.4,8,.7,1.8,.1,'red');k.glyph('gate',6.5,8.5,6.82,.8,'gold');
});
add('spirit_vein_record_book','vein_atlas','tempest','靈脈記錄冊：橫向摺疊地圖冊，脈絡與座標標记',k=>{
 for(let i=0;i<3;i++)k.box('map_fold',4.2+i*3.7,8,8,3.7,7,.16,'cream',i===1?0:i===0?-12:12,'y');k.path('vein_route',[[3,6],[5.2,8],[7,7.5],[9,10],[12.7,9]],7.45,.3,.12,'cyan');for(const [x,y]of[[3,6],[7,7.5],[12.7,9]])k.box('site',x,y,7.3,.55,.55,.15,'gold',45);k.box('folio_tab',3.3,11.8,8,2,.7,.16,'leather');
});
add('skill_book_starburst_stream','skill_books','arcane','星爆流技能書：延續技能書家族，封面使用放射星流印',k=>{
 k.box('page_block',8,8,8,7.4,9.4,1.6,'paper');for(const z of [6.9,9.1])k.box('book_cover',8,8,z,8.5,10.5,.35,'metal');k.box('binding',3.8,8,8,.8,10.5,2.5,'dark');k.box('clasp',12.1,8,7.3,1.1,2.2,1.8,'gold');k.glyph('star',8,8.5,6.62,1.3,'cyan');for(const x of [6,8,10])k.line('stream',[x,6],[x-.5,4.7],6.6,.18,.12,'gold');
});
add('blessing_scroll','blessing_scroll','heaven','祝福卷軸：一側展开的長卷與祝福光印',k=>{
 k.box('unfurled',7.4,8,8,5.9,9,.12,'cream');k.box('rolled_edge',11,8,8,1.3,10,1.3,'paper');k.box('upper_fold',7.4,12.5,8,5.9,.7,.4,'paper');k.glyph('star',7.4,9,7.88,1.1,'gold');k.path('blessing_tail',[[6.4,6.5],[7.4,5.6],[8.4,6.5]],7.85,.22,.1,'red');
});
add('protection_scroll','protection_scroll','frost','保護卷軸：雙端半捲，中央盾印',k=>{
 k.box('paper',8,8,8,6.4,8.8,.1,'cream');for(const x of [4.4,11.6])k.box('rolled_margin',x,8,8,1,9.2,1,'paper');k.glyph('shield',8,8.5,7.89,1.5,'cyan');k.box('wax_seal',8,4.8,7.8,1.3,1.3,.2,'metal',45);
});
for(const [id,symbol]of[['forget_scroll','eye'],['skill_forget_scroll','blade'],['skill_tree_reset_scroll','leaf']])add(id,'skill_reset_scrolls','void','重置卷軸系列：鬆開的捲紙，刪除劃線與作用標記',k=>{
 k.box('sheet',8,7.8,8,6.4,9.5,.12,'paper');k.box('curl_top',8,12.5,8,6.9,.9,.9,'paper');k.box('curl_bottom',8,3,8,6.9,.7,.7,'paper');k.glyph(symbol,8,8,7.86,1.25,'purple');k.line('erase_mark',[6,6],[10,10],7.66,.3,.16,'red');
});
add('refine_transfer_scroll','refine_transfer','tempest','煉鍊轉移卷：橫幅雙欄書寫區與雙向轉移箭頭',k=>{
 k.box('paper',8,8,8,10.3,5.8,.12,'paper');for(const x of [2.6,13.4])k.box('roll',x,8,8,.8,6.5,.8,'wood');k.line('arrow_shaft',[4,8],[12,8],7.85,.32,.12,'cyan');k.path('right_arrow',[[10.5,9.1],[12,8],[10.5,6.9]],7.84,.3,.12,'cyan');k.path('left_arrow',[[5.5,9.1],[4,8],[5.5,6.9]],7.84,.3,.12,'gold');
});
add('enhancement_ticket','enhancement_ticket','heaven','裝備強化票：切角硬紙票與鐵砧印，不作成卷軸',k=>{
 k.box('ticket',8,8,8,10.8,5.3,.12,'paper');k.box('stub',13.6,8,8,1.2,4.3,.12,'cream');for(let y=6;y<=10;y++)k.box('perforation',12.7,y,7.88,.12,.22,.06,'dark');k.box('anvil_print',7,8.5,7.87,3.4,.55,.08,'dark');k.box('anvil_stem',7,7.4,7.87,1.2,1.5,.08,'dark');k.box('anvil_foot',7,6.5,7.87,2.6,.35,.08,'dark');
});
add('supply_ticket','supply_ticket','miasma','物資票：短寬票根、裁口與貨箱印章',k=>{
 k.box('coupon',8,8,8,9.4,6.4,.12,'cream');k.box('stub',3,8,8,.6,4.5,.12,'paper');k.path('crate_print',[[6,6],[10,6],[10,10],[6,10],[6,6],[10,10]],7.86,.3,.1,'green');k.box('stamp',11.5,8,7.86,.6,2.4,.08,'red');
});
add('mai_lottery','mai_lottery','heaven','麥樂透：橫向彩券，號碼格和刮獎區',k=>{
 k.box('lottery',8,8,8,12.8,5,.1,'paper');k.box('scratch_patch',4.2,8,7.9,3.2,3.2,.05,'gold');for(let i=0;i<3;i++){k.box('number_box',7.6+i*1.8,8,7.89,1.2,2.4,.05,'cream');k.box('number_tick',7.6+i*1.8,8,7.82,.18,1.1,.03,'red',i*22.5);} 
});
add('loot_filter','loot_filter','tempest','戰利品篩選器：漏斗與分類篩網，可看出筛选工具用途',k=>{
 k.box('tray',8,9.4,8,10,.7,5,'dark');for(const x of [3.2,12.8])k.box('rim',x,10,8,.5,1.2,5.8,'gold');for(const z of [5.3,10.7])k.box('rim',8,10,z,10,.5,.5,'gold');for(const x of [5,7,9,11])k.box('mesh',x,9.9,8,.2,.2,4.8,'edge');k.box('funnel_upper',8,8,8,6,2,4,'metal');k.box('funnel_lower',8,5.8,8,2.8,2.4,2.8,'metal');k.box('spout',8,3.8,8,1.6,1.6,1.6,'gold');
});
for(const [id,kind]of[['alchemy_formula_clue','eye'],['alchemy_formula_fragment','orbit'],['broken_alchemy_formula','bolt']])add(id,'alchemy_research_scraps','heaven','丹方研究紙片：破損裁邊，線索與缺字圖樣',k=>{
 k.box('paper_scrap',8,8.3,8,6.1,7.8,.1,'paper');k.box('torn_left',5.6,3.8,8,1.3,1.3,.1,'paper');k.box('torn_right',9.6,4.1,8,2.1,.7,.1,'paper');k.glyph(kind,8,8.7,7.88,1,'dark');if(id==='broken_alchemy_formula')k.path('missing_ink',[[6.4,6],[7.5,5.4],[9,6.3]],7.85,.3,.06,'red');
});
