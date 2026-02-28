package com.shaneeexd.voxelchisel;

import com.mojang.logging.LogUtils;
import com.shaneeexd.voxelchisel.registry.ModBlockEntities;
import com.shaneeexd.voxelchisel.registry.ModBlocks;
import com.shaneeexd.voxelchisel.registry.ModCreativeTabs;
import com.shaneeexd.voxelchisel.registry.ModItems;
import com.shaneeexd.voxelchisel.renderer.ChiseledBlockEntityRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(VoxelChiselMod.MODID)
public class VoxelChiselMod {

    public static final String MODID = "voxelchisel";
    private static final Logger LOGGER = LogUtils.getLogger();

    public VoxelChiselMod(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);

        LOGGER.info("VoxelChisel mod initializing");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("VoxelChisel common setup complete");
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            LOGGER.info("VoxelChisel client setup complete");
        }

        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(
                ModBlockEntities.CHISELED_BLOCK_ENTITY.get(),
                ChiseledBlockEntityRenderer::new
            );
        }
    }
}
