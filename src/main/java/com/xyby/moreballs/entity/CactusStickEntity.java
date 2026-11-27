package com.xyby.moreballs.entity;

import com.xyby.moreballs.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

import java.util.UUID;

public class CactusStickEntity extends Entity {
    private UUID targetUuid;
    private int ageTicks = 0;

    public CactusStickEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public CactusStickEntity(ServerWorld world, LivingEntity target) {
        this(ModEntities.CACTUS_STICK, world);
        this.targetUuid = target.getUuid();
        this.setPosition(target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ());
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (!(this.getWorld() instanceof ServerWorld world)) return;

        Entity target = targetUuid != null ? world.getEntity(targetUuid) : null;
        if (target instanceof LivingEntity living && living.isAlive()) {
            this.setPosition(living.getX(), living.getY() + living.getHeight() * 0.5, living.getZ());
            if (ageTicks % 13 == 0) { // every 0.65s
                living.damage(world, world.getDamageSources().cactus(), 1.0f);
            }
        }

        ageTicks++;
        if (ageTicks >= 60) { // 3s
            world.spawnParticles(ParticleTypes.COMPOSTER, this.getX(), this.getY(), this.getZ(), 8, 0.2, 0.2, 0.2, 0.05);
            this.discard();
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        if (nbt.containsUuid("Target")) this.targetUuid = nbt.getUuid("Target");
        this.ageTicks = nbt.getInt("AgeTicks");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        if (this.targetUuid != null) nbt.putUuid("Target", this.targetUuid);
        nbt.putInt("AgeTicks", this.ageTicks);
    }
}
