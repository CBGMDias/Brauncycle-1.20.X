package br.com.cbgmdias.brauncycle.client;

import br.com.cbgmdias.brauncycle.network.SyncEcoDataPacket;
import br.com.cbgmdias.brauncycle.rpg.EcoCapability;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;

/** Recebe a sincronizacao do servidor e guarda o "+N Eco-XP" que o HUD mostra por alguns segundos. */
public final class ClientEcoData {
    private static final long GAIN_VISIBLE_MS = 1800L;

    private static int pendingGain;
    private static long gainShownAt;

    private ClientEcoData() {
    }

    public static void apply(SyncEcoDataPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        // A capability do jogador local recebe os mesmos dados do servidor; assim o codigo comum
        // (por exemplo a velocidade de quebra do talento Maos rapidas) funciona igual no cliente.
        EcoCapability.get(minecraft.player).ifPresent(data ->
                data.set(packet.level(), packet.xp(), packet.talentPoints(), packet.talentMask()));

        if (packet.gained() > 0) {
            long now = Util.getMillis();
            // Ganhos em sequencia se somam no mesmo aviso.
            pendingGain = now - gainShownAt < GAIN_VISIBLE_MS ? pendingGain + packet.gained() : packet.gained();
            gainShownAt = now;
        }
    }

    /** Quanto mostrar no aviso de ganho e com que opacidade (0 a 1). */
    public static int gainAmount() {
        return pendingGain;
    }

    public static float gainAlpha() {
        long age = Util.getMillis() - gainShownAt;
        if (pendingGain <= 0 || age > GAIN_VISIBLE_MS) return 0.0F;
        return age < GAIN_VISIBLE_MS - 500L ? 1.0F : (GAIN_VISIBLE_MS - age) / 500.0F;
    }
}
