package com.shaneeexd.voxelchisel.item;

import com.shaneeexd.voxelchisel.block.ChiseledBlock;
import com.shaneeexd.voxelchisel.block.entity.ChiseledBlockEntity;
import com.shaneeexd.voxelchisel.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ChiselItem extends Item {

    public enum Tier {
        IRON(5.0f),
        DIAMOND(50.0f);

        public final float maxHardness;

        Tier(float maxHardness) {
            this.maxHardness = maxHardness;
        }
    }

    private final Tier tier;

    public ChiselItem(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();

        if (block instanceof ChiseledBlock) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof ChiseledBlockEntity cbe) {
                handleChiselStrike(context, cbe, level, pos);
            }
            return InteractionResult.CONSUME;
        }

        float hardness = state.getDestroySpeed(level, pos);

        if (hardness < 0) {
            if (player != null) {
                player.displayClientMessage(
                    Component.translatable("message.voxelchisel.unbreakable"), true);
            }
            return InteractionResult.FAIL;
        }

        if (hardness > tier.maxHardness) {
            if (player != null) {
                player.displayClientMessage(
                    Component.translatable("message.voxelchisel.too_hard"), true);
            }
            return InteractionResult.FAIL;
        }

        level.setBlock(pos, ModBlocks.CHISELED_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ChiseledBlockEntity cbe) {
            cbe.initializeFromBlockState(state);
            handleChiselStrike(context, cbe, level, pos);
        }

        return InteractionResult.CONSUME;
    }

    private void handleChiselStrike(UseOnContext context, ChiseledBlockEntity cbe, Level level, BlockPos pos) {
        Vec3 hitLocation = context.getClickLocation();
        net.minecraft.core.Direction face = context.getClickedFace();

        double lx = hitLocation.x - pos.getX();
        double ly = hitLocation.y - pos.getY();
        double lz = hitLocation.z - pos.getZ();

        double offset = 0.5 / ChiseledBlockEntity.GRID_SIZE;
        lx -= face.getStepX() * offset;
        ly -= face.getStepY() * offset;
        lz -= face.getStepZ() * offset;

        lx = Math.max(0, Math.min(lx, 0.9999));
        ly = Math.max(0, Math.min(ly, 0.9999));
        lz = Math.max(0, Math.min(lz, 0.9999));

        int vx = (int) (lx * ChiseledBlockEntity.GRID_SIZE);
        int vy = (int) (ly * ChiseledBlockEntity.GRID_SIZE);
        int vz = (int) (lz * ChiseledBlockEntity.GRID_SIZE);

        cbe.removeVoxel(vx, vy, vz);

        if (cbe.isEmpty()) {
            level.removeBlock(pos, false);
        } else {
            level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), Block.UPDATE_ALL);
        }
    }


    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.voxelchisel." + (tier == Tier.IRON ? "iron_chisel" : "diamond_chisel")));
    }
}
