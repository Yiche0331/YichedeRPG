// Local 26.2 vanilla spawn-egg reference: generated flat item and 16px shaded egg silhouette.
const mask=['................','................','......####......','.....######.....','....########....','....########....','...##########...','...##########...','..############..','..############..','..############..','..############..','...##########...','....########....','.....######.....','................'];
const entries=[
 ['ancient_cave_lord','776557','B6AA81','岩褐殼、古金斑'],['five_domain_guardian','B7B0A0','438B7F','灰白殼、青玉斑'],
 ['five_domain_desert_guardian','D6BD82','78633D','砂黃殼、深褐斑'],['five_domain_end_guardian','3F344F','BF76D5','深紫殼、終界紫斑'],
 ['five_domain_frost_guardian','BBDEE5','467694','冰白殼、深冰藍斑'],['five_domain_nether_guardian','55362C','DC7540','熔岩褐殼、灼橙斑'],
 ['five_domain_plains_guardian','80A16A','455536','苔綠殼、樹皮斑'],['hub_raid_boss','3D505C','C36064','黑鐵殼、赤色斑'],
 ['mummy','C6B38D','797052','亞麻殼、風化褐斑'],['mummy_captain','BDA778','506B76','古金殼、青銅斑'],
 ['nest_elite_brute','796B65','B89671','岩灰殼、赭金斑'],['nest_elite_frost_golem','9DCED4','EFF5E1','青冰殼、霜白斑'],
 ['nest_elite_storm_hunter','536B8E','D8C679','靛藍殼、雷黃斑'],['nest_elite_void_caster','725F89','B9A1D7','虛空紫殼、淺紫斑'],
 ['world_boss_avatar','4C5B74','D3AD64','星藍殼、星金斑']];
const shade=(hex,t)=>hex.match(/../g).map(v=>Math.round(Math.max(0,Math.min(255,parseInt(v,16)*t))).toString(16).padStart(2,'0')).join('').toUpperCase();
export const eggDesigns=Object.fromEntries(entries.map(([name,base,spot,detail],index)=>{
 const id=name+'_spawn_egg',pixels=mask.map(r=>[...r]),palette={'.':'00000000'};
 for(let i=0;i<10;i++)palette[String.fromCharCode(65+i)]='FF'+shade(i<5?base:spot,[.44,.66,.85,1,1.16][i%5]);
 const clusters=[[6,4,2,2],[10,6,2,2],[4,8,2,3],[8,9,3,2],[11,11,2,2],[6,12,2,1]];
 for(let y=0;y<16;y++)for(let x=0;x<16;x++)if(mask[y][x]==='#'){
  const rim=[[-1,0],[1,0],[0,-1],[0,1]].some(([dx,dy])=>mask[y+dy]?.[x+dx]!=='#');
  const patch=clusters.some(([cx,cy,w,h],j)=>{const shift=(index+j)%3-1;return x>=cx+shift&&x<cx+shift+w&&y>=cy&&y<cy+h;});
  let tone=rim?(x<7&&y<9?2:0):x+y<13?4:x+y>21?2:3;
  pixels[y][x]=String.fromCharCode(65+(patch?5:0)+tone);
 }
 return [id,{family:'creature_spawn_eggs',theme:'vanilla_pixels',concept:'原版風格 16×16 像素生成蛋：'+detail,generated:true,
  texture:pixels.map(r=>r.join('')).join('\n')+'\n',palette,
  model:{parent:'minecraft:item/generated',textures:{layer0:'yichederrpg:item/remaining_surface/'+id}}}];
}));
