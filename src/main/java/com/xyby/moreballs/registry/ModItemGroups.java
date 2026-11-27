package com.xyby.moreballs.registry;

import com.xyby.moreballs.MoreThrowingBallsMod;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class ModItemGroups {
    public static final RegistryKey<ItemGroup> BALLS_GROUP_KEY = RegistryKey.of(
            RegistryKeys.ITEM_GROUP,
            Identifier.of(MoreThrowingBallsMod.MOD_ID, "balls")
    );

    public static final ItemGroup BALLS_GROUP = FabricItemGroup.builder()
            .icon(() -> new ItemStack(ModItems.get("diamond_ball")))
            .displayName(Text.translatable("itemGroup.xyby.balls"))
            .entries((context, entries) -> {
                for (Item item : ModItems.CATALOG_ORDERED_ITEMS) {
                    entries.add(item);
                }
            })
            .build();

    public static void register() {
        Registry.register(Registries.ITEM_GROUP, BALLS_GROUP_KEY, BALLS_GROUP);
    }
}
