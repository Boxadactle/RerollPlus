package dev.boxadactle.rerollplus.gui;

import dev.boxadactle.boxlib.gui.config.BOptionScreen;
import dev.boxadactle.boxlib.util.ClientUtils;
import dev.boxadactle.boxlib.util.GuiUtils;
import dev.boxadactle.boxlib.util.WorldUtils;
import dev.boxadactle.rerollplus.RerollPlus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class ProfessionSelectionScreen extends BOptionScreen {
    ProfessionsList list;
    VillagerProfession selected;
    Button selectButton;

    public ProfessionSelectionScreen(Screen parent) {
        super(parent, Component.translatable("rerollplus.gui.profession"));
        this.selected = RerollPlus.MACRO_STATE.profession;
    }

    @Override
    protected boolean shouldRenderScrollingWidget() {
        return false;
    }

    @Override
    protected void addOptions() {
        list = new ProfessionsList(Minecraft.getInstance(), this);
        layout.addToContents(list);
    }

    @Override
    protected int getRowHeight() {
        return 24;
    }

    @Override
    protected void initFooter(LinearLayout layout) {
        layout.addChild(Button.builder(GuiUtils.CANCEL, _ -> ClientUtils.setScreen(new MacroScreen(WorldUtils.getWorld()))).build());

        selectButton = layout.addChild(Button.builder(GuiUtils.DONE, _ -> {
            if (list.getSelected() != null && RerollPlus.MACRO_STATE.profession != list.getSelected().profession) {
                RerollPlus.MACRO_STATE.profession = list.getSelected().profession;
                RerollPlus.MACRO_STATE.clearTrade();
            }
            ClientUtils.setScreen(new MacroScreen(WorldUtils.getWorld()));
        }).build());
        selectButton.active = list != null && list.getSelected() != null;
    }

    private List<Holder.Reference<VillagerProfession>> getAllProfessions() {
        return BuiltInRegistries.VILLAGER_PROFESSION.keySet().stream()
                .filter(holder -> !holder.equals(VillagerProfession.NONE.identifier()))
                .filter(holder -> !holder.equals(VillagerProfession.NITWIT.identifier()))
                .map(BuiltInRegistries.VILLAGER_PROFESSION::get)
                .map(Optional::get)
                .toList();
    }

    private class ProfessionsList extends ObjectSelectionList<ProfessionsList.Entry> {

        public ProfessionsList(Minecraft minecraft, ProfessionSelectionScreen screen) {
            super(minecraft,
                    screen.width,
                    screen.layout.getContentHeight(),
                    screen.layout.getHeaderHeight(),
                    screen.getRowHeight());

            for (Holder.Reference<VillagerProfession> prof : getAllProfessions()) {
                VillagerProfession profession = prof.value();
                Entry e = new Entry(profession);
                addEntry(e);
            }
        }

        @Override
        public void setSelected(@Nullable ProfessionSelectionScreen.ProfessionsList.Entry selected) {
            super.setSelected(selected);
            if (selectButton != null) selectButton.active = selected != null;
        }

        public class Entry extends ObjectSelectionList.Entry<ProfessionsList.Entry> {
            VillagerProfession profession;

            public Entry(VillagerProfession profession) {
                this.profession = profession;
            }

            public void extractContent(final GuiGraphicsExtractor graphics, final boolean hovered) {
                this.blitSlot(graphics, this.getContentX(), this.getContentY(), RerollPlus.getWorkstations(profession).stream().findFirst().orElse(Blocks.GRASS_BLOCK));
                graphics.text(font, profession.name(), this.getContentX() + 18 + 5, this.getContentY() + 6, -1);
            }

            public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
                if (event.isLeftMouse()) {
                    this.select();
                    return true;
                } else {
                    return false;
                }
            }

            private void select() {
                ProfessionSelectionScreen.ProfessionsList.this.setSelected(this);
                ProfessionSelectionScreen.this.selected = this.profession;
            }

            private void blitSlot(final GuiGraphicsExtractor graphics, final int x, final int y, final Block item) {
                this.blitSlotBg(graphics, x + 1, y + 1);
                graphics.fakeItem(new ItemStack(item), x + 2, y + 2);
            }

            private void blitSlotBg(final GuiGraphicsExtractor graphics, final int x, final int y) {
                graphics.blitSprite(GuiPipeline.TEXTURED, Identifier.withDefaultNamespace("container/slot"), x, y, 18, 18);
            }

            @Override
            public Component getNarration() {
                return profession.name();
            }
        }

    }
}
