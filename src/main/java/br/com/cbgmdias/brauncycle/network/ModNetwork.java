package br.com.cbgmdias.brauncycle.network;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(BrauncycleMod.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private ModNetwork() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(SyncEcoDataPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncEcoDataPacket::encode)
                .decoder(SyncEcoDataPacket::decode)
                .consumerMainThread(SyncEcoDataPacket::handle)
                .add();
        CHANNEL.messageBuilder(UnlockTalentPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UnlockTalentPacket::encode)
                .decoder(UnlockTalentPacket::decode)
                .consumerMainThread(UnlockTalentPacket::handle)
                .add();
    }

    public static void sendTo(ServerPlayer player, Object message) {
        // Jogadores falsos (GameTests, mods de automacao) nao tem canal de rede de verdade.
        if (player.connection == null || player.connection.connection.channel() == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }
}
