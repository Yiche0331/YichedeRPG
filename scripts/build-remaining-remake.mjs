import fs from 'node:fs';
import crypto from 'node:crypto';
import assert from 'node:assert/strict';
import {kit,atlas} from './remaining-model-kit.mjs';
import {paperDesigns} from './remaining-paper-designs.mjs';
import {resourceDesigns} from './remaining-resource-designs.mjs';
import {blockDesigns} from './remaining-block-designs.mjs';
import {eggDesigns} from './remaining-egg-designs.mjs';
import {refine} from './remaining-refinements.mjs';
import {refineBlock} from './remaining-block-refinements.mjs';
import {teleportBookDesign} from './teleport-book-pixels.mjs';
import {paperPixelDesigns} from './paper-item-pixels.mjs';
import {herbs,checkHerbs} from './medicinal-herbs.mjs';
const designs={...paperDesigns,...resourceDesigns,...blockDesigns,...eggDesigns,teleport_book:teleportBookDesign,...paperPixelDesigns};
const remadePaths=new Set(Object.entries(designs).flatMap(([id,d])=>[
 `src/main/resources/assets/yichederrpg/models/${d.block?'block':'item'}/${id}.json`,
 ...(d.block?[`src/main/resources/assets/yichederrpg/models/item/${id}.json`]:[])]));
const check=process.argv.includes('--check'),root='src/main/resources/assets/yichederrpg',items=[];
const baseline=JSON.parse(fs.readFileSync('docs/model-remake/remaining-baseline.json'));
assert.equal(baseline.baselineVersion,'1.1.165');assert.equal(baseline.items.length,308);
const manifestPath='scripts/remaining-remake-manifest.json';
const old=fs.existsSync(manifestPath)?JSON.parse(fs.readFileSync(manifestPath)):null;
// Git on Windows and Unix may check out identical JSON with different line endings.
// Keep the PNG check byte-exact; only canonicalize CRLF in text.
const hash=p=>crypto.createHash('sha256').update(p.endsWith('.json')
  ? fs.readFileSync(p,'utf8').replace(/\r\n/g,'\n') : fs.readFileSync(p)).digest('hex');
function emit(file,value){const data=typeof value==='string'?value:JSON.stringify(value,null,2)+'\n';if(check)assert.equal(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n'),data,file);else{fs.mkdirSync(file.slice(0,file.lastIndexOf('/')),{recursive:true});fs.writeFileSync(file,data);}}
function preserved(id,batch){
 if(batch===3&&(/^(skill_book|mp_skill_book|sp_skill_book|random_skill_book|select_skill_book)/.test(id)))return ['skill_book_icons','既有專用技能圖記、書脊與職業／稀有度裝幀；屬同系列書籍，保留已重繪貼圖。','scripts/redesign_skill_book_textures.py'];
 if(batch===4){
  if(/_pill(_formula)?$/.test(id))return ['alchemy_pills_and_recipes','既有丹藥與对应丹方圖樣，藥丸和配方紙可區分，保留煉丹系列像素外觀。', 'build/reports/remaining-before-4.png'];
  if(/powder|ash/.test(id))return ['powder_materials','既有散粉堆輪廓與對應原料色澤，保持材料用像素圖示，不額外改成容器。','build/reports/remaining-before-4.png'];
  if(id==='animal_feed')return [id,'既有飼料袋與穀粒圖樣可辨識用途，保留。','build/reports/remaining-before-4.png'];
  return ['alchemy_liquids','已核對既有藥液／精華的專用瓶形、結晶或容器圖樣；保留系列色彩與功效辨識。','build/reports/remaining-before-4.png'];
 }
 if(batch===5){
  if(id.endsWith('_alchemy_furnace'))return ['alchemy_furnaces','既有立體煉丹爐與分級 reworked 材質，保留爐體系列、開口與靈火表現。','src/main/resources/assets/yichederrpg/models/block/template_alchemy_furnace_base.json'];
  if(/^(jiezi|qiankun|xumi)_chest/.test(id))return ['dimensional_chests','已有單箱／雙箱專用貼圖、乾坤／須彌印記及原生開蓋動畫；不替換為無動畫靜態箱。','gradle/dimensional_storage_textures.gradle'];
  if(id==='dungeon_reward_chest')return ['legacy_resource','舊地城箱資源：目前 ModBlocks 無此註冊；保留相容資源，不宣稱為已重製或現役遊戲物品。','src/main/java/com/yichede/yichederrpg/registry/ModBlocks.java'];
  if(/^chaos_fruit_tree_(leaves|log|roots)$/.test(id))return ['chaos_tree','保留物品定義及方塊物品的原生輪廓；1.1.206 樹庭改用獨立的木紋、根系和開花葉材質。','src/main/texture_sources/block/chaos_grove'];
  if(id.startsWith('chaos_fruit_tree_'))return ['chaos_tree','樹木系列保留方塊木紋、葉片、根系及原生幼苗輪廓，避免不必要更動成長與環境外觀。','build/reports/remaining-before-5.png'];
  if(id.endsWith('_spirit_stone_ore')||id==='spirit_stone_ore')return ['spirit_ores','礦石保留原生整格岩石與嵌礦紋理，避免與地形及採掘外觀脫節。','build/reports/remaining-before-5.png'];
  if(['spirit_farmland','spirit_farmland_infuser','spirit_fluid_pipe','spirit_fluid_pump','spirit_gathering_platform'].includes(id))return ['existing_spirit_infrastructure','已有用途對應的耕地／注液、管接、泵體或聚靈結構與靈液材質；保留多方塊狀態及既有重製外觀。',baseline.items.find(r=>r.id===id).models.at(-1)];
 }
 if(batch===6&&(/spirit_stone$|^refine_stone_|^repair_stone$|^space_stone$/.test(id)))return ['faceted_gemstones','既有礦石／精煉石切面、材質與階級色澤清楚，保留像素寶石系列。','build/reports/remaining-before-6.png'];
 throw Error('Unreviewed item: '+id);
}
checkHerbs();
for(const row of baseline.items){
 const id=row.id,d=designs[id];
 if(id==='spirit_tempering_table'){
  items.push({id,batch:row.batch,action:'retired',version:'1.1.172',reason:'Merged into spirit_forging_anvil; historical artwork only, no registered block/item.'});
  continue;
 }
 if(herbs.has(id)){
  const {version,family,theme,concept,parent,elements}=herbs.get(id);
  items.push({id,batch:row.batch,action:'remade',version,family,theme,materialScheme:'inherited',
   generated:false,block:false,scope:'medicinal_crop',modelPath:'item/'+id,parent,concept,cubes:elements});
  continue;
 }
 if(d?.parent){
  // Hand-authored inventory poses inherit the live model. Never regenerate a second mesh or atlas.
  const modelPath='item/'+id;
  const pose=JSON.parse(fs.readFileSync(root+'/models/'+modelPath+'.json'));
  assert.equal(pose.parent,'yichederrpg:'+d.parent);
  assert(pose.display&&!pose.textures&&!pose.elements,'Expected display-only item: '+id);
  const parent=JSON.parse(fs.readFileSync(root+'/models/'+d.parent+'.json'));
  items.push({id,batch:row.batch,action:'remade',version:d.version,family:d.family,theme:d.theme,materialScheme:'inherited',
   generated:false,block:false,scope:'harvested_item',modelPath,parent:d.parent,concept:d.concept,cubes:parent.elements.length});
  continue;
 }
 if(d){const k=kit(id,d.theme);if(!d.generated){d.build(k);assert(refineBlock(id,k)||refine(id,k),'Missing individual construction revision: '+id);}
  const model=d.generated?d.model:k.model(!!d.block),modelPath=`${d.block?'block':'item'}/${id}`;
  emit(`${root}/models/${modelPath}.json`,model);
  if(d.block)emit(`${root}/models/item/${id}.json`,{parent:'yichederrpg:'+modelPath});
  const material=d.generated?{text:d.texture,palette:d.palette,scheme:d.materialScheme||'vanilla_egg'}:atlas(d.theme,id);
  emit(`src/main/texture_sources/item/remaining_surface/${id}.txt`,material.text);
  emit(`src/main/texture_sources/item/remaining_surface/${id}.palette.json`,material.palette);
  items.push({id,batch:row.batch,action:'remade',version:d.version||'1.1.167',family:d.family,theme:d.theme,materialScheme:material.scheme,generated:!!d.generated,block:!!d.block,scope:d.scope||'model_and_materials',modelPath,concept:d.concept,cubes:model.elements?.length||0});
 }else{const [family,reason,evidence]=preserved(id,row.batch);
  // Freeze the pre-edit sources and their referenced PNGs, not just a preservation checkbox.
  let files=[row.definition,...row.models].filter(fs.existsSync);
  for(const model of row.models.filter(fs.existsSync)){const j=JSON.parse(fs.readFileSync(model));for(const t of Object.values(j.textures||{}))if(t.startsWith('yichederrpg:')){const p='build/resources/main/assets/yichederrpg/textures/'+t.slice(12)+'.png';if(fs.existsSync(p))files.push(p);}}
  if(/^(jiezi|qiankun|xumi)_chest/.test(id))for(const suffix of ['','_left','_right'])files.push('build/resources/main/assets/yichederrpg/textures/entity/chest/'+id+suffix+'.png');
  const prior=old?.items.find(r=>r.id===id)?.preservedResources;
  const remadeDependencies=files.filter(p=>remadePaths.has(p));
  const locked=(prior||[...new Set(files)].filter(p=>!remadePaths.has(p)).sort().map(path=>({path,sha256:hash(path)}))).filter(r=>!remadePaths.has(r.path));
  for(const r of locked)assert.equal(hash(r.path),r.sha256,'Preserved asset drift: '+r.path);
  const version=family==='chaos_tree'&&id!=='chaos_fruit_tree_sapling'?'1.1.206':'1.1.166';
  items.push({id,batch:row.batch,action:'reviewed_preserved',version,family,reason,evidence,remadeDependencies,preservedResources:locked});
 }
}
assert(Object.keys(designs).every(id=>baseline.items.some(r=>r.id===id)),'design outside baseline');
const counts={reviewed:items.length,remade:items.filter(r=>r.action==='remade').length,reviewedPreserved:items.filter(r=>r.action==='reviewed_preserved').length,retired:items.filter(r=>r.action==='retired').length};
emit(manifestPath,{version:'1.1.208',batch:'remaining',baseline:'docs/model-remake/remaining-baseline.json',familyPolicy:'Only explicitly recorded same-series items share construction. 96 active native constructions; 15 pixel eggs, one pixel teleport book, six related skill pages, four related page packs and three individually designed tickets. 1.1.172 retires the standalone tempering table after merging its function into the forging anvil; artwork unchanged. The harvested Chaos Dao Fruit inherits its own ripe tree model. Each of the 12 medicinal crops has its own silhouette and only shares its mature geometry with its own harvested item.',counts,items});
console.log(JSON.stringify(counts));
