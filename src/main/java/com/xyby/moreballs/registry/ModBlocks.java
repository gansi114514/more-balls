package com.xyby.moreballs.registry;

import com.xyby.moreballs.MoreThrowingBallsMod;
import com.xyby.moreballs.block.XyHeadBlock;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;

public class ModBlocks {
    public static Block XY_HEAD;

    public static void register() {
        Identifier id = Identifier.of(MoreThrowingBallsMod.MOD_ID, "xy_head");
        RegistryKey<Block> key = RegistryKey.of(RegistryKeys.BLOCK, id);
        XY_HEAD = Registry.register(
                Registries.BLOCK,
                key,
                new XyHeadBlock(AbstractBlock.Settings.create()
                        .registryKey(key)
                        .strength(1.0f, 5.0f)
                        .sounds(BlockSoundGroup.STONE)
                        .nonOpaque()
                        .pistonBehavior(PistonBehavior.DESTROY))
        );
    }
}
