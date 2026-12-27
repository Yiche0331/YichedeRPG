package com.yichede.yichederrpg.firearm;

import com.google.gson.JsonParser;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.HashSet;

/** Resource-link and UV coverage checks for every native/Gecko firearm material atlas. */
public final class FirearmMaterialTest {
    public static void main(String[] args) throws Exception {
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var manifest=JsonParser.parseString(Files.readString(Path.of("build/reports/named-equipment-models.json"))).getAsJsonArray();
        int guns=0, texturedFaces=0;
        for(var raw:manifest){
            var entry=raw.getAsJsonObject();if(!entry.get("kind").getAsString().equals("gun"))continue;
            String id=entry.get("id").getAsString();
            var model=JsonParser.parseString(Files.readString(assets.resolve("models/item/"+id+".json"))).getAsJsonObject();
            String texture=model.getAsJsonObject("textures").get("layer0").getAsString();
            if(!texture.equals("yichederrpg:item/firearm_surface/"+id))throw new AssertionError("wrong atlas "+id);
            var png=ImageIO.read(assets.resolve("textures/"+texture.substring(texture.indexOf(':')+1)+".png").toFile());
            if(png.getWidth()!=64||png.getHeight()!=64)throw new AssertionError("atlas size");
            var used=new HashSet<Integer>();
            for(var e:model.getAsJsonArray("elements"))for(var f:e.getAsJsonObject().getAsJsonObject("faces").asMap().values()){
                var uv=f.getAsJsonObject().getAsJsonArray("uv");
                int x0=(int)(uv.get(0).getAsFloat()*4),y0=(int)(uv.get(1).getAsFloat()*4);
                int x1=(int)(uv.get(2).getAsFloat()*4),y1=(int)(uv.get(3).getAsFloat()*4);
                if(x1-x0<8||y1-y0<8)throw new AssertionError("single-pixel material returned "+id);
                var faceColors=new HashSet<Integer>();
                for(int y=y0;y<y1;y++)for(int x=x0;x<x1;x++){
                    int pixel=png.getRGB(x,y);if((pixel>>>24)!=255)throw new AssertionError("transparent UV "+id);
                    used.add(pixel);faceColors.add(pixel);
                }
                if(faceColors.size()>1)texturedFaces++;
            }
            if(used.size()<8)throw new AssertionError("flat material palette "+id);
            var geo=JsonParser.parseString(Files.readString(assets.resolve("geo/firearm/"+id+".geo.json"))).getAsJsonObject()
                    .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            if(geo.getAsJsonObject("description").get("texture_width").getAsInt()!=16)throw new AssertionError("normalized UV scale drift");
            guns++;
        }
        if(guns!=9||texturedFaces<2000)throw new AssertionError("material coverage "+guns+"/"+texturedFaces);
        System.out.println("PASS: 9 linked 64x64 atlases / "+texturedFaces+" textured faces / no transparent UV or one-pixel materials");
    }
}
