package dev.adaptiveevolution.client;

import dev.adaptiveevolution.EvolutionDefaults;
import dev.adaptiveevolution.EvolutionState;
import dev.adaptiveevolution.EvolutionState.Feature;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class EvolutionConfigScreen extends Screen {
    private static final String KEY = "adaptive_evolution.config.";
    private static final int MOSS = 0xFFB9DE83;
    private static final int GOLD = 0xFFE7C783;
    private static final int INK = 0xFFF1EAD9;
    private static final int MUTED = 0xFFB3B6A6;
    private final Screen parent;
    private final Map<Feature, Boolean> values = new EnumMap<>(Feature.class);
    private boolean loaded;
    private boolean waiting;
    private Component error;
    private IntegratedServer world;
    private int left;
    private int top;
    private int panelWidth;
    private int headerHeight;
    private int rowHeight;
    private int footer;

    public EvolutionConfigScreen(Screen parent) {
        super(Component.translatable("adaptive_evolution.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (!loaded && !waiting) {
            world = minecraft.getSingleplayerServer();
            if (world != null) {
                waiting = true;
                var client = minecraft;
                world.submit(() -> {
                    var snapshot = new EnumMap<Feature, Boolean>(Feature.class);
                    EvolutionState state = EvolutionState.get(world);
                    for (Feature feature : Feature.values()) snapshot.put(feature, state.enabled(feature));
                    return snapshot;
                }).whenComplete((snapshot, failure) -> client.execute(() -> {
                    waiting = false;
                    loaded = true;
                    if (failure == null) values.putAll(snapshot);
                    else error = Component.translatable("adaptive_evolution.config.load_error");
                    if (client.screen == this) rebuildWidgets();
                }));
            } else {
                for (Feature feature : Feature.values()) values.put(feature, EvolutionDefaults.enabled(feature));
                loaded = true;
            }
        }
        panelWidth = Math.min(344, width - 16);
        rowHeight = Math.max(21, Math.min(32, (height - 76) / Feature.values().length));
        headerHeight = height >= 210 ? 44 : 32;
        int panelHeight = headerHeight + rowHeight * Feature.values().length + 35;
        left = (width - panelWidth) / 2;
        top = Math.max(2, (height - panelHeight) / 2);
        footer = top + panelHeight - 29;
        int y = top + headerHeight;
        if (loaded && !values.isEmpty()) {
            for (Feature feature : Feature.values()) {
                addRenderableWidget(new FeatureRow(feature, y));
                y += rowHeight;
            }
        }
        int actionWidth = Math.min(108, (panelWidth - 26) / 2);
        addRenderableWidget(new ActionButton(left + panelWidth - actionWidth * 2 - 16, actionWidth,
                Component.translatable("gui.cancel"), false, button -> onClose()));
        var save = addRenderableWidget(new ActionButton(left + panelWidth - actionWidth - 10, actionWidth,
                Component.translatable(KEY + "save"), true, button -> save()));
        save.active = loaded && !values.isEmpty();
    }

    private Component label(Feature feature) {
        return Component.translatable(values.get(feature) ? "options.on.composed" : "options.off.composed",
                Component.translatable("adaptive_evolution.config." + feature.key()));
    }

    private void save() {
        if (world != null) {
            Map<Feature, Boolean> snapshot = Map.copyOf(values);
            world.execute(() -> {
                EvolutionState state = EvolutionState.get(world);
                snapshot.forEach(state::setEnabled);
            });
        } else {
            try {
                EvolutionDefaults.save(values);
            } catch (IOException exception) {
                error = Component.translatable("adaptive_evolution.config.save_error");
                return;
            }
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int x, int y, float delta) {
        super.render(graphics, x, y, delta);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int x, int y, float delta) {
        super.renderBackground(graphics, x, y, delta);
        int right = left + panelWidth;
        graphics.fill(left + 3, top + 4, right + 3, footer + 31, 0x99000000);
        graphics.fill(left, top, right, footer + 29, 0xFF535A49);
        graphics.fill(left + 1, top + 1, right - 1, footer + 28, 0xFF20271F);
        graphics.fill(left + 1, top + 1, right - 1, top + headerHeight - 3, 0xFF303A29);
        graphics.fill(left + 1, top + 1, right - 1, top + 3, MOSS);
        graphics.renderItem(new ItemStack(Items.SPYGLASS), left + 10, top + (headerHeight - 16) / 2 - 1);
        int titleY = top + (headerHeight >= 44 ? 12 : 6);
        graphics.drawString(font, title, left + 33, titleY, INK);
        Component status = error != null ? error : Component.translatable(waiting ? KEY + "loading"
                : world != null ? KEY + "world" : KEY + "defaults");
        graphics.drawString(font, font.plainSubstrByWidth(status.getString(), panelWidth - 43), left + 33, titleY + 12,
                error != null ? 0xFFFFA39C : GOLD);
        graphics.fill(left + 9, footer - 5, right - 9, footer - 4, 0xFF495343);
    }

    private final class FeatureRow extends Button {
        private final Feature feature;
        private final Component description;
        private final ItemStack icon;

        FeatureRow(Feature feature, int y) {
            super(left + 9, y, panelWidth - 18, rowHeight - 3, label(feature), button -> {
                values.computeIfPresent(feature, (key, value) -> !value);
                button.setMessage(label(feature));
            }, DEFAULT_NARRATION);
            this.feature = feature;
            description = Component.translatable(KEY + feature.key() + ".description");
            setTooltip(Tooltip.create(description));
            icon = new ItemStack(switch (feature) {
                case MINING -> Items.IRON_PICKAXE;
                case SIEGES -> Items.CROSSBOW;
                case SETTLEMENTS -> Items.OAK_PLANKS;
                case LOOTING -> Items.CHEST;
                case ADAPTATION -> Items.ENDER_EYE;
            });
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
            int x = getX();
            int y = getY();
            int right = x + getWidth();
            int bottom = y + getHeight();
            boolean highlighted = isHoveredOrFocused();
            boolean enabled = values.get(feature);
            g.fill(x, y, right, bottom, highlighted ? 0xFF84986C : 0xFF414B3B);
            g.fill(x + 1, y + 1, right - 1, bottom - 1, highlighted ? 0xFF394534 : 0xFF2C3529);
            g.fill(x + 1, y + 1, x + 3, bottom - 1, enabled ? MOSS : 0xFF687266);
            g.renderItem(icon, x + 7, y + (getHeight() - 16) / 2);
            boolean expanded = getHeight() >= 25;
            int textWidth = Math.max(1, getWidth() - 93);
            Component name = Component.translatable(KEY + feature.key());
            g.drawString(font, font.plainSubstrByWidth(name.getString(), textWidth), x + 30,
                    expanded ? y + 4 : y + (getHeight() - 8) / 2, INK);
            if (expanded) {
                g.drawString(font, font.plainSubstrByWidth(description.getString(), textWidth), x + 30, y + 15, MUTED);
            }
            int cy = y + getHeight() / 2;
            g.fill(right - 59, cy - 7, right - 6, cy + 7, enabled ? 0xFF485F3A : 0xFF3A4039);
            Component state = Component.translatable(enabled ? "options.on" : "options.off");
            g.drawCenteredString(font, state, right - 37, cy - 4, enabled ? MOSS : MUTED);
            g.fill(right - 15, cy - 3, right - 9, cy + 3, enabled ? MOSS : 0xFF858D80);
        }
    }

    private final class ActionButton extends Button {
        private final boolean primary;

        ActionButton(int x, int width, Component title, boolean primary, OnPress action) {
            super(x, footer, width, 20, title, action, DEFAULT_NARRATION);
            this.primary = primary;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float delta) {
            int x = getX();
            int y = getY();
            boolean highlighted = isHoveredOrFocused();
            int right = x + getWidth();
            int bottom = y + getHeight();
            int border = active && highlighted ? GOLD : primary ? 0xFF899F68 : 0xFF66765C;
            int fill = !active ? 0xFF323B30 : primary ? (highlighted ? 0xFF4F6941 : 0xFF3C5333) : 0xFF354230;
            g.fill(x, y, right, bottom, border);
            g.fill(x + 1, y + 1, right - 1, bottom - 1, fill);
            int color = !active ? MUTED : primary ? 0xFFE4F2D0 : INK;
            String text = font.plainSubstrByWidth(getMessage().getString(), Math.max(0, getWidth() - (primary ? 21 : 8)));
            int textX = x + (getWidth() - font.width(text) - (primary ? 13 : 0)) / 2;
            if (primary) {
                int checkY = y + 6;
                int checkColor = !active ? MUTED : highlighted ? GOLD : MOSS;
                g.fill(textX, checkY + 3, textX + 2, checkY + 5, checkColor);
                g.fill(textX + 2, checkY + 5, textX + 4, checkY + 7, checkColor);
                g.fill(textX + 4, checkY + 3, textX + 6, checkY + 5, checkColor);
                g.fill(textX + 6, checkY + 1, textX + 8, checkY + 3, checkColor);
                textX += 13;
            }
            g.drawString(font, text, textX, y + 6, color, false);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
