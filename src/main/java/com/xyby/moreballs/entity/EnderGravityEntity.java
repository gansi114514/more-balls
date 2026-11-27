package com.xyby.moreballs.entity;

import com.xyby.moreballs.registry.ModEntities;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.EndermiteEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class EnderGravityEntity extends Entity {
    private int ageTicks = 0;
    private final Set<UUID> cancelled = new HashSet<>();

    public EnderGravityEntity(EntityType<?> type, World world) {
        super(type, world);
        this.noClip = true;
    }

    public EnderGravityEntity(ServerWorld world, double x, double y, double z) {
        this(ModEntities.ENDER_GRAVITY, world);
        this.setPosition(x, y, z);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {}

    @Override
    public void tick() {
        super.tick();
        if (!(this.getWorld() instanceof ServerWorld world)) return;

        if (ageTicks % 2 == 0) {
            world.spawnParticles(ParticleTypes.PORTAL, this.getX(), this.getY(), this.getZ(), 10, 0.5, 0.5, 0.5, 0.2);
        }

        Box box = this.getBoundingBox().expand(48.0);
        for (Entity e : world.getOtherEntities(this, box)) {
            if (!e.isAlive() || e instanceof PlayerEntity || e instanceof ItemEntity
                    || e instanceof ExperienceOrbEntity || e instanceof EnderGravityEntity) {
                continue;
            }
            double maxRange = (e instanceof EndermanEntity || e instanceof EndermiteEntity) ? 48.0 : 8.0;
            double strength = (e instanceof EndermanEntity) ? 1.0 : (e instanceof EndermiteEntity ? 0.2 : 0.1);

            double dx = this.getX() - e.getX();
            double dy = this.getY() - e.getY();
            double dz = this.getZ() - e.getZ();
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (dist > maxRange || dist < 0.1) continue;

            if (!cancelled.contains(e.getUuid()) && e instanceof BallProjectileEntity ball) {
                double rate = switch (ball.getBallId()) {
                    case "heavy_ball" -> 0.9;
                    case "netherite_ball" -> 0.7;
                    case "diamond_ball", "emerald_ball", "wind_charge_ball", "fire_ball" -> 0.65;
                    case "gold_ball", "copper_ball", "iron_ball", "big_powder_snowball", "big_spider_web_ball" -> 0.6;
                    case "small_fire_ball" -> 0.35;
                    case "wither_ball" -> 0.25;
                    default -> 0.55;
                };
                Vec3d v = e.getVelocity();
                e.setVelocity(v.multiply(1.0 - rate));
                cancelled.add(e.getUuid());
            }

            e.addVelocity(dx / dist * strength, dy / dist * strength, dz / dist * strength);
            e.velocityModified = true;
        }

        ageTicks++;
        if (ageTicks >= 160) { // 8s
            world.spawnParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY(), this.getZ(), 20, 0.5, 0.5, 0.5, 0.1);
            this.discard();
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
