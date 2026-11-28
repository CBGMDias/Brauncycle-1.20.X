package br.com.cbgmdias.brauncycle.event;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BrauncycleMod.MOD_ID)
public final class ModPlayerEvents {
    private static final String WELCOMED_TAG = BrauncycleMod.MOD_ID + ".welcomed";
    private static final String LOCATE_COMMAND = "/brauncycle pollution locate";

    private ModPlayerEvents() {
    }

    /** Na primeira entrada no mundo, explica o objetivo e oferece o comando para achar a zona poluida. */
    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(WELCOMED_TAG)) return;
        persisted.putBoolean(WELCOMED_TAG, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);

        Component command = Component.literal(LOCATE_COMMAND).withStyle(Style.EMPTY
                .withColor(ChatFormatting.AQUA)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, LOCATE_COMMAND))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.translatable("message.brauncycle.welcome.hover"))));

        player.sendSystemMessage(Component.literal("[BraunCycle] ").withStyle(ChatFormatting.DARK_GREEN)
                .append(Component.translatable("message.brauncycle.welcome").withStyle(ChatFormatting.WHITE)));
        player.sendSystemMessage(Component.translatable("message.brauncycle.welcome.command", command)
                .withStyle(ChatFormatting.GRAY));
    }
}
