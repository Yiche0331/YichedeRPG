import {materialAtlas,materialUV,materialRoles} from './remaining-materials.mjs';
// Low-level material/geometry tools only. Full object constructions live in explicit family modules.
export const atlas=(theme,id)=>materialAtlas(id,theme);
export function kit(id,theme='arcane'){
 const elements=[],p=Object.fromEntries(materialRoles.map(r=>[r,{uv:materialUV(r)}]));
 // Legacy copper parts formerly used the warm wood swatch. Keep timber genuinely wooden.
 const partRole=(n,r)=>r==='wood'&&(id.includes('copper_plate')||(id==='copper_arrow'&&n!=='shaft')||/copper|brass|conductor|coil|collar|^band|quench_inlay|anchor_clamp|primer_rim|connector|cross_channel/.test(n)||(id==='loot_filter'&&/neck|spout/.test(n)))?'copper':r;
 // Sub-pixel inset gives intersecting pieces distinct planes, preventing coincident-face flicker.
 const box=(n,x,y,z,w,h,d,r='metal',a=0,axis='z')=>{const e0=Math.min((elements.length+1)*.0001,Math.min(w,h,d)*.02);const e={name:n,from:[x-w/2+e0,y-h/2+e0,z-d/2+e0],to:[x+w/2-e0,y+h/2-e0,z+d/2-e0],faces:Object.fromEntries(['up','down','north','south','east','west'].map(f=>[f,{uv:p[partRole(n,r)].uv,texture:'#surface'}]))};if(a)e.rotation={origin:[x,y,z],axis,angle:a,rescale:false};elements.push(e);};
 const line=(n,a,b,z,w=.3,d=.2,r='gold')=>{const dx=b[0]-a[0],dy=b[1]-a[1];box(n,(a[0]+b[0])/2,(a[1]+b[1])/2,z,w,Math.hypot(dx,dy)+.01,d,r,-Math.atan2(dx,dy)*180/Math.PI);};
 const path=(n,p,z,w=.3,d=.2,r='gold')=>{for(let i=1;i<p.length;i++)line(n,p[i-1],p[i],z-i*.004,w,d,r);};
 const ring=(n,x,y,z,rx,ry,r='gold',start=0,end=360,count=12,w=.4,d=.6)=>path(n,Array.from({length:count+1},(_,i)=>{const a=(start+(end-start)*i/count)*Math.PI/180;return[x+rx*Math.cos(a),y+ry*Math.sin(a)];}),z,w,d,r);
 const bevel=(n,x,y,z,w,h,d,r='metal',cut=.4)=>{cut=Math.min(cut,w*.3,d*.3);box(n,x,y,z,w,h,d-cut*2,r);box(n,x,y,z,w-cut*2,h,d,r);for(const a of [-1,1])for(const b of [-1,1])box(n+'_bevel',x+a*(w/2-cut),y,z+b*(d/2-cut),cut*Math.SQRT2,h,cut*Math.SQRT2,r,45,'y');};
 const gem=(n,x,y,z,w,h,r='glow')=>{bevel(n,x,y,z,w,h*.62,w*.72,r,w*.22);box(n+'_upper_facet',x,y+h*.35,z,w*.58,h*.17,w*.42,r);box(n+'_point',x,y+h*.47,z,w*.26,h*.1,w*.26,r);box(n+'_lower_facet',x,y-h*.38,z,w*.55,h*.16,w*.4,r);box(n+'_glint',x-w*.23,y+h*.08,z-w*.365,.14,h*.32,.05,'cream');};
 const glyph=(kind,x,y,z,size=1,r='gold')=>{
  const b=(dx,dy,w,h,a=0)=>box('sigil_'+kind,x+dx*size,y+dy*size,z,w*size,h*size,.12,r,a);
  const l=(a,c)=>line('sigil_'+kind,[x+a[0]*size,y+a[1]*size],[x+c[0]*size,y+c[1]*size],z,.25*size,.12,r);
  if(kind==='blade'){l([-1,-1.5],[1,1.5]);l([-.9,-.4],[.3,-1.2]);}
  else if(kind==='arrow'){l([0,-1.6],[0,1.5]);l([-1,.4],[0,1.5]);l([1,.4],[0,1.5]);}
  else if(kind==='shield')path('sigil_shield',[[x-size,y+size],[x+size,y+size],[x+size,y-.5*size],[x,y-1.5*size],[x-size,y-.5*size],[x-size,y+size]],z,.24*size,.12,r);
  else if(kind==='cross'){b(0,0,.35,3);b(0,0,2.4,.35);}
  else if(kind==='star'){b(0,0,.3,3);b(0,0,3,.3);b(0,0,.3,2.4,45);b(0,0,.3,2.4,-45);}
  else if(kind==='wave'){l([-1.4,-.4],[-.5,.5]);l([-.5,.5],[.4,-.3]);l([.4,-.3],[1.3,.4]);}
  else if(kind==='bolt'){path('sigil_bolt',[[x+.6*size,y+1.5*size],[x-.6*size,y],[x+.5*size,y],[x-.7*size,y-1.5*size]],z,.3*size,.12,r);}
  else if(kind==='eye'){ring('sigil_eye',x,y,z,1.4*size,.7*size,r,0,360,8,.2*size,.12);b(0,0,.35,1);}
  else if(kind==='leaf'){l([-.8,-1.3],[.8,1.3]);l([-.8,-1.3],[-1,1]);l([-1,1],[.8,1.3]);}
  else if(kind==='gate'){l([-1,-1.4],[-1,1.4]);l([-1,1.4],[1,1.4]);l([1,1.4],[1,-1.4]);b(0,-1.4,2.4,.3);}
  else if(kind==='question'){path('sigil_question',[[x-size,y+size],[x,y+1.5*size],[x+size,y+size],[x,y],[x,y-.5*size]],z,.25*size,.12,r);b(0,-1.3,.3,.3);}
  else {ring('sigil_orbit',x,y,z,1.3*size,1.3*size,r,0,360,8,.22*size,.12);b(0,0,.6,.6,45);}
 };
 return {box,line,path,ring,gem,bevel,glyph,elements,model(block=false){return{credit:'YichedeRPG per-object material/construction revision / 1.1.167',...(block?{parent:'minecraft:block/block'}:{}),textures:{surface:`yichederrpg:item/remaining_surface/${id}`,particle:'#surface'},elements,display:block?{gui:{rotation:[30,225,0],scale:[.6,.6,.6]},ground:{translation:[0,3,0],scale:[.3,.3,.3]},firstperson_righthand:{rotation:[0,45,0],scale:[.4,.4,.4]},thirdperson_righthand:{rotation:[75,45,0],scale:[.375,.375,.375]}}:{gui:{rotation:[10,-20,0],scale:[.9,.9,.9]},ground:{translation:[0,3,0],scale:[.35,.35,.35]},fixed:{scale:[.6,.6,.6]},firstperson_righthand:{rotation:[0,-20,0],scale:[.5,.5,.5]},firstperson_lefthand:{rotation:[0,20,0],scale:[.5,.5,.5]},thirdperson_righthand:{scale:[.4,.4,.4]},thirdperson_lefthand:{scale:[.4,.4,.4]}}};}};
}
