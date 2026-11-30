package br.com.cbgmdias.brauncycle.client;

import br.com.cbgmdias.brauncycle.network.ModNetwork;
import br.com.cbgmdias.brauncycle.network.UnlockTalentPacket;
import br.com.cbgmdias.brauncycle.rpg.EcoCapability;
import br.com.cbgmdias.brauncycle.rpg.EcoData;
import br.com.cbgmdias.brauncycle.rpg.Talent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Arvore de talentos do Guardiao Ambiental (tecla K). */
public class TalentScreen extends Screen {
    private static final int PANEL_W = 300;
    private static final int PANEL_H = 262;
    private static final int HEADER_H = 20;
    private static final int COLUMN_W = 96;
    private static final int NODE = 24;
    private static final int ROW_H = 36;
    private static final int TREE_TOP = 78;

    private static final int PANEL_BG = 0xF01A211B;
    private static final int PANEL_BORDER = 0xFF3B4A3C;
    private static final int HEADER = 0xFF2E7D32;
    private static final int GREEN = 0xFF5EBD63;
    private static final int GOLD = 0xFFE2B33C;
    private static final int TEXT = 0xFFE4EEE2;
    private static final int MUTED = 0xFF9AAE9B;

    private int left;
    private int top;

    public TalentScreen() {
        super(Component.translatable("screen.brauncycle.talents"));
    }

    @Override
    protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Nullable
    private EcoData data() {
        return minecraft == null || minecraft.player == null ? null : EcoCapability.get(minecraft.player).orElse(null);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        EcoData data = data();
        if (data == null) return;

        // Painel e cabecalho
        g.fill(left - 1, top - 1, left + PANEL_W + 1, top + PANEL_H + 1, PANEL_BORDER);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, PANEL_BG);
        g.fill(left, top, left + PANEL_W, top + HEADER_H, HEADER);
        g.drawCenteredString(font, title, left + PANEL_W / 2, top + 6, 0xFFFFFFFF);

        // Nivel, barra de Eco-XP e pontos
        int infoY = top + HEADER_H + 8;
        g.drawString(font, Component.translatable("screen.brauncycle.talents.level", data.level()), left + 10, infoY, GREEN, false);
        Component points = Component.translatable("screen.brauncycle.talents.points", data.talentPoints());
        g.drawString(font, points, left + PANEL_W - 10 - font.width(points), infoY,
                data.talentPoints() > 0 ? GOLD : MUTED, false);
        int barX = left + 10;
        int barY = infoY + 13;
        int barW = PANEL_W - 20;
        float progress = data.isMaxLevel() ? 1.0F : data.xp() / (float) Math.max(1, data.xpToNext());
        g.fill(barX, barY, barX + barW, barY + 6, 0xFF0E120E);
        g.fill(barX, barY, barX + Mth.floor(barW * progress), barY + 6, HEADER);
        g.fill(barX, barY, barX + Mth.floor(barW * progress), barY + 2, GREEN);
        Component xpText = data.isMaxLevel() ? Component.translatable("hud.brauncycle.max")
                : Component.translatable("screen.brauncycle.talents.xp", data.xp(), data.xpToNext());
        g.drawCenteredString(font, xpText, left + PANEL_W / 2, barY + 9, MUTED);

        // Colunas
        Talent hovered = null;
        Talent.Branch[] branches = Talent.Branch.values();
        for (int b = 0; b < branches.length; b++) {
            Talent.Branch branch = branches[b];
            int colX = columnX(b);
            int centerX = colX + COLUMN_W / 2;
            Component name = Component.translatable(branch.key());
            int titleW = font.width(name) + 12;
            g.renderItem(new ItemStack(branch.icon()), centerX - titleW / 2 - 6, top + TREE_TOP - 22);
            g.drawString(font, name, centerX - titleW / 2 + 12, top + TREE_TOP - 18, branch.argb(), true);

            for (int tier = 0; tier < 5; tier++) {
                Talent talent = Talent.byTier(branch, tier);
                int nx = centerX - NODE / 2;
                int ny = nodeY(tier);

                // Ligacao com o proximo talento
                if (tier < 4) {
                    boolean done = data.has(talent) && data.has(Talent.byTier(branch, tier + 1));
                    g.fill(centerX - 1, ny + NODE, centerX + 1, ny + ROW_H, done ? GREEN : 0xFF3A3A3A);
                }
                drawNode(g, data, talent, nx, ny, partialTick);

                // Nome embaixo do no, em escala menor
                g.pose().pushPose();
                g.pose().translate(centerX, ny + NODE + 2, 0);
                g.pose().scale(0.75F, 0.75F, 1.0F);
                Component label = Component.translatable(talent.key());
                int color = data.has(talent) ? TEXT : (talent.implemented() ? MUTED : 0xFF6A6A6A);
                g.drawString(font, label, -font.width(label) / 2, 0, color, false);
                g.pose().popPose();

                if (mouseX >= nx && mouseX < nx + NODE && mouseY >= ny && mouseY < ny + NODE) hovered = talent;
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
        if (hovered != null) g.renderComponentTooltip(font, tooltip(data, hovered), mouseX, mouseY);
    }

    private void drawNode(GuiGraphics g, EcoData data, Talent talent, int x, int y, float partialTick) {
        EcoData.UnlockResult state = data.checkUnlock(talent);
        int border;
        int fill;
        if (data.has(talent)) {
            border = GREEN;
            fill = 0xFF24402A;
        } else if (state == EcoData.UnlockResult.OK) {
            float pulse = 0.55F + 0.45F * Mth.sin((minecraft.player.tickCount + partialTick) * 0.2F);
            border = ((int) (255 * pulse) << 24) | (GOLD & 0x00FFFFFF);
            fill = 0xFF3A3320;
        } else {
            border = 0xFF4A4A4A;
            fill = 0xFF242424;
        }
        g.fill(x - 1, y - 1, x + NODE + 1, y + NODE + 1, border);
        g.fill(x, y, x + NODE, y + NODE, fill);
        g.renderItem(new ItemStack(talent.icon()), x + 4, y + 4);
        if (!data.has(talent) && state != EcoData.UnlockResult.OK) {
            // Escurece o icone de talentos bloqueados ou ainda nao implementados.
            g.fill(x, y, x + NODE, y + NODE, talent.implemented() ? 0x88000000 : 0xC0000000);
        }
    }

    private List<Component> tooltip(EcoData data, Talent talent) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(talent.key()).withStyle(talent.branch().color(), ChatFormatting.BOLD));
        lines.add(Component.translatable(talent.key() + ".desc").withStyle(ChatFormatting.GRAY));
        if (!talent.implemented()) {
            lines.add(Component.translatable("talent.brauncycle.result.not_implemented").withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }
        lines.add(Component.translatable("screen.brauncycle.talents.requires_level", talent.minLevel())
                .withStyle(data.level() >= talent.minLevel() ? ChatFormatting.GREEN : ChatFormatting.RED));
        if (talent.requires() != null) {
            lines.add(Component.translatable("screen.brauncycle.talents.requires_talent",
                            Component.translatable(talent.requires().key()))
                    .withStyle(data.has(talent.requires()) ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
        EcoData.UnlockResult state = data.checkUnlock(talent);
        if (state == EcoData.UnlockResult.OK) {
            lines.add(Component.translatable("screen.brauncycle.talents.click").withStyle(ChatFormatting.YELLOW));
        } else if (state == EcoData.UnlockResult.ALREADY_UNLOCKED) {
            lines.add(Component.translatable(state.key()).withStyle(ChatFormatting.GREEN));
        } else if (state == EcoData.UnlockResult.NO_POINTS) {
            lines.add(Component.translatable(state.key()).withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        EcoData data = data();
        if (button == 0 && data != null) {
            Talent.Branch[] branches = Talent.Branch.values();
            for (int b = 0; b < branches.length; b++) {
                for (int tier = 0; tier < 5; tier++) {
                    int nx = columnX(b) + COLUMN_W / 2 - NODE / 2;
                    int ny = nodeY(tier);
                    if (mouseX >= nx && mouseX < nx + NODE && mouseY >= ny && mouseY < ny + NODE) {
                        Talent talent = Talent.byTier(branches[b], tier);
                        if (data.checkUnlock(talent) == EcoData.UnlockResult.OK) {
                            ModNetwork.sendToServer(new UnlockTalentPacket(talent.ordinal()));
                        } else {
                            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_NO, 1.0F, 0.6F));
                        }
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModKeyBindings.OPEN_TALENTS.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private int columnX(int branch) {
        return left + (PANEL_W - 3 * COLUMN_W) / 2 + branch * COLUMN_W;
    }

    private int nodeY(int tier) {
        return top + TREE_TOP + tier * ROW_H;
    }
}
