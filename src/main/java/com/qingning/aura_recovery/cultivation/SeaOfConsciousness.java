package com.qingning.aura_recovery.cultivation;

import com.mojang.serialization.Codec;
import com.qingning.aura_recovery.Aura_Recovery;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.Set;

/**
 * 识海（本命空间）：一个独立维度，虚空生成器 + 一块随境界扩大的平台。
 *
 * <p>v1 的取舍（都写在注释里，方便以后升级）：
 * <ul>
 *   <li>维度用数据包定义：{@code dimension_type/sea_of_consciousness.json}（照抄原版 overworld，
 *       只改 min_y/height/logical_height 做成 0..256 的紧凑空间）
 *       与 {@code dimension/sea_of_consciousness.json}（minecraft:flat + the_void 空世界）。</li>
 *   <li>"空间随境界扩大"在 v1 里表现为<b>平台的半径</b>：每次进入时按
 *       {@link CultivationStage#seaRadius()} 把圆盘补到该半径（已有方块不动，所以玩家的建筑不会被覆盖）。</li>
 *   <li>v1 平台半径封顶 {@link #MAX_PLATFORM_RADIUS}（一次进入最多铺约 1.6 万格，避免卡顿）；
 *       真正"无限扩张且按境界限制边界"要等 v2 的自定义区块生成器。</li>
 * </ul>
 */
public final class SeaOfConsciousness {

    private SeaOfConsciousness() {
    }

    /** 识海维度。与 data/aura_recovery/dimension/sea_of_consciousness.json 里的文件名一致。 */
    public static final RegistryKey<World> KEY =
            RegistryKey.of(RegistryKeys.WORLD, Identifier.of(Aura_Recovery.MOD_ID, "sea_of_consciousness"));

    /** 平台所在高度（维度 min_y = 0，所以落在 0..256 内）。 */
    public static final int FLOOR_Y = 62;

    /** 平台材质（想换风格只改这一行）。 */
    private static final BlockState FLOOR_BLOCK = Blocks.SMOOTH_QUARTZ.getDefaultState();

    /** v1 平台半径上限。 */
    public static final double MAX_PLATFORM_RADIUS = 48.0;

    /** 出生点周围至少保证这个半径是实的，避免掉进虚空。 */
    private static final int SPAWN_RADIUS = 4;

    /** 进入识海前的位置（x, y, z, yaw, pitch），离开时回到原地。 */
    public static final AttachmentType<List<Double>> RETURN_POSITION = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "sea_return_position"),
            builder -> builder.persistent(Codec.DOUBLE.listOf()).copyOnDeath());

    /** 进入识海前所在的维度 ID（如 minecraft:overworld / minecraft:the_nether）。 */
    public static final AttachmentType<String> RETURN_DIMENSION = AttachmentRegistry.create(
            Identifier.of(Aura_Recovery.MOD_ID, "sea_return_dimension"),
            builder -> builder.persistent(Codec.STRING).copyOnDeath());

    /**
     * 在 mod 初始化（common 侧）时调用：Fabric 要求附加数据在 init 阶段注册。
     *
     * <p>注意：这里是<b>服务端/公共</b>类，绝对不能出现任何客户端代码（按键、渲染、MinecraftClient）。
     * 进出识海的按键在 {@code cultivation/client/SeaKeybind}，发包后由
     * {@link CultivationNetwork#registerServerReceivers()} 在本类里执行传送。
     */
    public static void register() {
    }


    /** 是否已开辟识海（筑基及以上）。 */
    public static boolean isUnlocked(PlayerEntity player) {
        return CultivationData.stage(player).ordinal() >= CultivationStage.FOUNDATION_ESTABLISHMENT.ordinal();
    }

    /** 玩家当前是否在识海里。 */
    public static boolean isInside(PlayerEntity player) {
        return player.getEntityWorld().getRegistryKey().equals(KEY);
    }

    /** @return true = 已进入识海；false = 维度未加载（调用方负责提示） */
    public static boolean enter(ServerPlayerEntity player) {
        // ServerPlayerEntity#getEntityWorld() 的返回类型被收窄成 ServerWorld（1.21.11 的协变覆盖）
        MinecraftServer server = player.getEntityWorld().getServer();
        ServerWorld sea = server.getWorld(KEY);
        if (sea == null) {
            return false;
        }
        if (!isInside(player)) {
            player.setAttached(RETURN_POSITION, List.of(
                    player.getX(), player.getY(), player.getZ(),
                    (double) player.getYaw(), (double) player.getPitch()));
            player.setAttached(RETURN_DIMENSION,
                    player.getEntityWorld().getRegistryKey().getValue().toString());
        }
        ensureSpace(sea, CultivationData.stage(player));
        // y 取平台上一格，避免卡在方块里
        player.teleport(sea, 0.5, FLOOR_Y + 1, 0.5, Set.<PositionFlag>of(), player.getYaw(), player.getPitch(), false);
        return true;
    }

    /** @return true = 已离开识海；false = 找不到目标维度 */
    public static boolean leave(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        ServerWorld targetWorld = resolveReturnWorld(server, player.getAttached(RETURN_DIMENSION));
        if (targetWorld == null) {
            return false;
        }
        List<Double> back = player.getAttached(RETURN_POSITION);
        double x;
        double y;
        double z;
        float yaw = player.getYaw();
        float pitch = player.getPitch();
        if (back != null && back.size() >= 5) {
            x = back.get(0);
            y = back.get(1);
            z = back.get(2);
            yaw = back.get(3).floatValue();
            pitch = back.get(4).floatValue();
        } else {
            // 理论上不会发生（进识海时一定会记录返回点）：直接以当前坐标落回目标维度
            x = player.getX();
            y = player.getY();
            z = player.getZ();
        }
        player.teleport(targetWorld, x, y, z, Set.<PositionFlag>of(), yaw, pitch, false);
        return true;
    }

    private static ServerWorld resolveReturnWorld(MinecraftServer server, String dimId) {
        if (dimId != null) {
            Identifier id = Identifier.tryParse(dimId);
            if (id != null) {
                RegistryKey<World> key = RegistryKey.of(RegistryKeys.WORLD, id);
                if (!key.equals(KEY)) {
                    ServerWorld world = server.getWorld(key);
                    if (world != null) {
                        return world;
                    }
                }
            }
        }
        return server.getWorld(World.OVERWORLD);
    }

    /**
     * 构建识海空间：<b>方形</b>底面 + 四周屏障墙 + 屏障天花板（只填空气，不覆盖玩家的建筑）。
     * 尺寸来自当前境界：半边长 {@link CultivationStage#seaRadius()}，高度 {@link CultivationStage#seaHeight()}。
     * 境界提升扩容时，会先清除旧境界残留在新空间内部的屏障墙与旧天花板。
     */
    private static void ensureSpace(ServerWorld sea, CultivationStage stage) {
        int half = halfSize(stage);
        int height = boxHeight(stage);
        BlockPos.Mutable pos = new BlockPos.Mutable();

        // 清除更低境界遗留在当前空间内部的旧屏障墙/旧顶盖
        clearInnerBarriers(sea, pos, stage, half, height);

        // 方形底面
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                pos.set(x, FLOOR_Y, z);
                if (sea.isAir(pos)) {
                    sea.setBlockState(pos, FLOOR_BLOCK, Block.NOTIFY_LISTENERS);
                }
            }
        }

        // 四周屏障墙（沿四条边遍历，不扫整个方形）+ 顶盖
        BlockState barrier = Blocks.BARRIER.getDefaultState();
        for (int y = FLOOR_Y + 1; y <= FLOOR_Y + height; y++) {
            for (int i = -half; i <= half; i++) {
                setBarrier(sea, pos, i, y, -half, barrier);
                setBarrier(sea, pos, i, y, half, barrier);
                setBarrier(sea, pos, -half, y, i, barrier);
                setBarrier(sea, pos, half, y, i, barrier);
            }
            if (y == FLOOR_Y + height) {
                for (int x = -half; x <= half; x++) {
                    for (int z = -half; z <= half; z++) {
                        setBarrier(sea, pos, x, y, z, barrier);
                    }
                }
            }
        }
    }

    private static void clearInnerBarriers(ServerWorld sea, BlockPos.Mutable pos, CultivationStage current, int newHalf, int newHeight) {
        BlockState air = Blocks.AIR.getDefaultState();
        for (CultivationStage prev : CultivationStage.values()) {
            if (prev.ordinal() >= current.ordinal() || prev.seaRadius() <= 0.0) {
                continue;
            }
            int prevHalf = halfSize(prev);
            int prevHeight = boxHeight(prev);
            if (prevHalf < newHalf) {
                for (int y = FLOOR_Y + 1; y <= FLOOR_Y + prevHeight; y++) {
                    if (y >= FLOOR_Y + newHeight) {
                        continue;
                    }
                    for (int i = -prevHalf; i <= prevHalf; i++) {
                        clearBarrier(sea, pos, i, y, -prevHalf, air);
                        clearBarrier(sea, pos, i, y, prevHalf, air);
                        clearBarrier(sea, pos, -prevHalf, y, i, air);
                        clearBarrier(sea, pos, prevHalf, y, i, air);
                    }
                }
            }
            if (prevHeight < newHeight) {
                int y = FLOOR_Y + prevHeight;
                int limit = Math.min(prevHalf, newHalf - 1);
                for (int x = -limit; x <= limit; x++) {
                    for (int z = -limit; z <= limit; z++) {
                        clearBarrier(sea, pos, x, y, z, air);
                    }
                }
            }
        }
    }

    private static void clearBarrier(ServerWorld sea, BlockPos.Mutable pos, int x, int y, int z, BlockState air) {
        pos.set(x, y, z);
        if (sea.getBlockState(pos).isOf(Blocks.BARRIER)) {
            sea.setBlockState(pos, air, Block.NOTIFY_LISTENERS);
        }
    }

    private static void setBarrier(ServerWorld sea, BlockPos.Mutable pos, int x, int y, int z, BlockState barrier) {
        pos.set(x, y, z);
        if (sea.isAir(pos)) {
            sea.setBlockState(pos, barrier, Block.NOTIFY_LISTENERS);
        }
    }

    private static int halfSize(CultivationStage stage) {
        return (int) Math.max(SPAWN_RADIUS, Math.min(MAX_PLATFORM_RADIUS, stage.seaRadius()));
    }

    private static int boxHeight(CultivationStage stage) {
        return (int) Math.max(4.0, stage.seaHeight());
    }

    /**
     * 越界保护：屏障只挡走路/飞行，传送和末影珍珠仍可能跑出去。
     * 这里每秒检查一次，一旦玩家在识海里却处于空间之外（或掉下平台），就拉回平台中心。
     */
    public static void enforceBoundary(ServerPlayerEntity player) {
        if (!isInside(player)) {
            return;
        }
        CultivationStage stage = CultivationData.stage(player);
        int half = halfSize(stage);
        int height = boxHeight(stage);
        boolean outside = Math.abs(player.getX()) > half + 0.5
                || Math.abs(player.getZ()) > half + 0.5
                || player.getY() < FLOOR_Y + 1
                || player.getY() > FLOOR_Y + height;
        if (!outside) {
            return;
        }
        player.teleport(player.getEntityWorld(), 0.5, FLOOR_Y + 1, 0.5,
                Set.<PositionFlag>of(), player.getYaw(), player.getPitch(), false);
        player.sendMessage(Text.translatable("cultivation.sea.boundary"), true);
    }
}
