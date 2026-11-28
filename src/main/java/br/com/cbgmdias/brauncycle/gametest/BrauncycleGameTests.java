package br.com.cbgmdias.brauncycle.gametest;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import br.com.cbgmdias.brauncycle.block.ModBlocks;
import br.com.cbgmdias.brauncycle.block.custom.RecyclingStationBlock;
import br.com.cbgmdias.brauncycle.block.entity.RecyclingStationBlockEntity;
import br.com.cbgmdias.brauncycle.entity.ModEntities;
import br.com.cbgmdias.brauncycle.entity.custom.CorruptedDeerEntity;
import br.com.cbgmdias.brauncycle.entity.custom.PurifiedDeerEntity;
import br.com.cbgmdias.brauncycle.item.ModItems;
import br.com.cbgmdias.brauncycle.pollution.PollutionManager;
import br.com.cbgmdias.brauncycle.pollution.PollutionZone;
import br.com.cbgmdias.brauncycle.pollution.PollutionZoneSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.ItemStackHandler;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Testes automatizados do BraunCycle executados pelo servidor de GameTests do Forge.
 * Rode com {@code .\gradlew.bat runGameTestServer}.
 */
@GameTestHolder(BrauncycleMod.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BrauncycleGameTests {
    /** Plataforma 7x4x7 com piso de grama em data/brauncycle/structures/test_platform.nbt. */
    private static final String TEMPLATE = "test_platform";
    private static final BlockPos CENTER = new BlockPos(3, 1, 3);
    private static final TagKey<Item> LIXO = TagKey.create(Registries.ITEM, new ResourceLocation(BrauncycleMod.MOD_ID, "lixo"));

    private BrauncycleGameTests() {
    }

    // ---------------------------------------------------------------- Estacao de Reciclagem

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void stationRecyclesMetalCanIntoIronNugget(GameTestHelper helper) {
        ItemStackHandler inventory = placeStation(helper);

        ItemStack remainder = inventory.insertItem(RecyclingStationBlockEntity.INPUT_SLOT,
                new ItemStack(ModItems.METAL_CAN.get()), false);
        helper.assertTrue(remainder.isEmpty(), "A estacao deveria aceitar a lata na entrada");

        helper.succeedWhen(() -> {
            ItemStack output = inventory.getStackInSlot(RecyclingStationBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(output.is(Items.IRON_NUGGET) && output.getCount() == 1,
                    "Esperava 1 pepita de ferro na saida, encontrou " + output);
            helper.assertTrue(inventory.getStackInSlot(RecyclingStationBlockEntity.INPUT_SLOT).isEmpty(),
                    "A lata deveria ter sido consumida");
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void stationLightsUpOnlyWhileRecycling(GameTestHelper helper) {
        ItemStackHandler inventory = placeStation(helper);
        helper.assertBlockProperty(CENTER, RecyclingStationBlock.LIT, false);

        inventory.insertItem(RecyclingStationBlockEntity.INPUT_SLOT, new ItemStack(ModItems.NEWSPAPER.get()), false);

        // Acesa durante o processamento...
        helper.runAfterDelay(10, () -> helper.assertBlockProperty(CENTER, RecyclingStationBlock.LIT, true));
        // ...e apagada quando a entrada esvazia.
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(inventory.getStackInSlot(RecyclingStationBlockEntity.OUTPUT_SLOT).is(Items.PAPER),
                    "O jornal deveria ter virado papel");
            helper.assertBlockProperty(CENTER, RecyclingStationBlock.LIT, false);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void stationKeepsInvalidItemUntouched(GameTestHelper helper) {
        ItemStackHandler inventory = placeStation(helper);

        ItemStack rejected = inventory.insertItem(RecyclingStationBlockEntity.INPUT_SLOT,
                new ItemStack(Items.DIRT, 5), false);
        helper.assertTrue(rejected.getCount() == 5, "A entrada deveria recusar itens que nao sao residuos");

        // Mesmo forcando um item invalido no slot, a estacao nao pode consumi-lo.
        inventory.setStackInSlot(RecyclingStationBlockEntity.INPUT_SLOT, new ItemStack(Items.DIRT, 5));

        helper.runAfterDelay(120, () -> {
            ItemStack input = inventory.getStackInSlot(RecyclingStationBlockEntity.INPUT_SLOT);
            helper.assertTrue(input.is(Items.DIRT) && input.getCount() == 5,
                    "O item invalido deveria permanecer intacto, encontrou " + input);
            helper.assertTrue(inventory.getStackInSlot(RecyclingStationBlockEntity.OUTPUT_SLOT).isEmpty(),
                    "Nenhum material deveria ser produzido");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void stationOutputSlotIsTakeOnly(GameTestHelper helper) {
        ItemStackHandler inventory = placeStation(helper);

        ItemStack rejected = inventory.insertItem(RecyclingStationBlockEntity.OUTPUT_SLOT,
                new ItemStack(Items.IRON_NUGGET), false);
        helper.assertTrue(rejected.getCount() == 1, "A saida deveria ser reservada para retirada");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void stationRecipeTableCoversAllWaste(GameTestHelper helper) {
        Map<Item, Item> expected = Map.of(
                ModItems.METAL_CAN.get(), Items.IRON_NUGGET,
                ModItems.ALUMINUM_FOIL_SCRAP.get(), Items.IRON_NUGGET,
                ModItems.NEWSPAPER.get(), Items.PAPER,
                ModItems.CRUMPLED_BALL_OF_PAPER.get(), Items.PAPER,
                ModItems.CARDBOARD_SHEET.get(), Items.PAPER,
                ModItems.GLASS_BOTTLE.get(), Items.GLASS_BOTTLE,
                ModItems.PLASTIC_BOTTLE.get(), Items.QUARTZ,
                ModItems.PLASTIC_BAG.get(), Items.QUARTZ);

        expected.forEach((waste, material) -> {
            ItemStack result = RecyclingStationBlockEntity.getRecipeResult(waste);
            helper.assertTrue(result.is(material), waste + " deveria virar " + material + ", virou " + result);
        });
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void stationIsCraftableFromWaste(GameTestHelper helper) {
        CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return false;
            }
        }, 3, 3);

        List<Item> pattern = List.of(
                ModItems.PLASTIC_BOTTLE.get(), ModItems.GLASS_BOTTLE.get(), ModItems.PLASTIC_BOTTLE.get(),
                ModItems.METAL_CAN.get(), Items.CRAFTING_TABLE, ModItems.METAL_CAN.get(),
                Items.COBBLESTONE, Items.COBBLESTONE, Items.COBBLESTONE);
        for (int i = 0; i < pattern.size(); i++) grid.setItem(i, new ItemStack(pattern.get(i)));

        ServerLevel level = helper.getLevel();
        Optional<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
        helper.assertTrue(recipe.isPresent(), "Nenhuma receita encontrada para a Estacao de Reciclagem");
        ItemStack result = recipe.get().assemble(grid, level.registryAccess());
        helper.assertTrue(result.is(ModBlocks.RECYCLING_STATION.get().asItem()),
                "A receita deveria produzir a Estacao de Reciclagem, produziu " + result);
        helper.succeed();
    }

    // ---------------------------------------------------------------- Pilhas de lixo e zonas

    @GameTest(template = TEMPLATE)
    public static void trashPileDropsWaste(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.TRASH_PILE.get());
        BlockPos absolute = helper.absolutePos(CENTER);
        helper.getLevel().destroyBlock(absolute, true);

        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(2));
        int total = drops.stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(total >= 3 && total <= 5, "A pilha deveria soltar de 3 a 5 residuos, soltou " + total);
        helper.assertTrue(drops.stream().allMatch(drop -> drop.getItem().is(LIXO)),
                "Todos os drops deveriam pertencer a tag brauncycle:lixo");
        drops.forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void removingLastTrashPilePurifiesZone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos firstPile = new BlockPos(1, 1, 1);
        BlockPos lastPile = new BlockPos(5, 1, 5);

        PollutionZone zone = new PollutionZone(helper.absolutePos(CENTER));
        markGenerationFinished(zone);
        helper.setBlock(firstPile, ModBlocks.TRASH_PILE.get());
        helper.setBlock(lastPile, ModBlocks.TRASH_PILE.get());
        zone.addTrashPile(helper.absolutePos(firstPile));
        zone.addTrashPile(helper.absolutePos(lastPile));
        PollutionZoneSavedData.get(level).addZone(zone);

        helper.spawn(ModEntities.CORRUPTED_DEER.get(), CENTER);
        helper.assertFalse(zone.canBePurified(), "A zona ainda tem pilhas e nao pode estar limpa");

        helper.destroyBlock(firstPile);
        helper.assertFalse(zone.isPurified(), "A zona nao deveria ser purificada com uma pilha restante");
        helper.assertTrue(zone.trashPileCount() == 1, "Deveria restar exatamente 1 pilha");

        helper.destroyBlock(lastPile);
        helper.assertTrue(zone.isPurified(), "Remover a ultima pilha deveria purificar a zona");

        AABB area = new AABB(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(7, 4, 7))).inflate(2);
        helper.assertTrue(level.getEntitiesOfClass(CorruptedDeerEntity.class, area).isEmpty(),
                "O cervo corrompido deveria ter sido convertido");
        helper.assertFalse(level.getEntitiesOfClass(PurifiedDeerEntity.class, area).isEmpty(),
                "Deveria existir um cervo purificado no lugar do corrompido");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void lastTrashPilesGlowUntilCollected(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos firstPile = new BlockPos(1, 1, 1);
        BlockPos secondPile = new BlockPos(5, 1, 5);

        PollutionZone zone = new PollutionZone(helper.absolutePos(CENTER));
        markGenerationFinished(zone);
        helper.setBlock(firstPile, ModBlocks.TRASH_PILE.get());
        helper.setBlock(secondPile, ModBlocks.TRASH_PILE.get());
        zone.addTrashPile(helper.absolutePos(firstPile));
        zone.addTrashPile(helper.absolutePos(secondPile));
        PollutionZoneSavedData.get(level).addZone(zone);

        PollutionManager.updateTrashHighlights(level, zone);
        helper.assertTrue(PollutionManager.findTrashHighlights(level, helper.absolutePos(firstPile)).size() == 1,
                "Com ate " + PollutionManager.GLOWING_TRASH_PILES + " pilhas restantes, cada uma deveria brilhar");
        helper.assertTrue(PollutionManager.findTrashHighlights(level, helper.absolutePos(firstPile)).get(0).isCurrentlyGlowing(),
                "O destaque deveria ter o efeito de brilho");

        // Rodar de novo nao duplica o destaque.
        PollutionManager.updateTrashHighlights(level, zone);
        helper.assertTrue(PollutionManager.findTrashHighlights(level, helper.absolutePos(firstPile)).size() == 1,
                "O destaque nao deveria ser duplicado");

        helper.destroyBlock(firstPile);
        helper.assertTrue(PollutionManager.findTrashHighlights(level, helper.absolutePos(firstPile)).isEmpty(),
                "O brilho deveria sumir junto com a pilha recolhida");
        helper.assertTrue(PollutionManager.findTrashHighlights(level, helper.absolutePos(secondPile)).size() == 1,
                "A outra pilha deveria continuar brilhando");

        helper.destroyBlock(secondPile);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pollutionProgressSurvivesSaveAndLoad(GameTestHelper helper) {
        BlockPos collected = new BlockPos(10, 64, 10);
        BlockPos remaining = new BlockPos(12, 64, 12);
        PollutionZone zone = new PollutionZone(new BlockPos(0, 64, 0));
        zone.addTrashPile(collected);
        zone.addTrashPile(remaining);
        zone.removeTrashPile(collected);

        PollutionZoneSavedData data = new PollutionZoneSavedData();
        data.addZone(zone);
        PollutionZoneSavedData reloaded = PollutionZoneSavedData.load(data.save(new CompoundTag()));

        helper.assertTrue(reloaded.zones().size() == 1, "A zona deveria ser restaurada do save");
        PollutionZone loaded = reloaded.zones().get(0);
        helper.assertTrue(loaded.center().equals(zone.center()), "O centro da zona deveria ser preservado");
        helper.assertTrue(loaded.trashPileCount() == 1, "Deveria restar 1 pilha apos recarregar");
        helper.assertTrue(loaded.generatedTrashPileCount() == 2, "O total gerado deveria ser preservado");
        helper.assertTrue(loaded.tracksTrashPile(remaining) && !loaded.tracksTrashPile(collected),
                "As posicoes das pilhas deveriam ser preservadas");
        helper.assertFalse(loaded.isPurified(), "A zona nao deveria voltar purificada");
        helper.assertTrue(reloaded.hasCreatedFirstZone(), "O marcador de primeira zona deveria persistir");

        zone.purify();
        helper.assertTrue(PollutionZone.load(zone.save()).isPurified(), "O estado purificado deveria persistir");
        helper.succeed();
    }

    // ---------------------------------------------------------------- utilitarios

    private static ItemStackHandler placeStation(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.RECYCLING_STATION.get());
        if (!(helper.getBlockEntity(CENTER) instanceof RecyclingStationBlockEntity station)) {
            throw new IllegalStateException("Estacao de Reciclagem sem block entity");
        }
        return station.getInventory();
    }

    /** Marca todos os chunks do raio da zona como gerados, como acontece apos o jogador explora-la. */
    private static void markGenerationFinished(PollutionZone zone) {
        BlockPos center = zone.center();
        int radius = PollutionZone.RADIUS_BLOCKS;
        for (int chunkX = (center.getX() - radius) >> 4; chunkX <= (center.getX() + radius) >> 4; chunkX++) {
            for (int chunkZ = (center.getZ() - radius) >> 4; chunkZ <= (center.getZ() + radius) >> 4; chunkZ++) {
                zone.markChunkDecorated(ChunkPos.asLong(chunkX, chunkZ));
            }
        }
    }
}
