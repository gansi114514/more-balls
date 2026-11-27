package com.xyby.moreballs.entity;

import com.xyby.moreballs.registry.ModEntities;
import com.xyby.moreballs.registry.ModItems;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

public class BeaconZoneEntity extends Entity {
    private int ageTicks = 0;

    public BeaconZoneEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public BeaconZoneEntity(ServerWorld world, double x, double y, double z) {
        this(ModEntities.BEACON_ZONE, world);
        this.setPosition(x, y, z);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (!(this.getWorld() instanceof ServerWorld world)) return;

        if (ageTicks == 0 || ageTicks == 500) {
            applyBeaconPulse(world);
        }
        if (ageTicks % 100 == 0) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_BEACON_AMBIENT, SoundCategory.BLOCKS, 1.0f, 1.0f);
        }
        if (ageTicks % 5 == 0) {
            world.spawnParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.3, this.getZ(), 2, 0.3, 0.3, 0.3, 0.02);
        }

        ageTicks++;
        if (ageTicks >= 998) { // 49.9s
            world.spawnParticles(ParticleTypes.ENCHANT, this.getX(), this.getY(), this.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
            world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("beacon_ball"))));
            this.discard();
        }
    }

    private void applyBeaconPulse(ServerWorld world) {
        Box box = this.getBoundingBox().expand(50.0);
        for (PlayerEntity player : world.getEntitiesByClass(PlayerEntity.class, box, p -> p.squaredDistanceTo(this) <= 2500.0)) {
            player.removeStatusEffect(StatusEffects.SLOWNESS);
            player.removeStatusEffect(StatusEffects.MINING_FATIGUE);
            player.removeStatusEffect(StatusEffects.NAUSEA);
            player.removeStatusEffect(StatusEffects.HUNGER);
            player.removeStatusEffect(StatusEffects.BLINDNESS);
            player.removeStatusEffect(StatusEffects.POISON);
            player.removeStatusEffect(StatusEffects.WEAKNESS);
            player.removeStatusEffect(StatusEffects.WITHER);
            player.removeStatusEffect(StatusEffects.BAD_OMEN);
            player.removeStatusEffect(StatusEffects.TRIAL_OMEN);
            player.removeStatusEffect(StatusEffects.DARKNESS);
            player.removeStatusEffect(StatusEffects.RAID_OMEN);
            player.removeStatusEffect(StatusEffects.INFESTED);
            player.removeStatusEffect(StatusEffects.OOZING);
            player.removeStatusEffect(StatusEffects.WEAVING);
            player.removeStatusEffect(StatusEffects.WIND_CHARGED);

            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 500, 1));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 500, 1));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 500, 1));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 500, 1));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 500, 1));
        }

        for (HostileEntity mob : world.getEntitiesByClass(HostileEntity.class, box, m -> m.squaredDistanceTo(this) <= 2500.0)) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 500, 1));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 500, 1));
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        this.ageTicks = nbt.getInt("AgeTicks");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("AgeTicks", this.ageTicks);
    }
}
