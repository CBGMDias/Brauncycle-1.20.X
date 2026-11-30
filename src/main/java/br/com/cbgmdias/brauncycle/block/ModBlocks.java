package br.com.cbgmdias.brauncycle.block;

import br.com.cbgmdias.brauncycle.BrauncycleMod;
import br.com.cbgmdias.brauncycle.block.custom.RecyclingStationBlock;
import br.com.cbgmdias.brauncycle.block.custom.TrashPileBlock;
import br.com.cbgmdias.brauncycle.item.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, BrauncycleMod.MOD_ID);

    public static final RegistryObject<Block> CRUSHED_METAL_CAN_BLOCK = registerBlock("crushed_metal_can_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)
                    .requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> RECYCLING_STATION = registerBlock("recycling_station",
            () -> new RecyclingStationBlock(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK).noOcclusion()
                    .lightLevel(state -> state.getValue(RecyclingStationBlock.LIT) ? 7 : 0)));

    public static final RegistryObject<Block> TRASH_PILE = registerBlock("trash_pile",
            () -> new TrashPileBlock(BlockBehaviour.Properties.copy(Blocks.HAY_BLOCK).noOcclusion()
                    // Pistoes nao podem empurrar pilhas: mover contava como coletada e deixava uma pilha fantasma.
                    .pushReaction(PushReaction.BLOCK)));

    public static final RegistryObject<Block> POLLUTED_GRASS_BLOCK = BLOCKS.register("polluted_grass_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.GRASS_BLOCK)));

    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block) {
        RegistryObject<T> toReturn = BLOCKS.register(name, block);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> RegistryObject<Item> registerBlockItem(String name, RegistryObject<T> block) {
        return ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
