import {equipmentPalette} from './equipment-materials.mjs';
export const bowIds=['starfall_hunter_bow','heavenstring_bow','frostmoon_string_bow','thunderfeather_bow','bloodthorn_night_bow','void_draw_bow','miasma_vine_bow','dawnstar_piercer_bow'];
export const bowAngle=.28;
export function bowPoint(s,p){const a=s*bowAngle*p,y=s*9.5,z=2.5;return [8,8+s*2.5+y*Math.cos(a)-z*Math.sin(a),8+y*Math.sin(a)+z*Math.cos(a)];}
export function bowModel(id,draw=0,includeArrow=draw>0){
 const palette=equipmentPalette(id),elements=[],t=draw/3;
 const box=(name,x,y,z,w,h,d,role='metal',angle=0)=>{
  const e={name,from:[x-w/2,y-h/2,z-d/2],to:[x+w/2,y+h/2,z+d/2],faces:Object.fromEntries(['down','up','north','south','east','west'].map(f=>[f,{uv:palette[role].uv,texture:'#layer0'}]))};
  if(angle)e.rotation={origin:[x,y,z],axis:'x',angle,rescale:false};elements.push(e);return e;
 };
 const line=(name,a,b,w,d,role)=>{const dy=b[1]-a[1],dz=b[2]-a[2];return box(name,...a.map((v,i)=>(v+b[i])/2),w,Math.hypot(dy,dz),d,role,Math.atan2(dz,dy)*180/Math.PI);};
 box('body:riser',8,8,8,1.05,5.5,1.25,'metal');
 box('body:wrapped_grip',8,8,8,1.6,3,1.8,'leather');
 for(const y of [6.4,9.6])box('body:grip_ferrule',8,y,8,1.9,.5,2,'gold');
 box('body:arrow_rest',8,9.3,7.5,2.1,.28,2.8,'dark');
 box('body:spirit_socket',8,11.2,7.7,2,2.3,1.3,'metal');
 box('body:core',8,11.2,6.9,1.1,1.1,.5,'glow',45);
 const wooden=/hunter|vine|thorn/.test(id);
 for(const s of [-1,1]){
  const tag=s>0?'upper':'lower',pts=[[8,8+s*2.5,8],[8,8+s*5.5,6.8],[8,8+s*8.8,7.2],[8,8+s*11.2,9.2],[8,8+s*12,10.5]];
  for(let i=1;i<pts.length;i++){
   line(tag+':laminated_limb_'+i,pts[i-1],pts[i],1.15-i*.1,.85,wooden?'wood':'metal');
   line(tag+':inlay_'+i,pts[i-1].map((v,k)=>k===0?v-.52:v),pts[i].map((v,k)=>k===0?v-.52:v),.15,.3,'gold');
  }
  box(tag+':tip',...pts.at(-1),1.1,.8,.8,'gold');
  if(/thorn|vine/.test(id))for(let i=1;i<4;i++)line(tag+':thorn',pts[i],[8,pts[i][1]-s*1.1,pts[i][2]-1.8],.55,.5,id.includes('vine')?'glow':'dark');
  if(id.includes('feather'))for(let i=1;i<4;i++)line(tag+':feather',pts[i],[8,pts[i][1]-s*2,pts[i][2]-2.5],.65,.6,i===2?'glow':'edge');
  if(id==='heavenstring_bow'){
   for(let i=0;i<8;i++){const a=i*Math.PI/4,b=(i+1)*Math.PI/4;line(tag+':jade_ring',[8,pts[2][1]+Math.sin(a)*1.5,pts[2][2]+Math.cos(a)*1.5],[8,pts[2][1]+Math.sin(b)*1.5,pts[2][2]+Math.cos(b)*1.5],.35,.35,'gold');}
  }
  if(id==='frostmoon_string_bow')for(let i=1;i<7;i++){const a=i*Math.PI/4,b=(i+1)*Math.PI/4;line(tag+':crescent',[8,pts[1][1]+Math.sin(a)*1.6,pts[1][2]-1.4+Math.cos(a)*1.6],[8,pts[1][1]+Math.sin(b)*1.6,pts[1][2]-1.4+Math.cos(b)*1.6],.35,.4,'edge');}
  if(id==='starfall_hunter_bow')for(const a of [45,-45])box(tag+':star',8,pts[1][1],pts[1][2]-.8,.65,2.5,.5,'gold',a);
  if(id==='dawnstar_piercer_bow')for(let i=0;i<3;i++)line(tag+':sunray',pts[1],[8,pts[1][1]+s*(i-1),pts[1][2]-2.2+i*.4],.42,.5,'gold');
  if(id.includes('void')){box(tag+':void_frame',8,pts[1][1],pts[1][2]-1.1,1.1,2.8,1.3,'dark',30);box(tag+':void_core',8,pts[1][1],pts[1][2]-1.8,1.2,1.1,.5,'glow',45);}
  if(id.includes('bloodthorn'))box(tag+':bloodstone',8,pts[1][1],pts[1][2]-.7,1.3,1.7,.8,'glow',30);
  if(id.includes('vine'))for(let i=0;i<3;i++)box(tag+':vine_wrap',8,pts[1][1]+s*i*.8,pts[1][2],1.6,.28,1.3,'glow',s*15);
  // Bend each complete limb about the fixed grip attachment; decor follows its limb.
  const pivot=[8,8+s*2.5,8],a=s*bowAngle*t;
  for(const e of elements.filter(e=>e.name.startsWith(tag+':'))){
   const c=e.from.map((v,i)=>(v+e.to[i])/2),y=c[1]-pivot[1],z=c[2]-pivot[2];
   const moved=[c[0],pivot[1]+y*Math.cos(a)-z*Math.sin(a),pivot[2]+y*Math.sin(a)+z*Math.cos(a)];
   const delta=moved.map((v,i)=>v-c[i]);e.from=e.from.map((v,i)=>v+delta[i]);e.to=e.to.map((v,i)=>v+delta[i]);
   e.rotation={origin:moved,axis:'x',angle:(e.rotation?.angle||0)+a*180/Math.PI,rescale:false};
  }
 }
 const nock=[8,9.6,10.5+8.5*t];
 for(const s of [-1,1]){line('string_'+s,nock,bowPoint(s,t),.13,.13,'edge');box('string_tip_'+s,...bowPoint(s,t),.35,.35,.35,'gold',s*bowAngle*t*180/Math.PI);}
 if(includeArrow){
  box('nocked_arrow',8,9.6,nock[2]-13,.24,.24,26,'wood');
  box('arrowhead',8,9.6,nock[2]-26,1,.32,1.2,'edge');
  box('fletching',8,9.6,nock[2]-1.4,.8,.12,1.6,'edge');
  box('arrow_nock',8,9.6,nock[2]-.12,.4,.4,.35,'gold');
 }
 const display={
  firstperson_righthand:{rotation:[0,0,0],translation:[0,0,0],scale:[.65,.65,.65]},
  firstperson_lefthand:{rotation:[0,0,0],translation:[0,0,0],scale:[.65,.65,.65]},
  thirdperson_righthand:{rotation:[0,0,0],translation:[0,2,0],scale:[.7,.7,.7]},
  thirdperson_lefthand:{rotation:[0,0,0],translation:[0,2,0],scale:[.7,.7,.7]},
  gui:{rotation:[10,70,-15],translation:[0,0,0],scale:[.57,.57,.57]},
  ground:{translation:[0,3,0],scale:[.35,.35,.35]},fixed:{rotation:[0,90,0],scale:[.6,.6,.6]}};
 return {model:{credit:'YichedeRPG 1.1.159 forward-axis recurve bows',textures:{layer0:`yichederrpg:item/equipment_surface/${id}`,particle:'#layer0'},gui_light:'side',display,elements},palette};
}
