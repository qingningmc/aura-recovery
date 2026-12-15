package com.qingning.aura_recovery.block.entity.custom;

import com.qingning.aura_recovery.alchemy.ModDataComponents;
import com.qingning.aura_recovery.artifact.HotBlankData;
import com.qingning.aura_recovery.block.custom.ForgingAnvilBlock;
import com.qingning.aura_recovery.block.entity.ModBlockEntities;
import com.qingning.aura_recovery.item.ModItems;
import com.qingning.aura_recovery.item.custom.HotSpiritBlankItem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;

/**
 * 锻灵砧方块实体：
 * <ul>
 *   <li>承载当前置于砧面上的赤热灵胚、飞剑或待赋灵原版武器（实时同步给客户端 3D 器胚渲染器与右侧预览 HUD）；</li>
 *   <li>维护当前发光的「会心一锻」灵纹热点区段 {@code hotspotZone}（0=锋, 1=脊, 2=柄），并缓慢散发余温。</li>
 * </ul>
 */
public class ForgingAnvilBlockEntity extends BlockEntity {

    private final DefaultedList<ItemStack> slot = DefaultedList.ofSize(1, ItemStack.EMPTY);
    private int hotspotZone = 0;

    public ForgingAnvilBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FORGING_ANVIL, pos, state);
    }

    public ItemStack getHeldItem() {
        return this.slot.get(0);
    }

    public int getHotspotZone() {
        return this.hotspotZone;
    }

    public void setHotspotZone(int zone) {
        this.hotspotZone = Math.clamp(zone, 0, 2);
        sync();
    }

    public void setHeldItem(ItemStack stack) {
        this.slot.set(0, stack);
        if (this.world != null) {
            this.hotspotZone = this.world.random.nextInt(3);
            BlockState state = this.world.getBlockState(this.pos);
            boolean hasItem = !stack.isEmpty();
            if (state.getBlock() instanceof ForgingAnvilBlock && state.get(ForgingAnvilBlock.HAS_ITEM) != hasItem) {
                this.world.setBlockState(this.pos, state.with(ForgingAnvilBlock.HAS_ITEM, hasItem), Block.NOTIFY_ALL);
            }
        }
        sync();
    }

    public void sync() {
        markDirty();
        if (this.world != null) {
            BlockState state = getCachedState();
            this.world.updateListeners(this.pos, state, state, Block.NOTIFY_LISTENERS);
        }
    }

    public static void tickServer(World world, BlockPos pos, BlockState state, ForgingAnvilBlockEntity anvil) {
        if (!(world instanceof ServerWorld sw)) {
            return;
        }
        // 每 3 秒（60 tick）自然降温 1 度，节奏舒缓，方便玩家从容观察侧屏与锻打
        if (sw.getTime() % 60 != 0) {
            return;
        }
        ItemStack held = anvil.getHeldItem();
        if (!held.isOf(ModItems.HOT_SPIRIT_BLANK)) {
            return;
        }
        HotBlankData data = HotSpiritBlankItem.getData(held);
        if (data.temperature() > 0) {
            held.set(ModDataComponents.HOT_BLANK_DATA, data.cooledBy(1));
            anvil.sync();
        }
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        super.onBlockReplaced(pos, oldState);
        if (this.world != null && !this.world.isClient()) {
            ItemStack held = this.slot.get(0);
            if (!held.isEmpty()) {
                this.slot.set(0, ItemStack.EMPTY);
                ItemScatterer.spawn(this.world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, held);
            }
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        this.slot.clear();
        Inventories.readData(view, this.slot);
        this.hotspotZone = Math.clamp(view.getInt("HotspotZone", 0), 0, 2);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        Inventories.writeData(view, this.slot);
        view.putInt("HotspotZone", this.hotspotZone);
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
