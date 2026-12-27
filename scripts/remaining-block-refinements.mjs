export function refineBlock(id,k){
 const ids=['animal_docking_anchor','psynergy_teleport_array','broken_psynergy_teleport_array','five_domain_altar','hub_barrier_anchor','spirit_forging_anvil','spirit_vein_stabilizer','spirit_guiding_array','spirit_guiding_relay','spirit_guiding_stake','psynergy_turret'];
 if(!ids.includes(id))return false;k.elements.length=0;
 if(id==='animal_docking_anchor'){
  k.bevel('dressed_stone',8,1.5,8,12,3,12,'stone',1);k.box('timber_post',8,6.5,8,3.2,7,3.2,'wood');k.bevel('post_cap',8,10.2,8,4.4,.8,4.4,'steel',.5);
  k.ring('mooring_ring',8,12.2,8,2,1.7,'steel',0,360,12,.55,.8);
  for(const y of [4,5.1,6.2]){k.box('rope_wrap',8,y,8,3.5,.45,3.5,'cream');}k.path('hanging_rope',[[9.5,6.2],[11.6,5],[11,3.5]],7.6,.28,.4,'cream');
  for(const x of [3.6,12.4])for(const z of [3.6,12.4])k.box('anchor_bolt',x,3.18,z,.8,.35,.8,'metal');
 }else if(id.includes('teleport_array')){
  const broken=id.startsWith('broken'),r=broken?'dark':'cyan';k.bevel('platform_tile',8,.55,8,15.8,1.1,15.8,'stone',1.4);
  for(let i=0;i<16;i++){if(broken&&[2,5,9,13].includes(i))continue;const a=i*Math.PI/8;k.box('copper_ring',8+5.5*Math.cos(a),1.15,8+5.5*Math.sin(a),1.7,.15,.32,'wood',-i*22.5,'y');}
  for(const [x,z]of[[3,3],[13,3],[3,13],[13,13]]){k.bevel('socket',x,1.25,z,2.2,.3,2.2,'dark',.5);k.box('jade_node',x,1.48,z,1.1,.2,1.1,r,45,'y');}
  k.box('central_seal',8,1.3,8,3.5,.3,3.5,'rune');for(const z of [5.6,10.4])k.box('glyph_bar',8,1.35,z,4,.16,.2,'gold');
 }else if(id==='five_domain_altar'){
  k.bevel('carved_plinth',8,1.5,8,16,3,16,'stone',1.1);k.bevel('lacquer_step',8,4.5,8,12,3,12,'red',.9);k.bevel('altar_slab',8,7.4,8,8,2.8,8,'dark',.65);
  k.bevel('offering_cup',8,9.4,8,4,1.2,4,'gold',.6);k.gem('fifth_domain',8,11.8,8,2.8,4,'purple');
  for(const [x,z,r]of [[1.4,8,'green'],[14.6,8,'red'],[8,1.4,'cyan'],[8,14.6,'gold']])k.box('domain_stone',x,3.1,z,1.8,.2,1.8,r,45,'y');
  for(const x of [4,8,12]){k.box('front_inlay',x,4.6,1.96,.55,1.5,.1,'gold');k.box('rear_inlay',x,4.6,14.04,.55,1.5,.1,'gold');}
 }else if(id==='hub_barrier_anchor'){
  k.bevel('base',8,1,8,10,2,10,'stone',1);k.gem('suspended_jade',8,7.1,8,2.2,9,'cyan');
  for(const [x,z]of [[5.5,5.5],[10.5,5.5],[5.5,10.5],[10.5,10.5]]){k.box('support',x,7,z,.8,10,.8,'metal');k.box('brass_joint',x,3,z,1.2,.6,1.2,'wood');}
  k.bevel('crown',8,12.5,8,8,1,8,'metal',1);for(const x of [5,11])k.box('ceramic_fin',x,14,8,1.2,2,6,'cream');k.box('runic_emitter',8,13.2,8,3,.4,3,'rune');
 }else if(id==='spirit_forging_anvil'){
  k.bevel('stone_foot',8,1.5,8,14,3,12,'stone',1);k.box('forged_waist',8,5.5,8,5.5,5,5.5,'dark');k.bevel('anvil_head',8,10,8,12,4,10,'steel',.9);
  for(const [x,w]of [[1,2],[15,2]])k.box('anvil_horn',x,10,8,w,1.7,5,'edge');
  k.box('quench_inlay',8,5.4,5.18,2.8,2.6,.14,'wood');k.box('heat_source',8,5.4,5.06,1.7,1.8,.09,'red');
  for(const x of [5.2,10.8])k.box('anchor_clamp',x,3.7,5.4,.75,1.6,1.4,'wood');for(const x of [4,5,11,12])k.box('vent',x,9.4,3.02,.35,1.4,.06,'dark');
 }else if(id==='spirit_vein_stabilizer'){
  k.bevel('foot',8,1.5,8,14,3,14,'stone',1.2);k.bevel('regulator_drum',8,5.5,8,10,5,10,'cream',1.8);k.bevel('collar',8,9,8,12,2,12,'wood',1.4);k.gem('jade_resonator',8,12.4,8,3.6,4.8,'green');
  for(const x of [5.4,10.6])k.box('resonator_fork',x,12.5,8,.7,5,1.4,'metal');k.box('meter_face',8,6,2.93,4,2.6,.1,'dark');for(const x of [6.7,7.4,8.1,8.8,9.5])k.box('meter_tick',x,6.4,2.82,.13,.6,.05,'cream');k.box('needle',8.1,5.9,2.72,.15,1.4,.06,'red',-35);
 }else if(id==='spirit_guiding_array'){
  k.box('stone_tile',8,.5,8,16,1,16,'stone');k.box('lacquer_field',8,1.1,8,10,.2,10,'dark');
  for(const v of [3.8,12.2]){k.box('copper_trace',8,1.35,v,8.6,.2,.2,'wood');k.box('copper_trace',v,1.35,8,.2,.2,8.6,'wood');}
  for(const [x,z]of[[5,5],[11,5],[5,11],[11,11]])k.box('jade_mark',x,1.6,z,.9,.4,.9,'green',45,'y');k.box('central_script',8,1.5,8,4,.5,4,'rune');
 }else if(id==='spirit_guiding_relay'){
  k.box('stone_tile',8,.5,8,16,1,16,'stone');k.box('cross_channel',8,1.15,8,9.5,.3,1,'wood');k.box('cross_channel',8,1.15,8,1,.3,9.5,'wood');
  for(const [x,z]of [[4,8],[12,8],[8,4],[8,12]]){k.box('terminal',x,1.45,z,1.6,.9,1.6,'cream');k.box('terminal_contact',x,1.96,z,.7,.07,.7,'red');}
  k.box('relay_core',8,1.6,8,3.6,.8,3.6,'metal',45,'y');k.box('relay_inlay',8,1.99,8,2,.02,2,'cyan',45,'y');
 }else if(id==='spirit_guiding_stake'){
  k.bevel('foot',8,1,8,8,2,8,'stone',.6);k.bevel('ceramic_shaft',8,8,8,4,16,4,'cream',.6);for(const y of [6,12])k.bevel('copper_collar',8,y,8,6,2,6,'wood',.7);
  k.box('jade_strip',8,9,5.94,1.5,3.6,.1,'green');k.box('rune_mark',8,14.5,5.94,1.8,1.6,.1,'rune');for(const y of [3.3,3.7,4.1])k.box('red_cord',8,y,8,4.1,.2,4.1,'red');
 }else if(id==='psynergy_turret'){
  k.bevel('base',8,1,8,12,2,12,'stone',1);k.bevel('turntable',8,3.2,8,8,2.4,8,'steel',1.2);k.box('pivot',8,5.7,8,4,2.6,4,'dark');k.bevel('receiver',8,10.5,8.8,5.5,8,4,'metal',.7);
  for(const x of [2.6,13.4])k.box('recoil_arm',x,8,8,2.6,1.6,3.3,'metal');k.box('crossbeam',8,8,8,10,1.2,2.5,'dark');k.bevel('rail_barrel',8,10,3.5,2,2,7,'steel',.3);
  k.box('muzzle',8,10,.08,1.3,1.3,.16,'dark');for(const x of [7.1,8.9])k.box('copper_rail',x,11.08,3.8,.25,.16,6.2,'wood');k.box('crystal_window',8,12,6.71,2.8,3.8,.12,'cyan');
  for(const x of [5.18,10.82])for(const y of [9.3,10.5,11.7,12.9])k.box('receiver_vent',x,y,8.8,.14,.35,2.2,'dark');k.box('sight',8,14.6,6.8,1.5,.6,1.3,'red');
 }
 return true;
}
