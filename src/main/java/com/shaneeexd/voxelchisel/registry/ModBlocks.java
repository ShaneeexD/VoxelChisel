package com.shaneeexd.voxelchisel.registry;

import com.shaneeexd.voxelchisel.VoxelChiselMod;
import com.shaneeexd.voxelchisel.block.ChiseledBlock;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, VoxelChiselMod.MODID);

    public static final RegistryObject<Block> CHISELED_BLOCK =
            BLOCKS.register("chiseled_block", ChiseledBlock::new);
}
