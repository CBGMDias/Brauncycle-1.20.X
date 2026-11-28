package br.com.cbgmdias.brauncycle.screen;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import br.com.cbgmdias.brauncycle.item.WasteCategory;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.List;

public class RecyclingStationScreen extends AbstractContainerScreen<RecyclingStationMenu> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(BrauncycleMod.MOD_ID, "textures/gui/recycling_station_gui.png");

    // Coordenadas alinhadas com tools/textures/gerar_texturas_estacao.py.
    private static final int ARROW_X = 95;
    private static final int ARROW_Y = 35;
    private static final int ARROW_HEIGHT = 17;
    private static final int LEGEND_X = 8;
    private static final int LEGEND_Y = 24;
    private static final int LEGEND_STEP = 11;
    private static final int LEGEND_TEXT_X = 20;
    private static final int LABEL_Y = 21;

    private static final int LABEL_COLOR = 0x404040;
    private static final int TITLE_COLOR = 0xFFFFFF;
    private static final int PROGRESS_COLOR = 0x2E7D32;
    private static final int HIGHLIGHT_COLOR = 0xFF2E7D32;

    /** Ordem das cores da coleta seletiva desenhadas na legenda: papel, plastico, metal, vidro. */
    private static final WasteCategory[] CATEGORIES = WasteCategory.values();

    public RecyclingStationScreen(RecyclingStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
        this.titleLabelY = 6;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, TEXTURE);
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        guiGraphics.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight);

        if (menu.isCrafting()) {
            guiGraphics.blit(TEXTURE, x + ARROW_X, y + ARROW_Y, 176, 0, menu.getScaledProgress(), ARROW_HEIGHT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(font, title, titleLabelX, titleLabelY, TITLE_COLOR, true);
        guiGraphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL_COLOR, false);

        drawCentered(guiGraphics, Component.translatable("gui.brauncycle.recycling_station.input"),
                menu.getInputSlot().x + 8, LABEL_Y, LABEL_COLOR);
        drawCentered(guiGraphics, Component.translatable("gui.brauncycle.recycling_station.output"),
                menu.getOutputSlot().x + 8, LABEL_Y, LABEL_COLOR);

        if (menu.isCrafting()) {
            drawCentered(guiGraphics, Component.translatable("gui.brauncycle.recycling_station.progress",
                    menu.getProgressPercent()), ARROW_X + 12, ARROW_Y + ARROW_HEIGHT + 3, PROGRESS_COLOR);
        }

        WasteCategory active = WasteCategory.of(menu.getInputSlot().getItem());
        for (int i = 0; i < CATEGORIES.length; i++) {
            int rowY = LEGEND_Y + i * LEGEND_STEP;
            Component label = Component.translatable(CATEGORIES[i].langKey());
            if (CATEGORIES[i] == active) {
                int right = LEGEND_TEXT_X + font.width(label) + 2;
                outline(guiGraphics, LEGEND_X - 2, rowY - 2, right, rowY + 11, HIGHLIGHT_COLOR);
            }
            guiGraphics.drawString(font, label, LEGEND_TEXT_X, rowY + 1, LABEL_COLOR, false);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        Slot slot = this.hoveredSlot;
        if (menu.getCarried().isEmpty() && slot != null && !slot.hasItem()) {
            if (slot == menu.getInputSlot()) {
                guiGraphics.renderComponentTooltip(font, List.of(
                        Component.translatable("gui.brauncycle.recycling_station.input.hint"),
                        Component.translatable("gui.brauncycle.recycling_station.input.accepts")
                                .withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
                return;
            }
            if (slot == menu.getOutputSlot()) {
                guiGraphics.renderComponentTooltip(font, List.of(
                        Component.translatable("gui.brauncycle.recycling_station.output.hint")), mouseX, mouseY);
                return;
            }
        }

        int legendRow = hoveredLegendRow(mouseX - leftPos, mouseY - topPos);
        if (legendRow >= 0 && menu.getCarried().isEmpty()) {
            String key = CATEGORIES[legendRow].langKey();
            guiGraphics.renderComponentTooltip(font, List.of(
                    Component.translatable(key + ".bin").withStyle(CATEGORIES[legendRow].color()),
                    Component.translatable(key + ".tooltip").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            return;
        }

        super.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, delta);
        renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private int hoveredLegendRow(int relX, int relY) {
        for (int i = 0; i < CATEGORIES.length; i++) {
            int rowY = LEGEND_Y + i * LEGEND_STEP;
            Component label = Component.translatable(CATEGORIES[i].langKey());
            if (relX >= LEGEND_X && relX < LEGEND_TEXT_X + font.width(label) && relY >= rowY && relY < rowY + 9) {
                return i;
            }
        }
        return -1;
    }

    private void drawCentered(GuiGraphics guiGraphics, Component text, int centerX, int y, int color) {
        guiGraphics.drawString(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    private static void outline(GuiGraphics guiGraphics, int x1, int y1, int x2, int y2, int color) {
        guiGraphics.fill(x1, y1, x2, y1 + 1, color);
        guiGraphics.fill(x1, y2 - 1, x2, y2, color);
        guiGraphics.fill(x1, y1, x1 + 1, y2, color);
        guiGraphics.fill(x2 - 1, y1, x2, y2, color);
    }
}
