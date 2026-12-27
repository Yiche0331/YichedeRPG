// Deterministic editable models and indexed-pixel atlases; --check never edits sources.
import fs from 'node:fs';
import path from 'node:path';
import {firearmModel} from './firearm-models.mjs';
import {firearmPalette,firearmAtlas} from './firearm-materials.mjs';
import {equipmentModel,equipmentItemDefinition} from './nonfirearm-models.mjs';
import {equipmentAtlas} from './equipment-materials.mjs';
import {fileURLToPath} from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const models=path.join(root,'src/main/resources/assets/yichederrpg/models/item');
const report=[],checking=process.argv.includes('--check');
const firearmsOnly=process.argv.includes('--firearms-only');
function writeModel(file,model){
 if(checking){
  if(JSON.stringify(JSON.parse(fs.readFileSync(file,'utf8')))!==JSON.stringify(model))throw Error('Model source drift: regenerate '+file);
 }else fs.writeFileSync(file,JSON.stringify(model,null,2)+'\n');
}
const names={
 rift_judicator:'blade',void_fault_axe:'axe',starfall_hunter_bow:'bow',rift_judgment_crossbow:'crossbow',
 abyss_echo_trident:'trident',gatebreaker_mace:'mace',shadowstep_dagger:'dagger',venomfang_dagger:'dagger',
 bloodtrace_dualblade:'dual',nightcrow_dagger:'dagger',soulbreaker_stiletto:'stiletto',phantom_fang_dagger:'dagger',
 apprentice_staff:'staff',pyrocore_staff:'staff',thundercall_staff:'staff',froststar_staff:'staff',tempest_staff:'staff',astral_staff:'staff',
 myriad_tribulation_sword:'blade',worldbreaker_axe:'axe',phantom_twin_daggers:'dual',heavenstring_bow:'bow',myriad_arcane_staff:'staff',
 frostmoon_string_bow:'bow',thunderfeather_bow:'bow',bloodthorn_night_bow:'bow',void_draw_bow:'bow',miasma_vine_bow:'bow',dawnstar_piercer_bow:'bow',
 spirit_pistol:'gun',spirit_revolver:'gun',spirit_smg:'gun',spirit_rifle:'gun',spirit_shotgun:'gun',spirit_sniper:'gun',
 spirit_grenade_launcher:'gun',spirit_machine_gun:'gun',starpath_spirit_gun:'gun'
};
// Values mirror FirearmTrajectory.profile, verified by check-equipment-models.mjs.
const forward={spirit_pistol:.98,spirit_revolver:1.05,spirit_smg:1.22,spirit_rifle:1.48,spirit_shotgun:1.42,
 spirit_sniper:1.76,spirit_grenade_launcher:1.34,spirit_machine_gun:1.68,starpath_spirit_gun:1.56};
for(const [id,kind] of Object.entries(names)){
 const gun=kind==='gun',folder=gun?'firearm_surface':'equipment_surface';
 if(firearmsOnly&&!gun){
  const result=equipmentModel(id,kind);
  report.push({id,kind,elements:result.model.elements.length,palette:result.palette,forward:null});
  continue;
 }
 const file=path.join(root,'src/main/texture_sources/item',folder,id+'.txt'),source=gun?firearmAtlas(id):equipmentAtlas(id);
 if(checking){if(fs.readFileSync(file,'utf8').replace(/\r\n/g,'\n')!==source)throw Error('Atlas source drift '+id);}
 else {fs.mkdirSync(path.dirname(file),{recursive:true});fs.writeFileSync(file,source);}
 const build=(draw=0,loaded=null)=>gun?firearmModel(id,firearmPalette(id),forward[id]):equipmentModel(id,kind,draw,loaded);
 const result=build();writeModel(path.join(models,id+'.json'),result.model);
 report.push({id,kind,elements:result.model.elements.length,palette:result.palette,forward:forward[id]??null});
 if(kind==='bow'||kind==='crossbow'){
  for(let i=0;i<3;i++)writeModel(path.join(models,id+'_pulling_'+i+'.json'),build(i+1).model);
  if(kind==='crossbow')for(const suffix of ['arrow','firework'])writeModel(path.join(models,id+'_'+suffix+'.json'),build(3,suffix).model);
  writeModel(path.join(root,'src/main/resources/assets/yichederrpg/items',id+'.json'),equipmentItemDefinition(id,kind));
 }
}
fs.mkdirSync(path.join(root,'build/reports'),{recursive:true});
fs.writeFileSync(path.join(root,'build/reports/named-equipment-models.json'),JSON.stringify(report,null,2)+'\n');
console.log(`${checking?'Verified':'Generated'} ${report.length} named weapon models, draw states and indexed atlases; original bitmaps preserved.`);
