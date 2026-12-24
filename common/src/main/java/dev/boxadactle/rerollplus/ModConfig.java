package dev.boxadactle.rerollplus;

import dev.boxadactle.boxlib.config.BConfig;
import dev.boxadactle.boxlib.config.BConfigFile;
import dev.boxadactle.boxlib.gui.auto.Gui;
import dev.boxadactle.boxlib.gui.auto.Slider;
import dev.boxadactle.boxlib.gui.auto.Tooltip;

@BConfigFile(RerollPlus.MOD_ID)
@Gui("rerollplus.config")
public class ModConfig implements BConfig {
    @Slider(min = 10, max = 60, decimalPlaces = 0)
    @Tooltip("boxlib.autoconfig.awaitInterval.tooltip")
    public short awaitInterval = 15;

    @Slider(min = 1, max = 10, decimalPlaces = 0)
    @Tooltip("boxlib.autoconfig.pickupWait.tooltip")
    public short pickupWait = 2;

}
