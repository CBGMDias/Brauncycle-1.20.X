package br.com.cbgmdias.brauncycle;

import br.com.cbgmdias.brauncycle.item.ModCreativeModTabs;
import br.com.cbgmdias.brauncycle.entity.ModEntities;
import br.com.cbgmdias.brauncycle.sound.ModSounds;
import br.com.cbgmdias.brauncycle.entity.client.DeerRenderer;
import br.com.cbgmdias.brauncycle.item.ModItems;
import br.com.cbgmdias.brauncycle.block.ModBlocks;
import br.com.cbgmdias.brauncycle.block.entity.ModBlockEntities;
import br.com.cbgmdias.brauncycle.screen.ModMenuTypes;
import br.com.cbgmdias.brauncycle.client.EcoHudOverlay;
import br.com.cbgmdias.brauncycle.client.ModKeyBindings;
import br.com.cbgmdias.brauncycle.network.ModNetwork;
import br.com.cbgmdias.brauncycle.screen.RecyclingStationScreen;
import com.mojang.logging.LogUtils;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import software.bernie.geckolib.GeckoLib;

// The value here should match an entry in the META-INF/mods.toml file
@Mod(BrauncycleMod.MOD_ID)
public class BrauncycleMod
{
    // Define mod id in a common place for everything to reference
    public static final String MOD_ID = "brauncycle";
    // Directly reference a slf4j logger
    private static final Logger LOGGER = LogUtils.getLogger();
    public BrauncycleMod(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();
        GeckoLib.initialize();

        ModCreativeModTabs.register(modEventBus);

        ModItems.register(modEventBus);
        ModEntities.register(modEventBus);
        ModSounds.register(modEventBus);
        ModBlocks.register(modEventBus);

        ModBlockEntities.register(modEventBus);
        ModMenuTypes.register(modEventBus);
        ModNetwork.register();

        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ForgeConfigSpec so that Forge can create and load the config file for us
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.PLASTIC_BOTTLE);
            event.accept(ModItems.METAL_CAN);
            event.accept(ModItems.GLASS_BOTTLE);
            event.accept(ModItems.NEWSPAPER);
            event.accept(ModItems.PLASTIC_BAG);
            event.accept(ModItems.CARDBOARD_SHEET);
            event.accept(ModItems.ALUMINUM_FOIL_SCRAP);
            event.accept(ModItems.CRUMPLED_BALL_OF_PAPER);
        }
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.PURIFIED_DEER.get(), context ->
                    new DeerRenderer<>(context, new ResourceLocation(MOD_ID, "textures/entity/purified_deer.png")));
            event.registerEntityRenderer(ModEntities.CORRUPTED_DEER.get(), context ->
                    new DeerRenderer<>(context, new ResourceLocation(MOD_ID, "textures/entity/corrupted_deer.png")));
        }

        @SubscribeEvent
        public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
            event.register((state, level, pos, tintIndex) -> {
                int color = level != null && pos != null
                        ? BiomeColors.getAverageGrassColor(level, pos)
                        : 0x5D7C45;
                int red = Math.round(((color >> 16) & 0xFF) * 0.48F);
                int green = Math.round(((color >> 8) & 0xFF) * 0.48F);
                int blue = Math.round((color & 0xFF) * 0.48F);
                return (red << 16) | (green << 8) | blue;
            }, ModBlocks.POLLUTED_GRASS_BLOCK.get());
        }

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(ModKeyBindings.OPEN_TALENTS);
        }

        @SubscribeEvent
        public static void registerOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("eco_hud", EcoHudOverlay.INSTANCE);
        }

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {
            event.enqueueWork(() -> {
                MenuScreens.register(ModMenuTypes.RECYCLING_STATION_MENU.get(), RecyclingStationScreen::new);
                ItemBlockRenderTypes.setRenderLayer(ModBlocks.POLLUTED_GRASS_BLOCK.get(), RenderType.cutoutMipped());
            });
        }
    }
}
