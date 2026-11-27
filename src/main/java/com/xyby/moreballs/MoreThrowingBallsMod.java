package com.xyby.moreballs;

import com.xyby.moreballs.command.MtbCommands;
import com.xyby.moreballs.event.ModEvents;
import com.xyby.moreballs.registry.ModBlocks;
import com.xyby.moreballs.registry.ModEntities;
import com.xyby.moreballs.registry.ModItemGroups;
import com.xyby.moreballs.registry.ModItems;
import com.xyby.moreballs.registry.ModSounds;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MoreThrowingBallsMod implements ModInitializer {
    public static final String MOD_ID = "xyby";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModSounds.register();
        ModBlocks.register();
        ModItems.register();
        ModItemGroups.register();
        ModEntities.register();
        ModEvents.register();
        MtbCommands.register();
        LOGGER.info("更多投掷球 (More Throwing Balls) v0.0.3 已加载!");
    }
}
