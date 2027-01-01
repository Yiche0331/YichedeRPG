package com.yichede.yichederrpg.firearm;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.yichede.yichederrpg.client.ClientSetup;
import com.yichede.yichederrpg.warship.MaintenanceRegressionTest;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.item.*;
import net.minecraft.client.renderer.item.properties.select.Charge;
import net.minecraft.core.Registry;
import java.nio.file.*;

/** Isolated registry bootstrap with loader metadata; no game window or mod discovery. */
public final class EquipmentItemDefinitionTest {
    public static void main(String[] args) throws Exception {
        MaintenanceRegressionTest.bootstrapRegistries();
        var models = BuiltInClientRegistries.ITEM_MODEL_TYPE;
        Registry.register(models, "model", CuboidItemModelWrapper.Unbaked.MAP_CODEC);
        Registry.register(models, "special", SpecialModelWrapper.Unbaked.MAP_CODEC);
        ClientSetup.registerSpecialModels((id, codec) ->
                Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, id, codec));
        Registry.register(models, "condition", ConditionalItemModel.Unbaked.MAP_CODEC);
        Registry.register(models, "range_dispatch", RangeSelectItemModel.Unbaked.MAP_CODEC);
        Registry.register(models, "select", SelectItemModel.Unbaked.MAP_CODEC);
        ClientSetup.registerConditionalItemModelProperties((id, codec) ->
                Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, id, codec));
        ClientSetup.registerRangeSelectItemModelProperties((id, codec) ->
                Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, id, codec));
        Registry.register(BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, "charge_type", Charge.TYPE);
        var manifest=JsonParser.parseString(Files.readString(Path.of("build/reports/named-equipment-models.json"))).getAsJsonArray();
        int count=0;
        for(var row:manifest){
            var e=row.getAsJsonObject();String kind=e.get("kind").getAsString();
            if(!kind.equals("bow")&&!kind.equals("crossbow"))continue;
            String id=e.get("id").getAsString();
            var json=JsonParser.parseString(Files.readString(Path.of("build/resources/main/assets/yichederrpg/items/"+id+".json")));
            ClientItem.CODEC.parse(JsonOps.INSTANCE,json).getOrThrow();count++;
        }
        if(count!=9)throw new AssertionError("draw-state definition coverage");
        for (var tier : com.yichede.yichederrpg.storage.StorageChestTier.values()) {
            var file = Path.of("build/resources/main/assets/yichederrpg/items/" + tier.id() + ".json");
            ClientItem.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(file))).getOrThrow();
        }
        System.out.println("PASS: all seven storage chest item codecs via registered 26.4.1 special model dispatch");
        System.out.println("PASS: 9 bow/crossbow definitions decoded by actual Minecraft 26.4.1 codecs and RPG property registration handlers");
    }
}
