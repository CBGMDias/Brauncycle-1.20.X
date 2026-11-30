package br.com.cbgmdias.brauncycle.rpg;

import br.com.cbgmdias.brauncycle.pollution.PollutionManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Unico ponto que concede Eco-XP: soma, comemora o level-up e sincroniza com o cliente. */
public final class EcoRewards {
    private EcoRewards() {
    }

    public static void grant(ServerPlayer player, int amount) {
        if (amount <= 0) return;
        EcoCapability.get(player).ifPresent(data -> {
            int levelsGained = data.addXp(amount);
            if (levelsGained > 0) celebrateLevelUp(player, data.level(), levelsGained);
            EcoCapability.sync(player, amount);
        });
    }

    private static void celebrateLevelUp(ServerPlayer player, int level, int levelsGained) {
        if (player.connection != null) {
            PollutionManager.sendTitle(player,
                    Component.translatable("title.brauncycle.level_up", level).withStyle(ChatFormatting.GREEN),
                    Component.translatable("title.brauncycle.level_up.subtitle", levelsGained));
        }
        // A dica da tecla vai para o chat, para nao poluir o meio da tela.
        player.sendSystemMessage(Component.literal("[BraunCycle] ").withStyle(ChatFormatting.DARK_GREEN)
                .append(Component.translatable("message.brauncycle.level_up", level, levelsGained,
                                Component.keybind(EcoProgression.TALENTS_KEY).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                        .withStyle(ChatFormatting.WHITE)));
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0F, 1.1F);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.4F);

        // Espiral verde subindo em volta do jogador.
        ServerLevel level0 = player.serverLevel();
        for (int i = 0; i < 48; i++) {
            double angle = i * 0.42D;
            double radius = 0.9D;
            level0.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    player.getX() + Math.cos(angle) * radius, player.getY() + i * 0.045D, player.getZ() + Math.sin(angle) * radius,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        level0.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.2D, player.getZ(),
                25, 0.4D, 0.6D, 0.4D, 0.25D);
    }
}
