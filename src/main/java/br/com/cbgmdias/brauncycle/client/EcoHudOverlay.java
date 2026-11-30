package br.com.cbgmdias.brauncycle.client;

import br.com.cbgmdias.brauncycle.rpg.EcoCapability;
import br.com.cbgmdias.brauncycle.rpg.EcoData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Selo de nivel com barra de Eco-XP no canto superior esquerdo. */
public final class EcoHudOverlay implements IGuiOverlay {
    public static final EcoHudOverlay INSTANCE = new EcoHudOverlay();

    private static final int X = 6;
    private static final int Y = 6;
    private static final int BAR_WIDTH = 92;
    private static final int GREEN = 0xFF5EBD63;
    private static final int GREEN_DARK = 0xFF2E7D32;
    private static final int GOLD = 0xFFE2B33C;

    private EcoHudOverlay() {
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = gui.getMinecraft();
        if (minecraft.player == null || minecraft.options.hideGui || minecraft.options.renderDebug) return;
        EcoData data = EcoCapability.get(minecraft.player).orElse(null);
        if (data == null) return;
        Font font = minecraft.font;

        // Textos primeiro: a largura do painel acompanha o maior deles, para o XP nunca cobrir o nivel.
        Component level = Component.translatable("hud.brauncycle.level", data.level());
        Component xpText = data.isMaxLevel()
                ? Component.translatable("hud.brauncycle.max")
                : Component.literal(data.xp() + "/" + data.xpToNext());
        int barWidth = Math.max(BAR_WIDTH, font.width(level) + 8 + font.width(xpText));

        // Fundo
        graphics.fill(X - 2, Y - 2, X + barWidth + 2, Y + 19, 0x90000000);
        graphics.drawString(font, level, X, Y, GREEN, true);
        graphics.drawString(font, xpText, X + barWidth - font.width(xpText), Y, 0xFFD0D0D0, true);

        // Barra
        int barY = Y + 11;
        float progress = data.isMaxLevel() ? 1.0F : data.xp() / (float) Math.max(1, data.xpToNext());
        graphics.fill(X, barY, X + barWidth, barY + 5, 0xFF1B1B1B);
        int filled = Mth.floor(barWidth * Mth.clamp(progress, 0.0F, 1.0F));
        graphics.fill(X, barY, X + filled, barY + 5, GREEN_DARK);
        graphics.fill(X, barY, X + filled, barY + 2, GREEN);

        // Pontos de talento disponiveis
        int textX = X + barWidth + 8;
        if (data.talentPoints() > 0) {
            float pulse = 0.65F + 0.35F * Mth.sin((minecraft.player.tickCount + partialTick) * 0.15F);
            int alpha = (int) (255 * pulse) << 24;
            Component points = Component.translatable("hud.brauncycle.points", data.talentPoints());
            graphics.drawString(font, points, textX, Y, (GOLD & 0x00FFFFFF) | alpha, true);
        }

        // "+N Eco-XP" que some aos poucos
        float gainAlpha = ClientEcoData.gainAlpha();
        if (gainAlpha > 0.05F) {
            int alpha = (int) (255 * gainAlpha) << 24;
            Component gain = Component.translatable("hud.brauncycle.gain", ClientEcoData.gainAmount());
            int gainY = data.talentPoints() > 0 ? Y + 10 : Y + 5;
            graphics.drawString(font, gain, textX, gainY, (GREEN & 0x00FFFFFF) | alpha, true);
        }
    }
}
