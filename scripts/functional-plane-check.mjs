// Test overlapping, co-directed planes after rotations. Shared edges and touching opposite
// faces are intentional. Compare projections using the separating axes of both rectangles.
import {corners} from './functional-art.mjs';
const vec=(a,b)=>a.map((x,i)=>x-b[i]);
const dot=(a,b)=>a.reduce((s,x,i)=>s+x*b[i],0);
function planes(e){
 const pts=corners(e),out=[];
 for(const [k,faces] of [['west','east'],['down','up'],['north','south']].entries()){
  const i=1<<k,j=1<<((k+1)%3),l=1<<((k+2)%3);
  for(const [side,dir] of faces.entries()){
   if(!e.faces[dir])continue;
   const s=side*i,r=[s,s+j,s+j+l,s+l].map(v=>pts[v]);
   const normal=vec(pts[s],pts[s^i]);
   if(!Math.hypot(...normal))normal[k]=side?1:-1;
   const norm=normal.map(n=>n/Math.hypot(...normal));
   out.push({name:e.name,dir,norm,key:[...norm,dot(norm,r[0])].map(v=>Math.round(v*1000)).join(','),r,
    axes:[vec(r[1],r[0]),vec(r[3],r[0])]});
  }
 }
 return out;
}
function above(a,b){
 for(const axis of [...a.axes,...b.axes]){
  const range=p=>p.r.map(v=>dot(axis,v));
  const m=range(a),n=range(b);
  if(Math.min(Math.max(...m),Math.max(...n))-Math.max(Math.min(...m),Math.min(...n))<=.0005*Math.hypot(...axis))return false;
 }
 return true;
}
export function coplanar(elements){
 const planesByKey=new Map(),pairs=new Set();
 for(const e of elements){
  for(const f of planes(e)){
   const others=planesByKey.get(f.key)??[];
   for(const o of others)if(above(f,o))pairs.add(o.name+'/'+f.name+'/'+f.dir);
   others.push(f);planesByKey.set(f.key,others);
  }
 }
 return [...pairs];
}
