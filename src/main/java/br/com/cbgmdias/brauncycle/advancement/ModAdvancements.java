package br.com.cbgmdias.brauncycle.advancement;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Concede as conquistas da aba BraunCycle que nao tem gatilho vanilla
 * (criterio "minecraft:impossible" em data/brauncycle/advancements/brauncycle/).
 */
public final class ModAdvancements {
    public static final String FIRST_RECYCLING = "brauncycle/primeira_reciclagem";
    public static final String ZONE_CLEANED = "brauncycle/zona_limpa";

    private ModAdvancements() {
    }

    public static void award(ServerPlayer player, String path, String criterion) {
        Advancement advancement = player.server.getAdvancements()
                .getAdvancement(new ResourceLocation(BrauncycleMod.MOD_ID, path));
        if (advancement != null) {
            player.getAdvancements().award(advancement, criterion);
        }
    }
}
