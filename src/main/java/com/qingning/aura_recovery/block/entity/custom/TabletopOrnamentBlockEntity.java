package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * 桌面四象限摆件方块实体：
 * 独立存储 NW / NE / SW / SE 四个角位各自的 8 向（每步 45°）朝向角，以及小香炉的点燃状态。
 */
public class TabletopOrnamentBlockEntity extends BlockEntity {

    private final byte[] rotations = new byte[4];
    private int litMask = 0b1111;

    public TabletopOrnamentBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TABLETOP_ORNAMENTS, pos, state);
    }

    public int getRotation(int quadrant) {
        if (quadrant < 0 || quadrant >= 4) {
            return 0;
        }
        return this.rotations[quadrant] & 7;
    }

    public void setRotation(int quadrant, int step) {
        if (quadrant >= 0 && quadrant < 4) {
            this.rotations[quadrant] = (byte) (step & 7);
            sync();
        }
    }

    public int rotateQuadrant(int quadrant) {
        if (quadrant < 0 || quadrant >= 4) {
            return 0;
        }
        int next = (this.rotations[quadrant] + 1) & 7;
        this.rotations[quadrant] = (byte) next;
        sync();
        return next;
    }

    public boolean isQuadrantLit(int quadrant) {
        if (quadrant < 0 || quadrant >= 4) {
            return false;
        }
        return (this.litMask & (1 << quadrant)) != 0;
    }

    public void setQuadrantLit(int quadrant, boolean lit) {
        if (quadrant >= 0 && quadrant < 4) {
            if (lit) {
                this.litMask |= (1 << quadrant);
            } else {
                this.litMask &= ~(1 << quadrant);
            }
            sync();
        }
    }

    public boolean toggleQuadrantLit(int quadrant) {
        boolean next = !isQuadrantLit(quadrant);
        setQuadrantLit(quadrant, next);
        return next;
    }

    public void sync() {
        markDirty();
        if (this.world != null) {
            BlockState st = getCachedState();
            this.world.updateListeners(this.pos, st, st, Block.NOTIFY_ALL);
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        for (int i = 0; i < 4; i++) {
            view.putInt("Rot" + i, this.rotations[i] & 7);
        }
        view.putInt("LitMask", this.litMask & 0xF);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        for (int i = 0; i < 4; i++) {
            this.rotations[i] = (byte) (view.getInt("Rot" + i, 0) & 7);
        }
        this.litMask = view.getInt("LitMask", 0b1111) & 0xF;
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
