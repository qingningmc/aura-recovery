package com.qingning.aura_recovery.tea;

import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import org.jspecify.annotations.Nullable;

/**
 * 案头点茶盏方块实体：持久化并同步茶画、建盏釉色、茶末品种与品相，供客户端 3D 实时绘制雪沫茶百戏。
 */
public class PlacedTeaBowlBlockEntity extends BlockEntity {

    private WhiskedTeaData teaData = WhiskedTeaData.DEFAULT;
    private boolean suppressDropOnReplace = false;

    public PlacedTeaBowlBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PLACED_TEA_BOWL, pos, state);
    }

    public WhiskedTeaData getTeaData() {
        return this.teaData;
    }

    public void setTeaData(WhiskedTeaData data) {
        this.teaData = data != null ? data : WhiskedTeaData.DEFAULT;
        markDirty();
        if (this.world != null && !this.world.isClient()) {
            this.world.updateListeners(this.pos, getCachedState(), getCachedState(), 3);
        }
    }

    public void suppressDropOnReplace() {
        this.suppressDropOnReplace = true;
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        super.onBlockReplaced(pos, oldState);
        if (!this.suppressDropOnReplace && this.world != null && !this.world.isClient()) {
            this.suppressDropOnReplace = true;
            ItemStack drop = WhiskedTeaBowlItem.createStack(this.teaData);
            ItemScatterer.spawn(this.world, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, drop);
        }
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putString("BowlId", this.teaData.bowlId());
        view.putString("TeaId", this.teaData.teaId());
        view.putInt("Quality", this.teaData.quality());
        view.putString("ArtPixels", this.teaData.artPixels());
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        String bowl = view.getString("BowlId", TeaBowlStyle.BLACK.id());
        String tea = view.getString("TeaId", TeaVariety.BAMBOO_DEW.id());
        int quality = view.getInt("Quality", 2);
        String art = view.getString("ArtPixels", WhiskedTeaData.BLANK_ART);
        this.teaData = new WhiskedTeaData(bowl, tea, quality, art);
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
