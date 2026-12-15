package com.qingning.aura_recovery.screen;

import com.qingning.aura_recovery.artifact.ArtifactPoseType;
import com.qingning.aura_recovery.artifact.PlayerArtifactPoseManager;
import com.qingning.aura_recovery.client.vfx.MeditationWorldStoneRenderer;
import com.qingning.aura_recovery.cultivation.CultivationData;
import com.qingning.aura_recovery.cultivation.CultivationProgression;
import com.qingning.aura_recovery.cultivation.CultivationStage;
import com.qingning.aura_recovery.cultivation.CultivationStats;
import com.qingning.aura_recovery.cultivation.CultivationTechniques;
import com.qingning.aura_recovery.cultivation.SubRealm;
import com.qingning.aura_recovery.cultivation.TechniqueMastery;
import com.qingning.aura_recovery.cultivation.client.MeditationCameraController;
import com.qingning.aura_recovery.item.custom.SpiritStoneItem;
import com.qingning.aura_recovery.network.MeditationPulsePayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * 打坐内观 · 无窗口贴身经脉界面（Diegetic World-Anchored HUD）：
 * <ul>
 *   <li>打开时平滑切入「第二人称正面内观机位」，跳过原版黑屏遮罩与高斯模糊，彻底废除传统灰色窗口与背包方格；</li>
 *   <li>以盘膝入定的玩家丹田 3D 坐标为圆心投影绘制半透明水墨鎏金「丹田周天经脉环」与【丹田金印】，
 *       按 {@code Space} 或点击【丹田金印】触发周天运转；</li>
 *   <li>玩家左膝外侧、右膝外侧、身前下方悬浮三枚古篆阵眼灵圈（与 3D 世界悬浮灵石联动），
 *       左键点击阵眼弹出极简灵石浮签一键装填，右键阵眼一键取回背包；</li>
 *   <li>支持空白处鼠标拖拽环视观赏、滚轮缩放景别，按 {@code Esc} 或 {@code Z} 丝滑收功。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class MeditationScreen extends HandledScreen<MeditationScreenHandler> {

    private static final String[] NODE_GLYPHS = {"天", "地", "人"};
    private static final int NODE_RADIUS = 16;
    private static final int DANTIAN_SEAL_RADIUS = 16;
    private static final float RING_RX = 76.0F;
    private static final float RING_RY = 48.0F;

    private long startMs;
    private int combo = 0;
    private Text feedbackText = null;
    private int feedbackColor = 0xFF6FE8D0;
    private long feedbackUntilMs = 0L;
    private long lastAttemptMs = 0L;

    // 丹田命中涟漪动效
    private long rippleStartMs = 0L;
    private int rippleColor = 0xFFFFDF7A;
    private boolean ripplePerfect = false;

    // 极简纳戒选石浮签状态（-1 表示收起，0..2 表示正为该阵眼选石）
    private int pickerForSlot = -1;
    private final List<PickerEntry> pickerEntries = new ArrayList<>();
    private int pickerX = 0;
    private int pickerY = 0;
    private int pickerW = 0;
    private int pickerH = 0;

    // 相机环视拖拽状态
    private boolean draggingCamera = false;

    // 每帧缓存的锚点屏幕坐标
    private float dantianX = 0.0F;
    private float dantianY = 0.0F;
    private final float[] nodeXs = new float[MeditationScreenHandler.STONE_SLOTS];
    private final float[] nodeYs = new float[MeditationScreenHandler.STONE_SLOTS];

    // 右下角小巧「纳戒选石」快捷印记区域
    private int quickPickerX = 0;
    private int quickPickerY = 0;
    private int quickPickerW = 66;
    private int quickPickerH = 18;

    private record PickerEntry(int handlerSlotIndex, ItemStack stack, int x, int y) {
    }

    public MeditationScreen(MeditationScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        this.backgroundWidth = 0;
        this.backgroundHeight = 0;
    }

    @Override
    protected void init() {
        super.init();
        this.startMs = Util.getMeasuringTimeMs();
        this.quickPickerX = this.width - this.quickPickerW - 16;
        this.quickPickerY = this.height - 34;

        if (this.client != null && this.client.player != null) {
            MeditationCameraController.activate(this.client.player);
            PlayerArtifactPoseManager.updateClientPose(
                    this.client.player.getId(), ArtifactPoseType.MEDITATING, 40);
        }
    }

    @Override
    public void removed() {
        super.removed();
        MeditationCameraController.deactivate();
        if (this.client != null && this.client.player != null) {
            PlayerArtifactPoseManager.ActivePose cur =
                    PlayerArtifactPoseManager.getClientPose(this.client.player.getId());
            if (cur != null && cur.pose() == ArtifactPoseType.MEDITATING) {
                PlayerArtifactPoseManager.updateClientPose(
                        this.client.player.getId(), ArtifactPoseType.NONE, 0);
            }
        }
    }

    /** 彻底跳过原版深黑遮罩与背景高斯模糊，完整呈现正面盘膝入定实景！ */
    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    protected void drawBackground(DrawContext context, float deltaTicks, int mouseX, int mouseY) {
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
    }

    /** 灵气珠当前所处的椭圆轨道角度（弧度，底部正中 PI/2 为【丹田金印】命中核心）。 */
    private double currentOrbAngle() {
        double sec = (Util.getMeasuringTimeMs() - this.startMs) / 1000.0;
        double angularSpeed = 2.05 + Math.min(1.45, this.combo * 0.14);
        return (sec * angularSpeed) % (Math.PI * 2.0);
    }

    /** 灵气珠距【丹田金印】(PI/2) 的归一化偏差（0 = 完美正中，1 = 处于对侧顶点）。 */
    private double orbNormalizedError() {
        double ang = currentOrbAngle();
        double diff = ang - (Math.PI * 0.5);
        while (diff > Math.PI) diff -= Math.PI * 2.0;
        while (diff < -Math.PI) diff += Math.PI * 2.0;
        return Math.abs(diff) / Math.PI;
    }

    private void triggerPulse() {
        long now = Util.getMeasuringTimeMs();
        if (now - this.lastAttemptMs < 450L) {
            return;
        }
        this.lastAttemptMs = now;

        double err = orbNormalizedError();
        if (err <= 0.085) {
            this.combo++;
            this.feedbackText = Text.translatable("screen.aura_recovery.meditation.perfect", this.combo);
            this.feedbackColor = 0xFFFFDF7A;
            this.feedbackUntilMs = now + 1150L;
            this.rippleStartMs = now;
            this.rippleColor = 0xFFFFDF7A;
            this.ripplePerfect = true;
            if (this.client != null && this.client.player != null) {
                PlayerArtifactPoseManager.updateClientPose(
                        this.client.player.getId(), ArtifactPoseType.MEDITATING, 40);
            }
            if (ClientPlayNetworking.canSend(MeditationPulsePayload.ID)) {
                ClientPlayNetworking.send(new MeditationPulsePayload(2));
            }
        } else if (err <= 0.21) {
            this.combo++;
            this.feedbackText = Text.translatable("screen.aura_recovery.meditation.good", this.combo);
            this.feedbackColor = 0xFF6FE8D0;
            this.feedbackUntilMs = now + 950L;
            this.rippleStartMs = now;
            this.rippleColor = 0xFF56D8C0;
            this.ripplePerfect = false;
            if (this.client != null && this.client.player != null) {
                PlayerArtifactPoseManager.updateClientPose(
                        this.client.player.getId(), ArtifactPoseType.MEDITATING, 40);
            }
            if (ClientPlayNetworking.canSend(MeditationPulsePayload.ID)) {
                ClientPlayNetworking.send(new MeditationPulsePayload(1));
            }
        } else {
            this.combo = 0;
            this.feedbackText = Text.translatable("screen.aura_recovery.meditation.miss");
            this.feedbackColor = 0xFFE86A60;
            this.feedbackUntilMs = now + 800L;
        }
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_SPACE) {
            triggerPulse();
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_Z) {
            this.close();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();

        // 1. 若极简灵石浮签处于展开状态，优先处理浮签点击
        if (this.pickerForSlot >= 0) {
            if (click.button() == 0) {
                for (PickerEntry entry : this.pickerEntries) {
                    if (mx >= entry.x && mx <= entry.x + 18 && my >= entry.y && my <= entry.y + 18) {
                        equipStoneFromInventory(entry.handlerSlotIndex, this.pickerForSlot);
                        this.pickerForSlot = -1;
                        return true;
                    }
                }
            }
            // 点到浮签外部时收起浮签，但不阻断后续阵眼/拖拽判定
            if (mx < this.pickerX || mx > this.pickerX + this.pickerW
                    || my < this.pickerY || my > this.pickerY + this.pickerH) {
                this.pickerForSlot = -1;
            } else {
                return true;
            }
        }

        // 2. 检测三才悬浮灵石阵眼（左键呼出浮签装填，右键一键取回背包）
        for (int i = 0; i < MeditationScreenHandler.STONE_SLOTS; i++) {
            double dx = mx - this.nodeXs[i];
            double dy = my - this.nodeYs[i];
            if (dx * dx + dy * dy <= (NODE_RADIUS + 4) * (NODE_RADIUS + 4)) {
                if (click.button() == 1) {
                    removeStoneToInventory(i);
                    return true;
                }
                if (click.button() == 0) {
                    openStonePicker(i);
                    return true;
                }
            }
        }

        // 3. 右下角「纳戒选石」快捷印记
        if (click.button() == 0
                && mx >= this.quickPickerX && mx <= this.quickPickerX + this.quickPickerW
                && my >= this.quickPickerY && my <= this.quickPickerY + this.quickPickerH) {
            int target = findFirstEmptyStoneSlot();
            openStonePicker(target >= 0 ? target : 0);
            return true;
        }

        // 4. 点击【丹田金印】（或经脉环底部印记处）直接触发周天运转判定！
        if (click.button() == 0) {
            float sealX = this.dantianX;
            float sealY = this.dantianY + RING_RY;
            double dSeal = Math.hypot(mx - sealX, my - sealY);
            double dCore = Math.hypot(mx - this.dantianX, my - this.dantianY);
            if (dSeal <= DANTIAN_SEAL_RADIUS + 8 || dCore <= 22.0) {
                if (this.client != null && this.client.player != null) {
                    this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.35F);
                }
                triggerPulse();
                return true;
            }
        }

        // 5. 其余空白处按下左/右键进入环视拖拽
        if (click.button() == 0 || click.button() == 1) {
            this.draggingCamera = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (this.draggingCamera) {
            MeditationCameraController.onMouseDrag(offsetX, offsetY);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(Click click) {
        this.draggingCamera = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        MeditationCameraController.onMouseScroll(verticalAmount);
        return true;
    }

    private int findFirstEmptyStoneSlot() {
        for (int i = 0; i < MeditationScreenHandler.STONE_SLOTS; i++) {
            if (this.handler.stoneInventory().getStack(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    private void openStonePicker(int stoneSlot) {
        this.pickerForSlot = stoneSlot;
        rebuildPickerEntries();
        if (this.client != null && this.client.player != null) {
            this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.25F);
        }
    }

    private void rebuildPickerEntries() {
        this.pickerEntries.clear();
        List<Integer> matchingSlots = new ArrayList<>();
        for (int idx = MeditationScreenHandler.STONE_SLOTS; idx < this.handler.slots.size(); idx++) {
            Slot s = this.handler.slots.get(idx);
            if (s.hasStack() && s.getStack().getItem() instanceof SpiritStoneItem) {
                matchingSlots.add(idx);
            }
        }

        int count = matchingSlots.size();
        int cols = Math.max(1, Math.min(6, count));
        int rows = Math.max(1, (count + cols - 1) / cols);
        this.pickerW = Math.max(92, cols * 20 + 12);
        this.pickerH = (count == 0 ? 28 : rows * 20 + 22);

        int anchorX = Math.round(this.nodeXs[Math.clamp(this.pickerForSlot, 0, 2)]);
        int anchorY = Math.round(this.nodeYs[Math.clamp(this.pickerForSlot, 0, 2)]);
        this.pickerX = MathHelper.clamp(anchorX - this.pickerW / 2, 10, this.width - this.pickerW - 10);
        this.pickerY = anchorY - this.pickerH - NODE_RADIUS - 8;
        if (this.pickerY < 10) {
            this.pickerY = Math.min(this.height - this.pickerH - 10, anchorY + NODE_RADIUS + 8);
        }

        for (int i = 0; i < count; i++) {
            int slotIdx = matchingSlots.get(i);
            int col = i % cols;
            int row = i / cols;
            int ix = this.pickerX + 6 + col * 20;
            int iy = this.pickerY + 16 + row * 20;
            this.pickerEntries.add(new PickerEntry(slotIdx, this.handler.slots.get(slotIdx).getStack(), ix, iy));
        }
    }

    /** 通过原版容器 clickSlot 将背包中的灵石安全装入目标阵眼（支持替换已有灵石）。 */
    private void equipStoneFromInventory(int invHandlerSlot, int stoneSlot) {
        if (this.client == null || this.client.interactionManager == null || this.client.player == null) {
            return;
        }
        int syncId = this.handler.syncId;
        this.client.interactionManager.clickSlot(syncId, invHandlerSlot, 0, SlotActionType.PICKUP, this.client.player);
        this.client.interactionManager.clickSlot(syncId, stoneSlot, 0, SlotActionType.PICKUP, this.client.player);
        // 若原阵眼已有不同灵石，将换下来的旧灵石放回原背包槽
        if (!this.handler.getCursorStack().isEmpty()) {
            this.client.interactionManager.clickSlot(syncId, invHandlerSlot, 0, SlotActionType.PICKUP, this.client.player);
        }
        this.client.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.5F, 1.55F);
    }

    /** 右键阵眼：一键将灵石取回玩家背包。 */
    private void removeStoneToInventory(int stoneSlot) {
        if (this.client == null || this.client.interactionManager == null || this.client.player == null) {
            return;
        }
        if (this.handler.stoneInventory().getStack(stoneSlot).isEmpty()) {
            return;
        }
        this.client.interactionManager.clickSlot(
                this.handler.syncId, stoneSlot, 0, SlotActionType.QUICK_MOVE, this.client.player);
        this.client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 0.9F);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        ClientPlayerEntity player = this.client == null ? null : this.client.player;
        if (player == null) {
            return;
        }
        long now = Util.getMeasuringTimeMs();
        float timeSec = now / 1000.0F;

        updateWorldProjectedAnchors(player, timeSec);

        // 1. 角落留白水墨题跋（功法、熟练度、修为/灵气细线进度）
        drawCornerInkCalligraphy(context, player);

        // 2. 贴合角色丹田的「周天经脉环」+ 灵气珠 + 【丹田金印】
        drawDantianMeridianRing(context, mouseX, mouseY, now, timeSec);

        // 3. 身周三才悬浮灵石阵眼灵圈（左膝外侧、右膝外侧、身前下方）
        drawSpiritStoneNodes(context, mouseX, mouseY, timeSec);

        // 4. 极简「纳戒选石」弹出浮签（仅在点击阵眼时轻巧展开）
        if (this.pickerForSlot >= 0) {
            rebuildPickerEntries();
            drawStonePickerPopup(context, mouseX, mouseY);
        }

        // 5. 右下角小巧「纳戒选石」印记与底部雅致操作提示
        drawBottomHintsAndQuickPicker(context, mouseX, mouseY);
    }

    private void updateWorldProjectedAnchors(ClientPlayerEntity player, float timeSec) {
        Vec3d dantianWorld = MeditationCameraController.getDantianWorldPos(player);
        float[] dProj = MeditationCameraController.projectToScreen(dantianWorld, this.width, this.height);
        if (dProj != null) {
            this.dantianX = MathHelper.clamp(dProj[0], 110.0F, this.width - 110.0F);
            this.dantianY = MathHelper.clamp(dProj[1], 80.0F, this.height - 95.0F);
        } else {
            this.dantianX = this.width * 0.5F;
            this.dantianY = this.height * 0.52F;
        }

        for (int i = 0; i < MeditationScreenHandler.STONE_SLOTS; i++) {
            Vec3d stoneWorld = MeditationCameraController.getSpiritStoneWorldPos(player, i, timeSec);
            float[] sProj = MeditationCameraController.projectToScreen(stoneWorld, this.width, this.height);
            if (sProj != null) {
                this.nodeXs[i] = MathHelper.clamp(sProj[0], 28.0F, this.width - 28.0F);
                this.nodeYs[i] = MathHelper.clamp(sProj[1], 36.0F, this.height - 46.0F);
            } else {
                // 安全兜底三才坐标
                this.nodeXs[i] = this.dantianX + (i == 0 ? -110.0F : (i == 1 ? 110.0F : 0.0F));
                this.nodeYs[i] = this.dantianY + (i == 2 ? 78.0F : 32.0F);
            }
        }
    }

    private void drawCornerInkCalligraphy(DrawContext context, ClientPlayerEntity player) {
        int lx = 16;
        int ly = 14;

        String activeId = CultivationData.activeTechnique(player);
        var techOpt = CultivationTechniques.findByString(activeId);
        Text header = techOpt.map(t -> {
            TechniqueMastery m = CultivationData.techniqueMastery(player, activeId);
            return (Text) Text.translatable("screen.aura_recovery.meditation.active_tech",
                    Text.translatable(t.translationKey()), Text.translatable(m.translationKey()));
        }).orElseGet(() -> Text.translatable("screen.aura_recovery.meditation.no_tech"));

        int techColor = 0xFF000000 | getActiveTechniqueColor();
        context.drawTextWithShadow(this.textRenderer, header, lx, ly, 0xFFF5E6C4);

        // 境界 + 修为细线进度
        CultivationStage stage = CultivationData.stage(player);
        SubRealm subRealm = CultivationData.subRealm(player);
        double realmVal = CultivationStats.realmOf(player);
        double cap = Math.max(1.0, CultivationProgression.subRealmCap(stage, subRealm));
        float realmFrac = (float) MathHelper.clamp(realmVal / cap, 0.0, 1.0);

        int roots = CultivationData.spiritRoots(player);
        double qi = CultivationData.qi(player);
        double maxQi = Math.max(1.0, CultivationProgression.maxQi(stage, subRealm, roots));
        float qiFrac = (float) MathHelper.clamp(qi / maxQi, 0.0, 1.0);

        int barW = 128;
        // 修为鎏金细线
        int ry = ly + 15;
        context.fill(lx, ry, lx + barW, ry + 2, 0x55181410);
        context.fill(lx, ry, lx + Math.round(barW * realmFrac), ry + 2, 0xFFE8C468);
        context.drawTextWithShadow(this.textRenderer,
                Text.literal(String.format("修为 %.0f / %.0f", realmVal, cap)),
                lx, ry + 5, 0xFFD9C7A3);

        // 灵气青玉细线
        int qy = ry + 18;
        context.fill(lx, qy, lx + barW, qy + 2, 0x55181410);
        context.fill(lx, qy, lx + Math.round(barW * qiFrac), qy + 2, techColor);
        context.drawTextWithShadow(this.textRenderer,
                Text.literal(String.format("灵气 %.0f / %.0f", qi, maxQi)),
                lx, qy + 5, 0xFFAEECE2);
    }

    private void drawDantianMeridianRing(DrawContext context, int mouseX, int mouseY, long now, float timeSec) {
        int cx = Math.round(this.dantianX);
        int cy = Math.round(this.dantianY);
        int techRgb = getActiveTechniqueColor();

        // 1. 半透明水墨鎏金周天椭圆经脉环（72 段点绘构成极轻盈细腻的仙侠气脉线）
        int steps = 72;
        for (int i = 0; i < steps; i++) {
            double ang = (i / (double) steps) * Math.PI * 2.0;
            int px = Math.round(cx + (float) Math.cos(ang) * RING_RX);
            int py = Math.round(cy + (float) Math.sin(ang) * RING_RY);

            // 计算该点距底部【丹田金印】(PI/2) 的归一化距离，高亮气海区与丹田金心区
            double diff = ang - (Math.PI * 0.5);
            while (diff > Math.PI) diff -= Math.PI * 2.0;
            while (diff < -Math.PI) diff += Math.PI * 2.0;
            double norm = Math.abs(diff) / Math.PI;

            if (norm <= 0.085) {
                // 丹田完美鎏金段（3px 加厚微光）
                context.fill(px - 1, py - 1, px + 2, py + 2, 0xDDFFE07A);
            } else if (norm <= 0.21) {
                // 青玉气海命中区（2px）
                context.fill(px - 1, py - 1, px + 1, py + 1, 0xBB4BD8BE);
            } else {
                // 其余周天经脉细线（清雅半透墨金）
                int pulseA = 72 + Math.round(24.0F * MathHelper.sin(timeSec * 2.5F + i * 0.25F));
                context.fill(px, py, px + 1, py + 1, (pulseA << 24) | 0xD8C49A);
            }
        }

        // 2. 底部【丹田金印】核心按钮（贴合玩家小腹下方周天交汇点）
        int sealX = cx;
        int sealY = Math.round(cy + RING_RY);
        boolean sealHovered = Math.hypot(mouseX - sealX, mouseY - sealY) <= DANTIAN_SEAL_RADIUS + 6;
        float breathe = 0.85F + 0.15F * MathHelper.sin(timeSec * 3.2F);

        // 命中瞬间向外绽放的双层涟漪圈
        long rippleElapsed = now - this.rippleStartMs;
        if (this.rippleStartMs > 0 && rippleElapsed < 520L) {
            float rf = rippleElapsed / 520.0F;
            float r1 = DANTIAN_SEAL_RADIUS + rf * (this.ripplePerfect ? 38.0F : 24.0F);
            int a1 = MathHelper.clamp(Math.round((1.0F - rf) * 210.0F), 0, 255);
            drawCircleOutline(context, sealX, sealY, r1, (a1 << 24) | (this.rippleColor & 0xFFFFFF), 32);
            if (this.ripplePerfect && rf > 0.15F) {
                float r2 = DANTIAN_SEAL_RADIUS + (rf - 0.15F) * 26.0F;
                int a2 = MathHelper.clamp(Math.round((1.0F - rf) * 165.0F), 0, 255);
                drawCircleOutline(context, sealX, sealY, r2, (a2 << 24) | 0xFFF7D0, 24);
            }
        }

        int outerRimColor = sealHovered ? 0xEEFFE68A : (Math.round(180 * breathe) << 24 | 0xD8B45A);
        int innerFillColor = sealHovered ? 0x66403014 : 0x441B1610;
        drawSoftDisk(context, sealX, sealY, DANTIAN_SEAL_RADIUS - 2, innerFillColor);
        drawCircleOutline(context, sealX, sealY, DANTIAN_SEAL_RADIUS, outerRimColor, 28);
        drawCircleOutline(context, sealX, sealY, DANTIAN_SEAL_RADIUS - 4, 0xAA56D6BE, 20);

        Text sealGlyph = Text.literal("丹");
        int gw = this.textRenderer.getWidth(sealGlyph);
        context.drawTextWithShadow(this.textRenderer, sealGlyph, sealX - gw / 2, sealY - 4,
                sealHovered ? 0xFFFFF2B0 : 0xFFEAD088);

        // 3. 沿经脉环丝滑流转的「灵气珠」+ 短拖尾
        double orbAng = currentOrbAngle();
        for (int t = 4; t >= 1; t--) {
            double tailAng = orbAng - t * 0.085;
            int tx = Math.round(cx + (float) Math.cos(tailAng) * RING_RX);
            int ty = Math.round(cy + (float) Math.sin(tailAng) * RING_RY);
            int ta = 35 + (5 - t) * 28;
            context.fill(tx - 1, ty - 1, tx + 2, ty + 2, (ta << 24) | techRgb);
        }
        int orbX = Math.round(cx + (float) Math.cos(orbAng) * RING_RX);
        int orbY = Math.round(cy + (float) Math.sin(orbAng) * RING_RY);
        context.fill(orbX - 3, orbY - 3, orbX + 4, orbY + 4, 0x88FFF6DC);
        context.fill(orbX - 2, orbY - 2, orbX + 3, orbY + 3, 0xFF000000 | techRgb);
        context.fill(orbX - 1, orbY - 1, orbX + 2, orbY + 2, 0xFFFFFFFF);

        // 4. 周天命中水墨浮动反馈文字（位于经脉环上方留白处）
        if (this.feedbackText != null && now < this.feedbackUntilMs) {
            int fw = this.textRenderer.getWidth(this.feedbackText);
            context.drawTextWithShadow(this.textRenderer, this.feedbackText,
                    cx - fw / 2, Math.round(cy - RING_RY) - 18, this.feedbackColor);
        }
    }

    private void drawSpiritStoneNodes(DrawContext context, int mouseX, int mouseY, float timeSec) {
        ItemStack hoveredTooltipStack = ItemStack.EMPTY;

        for (int i = 0; i < MeditationScreenHandler.STONE_SLOTS; i++) {
            int nx = Math.round(this.nodeXs[i]);
            int ny = Math.round(this.nodeYs[i]);
            ItemStack stack = this.handler.stoneInventory().getStack(i);
            boolean hasStone = !stack.isEmpty() && stack.getItem() instanceof SpiritStoneItem;
            boolean hovered = Math.hypot(mouseX - nx, mouseY - ny) <= NODE_RADIUS + 4;
            boolean selected = (this.pickerForSlot == i);

            int ringRgb = 0xC8B286;
            if (hasStone) {
                ringRgb = MeditationWorldStoneRenderer.resolveStoneColor(stack, (SpiritStoneItem) stack.getItem());
            }

            // 精致半透明古篆阵眼灵圈（无死板方框）
            drawSoftDisk(context, nx, ny, NODE_RADIUS - 2, hovered || selected ? 0x55221E18 : 0x38141210);
            int rimAlpha = (hovered || selected) ? 0xEE : (hasStone ? 0xCC : 0x88);
            drawCircleOutline(context, nx, ny, NODE_RADIUS, (rimAlpha << 24) | ringRgb, 28);

            // 有灵石时在外环绘制脉动灵韵弧度条
            if (hasStone) {
                float spinOffset = timeSec * 1.4F + i * 2.0F;
                float arcRatio = MathHelper.clamp(stack.getCount() / 16.0F, 0.28F, 1.0F);
                drawArcOutline(context, nx, ny, NODE_RADIUS + 3, spinOffset, spinOffset + MathHelper.TAU * arcRatio,
                        0xCC000000 | ringRgb, 24);
                context.drawItem(stack, nx - 8, ny - 8);
                if (stack.getCount() > 1) {
                    String cnt = String.valueOf(stack.getCount());
                    context.drawTextWithShadow(this.textRenderer, cnt,
                            nx + 8 - this.textRenderer.getWidth(cnt), ny + 3, 0xFFFFF4D6);
                }
                if (hovered) {
                    hoveredTooltipStack = stack;
                }
            } else {
                Text glyph = Text.literal(NODE_GLYPHS[i]);
                int gw = this.textRenderer.getWidth(glyph);
                context.drawTextWithShadow(this.textRenderer, glyph, nx - gw / 2, ny - 4,
                        hovered ? 0xFFFFE598 : 0xAAAEA088);
            }
        }

        if (!hoveredTooltipStack.isEmpty() && this.pickerForSlot < 0) {
            context.drawItemTooltip(this.textRenderer, hoveredTooltipStack, mouseX, mouseY);
        }
    }

    private void drawStonePickerPopup(DrawContext context, int mouseX, int mouseY) {
        // 极简水墨轻巧浮签（无厚重边框，仅微透墨影与顶部鎏金细眉）
        context.fill(this.pickerX, this.pickerY, this.pickerX + this.pickerW, this.pickerY + this.pickerH, 0xCC161412);
        context.fill(this.pickerX, this.pickerY, this.pickerX + this.pickerW, this.pickerY + 1, 0xCCBFA060);
        context.fill(this.pickerX, this.pickerY + this.pickerH - 1, this.pickerX + this.pickerW, this.pickerY + this.pickerH, 0x66BFA060);

        Text title = Text.literal("阵眼[" + NODE_GLYPHS[Math.clamp(this.pickerForSlot, 0, 2)] + "] · 择灵石");
        context.drawTextWithShadow(this.textRenderer, title, this.pickerX + 6, this.pickerY + 4, 0xFFE8D090);

        if (this.pickerEntries.isEmpty()) {
            context.drawTextWithShadow(this.textRenderer, Text.literal("纳戒无灵石"),
                    this.pickerX + 6, this.pickerY + 16, 0xFF9C8F7C);
            return;
        }

        ItemStack hoveredItem = ItemStack.EMPTY;
        for (PickerEntry entry : this.pickerEntries) {
            boolean hov = mouseX >= entry.x && mouseX <= entry.x + 18 && mouseY >= entry.y && mouseY <= entry.y + 18;
            if (hov) {
                context.fill(entry.x, entry.y, entry.x + 18, entry.y + 18, 0x55E8C872);
                hoveredItem = entry.stack;
            }
            context.drawItem(entry.stack, entry.x + 1, entry.y + 1);
            if (entry.stack.getCount() > 1) {
                String c = String.valueOf(entry.stack.getCount());
                context.drawTextWithShadow(this.textRenderer, c,
                        entry.x + 17 - this.textRenderer.getWidth(c), entry.y + 9, 0xFFFFF4D6);
            }
        }
        if (!hoveredItem.isEmpty()) {
            context.drawItemTooltip(this.textRenderer, hoveredItem, mouseX, mouseY);
        }
    }

    private void drawBottomHintsAndQuickPicker(DrawContext context, int mouseX, int mouseY) {
        // 底部留白极简操作提示
        Text hint = Text.literal("[空格 / 点击丹印] 运周天  ·  [左键阵眼] 装灵石  ·  [右键阵眼] 取回  ·  [拖拽 / 滚轮] 观气  ·  [Esc / Z] 收功");
        int hw = this.textRenderer.getWidth(hint);
        context.drawTextWithShadow(this.textRenderer, hint, (this.width - hw) / 2, this.height - 16, 0xBBD8CEBA);

        // 右下角小巧「纳戒选石」印记
        boolean hov = mouseX >= this.quickPickerX && mouseX <= this.quickPickerX + this.quickPickerW
                && mouseY >= this.quickPickerY && mouseY <= this.quickPickerY + this.quickPickerH;
        context.fill(this.quickPickerX, this.quickPickerY,
                this.quickPickerX + this.quickPickerW, this.quickPickerY + this.quickPickerH,
                hov ? 0x883A2F1C : 0x55181410);
        int borderCol = hov ? 0xEEFFE088 : 0x99C4A460;
        context.fill(this.quickPickerX, this.quickPickerY, this.quickPickerX + this.quickPickerW, this.quickPickerY + 1, borderCol);
        context.fill(this.quickPickerX, this.quickPickerY + this.quickPickerH - 1,
                this.quickPickerX + this.quickPickerW, this.quickPickerY + this.quickPickerH, borderCol);
        Text label = Text.literal("纳戒选石");
        int lw = this.textRenderer.getWidth(label);
        context.drawTextWithShadow(this.textRenderer, label,
                this.quickPickerX + (this.quickPickerW - lw) / 2, this.quickPickerY + 5,
                hov ? 0xFFFFF0B8 : 0xFFDCC99E);
    }

    private static void drawSoftDisk(DrawContext context, int cx, int cy, int radius, int argb) {
        for (int dy = -radius; dy <= radius; dy++) {
            int dx = (int) Math.sqrt(radius * radius - dy * dy);
            context.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, argb);
        }
    }

    private static void drawCircleOutline(DrawContext context, int cx, int cy, float radius, int argb, int segs) {
        drawArcOutline(context, cx, cy, radius, 0.0F, MathHelper.TAU, argb, segs);
    }

    private static void drawArcOutline(DrawContext context, int cx, int cy, float radius,
                                       float startRad, float endRad, int argb, int segs) {
        for (int i = 0; i < segs; i++) {
            float ang = MathHelper.lerp(i / (float) segs, startRad, endRad);
            int px = Math.round(cx + MathHelper.cos(ang) * radius);
            int py = Math.round(cy + MathHelper.sin(ang) * radius);
            context.fill(px, py, px + 1, py + 1, argb);
        }
    }

    private int getActiveTechniqueColor() {
        ClientPlayerEntity player = this.client == null ? null : this.client.player;
        if (player == null) {
            return 0x38D8FF;
        }
        String activeId = CultivationData.activeTechnique(player);
        return CultivationTechniques.findByString(activeId)
                .map(CultivationTechniques.Technique::particleColor)
                .orElse(0x38D8FF);
    }
}
