package br.com.cbgmdias.brauncycle.client;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import br.com.cbgmdias.brauncycle.block.entity.RecyclingStationBlockEntity;
import br.com.cbgmdias.brauncycle.item.WasteCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BrauncycleMod.MOD_ID, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private ClientForgeEvents() {
    }

    /** Tecla K abre a arvore de talentos. */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        while (ModKeyBindings.OPEN_TALENTS.consumeClick()) {
            if (minecraft.player != null && minecraft.screen == null) minecraft.setScreen(new TalentScreen());
        }
    }

    /** Mostra em todo residuo a cor da lixeira e o que ele vira na Estacao de Reciclagem. */
    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        WasteCategory category = WasteCategory.of(stack);
        if (category == null) return;

        ItemStack result = RecyclingStationBlockEntity.getRecipeResult(stack.getItem());
        event.getToolTip().add(Component.translatable("tooltip.brauncycle.recyclable",
                Component.translatable(category.langKey() + ".bin")).withStyle(category.color()));
        event.getToolTip().add(Component.translatable("tooltip.brauncycle.becomes", result.getHoverName())
                .withStyle(ChatFormatting.GRAY));
    }
}
