package br.com.cbgmdias.brauncycle.command;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import br.com.cbgmdias.brauncycle.pollution.PollutionManager;
import br.com.cbgmdias.brauncycle.pollution.PollutionZone;
import br.com.cbgmdias.brauncycle.pollution.PollutionZoneSavedData;
import br.com.cbgmdias.brauncycle.rpg.EcoCapability;
import br.com.cbgmdias.brauncycle.rpg.EcoData;
import br.com.cbgmdias.brauncycle.rpg.EcoRewards;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BrauncycleMod.MOD_ID)
public final class ModCommands {
    private ModCommands() {
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("brauncycle")
                .then(Commands.literal("eco")
                        .executes(context -> showEco(context.getSource()))
                        .then(Commands.literal("give").requires(source -> source.hasPermission(2))
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 1_000_000))
                                        .executes(context -> giveEco(context.getSource(),
                                                IntegerArgumentType.getInteger(context, "amount")))))
                        .then(Commands.literal("reset").requires(source -> source.hasPermission(2))
                                .executes(context -> resetEco(context.getSource()))))
                .then(Commands.literal("pollution")
                        .then(Commands.literal("locate")
                                .executes(context -> locateNearestZone(context.getSource()))
                                // Atalho de teste: so com cheats (nivel 2). No sobrevivencia as 3 ultimas pilhas brilham.
                                .then(Commands.literal("trash")
                                        .requires(source -> source.hasPermission(2))
                                        .executes(context -> locateNearestTrash(context.getSource()))))));
    }

    private static int showEco(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("command.brauncycle.pollution.locate.player_required"));
            return 0;
        }
        return EcoCapability.get(player).map(data -> {
            source.sendSuccess(() -> Component.translatable("command.brauncycle.eco.status", data.level(),
                    data.isMaxLevel() ? "MAX" : data.xp() + "/" + data.xpToNext(), data.talentPoints(),
                    data.talents().size()), false);
            return data.level();
        }).orElse(0);
    }

    private static int giveEco(CommandSourceStack source, int amount) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        EcoRewards.grant(player, amount);
        source.sendSuccess(() -> Component.translatable("command.brauncycle.eco.given", amount), true);
        return amount;
    }

    private static int resetEco(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        EcoCapability.get(player).ifPresent(EcoData::reset);
        EcoCapability.sync(player, 0);
        source.sendSuccess(() -> Component.translatable("command.brauncycle.eco.reset"), true);
        return 1;
    }

    private static int locateNearestZone(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("command.brauncycle.pollution.locate.player_required"));
            return 0;
        }
        PollutionZone nearestZone = PollutionManager.locateOrReserveNearestZone(player);

        if (nearestZone == null) {
            source.sendFailure(Component.translatable("command.brauncycle.pollution.locate.none"));
            return 0;
        }

        PollutionZone locatedZone = nearestZone;
        source.sendSuccess(() -> Component.translatable("command.brauncycle.pollution.locate.success",
                locatedZone.center().getX(), locatedZone.center().getY(), locatedZone.center().getZ()), false);
        return 1;
    }

    private static int locateNearestTrash(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("command.brauncycle.pollution.locate.player_required"));
            return 0;
        }

        BlockPos nearestTrash = PollutionZoneSavedData.get(player.serverLevel()).zones().stream()
                .filter(zone -> !zone.isPurified())
                .flatMap(zone -> zone.trashPilePositions().stream())
                .map(BlockPos::of)
                .min(java.util.Comparator.comparingDouble(pos -> pos.distSqr(player.blockPosition())))
                .orElse(null);
        if (nearestTrash == null) {
            source.sendFailure(Component.translatable("command.brauncycle.pollution.locate.trash.none"));
            return 0;
        }

        source.sendSuccess(() -> Component.translatable("command.brauncycle.pollution.locate.trash.success",
                nearestTrash.getX(), nearestTrash.getY(), nearestTrash.getZ()), false);
        return 1;
    }
}
