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
import br.com.cbgmdias.brauncycle.rpg.EcoCapability;
import br.com.cbgmdias.brauncycle.rpg.EcoData;
import br.com.cbgmdias.brauncycle.rpg.EcoProgression;
import br.com.cbgmdias.brauncycle.rpg.Talent;
import br.com.cbgmdias.brauncycle.screen.RecyclingStationMenu;
import br.com.cbgmdias.brauncycle.pollution.PollutionZone;
import br.com.cbgmdias.brauncycle.pollution.PollutionZoneSavedData;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.ItemStackHandler;

import java.util.List;
import java.util.UUID;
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

    // ---------------------------------------------------------------- Progressao RPG (0.3)

    @GameTest(template = TEMPLATE)
    public static void ecoXpLevelsUpAndCapsAtMax(GameTestHelper helper) {
        helper.assertTrue(EcoProgression.xpToNextLevel(1) == 50, "Do nivel 1 para o 2 deveriam ser 50 Eco-XP");
        helper.assertTrue(EcoProgression.xpToNextLevel(10) == 1581, "Do nivel 10 para o 11 deveriam ser 1581 Eco-XP");

        EcoData data = new EcoData();
        helper.assertTrue(data.addXp(49) == 0 && data.level() == 1 && data.xp() == 49, "49 XP nao sobe de nivel");
        helper.assertTrue(data.addXp(1) == 1 && data.level() == 2 && data.xp() == 0 && data.talentPoints() == 1,
                "50 XP deveria levar ao nivel 2 com 1 ponto de talento");

        data.addXp(10_000_000);
        helper.assertTrue(data.level() == EcoProgression.MAX_LEVEL && data.xp() == 0 && data.isMaxLevel(),
                "XP demais deveria parar no nivel maximo");
        helper.assertTrue(data.talentPoints() == EcoProgression.MAX_LEVEL - 1, "1 ponto por nivel ganho");
        helper.assertTrue(data.addXp(100) == 0, "No nivel maximo nao se ganha mais niveis");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void talentUnlockFollowsRules(GameTestHelper helper) {
        EcoData data = new EcoData();
        helper.assertTrue(data.checkUnlock(Talent.QUICK_HANDS) == EcoData.UnlockResult.LEVEL_TOO_LOW,
                "Nivel 1 nao deveria liberar talentos");
        data.addXp(EcoProgression.xpToNextLevel(1));

        helper.assertTrue(data.checkUnlock(Talent.KEEN_NOSE) == EcoData.UnlockResult.NOT_IMPLEMENTED,
                "Talento 'em breve' nao pode ser desbloqueado");
        helper.assertTrue(data.checkUnlock(Talent.DEEP_POCKET) == EcoData.UnlockResult.LEVEL_TOO_LOW,
                "Bolso fundo exige nivel 4");
        helper.assertTrue(data.unlock(Talent.QUICK_HANDS) == EcoData.UnlockResult.OK && data.has(Talent.QUICK_HANDS)
                && data.talentPoints() == 0, "Maos rapidas deveria custar o unico ponto");
        helper.assertTrue(data.checkUnlock(Talent.FINE_GEAR) == EcoData.UnlockResult.NO_POINTS, "Sem pontos, sem talento");
        helper.assertTrue(data.checkUnlock(Talent.QUICK_HANDS) == EcoData.UnlockResult.ALREADY_UNLOCKED,
                "Nao se compra o mesmo talento duas vezes");

        EcoData veteran = new EcoData();
        veteran.set(6, 0, 3, 0);
        helper.assertTrue(veteran.checkUnlock(Talent.CLEAN_STRIKE) == EcoData.UnlockResult.MISSING_REQUIREMENT,
                "Pancada limpa exige Pele grossa antes");

        EcoData reloaded = new EcoData();
        reloaded.load(data.save());
        helper.assertTrue(reloaded.level() == 2 && reloaded.has(Talent.QUICK_HANDS) && reloaded.talentPoints() == 0,
                "Nivel e talentos deveriam sobreviver a salvar e carregar");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void breakingZonePileGivesEcoXp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos zonePile = new BlockPos(1, 1, 1);
        BlockPos otherZonePile = new BlockPos(5, 1, 5);
        BlockPos handPlacedPile = new BlockPos(5, 1, 1);

        // Sem marcar a geracao como concluida, a zona nao e purificada no meio do teste.
        PollutionZone zone = new PollutionZone(helper.absolutePos(CENTER));
        helper.setBlock(zonePile, ModBlocks.TRASH_PILE.get());
        helper.setBlock(otherZonePile, ModBlocks.TRASH_PILE.get());
        helper.setBlock(handPlacedPile, ModBlocks.TRASH_PILE.get());
        zone.addTrashPile(helper.absolutePos(zonePile));
        zone.addTrashPile(helper.absolutePos(otherZonePile));
        PollutionZoneSavedData.get(level).addZone(zone);

        // FakePlayer do Forge: o makeMockServerPlayerInLevel do vanilla quebra no Forge (conexao sem canal).
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "brauncycle-test"));
        try {
            player.gameMode.destroyBlock(helper.absolutePos(zonePile));
            int xp = EcoCapability.get(player).map(EcoData::xp).orElse(-1);
            helper.assertTrue(xp == EcoProgression.XP_TRASH_PILE, "Pilha da zona deveria dar 5 Eco-XP, deu " + xp);

            player.gameMode.destroyBlock(helper.absolutePos(handPlacedPile));
            xp = EcoCapability.get(player).map(EcoData::xp).orElse(-1);
            helper.assertTrue(xp == EcoProgression.XP_TRASH_PILE, "Pilha colocada a mao nao deveria dar XP, ficou " + xp);
        } finally {
            PollutionZoneSavedData.get(level).removeZone(zone);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void takingRecycledOutputGivesEcoXp(GameTestHelper helper) {
        ItemStackHandler inventory = placeStation(helper);
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "brauncycle-test"));
        RecyclingStationMenu menu = new RecyclingStationMenu(0, player.getInventory(),
                helper.getBlockEntity(CENTER), new SimpleContainerData(2));
        int outputIndex = menu.getOutputSlot().index;

        // Clique normal: pega 4 pepitas de uma vez.
        inventory.setStackInSlot(RecyclingStationBlockEntity.OUTPUT_SLOT, new ItemStack(Items.IRON_NUGGET, 4));
        menu.clicked(outputIndex, 0, ClickType.PICKUP, player);
        int xp = EcoCapability.get(player).map(EcoData::xp).orElse(-1);
        helper.assertTrue(xp == 4 * EcoProgression.XP_RECYCLED_ITEM, "Clique na saida deveria dar 8 Eco-XP, deu " + xp);
        menu.setCarried(ItemStack.EMPTY);

        // Shift-clique: move 3 pepitas para o inventario.
        inventory.setStackInSlot(RecyclingStationBlockEntity.OUTPUT_SLOT, new ItemStack(Items.IRON_NUGGET, 3));
        menu.clicked(outputIndex, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(inventory.getStackInSlot(RecyclingStationBlockEntity.OUTPUT_SLOT).isEmpty(),
                "Shift-clique deveria esvaziar a saida, sobrou " + inventory.getStackInSlot(RecyclingStationBlockEntity.OUTPUT_SLOT));
        helper.assertTrue(player.getInventory().countItem(Items.IRON_NUGGET) == 3,
                "Shift-clique deveria levar 3 pepitas ao inventario, levou " + player.getInventory().countItem(Items.IRON_NUGGET));
        xp = EcoCapability.get(player).map(EcoData::xp).orElse(-1);
        helper.assertTrue(xp == 7 * EcoProgression.XP_RECYCLED_ITEM, "Shift-clique deveria somar mais 6 Eco-XP, ficou " + xp);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void talentEffectsHaveExpectedValues(GameTestHelper helper) {
        helper.assertTrue(RecyclingStationBlockEntity.processTicks(false) == RecyclingStationBlockEntity.BASE_PROCESS_TICKS,
                "Sem talento a estacao usa o tempo padrao");
        helper.assertTrue(RecyclingStationBlockEntity.processTicks(true) == 59,
                "Engrenagem fina deveria reduzir 78 ticks para 59");

        // Pistoes nao podem mover pilhas (contava como coletada e deixava uma pilha fantasma).
        helper.assertTrue(ModBlocks.TRASH_PILE.get().defaultBlockState().getPistonPushReaction() == PushReaction.BLOCK,
                "Pilha de lixo deveria ser imovel para pistoes");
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
