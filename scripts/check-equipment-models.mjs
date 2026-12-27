import fs from 'node:fs';
import {vertices,projectPolygons,svgMesh} from './model-preview-geometry.mjs';
import {execFileSync} from 'node:child_process';
import path from 'node:path';
import assert from 'node:assert/strict';
import {fileURLToPath} from 'node:url';
const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
execFileSync(process.execPath,[path.join(root,'scripts/build-named-equipment-models.mjs'),'--check'],{stdio:'inherit'});
const report=JSON.parse(fs.readFileSync(path.join(root,'build/reports/named-equipment-models.json')));
const assetRoot=path.join(root,'build/resources/main/assets/yichederrpg');
const modelRoot=process.argv.includes('--source')?path.join(root,'src/main/resources/assets/yichederrpg/models/item'):path.join(assetRoot,'models/item');
const source=fs.readFileSync(path.join(root,'src/main/java/com/yichede/yichederrpg/firearm/FirearmTrajectory.java'),'utf8');
const lang=JSON.parse(fs.readFileSync(path.join(assetRoot,'lang/zh_tw.json'),'utf8'));
const hashes=new Set();let files=0;
for(const entry of report){
  const paths=fs.readdirSync(modelRoot).filter(f=>f===entry.id+'.json'||f.startsWith(entry.id+'_pulling_')||f===entry.id+'_arrow.json'||f===entry.id+'_firework.json');
  for(const filename of paths){
    const model=JSON.parse(fs.readFileSync(path.join(modelRoot,filename)));
    assert(model.elements.length>0,filename+' must have explicit geometry');
    for(const e of model.elements){
      assert(e.from.length===3&&e.to.length===3);
      for(let axis=0;axis<3;axis++)assert(e.from[axis]>=-16&&e.to[axis]<=32&&e.to[axis]>e.from[axis],filename+' legal positive bounds');
      if(e.rotation) {
        assert(['x','y','z'].includes(e.rotation.axis)&&Number.isFinite(e.rotation.angle));
        assert(e.rotation.origin.length===3&&e.rotation.origin.every(Number.isFinite));
        for(const point of vertices(e))assert(point.every(v=>Number.isFinite(v)&&v>=-16&&v<=32),'rotated bounds '+filename);
      }
      assert(Object.keys(e.faces).length===6);
      for(const f of Object.values(e.faces))assert(f.uv.every(v=>Number.isFinite(v)&&v>=0&&v<=16));
    }
    if(filename===entry.id+'.json'){
      const geometry=JSON.stringify(model.elements.map(e=>({from:e.from,to:e.to,rotation:e.rotation})));
      assert(!hashes.has(geometry),filename+' duplicate silhouette');hashes.add(geometry);
      if(entry.forward){
        const lip=8-(entry.forward-.35)*16;
        const lips=model.elements.filter(e=>e.name.startsWith('muzzle_lip_'));
        assert(lips.length===8,'eight open muzzle facets '+entry.id);
        assert(lips.every(e=>Math.abs(e.from[2]-lip)<1e-7),'muzzle front plane '+entry.id);
        assert(model.elements.length<=160,'bounded model detail budget '+entry.id);
        assert(model.elements.flatMap(vertices).every(v=>v[2]<=12.8),'stock stays in front of first-person camera '+entry.id);
        const signatures={spirit_pistol:'slide_channel',spirit_revolver:'cylinder_flute',
          spirit_smg:'induction_jacket',spirit_rifle:'stock_lower_spar',spirit_shotgun:'stock_swept_belly',
          spirit_sniper:'stock_thumbhole_base',spirit_grenade_launcher:'talisman_barrel_band',
          spirit_machine_gun:'stock_armored_lower',starpath_spirit_gun:'contained_star_crystal'};
        assert(model.elements.some(e=>e.name.startsWith(signatures[entry.id])),entry.id+' lost its defining structure');
        const spiritRoles=['jade','copper','wood','rune','ivory','crystal','seal'];
        const used=spiritRoles.filter(role=>model.elements.some(e=>Object.values(e.faces).some(f=>
          JSON.stringify(f.uv)===JSON.stringify(entry.palette[role].uv))));
        assert(used.length>=3,entry.id+' lost spiritual material separation');
        const profile=source.match(new RegExp(`FirearmItems\\.${entry.id.toUpperCase()}\\.get\\(\\)[\\s\\S]*?new MuzzleProfile\\(([^D]+)D`));
        assert(profile&&Math.abs(Number(profile[1])-entry.forward)<1e-7,'ballistic/model muzzle mismatch '+entry.id);
      }
    }
    files++;
  }
  assert(fs.existsSync(path.join(assetRoot,'items',entry.id+'.json')),'missing 26.4.1 item definition');
}
// Isometric schematic of the actual cuboids, with colors sampled from the existing textures.
const width=1440,cellW=240,cellH=230,height=Math.ceil(report.length/6)*cellH+70;
const svg=[`<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}"><rect width="100%" height="100%" fill="#0b121d"/><text x="24" y="34" fill="#deedf6" font-family="sans-serif" font-size="22">武器幾何檢查（離線示意，非遊戲畫面）</text>`];
function project([x,y,z]){let a=-.72,b=.3,u=Math.cos(a)*x+Math.sin(a)*z,v=-Math.sin(a)*x+Math.cos(a)*z;return[u,Math.cos(b)*y-Math.sin(b)*v,Math.sin(b)*y+Math.cos(b)*v];}
report.forEach((entry,index)=>{
 const m=JSON.parse(fs.readFileSync(path.join(modelRoot,entry.id+'.json'))),polys=projectPolygons(m,entry.palette,project);
 const all=polys.flatMap(p=>p.points),minX=Math.min(...all.map(p=>p[0])),maxX=Math.max(...all.map(p=>p[0])),minY=Math.min(...all.map(p=>p[1])),maxY=Math.max(...all.map(p=>p[1]));
 const scale=Math.min(175/(maxX-minX),157/(maxY-minY)),ox=(index%6)*cellW,oy=60+Math.floor(index/6)*cellH;
 svg.push(`<rect x="${ox+5}" y="${oy+5}" width="230" height="220" rx="8" fill="#142131"/>`);
 for(const p of polys.sort((a,b)=>a.depth-b.depth)){const points=p.points.map(([x,y])=>`${ox+120+(x-(minX+maxX)/2)*scale},${oy+96-(y-(minY+maxY)/2)*scale}`).join(' ');svg.push(`<polygon points="${points}" fill="rgb(${p.color})"/>`);}
 svg.push(`<text x="${ox+12}" y="${oy+190}" fill="#e1eff8" font-family="sans-serif" font-size="15">${lang['item.yichederrpg.'+entry.id]??entry.id}</text><text x="${ox+12}" y="${oy+211}" fill="#83a7bd" font-family="sans-serif" font-size="10">${entry.id}</text>`);
});
svg.push('</svg>');fs.writeFileSync(path.join(root,'build/reports/named-weapons-preview.svg'),svg.join('\n'));
console.log(`PASS: ${report.length} unique weapon silhouettes, ${files} model states, 9 matching muzzle profiles, bounds/UVs/item definitions`);
