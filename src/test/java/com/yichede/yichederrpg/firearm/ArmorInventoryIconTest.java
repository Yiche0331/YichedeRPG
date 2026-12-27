package com.yichede.yichederrpg.firearm;

import com.google.gson.JsonParser;
import javax.imageio.ImageIO;
import java.nio.file.*;
import java.util.HashSet;

public final class ArmorInventoryIconTest {
    public static void main(String[] args) throws Exception {
        Path assets=Path.of("build/resources/main/assets/yichederrpg");
        var files=Files.list(assets.resolve("models/item"));int count=0;var signatures=new HashSet<Integer>();
        try(files){for(Path file:files.toList()){
            var model=JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if(!model.has("textures")||!model.getAsJsonObject("textures").has("layer0"))continue;
            String texture=model.getAsJsonObject("textures").get("layer0").getAsString();
            if(!texture.startsWith("yichederrpg:item/armor_inventory/"))continue;
            Path image=assets.resolve("textures/"+texture.substring(texture.indexOf(':')+1)+".png");
            var png=ImageIO.read(image.toFile());
            if(png==null||png.getWidth()!=64||png.getHeight()!=64)throw new AssertionError("bad icon "+file);
            int[] pixels=png.getRGB(0,0,64,64,null,0,64);int visible=0;
            for(int p:pixels)if((p>>>24)>0)visible++;
            if(visible<30||visible>3700)throw new AssertionError("blank/clipped icon "+file);
            signatures.add(java.util.Arrays.hashCode(pixels));count++;
        }}
        if(count!=148||signatures.size()<130)throw new AssertionError("icon coverage/identity "+count+" / "+signatures.size());
        System.out.println("PASS: 148 linked 64x64 armor icons; "+signatures.size()+" distinct pixel signatures");
    }
}
