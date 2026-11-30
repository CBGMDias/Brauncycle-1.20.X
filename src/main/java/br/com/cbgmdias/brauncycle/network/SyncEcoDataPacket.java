package br.com.cbgmdias.brauncycle.network;

import br.com.cbgmdias.brauncycle.rpg.EcoData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente: estado completo da progressao do jogador. */
public record SyncEcoDataPacket(int level, int xp, int talentPoints, int talentMask, int gained) {
    public static SyncEcoDataPacket of(EcoData data, int gained) {
        return new SyncEcoDataPacket(data.level(), data.xp(), data.talentPoints(), data.talentMask(), gained);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(level);
        buf.writeVarInt(xp);
        buf.writeVarInt(talentPoints);
        buf.writeVarInt(talentMask);
        buf.writeVarInt(gained);
    }

    public static SyncEcoDataPacket decode(FriendlyByteBuf buf) {
        return new SyncEcoDataPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                br.com.cbgmdias.brauncycle.client.ClientEcoData.apply(this));
        context.get().setPacketHandled(true);
    }
}
