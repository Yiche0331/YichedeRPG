import {device,noise,root,water} from './functional-art.mjs';

// A single 96x96 engraving split on whole pixels. The remaining strip holds edge materials.
export function arrayMiniature(broken){
 const id=(broken?'broken_':'')+'psynergy_teleport_array';
 const swatches={};
 for(let y=0;y<3;y++){
  for(let x=0;x<3;x++)swatches['tile'+x+y]=['stone',broken?'635467':'364c73'];
  if(y===0)swatches.rim=['metal','212439'];
  if(y===1)swatches.inlay=['gold',broken?'946848':'ecb967'];
  if(y===2)swatches.energy=['crystal',broken?'bb5c60':water];
 }
 const k=device(id,'block/functional/'+id,swatches,128);
 const cracks=[[0,8,16,22],[16,22,26,23],[26,23,39,46],[32,35,23,39],[39,46,60,49],[60,49,67,43],
  [67,43,91,40],[73,42,84,28],[60,49,54,60],[54,60,47,63],[47,63,40,93],[44,76,32,82]];
 for(let i=0;i<3;i++)for(let j=0;j<3;j++){
  const key='tile'+i+j;
  k.paint(key,(x,y,p,v)=>{
   const a=i*32+x+.5,b=j*32+y+.5,u=a-48,w=b-48,r=Math.hypot(u,w);
   const t=Math.atan2(w,u),n=noise(Math.floor(a),Math.floor(b));
   const facet=Math.max(Math.abs(u),Math.abs(w),Math.abs(u+w)*.7071,Math.abs(u-w)*.7071);
   if(broken){
    for(const [x1,y1,x2,y2] of cracks){
     const d=Math.hypot(x2-x1,y2-y1),f=((a-x1)*(x2-x1)+(b-y1)*(y2-y1))/(d*d);
     const gap=Math.abs((x2-x1)*(b-y1)-(y2-y1)*(a-x1))/d;
     if(f>=0&&f<=1&&gap<2+n*.009)return gap<1.1+n*.009?p.rim[0]:p.tile00[4];
    }
    if((r>24&&t>-.92&&t<-.29)||(r>31&&t>1.84&&t<2.22))return v;
   }
   const bright=broken?2:5;
   if(facet>45||x===0||y===0)return p.rim[1];
   if(facet>43||r>38&&r<39.5||r>16&&r<17)return p.inlay[n<20?2:4];
   if(r>33&&r<36&&Math.cos(t*16)>.55)return p.energy[bright];
   if(r>29&&r<31||r>22&&r<23.3)return p.energy[bright-1];
   if(Math.abs(Math.cos(t*4))<.16&&r>25&&r<40)return p.inlay[4];
   if(Math.abs(Math.sin(t*4))<.11&&r>13&&r<28)return p.energy[bright];
   if(Math.abs(Math.abs(u)+Math.abs(w)-26)<1.25)return p.inlay[5];
   if(r<11)return p.energy[r<3?bright+1:r<6?bright:r<9?2:1];
   if(r<14)return p.inlay[3];
   return n>76?v:p.rim[r<38?3:2];
  });
  const h=broken&&i===2&&j===0?.75:1.32;
  k.box(key,3+5*i,h/2,3+5*j,5,h,5,'rim',0,'y',{up:key});
 }
 k.ring('inward_gate',8,1.52,8,2.63,.48,.45,'inlay');
 k.box('key',8,3.44,8,2.32,2.32,2.32,'energy',45,'z');
 return k;
}
export function portals(emit){
 for(const broken of [false,true]){
  const k=arrayMiniature(broken);
  for(let i=0;i<3;i++)for(let j=0;j<3;j++){
   const tile='tile'+i+j,drop=broken&&i===2&&j===0?1.25:0;
   const m=device(k.id,k.location,{rim:['metal','212439']});
   // The UV source is shared with the miniature, including its damaged sectors.
   for(const [lo,hi,tex] of [[0,2,'rim'],[2,2.5,'inlay'],[2.5,4-drop,'rim']]){
    const e=m.box('course',8,(lo+hi)/2,8,16,hi-lo,16,'rim');
    for(const [f,face] of Object.entries(e.faces)){
     if(f==='up'&&hi!==4-drop||f==='down'&&lo!==0)delete e.faces[f];
     else face.uv=f==='up'?k.uv(tile):k.uv(tex,16,hi-lo);
    }
   }
   const {textures,elements}=m.model();
   emit(root+'/models/block/'+k.id+'_tile_'+i+'_'+j+'.json',{textures,elements});
  }
 }
}
