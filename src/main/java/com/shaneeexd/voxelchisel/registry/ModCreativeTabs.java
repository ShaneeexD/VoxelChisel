package com.shaneeexd.voxelchisel.registry;

import com.shaneeexd.voxelchisel.VoxelChiselMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, VoxelChiselMod.MODID);

    public static final RegistryObject<CreativeModeTab> VOXEL_CHISEL_TAB =
            CREATIVE_TABS.register("voxel_chisel_tab", () -> CreativeModeTab.builder()
                    .withTabsBefore(CreativeModeTabs.TOOLS_AND_UTILITIES)
                    .title(Component.translatable("itemGroup.voxelchisel.tab"))
                    .icon(() -> ModItems.DIAMOND_CHISEL.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.IRON_CHISEL.get());
                        output.accept(ModItems.DIAMOND_CHISEL.get());
                    })
                    .build());
}
