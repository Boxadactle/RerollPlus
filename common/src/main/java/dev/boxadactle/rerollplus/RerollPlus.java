package dev.boxadactle.rerollplus;

import com.mojang.brigadier.context.CommandContext;
import dev.boxadactle.boxlib.command.BCommandManager;
import dev.boxadactle.boxlib.command.BCommandSourceStack;
import dev.boxadactle.boxlib.command.api.BCommand;
import dev.boxadactle.boxlib.config.BConfigClass;
import dev.boxadactle.boxlib.config.BConfigHandler;
import dev.boxadactle.boxlib.rendering.RenderQueue;
import dev.boxadactle.boxlib.scheduling.Scheduling;
import dev.boxadactle.boxlib.util.ClientUtils;
import dev.boxadactle.boxlib.util.ModLogger;
import dev.boxadactle.rerollplus.gui.MacroScreen;
import dev.boxadactle.rerollplus.macro.MacroState;
import dev.boxadactle.rerollplus.rendering.VillagerHighlighter;
import dev.boxadactle.rerollplus.rendering.WorkbenchHighlighter;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

public final class RerollPlus {
    public static final String MOD_ID = "rerollplus";

    public static ModLogger LOGGER = new ModLogger(MOD_ID);

    public static MacroState MACRO_STATE = null;

    public static BConfigClass<ModConfig> CONFIG;

    public static boolean isSelectingVillager = false;
    public static boolean isSelectingWorkbench = false;

    static {
        LOGGER.info("Initializing RerollPlus...");
        CONFIG = BConfigHandler.registerConfig(ModConfig.class);

        LOGGER.info("Registering client commands...");
        var command = BCommand.create("rerollplus", RerollPlus::openMacroScreen);
        BCommandManager.register(command);
    }

    public static void init() {
        LOGGER.info("Registering 3D renderers...");
        RenderQueue.addRenderer(new VillagerHighlighter());
        RenderQueue.addRenderer(new WorkbenchHighlighter());
    }

    static int openMacroScreen(CommandContext<BCommandSourceStack> ignored) {
        Scheduling.nextTick(() -> ClientUtils.setScreen(new MacroScreen(ignored.getSource().level())));

        return 0;
    }

    public static Set<Block> getWorkstations(VillagerProfession profession) {
        Set<Block> blocks = new HashSet<>();

        for (Holder.Reference<PoiType> poi :
                BuiltInRegistries.POINT_OF_INTEREST_TYPE.holders()) {

            if (!profession.acquirableJobSite().test(poi))
                continue;

            for (BlockState state : poi.value().matchingStates()) {
                blocks.add(state.getBlock());
            }
        }

        return blocks;
    }
}
