// Orthographic CPU rasterizer: actual GeckoLib-baked vertices, per-pixel UVs, depth buffer.
export function renderSurface(faces,textures,width,height,{angle=2.05,scale,bounds,project:customProjection}={}){
 const project=([x,y,z,u,v])=>{let c=Math.cos(angle),s=Math.sin(angle),xx=c*x+s*z,zz=-s*x+c*z;return [xx,.97*y+.24*zz,-.24*y+.97*zz,u,v];};
 const polys=faces.map(f=>f.vertices.map(customProjection??project));
 const all=polys.flat(),xs=all.map(v=>v[0]),ys=all.map(v=>v[1]);
 const b=bounds||[Math.min(...xs),Math.max(...xs),Math.min(...ys),Math.max(...ys)];
 scale??=Math.min((width-24)/(b[1]-b[0]),(height-24)/(b[3]-b[2]));
 const ox=width/2-(b[0]+b[1])/2*scale,oy=height/2+(b[2]+b[3])/2*scale;
 const buf=Buffer.alloc(width*height*4),depth=new Float64Array(width*height).fill(Infinity);
 const edge=(a,b,x,y)=>(b[0]-a[0])*(y-a[1])-(b[1]-a[1])*(x-a[0]);
 for(const [index,polygon] of polys.entries()){
  const texture=textures instanceof Map?textures.get(faces[index].texture):textures;
  if(!texture)throw Error('Missing material '+faces[index].texture);
  const [a,b,c]=polygon,ab=b.map((v,i)=>v-a[i]),ac=c.map((v,i)=>v-a[i]);
  const n=[ab[1]*ac[2]-ab[2]*ac[1],ab[2]*ac[0]-ab[0]*ac[2],ab[0]*ac[1]-ab[1]*ac[0]],length=Math.hypot(...n)||1;
  const shade=.72+.26*Math.abs(n[1])/length+.10*Math.abs(n[2])/length;
  const points=polygon.map(v=>[ox+v[0]*scale,oy-v[1]*scale,...v.slice(2)]);
  for(const idx of [[0,1,2],[0,2,3]]){
   const [p,q,r]=idx.map(i=>points[i]),area=edge(p,q,r[0],r[1]);if(Math.abs(area)<1e-7)continue;
   const x0=Math.max(0,Math.floor(Math.min(p[0],q[0],r[0]))),x1=Math.min(width-1,Math.ceil(Math.max(p[0],q[0],r[0])));
   const y0=Math.max(0,Math.floor(Math.min(p[1],q[1],r[1]))),y1=Math.min(height-1,Math.ceil(Math.max(p[1],q[1],r[1])));
   for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++){
    const A=edge(q,r,x+.5,y+.5)/area,B=edge(r,p,x+.5,y+.5)/area,C=1-A-B;
    if(A<-.00001||B<-.00001||C<-.00001)continue;
    const z=A*p[2]+B*q[2]+C*r[2],at=y*width+x;if(z>=depth[at])continue;
    const u=A*p[3]+B*q[3]+C*r[3],v=A*p[4]+B*q[4]+C*r[4];
    const tx=Math.max(0,Math.min(texture.info.width-1,Math.floor(u*texture.info.width))),ty=Math.max(0,Math.min(texture.info.height-1,Math.floor(v*texture.info.height)));
    const tex=(ty*texture.info.width+tx)*4;if(texture.data[tex+3]===0)continue;
    for(let k=0;k<3;k++)buf[at*4+k]=Math.min(255,Math.round(texture.data[tex+k]*shade));
    buf[at*4+3]=texture.data[tex+3];depth[at]=z;
   }
  }
 }
 return buf;
}
