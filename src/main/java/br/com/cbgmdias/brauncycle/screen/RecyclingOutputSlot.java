package br.com.cbgmdias.brauncycle.screen;

import br.com.cbgmdias.brauncycle.advancement.ModAdvancements;
import br.com.cbgmdias.brauncycle.rpg.EcoCapability;
import br.com.cbgmdias.brauncycle.rpg.EcoProgression;
import br.com.cbgmdias.brauncycle.rpg.EcoRewards;
import br.com.cbgmdias.brauncycle.rpg.Talent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;

/**
 * Saida da estacao. Conta quantos itens o jogador retirou (clique ou shift-clique), como a saida da
 * fornalha, para dar Eco-XP, aplicar o talento Sobra util e conceder a conquista.
 */
public class RecyclingOutputSlot extends SlotItemHandler {
    private int removeCount;
    private Item takenItem = Items.AIR;

    public RecyclingOutputSlot(IItemHandler handler, int index, int x, int y) {
        super(handler, index, x, y);
    }

    @Override
    public @NotNull ItemStack remove(int amount) {
        if (hasItem()) {
            removeCount += Math.min(amount, getItem().getCount());
            takenItem = getItem().getItem();
        }
        return super.remove(amount);
    }

    /**
     * Chamado pelo shift-clique do menu. O SlotItemHandler do Forge transforma o
     * onQuickCraft(ItemStack, ItemStack) do vanilla em no-op, entao a contagem precisa vir por aqui.
     */
    public void onQuickMoved(ItemStack movedType, int amount) {
        if (amount <= 0) return;
        removeCount += amount;
        takenItem = movedType.getItem();
    }

    @Override
    public void onTake(@NotNull Player player, @NotNull ItemStack stack) {
        int taken = removeCount;
        Item item = takenItem;
        removeCount = 0;
        takenItem = Items.AIR;
        // No shift-clique o stack recebido pode ja estar vazio; o tipo vem de takenItem.
        if (player instanceof ServerPlayer serverPlayer && taken > 0 && item != Items.AIR) {
            ModAdvancements.award(serverPlayer, ModAdvancements.FIRST_RECYCLING, "recycled");
            EcoRewards.grant(serverPlayer, EcoProgression.XP_RECYCLED_ITEM * taken);

            if (EcoCapability.has(serverPlayer, Talent.SPARE_PARTS)) {
                int bonus = 0;
                for (int i = 0; i < taken; i++) {
                    if (serverPlayer.getRandom().nextFloat() < Talent.SPARE_PARTS_CHANCE) bonus++;
                }
                if (bonus > 0) {
                    ItemStack extra = new ItemStack(item, bonus);
                    if (!serverPlayer.getInventory().add(extra)) serverPlayer.drop(extra, false);
                }
            }
        }
        super.onTake(player, stack);
    }
}
