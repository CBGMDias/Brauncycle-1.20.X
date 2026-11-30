package br.com.cbgmdias.brauncycle.rpg;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import br.com.cbgmdias.brauncycle.block.ModBlocks;
import br.com.cbgmdias.brauncycle.entity.custom.CorruptedDeerEntity;
import br.com.cbgmdias.brauncycle.pollution.PollutionZoneSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** Fontes de Eco-XP e efeitos dos talentos ligados a eventos do jogo. */
@Mod.EventBusSubscriber(modid = BrauncycleMod.MOD_ID)
public final class EcoEvents {
    private static final TagKey<Item> LIXO = TagKey.create(Registries.ITEM,
            new ResourceLocation(BrauncycleMod.MOD_ID, "lixo"));

    private EcoEvents() {
    }

    /** Quebrar uma pilha de lixo de uma zona poluida da XP; pilhas colocadas a mao nao contam. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !event.getState().is(ModBlocks.TRASH_PILE.get())) return;
        if (!(event.getPlayer() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level)) return;

        BlockPos pos = event.getPos();
        if (PollutionZoneSavedData.get(level).findZoneTrackingTrashPile(pos).isEmpty()) return;

        EcoRewards.grant(player, EcoProgression.XP_TRASH_PILE);
        if (EcoCapability.has(player, Talent.DEEP_POCKET)) {
            ForgeRegistries.ITEMS.tags().getTag(LIXO).getRandomElement(level.random)
                    .ifPresent(item -> Block.popResource(level, pos, new ItemStack(item)));
        }
    }

    /** Talento Maos rapidas. Roda nos dois lados: o cliente recebe os talentos pela sincronizacao. */
    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getState().is(ModBlocks.TRASH_PILE.get()) && EcoCapability.has(event.getEntity(), Talent.QUICK_HANDS)) {
            event.setNewSpeed(event.getNewSpeed() * Talent.QUICK_HANDS_SPEED);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        // Pele grossa: menos dano dentro de zonas ainda poluidas.
        if (event.getEntity() instanceof ServerPlayer player && EcoCapability.has(player, Talent.THICK_SKIN)
                && PollutionZoneSavedData.get(player.serverLevel()).findZoneAt(player.blockPosition())
                .filter(zone -> !zone.isPurified()).isPresent()) {
            event.setAmount(event.getAmount() * Talent.THICK_SKIN_DAMAGE);
        }
        // Pancada limpa: mais dano em mobs poluidos.
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && event.getEntity() instanceof CorruptedDeerEntity
                && EcoCapability.has(attacker, Talent.CLEAN_STRIKE)) {
            event.setAmount(event.getAmount() * Talent.CLEAN_STRIKE_DAMAGE);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof CorruptedDeerEntity && event.getSource().getEntity() instanceof ServerPlayer player) {
            EcoRewards.grant(player, EcoProgression.XP_CORRUPTED_DEER);
        }
    }
}
