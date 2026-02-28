package com.shaneeexd.voxelchisel.block.entity;

import com.shaneeexd.voxelchisel.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ChiseledBlockEntity extends BlockEntity {

    public static final int GRID_SIZE = 16;
    public static final int TOTAL_VOXELS = GRID_SIZE * GRID_SIZE * GRID_SIZE;

    private final boolean[] present = new boolean[TOTAL_VOXELS];
    private final ResourceLocation[] materials = new ResourceLocation[TOTAL_VOXELS];

    private boolean meshDirty = true;
    private int voxelCount = 0;

    private transient Object cachedMesh = null;
    private transient VoxelShape cachedShape = null;
    private transient boolean shapeDirty = true;

    public Object getCachedMesh() { return cachedMesh; }
    public void setCachedMesh(Object mesh) { this.cachedMesh = mesh; }

    public ChiseledBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHISELED_BLOCK_ENTITY.get(), pos, state);
    }

    public static int indexOf(int x, int y, int z) {
        return x + GRID_SIZE * (y + GRID_SIZE * z);
    }

    public void initializeFromBlockState(BlockState sourceState) {
        ResourceLocation blockId = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(sourceState.getBlock());
        if (blockId == null) return;
        for (int i = 0; i < TOTAL_VOXELS; i++) {
            present[i] = true;
            materials[i] = blockId;
        }
        voxelCount = TOTAL_VOXELS;
        meshDirty = true;
        setChanged();
    }

    public boolean removeVoxel(int x, int y, int z) {
        if (x < 0 || x >= GRID_SIZE || y < 0 || y >= GRID_SIZE || z < 0 || z >= GRID_SIZE) return false;
        int idx = indexOf(x, y, z);
        if (!present[idx]) return false;
        present[idx] = false;
        materials[idx] = null;
        voxelCount--;
        meshDirty = true;
        shapeDirty = true;
        setChanged();
        return true;
    }

    public boolean isVoxelPresent(int x, int y, int z) {
        if (x < 0 || x >= GRID_SIZE || y < 0 || y >= GRID_SIZE || z < 0 || z >= GRID_SIZE) return false;
        return present[indexOf(x, y, z)];
    }

    public ResourceLocation getVoxelMaterial(int x, int y, int z) {
        if (x < 0 || x >= GRID_SIZE || y < 0 || y >= GRID_SIZE || z < 0 || z >= GRID_SIZE) return null;
        return materials[indexOf(x, y, z)];
    }

    public boolean isEmpty() {
        return voxelCount <= 0;
    }

    public boolean isMeshDirty() {
        return meshDirty;
    }

    public void clearMeshDirty() {
        meshDirty = false;
    }

    public boolean[] getPresentArray() {
        return present;
    }

    public ResourceLocation[] getMaterialsArray() {
        return materials;
    }

    public VoxelShape getVoxelShape() {
        if (shapeDirty || cachedShape == null) {
            cachedShape = buildVoxelShape();
            shapeDirty = false;
        }
        return cachedShape;
    }

    private VoxelShape buildVoxelShape() {
        if (voxelCount == 0) return Shapes.empty();
        if (voxelCount == TOTAL_VOXELS) return Shapes.block();

        int minX = GRID_SIZE, minY = GRID_SIZE, minZ = GRID_SIZE;
        int maxX = 0, maxY = 0, maxZ = 0;

        for (int z = 0; z < GRID_SIZE; z++) {
            for (int y = 0; y < GRID_SIZE; y++) {
                for (int x = 0; x < GRID_SIZE; x++) {
                    if (present[indexOf(x, y, z)]) {
                        if (x < minX) minX = x;
                        if (y < minY) minY = y;
                        if (z < minZ) minZ = z;
                        if (x + 1 > maxX) maxX = x + 1;
                        if (y + 1 > maxY) maxY = y + 1;
                        if (z + 1 > maxZ) maxZ = z + 1;
                    }
                }
            }
        }

        if (maxX <= minX || maxY <= minY || maxZ <= minZ) return Shapes.empty();

        double voxelSize = 1.0 / GRID_SIZE;
        return Shapes.box(
            minX * voxelSize, minY * voxelSize, minZ * voxelSize,
            maxX * voxelSize, maxY * voxelSize, maxZ * voxelSize
        );
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);

        ListTag voxelList = new ListTag();
        for (int z = 0; z < GRID_SIZE; z++) {
            for (int y = 0; y < GRID_SIZE; y++) {
                for (int x = 0; x < GRID_SIZE; x++) {
                    int idx = indexOf(x, y, z);
                    if (present[idx] && materials[idx] != null) {
                        CompoundTag voxelTag = new CompoundTag();
                        voxelTag.putByte("x", (byte) x);
                        voxelTag.putByte("y", (byte) y);
                        voxelTag.putByte("z", (byte) z);
                        voxelTag.putString("id", materials[idx].toString());
                        voxelList.add(voxelTag);
                    }
                }
            }
        }
        tag.put("voxels", voxelList);
        tag.putInt("count", voxelCount);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);

        for (int i = 0; i < TOTAL_VOXELS; i++) {
            present[i] = false;
            materials[i] = null;
        }
        voxelCount = 0;

        ListTag voxelList = tag.getList("voxels", Tag.TAG_COMPOUND);
        for (int i = 0; i < voxelList.size(); i++) {
            CompoundTag voxelTag = voxelList.getCompound(i);
            int x = voxelTag.getByte("x") & 0xFF;
            int y = voxelTag.getByte("y") & 0xFF;
            int z = voxelTag.getByte("z") & 0xFF;
            String idStr = voxelTag.getString("id");
            ResourceLocation loc = ResourceLocation.tryParse(idStr);
            if (loc != null && x < GRID_SIZE && y < GRID_SIZE && z < GRID_SIZE) {
                int idx = indexOf(x, y, z);
                present[idx] = true;
                materials[idx] = loc;
                voxelCount++;
            }
        }
        meshDirty = true;
        shapeDirty = true;
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    @Nullable
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        load(tag);
        meshDirty = true;
    }
}
