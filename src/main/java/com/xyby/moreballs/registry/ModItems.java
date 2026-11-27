package com.xyby.moreballs.registry;

import com.xyby.moreballs.MoreThrowingBallsMod;
import com.xyby.moreballs.item.*;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

import java.util.*;

public class ModItems {
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static final Map<String, BallDefinition> BALL_DEFS = new LinkedHashMap<>();
    public static final List<Item> CATALOG_ORDERED_ITEMS = new ArrayList<>();

    private static final List<String> CATALOG_ORDER = List.of(
            "diamond_ball", "diorite_ball", "granite_ball", "andesite_ball",
            "golden_apple_ball", "enchanted_golden_apple_ball", "noteblock_ball",
            "glass_ball", "torch_ball", "ender_crystal_ball", "copper_ball",
            "beacon_ball", "magma_cream_ball", "obsidian_ball", "oak_planks_ball",
            "cobblestone_ball", "stone_ball", "heavy_ball", "netherite_ball",
            "iron_ball", "shield_ball", "xp_ball_empty", "xp_ball_full",
            "sand_ball", "red_sand_ball", "brick_ball", "brick_block_ball",
            "gold_ball", "wither_ball", "dirt_ball", "cobbled_deepslate_ball",
            "deepslate_ball", "chorus_fruit_ball", "cactus_ball", "bucket_ball",
            "milk_bucket_ball", "water_bucket_ball", "lava_bucket_ball",
            "powder_snow_bucket_ball", "sulfur_cube_bucket_ball", "spider_web_ball",
            "big_spider_web_ball", "ender_ball_teleport", "ender_ball_gathered",
            "shulker_ball", "raw_gold_ball", "raw_iron_ball", "raw_copper_ball",
            "wind_charge_ball", "tnt_ball", "flint_ball", "sandstone_ball",
            "red_sandstone_ball", "big_powder_snowball", "totem_of_undying_ball",
            "slime_ball", "ice_ball", "packed_ice_ball", "blue_ice_ball",
            "frosted_ice_ball", "dragon_fireball", "sulfur_ball", "emerald_ball",
            "small_fire_ball", "fire_ball", "honey_ball", "wither_spawn_ball",
            "iron_golem_ball", "snow_golem_ball", "copper_golem_ball", "bedrock_ball"
    );

    public static Item get(String name) {
        return ITEMS.get(name);
    }

    public static void register() {
        // Basic & Ore & Stone balls
        regBall(BallDefinition.simple("dirt_ball", 0, 0), 64);
        regBall(BallDefinition.simple("stone_ball", 1, 2), 64);
        regBall(BallDefinition.simple("cobblestone_ball", 1, 1), 64);
        regBall(BallDefinition.simple("andesite_ball", 1, 1), 64);
        regBall(BallDefinition.simple("diorite_ball", 1, 1), 64);
        regBall(BallDefinition.simple("granite_ball", 1, 1), 64);
        regBall(BallDefinition.simple("deepslate_ball", 1, 2), 64);
        regBall(BallDefinition.simple("cobbled_deepslate_ball", 1, 1), 64);
        regBall(BallDefinition.simple("sandstone_ball", 1, 1), 64);
        regBall(BallDefinition.simple("red_sandstone_ball", 1, 1), 64);
        regBall(BallDefinition.simple("flint_ball", 1, 2), 64);
        regBall(BallDefinition.simple("brick_ball", 1, 2), 64);
        regBall(BallDefinition.simple("brick_block_ball", 5, 7), 64);
        regBall(BallDefinition.simple("glass_ball", 0, 1).withNoKnockback(), 64);
        regBall(BallDefinition.simple("sand_ball", 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("red_sand_ball", 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("raw_copper_ball", 1, 2), 64);
        regBall(BallDefinition.simple("raw_iron_ball", 5, 6), 64);
        regBall(BallDefinition.simple("raw_gold_ball", 4, 5), 64);
        regBall(BallDefinition.simple("copper_ball", 1.55f, 0.025f, 2, 3).withLore(), 64);
        regBall(BallDefinition.simple("iron_ball", 1.55f, 0.025f, 11, 12), 64);
        regBall(BallDefinition.simple("gold_ball", 1.55f, 0.025f, 8, 9).withPiercing().withLore(), 64);
        regBall(BallDefinition.simple("diamond_ball", 1.6f, 0.02f, 21, 21), 64);
        regBall(BallDefinition.simple("emerald_ball", 1.6f, 0.02f, 21, 21), 64);
        regBall(BallDefinition.simple("netherite_ball", 1.65f, 0.015f, 22, 22), 64);
        regBall(BallDefinition.simple("bedrock_ball", 1.5f, 0.03f, 20, 20), 64);
        regBall(BallDefinition.simple("obsidian_ball", 3, 4).withLore(), 64);
        regBall(BallDefinition.simple("heavy_ball", 1.85f, 0.05f, 5, 5).withLore(), 1);

        // Planks balls (0~1 damage)
        for (String plank : List.of(
                "oak_planks_ball", "spruce_planks_ball", "birch_planks_ball", "jungle_planks_ball",
                "acacia_planks_ball", "dark_oak_planks_ball", "mangrove_planks_ball", "cherry_planks_ball",
                "bamboo_planks_ball", "crimson_planks_ball", "warped_planks_ball", "pale_oak_planks_ball",
                "poplar_planks_ball"
        )) {
            regBall(BallDefinition.simple(plank, 0, 1), 64);
        }

        // Special combat & explosive balls
        regBall(BallDefinition.simple("tnt_ball", 0, 0).withLore(), 64);
        regBall(BallDefinition.simple("ender_crystal_ball", 0, 0).withGlint().withLore(), 64);
        regBall(BallDefinition.simple("fire_ball", 1.6f, 0.0f, 6, 6).withZeroGravity().withNoKnockback(), 64);
        regBall(BallDefinition.simple("small_fire_ball", 1.3f, 0.0f, 5, 5).withZeroGravity(), 64);
        regBall(BallDefinition.simple("dragon_fireball", 1.3f, 0.01f, 0, 0), 64);
        regBall(BallDefinition.simple("wind_charge_ball", 1.6f, 0.0f, 2, 2).withZeroGravity().withCooldown(5), 64);
        regBall(BallDefinition.simple("wither_ball", 0.6f, 0.0f, 0, 0).withZeroGravity().withGlint().withCooldown(800), 1);
        regBall(BallDefinition.simple("wither_spawn_ball", 0, 0).withLore(), 64);

        // Ice & Snow & Web balls
        regBall(BallDefinition.simple("ice_ball", 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("packed_ice_ball", 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("blue_ice_ball", 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("frosted_ice_ball", 0, 0).withNoKnockback().withCooldown(160), 64);
        regBall(BallDefinition.simple("big_ice_ball", 1.55f, 0.025f, 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("big_packed_ice_ball", 1.55f, 0.025f, 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("big_blue_ice_ball", 1.55f, 0.025f, 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("big_powder_snowball", 1.55f, 0.025f, 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("spider_web_ball", 0, 0).withNoKnockback(), 64);
        regBall(BallDefinition.simple("big_spider_web_ball", 0, 0).withNoKnockback(), 64);

        // Utility, Golem, Slime, Magma, Sulfur, Bucket, Support balls
        regBall(BallDefinition.simple("cactus_ball", 1, 1).withNoKnockback().withLore(), 64);
        regBall(BallDefinition.simple("torch_ball", 0, 0).withNoKnockback().withLore(), 64);
        regBall(BallDefinition.simple("honey_ball", 0, 0).withNoKnockback().withLore(), 64);
        regBall(BallDefinition.simple("chorus_fruit_ball", 0, 0).withNoKnockback().withLore(), 64);
        regBall(BallDefinition.simple("noteblock_ball", 0, 0).withNoKnockback().withLore(), 64);
        regBall(BallDefinition.simple("slime_ball", 2, 3).withNoKnockback(), 64);
        regBall(BallDefinition.simple("magma_cream_ball", 3, 4).withNoKnockback().withCooldown(2), 64);
        regBall(BallDefinition.simple("sulfur_ball", 2, 2), 64);
        regBall(BallDefinition.simple("shulker_ball", 0, 0).withLore(), 64);
        regBall(BallDefinition.simple("iron_golem_ball", 0, 0).withLore(), 64);
        regBall(BallDefinition.simple("snow_golem_ball", 0, 0).withLore(), 64);
        regBall(BallDefinition.simple("copper_golem_ball", 0, 0).withLore(), 64);
        regBall(BallDefinition.simple("ender_ball_teleport", 1.65f, 0.015f, 0, 0).withGlint().withCooldown(1040).withLore(), 1);
        regBall(BallDefinition.simple("ender_ball_gathered", 1.65f, 0.015f, 0, 0).withGlint().withCooldown(1040).withLore(), 1);
        regBall(BallDefinition.simple("beacon_ball", 0, 0).withGlint().withCooldown(2000).withLore(), 1);
        regBall(BallDefinition.simple("totem_of_undying_ball", 0, 0).withLore(), 1);
        regBall(BallDefinition.simple("golden_apple_ball", 0, 0).withLore(), 64);
        regBall(BallDefinition.simple("enchanted_golden_apple_ball", 0, 0).withGlint().withLore(), 64);
        regBall(BallDefinition.simple("bucket_ball", 0, 0).withLore(), 16);
        regBall(BallDefinition.simple("water_bucket_ball", 0, 0).withLore(), 1);
        regBall(BallDefinition.simple("lava_bucket_ball", 0, 0).withLore(), 1);
        regBall(BallDefinition.simple("milk_bucket_ball", 0, 0).withLore(), 1);
        regBall(BallDefinition.simple("powder_snow_bucket_ball", 0, 0).withLore(), 1);
        regBall(BallDefinition.simple("sulfur_cube_bucket_ball", 0, 0).withLore(), 1);

        // Special Item Classes
        regCustom("shield_ball", key -> new ShieldBallItem(new Item.Settings().registryKey(key).maxDamage(336)));
        regCustom("brush_ball", key -> new BrushBallItem(new Item.Settings().registryKey(key).maxDamage(64)));
        regCustom("xp_ball_empty", key -> new XpEmptyBallItem(new Item.Settings().registryKey(key).maxCount(64)));
        regCustom("xp_ball_full", key -> new XpFullBallItem(new Item.Settings().registryKey(key).maxCount(1)));
        regCustom("xy_head", key -> new BlockItem(ModBlocks.XY_HEAD, new Item.Settings().registryKey(key).maxCount(64)));

        // Build creative tab order: catalog items first, then remaining items
        Set<String> added = new HashSet<>();
        for (String id : CATALOG_ORDER) {
            Item item = ITEMS.get(id);
            if (item != null) {
                CATALOG_ORDERED_ITEMS.add(item);
                added.add(id);
            }
        }
        for (Map.Entry<String, Item> entry : ITEMS.entrySet()) {
            if (!added.contains(entry.getKey())) {
                CATALOG_ORDERED_ITEMS.add(entry.getValue());
            }
        }
    }

    private static void regBall(BallDefinition def, int maxCount) {
        BALL_DEFS.put(def.id(), def);
        Identifier id = Identifier.of(MoreThrowingBallsMod.MOD_ID, def.id());
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id);
        Item item = Registry.register(Registries.ITEM, key, new BallItem(def, new Item.Settings().registryKey(key).maxCount(maxCount)));
        ITEMS.put(def.id(), item);
    }

    private static void regCustom(String name, java.util.function.Function<RegistryKey<Item>, Item> factory) {
        Identifier id = Identifier.of(MoreThrowingBallsMod.MOD_ID, name);
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id);
        Item item = Registry.register(Registries.ITEM, key, factory.apply(key));
        ITEMS.put(name, item);
    }
}
