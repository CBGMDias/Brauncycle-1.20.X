package br.com.cbgmdias.brauncycle.rpg;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import br.com.cbgmdias.brauncycle.network.ModNetwork;
import br.com.cbgmdias.brauncycle.network.SyncEcoDataPacket;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Liga o {@link EcoData} a cada jogador, salva junto com ele e sincroniza com o cliente. */
@Mod.EventBusSubscriber(modid = BrauncycleMod.MOD_ID)
public final class EcoCapability {
    public static final Capability<EcoData> ECO = CapabilityManager.get(new CapabilityToken<>() {
    });
    private static final ResourceLocation ID = new ResourceLocation(BrauncycleMod.MOD_ID, "eco_data");

    private EcoCapability() {
    }

    public static Optional<EcoData> get(Player player) {
        return player.getCapability(ECO).resolve();
    }

    public static boolean has(@Nullable Player player, Talent talent) {
        return player != null && get(player).map(data -> data.has(talent)).orElse(false);
    }

    /** Envia o estado atual ao cliente. {@code gained} alimenta o "+N Eco-XP" do HUD. */
    public static void sync(ServerPlayer player, int gained) {
        get(player).ifPresent(data -> ModNetwork.sendTo(player, SyncEcoDataPacket.of(data, gained)));
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(ID, new Provider());
        }
    }

    /** A progressao sobrevive a morte e a volta do End. */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        get(event.getOriginal()).ifPresent(old -> get(event.getEntity()).ifPresent(now -> now.copyFrom(old)));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player, 0);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player, 0);
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player, 0);
    }

    @Mod.EventBusSubscriber(modid = BrauncycleMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        public static void register(RegisterCapabilitiesEvent event) {
            event.register(EcoData.class);
        }
    }

    private static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final EcoData data = new EcoData();
        private final LazyOptional<EcoData> optional = LazyOptional.of(() -> data);

        @Override
        public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
            return ECO.orEmpty(cap, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            data.load(tag);
        }
    }
}
