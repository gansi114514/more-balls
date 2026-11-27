package com.xyby.moreballs.event;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ModEvents {
    public static final Map<UUID, Integer> TOTEM_IMMUNITY = new ConcurrentHashMap<>();

    public static void register() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, damageSource, damageAmount) -> {
            if (damageSource.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return true;
            }
            Integer count = TOTEM_IMMUNITY.get(entity.getUuid());
            if (count == null || count <= 0) {
                return true;
            }
            if (count == 1) {
                TOTEM_IMMUNITY.remove(entity.getUuid());
            } else {
                TOTEM_IMMUNITY.put(entity.getUuid(), count - 1);
            }

            entity.setHealth(1.0f);
            entity.clearStatusEffects();
            entity.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 900, 1));
            entity.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 100, 1));
            entity.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 800, 0));

            if (entity.getWorld() instanceof ServerWorld world) {
                world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        entity.getX(), entity.getY() + 1.0, entity.getZ(),
                        30, 0.4, 0.6, 0.4, 0.2);
                world.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        SoundEvents.ITEM_TOTEM_USE, SoundCategory.PLAYERS, 1.0f, 1.0f);
            }
            return false;
        });
    }
}
