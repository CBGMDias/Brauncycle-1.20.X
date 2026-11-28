package br.com.cbgmdias.brauncycle.item;

import br.com.cbgmdias.brauncycle.block.entity.RecyclingStationBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Cores da coleta seletiva (CONAMA 275) usadas na legenda da estacao e nas dicas dos residuos. */
public enum WasteCategory {
    PAPER("paper", ChatFormatting.BLUE, Items.PAPER),
    PLASTIC("plastic", ChatFormatting.RED, Items.QUARTZ),
    METAL("metal", ChatFormatting.GOLD, Items.IRON_NUGGET),
    GLASS("glass", ChatFormatting.GREEN, Items.GLASS_BOTTLE);

    private final String key;
    private final ChatFormatting color;
    private final Item result;

    WasteCategory(String key, ChatFormatting color, Item result) {
        this.key = key;
        this.color = color;
        this.result = result;
    }

    public String key() {
        return key;
    }

    public ChatFormatting color() {
        return color;
    }

    /** Prefixo das chaves de traducao da legenda desta categoria. */
    public String langKey() {
        return "gui.brauncycle.recycling_station.legend." + key;
    }

    @Nullable
    public static WasteCategory of(ItemStack stack) {
        if (stack.isEmpty()) return null;
        Item result = RecyclingStationBlockEntity.getRecipeResult(stack.getItem()).getItem();
        for (WasteCategory category : values()) {
            if (category.result == result) return category;
        }
        return null;
    }
}
