package dev.boxadactle.rerollplus.gui;

import dev.boxadactle.rerollplus.RerollPlus;
import dev.boxadactle.rerollplus.macro.MacroState;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.TradeCost;
import net.minecraft.world.level.storage.loot.providers.number.ints.ConstantValue;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

public class TradeSelectionScreen extends Screen {
    private final Screen parent;
    private final MacroState state;
    private final NoviceTrades catalog;
    private TradeChoice trade;
    private TradeChoice.Outcome outcome;
    private int price;
    private boolean editing;
    private String query = "";
    private Component heading;
    private Component subtitle;
    private ChoiceList list;
    private Button confirm;
    private PriceSlider slider;

    public TradeSelectionScreen(Screen parent) {
        super(Component.translatable("rerollplus.trade.title"));
        this.parent = parent;
        state = RerollPlus.MACRO_STATE;
        catalog = NoviceTrades.load(minecraft, state);
        restoreSelection();
    }

    private void restoreSelection() {
        if (state.item == null || state.suggestedCost == null) return;
        for (var choice : catalog.choices) {
            if (!choice.cost().item().equals(state.suggestedCost.item())
                    || !choice.cost().components().equals(state.suggestedCost.components())
                    || !choice.additional().equals(state.additional)) continue;
            for (var roll : choice.outcomes()) {
                if (roll.result().equals(state.item)) {
                    trade = choice;
                    outcome = roll;
                    price = state.suggestedCost.count().value() instanceof ConstantValue saved
                            ? Math.clamp(saved.value(), roll.minPrice(), roll.maxPrice()) : roll.maxPrice();
                    return;
                }
            }
        }
    }

    @Override
    protected void init() {
        int w = Math.min(width - 24, 310);
        int x = (width - w) / 2;
        boolean search = editing && trade.outcomes().size() > 1;
        int top = search ? 60 : 36;
        int footer = editing ? 54 : 32;
        heading = editing ? trade.preview().result().create().getHoverName() : title;
        subtitle = Component.translatable("rerollplus.trade.novice", state.profession.name());
        if (catalog.needsVillager) subtitle = Component.translatable("rerollplus.trade.needs_villager");
        else if (catalog.incomplete) subtitle = Component.translatable("rerollplus.trade.incomplete");
        list = addRenderableWidget(new ChoiceList(top, Math.max(22, height - top - footer)));
        if (search) {
            Component hint = Component.translatable("rerollplus.trade.search");
            var box = addRenderableWidget(new EditBox(font, x, 36, w, 20, hint));
            box.setMaxLength(120);
            box.setHint(hint);
            box.setValue(query);
            box.setResponder(text -> {
                query = text;
                populate();
            });
        }

        if (editing) slider = addRenderableWidget(new PriceSlider(x, height - 50, w));
        int half = (w - 4) / 2;
        addRenderableWidget(Button.builder(editing ? CommonComponents.GUI_BACK : CommonComponents.GUI_CANCEL, b -> {
            if (editing) {
                editing = false;
                query = "";
                rebuildWidgets();
            } else onClose();
        }).bounds(x, height - 26, half, 20).build());
        confirm = addRenderableWidget(Button.builder(Component.translatable(editing ? "rerollplus.trade.save" : "rerollplus.trade.configure"), b -> {
            if (editing) {
                state.item = outcome.result();
                state.suggestedCost = trade.withPrice(price);
                state.additional = trade.additional();
                state.tradeVillagerTypes = trade.villagerTypes();
                minecraft.gui.setScreen(new MacroScreen(minecraft.level));
            } else {
                editing = true;
                rebuildWidgets();
            }
        }).bounds(x + half + 4, height - 26, half, 20).build());
        populate();
    }

    private void populate() {
        list.reset();
        if (editing) {
            String[] terms = query.strip().toLowerCase(Locale.ROOT).split("\\s+");
            for (var roll : trade.outcomes()) {
                String name = roll.name().getString().toLowerCase(Locale.ROOT);
                boolean matches = true;
                for (String term : terms) matches &= name.contains(term);
                if (matches) list.append(new Row(trade, roll), roll == outcome);
            }
        } else {
            for (var choice : catalog.choices) list.append(new Row(choice, choice.preview()), choice == trade);
        }
        confirm.active = list.getSelected() != null;
        if (editing) slider.refresh();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.centeredText(font, heading, width / 2, 6, -1);
        graphics.centeredText(font, subtitle, width / 2, 21, 0xffbbbbbb);
        if (list.children().isEmpty()) {
            graphics.centeredText(font, Component.translatable(editing ? "rerollplus.trade.no_results" : "rerollplus.trade.empty"),
                    width / 2, list.getY() + list.getHeight() / 2 - 4, -1);
        }
    }

    private static ItemStack costStack(TradeCost cost, int count) {
        return new ItemStack(cost.item(), count, cost.components().asPatch());
    }

    private static Component payment(TradeChoice choice, String count) {
        var label = Component.translatable("rerollplus.trade.pay", count, costStack(choice.cost(), 1).getHoverName());
        choice.additional().ifPresent(extra -> label.append(Component.translatable("rerollplus.trade.extra",
                TradeChoice.fixedCount(extra), costStack(extra, 1).getHoverName())));
        return label;
    }

    private class PriceSlider extends AbstractSliderButton {
        PriceSlider(int x, int y, int width) {
            super(x, y, width, 20, CommonComponents.EMPTY, 0);
        }

        void refresh() {
            active = list.getSelected() != null && outcome.minPrice() < outcome.maxPrice();
            int span = outcome.maxPrice() - outcome.minPrice();
            value = span == 0 ? 0 : (double) (price - outcome.minPrice()) / span;
            updateMessage();
        }

        @Override
        protected void applyValue() {
            price = outcome.minPrice() + (int) Math.round(value * (outcome.maxPrice() - outcome.minPrice()));
        }

        @Override
        protected void updateMessage() {
            subtitle = payment(trade, Integer.toString(price));
            setMessage(Component.translatable(outcome.minPrice() == outcome.maxPrice() ? "rerollplus.trade.fixed" : "rerollplus.trade.maximum",
                    price, costStack(trade.cost(), 1).getHoverName()));
        }
    }

    private class ChoiceList extends ObjectSelectionList<Row> {
        ChoiceList(int y, int height) {
            super(TradeSelectionScreen.this.minecraft, TradeSelectionScreen.this.width, height, y, editing ? 24 : 32);
        }

        @Override
        public int getRowWidth() {
            return Math.min(getWidth() - 28, 330);
        }

        void reset() {
            setFocused(null);
            clearEntries();
            setScrollAmount(0);
        }

        void append(Row row, boolean selected) {
            addEntry(row);
            if (selected) setSelected(row);
        }

        @Override
        public void setSelected(@Nullable Row row) {
            super.setSelected(row);
            confirm.active = row != null;
            if (row != null && (row.choice != trade || editing && row.roll != outcome)) {
                trade = row.choice;
                outcome = row.roll;
                price = editing ? Math.clamp(price, outcome.minPrice(), outcome.maxPrice()) : outcome.maxPrice();
            }
            if (editing) slider.refresh();
        }
    }

    private class Row extends ObjectSelectionList.Entry<Row> {
        final TradeChoice choice;
        final TradeChoice.Outcome roll;
        final ItemStack result;
        final ItemStack first;
        final ItemStack second;
        final Component pay;
        final Component receive;

        Row(TradeChoice choice, TradeChoice.Outcome roll) {
            this.choice = choice;
            this.roll = roll;
            result = roll.result().create();
            if (editing) {
                first = second = ItemStack.EMPTY;
                pay = CommonComponents.EMPTY;
                receive = roll.name();
            } else {
                first = costStack(choice.cost(), roll.minPrice());
                second = choice.additional().map(extra -> costStack(extra, TradeChoice.fixedCount(extra))).orElse(ItemStack.EMPTY);
                String count = roll.minPrice() == roll.maxPrice() ? Integer.toString(roll.minPrice()) : roll.minPrice() + "–" + roll.maxPrice();
                pay = payment(choice, count);
                receive = Component.translatable("rerollplus.trade.receive", result.getCount(), result.getHoverName());
            }
        }

        @Override
        public Component getNarration() {
            return editing ? roll.name() : pay.copy().append(". ").append(receive);
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
            int x = getContentX() + 2;
            int y = getContentYMiddle() - 8;
            if (!editing) {
                drawStack(graphics, first, x, y);
                if (!second.isEmpty()) drawStack(graphics, second, x + 20, y);
                graphics.text(font, "→", x + 41, y + 4, -1);
                x += 54;
            }
            drawStack(graphics, result, x, y);
            x += 22;
            int available = getContentRight() - x - 3;
            if (editing) {
                line(graphics, roll.name(), x, y + 4, available, -1);
            } else {
                line(graphics, receive, x, y - 2, available, -1);
                line(graphics, pay, x, y + 9, available, 0xffbbbbbb);
            }
            if (hovered && (font.width(receive) > available || font.width(pay) > available)) {
                graphics.setTooltipForNextFrame(font.split(getNarration(), Math.min(width - 20, 260)), graphics.mouseX(), graphics.mouseY());
            }
        }

        private void drawStack(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
            graphics.fakeItem(stack, x, y);
            graphics.itemDecorations(font, stack, x, y);
        }

        private void line(GuiGraphicsExtractor graphics, Component text, int x, int y, int width, int color) {
            String label = text.getString();
            if (font.width(label) > width) label = font.plainSubstrByWidth(label, width - font.width("…")) + "…";
            graphics.text(font, label, x, y, color);
        }
    }
}
