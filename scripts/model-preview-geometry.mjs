// Rotation-aware projection shared by the checks and offline previews.
export function transformVertex(vertex, element) {
  const r=element.rotation;
  if(!r)return vertex;
  if(r.rescale)throw Error('Preview must explicitly implement rescaled rotations');
  const p=vertex.map((v,i)=>v-r.origin[i]),a=r.angle*Math.PI/180,c=Math.cos(a),s=Math.sin(a);
  let q;
  if(r.axis==='x')q=[p[0],p[1]*c-p[2]*s,p[1]*s+p[2]*c];
  else if(r.axis==='y')q=[p[0]*c+p[2]*s,p[1],-p[0]*s+p[2]*c];
  else if(r.axis==='z')q=[p[0]*c-p[1]*s,p[0]*s+p[1]*c,p[2]];
  else throw Error('Unknown rotation axis');
  return q.map((v,i)=>v+r.origin[i]);
}
export function vertices(e) {
  const [x,y,z]=e.from,[X,Y,Z]=e.to;
  return [[x,y,z],[X,y,z],[X,Y,z],[x,Y,z],[x,y,Z],[X,y,Z],[X,Y,Z],[x,Y,Z]].map(p=>transformVertex(p,e));
}
export function projectPolygons(model,palette,project) {
  const polys=[];
  for(const e of model.elements){
    const v=vertices(e).map(project);
    for(const [face,ids,shade] of [['north',[0,1,2,3],.85],['south',[4,5,6,7],.9],['west',[0,4,7,3],.93],
      ['east',[1,5,6,2],.77],['up',[3,2,6,7],1.12],['down',[0,1,5,4],.62]]) {
      const material=Object.values(palette).find(p=>JSON.stringify(p.uv)===JSON.stringify(e.faces[face].uv));
      if(!material)throw Error('Unknown preview material '+e.name);
      const points=ids.map(i=>v[i]);
      polys.push({points,depth:points.reduce((a,p)=>a+p[2],0)/4,
        color:material.rgb.map(c=>Math.min(255,Math.round(c*(e.light_emission?1.12:shade))))});
    }
  }
  return polys.sort((a,b)=>a.depth-b.depth);
}
export function svgMesh(polys,cx,cy,w,h) {
  const all=polys.flatMap(p=>p.points),minX=Math.min(...all.map(p=>p[0])),maxX=Math.max(...all.map(p=>p[0])),
    minY=Math.min(...all.map(p=>p[1])),maxY=Math.max(...all.map(p=>p[1]));
  const scale=Math.min(w/(maxX-minX),h/(maxY-minY));
  return polys.map(p=>`<polygon points="${p.points.map(([x,y])=>`${(cx+(x-(minX+maxX)/2)*scale).toFixed(2)},${(cy-(y-(minY+maxY)/2)*scale).toFixed(2)}`).join(' ')}" fill="rgb(${p.color})"/>`).join('\n');
}
