package com.yichede.yichederrpg.attribute;

import com.yichede.yichederrpg.YiCheDeRPG;
import com.yichede.yichederrpg.accessory.AccessoryDefinition;
import com.yichede.yichederrpg.accessory.AccessorySpecialEffectHandler;
import com.yichede.yichederrpg.equipment.VanillaMainHandAttributeHelper;
import com.yichede.yichederrpg.network.packet.SyncAttributesPacket;
import com.yichede.yichederrpg.network.packet.SyncResourcesPacket;
import com.yichede.yichederrpg.platform.RpgPlayerBridge;
import com.yichede.yichederrpg.api.RPGSystemAPI;
import com.yichede.yichederrpg.job.ClassQuestManager;
import com.yichede.yichederrpg.skill.skills.BerserkerSoulSkill;
import com.yichede.yichederrpg.skill.skills.ComboMasterSkill;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import com.yichede.yichederrpg.resource.ResourceContainer;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@SuppressWarnings("null")
public class AttributeEventHandler {
    
    private static final String VIT_AIR_BONUS_TAG = "yichederrpg:vit_air_bonus_ticks";
    private static final String VIT_AIR_UNDERWATER_TAG = "yichederrpg:vit_air_underwater";
    private static final int VIT_PER_BREATH_SECOND = 5;
    private static final int TICKS_PER_BREATH_STEP = 10;
    private static final int AIR_RECOVERY_PER_TICK = 4;
    private static final String LAST_HEALTH_TAG = "yichederrpg:last_health";
    private static final String LAST_MAX_HEALTH_TAG = "yichederrpg:last_max_health";
    private static final int LOGIN_HEALTH_RESTORE_TICKS = 100;
    private static final int RESOURCE_SYNC_INTERVAL_TICKS = 10;
    private static final double RESOURCE_SYNC_EPSILON = 0.01D;
    private static final Identifier LEGACY_REFRESH_HEALTH_MODIFIER = Identifier.fromNamespaceAndPath(
            YiCheDeRPG.MOD_ID, "rpg_base_health");

    private final AttributeAPIImpl api;
    private final Map<UUID, Integer> lastArmorValues = new ConcurrentHashMap<>();
    private final Map<UUID, Double> lastMaxManaValues = new ConcurrentHashMap<>();
    private final Map<UUID, Double> lastMaxStaminaValues = new ConcurrentHashMap<>();
    private final Map<UUID, ResourceSnapshot> lastResourceSnapshots = new ConcurrentHashMap<>();
    private final Map<UUID, HealthRestoreSnapshot> pendingLoginHealthRestores = new ConcurrentHashMap<>();
    
    public AttributeEventHandler(AttributeAPIImpl api) {
        this.api = api;
    }
    
    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        AttributeContainer container = RpgPlayerBridge.attributes(player);
        
        // 如果是新玩家，初始化預設屬性
        if (container.getLevel() <= 0) {
            container.setLevel(1);
            container.setAvailablePoints(0);
            
            // 設置預設主要屬性值
            container.setBaseValue(AttributeTypes.STRENGTH, 1);
            container.setBaseValue(AttributeTypes.AGILITY, 1);
            container.setBaseValue(AttributeTypes.VITALITY, 1);
            container.setBaseValue(AttributeTypes.INTELLIGENCE, 1);
            container.setBaseValue(AttributeTypes.LUCK, 1);
            
            YiCheDeRPG.LOGGER.debug("初始化玩家 {} 的屬性", player.getName().getString());
        }
        
        // 若資料缺少主要屬性，補上預設值，避免首點加點被吃掉
        ensurePrimaryDefaults(container);
        container.markAllDirty();
        removeLegacyRefreshHealthModifier(player);
        rememberLoginHealth(player);
        applyDerivedToPlayer(player);

        // 初次登入同步
        if (player instanceof ServerPlayer serverPlayer) {
            syncToClient(serverPlayer, container);
        }
    }
    
    @SubscribeEvent
    public void onPlayerLevelChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        // 這裡可以添加等級變化的處理邏輯
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        storeHealthSnapshot(event.getEntity());
        UUID id = event.getEntity().getUUID();
        lastArmorValues.remove(id);
        lastMaxManaValues.remove(id);
        lastMaxStaminaValues.remove(id);
        lastResourceSnapshots.remove(id);
        pendingLoginHealthRestores.remove(id);
    }
    
    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        
        Player player = event.getEntity();
        AttributeContainer container = RpgPlayerBridge.attributes(player);
        applyVitalityBreathBonus(player);

        UUID id = player.getUUID();
        boolean needsUpdate = false;
        
        // 檢查護甲值是否變化（包含原版盔甲），變動則強制標髒以重新計算防禦/減傷
        int armorNow = player.getArmorValue();
        Integer armorPrev = lastArmorValues.get(id);
        if (armorPrev == null || armorPrev != armorNow) {
            lastArmorValues.put(id, armorNow);
            container.markDirty(AttributeTypes.DEFENSE);
            container.markDirty(AttributeTypes.PHYSICAL_REDUCTION);
            needsUpdate = true;
        }
        
        // 檢查武器是否變化，只在變化時標記物攻為 dirty
        // 只在有變化或容器為 dirty 時才應用衍生屬性（減少不必要的計算）
        if (needsUpdate || container.isDirty() || player.tickCount % 5 == 0) {
            applyDerivedToPlayer(player);
        }
        
        // 每 10 tick (0.5 秒) 同步一次，提升流暢度
        if (player.tickCount % 10 == 0) {
            if (container.isDirty()) {
                if (player instanceof ServerPlayer serverPlayer) {
                    syncToClient(serverPlayer, container);
                }
                container.markClean();
            }
        }

        if (player.tickCount % 20 == 0) {
            storeHealthSnapshot(player);
            HealthRestoreSnapshot snapshot = pendingLoginHealthRestores.get(id);
            if (snapshot != null && player.tickCount - snapshot.loginTick() > LOGIN_HEALTH_RESTORE_TICKS) {
                pendingLoginHealthRestores.remove(id);
            }
        }
    }

    private void applyVitalityBreathBonus(Player player) {
        int bonusTicks = getVitalityBreathBonusTicks(player);
        var persistentData = player.getPersistentData();
        int previousBonus = persistentData.getInt(VIT_AIR_BONUS_TAG).orElse(0);
        boolean wasUnderwater = persistentData.getBoolean(VIT_AIR_UNDERWATER_TAG).orElse(false);
        boolean underwater = player.isUnderWater();
        int vanillaMaxAir = player.getMaxAirSupply();
        int extendedMaxAir = vanillaMaxAir + bonusTicks;

        if (!underwater) {
            int currentAir = player.getAirSupply();
            if (currentAir > extendedMaxAir) {
                player.setAirSupply(extendedMaxAir);
            } else if (currentAir >= vanillaMaxAir && currentAir < extendedMaxAir) {
                player.setAirSupply(Math.min(extendedMaxAir, currentAir + AIR_RECOVERY_PER_TICK));
            }
            persistentData.putInt(VIT_AIR_BONUS_TAG, bonusTicks);
            persistentData.putBoolean(VIT_AIR_UNDERWATER_TAG, false);
            return;
        }

        int currentAir = player.getAirSupply();
        if (!wasUnderwater) {
            if (currentAir < extendedMaxAir) {
                player.setAirSupply(extendedMaxAir);
            }
        } else if (bonusTicks != previousBonus) {
            int adjustedAir = currentAir + (bonusTicks - previousBonus);
            player.setAirSupply(Math.max(0, Math.min(extendedMaxAir, adjustedAir)));
        }

        persistentData.putInt(VIT_AIR_BONUS_TAG, bonusTicks);
        persistentData.putBoolean(VIT_AIR_UNDERWATER_TAG, true);
    }

    private int getVitalityBreathBonusTicks(Player player) {
        double vitality = api.getAttribute(player, AttributeTypes.VITALITY);
        int steps = Math.max(0, (int) Math.floor(vitality) / VIT_PER_BREATH_SECOND);
        return steps * TICKS_PER_BREATH_STEP;
    }
    
    private void applyDerivedToPlayer(Player player) {
        // 同步最大生命到原版屬性
        double attrMaxHealth = api.getAttribute(player, AttributeTypes.MAX_HEALTH);
        var vanillaMax = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (vanillaMax != null) {
            double oldMax = vanillaMax.getBaseValue();
            if (Math.abs(oldMax - attrMaxHealth) > 0.001) {
                float oldHealth = player.getHealth();
                vanillaMax.setBaseValue(attrMaxHealth);
                // ⚠️ 重要：不要在玩家死亡時（health <= 0）把血量「補回滿血」，
                // 否則伺服器端會判定玩家已經活著，導致死亡畫面按「重生」無效（PERFORM_RESPAWN 直接 return）。
                if (oldHealth > 0.0F) {
                    HealthRestoreSnapshot snapshot = pendingLoginHealthRestores.get(player.getUUID());
                    boolean restoredFromLoginSnapshot = false;
                    if (snapshot != null && player.tickCount - snapshot.loginTick() <= LOGIN_HEALTH_RESTORE_TICKS
                            && snapshot.maxHealth() > 0.0) {
                        double ratio = clamp(snapshot.health() / snapshot.maxHealth(), 0.0, 1.0);
                        player.setHealth((float) clamp(attrMaxHealth * ratio, 1.0, attrMaxHealth));
                        restoredFromLoginSnapshot = true;
                        if (attrMaxHealth >= snapshot.maxHealth() - 0.5) {
                            pendingLoginHealthRestores.remove(player.getUUID());
                        }
                    }
                    if (!restoredFromLoginSnapshot) {
                        if (attrMaxHealth > oldMax && oldHealth >= oldMax - 0.5F) {
                            player.setHealth((float) attrMaxHealth);
                        } else if (oldHealth > attrMaxHealth) {
                            player.setHealth((float) attrMaxHealth);
                        }
                    }
                }
            }
        }
        
        // 讓魔力/體力容器的當前值不超過上限
        var resourceAPI = com.yichede.yichederrpg.api.RPGSystemAPI.getResourceAPI();
        resourceAPI.ifPresent(apiRes -> {
            ResourceContainer containerRes = RpgPlayerBridge.resources(player);
            double maxMana = apiRes.getMaxMana(player);
            double maxStamina = apiRes.getMaxStamina(player);
            UUID id = player.getUUID();
            Double previousMaxMana = lastMaxManaValues.put(id, maxMana);
            Double previousMaxStamina = lastMaxStaminaValues.put(id, maxStamina);
            boolean forceResourceSync = false;
            if (containerRes.getCurrentMana() > maxMana) {
                containerRes.setCurrentMana(maxMana);
                forceResourceSync = true;
            } else if (previousMaxMana != null && maxMana > previousMaxMana) {
                containerRes.setCurrentMana(Math.min(maxMana, containerRes.getCurrentMana() + (maxMana - previousMaxMana)));
                forceResourceSync = true;
            }
            if (containerRes.getCurrentStamina() > maxStamina) {
                containerRes.setCurrentStamina(maxStamina);
                forceResourceSync = true;
            } else if (previousMaxStamina != null && maxStamina > previousMaxStamina) {
                containerRes.setCurrentStamina(Math.min(maxStamina, containerRes.getCurrentStamina() + (maxStamina - previousMaxStamina)));
                forceResourceSync = true;
            }
            if ((previousMaxMana != null && Math.abs(previousMaxMana - maxMana) > RESOURCE_SYNC_EPSILON)
                    || (previousMaxStamina != null && Math.abs(previousMaxStamina - maxStamina) > RESOURCE_SYNC_EPSILON)) {
                forceResourceSync = true;
            }
            syncResourcesIfNeeded(player, containerRes, maxMana, maxStamina, forceResourceSync);
        });

        // 把物理攻擊應用到原版攻擊傷害屬性
        double attrPhysAttack = api.getAttribute(player, AttributeTypes.PHYSICAL_ATTACK);
        var attackAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (attackAttr != null) {
            double vanillaMainHandAttack = VanillaMainHandAttributeHelper.attackDamageBonus(player.getMainHandItem());
            double newBase = Math.max(0.0D, 1.0 + attrPhysAttack - vanillaMainHandAttack);
            if (Math.abs(attackAttr.getBaseValue() - newBase) > 0.001) {
                attackAttr.setBaseValue(newBase);
            }
        }

        // 攻擊速度加成：以原版基礎攻速為底乘上百分比
        var attackSpeedAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
        if (attackSpeedAttr != null) {
            double base = attackSpeedAttr.getAttribute().value().getDefaultValue(); // 玩家默認 4.0
            double bonusPct = api.getAttribute(player, AttributeTypes.ATTACK_SPEED) + getSkillAttackSpeedBonus(player);
            double newBase = base * (1 + bonusPct / 100.0);
            if (Math.abs(attackSpeedAttr.getBaseValue() - newBase) > 0.001) {
                attackSpeedAttr.setBaseValue(newBase);
            }
        }

        // 移動速度：套用 RPG 加成（絕對值）
        var moveSpeedAttr = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (moveSpeedAttr != null) {
            // ⚠️ 不要使用 Attribute 的 defaultValue：那是「屬性型別」預設值，不等於玩家原版基礎值，
            // 在不同版本/映射下可能導致取到過大的數值（進而讓玩家在 0% 加成時也跑得超快）。
            // 玩家原版移速基礎值固定以 0.1 作為基準，再套用 0~40% 的加成，最高 0.14。
            double base = 0.1;
            double bonusPct = Math.min(40.0, Math.max(0.0, api.getAttribute(player, AttributeTypes.MOVE_SPEED) + getSkillMoveSpeedBonus(player)));
            double additive = base * (bonusPct / 100.0);
            double newBase = base + additive;
            if (Math.abs(moveSpeedAttr.getBaseValue() - newBase) > 0.00001) {
                moveSpeedAttr.setBaseValue(newBase);
            }
        }
    }

    @SubscribeEvent
    public void onLivingDamagePre(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Pre event) {
        if (event.getNewDamage() <= 0) return;
        if (!(event.getSource().getEntity() instanceof net.minecraft.server.level.ServerPlayer attacker)) {
            return;
        }
        double critRate = api.getAttribute(attacker, AttributeTypes.CRIT_RATE);   // %
        double critDamage = api.getAttribute(attacker, AttributeTypes.CRIT_DAMAGE); // %
        if (critRate <= 0 || critDamage <= 100) {
            return;
        }
        if (attacker.getRandom().nextDouble() * 100.0 < critRate) {
            float original = event.getNewDamage();
            float critMultiplier = (float) (critDamage / 100.0);
            float critDamageAmount = original * critMultiplier;
            
            // ⭐ 爆擊特效
            var target = event.getEntity();
            if (target instanceof net.minecraft.world.entity.player.Player targetPlayer
                    && AccessorySpecialEffectHandler.hasEquipped(targetPlayer, AccessoryDefinition.ID_STEELHEART_NECKLACE)) {
                critDamageAmount *= 0.85F;
            }
            event.setNewDamage(critDamageAmount);
            if (target.level() instanceof net.minecraft.server.level.ServerLevel level) {
                // 1. 音效：爆擊音效
                level.playSound(null, target.getX(), target.getY(), target.getZ(),
                        net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_CRIT,
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.2F);
                
                // 2. 粒子效果：在目標位置生成爆擊粒子
                for (int i = 0; i < 15; i++) {
                    double offsetX = (attacker.getRandom().nextDouble() - 0.5) * 0.6;
                    double offsetY = attacker.getRandom().nextDouble() * 0.8;
                    double offsetZ = (attacker.getRandom().nextDouble() - 0.5) * 0.6;
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                            target.getX() + offsetX,
                            target.getY() + offsetY,
                            target.getZ() + offsetZ,
                            1, 0, 0, 0, 0.1);
                }
                
                // 3. 額外的金色粒子
                for (int i = 0; i < 8; i++) {
                    double angle = Math.toRadians(i * 45);
                    double offsetX = Math.cos(angle) * 0.4;
                    double offsetZ = Math.sin(angle) * 0.4;
                    level.sendParticles(net.minecraft.core.particles.ParticleTypes.GLOW,
                            target.getX() + offsetX,
                            target.getY() + 0.5,
                            target.getZ() + offsetZ,
                            1, 0, 0.1, 0, 0.05);
                }
            }
        }
    }

    private void syncResourcesIfNeeded(Player player, ResourceContainer containerRes, double maxMana, double maxStamina, boolean force) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ResourceSnapshot snapshot = new ResourceSnapshot(
                containerRes.getCurrentMana(),
                maxMana,
                containerRes.getCurrentStamina(),
                maxStamina
        );
        UUID id = player.getUUID();
        ResourceSnapshot previous = lastResourceSnapshots.get(id);
        if (previous != null && snapshot.closeTo(previous)) {
            return;
        }
        if (!force && previous != null && player.tickCount % RESOURCE_SYNC_INTERVAL_TICKS != 0) {
            return;
        }
        lastResourceSnapshots.put(id, snapshot);
        serverPlayer.connection.send(new ClientboundCustomPayloadPacket(
                new SyncResourcesPacket(
                        snapshot.currentMana(),
                        snapshot.maxMana(),
                        snapshot.currentStamina(),
                        snapshot.maxStamina()
                )
        ));
    }

    private double getSkillAttackSpeedBonus(Player player) {
        var skillAPI = RPGSystemAPI.getSkillAPI();
        if (skillAPI.isEmpty()) {
            return 0.0;
        }
        double bonus = 0.0;
        var apiSkill = skillAPI.get();
        if (apiSkill.getEquippedPassiveSkills(player).contains("yichederrpg:combo_master")) {
            int level = apiSkill.getSkillLevel(player, "yichederrpg:combo_master");
            var skill = apiSkill.getSkill("yichederrpg:combo_master");
            if (level > 0 && skill.isPresent() && skill.get() instanceof ComboMasterSkill combo) {
                bonus += combo.getAttackSpeedBonus(player, level) * 100.0;
            }
        }
        if (apiSkill.getEquippedPassiveSkills(player).contains("yichederrpg:berserker_soul")) {
            int level = apiSkill.getSkillLevel(player, "yichederrpg:berserker_soul");
            if (level > 0) {
                bonus += BerserkerSoulSkill.getAttackSpeedBonus(player, level) * 100.0;
            }
        }
        return bonus;
    }

    private double getSkillMoveSpeedBonus(Player player) {
        var skillAPI = RPGSystemAPI.getSkillAPI();
        if (skillAPI.isEmpty()) {
            return 0.0;
        }
        var apiSkill = skillAPI.get();
        if (!apiSkill.getEquippedPassiveSkills(player).contains("yichederrpg:berserker_soul")) {
            return 0.0;
        }
        int level = apiSkill.getSkillLevel(player, "yichederrpg:berserker_soul");
        return level > 0 ? BerserkerSoulSkill.getMoveSpeedBonus(player, level) * 100.0 : 0.0;
    }
    
    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        // copyOnDeath() 已處理數據複製
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }

        UUID id = player.getUUID();
        lastArmorValues.remove(id);
        lastMaxManaValues.remove(id);
        lastMaxStaminaValues.remove(id);
        lastResourceSnapshots.remove(id);
        pendingLoginHealthRestores.remove(id);

        AttributeContainer container = RpgPlayerBridge.attributes(player);
        container.markAllDirty();
        removeLegacyRefreshHealthModifier(player);
        applyDerivedToPlayer(player);
        player.setHealth(player.getMaxHealth());

        if (player instanceof ServerPlayer serverPlayer) {
            syncToClient(serverPlayer, container);
        }
    }
    
    private void syncToClient(ServerPlayer player, AttributeContainer container) {
        SyncAttributesPacket packet = new SyncAttributesPacket(
                buildAttributeSnapshot(player),
                buildBaseSnapshot(player),
                container.getAvailablePoints(),
                ClassQuestManager.data(player).getCurrentClass().id()
        );
        player.connection.send(new ClientboundCustomPayloadPacket(packet));
    }
    
    private Map<String, Double> buildAttributeSnapshot(Player player) {
        Map<String, Double> map = new java.util.HashMap<>();
        api.getDefinitions().forEach((id, def) -> {
            map.put(id, api.getAttribute(player, id));
        });
        return map;
    }

    private Map<String, Double> buildBaseSnapshot(Player player) {
        Map<String, Double> map = new java.util.HashMap<>();
        api.getDefinitions().forEach((id, def) -> {
            map.put(id, api.getBaseAttribute(player, id));
        });
        return map;
    }

    private static void removeLegacyRefreshHealthModifier(Player player) {
        var maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.removeModifier(LEGACY_REFRESH_HEALTH_MODIFIER);
        }
    }

    private void rememberLoginHealth(Player player) {
        var data = player.getPersistentData();
        if (!data.contains(LAST_HEALTH_TAG) || !data.contains(LAST_MAX_HEALTH_TAG)) {
            return;
        }
        double health = data.getDouble(LAST_HEALTH_TAG).orElse(0.0D);
        double maxHealth = data.getDouble(LAST_MAX_HEALTH_TAG).orElse(0.0D);
        if (health > 0.0 && maxHealth > 0.0) {
            pendingLoginHealthRestores.put(player.getUUID(),
                    new HealthRestoreSnapshot(health, maxHealth, player.tickCount));
        }
    }

    private void storeHealthSnapshot(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        double maxHealth = Math.max(player.getMaxHealth(), api.getAttribute(player, AttributeTypes.MAX_HEALTH));
        if (player.getHealth() > 0.0F && maxHealth > 0.0) {
            var data = player.getPersistentData();
            data.putDouble(LAST_HEALTH_TAG, player.getHealth());
            data.putDouble(LAST_MAX_HEALTH_TAG, maxHealth);
        }
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private void ensurePrimaryDefaults(AttributeContainer container) {
        api.getDefinitions().forEach((id, def) -> {
            if (def.isPrimary()) {
                double base = container.getBaseValue(id);
                if (base <= 0) {
                    container.setBaseValue(id, def.defaultValue());
                }
            }
        });
    }

    private record HealthRestoreSnapshot(double health, double maxHealth, int loginTick) {
    }

    private record ResourceSnapshot(double currentMana, double maxMana, double currentStamina, double maxStamina) {
        private boolean closeTo(ResourceSnapshot other) {
            return Math.abs(currentMana - other.currentMana) <= RESOURCE_SYNC_EPSILON
                    && Math.abs(maxMana - other.maxMana) <= RESOURCE_SYNC_EPSILON
                    && Math.abs(currentStamina - other.currentStamina) <= RESOURCE_SYNC_EPSILON
                    && Math.abs(maxStamina - other.maxStamina) <= RESOURCE_SYNC_EPSILON;
        }
    }
}

