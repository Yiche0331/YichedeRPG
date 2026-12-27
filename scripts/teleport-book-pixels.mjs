// Hand-painted native 16px item sprite. Vanilla book silhouette/material language,
// with an original indigo cover and cyan portal seal; no cuboid book renderer.
const rows=[
 '................',
 '........ooo.....',
 '......ookkvo....',
 '....oovvvvvvo...',
 '...ovvvvcccvvo..',
 '..obvvvcdddcpvo.',
 '.obbvvvcddcpppo.',
 'obbbpvpcdccpppo.',
 'obbpppkcccpppo..',
 '.obpppppppoeo...',
 '..obpppppoeeeoo.',
 '...obbpoeeewoo..',
 '....obeeewwoo...',
 '.....oewwoo.....',
 '......ooo.......',
 '................'
];
const palette={'.':'00000000',o:'FF242333',b:'FF36304C',p:'FF53416C',v:'FF796394',k:'FFCBAC63',c:'FF68D9CC',d:'FF254851',e:'FFE2DCCB',w:'FFAAA99F'};
if(rows.length!==16||rows.some(r=>r.length!==16||[...r].some(c=>!palette[c])))throw Error('Invalid teleport book pixel grid');
export const teleportBookDesign={family:'teleport_book',theme:'vanilla_pixels',version:'1.1.168',materialScheme:'indigo_portal_book',concept:'原版麥塊式 16×16 斜放闔書：靛紫皮封、紙頁側邊、金色護角與青色傳送門符記',generated:true,texture:rows.join('\n')+'\n',palette,model:{parent:'minecraft:item/generated',textures:{layer0:'yichederrpg:item/remaining_surface/teleport_book'}}};
