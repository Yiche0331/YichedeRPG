// Convert the accepted native item meshes to GeckoLib bones; never redesign the silhouette.
import fs from 'node:fs';
import assert from 'node:assert/strict';
const check=process.argv.includes('--check');
const report=JSON.parse(fs.readFileSync('build/reports/named-equipment-models.json')).filter(e=>e.forward);
export function group(id,name){
 if(name.startsWith('muzzle_lip')||name.startsWith('recessed_bore'))return 'muzzle';
 if(id==='spirit_pistol')return /^(slide_|slide_top|slide_serration|ejection_port|front_sight|rear_sight)/.test(name)?'action':name.startsWith('grip_heel')?'magazine':'body';
 if(id==='spirit_revolver')return name.startsWith('cylinder')&&!name.startsWith('cylinder_latch')?'magazine':name.startsWith('hammer')?'action':'body';
 if(id==='spirit_grenade_launcher')return /^(break_action_frame|stock_|recoil_pad|pad_rib|trigger_|curved_trigger|inlaid_panel|spirit_inlay|spirit_seal|panel_fastener|ladder_sight)/.test(name)?'magazine':'body';
 if(id==='spirit_machine_gun')return /^(belt_box|exposed_feed)/.test(name)?'magazine':name.startsWith('feed_cover')?'action':'body';
 if(id==='spirit_shotgun')return name.startsWith('pump_')?'action':'body';
 if(/^(magazine_|magazine$|curved_magazine)/.test(name.replace(/_\d+$/,'')))return 'magazine';
 if(/^(charging_handle|ejection_port|bolt_|starpath_energy_strip)/.test(name))return 'action';
 return 'body';
}
function emit(file,value){const data=JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n'),data,file+' is stale');else{fs.mkdirSync(file.slice(0,file.lastIndexOf('/')),{recursive:true});fs.writeFileSync(file,data);}}
for(const entry of report){
 const m=JSON.parse(fs.readFileSync(`src/main/resources/assets/yichederrpg/models/item/${entry.id}.json`));
 if(entry.id==='spirit_pistol'){
  // Concealed inside the existing angled grip at rest; exposed only while withdrawing the magazine.
  const grip=m.elements.find(e=>e.name.startsWith('angled_grip'));
  const internal=structuredClone(grip);internal.name='magazine_body_internal';
  // The concealed magazine is metal, not the wood of its surrounding grip.
  for(const face of Object.values(internal.faces))face.uv=entry.palette.dark.uv;
  internal.from=grip.from.map(v=>v+.18);internal.to=grip.to.map(v=>v-.18);m.elements.push(internal);
 }
 const lip=8-(entry.forward-.35)*16;
 const bones=[{name:'root',pivot:[0,0,lip-8]},...['body','muzzle','action','magazine'].map(name=>({name,parent:'root',pivot:[0,0,0],cubes:[]}))];
 for(const e of m.elements){
  assert(!e.rotation?.rescale);
  const cube={origin:[8-e.to[0],e.from[1]-8,e.from[2]-8],size:e.to.map((v,i)=>v-e.from[i]),uv:{}};
  for(const [face,f] of Object.entries(e.faces))cube.uv[face]={uv:f.uv.slice(0,2),uv_size:[f.uv[2]-f.uv[0],f.uv[3]-f.uv[1]]};
  if(e.rotation){cube.pivot=[8-e.rotation.origin[0],e.rotation.origin[1]-8,e.rotation.origin[2]-8];cube.rotation=[0,0,0];cube.rotation['xyz'.indexOf(e.rotation.axis)]=e.rotation.angle*(e.rotation.axis==='z'?1:-1);}
  bones.find(b=>b.name===(e.name==='magazine_body_internal'?'magazine':group(entry.id,e.name))).cubes.push(cube);
  if(entry.id==='spirit_pistol'&&e.name.startsWith('slide_spirit_safety'))assert.equal(group(entry.id,e.name),'action','slide crystal must recoil with slide');
  if(entry.id==='spirit_shotgun'&&e.name.startsWith('pump_'))assert.equal(group(entry.id,e.name),'action','pump ornaments must not float during reload');
  if(entry.id==='spirit_machine_gun'&&e.name.startsWith('belt_box'))assert.equal(group(entry.id,e.name),'magazine','belt box bindings must follow magazine');
 }
 // Both rotation centers come from the accepted receiver, not the muzzle.
 if(entry.id==='spirit_grenade_launcher'){
  const h=m.elements.find(e=>e.name.startsWith('hinge_pin'));
  bones.find(b=>b.name==='magazine').pivot=[0,(h.from[1]+h.to[1])/2-8,(h.from[2]+h.to[2])/2-8];
 }
 if(entry.id==='spirit_revolver'){
  const h=m.elements.find(e=>e.name.startsWith('cylinder_'));
  bones.find(b=>b.name==='magazine').pivot=[0,0,(h.from[2]+h.to[2])/2-8];
 }
 emit(`src/main/resources/assets/yichederrpg/geo/firearm/${entry.id}.geo.json`,{format_version:'1.12.0','minecraft:geometry':[{description:{identifier:'geometry.'+entry.id,texture_width:16,texture_height:16,visible_bounds_width:4,visible_bounds_height:4,visible_bounds_offset:[0,0,0]},bones}]});
}
// Legal no-op resource; recoil/reload poses remain exclusively code-driven.
emit('src/main/resources/assets/yichederrpg/animations/firearm/viewmodel.animation.json',{format_version:'1.8.0',animations:{'animation.yichederrpg.firearm.reference':{loop:true,animation_length:1,bones:{}}}});
console.log(`${check?'Verified':'Generated'} ${report.length} GeckoLib firearm viewmodels from native geometry`);
