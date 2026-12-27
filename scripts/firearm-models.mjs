// Original game art: recognizable firearm silhouettes, not real-world construction plans.
// Coordinates are Minecraft model units. Every bore is at (8,8,lip), facing -Z.
export function firearmModel(id, p, forward) {
  const lip = 8 - (forward - .35) * 16;
  const L = 10.2 - lip;
  const elements = [];
  let serial = 0;
  function box(name, x, y, s, w, h, d, role='metal', rotation) {
    const e={name:`${name}_${serial++}`,from:[x,y,lip+s],to:[x+w,y+h,lip+s+d],
      faces:Object.fromEntries(['down','up','north','south','west','east'].map(face=>[face,{texture:'#layer0',uv:p[role].uv}]))};
    if(rotation)e.rotation={axis:rotation.axis??'x',angle:rotation.angle,
      origin:[rotation.x??8,rotation.y??y+h,lip+(rotation.s??s+d*.5)],rescale:false};
    if(role==='glow')e.light_emission=5;
    elements.push(e);return e;
  }
  const center=(name,y,s,w,h,d,role='metal',rotation)=>box(name,8-w/2,y,s,w,h,d,role,rotation);
  // Six prisms form a true chamfered cross-section, all within the original footprint.
  function bevel(name,y,s,w,h,d,role='metal',cut=.22){
    const b=Math.min(cut,w/4,h/4),q=b*Math.SQRT2;
    center(name,y+b,s,w,h-2*b,d,role);
    center(name+'_crown',y,s,w-2*b,h,d,role);
    for(const side of [-1,1])for(const top of [false,true]){
      const x=8+side*(w/2-b),cy=top?y+h-b:y+b;
      box(name+'_bevel',x-q/2,cy-q/2,s,q,q,d,top?'metal_top':role,{axis:'z',angle:45,x,y:cy,s});
    }
  }
  // Octagonal solid: overlapping cardinal/diagonal prisms, both inside the same radius.
  function round(name,y,s,r,d,role='metal') {
    const a=r*.414213562373;
    center(name,y-r,s,2*a,2*r,d,role);
    center(name,y-a,s,2*r,2*a,d,role);
    center(name,y-r,s,2*a,2*r,d,role,{axis:'z',angle:45,y,s});
    center(name,y-a,s,2*r,2*a,d,role,{axis:'z',angle:45,y,s});
  }
  // Open octagonal muzzle: the center remains an actual hole rather than a painted solid cap.
  function muzzle(r=.62,depth=.7) {
    const side=r*.83,thick=.18;
    for(let i=0;i<8;i++)box('muzzle_lip',8-side/2,8+r-thick,0,side,thick,depth,
      i%2?'metal':'edge',{axis:'z',angle:i*45,y:8,s:0});
    center('recessed_bore',8-r*.6,depth+.04,r*1.2,r*1.2,.12,'dark');
  }
  function grip(s,y=6.8,length=4.4,role='dark') {
    const rotation={angle:-22.5,y,s:s+.75};
    center('angled_grip',y-length,s,1.75,length,1.8,role==='dark'?'rubber':role,rotation);
    for(let i=0;i<3;i++)center('grip_checkering',y-length+.7+i*.9,s-.025,1.78,.09,1.86,'dark',rotation);
    center('grip_heel',y-length-.15,s-.06,1.9,.35,1.95,'dark',rotation);
  }
  function guard(s,y=5.1,length=2.3) {
    center('trigger_bow_lower',y,s,1.25,.24,length,'dark');
    center('trigger_bow_front',y,s,1.25,1.4,.25,'dark');
    center('curved_trigger',y+.6,s+length*.63,.35,1.15,.28,'edge',{angle:-22.5,y:y+1.75,s:s+length*.63});
  }
  function stock(s,end=L,type='solid',role='dark') {
    const d=end-s;
    if(type==='wire') {
      for(const x of [6.9,8.75])box('stock_rail',x,7.15,s,.35,.45,d,'metal');
      center('stock_pad',4.1,end-.55,2,4,.55,'dark');
      center('stock_heel',4.1,end-1.7,1.7,.45,1.5,'metal');
    } else {
      round('stock_neck',7.25,s,.58,Math.max(.7,d*.65),'dark');
      bevel('stock_cheek',6.1,s+d*.30,2,1.9,d*.70,role,.25);
      center('stock_lower',5.35,s+d*.64,1.8,1.35,d*.36,role);
      center('stock_diagonal',5.7,s+d*.31,1.6,.65,d*.55,role,{angle:15,y:6.1,s:s+d*.58});
      center('stock_heel',5.28,end-.6,1.85,.3,.8,role);
      center('recoil_pad',5.1,end-.35,2.15,3.05,.48,'rubber');
    }
  }
  function magazine(s,y=6,length=5,curved=false,role='dark') {
    if(curved) {
      let top=y,axis=s+1.15;
      for(let i=0;i<3;i++){
        const angle=8+i*6,step=length/3,r={angle,y:top,s:axis};
        center('curved_magazine',top-step-.08,axis-1.15,1.65,step+.16,2.3,role,r);
        for(const x of [7.08,8.82])box('magazine_rib',x,top-step*.65,axis-.7,.1,.08,1.4,'metal',r);
        top-=step*Math.cos(angle*Math.PI/180);axis-=step*Math.sin(angle*Math.PI/180);
      }
    } else {
      center('magazine',y-length,s,1.65,length,2.05,role,{angle:22.5,y,s:s+1});
      for(const x of [7.08,8.82])for(let i=0;i<3;i++)box('magazine_seam',x,y-length+.8+i*.85,s+.35,.1,.12,1.4,'metal',{angle:22.5,y,s:s+1});
    }
  }
  function rail(s,d,y=9.2) {
    center('optic_rail',y,s,1.25,.26,d,'dark');
    for(let z=s;z<s+d-.25;z+=.72)center('rail_tooth',y+.25,z,1.45,.18,.3,'metal');
  }
  function sights(front,rear,y=8.85) {
    center('front_sight_foot',y,front,.6,.5,.7,'dark');
    center('front_sight_blade',y+.45,front+.2,.18,.7,.25,'edge');
    for(const x of [7.4,8.35])box('rear_sight_notch',x,y+.35,rear,.25,.5,.7,'dark');
  }
  function panel(s,d,y=7.05,h=1.1) {
    const bodyWidth=id==='spirit_machine_gun'?3:id==='starpath_spirit_gun'?2.85:2.3;
    for(const side of [-1,1]) {
      const x=side<0?8-bodyWidth/2-.10:8+bodyWidth/2-.07;
      box('inlaid_panel',x,y,s,.17,h,d,'dark');
      box('spirit_inlay',x-.015,y+.28,s+.25,.2,.12,Math.max(.3,d-.5),'glow');
      box('spirit_seal',x-.02,y+.16,s+d*.52,.21,.36,.36,'trim',{axis:'x',angle:45,x,y:y+.34,s:s+d*.52+.18});
      for(const z of [s+.15,s+d-.4])box('panel_fastener',x-.03,y+h-.24,z,.22,.14,.16,'edge');
    }
  }
  function vents(s,count,width=2.6,y=7.35) {
    for(const side of [-1,1])for(let i=0;i<count;i++)box('handguard_vent',8+side*width/2-(side<0?.1:0),y,s+i*.85,.12,.42,.48,'dark');
  }
  function scope(s,d=7,y=11.05) {
    for(const z of [s+1.7,s+d-1.8])center('scope_mount',9.05,z,1.3,1.5,.8,'dark');
    round('optic_tube',y,s,.64,d,'dark');
    round('objective_bell',y,s-.4,1.08,1.8,'metal');
    round('eyepiece',y,s+d-1,.88,1.25,'dark');
    center('optic_lens',y-.59,s-.43,1.18,1.18,.05,'glow');
    center('elevation_turret',y+.65,s+d*.48,1.05,.75,1.05,'dark');
    box('windage_turret',8.55,y-.45,s+d*.5,.9,.9,1.1,'dark');
    for(const z of [s+1.65,s+d-1.8])round('optic_clamp',y,z,.77,.42,'metal');
  }

  // Shared construction primitives only; each weapon below has its own receiver/stock layout.
  // Engravings are flush plates so the silhouette is not buried under decorative cubes.
  function engraving(name,s,y,d,h,width=2.35,role='rune') {
    for(const side of [-1,1])box(name,8+side*width/2-(side<0?.05:0),y,s,.05,h,d,role);
  }
  function crystal(name,s,y,length,width=.8) {
    center(name,y,s,width,width,length,'crystal',{axis:'z',angle:45,y:y+width/2,s});
  }

  if(id==='spirit_pistol') {
    // Compact jade slide with an ivory lower frame and a visibly recessed energy channel.
    bevel('slide',7.25,.15,2,1.5,L-.65,'jade',.18);
    center('slide_top',8.7,.55,1.6,.22,L-1.4,'copper');
    center('slide_channel',8.91,2.1,.7,.09,L*.35,'dark');
    center('slide_crystal',8.98,2.5,.35,.13,L*.26,'crystal');
    center('dust_cover',6.5,1.2,1.8,.75,L*.43,'ivory');
    center('frame_beavertail',6.45,L*.55,1.8,.85,L*.4,'dark');
    grip(L*.69,6.85,4.6,'wood');guard(L*.39,4.9,L*.3);
    for(const side of [-1,1])for(let i=0;i<3;i++)box('slide_serration',8+side*1.01-.045,7.4,L-2.3+i*.48,.09,1,.14,'copper');
    engraving('slide_seal',1.2,7.42,2.1,1,2.03,'rune');
    box('ejection_port',9.02,7.65,L*.44,.03,.7,1.35,'dark');
    box('slide_release',9,6.95,L*.64,.16,.22,.8,'edge');
    // Faceted inset tuned in Blockbench; identical coordinates/UVs reproduced here.
    box('slide_spirit_safety',6.84,7.62,L*.62,.18,.5,.5,'crystal',
      {axis:'x',angle:45,x:6.93,y:7.87,s:L*.62+.25}).light_emission=5;
    sights(.85,L-1,8.95);muzzle(.63,.35);
  } else if(id==='spirit_revolver') {
    const drumS=L*.45;
    round('heavy_barrel',8,.65,.58,drumS-.3,'ivory');
    center('barrel_underlug',6.9,.7,1.05,.75,drumS-.3,'copper');
    center('top_rib',8.55,.8,.78,.42,drumS+3.4,'copper');
    center('frame_backstrap',5.75,drumS+3,1.65,2.7,1.45,'metal');
    center('frame_bridge',8.3,drumS-.25,2.05,.55,4.6,'dark');
    round('cylinder',6.9,drumS,1.63,3.05,'jade');
    for(let i=0;i<6;i++) {
      box('cylinder_flute',7.75,8.26,drumS+.45,.5,.13,2.2,'copper',{axis:'z',angle:i*60,y:6.9,s:drumS});
      const a=i*Math.PI/3;
      box('cylinder_chamber',8+Math.sin(a)*1.02-.2,6.9+Math.cos(a)*1.02-.2,drumS-.03,.4,.4,.04,'dark');
    }
    round('cylinder_rear_ring',6.9,drumS+2.75,1.68,.3,'dark');
    center('hammer',8.4,drumS+4,.65,.8,.85,'dark',{angle:22.5,y:8.6,s:drumS+4});
    grip(drumS+3.15,6.2,4.3,'wood');guard(drumS+1.2,4.2,2.2);
    center('grip_pommel',1.7,drumS+4.2,2.25,.65,1.8,'copper');
    engraving('barrel_talisman',1.4,7.2,2.2,.7,1.09,'rune');
    box('cylinder_latch',9.1,7,drumS+3.3,.25,.45,.7,'glow');
    sights(.9,drumS+3.9,9);muzzle(.7,.6);
  } else if(id==='spirit_smg') {
    const a=L*.34,b=L*.69;
    round('short_barrel',8,.6,.48,a,'dark');
    bevel('stamped_receiver',6.65,a,2.35,2.05,b-a+1,'metal');
    center('receiver_top',8.65,a,2.1,.4,b-a+1,'ivory');
    // A short squared induction jacket and wire stock distinguish this compact SMG.
    for(const x of [6.7,8.95])box('induction_jacket',x,6.75,1.8,.35,1.85,a-1.3,'jade');
    center('handguard_floor',6.45,1.8,2.6,.3,a-1.3,'copper');
    center('handguard_top',8.3,2.4,2.1,.25,a-1.9,'copper');
    center('induction_cell',7.6,2.6,.9,.5,a-2,'crystal');
    grip(b-.5,6.75,4.2);guard(b-2.5,4.8,2.25);
    magazine(a+.6,6.7,4.8,false,'jade');stock(b+.8,L,'wire');
    rail(a+1,b-a-1,9.18);sights(2.3,b,9.2);vents(2.4,3);
    box('charging_handle',9.2,8.3,a-1.4,.85,.4,.65,'dark');
    engraving('receiver_conduit',a+1.4,7.1,2.1,1.2,2.38,'rune');muzzle(.62);
  } else if(id==='spirit_rifle') {
    const a=L*.43,b=L*.73;
    round('barrel',8,.65,.43,a,'dark');
    bevel('upper_receiver',7.4,a,2.3,1.5,b-a,'ivory');
    center('lower_receiver',6.15,a+.4,2.1,1.25,b-a-.6,'metal');
    // Split jade handguard exposes the central conduit; rear stock is a triangular truss.
    for(const x of [6.75,8.85])box('handguard_blade',x,6.9,2.1,.4,1.8,a-1.5,'jade');
    center('handguard_floor',6.65,2.1,2.4,.25,a-1.5,'copper');
    center('handguard_bevel',8.7,2.4,1.65,.4,a-1.8,'metal');
    rail(2.3,b-2.6,9.05);vents(2.8,Math.floor((a-3)/.85),2.46,7.5);
    magazine(a+.5,6.2,4.9,true);grip(b-1.45,6.5,4.2);guard(b-3.7,4.65,2.2);
    center('stock_upper_spar',7.1,b,1.8,.7,L-b,'ivory');
    center('stock_lower_spar',5.4,b+.6,1.3,.5,L-b-.8,'copper',{angle:15,y:6,s:b+(L-b)/2});
    center('stock_pad',4.9,L-.6,2,3.4,.6,'rubber');
    center('stock_jade_comb',7.8,b+1.1,1.7,.35,L-b-1.6,'jade');
    engraving('receiver_seal',a+1.4,7.5,2.4,1.05,2.33,'rune');
    box('ejection_port',9.17,7.7,a+2,.08,.55,1.4,'dark');
    sights(2.1,b-.3,9.55);muzzle(.64,.85);
  } else if(id==='spirit_shotgun') {
    const a=L*.53,b=L*.73;
    round('shotgun_barrel',8,.6,.58,a,'dark');round('magazine_tube',6.55,1.7,.48,a-1.4,'metal');
    bevel('receiver',6.35,a,2.5,2.55,b-a,'ivory',.28);
    center('receiver_top',8.85,a+.5,1.6,.35,b-a-.8,'dark');
    bevel('pump_foreend',5.9,L*.21,2.7,1.75,L*.22,'wood',.25);
    for(const z of [L*.21+.3,L*.43-.65])center('pump_binding',6.0,z,2.78,1.55,.4,'copper');
    engraving('pump_jade',L*.26,6.35,L*.1,.7,2.74,'jade');
    center('traditional_wrist',5.1,b-.5,1.6,1.7,2.3,'wood',{angle:-15,y:6.4,s:b});
    center('stock_comb',6.6,b+1,1.85,1.25,L-b-1,'wood');
    center('stock_swept_belly',5.25,b+1.1,1.85,1.3,L-b-1.25,'wood',{angle:15,y:6.2,s:b+2.2});
    center('recoil_pad',4.65,L-.5,2.1,3.2,.5,'rubber');
    center('stock_cap',7.85,L-2.8,1.9,.18,2.2,'copper');guard(b-2,4.9,2.6);
    for(const s of [2.2,L*.45])round('barrel_jade_binding',8,s,.7,.55,'jade');
    engraving('receiver_scroll',a+.75,7,2.4,1.25,2.53,'seal');
    box('ejection_port',9.26,7.45,a+.65,.04,.85,1.65,'dark');
    box('spirit_chamber_mark',6.72,7.2,b-1.6,.06,.65,.65,'glow');
    sights(.85,b-.6,8.9);muzzle(.76,.7);
  } else if(id==='spirit_sniper') {
    const a=L*.45,b=L*.69;
    round('precision_barrel',8,1.2,.44,a,'dark');
    round('barrel_collar',8,a-1,.69,1.8,'metal');
    center('chassis_foreend',6.45,L*.26,2.2,1.1,a-L*.26+2,'ivory');
    bevel('chassis_receiver',6.55,a,2.4,1.65,b-a+.5,'ivory');
    round('bolt_receiver',8.25,a,.73,b-a,'metal');
    grip(b-1.4,6.6,4.15);guard(b-3.2,4.6,1.8);magazine(a+.9,6.6,2.25,false,'metal');
    // An open thumbhole, adjustable cheek rest and long finned barrel, not a rifle-stock recolor.
    center('stock_spine',7.15,b,1.85,.55,L-b,'ivory');
    center('stock_thumbhole_base',3.6,b-.2,1.55,.55,L-b-.2,'ivory');
    center('stock_rear_column',3.6,L-1.1,1.65,3.7,.8,'ivory');
    center('stock_cheek',7.7,b+1,2.1,.55,L-b-1.3,'jade');
    center('stock_pad',3.45,L-.3,2,4,.3,'rubber');scope(a-.1,6.7,10.95);
    for(const s of [L*.18,L*.23,L*.28])round('barrel_focus_ring',8,s,.62,.22,'copper');
    engraving('chassis_constellation',a+.8,6.7,2.35,1.15,2.43,'rune');
    box('bolt_handle_stem',8.5,7.8,b-1.3,1.65,.35,.4,'metal');
    box('bolt_knob',9.8,7.15,b-1.4,.8,.95,.75,'dark');
    for(const side of [-1,1])box('folded_bipod',8+side*1.35-.2,5.9,L*.27,.4,.45,L*.22,'dark');
    box('chassis_spirit_inlay',6.78,6.9,a+.5,.07,.18,2.2,'glow');
    center('muzzle_brake',7.25,.4,1.5,1.5,.9,'metal');muzzle(.84,.45);
  } else if(id==='spirit_grenade_launcher') {
    // Single-shot break-action silhouette: large bore + hinge + traditional short shoulder stock.
    const a=L*.43,b=L*.68;
    round('large_bore_shroud',8,.6,1.25,a,'copper');
    for(const s of [1.4,a*.52,a-.9])round('talisman_barrel_band',8,s,1.36,.45,'jade');
    engraving('barrel_scroll',2.3,7.2,a*.32,1.5,2.55,'seal');
    round('breech_band',8,a-.4,1.4,1,'dark');
    bevel('break_action_frame',6.1,a,2.45,2.7,b-a,'metal',.3);
    center('foreend',5.95,2.8,2.05,.8,a-2.3,'wood');
    for(const x of [6.55,9.05])box('hinge_pin',x,6.5,a+.3,.4,.65,.65,'edge');
    center('stock_wrist',5.2,b-.5,1.6,1.6,2,'wood',{angle:-15,y:6.4,s:b});
    center('stock_dropped_comb',5.7,b+.8,2.05,1.45,L-b-.8,'wood');
    center('stock_butt',4.1,L-2.2,2.1,2.95,2.2,'wood');
    center('stock_binding',4.05,L-1.5,2.16,3.05,.35,'copper');
    center('recoil_pad',4,L-.25,2.2,3.2,.35,'rubber');guard(b-2.2,4.7,2.5);
    // A ladder with a visible open center, not the previous single upright bar.
    for(const x of [7.35,8.4])box('ladder_sight_side',x,9.3,a+.8,.25,3,.25,'dark');
    for(let i=0;i<4;i++)center('ladder_sight_rung',9.5+i*.7,a+.8,1.25,.12,.25,'edge');
    panel(a+1.1,1.6,7,.8);muzzle(1.34,.75);
  } else if(id==='spirit_machine_gun') {
    const a=L*.42,b=L*.74;
    round('heavy_barrel',8,.7,.57,a,'dark');
    round('gas_tube',6.7,1.7,.3,a,'metal');
    bevel('receiver',6.1,a,3,2.5,b-a,'metal',.3);
    center('feed_cover',8.6,a-.4,3.25,.6,b-a+.5,'jade');
    center('vented_foreend',6.4,2.3,3,1.45,a-1.9,'dark');vents(2.8,5,3,6.9);
    for(let s=3;s<a-1;s+=1.3)round('heat_sink',8,s,.9,.3,'copper');
    grip(b-1.2,6.4,4.5);guard(b-3.4,4.6,2.3);
    center('stock_armored_upper',6.8,b,2.1,1.2,L-b,'metal');
    center('stock_armored_lower',4.4,b+1.5,2.1,2.4,L-b-1.5,'jade');
    center('stock_heel_bridge',4.4,b+.3,1.7,.4,2,'copper');
    center('stock_pad',4.25,L-.35,2.3,3.9,.45,'rubber');
    box('belt_box',4.1,3.4,a+.3,3.3,3.7,4.3,'jade');
    box('belt_box_lid',3.95,7.05,a+.2,3.55,.35,4.5,'dark');
    box('belt_box_seal',4.04,4.1,a+1,.05,2.2,2.5,'rune');
    for(const s of [a+.65,a+3.7])box('belt_box_binding',4.02,3.36,s,3.43,3.75,.25,'copper');
    for(let i=0;i<5;i++)box('exposed_feed_link',5.8+i*.32,7.3,a+.8,.23,.25,1,'edge');
    for(const side of [-1,1])box('bipod_leg',8+side*1.35-.18,3.5,L*.25,.36,3.5,.5,'dark',
      {axis:'z',angle:side*22.5,y:7,s:L*.25});
    center('carry_handle_top',10.4,a+1.7,.7,.45,3.7,'dark');
    for(const z of [a+1.7,a+5])center('carry_handle_mount',8.9,z,.55,1.55,.4,'metal');
    rail(a+1,b-a-2,9.25);panel(b-3,2.2);sights(2,b-.4,9);muzzle(.78);
  } else if(id==='starpath_spirit_gun') {
    // Original bullpup energy rifle; the feed cell sits behind the grip, unlike the service rifle.
    const a=L*.29,b=L*.79;
    round('accelerator_bore',8,.65,.48,a,'dark');
    bevel('upper_chassis',7,a,2.85,1.85,b-a,'metal',.3);
    center('lower_chassis',5.8,a+1,2.45,1.2,b-a-1,'dark');
    grip(L*.49,6.6,4.3);guard(L*.39,4.8,2.2);magazine(L*.68,6,3.5,false,'trim');
    // Rear-loaded bullpup with a solid wedge shoulder cradle and an open crystal accelerator.
    center('stock_rear_cradle',5.9,b-.4,2.8,2.75,L-b+.3,'metal');
    center('stock_crown',8.65,b-.2,2.3,.4,L-b,'copper');
    center('stock_pad',5.7,L-.25,2.85,3.25,.3,'rubber');
    for(const side of [-1,1]) {
      box('accelerator_outer_rail',8+side*1.55-.22,7.55,.85,.44,.9,a+2,'ivory');
      box('starpath_energy_strip',8+side*1.55-.23,7.88,1.15,.46,.22,a+1.3,'glow');
    }
    for(const s of [2.2,a*.65,a+1]){
      center('coil_bridge_top',8.72,s,3.5,.4,.6,'copper');center('coil_bridge_lower',6.9,s,3.5,.35,.6,'copper');
    }
    crystal('contained_star_crystal',2.5,8.55,a*.42,.75);
    engraving('star_chart',L*.61,7.2,3,1.25,2.88,'rune');
    rail(a+2,4.7,9.1);
    center('optic_bridge',9.45,a+2.8,1.7,.35,2.6,'dark');
    for(const x of [7.1,8.6])box('reflex_frame',x,9.8,a+3,.3,1.4,.4,'metal');
    center('reflex_top',11.1,a+3,1.8,.25,.4,'metal');
    panel(L*.62,2.5,7.2,1);muzzle(.73);
  } else throw Error(`Unknown firearm ${id}`);

  // Fit the complete silhouette in inventory frames without altering first-person muzzle space.
  const hand={rotation:[0,0,0],translation:[0,0,0],scale:[1,1,1]};
  return {model:{credit:'YichedeRPG 1.1.182 individually sculpted spiritual-tech firearms; pixel jade, bronze and carved seals',
    textures:{layer0:`yichederrpg:item/firearm_surface/${id}`,particle:'#layer0'},gui_light:'side',
    display:{firstperson_righthand:hand,firstperson_lefthand:hand,
      thirdperson_righthand:{rotation:[-90,0,0],translation:[0,3,1],scale:[.65,.65,.65]},
      thirdperson_lefthand:{rotation:[-90,0,0],translation:[0,3,1],scale:[.65,.65,.65]},
      gui:{rotation:[16,105,0],translation:[0,0,0],scale:[.65,.65,.65]},
      ground:{translation:[0,3,0],scale:[.35,.35,.35]},fixed:{rotation:[0,90,0],scale:[.65,.65,.65]}},elements},palette:p};
}
