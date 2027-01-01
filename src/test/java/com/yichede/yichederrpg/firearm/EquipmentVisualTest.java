package com.yichede.yichederrpg.firearm;

import com.google.gson.*;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.resources.model.cuboid.*;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.zip.ZipFile;

/** Real 26.4.1 cuboid reader, face corner order, UVs and rotation matrices; no client launch. */
public final class EquipmentVisualTest {
    private static final Path ASSETS=Path.of("build/resources/main/assets/yichederrpg");
    public static void main(String[] args) throws Exception {
        var manifest=JsonParser.parseString(Files.readString(Path.of("build/reports/named-equipment-models.json"))).getAsJsonArray();
        int models=0,states=0,cubes=0,rotated=0,texturedFaces=0;
        JsonArray export=new JsonArray();
        boolean exporting=args.length>0&&args[0].equals("--export");
        // Verification does not depend on the optional historic release artifact.
        try(var baseline=exporting?new ZipFile("build/libs/yichederrpg-1.1.155.jar"):null){
            for(var entry:manifest){
                var row=entry.getAsJsonObject();if(row.get("kind").getAsString().equals("gun"))continue;
                String id=row.get("id").getAsString();models++;
                var png=ImageIO.read(ASSETS.resolve("textures/item/equipment_surface/"+id+".png").toFile());
                require(png.getWidth()==64&&png.getHeight()==64,"64px atlas "+id);
                var used=new HashSet<Integer>();
                JsonObject out=new JsonObject();out.addProperty("id",id);out.addProperty("kind",row.get("kind").getAsString());
                JsonObject exportedStates=new JsonObject();
                try(var files=Files.list(ASSETS.resolve("models/item"))){
                    for(Path file:files.filter(f->f.getFileName().toString().matches(id+"(?:_pulling_[012]|_arrow|_firework)?\\.json")).sorted().toList()){
                        var json=JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                        var model=CuboidModel.GSON.fromJson(json,CuboidModel.class);
                        require(model.geometry()!=null&&model.transforms()!=null,"native model parse "+file);
                        require(json.getAsJsonObject("textures").get("layer0").getAsString().equals("yichederrpg:item/equipment_surface/"+id),"atlas link "+file);
                        require(json.getAsJsonArray("elements").size()<=100,"100-cuboid budget "+file);
                        for(var raw:json.getAsJsonArray("elements")){
                            var e=CuboidModel.GSON.fromJson(raw,CuboidModelElement.class);cubes++;
                            require(e.faces().size()==6,"six faces");
                            if(e.rotation()!=null)rotated++;
                            for(var f:e.faces().values()){
                                var uv=f.uvs();require(uv!=null,"explicit UV");
                                require(uv.maxU()-uv.minU()>=2&&uv.maxV()-uv.minV()>=2,"non-flat UV "+file);
                                var faceColors=new HashSet<Integer>();
                                for(int y=(int)(uv.minV()*4);y<(int)(uv.maxV()*4);y++)for(int x=(int)(uv.minU()*4);x<(int)(uv.maxU()*4);x++){
                                    int color=png.getRGB(x,y);require((color>>>24)==255,"opaque atlas coverage");
                                    faceColors.add(color);used.add(color);
                                }
                                require(faceColors.size()>=2,"textured material "+file);texturedFaces++;
                            }
                        }
                        JsonArray faces=faces(json); // Checks every final transformed vertex, also when not exporting.
                        if(exporting)exportedStates.add(file.getFileName().toString().replace(".json",""),faces);
                        states++;
                    }
                }
                require(used.size()>=7,"material diversity "+id);
                if(exporting){
                    String prefix="assets/yichederrpg/",modelPath=prefix+"models/item/"+id+".json";
                    JsonObject before;
                    try(var stream=baseline.getInputStream(baseline.getEntry(modelPath))){
                        before=JsonParser.parseString(new String(stream.readAllBytes(),StandardCharsets.UTF_8)).getAsJsonObject();
                    }
                    out.add("before",faces(before));out.add("after",exportedStates.get(id));out.add("states",exportedStates);
                    for(String version:new String[]{"before","after"}){
                        Path pngPath=Path.of("build/reports/equipment-comparison-textures",version,id+".png");Files.createDirectories(pngPath.getParent());
                        if(version.equals("before")){
                            String texture=before.getAsJsonObject("textures").get("layer0").getAsString().split(":")[1];
                            try(var stream=baseline.getInputStream(baseline.getEntry(prefix+"textures/"+texture+".png"))){Files.write(pngPath,stream.readAllBytes());}
                        }else Files.copy(ASSETS.resolve("textures/item/equipment_surface/"+id+".png"),pngPath,StandardCopyOption.REPLACE_EXISTING);
                    }
                    export.add(out);
                }
            }
        }
        require(models==29&&states==58,"full 29-weapon / 58-state coverage");
        require(rotated>600,"angled silhouettes");
        if(exporting)Files.writeString(Path.of("build/reports/equipment-visual-comparison.json"),new Gson().toJson(export));
        System.out.println("PASS: "+models+" non-firearms / "+states+" native states / "+cubes+" cuboids / "+rotated+" rotations / "+texturedFaces+" textured faces"+(exporting?"; exported baseline/current native faces":""));
    }
    static JsonArray faces(JsonObject json){
        JsonArray output=new JsonArray();
        for(var raw:json.getAsJsonArray("elements")){
            var element=CuboidModel.GSON.fromJson(raw,CuboidModelElement.class);
            for(var face:element.faces().entrySet()){
                JsonArray vertices=new JsonArray();var info=FaceInfo.fromFacing(face.getKey());var f=face.getValue();
                for(int i=0;i<4;i++){
                    var v=info.getVertexInfo(i).select(element.from(),element.to()).mul(1/16F);
                    if(element.rotation()!=null){var r=element.rotation();v.sub(r.origin());r.transform().transformPosition(v);v.add(r.origin());}
                    v.mul(16);require(v.isFinite(),"finite native rotation");
                    require(v.x>=-16.001&&v.x<=32.001&&v.y>=-16.001&&v.y<=32.001&&v.z>=-16.001&&v.z<=32.001,"final vertex bounds");
                    JsonArray vertex=new JsonArray();vertex.add(v.x);vertex.add(v.y);vertex.add(v.z);
                    vertex.add(CuboidFace.getU(f.uvs(),f.rotation(),i));vertex.add(CuboidFace.getV(f.uvs(),f.rotation(),i));vertices.add(vertex);
                }
                JsonObject polygon=new JsonObject();polygon.add("vertices",vertices);
                polygon.addProperty("texture",f.texture());output.add(polygon);
            }
        }
        return output;
    }
    private static void require(boolean condition,String message){if(!condition)throw new AssertionError(message);}
}
