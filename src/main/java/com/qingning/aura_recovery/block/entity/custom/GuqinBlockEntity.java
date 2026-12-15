package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.alchemy.PillGrade;
import com.qingning.aura_recovery.artifact.ArtifactData;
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
 * 1×2 可放置【古琴】方块实体（存储法宝品阶、五行灵韵、纯度、铭刻符纹以及玩家的题铭赐名）。
 */
public class GuqinBlockEntity extends BlockEntity {

    private ArtifactData artifactData = ArtifactData.DEFAULT;
    private String customName = "";

    public GuqinBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GUQIN, pos, state);
    }

    public ArtifactData getArtifactData() {
        return this.artifactData;
    }

    public String getCustomName() {
        return this.customName;
    }

    public void setFromItem(ArtifactData data, @Nullable String name) {
        this.artifactData = data == null ? ArtifactData.DEFAULT : data;
        this.customName = name == null ? "" : name;
        sync();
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
        view.putInt("Grade", this.artifactData.grade().ordinal());
        view.putString("Element", this.artifactData.elementId());
        view.putInt("Purity", this.artifactData.purity());
        view.putInt("MatTier", this.artifactData.materialTier());
        view.putString("TalKind", this.artifactData.talismanKindId());
        view.putString("TalEl", this.artifactData.talismanElementId());
        view.putInt("TalGrade", this.artifactData.talismanGradeOrdinal());
        view.putString("CustomName", this.customName);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        PillGrade[] grades = PillGrade.values();
        PillGrade g = grades[Math.clamp(view.getInt("Grade", 0), 0, grades.length - 1)];
        this.artifactData = new ArtifactData(
                g,
                view.getString("Element", ""),
                view.getInt("Purity", 50),
                view.getInt("MatTier", 1),
                view.getString("TalKind", ""),
                view.getString("TalEl", ""),
                view.getInt("TalGrade", 0)
        );
        this.customName = view.getString("CustomName", "");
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
