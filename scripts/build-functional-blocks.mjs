import fs from 'node:fs';
import assert from 'node:assert/strict';
import {dirname} from 'node:path';
import {storage} from './functional-chests.mjs';
import {alchemy} from './functional-alchemy.mjs';
import {infrastructure} from './functional-infrastructure.mjs';
import {landmarks} from './functional-landmarks.mjs';
import {portals} from './functional-portals.mjs';

const check=process.argv.includes('--check');
const files=new Set();
function emit(path,content){
 assert(!files.has(path),'duplicate output: '+path);
 files.add(path);
 const value=typeof content==='string'?content:JSON.stringify(content,null,2)+'\n';
 if(check){
  assert(fs.existsSync(path)&&fs.readFileSync(path,'utf8').replace(/\r\n/g,'\n')===value,
   'Stale functional block art: '+path+' (node scripts/build-functional-blocks.mjs)');
 }else{
  fs.mkdirSync(dirname(path),{recursive:true});
  fs.writeFileSync(path,value);
 }
}
for(const build of [storage,alchemy,infrastructure,landmarks,portals])build(emit);
console.log((check?'Verified ':'Generated ')+files.size+' authored facilities, variants and material sources.');
