import {indexed,noise,shades,emitPixels,root} from './functional-art.mjs';

// PANEL / TRIM / FRAME / GEM / INSET / SILK / BRIGHT / CREST
// Every cube unwraps within one cell (2 * (15 + 14) by 14 + 9 at the largest).
const materials={
 qiankun_chest_i:['a65e35','ce8340','53332b','33cbba','724c35','ac3134','ffdf96','5aa9af'],
 qiankun_chest_ii:['8b4a36','e5ae52','49322d','44e4d3','5b3b35','b91f29','ffe7ae','38bdc6'],
 qiankun_chest_iii:['733438','e8a730','312237','6cf2bd','472434','ba2436','97fff1','efc046'],
 xumi_chest_i:['47768a','cc8848','354356','5fdbed','34577a','9a4244','fbd474','d67d42'],
 xumi_chest_ii:['4068ad','bfad98','2f325a','7fc3fc','45366a','7652a0','88f6ed','c0d8fa'],
 xumi_chest_iii:['59468f','d39c4f','2d2345','e594fe','28304e','a6629d','ffdd8a','f197c7'],
 jiezi_chest:['198f78','eba93c','1d464f','48dca6','584377','95446b','ffda78','824486']
};
export const chests=Object.keys(materials);
export function storage(emit){
 for(const [id,colors] of Object.entries(materials)){
  const p=colors.map(shades),seed=chests.indexOf(id);
  const rows=Array.from({length:128},(_,v)=>Array.from({length:128},(_,u)=>{
   const idx=(u>>6)+2*(v>>5),x=u%64,y=v%32,n=noise(x,y,seed),l=noise(x>>2,y,seed);
   let i=3;
   switch(idx){
    case 0:
     if(id.startsWith('qiankun'))i=y%4===0?1:y%4===1?4:l<23?2:n>94?4:3;
     else if(id.startsWith('xumi'))i=y%4===1?4:y%4===0?1:(x+y)%7===0?2:3;
     else i=(x+y)%7===0?5:x%5===1?4:y%3===1?2:3;
     break;
    case 1:i=(x+y)%5===0?5:(y%4===0||x%5===1)?2:n>78?4:3;break;
    case 2:i=y%5===0?1:x%13===2&&y%5===2?4:n<24?3:2;break;
    case 3:i=(x+y)%4<1?6:(x-y+32)%5===1?2:y%4===0?4:3;break;
    case 4:i=y%6===1||x%12===0?1:x%6===3||y%6===4?4:n>65?3:2;break;
    case 5:i=(x-y)%5===0?4:(x+y)%4===0?2:3;break;
    case 6:i=x%3===1||y%3===2?5:3;break;
    case 7:{
     const dx=x%6-2.5,dy=y%6-2.5;
     if(Math.abs(dx)+Math.abs(dy)<=2)return 'ff'+p[3][dy<0?5:3];
     if(Math.abs(dx)+Math.abs(dy)===3)return 'ff'+p[1][4];
     i=dx>0?1:2;break;
    }
   }
   return 'ff'+p[idx][i];
  }));
  emitPixels(emit,'entity/chest/'+id,indexed(rows));
  // Breaking particles use the (separate) block atlas, not the global chest sheet.
  emitPixels(emit,'block/'+id,indexed(rows.slice(0,16).map(r=>r.slice(0,16))));
  emit(root+'/items/'+id+'.json',{model:{type:'minecraft:special',base:'minecraft:item/chest',
   model:{type:'yichederrpg:condensed_chest',tier:id}}});
 }
}
