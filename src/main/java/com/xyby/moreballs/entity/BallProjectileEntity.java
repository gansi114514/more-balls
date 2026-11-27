package com.xyby.moreballs.entity;

import com.xyby.moreballs.event.ModEvents;
import com.xyby.moreballs.item.BallDefinition;
import com.xyby.moreballs.registry.ModEntities;
import com.xyby.moreballs.registry.ModItems;
import com.xyby.moreballs.registry.ModSounds;
import net.minecraft.block.*;
import net.minecraft.block.entity.BrushableBlockEntity;
import net.minecraft.entity.*;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.*;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

public class BallProjectileEntity extends ThrownItemEntity {
    private static final TrackedData<String> BALL_ID = DataTracker.registerData(BallProjectileEntity.class, TrackedDataHandlerRegistry.STRING);

    private int flightTicks = 0;
    private boolean stuckInGround = false;
    private boolean magmaSplitDone = false;

    public BallProjectileEntity(EntityType<? extends ThrownItemEntity> type, World world) {
        super(type, world);
    }

    public BallProjectileEntity(LivingEntity owner, World world, ItemStack stack, String ballId) {
        super(ModEntities.BALL_PROJECTILE, owner, world, stack);
        this.dataTracker.set(BALL_ID, ballId);
        BallDefinition def = ModItems.BALL_DEFS.get(ballId);
        if (def != null && def.zeroGravity()) {
            this.setNoGravity(true);
        }
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(BALL_ID, "stone_ball");
    }

    public String getBallId() {
        return this.dataTracker.get(BALL_ID);
    }

    @Override
    protected Item getDefaultItem() {
        Item item = ModItems.get(getBallId());
        return item != null ? item : ModItems.get("stone_ball");
    }

    @Override
    public ItemStack getStack() {
        Item item = ModItems.get(getBallId());
        return item != null ? new ItemStack(item) : super.getStack();
    }

    @Override
    protected double getGravity() {
        if (stuckInGround) return 0.0;
        BallDefinition def = ModItems.BALL_DEFS.get(getBallId());
        return def != null ? def.gravity() : 0.03;
    }

    @Override
    public void tick() {
        String id = getBallId();
        if (stuckInGround) {
            if (this.getWorld() instanceof ServerWorld world) {
                PlayerEntity nearest = world.getClosestPlayer(this, 1.5);
                if (nearest != null && nearest.isAlive()) {
                    Item item = ModItems.get(id);
                    if (item != null) {
                        ItemStack stack = new ItemStack(item);
                        if (!nearest.getInventory().insertStack(stack)) {
                            nearest.dropItem(stack, false);
                        }
                    }
                    this.discard();
                }
            }
            return;
        }

        super.tick();
        if (!(this.getWorld() instanceof ServerWorld world)) return;
        flightTicks++;

        // Magma Cream Ball mid-air split at 10 ticks
        if (id.equals("magma_cream_ball") && !magmaSplitDone && flightTicks >= 10) {
            magmaSplitDone = true;
            double subPower = 0.45;
            double goldAngle = Math.PI * (3.0 - Math.sqrt(5.0));
            for (int i = 0; i < 16; i++) {
                double y = 1.0 - (i / 15.0) * 2.0;
                double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
                double theta = goldAngle * i;
                BallProjectileEntity sub = new BallProjectileEntity(
                        this.getOwner() instanceof LivingEntity l ? l : null,
                        world, new ItemStack(ModItems.get("magma_cream_ball")), "magma_cream_sub_ball"
                );
                sub.setPosition(this.getX(), this.getY(), this.getZ());
                sub.setVelocity(Math.cos(theta) * r * subPower, y * subPower, Math.sin(theta) * r * subPower);
                world.spawnEntity(sub);
            }
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_MAGMA_CUBE_SQUISH, SoundCategory.PLAYERS, 1.0f, 1.0f);
            world.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 15, 0.2, 0.2, 0.2, 0.05);
            this.discard();
            return;
        }

        // Bucket ball in-flight liquid/powder snow capture
        if (id.equals("bucket_ball")) {
            BlockPos pos = this.getBlockPos();
            BlockState state = world.getBlockState(pos);
            if (state.isOf(Blocks.POWDER_SNOW)) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState());
                world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL_POWDER_SNOW, SoundCategory.BLOCKS, 1.0f, 1.0f);
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("powder_snow_bucket_ball"))));
                this.discard();
                return;
            } else if (state.isOf(Blocks.WATER) && state.getFluidState().isStill()) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState());
                world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL, SoundCategory.BLOCKS, 1.0f, 1.0f);
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("water_bucket_ball"))));
                this.discard();
                return;
            } else if (state.isOf(Blocks.LAVA) && state.getFluidState().isStill()) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState());
                world.playSound(null, pos, SoundEvents.ITEM_BUCKET_FILL_LAVA, SoundCategory.BLOCKS, 1.0f, 1.0f);
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("lava_bucket_ball"))));
                this.discard();
                return;
            }
        }

        // Dynamic particles for special balls
        if (flightTicks % 2 == 0) {
            if (id.equals("fire_ball") || id.equals("small_fire_ball")) {
                world.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 2, 0.05, 0.05, 0.05, 0.01);
            } else if (id.equals("wither_ball")) {
                world.spawnParticles(ParticleTypes.SMOKE, this.getX(), this.getY(), this.getZ(), 2, 0.05, 0.05, 0.05, 0.01);
            } else if (id.equals("torch_ball") || id.equals("lava_bucket_ball")) {
                world.spawnParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 1, 0.02, 0.02, 0.02, 0.0);
            }
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult result) {
        if (!(this.getWorld() instanceof ServerWorld world)) return;
        Entity target = result.getEntity();
        String id = getBallId();
        Entity owner = this.getOwner();
        DamageSource dmgSrc = world.getDamageSources().thrown(this, owner);

        if (target instanceof BreezeEntity && (id.equals("heavy_ball") || id.equals("netherite_ball"))) {
            this.setVelocity(this.getVelocity().multiply(-1));
            return;
        }

        // Special entity-hit mechanics
        switch (id) {
            case "heavy_ball" -> {
                double seconds = flightTicks / 20.0;
                int dmg = (int) Math.floor(5.0 + seconds * 60.0);
                target.damage(world, dmgSrc, dmg);
                if (dmg >= 5 && dmg < 10) {
                    world.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.HEAVY_BALL_1, SoundCategory.PLAYERS, 2.0f, 1.0f);
                } else if (dmg >= 10 && dmg < 20) {
                    world.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.HEAVY_BALL_2, SoundCategory.PLAYERS, 4.0f, 1.0f);
                } else if (dmg >= 20) {
                    world.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.HEAVY_BALL, SoundCategory.PLAYERS, 6.0f, 1.0f);
                    world.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.5, 0.5, 0.5, 0.2);
                }
                if (dmg >= 500) {
                    world.spawnEntity(new ItemEntity(world, target.getX(), target.getY(), target.getZ(), new ItemStack(ModItems.get("xy_head"))));
                }
                if (world.random.nextFloat() < 0.02f) {
                    world.spawnParticles(ParticleTypes.ITEM_SNOWBALL, this.getX(), this.getY(), this.getZ(), 10, 0.2, 0.2, 0.2, 0.1);
                    this.discard();
                }
                return;
            }
            case "netherite_ball" -> {
                target.damage(world, dmgSrc, 22.0f);
                if (world.random.nextFloat() < 0.01f) {
                    this.discard();
                }
                return;
            }
            case "emerald_ball" -> {
                boolean isIllager = target instanceof EvokerEntity || target instanceof PillagerEntity
                        || target instanceof VindicatorEntity || target instanceof RavagerEntity
                        || target instanceof VexEntity || target instanceof WitchEntity;
                if (isIllager && target instanceof LivingEntity living) {
                    living.damage(world, dmgSrc, 23.0f);
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20, 6));
                } else {
                    target.damage(world, dmgSrc, 21.0f);
                }
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_STONE_BREAK, SoundCategory.NEUTRAL, 1.0f, 1.2f);
                this.discard();
                return;
            }
            case "gold_ball" -> {
                float dmg = 8.0f + world.random.nextFloat();
                target.damage(world, dmgSrc, dmg);
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_STONE_BREAK, SoundCategory.NEUTRAL, 1.0f, 1.2f);
                // Piercing: do not discard on entity hit!
                return;
            }
            case "copper_ball" -> {
                float dmg = 2.0f + world.random.nextFloat();
                target.damage(world, dmgSrc, dmg);
                if (world.isThundering()) {
                    LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
                    if (bolt != null) {
                        bolt.refreshPositionAfterTeleport(target.getPos());
                        world.spawnEntity(bolt);
                    }
                }
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_COPPER_BREAK, SoundCategory.NEUTRAL, 1.0f, 0.8f);
                this.discard();
                return;
            }
            case "obsidian_ball" -> {
                float dmg = 3.0f + world.random.nextFloat();
                target.damage(world, dmgSrc, dmg);
                for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, this.getBoundingBox().expand(2.0), LivingEntity::isAlive)) {
                    e.damage(world, dmgSrc, 4.0f);
                }
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_STONE_BREAK, SoundCategory.NEUTRAL, 1.0f, 0.8f);
                this.discard();
                return;
            }
            case "shield_ball" -> {
                Box box = this.getBoundingBox().expand(4.0);
                for (LivingEntity e : world.getEntitiesByClass(LivingEntity.class, box, e -> !(e instanceof PlayerEntity))) {
                    Vec3d push = e.getPos().subtract(this.getPos()).normalize().multiply(1.8);
                    e.addVelocity(push.x, 0.7, push.z);
                    e.velocityModified = true;
                }
                world.spawnParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY(), this.getZ(), 5, 0.5, 0.5, 0.5, 0.1);
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_SHIELD_BLOCK, SoundCategory.PLAYERS, 1.0f, 1.0f);
                this.discard();
                return;
            }
            case "tnt_ball" -> {
                world.createExplosion(this, this.getX(), this.getY(), this.getZ(), 4.0f, false, World.ExplosionSourceType.TNT);
                this.discard();
                return;
            }
            case "ender_crystal_ball" -> {
                world.createExplosion(this, this.getX(), this.getY(), this.getZ(), 6.0f, false, World.ExplosionSourceType.TNT);
                this.discard();
                return;
            }
            case "fire_ball" -> {
                target.damage(world, dmgSrc, 6.0f);
                target.setOnFireFor(5);
                world.createExplosion(this, this.getX(), this.getY(), this.getZ(), 1.0f, true, World.ExplosionSourceType.MOB);
                this.discard();
                return;
            }
            case "small_fire_ball" -> {
                target.damage(world, dmgSrc, 5.0f);
                target.setOnFireFor(5);
                world.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.MOB_BALL_HURT, SoundCategory.NEUTRAL, 1.0f, 1.0f);
                this.discard();
                return;
            }
            case "dragon_fireball" -> {
                spawnDragonCloud(world);
                this.discard();
                return;
            }
            case "wind_charge_ball" -> {
                target.damage(world, dmgSrc, 2.0f);
                triggerWindBurst(world);
                this.discard();
                return;
            }
            case "wither_ball" -> {
                if (target instanceof LivingEntity living) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 800, 1));
                }
                world.createExplosion(this, this.getX(), this.getY(), this.getZ(), 1.0f, false, World.ExplosionSourceType.MOB);
                this.discard();
                return;
            }
            case "wither_spawn_ball" -> {
                WitherEntity wither = EntityType.WITHER.create(world, SpawnReason.TRIGGERED);
                if (wither != null) {
                    wither.refreshPositionAfterTeleport(this.getPos());
                    world.spawnEntity(wither);
                }
                this.discard();
                return;
            }
            case "ice_ball", "packed_ice_ball", "blue_ice_ball", "frosted_ice_ball",
                 "big_ice_ball", "big_packed_ice_ball", "big_blue_ice_ball" -> {
                if (target instanceof BlazeEntity) {
                    float dmg = (id.contains("blue")) ? 12.0f : (id.contains("packed") ? 8.0f : 4.0f);
                    target.damage(world, dmgSrc, dmg);
                }
                if (target instanceof LivingEntity living) {
                    int amp = id.contains("blue") ? 2 : (id.contains("packed") ? 1 : 0);
                    int dur = id.startsWith("big_") ? 320 : (id.equals("frosted_ice_ball") ? 160 : (id.contains("blue") ? 120 : (id.contains("packed") ? 80 : 40)));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, dur, amp));
                }
                if (id.equals("frosted_ice_ball")) {
                    int r = (target instanceof IronGolemEntity || target instanceof RavagerEntity) ? 2 : 1;
                    fillBlocks(world, target.getBlockPos(), r, Blocks.FROSTED_ICE, Blocks.COBBLESTONE);
                }
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.NEUTRAL, 1.0f, 0.8f);
                this.discard();
                return;
            }
            case "spider_web_ball" -> {
                world.setBlockState(target.getBlockPos(), Blocks.COBWEB.getDefaultState());
                this.discard();
                return;
            }
            case "big_spider_web_ball" -> {
                place3x3(world, target.getBlockPos(), Direction.UP, Blocks.COBWEB, true);
                this.discard();
                return;
            }
            case "big_powder_snowball" -> {
                place3x3(world, target.getBlockPos(), Direction.UP, Blocks.POWDER_SNOW, true);
                this.discard();
                return;
            }
            case "cactus_ball" -> {
                target.damage(world, dmgSrc, 1.0f);
                if (target instanceof LivingEntity living) {
                    world.spawnEntity(new CactusStickEntity(world, living));
                }
                this.discard();
                return;
            }
            case "torch_ball" -> {
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("torch_ball"))));
                this.discard();
                return;
            }
            case "honey_ball" -> {
                if (target instanceof LivingEntity living) {
                    living.removeStatusEffect(StatusEffects.POISON);
                }
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_HONEY_BLOCK_BREAK, SoundCategory.NEUTRAL, 1.0f, 0.8f);
                this.discard();
                return;
            }
            case "chorus_fruit_ball" -> {
                if (target instanceof LivingEntity living) {
                    randomChorusTeleport(world, living);
                }
                this.discard();
                return;
            }
            case "noteblock_ball" -> {
                playMobNoteSound(world, target);
                world.spawnParticles(ParticleTypes.NOTE, this.getX(), this.getY() + 0.5, this.getZ(), 5, 0.2, 0.2, 0.2, 0.1);
                this.discard();
                return;
            }
            case "ender_ball_teleport" -> {
                if (owner instanceof ServerPlayerEntity sp) {
                    sp.teleport(world, this.getX(), this.getY(), this.getZ(), java.util.Set.of(), sp.getYaw(), sp.getPitch(), false);
                    world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                }
                this.discard();
                return;
            }
            case "ender_ball_gathered" -> {
                world.spawnEntity(new EnderGravityEntity(world, this.getX(), this.getY(), this.getZ()));
                this.discard();
                return;
            }
            case "beacon_ball" -> {
                world.spawnEntity(new BeaconZoneEntity(world, this.getX(), this.getY() + 1.0, this.getZ()));
                this.discard();
                return;
            }
            case "totem_of_undying_ball" -> {
                if (target instanceof LivingEntity living) {
                    ModEvents.TOTEM_IMMUNITY.merge(living.getUuid(), 1, Integer::sum);
                    world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, living.getX(), living.getY() + 1.0, living.getZ(), 15, 0.3, 0.5, 0.3, 0.1);
                }
                this.discard();
                return;
            }
            case "golden_apple_ball" -> {
                if (target instanceof LivingEntity living) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 2400, 0));
                    if (living instanceof PlayerEntity p) {
                        p.getHungerManager().add(4, 9.6f);
                    }
                }
                this.discard();
                return;
            }
            case "enchanted_golden_apple_ball" -> {
                if (target instanceof LivingEntity living) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 600, 1));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 2400, 3));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 6000, 0));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 6000, 0));
                    if (living instanceof PlayerEntity p) {
                        p.getHungerManager().add(4, 9.6f);
                    }
                }
                this.discard();
                return;
            }
            case "xp_ball_full" -> {
                target.damage(world, dmgSrc, 15.0f);
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.NEUTRAL, 1.0f, 0.8f);
                this.discard();
                return;
            }
            case "brush_ball" -> {
                if (target instanceof ArmadilloEntity armadillo && !armadillo.isBaby()) {
                    if (world.random.nextFloat() < 0.125f) {
                        world.spawnEntity(new ItemEntity(world, armadillo.getX(), armadillo.getY() + 0.5, armadillo.getZ(), new ItemStack(Items.ARMADILLO_SCUTE)));
                    }
                    world.playSound(null, armadillo.getBlockPos(), SoundEvents.ITEM_BRUSH_BRUSHING_GENERIC, SoundCategory.PLAYERS, 1.0f, 1.0f);
                }
                this.discard();
                return;
            }
            case "bucket_ball" -> {
                if ((target instanceof CowEntity || target instanceof MooshroomEntity || target instanceof GoatEntity)
                        && target instanceof AnimalEntity animal && !animal.isBaby()) {
                    world.playSound(null, animal.getBlockPos(), SoundEvents.ENTITY_COW_MILK, SoundCategory.NEUTRAL, 1.0f, 1.0f);
                    world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("milk_bucket_ball"))));
                } else {
                    world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
                }
                this.discard();
                return;
            }
            case "milk_bucket_ball" -> {
                if (target instanceof LivingEntity living) {
                    living.clearStatusEffects();
                }
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_COW_MILK, SoundCategory.NEUTRAL, 1.0f, 1.0f);
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
                this.discard();
                return;
            }
            case "water_bucket_ball" -> {
                placeBucketFluid(world, target.getBlockPos(), Blocks.WATER, SoundEvents.ITEM_BUCKET_EMPTY);
                this.discard();
                return;
            }
            case "lava_bucket_ball" -> {
                placeBucketFluid(world, target.getBlockPos(), Blocks.LAVA, SoundEvents.ITEM_BUCKET_EMPTY_LAVA);
                this.discard();
                return;
            }
            case "powder_snow_bucket_ball" -> {
                placeBucketFluid(world, target.getBlockPos(), Blocks.POWDER_SNOW, SoundEvents.ITEM_BUCKET_EMPTY_POWDER_SNOW);
                this.discard();
                return;
            }
            case "sulfur_cube_bucket_ball" -> {
                SlimeEntity slime = EntityType.SLIME.create(world, SpawnReason.TRIGGERED);
                if (slime != null) {
                    slime.refreshPositionAfterTeleport(this.getPos());
                    world.spawnEntity(slime);
                }
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
                this.discard();
                return;
            }
            case "iron_golem_ball" -> {
                placeIronGolemBlocks(world, target.getBlockPos());
                this.discard();
                return;
            }
            case "snow_golem_ball" -> {
                placeSnowGolemBlocks(world, target.getBlockPos());
                this.discard();
                return;
            }
            case "copper_golem_ball" -> {
                placeCopperGolemBlocks(world, target.getBlockPos());
                this.discard();
                return;
            }
        }

        // Standard damage balls
        BallDefinition def = ModItems.BALL_DEFS.get(id);
        if (def != null && def.maxDamage() > 0) {
            float dmg = def.minDamage() == def.maxDamage()
                    ? def.minDamage()
                    : def.minDamage() + world.random.nextFloat() * (def.maxDamage() - def.minDamage());
            target.damage(world, dmgSrc, dmg);
        } else if (def != null && def.knockback() && target instanceof LivingEntity living) {
            Vec3d push = this.getVelocity().normalize().multiply(0.4);
            living.addVelocity(push.x, 0.2, push.z);
        }
        if (id.equals("magma_cream_sub_ball")) {
            target.setOnFireFor(4);
        }
        playHitSoundAndParticles(world, id);
        this.discard();
    }

    @Override
    protected void onBlockHit(BlockHitResult result) {
        if (!(this.getWorld() instanceof ServerWorld world)) return;
        String id = getBallId();
        BlockPos hitPos = result.getBlockPos();
        BlockPos placePos = hitPos.offset(result.getSide());

        switch (id) {
            case "heavy_ball", "netherite_ball" -> {
                stuckInGround = true;
                this.setVelocity(Vec3d.ZERO);
                if (id.equals("netherite_ball") && world.random.nextFloat() < 0.01f) {
                    this.discard();
                }
                return;
            }
            case "tnt_ball" -> {
                world.createExplosion(this, this.getX(), this.getY(), this.getZ(), 4.0f, false, World.ExplosionSourceType.TNT);
                this.discard();
                return;
            }
            case "ender_crystal_ball" -> {
                world.createExplosion(this, this.getX(), this.getY(), this.getZ(), 6.0f, false, World.ExplosionSourceType.TNT);
                this.discard();
                return;
            }
            case "fire_ball" -> {
                world.createExplosion(this, this.getX(), this.getY(), this.getZ(), 1.0f, true, World.ExplosionSourceType.MOB);
                this.discard();
                return;
            }
            case "small_fire_ball" -> {
                if (world.getBlockState(placePos).isAir()) {
                    world.setBlockState(placePos, Blocks.FIRE.getDefaultState());
                }
                this.discard();
                return;
            }
            case "dragon_fireball" -> {
                spawnDragonCloud(world);
                this.discard();
                return;
            }
            case "wind_charge_ball" -> {
                triggerWindBurst(world);
                this.discard();
                return;
            }
            case "wither_ball" -> {
                world.createExplosion(this, this.getX(), this.getY(), this.getZ(), 1.0f, false, World.ExplosionSourceType.MOB);
                this.discard();
                return;
            }
            case "wither_spawn_ball" -> {
                WitherEntity wither = EntityType.WITHER.create(world, SpawnReason.TRIGGERED);
                if (wither != null) {
                    wither.refreshPositionAfterTeleport(placePos.toCenterPos());
                    world.spawnEntity(wither);
                }
                this.discard();
                return;
            }
            case "torch_ball" -> {
                Direction side = result.getSide();
                if (side == Direction.UP && world.getBlockState(placePos).isReplaceable()) {
                    world.setBlockState(placePos, Blocks.TORCH.getDefaultState());
                } else if (side != Direction.DOWN && world.getBlockState(placePos).isReplaceable()) {
                    world.setBlockState(placePos, Blocks.WALL_TORCH.getDefaultState().with(WallTorchBlock.FACING, side));
                }
                this.discard();
                return;
            }
            case "spider_web_ball" -> {
                if (world.getBlockState(placePos).isReplaceable()) {
                    world.setBlockState(placePos, Blocks.COBWEB.getDefaultState());
                }
                this.discard();
                return;
            }
            case "big_spider_web_ball" -> {
                place3x3(world, placePos, result.getSide(), Blocks.COBWEB, false);
                this.discard();
                return;
            }
            case "big_powder_snowball" -> {
                place3x3(world, placePos, result.getSide(), Blocks.POWDER_SNOW, false);
                this.discard();
                return;
            }
            case "ice_ball" -> { fillBlocks(world, hitPos, 0, Blocks.ICE, Blocks.COBBLESTONE); this.discard(); return; }
            case "packed_ice_ball" -> { fillBlocks(world, hitPos, 0, Blocks.PACKED_ICE, Blocks.STONE); this.discard(); return; }
            case "blue_ice_ball" -> { fillBlocks(world, hitPos, 0, Blocks.BLUE_ICE, Blocks.BASALT); this.discard(); return; }
            case "frosted_ice_ball" -> { fillBlocks(world, placePos, 1, Blocks.FROSTED_ICE, Blocks.COBBLESTONE); this.discard(); return; }
            case "big_ice_ball" -> { fillBlocks(world, hitPos, 1, Blocks.ICE, Blocks.COBBLESTONE); this.discard(); return; }
            case "big_packed_ice_ball" -> { fillBlocks(world, hitPos, 1, Blocks.PACKED_ICE, Blocks.STONE); this.discard(); return; }
            case "big_blue_ice_ball" -> { fillBlocks(world, hitPos, 1, Blocks.BLUE_ICE, Blocks.BASALT); this.discard(); return; }
            case "ender_ball_teleport" -> {
                if (this.getOwner() instanceof ServerPlayerEntity sp) {
                    sp.teleport(world, placePos.getX() + 0.5, placePos.getY(), placePos.getZ() + 0.5, java.util.Set.of(), sp.getYaw(), sp.getPitch(), false);
                    world.playSound(null, placePos, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                }
                this.discard();
                return;
            }
            case "ender_ball_gathered" -> {
                world.spawnEntity(new EnderGravityEntity(world, placePos.getX() + 0.5, placePos.getY() + 1.0, placePos.getZ() + 0.5));
                this.discard();
                return;
            }
            case "beacon_ball" -> {
                world.spawnEntity(new BeaconZoneEntity(world, placePos.getX() + 0.5, placePos.getY() + 1.0, placePos.getZ() + 0.5));
                this.discard();
                return;
            }
            case "totem_of_undying_ball", "golden_apple_ball", "enchanted_golden_apple_ball" -> {
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY() + 0.5, this.getZ(), new ItemStack(ModItems.get(id))));
                this.discard();
                return;
            }
            case "xp_ball_full" -> {
                int count = world.random.nextInt(5);
                for (int i = 0; i < count; i++) {
                    world.spawnEntity(new ExperienceOrbEntity(world, this.getX(), this.getY() + 0.2, this.getZ(), 3));
                }
                world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.NEUTRAL, 1.0f, 0.8f);
                this.discard();
                return;
            }
            case "noteblock_ball" -> {
                playBlockNoteSound(world, hitPos);
                world.spawnParticles(ParticleTypes.NOTE, this.getX(), this.getY() + 0.5, this.getZ(), 5, 0.2, 0.2, 0.2, 0.1);
                this.discard();
                return;
            }
            case "brush_ball" -> {
                if (world.getBlockEntity(hitPos) instanceof BrushableBlockEntity brushable && this.getOwner() instanceof PlayerEntity p) {
                    brushable.brush(world.getTime(), world, p, result.getSide(), new ItemStack(Items.BRUSH));
                }
                this.discard();
                return;
            }
            case "bucket_ball" -> {
                BlockState state = world.getBlockState(hitPos);
                if (state.isOf(Blocks.WATER_CAULDRON) && state.get(LeveledCauldronBlock.LEVEL) == 3) {
                    world.setBlockState(hitPos, Blocks.CAULDRON.getDefaultState());
                    world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("water_bucket_ball"))));
                } else if (state.isOf(Blocks.POWDER_SNOW_CAULDRON) && state.get(LeveledCauldronBlock.LEVEL) == 3) {
                    world.setBlockState(hitPos, Blocks.CAULDRON.getDefaultState());
                    world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("powder_snow_bucket_ball"))));
                } else if (state.isOf(Blocks.LAVA_CAULDRON)) {
                    world.setBlockState(hitPos, Blocks.CAULDRON.getDefaultState());
                    world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("lava_bucket_ball"))));
                } else {
                    world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
                }
                this.discard();
                return;
            }
            case "milk_bucket_ball" -> {
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
                this.discard();
                return;
            }
            case "water_bucket_ball" -> {
                BlockState state = world.getBlockState(hitPos);
                if (state.isOf(Blocks.CAULDRON)) {
                    world.setBlockState(hitPos, Blocks.WATER_CAULDRON.getDefaultState().with(LeveledCauldronBlock.LEVEL, 3));
                    world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
                } else {
                    placeBucketFluid(world, placePos, Blocks.WATER, SoundEvents.ITEM_BUCKET_EMPTY);
                }
                this.discard();
                return;
            }
            case "lava_bucket_ball" -> {
                BlockState state = world.getBlockState(hitPos);
                if (state.isOf(Blocks.CAULDRON)) {
                    world.setBlockState(hitPos, Blocks.LAVA_CAULDRON.getDefaultState());
                    world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
                } else {
                    placeBucketFluid(world, placePos, Blocks.LAVA, SoundEvents.ITEM_BUCKET_EMPTY_LAVA);
                }
                this.discard();
                return;
            }
            case "powder_snow_bucket_ball" -> {
                BlockState state = world.getBlockState(hitPos);
                if (state.isOf(Blocks.CAULDRON)) {
                    world.setBlockState(hitPos, Blocks.POWDER_SNOW_CAULDRON.getDefaultState().with(LeveledCauldronBlock.LEVEL, 3));
                    world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
                } else {
                    placeBucketFluid(world, placePos, Blocks.POWDER_SNOW, SoundEvents.ITEM_BUCKET_EMPTY_POWDER_SNOW);
                }
                this.discard();
                return;
            }
            case "sulfur_cube_bucket_ball" -> {
                SlimeEntity slime = EntityType.SLIME.create(world, SpawnReason.TRIGGERED);
                if (slime != null) {
                    slime.refreshPositionAfterTeleport(placePos.toCenterPos());
                    world.spawnEntity(slime);
                }
                world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
                this.discard();
                return;
            }
            case "iron_golem_ball" -> { placeIronGolemBlocks(world, placePos); this.discard(); return; }
            case "snow_golem_ball" -> { placeSnowGolemBlocks(world, placePos); this.discard(); return; }
            case "copper_golem_ball" -> { placeCopperGolemBlocks(world, placePos); this.discard(); return; }
        }

        playHitSoundAndParticles(world, id);
        this.discard();
    }

    private void spawnDragonCloud(ServerWorld world) {
        AreaEffectCloudEntity cloud = new AreaEffectCloudEntity(world, this.getX(), this.getY(), this.getZ());
        cloud.setOwner(this.getOwner() instanceof LivingEntity l ? l : null);
        cloud.setParticleType(ParticleTypes.DRAGON_BREATH);
        cloud.setRadius(4.0f);
        cloud.setDuration(75);
        cloud.setRadiusOnUse(0.0f);
        cloud.setWaitTime(0);
        cloud.addEffect(new StatusEffectInstance(StatusEffects.INSTANT_DAMAGE, 1, 1));
        world.spawnEntity(cloud);
        world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.HOSTILE, 1.0f, 1.0f);
    }

    private void triggerWindBurst(ServerWorld world) {
        world.createExplosion(
                this, null, null, this.getX(), this.getY(), this.getZ(),
                1.2f, false, World.ExplosionSourceType.TRIGGER,
                ParticleTypes.GUST_EMITTER_SMALL, ParticleTypes.GUST_EMITTER_LARGE,
                SoundEvents.ENTITY_WIND_CHARGE_WIND_BURST
        );
    }

    private void placeBucketFluid(ServerWorld world, BlockPos pos, Block fluidBlock, SoundEvent sound) {
        if (fluidBlock == Blocks.WATER && world.getDimension().ultrawarm()) {
            world.spawnParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.02);
            world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 1.0f, 1.0f);
        } else if (world.getBlockState(pos).isReplaceable()) {
            world.setBlockState(pos, fluidBlock.getDefaultState());
            world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0f, 1.0f);
        }
        world.spawnEntity(new ItemEntity(world, this.getX(), this.getY(), this.getZ(), new ItemStack(ModItems.get("bucket_ball"))));
    }

    private void fillBlocks(ServerWorld world, BlockPos center, int radius, Block iceBlock, Block lavaReplacement) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = 0; dy <= (radius > 0 ? 0 : 0); dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos p = center.add(dx, dy, dz);
                    BlockState s = world.getBlockState(p);
                    if (s.isOf(Blocks.WATER)) {
                        world.setBlockState(p, iceBlock.getDefaultState());
                    } else if (s.isOf(Blocks.LAVA)) {
                        world.setBlockState(p, lavaReplacement.getDefaultState());
                    }
                }
            }
        }
    }

    private void place3x3(ServerWorld world, BlockPos center, Direction face, Block block, boolean force) {
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                BlockPos p = switch (face.getAxis()) {
                    case Y -> center.add(a, 0, b);
                    case Z -> center.add(a, b, 0);
                    case X -> center.add(0, a, b);
                };
                if (force || world.getBlockState(p).isReplaceable()) {
                    world.setBlockState(p, block.getDefaultState());
                }
            }
        }
    }

    private void placeIronGolemBlocks(ServerWorld world, BlockPos base) {
        world.setBlockState(base.up(1), Blocks.IRON_BLOCK.getDefaultState());
        world.setBlockState(base.up(2), Blocks.IRON_BLOCK.getDefaultState());
        world.setBlockState(base.up(2).west(), Blocks.IRON_BLOCK.getDefaultState());
        world.setBlockState(base.up(2).east(), Blocks.IRON_BLOCK.getDefaultState());
        world.setBlockState(base.up(3), Blocks.JACK_O_LANTERN.getDefaultState());
    }

    private void placeSnowGolemBlocks(ServerWorld world, BlockPos base) {
        world.setBlockState(base.up(1), Blocks.SNOW_BLOCK.getDefaultState());
        world.setBlockState(base.up(2), Blocks.SNOW_BLOCK.getDefaultState());
        world.setBlockState(base.up(3), Blocks.JACK_O_LANTERN.getDefaultState());
    }

    private void placeCopperGolemBlocks(ServerWorld world, BlockPos base) {
        world.setBlockState(base.up(1), Blocks.COPPER_BLOCK.getDefaultState());
        world.setBlockState(base.up(2), Blocks.JACK_O_LANTERN.getDefaultState());
    }

    private void randomChorusTeleport(ServerWorld world, LivingEntity target) {
        double ox = target.getX();
        double oy = target.getY();
        double oz = target.getZ();
        for (int i = 0; i < 16; i++) {
            double tx = ox + (world.random.nextDouble() - 0.5) * 16.0;
            double ty = Math.clamp(oy + (world.random.nextInt(16) - 8), world.getBottomY() + 1, world.getTopYInclusive() - 2);
            double tz = oz + (world.random.nextDouble() - 0.5) * 16.0;
            if (target.teleport(tx, ty, tz, true)) {
                world.playSound(null, tx, ty, tz, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                break;
            }
        }
    }

    private void playMobNoteSound(ServerWorld world, Entity target) {
        float pitch = 0.5f + world.random.nextFloat();
        SoundEvent s = SoundEvents.BLOCK_NOTE_BLOCK_HARP.value();
        if (target instanceof CreeperEntity) s = SoundEvents.ENTITY_CREEPER_PRIMED;
        else if (target instanceof ZombieEntity) s = SoundEvents.ENTITY_ZOMBIE_AMBIENT;
        else if (target instanceof SkeletonEntity) s = SoundEvents.ENTITY_SKELETON_AMBIENT;
        else if (target instanceof SpiderEntity) s = SoundEvents.ENTITY_SPIDER_AMBIENT;
        else if (target instanceof BlazeEntity) s = SoundEvents.ENTITY_BLAZE_AMBIENT;
        else if (target instanceof GhastEntity) s = SoundEvents.ENTITY_GHAST_AMBIENT;
        else if (target instanceof EndermanEntity) s = SoundEvents.ENTITY_ENDERMAN_AMBIENT;
        else if (target instanceof WardenEntity) s = SoundEvents.ENTITY_WARDEN_AGITATED;
        else if (target instanceof CatEntity) s = SoundEvents.ENTITY_CAT_AMBIENT;
        else if (target instanceof WolfEntity) s = SoundEvents.ENTITY_WOLF_AMBIENT;
        else if (target instanceof SheepEntity) s = SoundEvents.ENTITY_SHEEP_AMBIENT;
        else if (target instanceof CowEntity) s = SoundEvents.ENTITY_COW_AMBIENT;
        world.playSound(null, this.getX(), this.getY(), this.getZ(), s, SoundCategory.NEUTRAL, 1.0f, pitch);
    }

    private void playBlockNoteSound(ServerWorld world, BlockPos pos) {
        float pitch = 0.5f + world.random.nextFloat();
        BlockState state = world.getBlockState(pos);
        SoundEvent s = SoundEvents.BLOCK_NOTE_BLOCK_HARP.value();
        if (state.isIn(BlockTags.PLANKS) || state.isIn(BlockTags.LOGS)) s = SoundEvents.BLOCK_NOTE_BLOCK_BASS.value();
        else if (state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND) || state.isOf(Blocks.GRAVEL)) s = SoundEvents.BLOCK_NOTE_BLOCK_SNARE.value();
        else if (state.isOf(Blocks.GLASS)) s = SoundEvents.BLOCK_NOTE_BLOCK_HAT.value();
        else if (state.isOf(Blocks.GOLD_BLOCK)) s = SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
        else if (state.isOf(Blocks.IRON_BLOCK)) s = SoundEvents.BLOCK_NOTE_BLOCK_IRON_XYLOPHONE.value();
        else if (state.isOf(Blocks.CLAY) || state.isOf(Blocks.HONEYCOMB_BLOCK)) s = SoundEvents.BLOCK_NOTE_BLOCK_FLUTE.value();
        else if (state.isOf(Blocks.PACKED_ICE)) s = SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value();
        else if (state.isOf(Blocks.BONE_BLOCK)) s = SoundEvents.BLOCK_NOTE_BLOCK_XYLOPHONE.value();
        else if (state.isOf(Blocks.SOUL_SAND)) s = SoundEvents.BLOCK_NOTE_BLOCK_COW_BELL.value();
        else if (state.isOf(Blocks.PUMPKIN)) s = SoundEvents.BLOCK_NOTE_BLOCK_DIDGERIDOO.value();
        else if (state.isOf(Blocks.EMERALD_BLOCK)) s = SoundEvents.BLOCK_NOTE_BLOCK_BIT.value();
        else if (state.isOf(Blocks.HAY_BLOCK)) s = SoundEvents.BLOCK_NOTE_BLOCK_BANJO.value();
        else if (state.isOf(Blocks.GLOWSTONE)) s = SoundEvents.BLOCK_NOTE_BLOCK_PLING.value();
        else if (state.isIn(BlockTags.WOOL)) s = SoundEvents.BLOCK_NOTE_BLOCK_GUITAR.value();
        else if (state.isIn(BlockTags.BASE_STONE_OVERWORLD)) s = SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value();
        world.playSound(null, this.getX(), this.getY(), this.getZ(), s, SoundCategory.BLOCKS, 1.0f, pitch);
    }

    private void playHitSoundAndParticles(ServerWorld world, String id) {
        if (id.endsWith("_planks_ball")) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_WOOD_BREAK, SoundCategory.NEUTRAL, 1.0f, 0.8f);
        } else if (id.contains("glass")) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.NEUTRAL, 1.0f, 0.8f);
        } else if (id.contains("sand") && !id.contains("sandstone")) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_SAND_BREAK, SoundCategory.NEUTRAL, 1.0f, 0.8f);
        } else if (id.equals("dirt_ball")) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_GRAVEL_BREAK, SoundCategory.NEUTRAL, 1.0f, 0.8f);
        } else if (id.equals("iron_ball")) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.NEUTRAL, 0.5f, 1.2f);
        } else if (id.equals("slime_ball") || id.equals("magma_cream_sub_ball")) {
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ENTITY_SLIME_SQUISH, SoundCategory.NEUTRAL, 1.0f, 0.5f);
        } else {
            world.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BLOCK_STONE_BREAK, SoundCategory.NEUTRAL, 1.0f, 0.8f);
        }
        world.spawnParticles(ParticleTypes.ITEM_SNOWBALL, this.getX(), this.getY(), this.getZ(), 8, 0.15, 0.15, 0.15, 0.05);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putString("BallId", getBallId());
        nbt.putInt("FlightTicks", flightTicks);
        nbt.putBoolean("StuckInGround", stuckInGround);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("BallId")) this.dataTracker.set(BALL_ID, nbt.getString("BallId"));
        this.flightTicks = nbt.getInt("FlightTicks");
        this.stuckInGround = nbt.getBoolean("StuckInGround");
    }
}
