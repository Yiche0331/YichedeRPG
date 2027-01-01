// Pixel materials and UV primitives only. Each device supplies its own silhouette and palette.
// Directions follow vanilla: negative Z is north. All dimensions are in sixteenths.
import assert from 'node:assert/strict';
export const root='src/main/resources/assets/yichederrpg';
export const source='src/main/texture_sources';
export const dirs=['north','south','east','west','up','down'];
export const round=n=>+n.toFixed(4);
export const radians=deg=>deg*Math.PI/180;
export function rotate(p,{axis,origin,angle}){
 const q=p.map((a,i)=>a-origin[i]),i='zxy'.indexOf(axis),j=(i+1)%3;
 const c=Math.cos(radians(angle)),s=Math.sin(radians(angle));
 [q[i],q[j]]=[q[i]*c-q[j]*s,q[j]*c+q[i]*s];
 return q.map((v,i)=>v+origin[i]);
}
export function corners(e){
 return Array.from({length:8},(_,mask)=>{
  const p=e.from.map((v,i)=>mask&(1<<i)?e.to[i]:v);
  return e.rotation?rotate(p,e.rotation):p;
 });
}
export function fit(elements,yaw=209,pitch=27){
 // Pose the actual rotated extrema, not the bounding box of a hypothetical full cube.
 const pts=elements.flatMap(corners).map(p=>{
  const [x,y,z]=p.map(v=>v-8),a=radians(yaw),b=radians(pitch);
  return [x*Math.cos(a)+z*Math.sin(a),y*Math.cos(b)-(z*Math.cos(a)-x*Math.sin(a))*Math.sin(b)];
 });
 const bounds=[0,1].map(i=>[Math.min(...pts.map(p=>p[i])),Math.max(...pts.map(p=>p[i]))]);
 const scale=Math.min(1.25,14.65/Math.max(...bounds.map(([l,h])=>h-l)));
 const s=n=>[n,n,n],hand=(rot,r)=>({rotation:rot,scale:s(r)});
 return {gui:{...hand([pitch,yaw,0],round(scale)),translation:[...bounds.map(([l,h])=>round(-(l+h)*scale/2)),0]},
  ground:{translation:[0,3,0],scale:s(.26)},fixed:hand([0,180,0],.5),
  firstperson_righthand:hand([0,45,0],.4),firstperson_lefthand:hand([0,225,0],.4),
  thirdperson_righthand:hand([75,45,0],.375),thirdperson_lefthand:hand([75,45,0],.375)};
}
const alphabet='0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz+-=_~!@$%^&*()[]{}:;,.<>/?|';
export function indexed(rows){
 const palette={},dict=new Map();
 const text=rows.map(row=>row.map(rgba=>{
  if(!dict.has(rgba)){
   const ch=alphabet[dict.size];
   assert(ch&&/^[\dA-F]{8}$/i.test(rgba),'Invalid indexed swatch '+rgba+' at '+dict.size);
   palette[ch]=rgba.toUpperCase();dict.set(rgba,ch);
  }
  return dict.get(rgba);
 }).join('')).join('\n')+'\n';
 return {text,palette};
}
export function mix(a,b,t){
 return [0,2,4].map(i=>Math.round(parseInt(a.slice(i,i+2),16)*(1-t)+parseInt(b.slice(i,i+2),16)*t)
  .toString(16).padStart(2,'0')).join('');
}
export function shades(a){
 if(Array.isArray(a))return a;
 const light=mix(a,'ffe6ab',.23),dark=mix(a,'0c0b21',.6);
 return [dark,mix(dark,a,.43),mix(dark,a,.73),a,light,mix(light,'fff7df',.36),mix(light,'ffffff',.73)];
}
export function noise(x,y,s=0){
 let h=Math.imul(x,374761393)+Math.imul(y,668265263)+Math.imul(179424673,s);
 h=Math.imul(h^(h>>>13),1274126177);
 return ((h^(h>>>16))>>>0)%100;
}
// Swatches are complete tiny sprites, sampled in pixel multiples even on thin trim.
function texel(kind,x,y,seed){
 const n=noise(x,y,seed),line=noise(x>>2,y,seed),corner=Math.min(x,y,15-x,15-y);
 const dx=x-7.5,dy=y-7.5,r=Math.hypot(dx,dy);
 switch(kind){
  case 'metal':return corner===0?(x===15||y===15?1:4):y===1?4:y>12?2:line<10?2:n>95?4:3;
  case 'iron':return corner===0?0:corner===1?(x>13||y>13?2:4):
    (x===3||x===12)&&(y===3||y===12)?5:y<4?3:y>11?1:n<20?3:2;
  case 'gold':return y===0||x===0?5:y===15||x===15?1:[4,3,3,2,2,3,3,4,4,4,3,3,2,2,2,2][(x+y*2)%16]+(n>92?1:0);
  case 'crystal':return r>9?0:r>7?1:Math.abs(dx)+Math.abs(dy)<2.5?6:
    x===7&&y<7?5:(dx<dy?dx<-dy?4:3:dx<-dy?5:2)-(y>11?1:0);
  case 'glass':return corner===0?1:x+y===8||x+y===10||x+y===24?5:x===2||y===1?4:x>12||y>10?2:3;
  case 'stone':return [1,2,2,3,3,3,4,2][noise(x>>1,y>>1,seed)%8]+(n>86?1:n<10?-1:0);
  case 'brick':return y%8===7||(x+(y>>3)*8)%16===0?0:y%8===0?4:y%8===6?1:line>80||n>91?3:2;
  case 'wood':return y%8===7?0:y%8===0?4:Math.abs(dx+2)<3&&Math.abs(dy+4)<1?1:line<18?1:line>72?3:n>95?4:2;
  case 'liquid':return (x*2-y+32)%13<2&&line>45?6:y===1||y===0?5:y===2?4:
    (y+Math.round(1.2*Math.sin(x*.6)))%6===0?4:n>96?5:y>=12?2:3;
  case 'fire':return y<5+Math.round(Math.sin(x*1.4)*2+Math.cos(x*.7)*3)?0:
    Math.max(1,Math.min(6,Math.floor(y/2.8+Math.sin(.8*x+.16*y)+n/100)));
  case 'dial':return r>7?1:r>6?4:r>5?0:
    Math.abs(dx+dy)<1&&dx>=0||r<1.7?6:dy<=0&&r>3&&(x%3===0||y%4===0)?4:2;
  case 'vent':return corner===0?3:corner===1?1:[0,1,2,4][y%4];
  case 'cloth':return corner===0?1:corner===1?4:(x+y)%4===0?2:n<12?4:3;
  case 'ring':return r>7.2?0:r>6.1?4:r>5?1:r>3.6?(x%4<2?3:4):r>2?2:5;
  default:throw Error('Unknown texture '+kind);
 }
}
export function atlas(id,swatches,size=64){
 const keys=Object.keys(swatches),cell=size/4;
 assert(keys.length<=16,id+' has too many swatches');
 const seed=[...id].reduce((s,c)=>s+c.charCodeAt(0),0);
 const ramps={},tiles={};
 for(const [i,k] of keys.entries()){
  const [style,tone]=swatches[k],ramp=ramps[k]=shades(tone);
  tiles[k]=Array.from({length:cell},(_,y)=>Array.from({length:cell},(_,x)=>{
   const a=Math.floor(x*16/cell),b=Math.floor(y*16/cell);
   const t=texel(style,a,b,seed+i);
   return 'ff'+ramp[t];
  }));
 }
 function uv(k,w=1,h=1){
  const [key,flag]=k.split(':'),i=keys.indexOf(key);
  assert(i>=0,id+' missing material '+k);
  const x=i%4*4,y=Math.floor(i/4)*4;
  const span=f=>Math.max(Math.min(cell,Math.round(cell*f)),cell*.25)*4/cell;
  const u=flag?4:span(w/h),v=flag?4:span(h/w);
  return [x,y,x+u,y+v];
 }
 function paint(k,fn){
  assert(tiles[k],k);
  const colors=Object.fromEntries(Object.entries(ramps).map(([key,ramp])=>[key,ramp.map(v=>'ff'+v)]));
  tiles[k]=tiles[k].map((row,y)=>row.map((v,x)=>fn(x,y,colors,v,cell)??v));
 }
 function sprite(k,lines,colors,x0=0,y0=0){
  paint(k,(x,y,c,_,n)=>{
   const key=lines[Math.floor(y*16/n)-y0]?.[Math.floor(x*16/n)-x0];
   if(!colors[key])return;
   const [m,i]=colors[key].split('.');
   return c[m][+i];
  });
 }
 function material(){
  const rows=Array.from({length:size},(_,y)=>Array.from({length:size},(_,x)=>{
   const k=keys[Math.floor(y/cell)*4+Math.floor(x/cell)]??keys[0];
   return tiles[k][y%cell][x%cell];
  }));
  return indexed(rows);
 }
 return {uv,paint,sprite,material,tiles,ramps};
}
export const ember=['240f20','65132a','a42525','df4424','ff8d24','ffd34f','fff7b2'];
export const water=['092340','10517c','118cae','13b4c4','43e7de','a1ffeb','e4fff6'];
export const jade=['0a2226','135152','138678','27b398','65dfab','baffc3','efffe1'];
export function device(id,location,swatches,size=64,slot='surface'){
 const sheet=atlas(id,swatches,size),elements=[];
 let prefix='';
 const bone=name=>{prefix=name?name+':':'';};
 function box(name,x,y,z,w,h,d,mat,angle=0,axis='y',facings={}){
  const e={name:prefix+name,from:[x-w/2,y-h/2,z-d/2].map(round),to:[x+w/2,y+h/2,z+d/2].map(round),faces:{}};
  assert(w>0&&h>0&&d>0,name+' bad size');
  if(angle)e.rotation={origin:[x,y,z].map(round),axis,angle,rescale:false};
  for(const f of dirs){
   const [u,v]=['north','south'].includes(f)?[w,h]:['east','west'].includes(f)?[d,h]:[w,d];
   const role=facings[f]??mat;
   if(role!==false)e.faces[f]={texture:'#'+slot,uv:Array.isArray(role)?role:sheet.uv(role,u,v)};
  }
  elements.push(e);
  return e;
 }
 // Non-intersecting steps give a voxel chamfer without coplanar crossed faces.
 function slab(name,x,y,z,w,h,d,cut,mat,facings={}){
  assert(cut>0&&2*cut<Math.min(w,d),name+' cut');
  box(name,x,y,z,w,h,d-2*cut,mat,0,'y',facings);
  for(const s of [-1,1])box(name+'_bevel',x,y,z+s*(d-cut)/2,w-2*cut,h,cut,mat,0,'y',facings);
 }
 function ring(name,x,y,z,r,thickness,depth,mat,axis='y',sides=8){
  for(let i=0;i<sides;i++){
   const a=360*i/sides,u=Math.sin(radians(a))*r,v=Math.cos(radians(a))*r;
   // Alternating recessed mitres retain a closed inner rim without two coincident cap planes.
   const w=2*r*Math.tan(Math.PI/sides),len=depth*(i%2?.91:1);
   if(axis==='y')box(name,x+u,y,z+v,w,len,thickness,mat,a);
   else if(axis==='z')box(name,x-u,y+v,z,w,thickness,len,mat,a,'z');
   else box(name,x,y+v,z+u,len,thickness,w,mat,a,'x');
  }
 }
 function model(yaw,pitch){
  return {credit:'YichedeRPG · '+id,textures:{[slot]:'yichederrpg:'+location,particle:'#'+slot},
   elements,display:fit(elements,yaw,pitch)};
 }
 return {...sheet,id,location,elements,bone,box,slab,ring,model};
}
export function emitPixels(emit,path,{text,palette}){
 emit(source+'/'+path+'.txt',text);
 emit(source+'/'+path+'.palette.json',palette);
}
