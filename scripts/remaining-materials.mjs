// Repo-native indexed pixel painting. Each object has its own palette sidecar;
// these are material operations, never a shared whole-object model.
export const materialRoles=['metal','dark','wood','edge','glow','leather','gold','rune','steel','paper','red','cyan','green','purple','stone','cream','copper'];
const schemes={
 jade:['326F68','152E35','AAE7B8','573928','C69B50'],
 cinnabar:['9C403B','30222D','FFBC6C','642C30','D5AF68'],
 lapis:['34547D','182539','82D4E8','393353','BF9D66'],
 violet:['665080','292237','DDB1EC','443149','C1A16C'],
 frost:['6697AE','293D51','D4F8F4','465E68','B2C8CB'],
 bronze:['97704F','303732','8EE3CA','5E4030','D3A56F'],
 ivory:['C0B69A','393D47','FFE9AD','79453A','AA7C43'],
 verdant:['547956','22382B','DAED8B','514331','C9A05E'],
 obsidian:['4F4A64','202331','CD7FBD','45334C','A898B3']
};
const accents={adventure_handbook:'cinnabar',spirit_vein_record_book:'jade',teleport_book:'violet',skill_book_starburst_stream:'lapis',blessing_scroll:'ivory',protection_scroll:'frost',refine_transfer_scroll:'jade',enhancement_ticket:'cinnabar',supply_ticket:'verdant',mai_lottery:'cinnabar',loot_filter:'bronze',pesticide:'verdant',pill_guard_jade:'jade',animal_docking_anchor:'bronze',five_domain_altar:'cinnabar',hub_barrier_anchor:'lapis',spirit_forging_anvil:'obsidian',spirit_vein_stabilizer:'jade',spirit_guiding_array:'bronze',spirit_guiding_relay:'lapis',spirit_guiding_stake:'ivory',psynergy_turret:'obsidian',animal_transport_pass:'bronze',barrier_dew:'frost',chaos_dao_fruit:'violet',cinnabar_ink:'cinnabar',ink_bottle:'lapis',hub_barrier_upgrade_core:'jade',island_guard_medal:'cinnabar',quiver:'verdant',spirit_fluid_tank:'bronze',spirit_tide_shard:'frost',stone_dust:'bronze',unidentified_five_domain_rune:'obsidian',world_boss_armor_soul:'violet',world_boss_mark:'cinnabar',world_boss_weapon_billet:'obsidian',rift_hunter_bow_box:'verdant',rift_ring_accessory_box:'cinnabar',rift_necklace_accessory_box:'lapis',rift_unidentified_accessory_box:'violet'};
const rgb=s=>[0,2,4].map(n=>parseInt(s.slice(n,n+2),16));
const hex=a=>a.map(v=>Math.max(0,Math.min(255,Math.round(v))).toString(16).padStart(2,'0')).join('').toUpperCase();
const mix=(a,b,t)=>a.map((v,i)=>v*(1-t)+b[i]*t);
export function materialScheme(id,theme){return accents[id]||(/copper|qiankun_imprint/.test(id)?'bronze':/assassin|forget|reset/.test(id)?'violet':/warrior|explosive|nether/.test(id)?'cinnabar':/hunter|plains|_sp_/.test(id)?'verdant':/snow|diamond|high_purity|frost/.test(id)?'frost':/end|mystic|void|radiant/.test(id)?'violet':/spirit_imprint|spirit_core/.test(id)?'jade':/mage|gunner|mp_|advanced/.test(id)?'lapis':({heaven:'ivory',tempest:'jade',arcane:'lapis',void:'violet',miasma:'verdant',pyro:'cinnabar'}[theme]||'bronze'));}
export function materialAtlas(id,theme){
 const scheme=materialScheme(id,theme),[metal,dark,glow,hide,gold]=schemes[scheme];
 const bases=[metal,dark,'8C5434','A7B5BA',glow,hide,gold,dark,'76838D',/forget|reset/.test(id)?'C9BDAD':'E3D3A9','BB4B49','57BCCA','4C9B77','9671B8','69716F','EFE3C9'];
 bases.push('B56E43');
 if(id==='chaos_dao_fruit'){bases[13]='914C9E';bases[12]='64A381';}
 const palette={},grid=Array.from({length:128},()=>Array(128).fill('Ā'));
 const code=(r,s)=>String.fromCharCode(256+r*6+s);
 bases.forEach((base,r)=>{const c=rgb(base);for(let s=0;s<6;s++)palette[code(r,s)]='FF'+hex(s<3?mix(c,rgb('101825'),[.52,.32,.13][s]):s===3?c:mix(c,rgb('FFF1CE'),s===4?.20:.46));});
 const seed=[...id].reduce((a,c)=>a+c.charCodeAt(0),0);
 for(let r=0;r<16;r++)for(let y=0;y<32;y++)for(let x=0;x<32;x++){
  let s=3;const edge=Math.min(x,y,31-x,31-y),hash=(x*73+y*151+seed*13)%97;
  if(r===0||r===6||r===8||r===3){
   s=x+y<25?4:x+y>48?2:3;if(edge<2)s=y<2||x<2?5:1;
   if((x*2+y+seed)%37===0&&edge>3)s=Math.max(1,s-1);
   if(r===3)s=x<4?5:x<10?4:x<25?3:2;
  }else if([4,10,11,12,13].includes(r)){
   s=x<16-y*.2?4:x>20+y*.15?1:3;
   if(y<8&&x>9&&x<20)s=5;if(y>24)s=2;if((x+y)%29===0)s=Math.min(5,s+1);
  }else if(r===2){s=(x+Math.floor(Math.sin(y*.4)*2))%9===0?1:x%9===1?4:3;if(y===24&&x>8&&x<14)s=2;}
  else if(r===5){s=hash<9?2:hash>91?4:3;if(edge===3)s=(x+y)%4<2?5:2;if(edge<2)s=1;}
  else if(r===9||r===15){s=edge<2?1:edge<4?2:hash<8?2:hash>94?4:3;if((x===6&&y>23)||(x===24&&y<7))s=2;}
  else if(r===14){s=hash<17?2:hash>82?4:3;if((y===10&&x>2&&x<15)||(y===23&&x>12)||(x===13&&y>10&&y<15))s=1;}
  else {s=edge<2?4:hash<8?2:3;}
  grid[Math.floor(r/4)*32+y][r%4*32+x]=code(r,s);
 }
 // Split the wood tile: timber at left, genuinely metallic copper at right.
 for(let y=0;y<32;y++)for(let x=17;x<32;x++){
  const edge=Math.min(x-17,31-x,y,31-y);let s=x-17+y<18?4:x-17+y>34?2:3;
  if(edge<2)s=x<19||y<2?5:1;
  grid[y][64+x]=code(16,s);
 }
 // Ink is painted into paper UVs: broken brush strokes, not a protruding frame or attached cubes.
 const paper=/page|scroll|formula|book|ticket|lottery/.test(id);
 if(paper){const ox=32,oy=64; // paper tile index 9
  const dot=(x,y,r=1,s=2)=>{if(x>3&&x<28&&y>3&&y<28)grid[oy+y][ox+x]=code(r,s);};
  for(let col=0;col<3;col++)for(let n=0;n<5;n++){const x=5+col*8,y=5+n*5;for(let j=0;j<3;j++)if((seed+n+col+j)%4!==0)dot(x+j,y);if((seed+n)%2===0)dot(x+1,y+1);}
  // Reserve an uninterrupted central sigil field. Text sits at top/bottom and side margins.
  for(let y=10;y<23;y++)for(let x=9;x<24;x++)grid[oy+y][ox+x]=code(9,3);
  for(let x=5;x<27;x++)if(x%4!==0)dot(x,27,10,2);
 }
 // Rune tile carries fine copper/energy traces, with dark lacquer negative space.
 for(let y=4;y<28;y++)for(let x=4;x<28;x++)if((x===8&&y<21)||(y===20&&x<24)||(x===23&&y>11)||(y===11&&x>16))grid[32+y][96+x]=code(4,(x+y)%5===0?5:3);
 return {text:grid.map(r=>r.join('')).join('\n')+'\n',palette,scheme};
}
export function materialUV(role){if(role==='wood')return[65/8,1/8,79/8,31/8];if(role==='copper')return[82/8,1/8,95/8,31/8];const i=materialRoles.indexOf(role);if(i<0)throw Error('Unknown material '+role);return [(i%4*32+1)/8,(Math.floor(i/4)*32+1)/8,(i%4*32+31)/8,(Math.floor(i/4)*32+31)/8];}
