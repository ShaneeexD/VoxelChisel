package com.shaneeexd.voxelchisel.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.shaneeexd.voxelchisel.block.entity.ChiseledBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;

public class ChiseledBlockEntityRenderer implements BlockEntityRenderer<ChiseledBlockEntity> {

    private static final int G = ChiseledBlockEntity.GRID_SIZE;
    private static final float VOXEL_SIZE = 1.0f / G;

    private static final int[][] FACE_NORMALS = {
        { 0, -1,  0},
        { 0,  1,  0},
        { 0,  0, -1},
        { 0,  0,  1},
        {-1,  0,  0},
        { 1,  0,  0}
    };

    private final Map<ResourceLocation, TextureAtlasSprite> spriteCache = new HashMap<>();

    private record CachedMesh(BakedQuad[] quads, int version) {}

    private static final class BakedQuad {
        final float x0, y0, z0, x1, y1, z1;
        final int faceIdx;
        final TextureAtlasSprite sprite;

        BakedQuad(float x0, float y0, float z0, float x1, float y1, float z1,
                  int faceIdx, TextureAtlasSprite sprite) {
            this.x0 = x0; this.y0 = y0; this.z0 = z0;
            this.x1 = x1; this.y1 = y1; this.z1 = z1;
            this.faceIdx = faceIdx;
            this.sprite = sprite;
        }
    }

    public ChiseledBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ChiseledBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (be.isEmpty()) return;

        CachedMesh cachedMesh = (be.getCachedMesh() instanceof CachedMesh cm) ? cm : null;
        if (be.isMeshDirty() || cachedMesh == null) {
            cachedMesh = buildMesh(be);
            be.setCachedMesh(cachedMesh);
            be.clearMeshDirty();
        }

        if (cachedMesh.quads().length == 0) return;

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.cutoutMipped());
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        Matrix3f normal = pose.normal();

        net.minecraft.core.BlockPos blockPos = be.getBlockPos();
        net.minecraft.world.level.Level level = be.getLevel();

        int[] faceLights = new int[6];
        if (level != null) {
            for (int i = 0; i < 6; i++) {
                int nx = FACE_NORMALS[i][0];
                int ny = FACE_NORMALS[i][1];
                int nz = FACE_NORMALS[i][2];
                net.minecraft.core.BlockPos neighborPos = blockPos.offset(nx, ny, nz);
                faceLights[i] = LevelRenderer.getLightColor(level, neighborPos);
            }
        } else {
            for (int i = 0; i < 6; i++) faceLights[i] = packedLight;
        }

        for (BakedQuad quad : cachedMesh.quads()) {
            int faceLight = faceLights[quad.faceIdx];
            renderQuad(consumer, mat, normal, quad, faceLight, packedOverlay);
        }
    }

    private CachedMesh buildMesh(ChiseledBlockEntity be) {
        java.util.List<BakedQuad> quads = new java.util.ArrayList<>();
        boolean[] present = be.getPresentArray();
        ResourceLocation[] materials = be.getMaterialsArray();

        Map<ResourceLocation, Integer> materialIdMap = new HashMap<>();
        java.util.List<ResourceLocation> materialList = new java.util.ArrayList<>();

        int[] merged = new int[G * G];

        for (int faceIdx = 0; faceIdx < 6; faceIdx++) {
            int[] norm = FACE_NORMALS[faceIdx];
            int fnx = norm[0], fny = norm[1], fnz = norm[2];

            for (int layer = 0; layer < G; layer++) {
                clearArray(merged);

                for (int a = 0; a < G; a++) {
                    for (int b = 0; b < G; b++) {
                        int x, y, z;
                        if (fny != 0) { x = b; y = layer; z = a; }
                        else if (fnz != 0) { x = b; y = a; z = layer; }
                        else { x = layer; y = a; z = b; }

                        int idx = ChiseledBlockEntity.indexOf(x, y, z);
                        if (!present[idx]) continue;

                        int ax = x + fnx, ay = y + fny, az = z + fnz;
                        boolean adjPresent = (ax >= 0 && ax < G && ay >= 0 && ay < G && az >= 0 && az < G)
                            && present[ChiseledBlockEntity.indexOf(ax, ay, az)];

                        if (!adjPresent) {
                            ResourceLocation loc = materials[idx];
                            int matId = loc == null ? 0 : materialIdMap.computeIfAbsent(loc, k -> { materialList.add(k); return materialList.size(); });
                            merged[a * G + b] = matId;
                        }
                    }
                }

                greedyMerge2D(quads, merged, layer, faceIdx, fnx, fny, fnz, materialList);
            }
        }

        return new CachedMesh(quads.toArray(new BakedQuad[0]), 0);
    }

    private void greedyMerge2D(java.util.List<BakedQuad> quads, int[] grid, int layer,
                                int faceIdx, int fnx, int fny, int fnz,
                                java.util.List<ResourceLocation> materialList) {
        boolean[] visited = new boolean[G * G];

        for (int v = 0; v < G; v++) {
            for (int u = 0; u < G; u++) {
                if (visited[v * G + u]) continue;
                int matId = grid[v * G + u];
                if (matId == 0) continue;

                int uEnd = u + 1;
                while (uEnd < G && grid[v * G + uEnd] == matId && !visited[v * G + uEnd]) {
                    uEnd++;
                }

                int vEnd = v + 1;
                outer:
                while (vEnd < G) {
                    for (int ku = u; ku < uEnd; ku++) {
                        if (grid[vEnd * G + ku] != matId || visited[vEnd * G + ku]) break outer;
                    }
                    vEnd++;
                }

                for (int kv = v; kv < vEnd; kv++) {
                    for (int ku = u; ku < uEnd; ku++) {
                        visited[kv * G + ku] = true;
                    }
                }

                ResourceLocation matLoc = (matId - 1 < materialList.size()) ? materialList.get(matId - 1) : null;
                TextureAtlasSprite sprite = getSprite(matLoc);

                float w = (fnx + fny + fnz > 0) ? (layer + 1) * VOXEL_SIZE : layer * VOXEL_SIZE;
                float ua0 = u * VOXEL_SIZE, ua1 = uEnd * VOXEL_SIZE;
                float va0 = v * VOXEL_SIZE, va1 = vEnd * VOXEL_SIZE;

                float qx0, qy0, qz0, qx1, qy1, qz1;
                if (fny != 0) {
                    qx0 = ua0; qy0 = w;  qz0 = va0;
                    qx1 = ua1; qy1 = w;  qz1 = va1;
                } else if (fnz != 0) {
                    qx0 = ua0; qy0 = va0; qz0 = w;
                    qx1 = ua1; qy1 = va1; qz1 = w;
                } else {
                    qx0 = w;   qy0 = va0; qz0 = ua0;
                    qx1 = w;   qy1 = va1; qz1 = ua1;
                }

                quads.add(new BakedQuad(qx0, qy0, qz0, qx1, qy1, qz1,
                    faceIdx, sprite));
            }
        }
    }

    private void renderQuad(VertexConsumer consumer, Matrix4f mat, Matrix3f normal,
                            BakedQuad quad, int packedLight, int packedOverlay) {
        float x0 = quad.x0, y0 = quad.y0, z0 = quad.z0;
        float x1 = quad.x1, y1 = quad.y1, z1 = quad.z1;
        TextureAtlasSprite sprite = quad.sprite;
        int faceIdx = quad.faceIdx;

        float spriteU0 = sprite.getU0(), spriteU1 = sprite.getU1();
        float spriteV0 = sprite.getV0(), spriteV1 = sprite.getV1();

        switch (faceIdx) {
            case 0 -> {
                float ua = spriteU0 + x0 * (spriteU1 - spriteU0);
                float ub = spriteU0 + x1 * (spriteU1 - spriteU0);
                float va = spriteV0 + z0 * (spriteV1 - spriteV0);
                float vb = spriteV0 + z1 * (spriteV1 - spriteV0);
                consumer.vertex(mat, x0, y0, z0).color(255,255,255,255).uv(ua,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, -1, 0).endVertex();
                consumer.vertex(mat, x1, y0, z0).color(255,255,255,255).uv(ub,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, -1, 0).endVertex();
                consumer.vertex(mat, x1, y0, z1).color(255,255,255,255).uv(ub,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, -1, 0).endVertex();
                consumer.vertex(mat, x0, y0, z1).color(255,255,255,255).uv(ua,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, -1, 0).endVertex();
            }
            case 1 -> {
                float ua = spriteU0 + x0 * (spriteU1 - spriteU0);
                float ub = spriteU0 + x1 * (spriteU1 - spriteU0);
                float va = spriteV0 + z0 * (spriteV1 - spriteV0);
                float vb = spriteV0 + z1 * (spriteV1 - spriteV0);
                consumer.vertex(mat, x0, y1, z0).color(255,255,255,255).uv(ua,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 1, 0).endVertex();
                consumer.vertex(mat, x0, y1, z1).color(255,255,255,255).uv(ua,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 1, 0).endVertex();
                consumer.vertex(mat, x1, y1, z1).color(255,255,255,255).uv(ub,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 1, 0).endVertex();
                consumer.vertex(mat, x1, y1, z0).color(255,255,255,255).uv(ub,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 1, 0).endVertex();
            }
            case 2 -> {
                float ua = spriteU0 + x0 * (spriteU1 - spriteU0);
                float ub = spriteU0 + x1 * (spriteU1 - spriteU0);
                float va = spriteV0 + (1 - y1) * (spriteV1 - spriteV0);
                float vb = spriteV0 + (1 - y0) * (spriteV1 - spriteV0);
                consumer.vertex(mat, x0, y0, z0).color(255,255,255,255).uv(ua,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 0, -1).endVertex();
                consumer.vertex(mat, x0, y1, z0).color(255,255,255,255).uv(ua,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 0, -1).endVertex();
                consumer.vertex(mat, x1, y1, z0).color(255,255,255,255).uv(ub,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 0, -1).endVertex();
                consumer.vertex(mat, x1, y0, z0).color(255,255,255,255).uv(ub,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 0, -1).endVertex();
            }
            case 3 -> {
                float ua = spriteU0 + x0 * (spriteU1 - spriteU0);
                float ub = spriteU0 + x1 * (spriteU1 - spriteU0);
                float va = spriteV0 + (1 - y1) * (spriteV1 - spriteV0);
                float vb = spriteV0 + (1 - y0) * (spriteV1 - spriteV0);
                consumer.vertex(mat, x0, y0, z1).color(255,255,255,255).uv(ua,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 0, 1).endVertex();
                consumer.vertex(mat, x1, y0, z1).color(255,255,255,255).uv(ub,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 0, 1).endVertex();
                consumer.vertex(mat, x1, y1, z1).color(255,255,255,255).uv(ub,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 0, 1).endVertex();
                consumer.vertex(mat, x0, y1, z1).color(255,255,255,255).uv(ua,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 0, 0, 1).endVertex();
            }
            case 4 -> {
                float ua = spriteU0 + z0 * (spriteU1 - spriteU0);
                float ub = spriteU0 + z1 * (spriteU1 - spriteU0);
                float va = spriteV0 + (1 - y1) * (spriteV1 - spriteV0);
                float vb = spriteV0 + (1 - y0) * (spriteV1 - spriteV0);
                consumer.vertex(mat, x0, y0, z0).color(255,255,255,255).uv(ua,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, -1, 0, 0).endVertex();
                consumer.vertex(mat, x0, y0, z1).color(255,255,255,255).uv(ub,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, -1, 0, 0).endVertex();
                consumer.vertex(mat, x0, y1, z1).color(255,255,255,255).uv(ub,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, -1, 0, 0).endVertex();
                consumer.vertex(mat, x0, y1, z0).color(255,255,255,255).uv(ua,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, -1, 0, 0).endVertex();
            }
            case 5 -> {
                float ua = spriteU0 + z0 * (spriteU1 - spriteU0);
                float ub = spriteU0 + z1 * (spriteU1 - spriteU0);
                float va = spriteV0 + (1 - y1) * (spriteV1 - spriteV0);
                float vb = spriteV0 + (1 - y0) * (spriteV1 - spriteV0);
                consumer.vertex(mat, x1, y0, z0).color(255,255,255,255).uv(ua,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 1, 0, 0).endVertex();
                consumer.vertex(mat, x1, y1, z0).color(255,255,255,255).uv(ua,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 1, 0, 0).endVertex();
                consumer.vertex(mat, x1, y1, z1).color(255,255,255,255).uv(ub,va).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 1, 0, 0).endVertex();
                consumer.vertex(mat, x1, y0, z1).color(255,255,255,255).uv(ub,vb).overlayCoords(packedOverlay).uv2(packedLight).normal(normal, 1, 0, 0).endVertex();
            }
        }
    }

    private TextureAtlasSprite getSprite(ResourceLocation blockId) {
        if (blockId == null) return getMissingSprite();
        return spriteCache.computeIfAbsent(blockId, id -> {
            Block block = ForgeRegistries.BLOCKS.getValue(id);
            if (block == null) return getMissingSprite();
            @SuppressWarnings("deprecation")
            ResourceLocation textureLoc = new ResourceLocation(id.getNamespace(), "block/" + id.getPath());
            TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(
                    TextureAtlas.LOCATION_BLOCKS).apply(textureLoc);
            return sprite;
        });
    }

    private TextureAtlasSprite getMissingSprite() {
        return Minecraft.getInstance().getTextureAtlas(
                TextureAtlas.LOCATION_BLOCKS).apply(new ResourceLocation("minecraft", "missingno"));
    }

    private void clearArray(int[] arr) {
        java.util.Arrays.fill(arr, 0);
    }
}
