package br.com.cbgmdias.brauncycle.network;

import br.com.cbgmdias.brauncycle.rpg.EcoCapability;
import br.com.cbgmdias.brauncycle.rpg.EcoData;
import br.com.cbgmdias.brauncycle.rpg.Talent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor: pedido para desbloquear um talento. O servidor valida tudo de novo. */
public record UnlockTalentPacket(int talentOrdinal) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(talentOrdinal);
    }

    public static UnlockTalentPacket decode(FriendlyByteBuf buf) {
        return new UnlockTalentPacket(buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        context.get().setPacketHandled(true);
        if (player == null || talentOrdinal < 0 || talentOrdinal >= Talent.values().length) return;
        Talent talent = Talent.values()[talentOrdinal];

        EcoCapability.get(player).ifPresent(data -> {
            EcoData.UnlockResult result = data.unlock(talent);
            if (result == EcoData.UnlockResult.OK) {
                player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.6F);
                player.displayClientMessage(Component.translatable("talent.brauncycle.unlocked",
                        Component.translatable(talent.key()).withStyle(talent.branch().color())), true);
                EcoCapability.sync(player, 0);
            } else {
                player.displayClientMessage(Component.translatable(result.key()).withStyle(ChatFormatting.RED), true);
            }
        });
    }
}
