package br.com.cbgmdias.brauncycle.block.entity;

import br.com.cbgmdias.brauncycle.block.custom.RecyclingStationBlock;
import br.com.cbgmdias.brauncycle.item.ModItems;
import br.com.cbgmdias.brauncycle.rpg.EcoCapability;
import br.com.cbgmdias.brauncycle.rpg.Talent;
import br.com.cbgmdias.brauncycle.screen.RecyclingStationMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class RecyclingStationBlockEntity extends BlockEntity implements MenuProvider {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    private final ItemStackHandler itemHandler = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            // A entrada aceita apenas residuos reciclaveis; a saida e reservada para retirada.
            return slot == INPUT_SLOT && isRecyclable(stack);
        }
    };

    private LazyOptional<ItemStackHandler> lazyItemHandler = LazyOptional.empty();

    protected final ContainerData data;
    /** Ticks para reciclar um item (cerca de 4 s); com o talento Engrenagem fina do dono, 25% menos. */
    public static final int BASE_PROCESS_TICKS = 78;

    private int progress = 0;
    private int maxProgress = BASE_PROCESS_TICKS;
    @Nullable
    private UUID owner;

    public RecyclingStationBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.RECYCLING_STATION_BE.get(), pos, blockState);
        this.data = new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> RecyclingStationBlockEntity.this.progress;
                    case 1 -> RecyclingStationBlockEntity.this.maxProgress;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                switch (index) {
                    case 0 -> RecyclingStationBlockEntity.this.progress = value;
                    case 1 -> RecyclingStationBlockEntity.this.maxProgress = value;
                }
            }

            @Override
            public int getCount() {
                return 2;
            }
        };
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return lazyItemHandler.cast();
        }

        return super.getCapability(cap, side);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        lazyItemHandler = LazyOptional.of(() -> itemHandler);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyItemHandler.invalidate();
    }

    public void drops() {
        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        }
        Containers.dropContents(this.level, this.worldPosition, inventory);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.brauncycle.recycling_station");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new RecyclingStationMenu(containerId, playerInventory, this, this.data);
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChanged();
    }

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    public static int processTicks(boolean fineGear) {
        return fineGear ? Math.round(BASE_PROCESS_TICKS * Talent.FINE_GEAR_SPEED) : BASE_PROCESS_TICKS;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        tag.put("inventory", itemHandler.serializeNBT());
        tag.putInt("recycling_station.progress", progress);
        if (owner != null) tag.putUUID("owner", owner);

        super.saveAdditional(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        itemHandler.deserializeNBT(tag.getCompound("inventory"));
        progress = tag.getInt("recycling_station.progress");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        // Engrenagem fina vale enquanto o dono da estacao esta online.
        ServerPlayer ownerPlayer = owner != null && level.getServer() != null
                ? level.getServer().getPlayerList().getPlayer(owner) : null;
        maxProgress = processTicks(EcoCapability.has(ownerPlayer, Talent.FINE_GEAR));

        boolean working = hasRecipe();
        if (working) {
            increaseCraftingProgress();
            setChanged(level, pos, state);

            if (hasProgressFinished()) {
                craftItem();
                resetProgress();
                level.playSound(null, pos, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.7F, 1.0F);
                working = hasRecipe();
            }
        } else {
            resetProgress();
        }

        // Acende o bloco (luz, particulas e som em RecyclingStationBlock) so enquanto houver residuo para processar.
        if (state.hasProperty(RecyclingStationBlock.LIT) && state.getValue(RecyclingStationBlock.LIT) != working) {
            level.setBlock(pos, state.setValue(RecyclingStationBlock.LIT, working), Block.UPDATE_ALL);
        }
    }

    private void resetProgress() {
        progress = 0;
    }

    private void craftItem() {
        ItemStack input = this.itemHandler.getStackInSlot(INPUT_SLOT);
        ItemStack result = getRecipeResult(input.getItem());
        if (result.isEmpty()) {
            return;
        }

        this.itemHandler.extractItem(INPUT_SLOT, 1, false);

        this.itemHandler.setStackInSlot(OUTPUT_SLOT, new ItemStack(result.getItem(),
                this.itemHandler.getStackInSlot(OUTPUT_SLOT).getCount() + result.getCount()));
    }

    private boolean hasRecipe() {
        ItemStack input = this.itemHandler.getStackInSlot(INPUT_SLOT);
        if (input.isEmpty()) {
            return false;
        }

        ItemStack result = getRecipeResult(input.getItem());
        if (result.isEmpty()) {
            return false;
        }

        return canInsertAmountIntoOutputSlot(result.getCount())
                && canInsertItemIntoOutputSlot(result.getItem());
    }

    public ItemStackHandler getInventory() {
        return itemHandler;
    }

    public static boolean isRecyclable(ItemStack stack) {
        return !stack.isEmpty() && !getRecipeResult(stack.getItem()).isEmpty();
    }

    public static ItemStack getRecipeResult(Item inputItem) {
        if (inputItem == ModItems.METAL_CAN.get() || inputItem == ModItems.ALUMINUM_FOIL_SCRAP.get()) {
            return new ItemStack(Items.IRON_NUGGET);
        }
        if (inputItem == ModItems.CARDBOARD_SHEET.get()
                || inputItem == ModItems.CRUMPLED_BALL_OF_PAPER.get()
                || inputItem == ModItems.NEWSPAPER.get()) {
            return new ItemStack(Items.PAPER);
        }
        if (inputItem == ModItems.GLASS_BOTTLE.get()) {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        if (inputItem == ModItems.PLASTIC_BAG.get() || inputItem == ModItems.PLASTIC_BOTTLE.get()) {
            return new ItemStack(Items.QUARTZ);
        }

        return ItemStack.EMPTY;
    }

    private boolean canInsertItemIntoOutputSlot(Item item) {
        return this.itemHandler.getStackInSlot(OUTPUT_SLOT).isEmpty()
                || this.itemHandler.getStackInSlot(OUTPUT_SLOT).is(item);
    }

    private boolean canInsertAmountIntoOutputSlot(int count) {
        return this.itemHandler.getStackInSlot(OUTPUT_SLOT).getCount() + count
                <= this.itemHandler.getStackInSlot(OUTPUT_SLOT).getMaxStackSize();
    }

    private boolean hasProgressFinished() {
        return progress >= maxProgress;
    }

    private void increaseCraftingProgress() {
        progress++;
    }
}
