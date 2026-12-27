// Object-specific construction pass. No common base, frame or shell is attached across objects.
export function refine(id,k){
 const drop=(...names)=>{for(let i=k.elements.length-1;i>=0;i--)if(names.includes(k.elements[i].name))k.elements.splice(i,1);};
 const stitches=(x,y,z,n,dx,dy,role='cream')=>{for(let i=0;i<n;i++)k.box('hand_stitch',x+i*dx,y+i*dy,z,.16,.3,.04,role,22.5);};
 if(id.endsWith('_skill_page')){
  const role=/assassin/.test(id)?'purple':/hunter/.test(id)?'green':/warrior/.test(id)?'red':'cyan';
  k.box('ink_header',8,12.35,7.91,4.7,.26,.03,role);k.box('ink_margin',5.35,8,7.91,.12,7.7,.03,'red');
  k.box('folded_paper_tip',10.9,3,7.95,.7,.8,.07,'cream',-15,'y');
 }else if(id.endsWith('_skill_page_pack')){
  k.box('vertical_tie',8.2,7.8,7.38,.4,9.7,.16,'red');k.box('knot',8.2,7.5,6.9,.65,.55,.35,'red');
  for(const x of [5.2,11.2])stitches(x,6.8,7.12,3,0,.55,'gold');
 }else if(id==='adventure_handbook'){
  drop('sigil_gate');k.box('title_panel',6.5,10.6,6.83,3.5,.8,.12,'paper');
  k.path('mountain_emboss',[[5.1,7],[6.2,9],[7,7.8],[7.7,8.5],[8.3,7]],6.78,.19,.08,'gold');
  k.box('pocket',6.5,5.2,6.65,3.8,1.8,.3,'leather');stitches(5,4.6,6.45,8,.42,0);k.box('buckle',9.5,7.6,6.48,1.3,1.5,.2,'gold');k.box('buckle_recess',9.5,7.6,6.34,.7,.9,.08,'dark');
 }else if(id==='spirit_vein_record_book'){
  for(const [x,y]of[[4.5,9.6],[7,6],[10,6.6]])k.path('contour',[[x-.7,y],[x,y+.5],[x+.7,y+.2]],7.55,.12,.05,'green');
  k.glyph('star',11.7,10.4,7.5,.45,'red');k.box('legend',4.2,5.6,7.45,2,.2,.08,'dark');
 }else if(id==='skill_book_starburst_stream'){
  drop('sigil_star');k.glyph('blade',7.3,8.5,6.6,1.45,'edge');k.path('cross_blade',[[6.7,10.6],[9.4,6.3]],6.52,.32,.15,'cyan');
  for(const [x,y]of[[4.8,3.5],[11.4,3.5],[4.8,12.4],[11.4,12.4]])k.box('corner_guard',x,y,6.57,1.2,1.2,.12,'gold');
  k.box('title_strip',8,11.7,6.57,4,.6,.12,'red');
 }else if(/scroll/.test(id)){
  const horizontal=id==='refine_transfer_scroll',x=horizontal?12:9.5,y=horizontal?6.1:4.8;
  k.box('vermilion_stamp',x,y,7.72,.7,.7,.08,'red');k.box('stamp_cut',x,y,7.66,.17,.45,.04,'paper');
  if(!horizontal)for(const y0 of [10.9,5.6])k.box('ink_rule',8,y0,7.84,4.5,.12,.05,'gold');
  if(id==='blessing_scroll'){k.box('binding_cord',11,8,7.2,1.4,.45,.12,'red');k.path('cord_tails',[[10.8,7.8],[11,6],[12,5]],7.15,.18,.1,'red');}
 }else if(/ticket|lottery/.test(id)){
  const x=id==='supply_ticket'?4.5:3.5;k.box('colored_stub',x,8,7.76,.55,3.8,.05,id==='supply_ticket'?'green':'red');
  for(let i=0;i<6;i++)k.box('serial_ink',(id==='mai_lottery'?7:6)+i*.65,id==='mai_lottery'?9.8:6.1,7.76,.15,.42+(i%2)*.17,.04,'dark');
 }else if(id==='loot_filter'){
  for(const z of [6.2,7.4,8.6,9.8])k.box('cross_mesh',8,10.02,z,8,.13,.15,'edge');
  drop('funnel_upper','funnel_lower');k.bevel('hopper',8,8,8,6,2,4,'metal',.8);k.bevel('neck',8,5.8,8,2.8,2.4,2.8,'wood',.6);
  k.box('selector',12.7,8.2,8,1.2,1,1.4,'red');
 }else if(/alchemy_formula|broken_alchemy_formula/.test(id)){
  k.box('author_seal',9.3,5.5,7.79,.85,.85,.04,'red');k.box('seal_cross',9.3,5.5,7.75,.15,.6,.025,'paper');
  k.path('recipe_branch',[[6.2,10.8],[7.8,11.8],[9.7,10.8]],7.81,.13,.04,'green');
 }else if(id.endsWith('_arrow')){
  drop('head','fletching');const role=id.startsWith('copper')?'wood':id.startsWith('gold')?'gold':id.startsWith('diamond')?'cyan':id.startsWith('netherite')?'dark':'edge';
  for(const [i,w]of [2,1.7,1.1,.45].entries())k.box('tapered_arrowhead',8,11.4+i*.55,8,w,.55,.35,role);
  for(const x of [7.5,8.5])for(const [i,y]of [2.6,3.2,3.8].entries())k.box('cut_feather',x,y,8,.7-i*.1,.7,.1,'cream',x<8?-22.5:22.5);
  for(const y of [4.4,4.7,10.25])k.box('shaft_binding',8,y,8,.58,.16,.58,'red');
 }else if(id.endsWith('spirit_bullet')){
  drop('brass_case','rim','neck','crystal_slug','tip');k.bevel('drawn_cartridge',8,6.5,8,2.8,6.2,2.8,'gold',.65);k.bevel('primer_rim',8,3.3,8,3.2,.45,3.2,'wood',.65);
  k.bevel('bottleneck',8,10,8,2.15,.85,2.15,'steel',.45);const r=id.startsWith('explosive')?'red':id.startsWith('high_purity')?'cream':'cyan';k.gem('projectile',8,11.8,8,1.75,2.7,r);
  k.box('headstamp',8,5.8,6.52,.5,1.2,.06,'dark');
 }else if(id.includes('copper_plate')){
  k.box('folded_edge',8,4.45,8.1,10,.3,1.1,'wood');k.box('rolled_corner',3.25,8,8.2,.5,7,1.2,'wood');
  k.path('hammer_seam',[[5.1,10.5],[5.1,9.8],[7,9.8]],7.61,.12,.06,'gold');
 }else if(/^(desert|end|nether|plains|snow)_core$/.test(id)){
  drop('core_middle','upper_facet','lower_facet','stabilizer');const r=id.startsWith('desert')?'gold':id.startsWith('end')?'purple':id.startsWith('nether')?'red':id.startsWith('plains')?'green':'cyan';
  k.gem('domain_geode',8,8,8,5.3,9,r);k.box('core_sigil_ground',8,8,5.9,3.5,3.4,.15,'dark');
  for(const [x,y,a]of [[5.1,5,-22.5],[10.9,5,22.5]])k.box('mineral_prong',x,y,8,1,3,1.8,'stone',a);
 }else if(id.startsWith('potential_cube_')){
  for(const x of [4.5,11.5])for(const y of [4.5,11.5])k.bevel('connector',x,y,4.5,1.15,1.15,1.15,'wood',.25);
  for(const x of [5.8,10.2])k.box('logic_contact',x,11.1,8,.25,.3,5.8,'cyan');
 }else if(/^qiankun_.*template$/.test(id)){
  k.path('intaglio',[[6.5,9.2],[9.4,9.2],[9.4,7],[7,7],[7,8.2],[8.2,8.2]],8.28,.22,.12,'gold');
  k.box('alignment_notch',8,11.6,7.3,1,.5,.7,'red');
 }else if(id.startsWith('qiankun_')){
  drop('handle','handle_top','seal_base');k.bevel('seal_plinth',8,6,8,6,2.4,6,'stone',.8);k.ring('seal_grip',8,10.5,8,1.9,1.65,'metal',0,360,10,.6,1.1);
  k.path('seal_script',[[6,6.8],[7,6.8],[7,5.3],[9.2,5.3],[9.2,6.7],[8.3,6.7]],4.88,.17,.07,'red');
 }else if(id.startsWith('xumi_')&&!id.endsWith('_template')){
  for(const e of k.elements.filter(e=>e.name==='second_orbit')){const a=e.from,b=e.to;e.from=[a[2],a[1],16-b[0]];e.to=[b[2],b[1],16-a[0]];if(e.rotation){const o=e.rotation.origin;e.rotation.origin=[o[2],o[1],16-o[0]];e.rotation.axis='x';}}
  for(const y of [3.1,12.9])k.box('polar_clamp',8,y,8,1.6,.6,1.6,'red');
 }else if(id.startsWith('xumi_')){
  for(const y of [3.3,12.7])k.box('die_lock',8,y,8,2.6,.7,1.5,'gold');k.box('axis_slot',8,8,7.4,.32,2.3,.15,'dark');
 }else if(id==='jiezi_true_core'){
  drop('seed');k.gem('seed_nucleus',8,8.7,8,2.8,4.2,'green');k.path('seed_vein',[[6.1,5.5],[7.2,6.3],[7.6,7.5]],6.9,.16,.1,'gold');
 }else if(id==='jiezi_true_core_template'){
  k.path('seed_negative',[[7,5.8],[6.8,8],[8.7,10.5],[9.3,8.7]],7.16,.22,.14,'gold');k.box('mould_index',9.6,4.2,7.3,.55,.45,.2,'red');
 }else if(id==='psynergy_teleport_core'){
  drop('gate_crystal');k.gem('suspended_crystal',8,8.8,8,1.4,6,'purple');for(const x of [4.2,11.8])k.box('coil_winding',x,7.6,6.88,.6,5.2,.14,'rune');
  k.box('phase_control',8,4.55,6.85,3,.55,.2,'cyan');
 }else if(id==='psynergy_teleport_core_template'){
  k.box('measuring_bridge',8,7,8.9,6.3,.4,.35,'edge');for(const x of [6,7,8,9,10])k.box('scale_tick',x,7.3,8.7,.1,.5,.1,'gold');
 }else if(id==='animal_transport_pass'){
  stitches(5.1,4.3,7.62,10,0,.7);stitches(10.9,4.3,7.62,10,0,.7);k.box('issuer_tag',8,10.5,7.6,3.8,.65,.15,'red');
 }else if(id==='barrier_dew'){
  drop('droplet_body','lower_facet','shoulder','neck','point','reflection');k.bevel('water_drop',8,6.7,8,5.3,4.2,4,'cyan',1.1);k.bevel('round_bottom',8,4.5,8,3.6,.7,2.8,'cyan',.8);k.gem('rising_tip',8,10,8,2.6,4.8,'cyan');
  k.path('liquid_glint',[[6.1,8],[5.8,6.7],[6.3,5.8]],5.92,.22,.08,'cream');
 }else if(id==='chaos_dao_fruit'){
  drop('fruit','lobe','bottom','left_leaf','right_leaf');k.bevel('fruit_skin',8,7,8,6.2,4.3,5.5,'purple',1.3);k.bevel('fruit_calyx',8,4.55,8,3.8,.8,3.8,'red',1);
  for(const [x,y,a]of [[6.4,11.4,-35],[10.3,12.1,30]]){k.box('leaf',x,y,8,2.8,.55,1.3,'green',a);k.box('leaf_tip',x+(x<8?-1:1),y+.35,8,1,.4,.8,'green',a);}
  for(const x of [6.4,9.5])k.path('fruit_vein',[[x,5.8],[x+.4,7],[x,8.5]],5.16,.14,.06,'red');
 }else if(id==='cinnabar_ink'){
  k.path('carved_cloud',[[4.9,5.3],[6,5.7],[7.2,5.3],[8.4,5.7]],4.96,.12,.05,'gold');k.box('ink_meniscus',6.4,6.16,7.2,2,.05,.45,'red');k.box('grinding_pad',5.3,6.1,9.3,1.5,.1,1.6,'stone');
 }else if(id==='ink_bottle'){
  drop('bottle','quill');k.bevel('ceramic_inkwell',7,6,8,5,4.5,4,'metal',.8);for(let i=0;i<5;i++)k.box('feather_barb',10.1+i*.24,9.7+i*.55,8,1.8-i*.17,.6,.1,'cream',-35);
  k.box('neck_cord',7,9.3,8,2.3,.3,2.3,'red');
 }else if(id==='hub_barrier_upgrade_core'){
  for(const x of [3.7,12.3])k.box('jade_contact',x,9.7,7.2,.9,1.6,.15,'green');k.box('terminal',8,3.3,6.75,2.4,.4,.3,'rune');
 }else if(id==='island_guard_medal'){
  k.path('anchor',[[8,8],[8,5.8],[6.5,6.5],[8,5.8],[9.5,6.5]],7.25,.19,.1,'red');k.box('medal_pin',8,9.5,8,5,.5,.6,'edge');stitches(5.4,12.2,7.87,3,.5,-.45,'gold');
 }else if(id==='quiver'){
  drop('body');k.bevel('leather_tube',8,6.8,8,4.5,8,3.5,'leather',.65);stitches(6.35,3.3,6.21,12,0,.6,'cream');k.box('strap_pad',8,6.1,6.05,4.5,1,.3,'wood');k.box('strap_buckle',8,6.1,5.8,1.1,1.3,.2,'gold');
 }else if(id==='spirit_fluid_tank'){
  drop('tank','cap');k.bevel('ceramic_tank',7.6,7,8,5.8,7,4.6,'cream',1);for(const y of [3.4,10.6])k.bevel('band',7.6,y,8,6.4,.8,5.2,'wood',.9);
  k.box('liquid_window',7.6,7,5.58,1.9,4.9,.12,'dark');k.box('visible_fluid',7.6,6.4,5.45,1.4,3.5,.08,'cyan');for(const y of [5,6,7,8,9])k.box('litre_mark',8.8,y,5.55,.5,.1,.08,'dark');
 }else if(id==='spirit_tide_shard'){
  drop('wave_shard','crest');k.gem('tide_main',7.5,7.7,8,2.4,8.5,'cyan');k.box('side_crystal',10.2,7.6,8,1.5,5,1.3,'purple',-22.5);k.path('tidal_filament',[[4.4,6],[5.2,9],[7.4,10.5],[10.6,10],[12,8.6]],7.3,.25,.17,'cream');
 }else if(id==='potato_starch_gel'){
  k.elements.length=0;
  k.bevel('gel_puddle',8,5,8,8.8,.55,6.4,'cream',1.5);
  k.bevel('gel_lobe',6.1,5.45,7.4,4.1,.7,3.8,'cream',1.1);
  k.bevel('gel_lobe',9.3,5.7,8.4,4.7,1.1,3.4,'cream',1.1);
  k.bevel('gel_spill',11.8,4.94,6.4,2.2,.4,1.7,'paper',.5);
  k.path('wet_glint',[[5.2,5.6],[6.3,5.9],[7.1,5.7]],5.43,.16,.06,'edge');
 }else if(id==='stone_dust'){
  k.elements.length=0;k.bevel('powder_mound',8,5.1,8,8.6,1,6.6,'stone',1.7);
  k.bevel('powder_ridge',7.6,5.85,8.2,5.2,.6,3.8,'stone',1);
  for(const [x,y,z,w,a]of [[5,5.85,7,.8,20],[10,5.7,6.5,.9,-20],[8,6.35,8,1.1,30],[6.3,6.25,9,.6,15],[11.8,4.9,9.9,.8,40],[4,4.9,9.5,.7,-20],[10.8,5.7,8.7,.6,25]])k.box('loose_grain',x,y,z,w,.45,w,'stone',a,'y');
 }else if(id==='unidentified_five_domain_rune'){
  for(const [x,y,r]of [[6,10.7,'green'],[10,10.7,'red'],[5.6,6,'cyan'],[10.4,6,'gold']])k.box('domain_seal',x,y,7.22,.55,.55,.12,r,45);k.path('stone_crack',[[9.3,11.2],[8.5,10.8],[9,9.8]],7.31,.12,.07,'dark');
 }else if(id==='world_boss_armor_soul'){
  k.box('breastplate_left',6.9,8,8,2.3,3.5,1,'steel',-15);k.box('breastplate_right',9.1,8,8,2.3,3.5,1,'steel',15);k.box('collar',8,10.4,8,3.2,.6,1.7,'gold');for(const x of [5.2,10.8])k.box('pauldron_trim',x,10.6,6.9,2.5,.45,.25,'red');
 }else if(id==='world_boss_mark'){
  drop('brow','jaw');k.bevel('skull_brow',8,9,8,7,2,2,'cream',.45);k.bevel('skull_jaw',8,6.9,8,4.8,2.2,1.8,'stone',.45);k.box('nose',8,7.8,6.81,.7,.9,.12,'dark');for(const x of [6.5,7.5,8.5,9.5])k.box('tooth',x,5.6,7.4,.6,.9,.65,'cream');
 }else if(id==='world_boss_weapon_billet'){
  k.box('fuller',8.2,9.2,7.32,.38,6,.1,'dark');k.box('heated_edge',6.45,9.4,8,.16,6.7,.9,'red');k.box('tang_pin',8,3.7,7.38,.4,.4,.12,'gold');
 }else if(id==='rift_accessory_fragment'){
  k.box('broken_prong',6.9,11.6,7.5,.25,1.5,.6,'edge',-22.5);k.box('jewel_shard',8.3,11.7,8,.65,1.2,.6,'purple',22.5);
 }else if(id==='rift_weapon_fragment'){
  k.box('groove',8,8.8,7.48,.3,4.9,.06,'dark',-22.5);k.box('broken_ridge',7.1,5.6,8,1.1,1.3,.75,'edge',22.5);
 }else if(id==='rift_core_fragment'){
  drop('large_piece','small_piece');k.gem('fractured_main',7,8,8,2.8,5.6,'purple');k.gem('fractured_secondary',11,6.6,8,1.6,2.8,'cyan');
 }else if(id==='rift_hunter_bow_box'){
  drop('long_case');k.bevel('bow_case',8,8,8,12,4.2,3,'leather',.7);k.box('handle',8,10.6,8,3,.35,.6,'wood');for(const x of [6.5,9.5])k.box('handle_mount',x,10.3,8,.3,.8,.5,'gold');
 }else if(id==='rift_ring_accessory_box'){
  k.box('hinge',8,6.8,10.6,3.7,.45,.45,'gold');k.box('velvet_cushion',8,6.8,7.8,3.7,.4,2.8,'red');k.box('latch',8,5.8,5.35,.8,.9,.35,'gold');
 }else if(id==='rift_necklace_accessory_box'){
  for(const x of [5.1,10.9])k.box('case_piping',x,8,6.82,.16,9,.08,'gold');k.box('satin_headrest',8,11.5,6.6,3.5,.8,.4,'red');
 }else if(id==='rift_unidentified_accessory_box'){
  for(const x of [4.6,11.4])for(const y of [5,10])k.box('iron_corner',x,y,5.45,.7,.9,.4,'steel');k.box('shipping_label',8,9.4,5.08,1.6,.65,.05,'paper');
 }else if(id==='pesticide'){
  drop('reservoir');k.bevel('spray_bottle',7.2,6.9,8,5.2,6,3.6,'green',.7);k.box('paper_label',7.2,7,6.03,3.5,2.9,.08,'paper');k.glyph('leaf',7.2,7,5.91,.7,'red');k.path('side_handle',[[4.7,9.1],[3.5,8.8],[3.5,6.3],[4.7,6.3]],8,.45,.7,'dark');
 }else if(id==='pill_guard_jade'){
  k.path('jade_engraving',[[5.5,7],[6,9],[7.6,10]],7.31,.17,.09,'cream');k.box('fish_eye',9.4,9.3,7.32,.3,.3,.1,'dark');k.path('silk_tassel',[[8.5,13.5],[10,14],[11.4,12.5]],8,.2,.2,'red');
 }else if(id==='skill_essence'){
  drop('central_shard','point','left_shard','left_tip','right_shard','right_tip');k.gem('skill_main',8,8.1,8,1.8,8,'cyan');k.gem('skill_side',5.7,7.1,8,1.3,4.8,'purple');k.gem('skill_other',10.2,7.6,8,1.2,5.5,'green');
 }else return false;
 return true;
}
