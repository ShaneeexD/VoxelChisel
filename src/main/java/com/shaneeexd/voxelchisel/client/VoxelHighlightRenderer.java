package com.shaneeexd.voxelchisel.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.shaneeexd.voxelchisel.block.ChiseledBlock;
import com.shaneeexd.voxelchisel.block.entity.ChiseledBlockEntity;
import com.shaneeexd.voxelchisel.item.ChiselItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

@Mod.EventBusSubscriber(modid = "voxelchisel", value = Dist.CLIENT)
public class VoxelHighlightRenderer {

    private static final float VOXEL_SIZE = 1.0f / ChiseledBlockEntity.GRID_SIZE;

    @SubscribeEvent
    public static void onRenderHighlight(RenderHighlightEvent.Block event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof ChiselItem)) {
            held = player.getOffhandItem();
            if (!(held.getItem() instanceof ChiselItem)) return;
        }

        BlockHitResult hitResult = event.getTarget();
        BlockPos pos = hitResult.getBlockPos();
        Level level = player.level();
        BlockState state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof ChiseledBlock)) return;

        if (!(level.getBlockEntity(pos) instanceof ChiseledBlockEntity cbe)) return;

        Vec3 hitLocation = hitResult.getLocation();
        Direction face = hitResult.getDirection();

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

        if (!cbe.isVoxelPresent(vx, vy, vz)) return;

        Vec3 camPos = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();

        poseStack.pushPose();
        poseStack.translate(pos.getX() - camPos.x, pos.getY() - camPos.y, pos.getZ() - camPos.z);

        float x0 = vx * VOXEL_SIZE;
        float y0 = vy * VOXEL_SIZE;
        float z0 = vz * VOXEL_SIZE;
        float x1 = x0 + VOXEL_SIZE;
        float y1 = y0 + VOXEL_SIZE;
        float z1 = z0 + VOXEL_SIZE;

        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(RenderType.lines());
        Matrix4f mat = poseStack.last().pose();

        float r = 1.0f, g = 1.0f, b = 1.0f, a = 1.0f;

        line(consumer, mat, x0, y0, z0, x1, y0, z0, r, g, b, a);
        line(consumer, mat, x0, y0, z0, x0, y1, z0, r, g, b, a);
        line(consumer, mat, x0, y0, z0, x0, y0, z1, r, g, b, a);
        line(consumer, mat, x1, y1, z1, x0, y1, z1, r, g, b, a);
        line(consumer, mat, x1, y1, z1, x1, y0, z1, r, g, b, a);
        line(consumer, mat, x1, y1, z1, x1, y1, z0, r, g, b, a);
        line(consumer, mat, x1, y0, z0, x1, y1, z0, r, g, b, a);
        line(consumer, mat, x1, y0, z0, x1, y0, z1, r, g, b, a);
        line(consumer, mat, x0, y1, z0, x1, y1, z0, r, g, b, a);
        line(consumer, mat, x0, y1, z0, x0, y1, z1, r, g, b, a);
        line(consumer, mat, x0, y0, z1, x1, y0, z1, r, g, b, a);
        line(consumer, mat, x0, y0, z1, x0, y1, z1, r, g, b, a);

        poseStack.popPose();
    }

    private static void line(VertexConsumer consumer, Matrix4f mat,
                             float x0, float y0, float z0, float x1, float y1, float z1,
                             float r, float g, float b, float a) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.0001f) len = 1f;
        dx /= len; dy /= len; dz /= len;

        consumer.vertex(mat, x0, y0, z0).color(r, g, b, a).normal(dx, dy, dz).endVertex();
        consumer.vertex(mat, x1, y1, z1).color(r, g, b, a).normal(dx, dy, dz).endVertex();
    }
}
