import fs from 'node:fs';
import assert from 'node:assert/strict';
const base='src/main/java/com/yichede/yichederrpg/';
const read=p=>fs.readFileSync(p,'utf8').replaceAll('\r\n','\n');
const source=p=>read(base+p+'.java');
const forge=source('menu/SpiritForgingAnvilMenu'),temper=source('menu/SpiritTemperingMenu');
const access=source('menu/SpiritWorkshopAccess');
for(const file of ['registry/ModBlocks','registry/ModItems','registry/ModCreativeTabs','client/ClientFunctionalBlockHelper'])
 assert(!source(file).includes('SPIRIT_TEMPERING_TABLE'),file+' retired registration');
assert(!fs.existsSync(base+'block/SpiritTemperingTableBlock.java'));
assert(read('build.gradle').includes("def retiredItemIds = ['spirit_tempering_table'] as Set"),'legacy model conversion must not recreate retired item');
for(const path of ['data/yichederrpg/recipe/spirit_tempering_table.json','data/yichederrpg/loot_table/blocks/spirit_tempering_table.json','assets/yichederrpg/items/spirit_tempering_table.json','assets/yichederrpg/blockstates/spirit_tempering_table.json']) {
 assert(!fs.existsSync('src/main/resources/'+path),'retired source '+path);
 assert(!fs.existsSync('build/resources/main/'+path),'retired packaged resource '+path);
}
for(const path of fs.readdirSync('src/main/resources/data',{recursive:true}).filter(p=>p.endsWith('.json')))
 assert(!read('src/main/resources/data/'+path).includes('yichederrpg:spirit_tempering_table'),'dangling data reference '+path);
const altar=JSON.parse(read('src/main/resources/data/yichederrpg/recipe/spirit_talisman_altar.json'));
assert.equal(altar.key.T.item,'yichederrpg:spirit_forging_anvil');
// These are source contracts, not a replacement for multiplayer/in-world acceptance.
assert(forge.includes('new SpiritTemperingMenu(id, inventory, blockEntity)'));
assert(temper.includes('SpiritWorkshopAccess.openPage(source, player, source)'));
for(const text of [forge,temper]) {
 assert(text.includes('SpiritWorkshopAccess.isValid('));
 assert(text.includes('index < 0 || index >= slots.size()'));
}
assert(temper.includes('if (!player.level().isClientSide()) {\n            clearContainer(player, container);'));
assert(!forge.includes('clearContainer(player, container)'),'persistent forge items stay in block');
assert(forge.includes('if (!slot.mayPickup(player)) return ItemStack.EMPTY;'));
assert(forge.includes('slot.onTake(player, index == SLOT_RESULT ? result : stack)'),'shift result is charged even when source empties');
for(const guard of ['source == null','source.isRemoved()','getBlockEntity(source.getBlockPos()) != source','player.level() == source.getLevel()','<= 64.0D','remote.matches(player, source.getLevel(), source.getBlockPos())','remote.changePage(player, source, page)']) assert(access.includes(guard),guard);
assert(!access.includes('yichederrpg.warship.'),'workshop cannot open ship sessions directly');
const remote=source('warship/WarshipRemoteMenuSession');
for(const guard of ['ship.canModify(player)','player.level() == ship.level()','ship.systemsReady()','session.shipId().equals(ship.getUUID())','ship.containsShadowBlock(pos)','isActiveFor(player, ship)']) assert(remote.includes(guard),guard);
const change=remote.slice(remote.indexOf('boolean changePage('));
const authorize=change.indexOf('!isActiveFor(player, ship)');
const open=change.indexOf('RpgMenuBridge.openResult(player, page).isPresent()');
assert(authorize>=0 && authorize<open && open<change.indexOf('if (opened) open(player, ship)'), 'renew only an authorized, successful remote menu change');
for(const p of ['StartSpiritTemperingPacket','SetSpiritForgingAnvilNamePacket']) {
 const text=source('network/packet/'+p);
 assert(text.includes('menu.containerId != packet.containerId() || !menu.stillValid(player)'),p+' session/access validation');
}
for(const locale of ['zh_tw','zh_cn','en_us']) {
 const lang=JSON.parse(read('src/main/resources/assets/yichederrpg/lang/'+locale+'.json'));
 for(const key of ['forging','tempering','keep_items','return_items']) assert(lang['screen.yichederrpg.workshop.'+key]);
}
const layouts=[];
for(const [name,width,height,hotbar,bottom] of [['SpiritForgingAnvil',232,254,208,230],['SpiritTempering',244,218,170,194]]) {
 const screen=source('client/gui/screen/'+name+'Screen');
 assert(screen.includes(`${width}, ${height});`));
 const tabs=[...screen.matchAll(/\.bounds\(leftPos \+ (\d+), topPos \+ (\d+), (\d+), (\d+)\)/g)].map(m=>m.slice(1).map(Number));
 assert.equal(tabs.length,2);
 for(const [x,y,w,h] of tabs){assert(y===bottom&&y>hotbar+18&&x>=0&&x+w<width&&y+h<height,'tab inside panel, outside inventory');}
 assert(tabs[0][0]+tabs[0][2]<tabs[1][0]);
 layouts.push({name,width,height,hotbar,tabs});
}
fs.mkdirSync('build/reports',{recursive:true});
fs.writeFileSync('build/reports/spirit-workshop-1.1.172.json',JSON.stringify({version:'1.1.172',layouts,validation:'Source contracts and layout bounds; native codecs and registrations checked by Java regression. No live client/server/save acceptance.'},null,2));
console.log('PASS: merged workshop references, page/source contracts, session guards, inventory lifecycle contracts, translations and footer layout bounds.');
