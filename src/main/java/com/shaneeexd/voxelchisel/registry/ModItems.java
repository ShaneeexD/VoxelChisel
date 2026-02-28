package com.shaneeexd.voxelchisel.registry;

import com.shaneeexd.voxelchisel.VoxelChiselMod;
import com.shaneeexd.voxelchisel.item.ChiselItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, VoxelChiselMod.MODID);

    public static final RegistryObject<Item> IRON_CHISEL =
            ITEMS.register("iron_chisel", () -> new ChiselItem(ChiselItem.Tier.IRON, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> DIAMOND_CHISEL =
            ITEMS.register("diamond_chisel", () -> new ChiselItem(ChiselItem.Tier.DIAMOND, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> CHISELED_BLOCK_ITEM =
            ITEMS.register("chiseled_block", () -> new BlockItem(ModBlocks.CHISELED_BLOCK.get(), new Item.Properties()));
}
