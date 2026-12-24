package dev.boxadactle.rerollplus.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.boxadactle.boxlib.gui.auto.AutoConfigGui;
import dev.boxadactle.boxlib.gui.config.BOptionHelper;
import dev.boxadactle.boxlib.util.ClientUtils;
import dev.boxadactle.rerollplus.RerollPlus;

public class RerollModmenu implements ModMenuApi, BOptionHelper {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return (screen) -> AutoConfigGui.start(RerollPlus.CONFIG.get(), screen).setFooterProvider((d) -> createDoneButton(b -> {
            RerollPlus.CONFIG.save();
            ClientUtils.setScreen(d);
        })).build();
    }
}
