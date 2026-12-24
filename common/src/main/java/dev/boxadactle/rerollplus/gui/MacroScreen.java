package dev.boxadactle.rerollplus.gui;

import dev.boxadactle.boxlib.gui.config.BOptionButton;
import dev.boxadactle.boxlib.gui.config.BOptionScreen;
import dev.boxadactle.boxlib.gui.config.widget.button.BCustomButton;
import dev.boxadactle.boxlib.gui.config.widget.button.BScreenButton;
import dev.boxadactle.boxlib.gui.config.widget.label.BCenteredLabel;
import dev.boxadactle.boxlib.gui.config.widget.label.BLabel;
import dev.boxadactle.boxlib.util.ClientUtils;
import dev.boxadactle.boxlib.util.GuiUtils;
import dev.boxadactle.boxlib.util.WorldUtils;
import dev.boxadactle.rerollplus.RerollPlus;
import dev.boxadactle.rerollplus.macro.MacroState;
import dev.boxadactle.rerollplus.macro.RerollMacro;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.Level;

public class MacroScreen extends BOptionScreen {

    Button acceptButton;

    public MacroScreen(Level level) {
        super(null, Component.translatable("rerollplus.gui.macro"));
        if (RerollPlus.MACRO_STATE == null) RerollPlus.MACRO_STATE = new MacroState();
        var state = RerollPlus.MACRO_STATE;
        if (!state.tradeVillagerTypes.isEmpty() && (state.entity == null
                || !(level.getEntity(state.entity) instanceof Villager villager)
                || !villager.getVillagerData().type().is(key -> state.tradeVillagerTypes.contains(key.identifier())))) {
            state.clearTrade();
        }
    }

    @Override
    protected void initFooter(LinearLayout layout) {
        layout.addChild(Button.builder(GuiUtils.CANCEL, (_) -> {
            ClientUtils.setScreen(null);
            RerollPlus.MACRO_STATE = null;
        }).build());
        acceptButton = layout.addChild(Button.builder(Component.translatable("rerollplus.macro.start"), (_) -> RerollMacro.start()).build());
    }

    @Override
    public void tick() {
        super.tick();
        acceptButton.active = RerollPlus.MACRO_STATE.item != null && RerollPlus.MACRO_STATE.suggestedCost != null && RerollPlus.MACRO_STATE.entity != null && RerollPlus.MACRO_STATE.workbench != null;
    }

    @Override
    protected void addOptions() {
        addConfigLine(new BLabel(Component.translatable("rerollplus.villager", RerollPlus.MACRO_STATE.entity != null ? RerollPlus.MACRO_STATE.entity.toString() : "Unknown")));
        addConfigLine(new BCustomButton(Component.translatable("rerollplus.select")) {
            @Override
            protected void buttonClicked(BOptionButton<?> button) {
                ClientUtils.setScreen(null);
                RerollPlus.isSelectingVillager = true;
            }
        });

        addConfigLine(new BLabel(Component.translatable("rerollplus.workbench", RerollPlus.MACRO_STATE.workbench != null ? RerollPlus.MACRO_STATE.workbench.toString() : "Unknown")));
        addConfigLine(new BCustomButton(Component.translatable("rerollplus.select")) {
            @Override
            protected void buttonClicked(BOptionButton<?> button) {
                ClientUtils.setScreen(null);
                RerollPlus.isSelectingWorkbench = true;
            }
        });

        addConfigLine(new BLabel(Component.translatable("rerollplus.profession", RerollPlus.MACRO_STATE.profession != null ? RerollPlus.MACRO_STATE.profession.name() : "Unknown")));
        addConfigLine(new BScreenButton(Component.translatable("rerollplus.selecti"), this, ProfessionSelectionScreen::new));
        if (RerollPlus.MACRO_STATE.profession != null) {
            addConfigLine(new BCenteredLabel(Component.translatable(checkProfessionInventory() ? "rerollplus.professioncheck.true" : "rerollplus.professioncheck.false")));
            var target = RerollPlus.MACRO_STATE.item;
            addConfigLine(new BLabel(target == null ? Component.translatable("rerollplus.trade.unselected")
                    : Component.translatable("rerollplus.trade.target", target.create().getHoverName())));
            addConfigLine(new BCustomButton(Component.translatable("rerollplus.trade.title")) {
                @Override
                protected void buttonClicked(BOptionButton<?> button) {
                    ClientUtils.setScreen(new TradeSelectionScreen(MacroScreen.this));
                }
            });
        }
    }

    private boolean checkProfessionInventory() {
        return RerollPlus.getWorkstations(RerollPlus.MACRO_STATE.profession).stream()
                .anyMatch(block -> WorldUtils.getPlayer().getInventory().contains(stack -> stack.is(block.asItem())));
    }
}
