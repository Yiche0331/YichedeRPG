package com.yichede.yichederrpg.equipment;

import com.yichede.yichederrpg.event.ItemDurabilityHandler;
import com.yichede.yichederrpg.api.Rarity;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.gm.RpgGmTestMode;
import com.yichede.yichederrpg.item.FirstJobArmorItem;
import com.yichede.yichederrpg.job.PlayerEffectiveLevel;
import com.yichede.yichederrpg.registry.ModDataComponents;
import com.yichede.yichederrpg.platform.RpgArmorBridge;
import com.yichede.yichederrpg.platform.RpgItemDataBridge;
import com.yichede.yichederrpg.platform.RpgRegistryBridge;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.*;

public final class EquipmentSetHelper {
    public static final String WORLD_BOSS_SET_ID = "world_boss_myriad";
    private static final String NOVICE_GENERATED_SET_PREFIX = "novice_";
    private static final String FIRST_JOB_GENERATED_SET_PREFIX = "first_job_set_";
    private static final String JOB_GENERATED_SET_PREFIX = "job_set_";

    public enum SetArchetype {
        STRENGTH("strength"),
        INTELLIGENCE("intelligence"),
        VITALITY("vitality"),
        AGILITY("agility"),
        LUCK("luck");

        private final String id;

        SetArchetype(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Optional<SetArchetype> fromId(String id) {
            for (SetArchetype archetype : values()) {
                if (archetype.id.equals(id)) {
                    return Optional.of(archetype);
                }
            }
            return Optional.empty();
        }
    }

    public enum SetMaterial {
        LEATHER("leather", 0.85, 0.90, 0.10, 0.90),
        CHAINMAIL("chainmail", 0.95, 0.95, 0.00, 0.95),
        IRON("iron", 1.00, 1.00, 0.00, 1.00),
        GOLDEN("golden", 1.05, 1.10, 0.15, 0.90),
        DIAMOND("diamond", 1.15, 1.15, -0.05, 0.92),
        NETHERITE("netherite", 1.30, 1.30, -0.10, 0.95);

        private final String id;
        private final double twoPieceScale;
        private final double fourPieceScale;
        private final double triggerRateMod;
        private final double cooldownFactor;

        SetMaterial(String id, double twoPieceScale, double fourPieceScale, double triggerRateMod, double cooldownFactor) {
            this.id = id;
            this.twoPieceScale = twoPieceScale;
            this.fourPieceScale = fourPieceScale;
            this.triggerRateMod = triggerRateMod;
            this.cooldownFactor = cooldownFactor;
        }

        public String id() {
            return id;
        }

        public double twoPieceScale() {
            return twoPieceScale;
        }

        public double fourPieceScale() {
            return fourPieceScale;
        }

        public double triggerRateMod() {
            return triggerRateMod;
        }

        public double cooldownFactor() {
            return cooldownFactor;
        }

        public static Optional<SetMaterial> fromId(String id) {
            for (SetMaterial material : values()) {
                if (material.id.equals(id)) {
                    return Optional.of(material);
                }
            }
            return Optional.empty();
        }
    }

    public record SetInfo(String setId, SetArchetype archetype, SetMaterial material, int pieceCount) {}

    private EquipmentSetHelper() {}

    public static boolean isStarterSet(ItemStack stack) {
        return "starter_vitality".equals(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SET_ID, ""));
    }

    public static boolean isWorldBossSet(String setId) {
        return WORLD_BOSS_SET_ID.equals(setId);
    }

    public static int countWorldBossPieces(Player player) {
        int count = 0;
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            ItemStack stack = player.getItemBySlot(slot);
            if (WORLD_BOSS_SET_ID.equals(RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SET_ID, ""))
                    && canUse(player, stack)) {
                count++;
            }
        }
        return count;
    }

    public static int getRequiredLevel(ItemStack stack) {
        return getRequiredGrowthLevel(stack);
    }

    public static int getRequiredGrowthLevel(ItemStack stack) {
        if (isStarterSet(stack)) {
            return 0;
        }
        return EquipmentLevelHelper.getTotalGrowthLevel(stack);
    }

    public static boolean canUse(Player player, ItemStack stack) {
        if (ItemDurabilityHandler.isBroken(stack)) {
            return false;
        }
        if (RpgGmTestMode.isEnabled(player)) {
            return true;
        }
        if (player == null || player.isCreative()) {
            return true;
        }
        boolean classAllowed = RPGSystemAPI.getEquipmentAPI()
                .map(api -> WeaponClassRequirementHelper.canUse(player, stack, api))
                .orElse(true);
        if (!classAllowed) {
            return false;
        }
        int requiredGrowthLevel = getRequiredGrowthLevel(stack);
        return requiredGrowthLevel <= 0 || PlayerEffectiveLevel.totalGrowthLevel(player) >= requiredGrowthLevel;
    }

    public static boolean tryAssignRareSet(ItemStack stack, Rarity rarity, Random random) {
        if (!getSetInfo(stack).isEmpty()) {
            return false;
        }
        if (!isArmorSetPiece(stack)) {
            return false;
        }
        double chance = rareSetChance(rarity);
        if (chance <= 0.0D || random.nextDouble() >= chance) {
            return false;
        }
        return assignRandomSet(stack, random);
    }

    public static boolean assignRandomSet(ItemStack stack, Random random) {
        if (!isArmorSetPiece(stack)) {
            return false;
        }
        detectMaterial(stack).ifPresent(material -> {
            SetArchetype archetype = EquipmentAffinityHelper.chooseCompatibleArchetype(stack, random);
            String setId = generatedSetId(stack, material, archetype);
            RpgItemDataBridge.set(stack, ModDataComponents.SET_MATERIAL, material.id());
            RpgItemDataBridge.set(stack, ModDataComponents.SET_ARCHETYPE, archetype.id());
            RpgItemDataBridge.set(stack, ModDataComponents.SET_ID, setId);
            EquipmentProfileHelper.ensureProfile(stack);
        });
        return getSetInfo(stack).isPresent();
    }

    public static void clearSet(ItemStack stack) {
        RpgItemDataBridge.set(stack, ModDataComponents.SET_MATERIAL, "");
        RpgItemDataBridge.set(stack, ModDataComponents.SET_ARCHETYPE, "");
        RpgItemDataBridge.set(stack, ModDataComponents.SET_ID, "");
    }

    public static Optional<SetInfo> getSetInfo(ItemStack stack) {
        String setId = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SET_ID, "");
        String archetypeId = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SET_ARCHETYPE, "");
        String materialId = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.SET_MATERIAL, "");

        if (EquipmentProgression.isFirstJobStarterSetId(setId)) {
            return Optional.of(new SetInfo(setId, SetArchetype.VITALITY,
                    starterMaterialFor(EquipmentProgression.classStarterTier(setId)), 1));
        }

        if (setId.isBlank() || archetypeId.isBlank() || materialId.isBlank()) {
            return Optional.empty();
        }

        Optional<SetArchetype> archetype = SetArchetype.fromId(archetypeId);
        Optional<SetMaterial> material = SetMaterial.fromId(materialId);
        if (archetype.isEmpty() || material.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new SetInfo(setId, archetype.get(), material.get(), 1));
    }

    public static boolean isGeneratedNoviceSetId(String setId) {
        return setId != null && setId.startsWith(NOVICE_GENERATED_SET_PREFIX);
    }

    public static boolean isGeneratedFirstJobSetId(String setId) {
        return setId != null
                && (setId.startsWith(FIRST_JOB_GENERATED_SET_PREFIX)
                || setId.startsWith(JOB_GENERATED_SET_PREFIX));
    }

    public static List<SetInfo> collectSetCounts(Player player) {
        Map<String, MutableSetInfo> counts = new LinkedHashMap<>();
        List<ItemStack> equipped = List.of(
                player.getItemBySlot(EquipmentSlot.HEAD),
                player.getItemBySlot(EquipmentSlot.CHEST),
                player.getItemBySlot(EquipmentSlot.LEGS),
                player.getItemBySlot(EquipmentSlot.FEET)
        );

        for (ItemStack stack : equipped) {
            if (stack.isEmpty()) {
                continue;
            }
            if (!canUse(player, stack)) {
                continue;
            }
            getSetInfo(stack).ifPresent(info -> {
                MutableSetInfo mutable = counts.computeIfAbsent(info.setId(),
                        ignored -> new MutableSetInfo(info.archetype(), info.material()));
                mutable.count++;
            });
        }

        List<SetInfo> result = new ArrayList<>();
        for (Map.Entry<String, MutableSetInfo> entry : counts.entrySet()) {
            MutableSetInfo mutable = entry.getValue();
            result.add(new SetInfo(entry.getKey(), mutable.archetype, mutable.material, mutable.count));
        }
        return result;
    }

    public static Optional<SetInfo> getActiveFourPieceSet(Player player) {
        SetInfo best = null;
        for (SetInfo info : collectSetCounts(player)) {
            if (info.pieceCount() < 4) {
                continue;
            }
            if (best == null) {
                best = info;
                continue;
            }
            if (info.pieceCount() > best.pieceCount()) {
                best = info;
                continue;
            }
            if (info.pieceCount() == best.pieceCount() && info.material().fourPieceScale() > best.material().fourPieceScale()) {
                best = info;
                continue;
            }
            if (info.pieceCount() == best.pieceCount() && info.material().fourPieceScale() == best.material().fourPieceScale()
                    && info.setId().compareTo(best.setId()) < 0) {
                best = info;
            }
        }
        return Optional.ofNullable(best);
    }

    private static Optional<SetMaterial> detectMaterial(ItemStack stack) {
        if (stack.getItem() instanceof FirstJobArmorItem firstJobArmor) {
            return Optional.of(firstJobArmor.setMaterial());
        }
        Identifier itemId = RpgRegistryBridge.itemId(stack.getItem());
        if (itemId == null) {
            return Optional.empty();
        }
        String path = itemId.getPath();
        if (path.contains("chainmail")) {
            return Optional.of(SetMaterial.CHAINMAIL);
        }
        if (path.contains("leather")) {
            return Optional.of(SetMaterial.LEATHER);
        }
        if (path.contains("netherite")) {
            return Optional.of(SetMaterial.NETHERITE);
        }
        if (path.contains("diamond")) {
            return Optional.of(SetMaterial.DIAMOND);
        }
        if (path.contains("golden") || path.contains("gold_")) {
            return Optional.of(SetMaterial.GOLDEN);
        }
        if (path.contains("iron")) {
            return Optional.of(SetMaterial.IRON);
        }
        return Optional.empty();
    }

    private static boolean isArmorSetPiece(ItemStack stack) {
        return RpgArmorBridge.isHumanoidArmor(stack);
    }

    private static double rareSetChance(Rarity rarity) {
        return switch (rarity) {
            case COMMON, UNCOMMON -> 0.0D;
            case RARE -> 0.08D;
            case EPIC -> 0.16D;
            case LEGENDARY -> 0.28D;
        };
    }

    private static String generatedSetId(ItemStack stack, SetMaterial material, SetArchetype archetype) {
        if (EquipmentProgression.getTier(stack) >= EquipmentProgression.FIRST_JOB_TIER
                || stack.getItem() instanceof FirstJobArmorItem) {
            return JOB_GENERATED_SET_PREFIX + EquipmentProgression.getTier(stack)
                    + "_" + firstJobSetBaseId(stack, material) + "_" + archetype.id();
        }
        return NOVICE_GENERATED_SET_PREFIX + material.id() + "_" + archetype.id();
    }

    private static SetMaterial starterMaterialFor(int tier) {
        if (tier >= EquipmentProgression.THIRD_JOB_TIER) {
            return SetMaterial.NETHERITE;
        }
        if (tier >= EquipmentProgression.SECOND_JOB_TIER) {
            return SetMaterial.DIAMOND;
        }
        return SetMaterial.IRON;
    }

    private static String firstJobSetBaseId(ItemStack stack, SetMaterial material) {
        if (stack.getItem() instanceof FirstJobArmorItem firstJobArmor) {
            return firstJobArmor.series().id();
        }
        String requiredClass = RpgItemDataBridge.getOrDefault(stack, ModDataComponents.REQUIRED_CLASS, "");
        if (requiredClass.isBlank()) {
            requiredClass = "adventurer";
        }
        return requiredClass + "_" + material.id();
    }

    private static final class MutableSetInfo {
        private final SetArchetype archetype;
        private final SetMaterial material;
        private int count;

        private MutableSetInfo(SetArchetype archetype, SetMaterial material) {
            this.archetype = archetype;
            this.material = material;
        }
    }
}
