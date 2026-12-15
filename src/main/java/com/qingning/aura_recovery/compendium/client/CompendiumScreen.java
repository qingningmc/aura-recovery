package com.qingning.aura_recovery.compendium.client;

import com.qingning.aura_recovery.Aura_Recovery;
import com.qingning.aura_recovery.client.ui.XianxiaUiTheme;
import com.qingning.aura_recovery.compendium.CompendiumData;
import com.qingning.aura_recovery.compendium.CompendiumRecipeCard;
import com.qingning.aura_recovery.compendium.CompendiumRegistry;
import com.qingning.aura_recovery.compendium.CompendiumRegistry.CompendiumNode;
import com.qingning.aura_recovery.compendium.CompendiumRegistry.CompendiumTab;
import com.qingning.aura_recovery.compendium.CompendiumType;
import com.qingning.aura_recovery.compendium.MultiblockDiagram;
import com.qingning.aura_recovery.compendium.MultiblockDiagram.MaterialLine;
import com.qingning.aura_recovery.compendium.MultiblockDiagram.VoxelCell;
import com.qingning.aura_recovery.network.ToggleCompendiumBookmarkPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * 新版《寻仙复道》与《仙工开物》沉浸式古卷星图 & 线装双页典籍界面：
 * <ul>
 *   <li>双书专属非方框化手绘古卷底图（星穹绢卷 / 匠艺图谱）与对开线装宣纸双页，配书卷舒展、翻页渐显与星脉流光动效；</li>
 *   <li>顶部实时检索栏（跨双书按篇章、作者、物品检索直达）；</li>
 *   <li>右侧缘常驻持久化丝带收藏书签（随时夹入 / 一键直达）；</li>
 *   <li>双页对开详卷：左页第一人称手记 / 匠人斜体笔札，右页可视化 3×3 合成与古窑配方卡、2.5D 多方块逐层图解与「✦ 投映虚影」世界全息投影，底部附跨篇/跨书【关联索引】及返回栈！</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public class CompendiumScreen extends Screen {

    private static final Identifier SEEKING_BG_TEX =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/song_art/compendium_seeking_bg.png");
    private static final Identifier CRAFTS_BG_TEX =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/song_art/compendium_crafts_bg.png");
    private static final Identifier SEEKING_SPREAD_TEX =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/song_art/compendium_spread_seeking.png");
    private static final Identifier CRAFTS_SPREAD_TEX =
            Identifier.of(Aura_Recovery.MOD_ID, "textures/gui/song_art/compendium_spread_crafts.png");

    private static final int SCROLL_W = 448;
    private static final int SCROLL_H = 276;
    private static final int SPREAD_W = 432;
    private static final int SPREAD_H = 258;
    private static final int GRID_STEP = 38;
    private static final int NODE_HALF = 14;

    private record UiButton(int x, int y, int w, int h, Text label, boolean active, int accent,
                            boolean primary, Runnable onClick) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private record ItemHoverArea(int x, int y, int size, ItemStack stack) {
        boolean contains(double mx, double my) {
            return mx >= x && mx <= x + size && my >= y && my <= y + size;
        }
    }

    private record RenderedVoxel(int cx, int cy, VoxelCell cell, ItemStack stack) {
    }

    private record SparkParticle(float x, float y, float vx, float vy, int color, long bornMs) {
    }

    private CompendiumType bookType;
    private String activeTabId = "";
    private @Nullable CompendiumNode selectedNode = null;
    private final Deque<String> navHistory = new ArrayDeque<>();

    private long screenOpenedMs = 0L;
    private long spreadOpenedMs = 0L;
    private long pageTurnedMs = 0L;

    private int currentPage = 0;
    private int lastTotalLeftPages = 1;
    private int guideScrollLines = 0;
    private int guideMaxScrollLines = 0;
    private int lastGuideX = 0, lastGuideY = 0, lastGuideW = 0, lastGuideH = 0;
    private boolean rightShowsGuideOverDiagram = false;
    private int selectedLayer = -1; // -1 = 全览
    private boolean autoCycleLayers = false;
    private long lastAutoCycleMs = 0L;

    // 星图平移与缩放
    private double panX = 0.0;
    private double panY = -36.0;
    private float zoom = 1.0F;
    private boolean draggingCanvas = false;
    private boolean dragMoved = false;
    private boolean creativeRevealAll = false;

    // 顶部实时搜索栏
    private @Nullable TextFieldWidget searchField = null;
    private String searchQuery = "";

    private final List<UiButton> buttons = new ArrayList<>();
    private final List<ItemHoverArea> itemHovers = new ArrayList<>();
    private final List<RenderedVoxel> renderedVoxels = new ArrayList<>();
    private final List<SparkParticle> sparks = new ArrayList<>();

    public CompendiumScreen(CompendiumType bookType) {
        super(Text.translatable(bookType.titleKey()));
        this.bookType = bookType;
        selectDefaultTab();
    }

    public static void open(CompendiumType type) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> mc.setScreen(new CompendiumScreen(type)));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        this.screenOpenedMs = Util.getMeasuringTimeMs();
        int sx = scrollLeft();
        int sy = scrollTop();
        this.searchField = new TextFieldWidget(
                this.textRenderer,
                sx + 162, sy + 18, 126, 15,
                Text.translatable("screen.aura_recovery.compendium.search_placeholder")
        );
        this.searchField.setMaxLength(28);
        this.searchField.setDrawsBackground(true);
        this.searchField.setPlaceholder(
                Text.translatable("screen.aura_recovery.compendium.search_placeholder").withColor(0xFF968C80));
        this.searchField.setChangedListener(q -> this.searchQuery = q == null ? "" : q.trim());
        this.addDrawableChild(this.searchField);
        updateSearchVisibility();
    }

    private void updateSearchVisibility() {
        if (this.searchField != null) {
            boolean show = (this.selectedNode == null);
            this.searchField.visible = show;
            this.searchField.active = show;
            if (!show) {
                this.searchField.setFocused(false);
            }
        }
    }

    private void selectDefaultTab() {
        List<CompendiumTab> tabs = CompendiumRegistry.tabsFor(this.bookType);
        if (!tabs.isEmpty()) {
            this.activeTabId = tabs.get(0).id();
        }
        this.selectedNode = null;
        this.panX = 0.0;
        this.panY = -44.0;
        this.zoom = 1.0F;
        updateSearchVisibility();
    }

    private int scrollLeft() {
        return (this.width - SCROLL_W) / 2;
    }

    private int scrollTop() {
        return (this.height - SCROLL_H) / 2;
    }

    private int spreadLeft() {
        return (this.width - SPREAD_W) / 2;
    }

    private int spreadTop() {
        return (this.height - SPREAD_H) / 2;
    }

    private boolean isNodeUnlocked(CompendiumNode node) {
        if (this.creativeRevealAll || node.defaultUnlocked() || node.futureTeaser()) {
            return true;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null) {
            return false;
        }
        return CompendiumData.isUnlocked(player, node.id());
    }

    private boolean isQuestDone(CompendiumNode node) {
        if (!node.hasQuest()) {
            return true;
        }
        if (this.creativeRevealAll) {
            return true;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && CompendiumData.isQuestCompleted(mc.player, node.id());
    }

    private boolean isNodeFrontier(CompendiumNode node) {
        if (isNodeUnlocked(node)) {
            return true;
        }
        if (node.parentIds().isEmpty()) {
            return true;
        }
        for (String pid : node.parentIds()) {
            CompendiumNode parent = CompendiumRegistry.getNode(pid);
            if (parent != null && isNodeUnlocked(parent)) {
                return true;
            }
        }
        return false;
    }

    private boolean isBookmarked(String nodeId) {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && CompendiumData.isBookmarked(mc.player, nodeId);
    }

    private void openNode(CompendiumNode node, boolean pushHistory) {
        if (pushHistory && this.selectedNode != null && !this.selectedNode.id().equals(node.id())) {
            this.navHistory.push(this.selectedNode.id());
            if (this.navHistory.size() > 16) {
                this.navHistory.removeLast();
            }
        }
        this.bookType = node.book();
        this.activeTabId = node.tabId();
        this.selectedNode = node;
        this.currentPage = 0;
        this.guideScrollLines = 0;
        this.guideMaxScrollLines = 0;
        this.rightShowsGuideOverDiagram = false;
        this.selectedLayer = -1;
        this.autoCycleLayers = false;
        this.spreadOpenedMs = Util.getMeasuringTimeMs();
        this.pageTurnedMs = this.spreadOpenedMs;
        if (this.searchField != null) {
            this.searchField.setText("");
            this.searchQuery = "";
        }
        updateSearchVisibility();
        playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.55F, 1.08F);
        spawnSparks(this.width / 2.0F, this.height / 2.0F, 14, this.bookType.accentColor());
    }

    private void closeSpread() {
        this.selectedNode = null;
        this.navHistory.clear();
        updateSearchVisibility();
        playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.45F, 0.92F);
    }

    private void goBack() {
        if (!this.navHistory.isEmpty()) {
            String prevId = this.navHistory.pop();
            CompendiumNode prev = CompendiumRegistry.getNode(prevId);
            if (prev != null) {
                openNode(prev, false);
                return;
            }
        }
        closeSpread();
    }

    private void toggleBookmark(CompendiumNode node) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            // 乐观同步本地状态 + 发往服务端持久化
            CompendiumData.toggleBookmark(mc.player, node.id());
            if (ClientPlayNetworking.canSend(ToggleCompendiumBookmarkPayload.ID)) {
                ClientPlayNetworking.send(new ToggleCompendiumBookmarkPayload(node.id()));
            }
            playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.45F, 1.45F);
            spawnSparks(spreadLeft() + SPREAD_W - 28, spreadTop() + 26, 10, 0xFFD94A3E);
        }
    }

    private List<CompendiumNode> searchMatches() {
        if (this.searchQuery.isEmpty()) {
            return List.of();
        }
        String needle = this.searchQuery.toLowerCase(Locale.ROOT);
        List<CompendiumNode> matches = new ArrayList<>();
        for (CompendiumNode n : CompendiumRegistry.allNodes()) {
            if (!isNodeUnlocked(n)) continue;
            String title = Text.translatable(n.titleKey()).getString().toLowerCase(Locale.ROOT);
            String hint = Text.translatable(n.hintKey()).getString().toLowerCase(Locale.ROOT);
            String author = n.authorKey().isEmpty() ? "" : Text.translatable(n.authorKey()).getString().toLowerCase(Locale.ROOT);
            String iconName = n.iconSupplier().get().getName().getString().toLowerCase(Locale.ROOT);
            if (title.contains(needle) || hint.contains(needle) || author.contains(needle) || iconName.contains(needle)) {
                matches.add(n);
                if (matches.size() >= 7) break;
            }
        }
        return matches;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.buttons.clear();
        this.itemHovers.clear();
        this.renderedVoxels.clear();

        // 柔和深暗背景幕布（半透保留周边世界氛围）
        context.fill(0, 0, this.width, this.height, 0x86090B10);

        long now = Util.getMeasuringTimeMs();
        if (this.selectedNode == null) {
            renderStarChartScroll(context, mouseX, mouseY, now);
        } else {
            renderDoublePageSpread(context, mouseX, mouseY, now);
        }

        // 右侧缘常驻丝带书签条（星图与双页模式均可一键跳转！）
        renderRightEdgeBookmarks(context, mouseX, mouseY);

        // 绘制所有已注册按钮
        renderButtons(context, mouseX, mouseY);

        // 搜索输入框及其下拉检索清单（置顶层级渲染）
        if (this.selectedNode == null && this.searchField != null) {
            this.searchField.render(context, mouseX, mouseY, delta);
            renderSearchDropdown(context, mouseX, mouseY);
        }

        // 星屑 / 墨韵粒子
        renderSparks(context, now);

        // 物品 Tooltip（配方卡、陈列格、体素悬停、卷轴标签）
        renderTooltips(context, mouseX, mouseY);
    }

    // =========================================================================
    // 视图一：星图古卷界面（手绘非方框卷轴 + 11/8 丝带卷标 + 流光星图）
    // =========================================================================
    private void renderStarChartScroll(DrawContext context, int mouseX, int mouseY, long now) {
        float openT = XianxiaUiTheme.easeOutCubic(now - this.screenOpenedMs, 260.0);
        int sx = scrollLeft();
        int sy = scrollTop() + Math.round((1.0F - openT) * 14.0F);
        boolean seeking = (this.bookType == CompendiumType.SEEKING_IMMORTALITY);

        // 1. 左侧丝带分卷书签（11 卷或 8 卷紧凑优雅排布，悬停轻滑探出）
        List<CompendiumTab> tabs = CompendiumRegistry.tabsFor(this.bookType);
        int tabH = tabs.size() > 9 ? 20 : 25;
        int tabGap = tabs.size() > 9 ? 2 : 3;
        int totalTabH = tabs.size() * tabH + (tabs.size() - 1) * tabGap;
        int tabStartY = sy + Math.max(16, (SCROLL_H - totalTabH) / 2);

        for (int i = 0; i < tabs.size(); i++) {
            CompendiumTab tab = tabs.get(i);
            boolean active = tab.id().equals(this.activeTabId);
            int tx = sx - (active ? 16 : 12);
            int ty = tabStartY + i * (tabH + tabGap);
            int tw = active ? 30 : 26;
            boolean hovered = mouseX >= tx - 4 && mouseX <= sx + 14 && mouseY >= ty && mouseY <= ty + tabH;
            if (hovered && !active) {
                tx -= 3;
                tw += 3;
            }
            int bg = active ? (seeking ? 0xEE223854 : 0xEE6E4A2A) : (seeking ? 0xCC162030 : 0xCC3C291C);
            int border = active ? tab.themeColor() : (hovered ? 0xCCD8BC84 : 0x777A6A52);
            context.fill(tx, ty, tx + tw, ty + tabH, bg);
            XianxiaUiTheme.drawBorder(context, tx, ty, tw, tabH, border);
            // 丝带前端小色标
            context.fill(tx + 1, ty + 2, tx + 3, ty + tabH - 2, tab.themeColor());
            context.drawItem(tab.iconSupplier().get(), tx + 5, ty + (tabH - 16) / 2);

            final String tid = tab.id();
            this.buttons.add(new UiButton(tx, ty, tw, tabH, Text.empty(), active, tab.themeColor(), false, () -> {
                if (!this.activeTabId.equals(tid)) {
                    this.activeTabId = tid;
                    this.panX = 0.0;
                    this.panY = -44.0;
                    this.zoom = 1.0F;
                    playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.45F, 1.15F);
                }
            }));
        }

        // 2. 手绘非方框古卷艺术底图
        Identifier bgTex = seeking ? SEEKING_BG_TEX : CRAFTS_BG_TEX;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, bgTex,
                sx, sy, 0.0F, 0.0F, SCROLL_W, SCROLL_H, SCROLL_W, SCROLL_H);

        // 3. 顶部书名、切换另一部书按钮、创造全卷预览开关
        context.drawTextWithShadow(this.textRenderer, Text.translatable(this.bookType.titleKey()),
                sx + 28, sy + 21, this.bookType.accentColor());

        if (this.searchField != null) {
            this.searchField.setX(sx + 162);
            this.searchField.setY(sy + 18);
        }

        int switchX = sx + 296;
        Text switchLbl = Text.translatable(seeking
                ? "screen.aura_recovery.compendium.switch_to_crafts"
                : "screen.aura_recovery.compendium.switch_to_seeking");
        this.buttons.add(new UiButton(switchX, sy + 18, 74, 15, switchLbl, false,
                seeking ? 0xFFF2C86B : 0xFF7BE8D8, false, () -> {
            this.bookType = seeking ? CompendiumType.IMMORTAL_CRAFTS : CompendiumType.SEEKING_IMMORTALITY;
            selectDefaultTab();
            playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.55F, 1.0F);
        }));

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null && mc.player.isCreative()) {
            this.buttons.add(new UiButton(sx + 374, sy + 18, 46, 15,
                    Text.translatable("screen.aura_recovery.compendium.btn_reveal_all"),
                    this.creativeRevealAll, 0xFFE6B84C, false, () -> {
                this.creativeRevealAll = !this.creativeRevealAll;
                playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.2F);
            }));
        }

        // 4. 中央可拖拽缩放星图画布（严格裁剪在卷轴内框内）
        int canvasX = sx + 26;
        int canvasY = sy + 39;
        int canvasW = SCROLL_W - 52;
        int canvasH = SCROLL_H - 66;
        context.enableScissor(canvasX, canvasY, canvasX + canvasW, canvasY + canvasH);

        int originX = canvasX + canvasW / 2 + (int) Math.round(this.panX);
        int originY = canvasY + canvasH / 2 + (int) Math.round(this.panY);

        // 动态缓转八卦/星盘微光刻度
        renderRotatingAstrolabe(context, canvasX + canvasW / 2, canvasY + canvasH / 2, now, seeking);

        List<CompendiumNode> nodes = CompendiumRegistry.nodesForTab(this.activeTabId);
        // 4a. 流光星脉连线（带缓慢游走的光珠！）
        float pulsePhase = (now % 2400L) / 2400.0F;
        for (CompendiumNode node : nodes) {
            int nx = originX + Math.round(node.gridX() * GRID_STEP * this.zoom);
            int ny = originY + Math.round(node.gridY() * GRID_STEP * this.zoom);
            boolean nodeOpen = isNodeUnlocked(node);
            for (String pid : node.parentIds()) {
                CompendiumNode parent = CompendiumRegistry.getNode(pid);
                if (parent == null || !parent.tabId().equals(this.activeTabId)) continue;
                int px = originX + Math.round(parent.gridX() * GRID_STEP * this.zoom);
                int py = originY + Math.round(parent.gridY() * GRID_STEP * this.zoom);
                boolean litLine = nodeOpen && isNodeUnlocked(parent);
                int lineCol = litLine
                        ? (seeking ? 0xBB6AE8D8 : 0xBBE8BE66)
                        : 0x44687484;
                drawThickLine(context, px, py, nx, ny, lineCol);
                if (litLine) {
                    int bx = (int) MathHelper.lerp(pulsePhase, px, nx);
                    int by = (int) MathHelper.lerp(pulsePhase, py, ny);
                    context.fill(bx - 1, by - 1, bx + 2, by + 2, 0xEEFFF8D8);
                }
            }
        }

        // 4b. 绘制每个星图节点（八角主节点 / 圆角核心 / 方形细节点 + 悬停涟漪光环 + 待续残卷印记）
        float breath = 0.5F + 0.5F * (float) Math.sin(now * 0.0045);
        for (CompendiumNode node : nodes) {
            int nx = originX + Math.round(node.gridX() * GRID_STEP * this.zoom);
            int ny = originY + Math.round(node.gridY() * GRID_STEP * this.zoom);
            int half = Math.max(10, Math.round(NODE_HALF * Math.min(1.15F, this.zoom)));
            boolean unlocked = isNodeUnlocked(node);
            boolean frontier = isNodeFrontier(node);
            boolean hovered = mouseX >= canvasX && mouseX <= canvasX + canvasW
                    && mouseY >= canvasY && mouseY <= canvasY + canvasH
                    && Math.abs(mouseX - nx) <= half && Math.abs(mouseY - ny) <= half;

            // 悬停涟漪微光圈
            if (hovered && unlocked) {
                int rip = half + 3 + (int) (breath * 2.0F);
                XianxiaUiTheme.drawBorder(context, nx - rip, ny - rip, rip * 2, rip * 2,
                        (0x88 << 24) | (this.bookType.accentColor() & 0xFFFFFF));
            }

            int fillCol;
            int borderCol;
            if (node.futureTeaser()) {
                fillCol = hovered ? 0xDD44324E : 0xCC2A2034;
                borderCol = hovered ? 0xFFE2B4FF : 0xAA9A78B8;
            } else if (unlocked) {
                fillCol = hovered
                        ? (seeking ? 0xEE2B4666 : 0xEE66482B)
                        : (seeking ? 0xDD1C2E46 : 0xDD4B3521);
                borderCol = hovered ? 0xFFFFF0BE
                        : (node.shape() == CompendiumRegistry.NodeShape.ROOT_OCTAGON
                        ? 0xFFF2C86B
                        : this.bookType.accentColor());
            } else if (frontier) {
                fillCol = 0xAA1A202A;
                borderCol = 0x888A92A0;
            } else {
                fillCol = 0x7712161E;
                borderCol = 0x444A5260;
            }

            // 节点轮廓（八角装饰外角 / 双框）
            context.fill(nx - half, ny - half, nx + half, ny + half, fillCol);
            XianxiaUiTheme.drawBorder(context, nx - half, ny - half, half * 2, half * 2, borderCol);
            if (node.shape() == CompendiumRegistry.NodeShape.ROOT_OCTAGON) {
                XianxiaUiTheme.drawBorder(context, nx - half - 2, ny - half - 2, half * 2 + 4, half * 2 + 4,
                        (0x77 << 24) | (borderCol & 0xFFFFFF));
            }

            if (unlocked || frontier) {
                context.drawItem(node.iconSupplier().get(), nx - 8, ny - 8);
                if (!unlocked) {
                    context.fill(nx - half + 1, ny - half + 1, nx + half - 1, ny + half - 1, 0x9610141B);
                }
            } else {
                context.drawText(this.textRenderer, "?", nx - 3, ny - 4, 0xFF6A7484, false);
            }

            // 多方块图解角标（青钻） & 书签角标（朱砂点） & 未完成书内探索任务角标（暖金菱） & 待续残卷角标
            if (unlocked && node.diagram() != null) {
                context.fill(nx + half - 4, ny - half + 1, nx + half - 1, ny - half + 4, 0xFF6EEAD8);
            }
            if (unlocked && node.hasQuest() && !isQuestDone(node)) {
                int qCol = breath > 0.45F ? 0xFFFFE28A : 0xFFE0A43B;
                XianxiaUiTheme.drawDiamond(context, nx + half - 3, ny - half + 3, 2, qCol);
            }
            if (isBookmarked(node.id())) {
                context.fill(nx - half + 1, ny - half + 1, nx - half + 4, ny - half + 5, 0xFFD94A3E);
            }
            if (node.futureTeaser()) {
                context.fill(nx + half - 4, ny + half - 4, nx + half - 1, ny + half - 1, 0xFFC88CFF);
            }

            // 节点下方小标题
            if (unlocked) {
                String shortTitle = Text.translatable(node.titleKey()).getString();
                if (shortTitle.length() > 7) shortTitle = shortTitle.substring(0, 6) + "…";
                int tw = this.textRenderer.getWidth(shortTitle);
                context.drawTextWithShadow(this.textRenderer, shortTitle, nx - tw / 2, ny + half + 3,
                        node.futureTeaser() ? 0xFFD6B8F0 : (hovered ? 0xFFFFF4D2 : 0xFFE2D8C4));
            }
        }
        context.disableScissor();

        // 5. 底部卷名与操作指引
        CompendiumTab curTab = tabs.stream().filter(t -> t.id().equals(this.activeTabId)).findFirst().orElse(null);
        if (curTab != null) {
            context.drawTextWithShadow(this.textRenderer, Text.translatable(curTab.titleKey()),
                    sx + 28, sy + SCROLL_H - 22, curTab.themeColor());
        }
        Text hint = Text.translatable("screen.aura_recovery.compendium.canvas_hint");
        int hw = this.textRenderer.getWidth(hint);
        context.drawText(this.textRenderer, hint, sx + SCROLL_W - 28 - hw, sy + SCROLL_H - 22, 0xFFA8A094, false);
    }

    // =========================================================================
    // 视图二：线装双页对开古籍详卷（左页手记/笔札 + 右页配方卡/多方块图解/全息投影 + 关联索引）
    // =========================================================================
    private void renderDoublePageSpread(DrawContext context, int mouseX, int mouseY, long now) {
        CompendiumNode node = this.selectedNode;
        if (node == null) return;

        float unfold = XianxiaUiTheme.easeOutCubic(now - this.spreadOpenedMs, 220.0);
        float pageFade = XianxiaUiTheme.easeOutCubic(now - this.pageTurnedMs, 150.0);
        int textAlpha = Math.clamp(Math.round(pageFade * 255.0F), 30, 255);

        int bx = spreadLeft();
        int by = spreadTop() + Math.round((1.0F - unfold) * 12.0F);
        boolean seeking = (node.book() == CompendiumType.SEEKING_IMMORTALITY);

        // 1. 线装双页古籍手绘底图
        Identifier spreadTex = seeking ? SEEKING_SPREAD_TEX : CRAFTS_SPREAD_TEX;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, spreadTex,
                bx, by, 0.0F, 0.0F, SPREAD_W, SPREAD_H, SPREAD_W, SPREAD_H);

        // 2. 顶部双页上方浮悬操作栏：收卷回星图 / 返回上篇 / 夹入丝带书签
        int topBtnY = by - 16;
        this.buttons.add(new UiButton(bx + 12, topBtnY, 68, 15,
                Text.translatable("screen.aura_recovery.compendium.btn_close_spread"),
                false, 0xFFC8B084, false, this::closeSpread));

        if (!this.navHistory.isEmpty()) {
            this.buttons.add(new UiButton(bx + 84, topBtnY, 62, 15,
                    Text.translatable("screen.aura_recovery.compendium.btn_back"),
                    false, 0xFF7BE8D8, false, this::goBack));
        }

        boolean bookmarked = isBookmarked(node.id());
        this.buttons.add(new UiButton(bx + SPREAD_W - 76, topBtnY, 64, 15,
                Text.translatable(bookmarked
                        ? "screen.aura_recovery.compendium.btn_bookmark_remove"
                        : "screen.aura_recovery.compendium.btn_bookmark_add"),
                bookmarked, 0xFFD94A3E, bookmarked, () -> toggleBookmark(node)));

        // ---------------- 左页：题额、作者笔札署名、手记正文与翻页 ----------------
        int lpX = bx + 24;
        int lpW = 178;

        context.drawItem(node.iconSupplier().get(), lpX, by + 21);
        String titleStr = Text.translatable(node.titleKey()).getString();
        context.drawText(this.textRenderer, titleStr, lpX + 20, by + 23, XianxiaUiTheme.INK_TITLE, false);
        if (node.futureTeaser()) {
            context.drawText(this.textRenderer, Text.translatable("screen.aura_recovery.compendium.future_badge"),
                    lpX + 20, by + 33, 0xFF8C46A6, false);
        } else if (!node.authorKey().isEmpty()) {
            context.drawText(this.textRenderer, Text.translatable(node.authorKey()),
                    lpX + 20, by + 33, 0xFF965632, false);
        } else {
            context.drawText(this.textRenderer, Text.translatable(node.hintKey()),
                    lpX + 20, by + 33, XianxiaUiTheme.INK_MUTED, false);
        }

        // 左页专注纯叙事手记：按实际可容纳行数自动智能分页（任何长段落均零截断！）
        boolean questDone = isQuestDone(node);
        List<String> activePageKeys = new ArrayList<>(node.pageKeys());
        if (node.hasQuest() && questDone) {
            String afterStr = Text.translatable(node.afterPageKey()).getString();
            if (!afterStr.equals(node.afterPageKey()) && !afterStr.isEmpty()) {
                activePageKeys.add(node.afterPageKey());
            }
        }
        int leftTextTopY = by + 48;
        int leftTextBottomY = by + SPREAD_H - 36;
        int lineStep = 11;
        int maxLinesPerLeftPage = Math.max(1, (leftTextBottomY - leftTextTopY) / lineStep);
        List<List<OrderedText>> paginatedPages = buildPaginatedLeftPages(activePageKeys, lpW, maxLinesPerLeftPage);
        int totalPages = Math.max(1, paginatedPages.size());
        this.lastTotalLeftPages = totalPages;
        this.currentPage = Math.clamp(this.currentPage, 0, totalPages - 1);

        int inkRgb = XianxiaUiTheme.INK_TEXT & 0xFFFFFF;
        int inkCol = (textAlpha << 24) | inkRgb;
        List<OrderedText> pageLines = paginatedPages.get(this.currentPage);
        int cy = leftTextTopY;
        for (OrderedText line : pageLines) {
            context.drawText(this.textRenderer, line, lpX, cy, inkCol, false);
            cy += lineStep;
        }

        // 左页底部页码与翻页按钮
        if (totalPages > 1) {
            int pBtnY = by + SPREAD_H - 34;
            if (this.currentPage > 0) {
                this.buttons.add(new UiButton(lpX + 18, pBtnY, 42, 14, Text.literal("◀ 上页"), false, 0xFF8B6F4A, false, () -> {
                    this.currentPage = Math.max(0, this.currentPage - 1);
                    this.pageTurnedMs = Util.getMeasuringTimeMs();
                    playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.5F, 1.05F);
                }));
            }
            String pg = (this.currentPage + 1) + " / " + totalPages;
            int pgW = this.textRenderer.getWidth(pg);
            context.drawText(this.textRenderer, pg, lpX + (lpW - pgW) / 2, pBtnY + 3, XianxiaUiTheme.INK_MUTED, false);
            if (this.currentPage + 1 < totalPages) {
                this.buttons.add(new UiButton(lpX + lpW - 44, pBtnY, 42, 14, Text.literal("下页 ▶"), false, 0xFF8B6F4A, false, () -> {
                    this.currentPage = Math.min(totalPages - 1, this.currentPage + 1);
                    this.pageTurnedMs = Util.getMeasuringTimeMs();
                    playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.5F, 1.12F);
                }));
            }
        }

        // ---------------- 右页：探索任务卡（神秘时代风） + 客观【要诀备忘】 / 配方卡 / 多方块图解 + 关联索引 ----------------
        int rpX = bx + SPREAD_W / 2 + 16;
        int rpW = 178;
        int contentBottomY = node.relatedNodeIds().isEmpty() ? (by + SPREAD_H - 22) : (by + SPREAD_H - 54);
        String guideHeader = Text.translatable(seeking
                ? "screen.aura_recovery.compendium.guide_header_seeking"
                : "screen.aura_recovery.compendium.guide_header_crafts").getString();
        this.lastGuideW = 0;
        this.lastGuideH = 0;
        this.guideMaxScrollLines = 0;

        int rightTopY = by + 22;
        if (node.hasQuest() && node.diagram() == null) {
            int questCardH = computeQuestCardHeight(node, rpW, Math.max(46, contentBottomY - rightTopY - 46));
            renderQuestCard(context, node, questDone, rpX, rightTopY, rpW, questCardH);
            rightTopY += questCardH + 6;
        }

        if (node.diagram() != null) {
            // 有多方块图解时，右页顶栏提供「逐层图解 / 搭建要诀」切换，始终保留「投映虚影」按钮
            this.buttons.add(new UiButton(rpX, by + 21, 52, 13, Text.literal("逐层图解"),
                    !this.rightShowsGuideOverDiagram, 0xFF3E8C7A, false, () -> {
                this.rightShowsGuideOverDiagram = false;
                playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.12F);
            }));
            this.buttons.add(new UiButton(rpX + 55, by + 21, 52, 13, Text.literal(guideHeader),
                    this.rightShowsGuideOverDiagram, 0xFFB8863B, false, () -> {
                this.rightShowsGuideOverDiagram = true;
                playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.12F);
            }));
            boolean showingThis = MultiblockHologramController.isShowing(node.diagram());
            this.buttons.add(new UiButton(rpX + rpW - 58, by + 21, 58, 13,
                    Text.translatable(showingThis
                            ? "screen.aura_recovery.compendium.btn_project_cancel"
                            : "screen.aura_recovery.compendium.btn_project_world"),
                    true, showingThis ? 0xFF8C4838 : 0xFF288272, true, () -> {
                if (showingThis) {
                    MultiblockHologramController.clear(true);
                } else {
                    MultiblockHologramController.start(node.diagram());
                    this.close();
                }
            }));

            if (this.rightShowsGuideOverDiagram) {
                int diagGuideY = by + 40;
                if (node.hasQuest()) {
                    int questCardH = computeQuestCardHeight(node, rpW, Math.max(42, contentBottomY - diagGuideY - 46));
                    renderQuestCard(context, node, questDone, rpX, diagGuideY, rpW, questCardH);
                    diagGuideY += questCardH + 5;
                }
                renderGuideBox(context, node, guideHeader, rpX, diagGuideY, rpW, Math.max(40, contentBottomY - diagGuideY));
            } else {
                int diagTopY = by + 38;
                if (node.hasQuest()) {
                    String qStrip = questDone
                            ? Text.translatable("screen.aura_recovery.compendium.quest_done_diagram_hint", guideHeader).getString()
                            : "◈ " + Text.translatable(node.questKey()).getString();
                    String trimmedStrip = this.textRenderer.trimToWidth(qStrip, rpW - 10);
                    int stripBg = questDone ? 0xD8E2ECE4 : 0xDCEFE3C8;
                    int stripBorder = questDone ? 0xFF3E8C7A : 0xFFB8863B;
                    int stripText = questDone ? 0xFF1F5D4A : 0xFF6B4318;
                    context.fill(rpX, diagTopY, rpX + rpW, diagTopY + 13, stripBg);
                    XianxiaUiTheme.drawBorder(context, rpX, diagTopY, rpW, 13, stripBorder);
                    context.drawText(this.textRenderer, trimmedStrip, rpX + 5, diagTopY + 3, stripText, false);
                    diagTopY += 16;
                }
                renderRightMultiblockPage(context, node.diagram(), rpX, diagTopY, rpW, contentBottomY, mouseX, mouseY, now);
            }
        } else if (node.recipeCard() != null) {
            // 有配方/图鉴卡时：若已有探索任务卡，则下方直接排布配方卡；否则上半栏放要诀备忘 + 下半栏配方卡
            if (node.hasQuest()) {
                renderRightRecipePage(context, node.recipeCard(), rpX, rightTopY, rpW, contentBottomY);
            } else {
                int guideH = 68;
                renderGuideBox(context, node, guideHeader, rpX, rightTopY, rpW, guideH);
                renderRightRecipePage(context, node.recipeCard(), rpX, rightTopY + guideH + 4, rpW, contentBottomY);
            }
        } else {
            // 纯机制/心法篇：要诀备忘 + 藏书朱砂印
            renderGuideBox(context, node, guideHeader, rpX, rightTopY, rpW, Math.max(44, contentBottomY - rightTopY));
            int sx = rpX + rpW - 34;
            int sy = contentBottomY - 34;
            context.fill(sx, sy, sx + 26, sy + 26, 0xC4AC2B24);
            XianxiaUiTheme.drawBorder(context, sx + 2, sy + 2, 22, 22, 0xDDF7E3D4);
            String seal = seeking ? "问道" : "天工";
            context.drawText(this.textRenderer, seal, sx + 4, sy + 9, 0xFFFFEFE0, false);
        }

        // 右页底部：跨篇 / 跨书【关联索引】胶囊按钮条
        if (!node.relatedNodeIds().isEmpty()) {
            int relY = by + SPREAD_H - 50;
            context.fill(rpX, relY - 3, rpX + rpW, relY - 2, 0x558B704D);
            context.drawText(this.textRenderer, Text.translatable("screen.aura_recovery.compendium.related_header"),
                    rpX, relY + 1, XianxiaUiTheme.INK_MUTED, false);

            int chipX = rpX;
            int chipY = relY + 12;
            int count = 0;
            for (String targetId : node.relatedNodeIds()) {
                CompendiumNode target = CompendiumRegistry.getNode(targetId);
                if (target == null) continue;
                boolean crossBook = target.book() != node.book();
                String tName = Text.translatable(target.titleKey()).getString();
                if (tName.length() > 6) tName = tName.substring(0, 6);
                String label = (crossBook ? "⇄" : "→") + tName;
                int cw = Math.min(86, this.textRenderer.getWidth(label) + 12);
                if (chipX + cw > rpX + rpW) {
                    chipX = rpX;
                    chipY += 15;
                }
                if (chipY > by + SPREAD_H - 22 || count >= 4) break;
                final CompendiumNode jumpTarget = target;
                this.buttons.add(new UiButton(chipX, chipY, cw, 13, Text.literal(label),
                        crossBook, crossBook ? 0xFFD99848 : 0xFF3E8C7A, false, () -> openNode(jumpTarget, true)));
                chipX += cw + 4;
                count++;
            }
        }
    }

    /** 将多个手记段落按真实折行与单页行数上限自动切分，保证任意长度文本均完整展示、绝不截断。 */
    private List<List<OrderedText>> buildPaginatedLeftPages(List<String> pageKeys, int maxW, int maxLinesPerPage) {
        List<List<OrderedText>> result = new ArrayList<>();
        for (String key : pageKeys) {
            List<OrderedText> wrapped = this.textRenderer.wrapLines(Text.translatable(key), maxW);
            if (wrapped.isEmpty()) {
                continue;
            }
            for (int start = 0; start < wrapped.size(); start += maxLinesPerPage) {
                int end = Math.min(wrapped.size(), start + maxLinesPerPage);
                // 跳过分页边界处纯空行作为下一页首行
                int actualStart = start;
                while (actualStart < end && this.textRenderer.getWidth(wrapped.get(actualStart)) == 0 && actualStart > 0) {
                    actualStart++;
                }
                if (actualStart < end) {
                    result.add(wrapped.subList(actualStart, end));
                }
            }
        }
        if (result.isEmpty()) {
            result.add(List.of());
        }
        return result;
    }

    private int computeQuestCardHeight(CompendiumNode node, int rpW, int maxAllowedH) {
        String qText = Text.translatable(node.questKey()).getString();
        if (qText.equals(node.questKey()) || qText.isEmpty()) {
            qText = Text.translatable(node.hintKey()).getString();
        }
        int textW = Math.max(40, (rpW - 6) - 16);
        int lineCount = Math.max(1, this.textRenderer.wrapLines(Text.literal("§o" + qText), textW).size());
        int ideal = 16 + lineCount * 11 + 5;
        return Math.clamp(ideal, 42, Math.max(46, maxAllowedH));
    }

    /** 神秘时代风格书内探索任务卡：独立缩进、区别底色与左侧强调色条，防止不细看正文直接卡关。 */
    private void renderQuestCard(DrawContext context, CompendiumNode node, boolean completed,
                                 int x, int y, int w, int h) {
        int bg = completed ? 0x2E2E8C6E : 0x36C98B2B;
        int border = completed ? 0xAA2B7A62 : 0xBB9E6620;
        int bar = completed ? 0xFF2B7A62 : 0xFFB03A2E;
        int titleCol = completed ? 0xFF1F634F : 0xFF8C2F1E;
        int bodyCol = completed ? 0xFF284D40 : 0xFF472A12;

        // 略微缩进 3px，营造书页批注任务卡的醒目层次
        int cx = x + 3;
        int cw = w - 6;
        context.fill(cx, y, cx + cw, y + h, bg);
        XianxiaUiTheme.drawBorder(context, cx, y, cw, h, border);
        context.fill(cx + 1, y + 1, cx + 4, y + h - 1, bar);

        Text header = Text.translatable(completed
                ? "screen.aura_recovery.compendium.quest_completed"
                : "screen.aura_recovery.compendium.quest_active");
        context.drawText(this.textRenderer, header, cx + 8, y + 4, titleCol, false);

        String qText = Text.translatable(node.questKey()).getString();
        if (qText.equals(node.questKey()) || qText.isEmpty()) {
            qText = Text.translatable(node.hintKey()).getString();
        }
        drawWrappedTextLiteral(context, Text.literal("§o" + qText), cx + 10, y + 16, cw - 16, y + h - 4, bodyCol);
    }

    private void renderGuideBox(DrawContext context, CompendiumNode node, String header,
                                int x, int y, int w, int h) {
        this.lastGuideX = x;
        this.lastGuideY = y;
        this.lastGuideW = w;
        this.lastGuideH = h;

        context.fill(x, y, x + w, y + h, 0x227A6242);
        XianxiaUiTheme.drawBorder(context, x, y, w, h, 0x66967852);
        context.drawText(this.textRenderer, "【" + header + "】", x + 5, y + 4, XianxiaUiTheme.INK_TITLE, false);
        String guideText = Text.translatable(node.guideKey()).getString();
        if (guideText.equals(node.guideKey()) || guideText.isEmpty()) {
            guideText = Text.translatable(node.hintKey()).getString();
        }

        int lineStep = 11;
        int textTopY = y + 17;
        int textBottomY = y + h - 4;
        int visibleLines = Math.max(1, (textBottomY - textTopY + 1) / lineStep);
        List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(guideText), w - 16);
        this.guideMaxScrollLines = Math.max(0, lines.size() - visibleLines);
        this.guideScrollLines = Math.clamp(this.guideScrollLines, 0, this.guideMaxScrollLines);

        int cy = textTopY;
        for (int i = this.guideScrollLines; i < Math.min(lines.size(), this.guideScrollLines + visibleLines); i++) {
            context.drawText(this.textRenderer, lines.get(i), x + 6, cy, XianxiaUiTheme.INK_TEXT, false);
            cy += lineStep;
        }

        // 若要诀内容超出框高，右侧绘制极简古风竖滚动条提示可滚轮翻阅
        if (this.guideMaxScrollLines > 0) {
            int trackX = x + w - 5;
            int trackTop = y + 16;
            int trackH = Math.max(12, h - 20);
            context.fill(trackX, trackTop, trackX + 2, trackTop + trackH, 0x337A6242);
            int thumbH = Math.max(10, Math.round(trackH * (visibleLines / (float) lines.size())));
            int thumbY = trackTop + Math.round((trackH - thumbH) * (this.guideScrollLines / (float) this.guideMaxScrollLines));
            context.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xCC9E6B2C);
        }
    }

    private void renderRightRecipePage(DrawContext context, CompendiumRecipeCard card,
                                       int x, int y, int w, int bottomY) {
        context.drawText(this.textRenderer, card.caption(), x, y + 2, XianxiaUiTheme.INK_TITLE, false);

        if (card.kind() == CompendiumRecipeCard.Kind.CRAFTING_3X3) {
            int gridX = x + 14;
            int gridY = y + 16;
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    int sx = gridX + c * 20;
                    int sy = gridY + r * 20;
                    XianxiaUiTheme.drawParchmentSlot(context, sx, sy);
                    int idx = r * 3 + c;
                    if (idx < card.inputs().size()) {
                        ItemStack s = card.inputs().get(idx).get();
                        if (!s.isEmpty()) {
                            context.drawItem(s, sx + 1, sy + 1);
                            this.itemHovers.add(new ItemHoverArea(sx + 1, sy + 1, 16, s));
                        }
                    }
                }
            }
            context.drawText(this.textRenderer, "━━▶", gridX + 66, gridY + 24, XianxiaUiTheme.INK_MUTED, false);
            int outX = gridX + 98;
            int outY = gridY + 20;
            XianxiaUiTheme.drawParchmentSlot(context, outX, outY);
            XianxiaUiTheme.drawBorder(context, outX - 1, outY - 1, 20, 20, 0xCCBA8B3E);
            if (card.output() != null) {
                ItemStack out = card.output().get();
                if (!out.isEmpty()) {
                    context.drawItem(out, outX + 1, outY + 1);
                    if (card.outputCount() > 1) {
                        context.drawText(this.textRenderer, "×" + card.outputCount(), outX + 12, outY + 11, XianxiaUiTheme.INK_TITLE, false);
                    }
                    this.itemHovers.add(new ItemHoverArea(outX + 1, outY + 1, 16, out));
                }
            }
        } else if (card.kind() == CompendiumRecipeCard.Kind.KILN_FIRING) {
            int boxY = y + 16;
            context.fill(x + 4, boxY, x + w - 4, boxY + 74, 0x26886842);
            XianxiaUiTheme.drawBorder(context, x + 4, boxY, w - 8, 74, 0x88A87842);

            int inX = x + 18;
            int inY = boxY + 18;
            context.drawText(this.textRenderer, "素胚", inX, inY - 10, XianxiaUiTheme.INK_MUTED, false);
            XianxiaUiTheme.drawParchmentSlot(context, inX, inY);
            if (!card.inputs().isEmpty()) {
                ItemStack in = card.inputs().get(0).get();
                context.drawItem(in, inX + 1, inY + 1);
                this.itemHovers.add(new ItemHoverArea(inX + 1, inY + 1, 16, in));
            }

            int glX = x + 64;
            int glY = boxY + 18;
            context.drawText(this.textRenderer, "釉料", glX, glY - 10, XianxiaUiTheme.INK_MUTED, false);
            XianxiaUiTheme.drawParchmentSlot(context, glX, glY);
            if (card.glaze() != null) {
                ItemStack g = card.glaze().get();
                if (!g.isEmpty()) {
                    context.drawItem(g, glX + 1, glY + 1);
                    this.itemHovers.add(new ItemHoverArea(glX + 1, glY + 1, 16, g));
                }
            } else {
                context.drawText(this.textRenderer, "无", glX + 4, glY + 5, XianxiaUiTheme.INK_MUTED, false);
            }

            context.drawText(this.textRenderer, "+", inX + 28, inY + 5, XianxiaUiTheme.INK_TITLE, false);
            context.drawText(this.textRenderer, "▶", glX + 27, glY + 5, 0xFFC24A28, false);

            int outX = x + 116;
            int outY = boxY + 18;
            context.drawText(this.textRenderer, "成品", outX, outY - 10, XianxiaUiTheme.INK_JADE, false);
            XianxiaUiTheme.drawParchmentSlot(context, outX, outY);
            XianxiaUiTheme.drawBorder(context, outX - 1, outY - 1, 20, 20, 0xCCD9A044);
            if (card.output() != null) {
                ItemStack out = card.output().get();
                context.drawItem(out, outX + 1, outY + 1);
                this.itemHovers.add(new ItemHoverArea(outX + 1, outY + 1, 16, out));
            }

            String fire = "古窑火候：" + card.extraTag();
            int fw = this.textRenderer.getWidth(fire);
            context.fill(x + (w - fw) / 2 - 5, boxY + 48, x + (w + fw) / 2 + 5, boxY + 63, 0xCC9E3422);
            context.drawTextWithShadow(this.textRenderer, fire, x + (w - fw) / 2, boxY + 52, 0xFFFFF0D4);
        } else {
            int cols = Math.min(5, Math.max(1, card.inputs().size()));
            int cellStep = 24;
            int startX = x + (w - cols * cellStep) / 2 + 3;
            int startY = y + 18;
            for (int i = 0; i < card.inputs().size(); i++) {
                int col = i % cols;
                int row = i / cols;
                int sx = startX + col * cellStep;
                int sy = startY + row * cellStep;
                if (sy + 20 > bottomY - 14) break;
                XianxiaUiTheme.drawParchmentSlot(context, sx, sy);
                ItemStack s = card.inputs().get(i).get();
                if (!s.isEmpty()) {
                    context.drawItem(s, sx + 1, sy + 1);
                    this.itemHovers.add(new ItemHoverArea(sx + 1, sy + 1, 16, s));
                }
            }
            if (!card.extraTag().isEmpty()) {
                int rows = Math.min(2, (card.inputs().size() + cols - 1) / cols);
                int noteY = Math.min(bottomY - 16, startY + rows * cellStep + 4);
                drawWrappedTextLiteral(context, Text.literal(card.extraTag()), x + 2, noteY, w - 4, bottomY, XianxiaUiTheme.INK_JADE);
            }
        }
    }

    private void renderRightMultiblockPage(DrawContext context, MultiblockDiagram diagram,
                                           int x, int y, int w, int bottomY,
                                           int mouseX, int mouseY, long now) {
        if (this.autoCycleLayers && now - this.lastAutoCycleMs > 1300L) {
            this.lastAutoCycleMs = now;
            this.selectedLayer = (this.selectedLayer + 1) % diagram.sizeY();
        }

        context.drawText(this.textRenderer, Text.translatable(diagram.titleKey()), x, y + 2, XianxiaUiTheme.INK_TITLE, false);

        // 层级切换按钮：全 / 1层 / 2层 / 3层
        int bx = x;
        int by = y + 16;
        this.buttons.add(new UiButton(bx, by, 20, 13,
                Text.translatable("screen.aura_recovery.compendium.layer_all"),
                this.selectedLayer < 0, 0xFF3E8C7A, false, () -> {
            this.selectedLayer = -1;
            this.autoCycleLayers = false;
            playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.15F);
        }));
        bx += 22;
        for (int ly = 0; ly < diagram.sizeY(); ly++) {
            final int targetLayer = ly;
            this.buttons.add(new UiButton(bx, by, 24, 13,
                    Text.translatable("screen.aura_recovery.compendium.layer_n", ly + 1),
                    this.selectedLayer == ly, 0xFF3E8C7A, false, () -> {
                this.selectedLayer = targetLayer;
                this.autoCycleLayers = false;
                playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.15F);
            }));
            bx += 26;
        }

        // 2.5D 等轴测立面预览区
        int isoCx = x + w / 2;
        int isoCy = y + 84;
        int tileHalfW = 13;
        int tileHalfH = 6;
        int cubeH = 12;

        List<VoxelCell> sorted = new ArrayList<>();
        for (VoxelCell c : diagram.cells()) {
            if (this.selectedLayer < 0 || c.y() == this.selectedLayer) {
                sorted.add(c);
            }
        }
        sorted.sort(Comparator.comparingInt((VoxelCell c) -> c.y() * 100 + (c.x() + c.z()) * 10 + c.x()));

        float cxMid = (diagram.sizeX() - 1) / 2.0F;
        float czMid = (diagram.sizeZ() - 1) / 2.0F;
        float cyMid = (diagram.sizeY() - 1) / 2.0F;

        for (VoxelCell cell : sorted) {
            float rx = cell.x() - cxMid;
            float rz = cell.z() - czMid;
            float ry = cell.y() - cyMid;
            int px = isoCx + Math.round((rx - rz) * tileHalfW);
            int py = isoCy + Math.round((rx + rz) * tileHalfH - ry * cubeH);
            drawIsoCube(context, px, py, tileHalfW - 1, tileHalfH, cubeH,
                    cell.topColor(), cell.leftColor(), cell.rightColor());
            this.renderedVoxels.add(new RenderedVoxel(px, py, cell, cell.stackSupplier().get()));
        }

        // 底部所需材料汇总（带实景图标与悬停提示）
        int matY = bottomY - 22;
        int mx = x + 2;
        for (MaterialLine ml : diagram.materials()) {
            ItemStack st = ml.stackSupplier().get();
            context.drawItem(st, mx, matY);
            this.itemHovers.add(new ItemHoverArea(mx, matY, 16, st));
            String cnt = "×" + ml.count();
            context.drawText(this.textRenderer, cnt, mx + 15, matY + 7, XianxiaUiTheme.INK_TITLE, false);
            mx += 19 + this.textRenderer.getWidth(cnt) + 4;
            if (mx > x + w - 24) break;
        }
    }

    private void renderRightEdgeBookmarks(DrawContext context, int mouseX, int mouseY) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        List<String> ids = CompendiumData.bookmarkedNodeIds(mc.player);
        if (ids.isEmpty()) return;

        int edgeX = (this.selectedNode == null) ? (scrollLeft() + SCROLL_W - 12) : (spreadLeft() + SPREAD_W - 6);
        int startY = (this.selectedNode == null) ? (scrollTop() + 42) : (spreadTop() + 26);

        for (int i = 0; i < Math.min(8, ids.size()); i++) {
            CompendiumNode node = CompendiumRegistry.getNode(ids.get(i));
            if (node == null) continue;
            int ry = startY + i * 23;
            boolean current = (this.selectedNode != null && this.selectedNode.id().equals(node.id()));
            boolean hovered = mouseX >= edgeX && mouseX <= edgeX + 28 && mouseY >= ry && mouseY <= ry + 19;
            int rw = (current || hovered) ? 28 : 22;
            int col = node.book() == CompendiumType.SEEKING_IMMORTALITY ? 0xDD286872 : 0xDDAC3B2E;
            context.fill(edgeX, ry, edgeX + rw, ry + 19, col);
            XianxiaUiTheme.drawBorder(context, edgeX, ry, rw, 19, current ? 0xFFFFE69A : 0xAAC8AA74);
            context.drawItem(node.iconSupplier().get(), edgeX + 4, ry + 1);
            this.itemHovers.add(new ItemHoverArea(edgeX, ry, rw, node.iconSupplier().get()));

            final CompendiumNode target = node;
            this.buttons.add(new UiButton(edgeX, ry, rw, 19, Text.empty(), current, 0xFFD94A3E, false, () -> {
                openNode(target, this.selectedNode != null);
            }));
        }
    }

    private void renderSearchDropdown(DrawContext context, int mouseX, int mouseY) {
        List<CompendiumNode> matches = searchMatches();
        if (matches.isEmpty() || this.searchField == null) return;
        int dx = this.searchField.getX();
        int dy = this.searchField.getY() + 17;
        int dw = 158;
        int rowH = 18;
        int dh = matches.size() * rowH + 4;
        context.fill(dx, dy, dx + dw, dy + dh, 0xF2EFE6D4);
        XianxiaUiTheme.drawBorder(context, dx, dy, dw, dh, 0xCC9A7844);

        for (int i = 0; i < matches.size(); i++) {
            CompendiumNode n = matches.get(i);
            int ry = dy + 2 + i * rowH;
            boolean hovered = mouseX >= dx + 2 && mouseX <= dx + dw - 2 && mouseY >= ry && mouseY <= ry + rowH;
            if (hovered) {
                context.fill(dx + 2, ry, dx + dw - 2, ry + rowH, 0x44C89E54);
            }
            context.drawItem(n.iconSupplier().get(), dx + 4, ry + 1);
            String bookTag = n.book() == CompendiumType.SEEKING_IMMORTALITY ? "[寻仙]" : "[仙工]";
            String name = bookTag + " " + Text.translatable(n.titleKey()).getString();
            if (name.length() > 14) name = name.substring(0, 13) + "…";
            context.drawText(this.textRenderer, name, dx + 23, ry + 5, XianxiaUiTheme.INK_TITLE, false);

            final CompendiumNode target = n;
            this.buttons.add(new UiButton(dx + 2, ry, dw - 4, rowH, Text.empty(), false, 0xFFC89E54, false, () -> {
                openNode(target, false);
            }));
        }
    }

    private void renderButtons(DrawContext context, int mouseX, int mouseY) {
        for (UiButton btn : this.buttons) {
            if (btn.label().getString().isEmpty()) continue; // 图标/丝带类按钮已自绘
            boolean hovered = btn.contains(mouseX, mouseY);
            if (btn.primary()) {
                int bg = hovered ? 0xEE369A88 : (0xDD000000 | (btn.accent() & 0xFFFFFF));
                context.fill(btn.x(), btn.y(), btn.x() + btn.w(), btn.y() + btn.h(), bg);
                XianxiaUiTheme.drawBorder(context, btn.x(), btn.y(), btn.w(), btn.h(), 0xEEF4D894);
                int tw = this.textRenderer.getWidth(btn.label());
                context.drawTextWithShadow(this.textRenderer, btn.label(),
                        btn.x() + (btn.w() - tw) / 2, btn.y() + (btn.h() - 8) / 2, 0xFFFFF6E0);
            } else {
                boolean darkCtx = (this.selectedNode == null);
                int bg = btn.active()
                        ? (darkCtx ? 0xCC3C5468 : 0x55C89E54)
                        : (hovered ? (darkCtx ? 0xBB2C3A4E : 0x38A88856) : (darkCtx ? 0x99182230 : 0x1E8B704D));
                int border = btn.active() ? btn.accent() : (hovered ? 0xCCD8B67A : 0x668C7250);
                context.fill(btn.x(), btn.y(), btn.x() + btn.w(), btn.y() + btn.h(), bg);
                XianxiaUiTheme.drawBorder(context, btn.x(), btn.y(), btn.w(), btn.h(), border);
                int tw = this.textRenderer.getWidth(btn.label());
                int txtCol = darkCtx ? 0xFFF2E6CC : (btn.active() ? XianxiaUiTheme.INK_TITLE : XianxiaUiTheme.INK_TEXT);
                context.drawText(this.textRenderer, btn.label(),
                        btn.x() + (btn.w() - tw) / 2, btn.y() + (btn.h() - 8) / 2, txtCol, darkCtx);
            }
        }
    }

    private void renderTooltips(DrawContext context, int mouseX, int mouseY) {
        // 1. 左侧卷轴书签悬停全名提示
        if (this.selectedNode == null) {
            int sx = scrollLeft();
            int sy = scrollTop();
            List<CompendiumTab> tabs = CompendiumRegistry.tabsFor(this.bookType);
            int tabH = tabs.size() > 9 ? 20 : 25;
            int tabGap = tabs.size() > 9 ? 2 : 3;
            int totalTabH = tabs.size() * tabH + (tabs.size() - 1) * tabGap;
            int tabStartY = sy + Math.max(16, (SCROLL_H - totalTabH) / 2);
            for (int i = 0; i < tabs.size(); i++) {
                int ty = tabStartY + i * (tabH + tabGap);
                if (mouseX >= sx - 20 && mouseX <= sx + 14 && mouseY >= ty && mouseY <= ty + tabH) {
                    context.drawTooltip(this.textRenderer, List.of(Text.translatable(tabs.get(i).titleKey())), mouseX, mouseY);
                    return;
                }
            }

            // 星图节点悬停卡片提示
            int canvasX = sx + 26;
            int canvasY = sy + 39;
            int canvasW = SCROLL_W - 52;
            int canvasH = SCROLL_H - 66;
            if (mouseX >= canvasX && mouseX <= canvasX + canvasW && mouseY >= canvasY && mouseY <= canvasY + canvasH) {
                int originX = canvasX + canvasW / 2 + (int) Math.round(this.panX);
                int originY = canvasY + canvasH / 2 + (int) Math.round(this.panY);
                int half = Math.max(10, Math.round(NODE_HALF * Math.min(1.15F, this.zoom)));
                for (CompendiumNode node : CompendiumRegistry.nodesForTab(this.activeTabId)) {
                    int nx = originX + Math.round(node.gridX() * GRID_STEP * this.zoom);
                    int ny = originY + Math.round(node.gridY() * GRID_STEP * this.zoom);
                    if (Math.abs(mouseX - nx) <= half && Math.abs(mouseY - ny) <= half) {
                        List<Text> tip = new ArrayList<>();
                        if (isNodeUnlocked(node)) {
                            tip.add(Text.translatable(node.titleKey()).withColor(this.bookType.accentColor()));
                            if (!node.authorKey().isEmpty()) {
                                tip.add(Text.translatable(node.authorKey()).withColor(0xFFD8B078));
                            }
                            tip.add(Text.translatable(node.hintKey()).withColor(0xFFC8C2B6));
                            if (node.diagram() != null) {
                                tip.add(Text.translatable("screen.aura_recovery.compendium.has_blueprint").withColor(0xFF7BE8D8));
                            }
                            tip.add(Text.translatable("screen.aura_recovery.compendium.click_to_read").withColor(0xFF9AA4AE));
                        } else if (isNodeFrontier(node)) {
                            tip.add(Text.translatable("screen.aura_recovery.compendium.locked_frontier").withColor(0xFFE0C27A));
                            tip.add(Text.translatable(node.hintKey()).withColor(0xFFB8B2A6));
                        } else {
                            tip.add(Text.translatable("screen.aura_recovery.compendium.locked_deep").withColor(0xFF8A92A0));
                        }
                        context.drawTooltip(this.textRenderer, tip, mouseX, mouseY);
                        return;
                    }
                }
            }
        }

        // 2. 多方块等轴测单格悬停检视
        for (int i = this.renderedVoxels.size() - 1; i >= 0; i--) {
            RenderedVoxel rv = this.renderedVoxels.get(i);
            if (Math.abs(mouseX - rv.cx()) <= 11 && Math.abs(mouseY - rv.cy()) <= 10) {
                List<Text> tip = new ArrayList<>();
                tip.add(rv.stack().getName());
                tip.add(Text.translatable("screen.aura_recovery.compendium.voxel_coord",
                        rv.cell().y() + 1, rv.cell().x() + 1, rv.cell().z() + 1).withColor(0xFF9AC8C0));
                if (!rv.cell().noteKey().isEmpty()) {
                    tip.add(Text.translatable(rv.cell().noteKey()).withColor(0xFFE6D4A8));
                }
                context.drawTooltip(this.textRenderer, tip, mouseX, mouseY);
                return;
            }
        }

        // 3. 配方卡 / 图鉴格真实物品悬浮提示
        for (ItemHoverArea area : this.itemHovers) {
            if (area.contains(mouseX, mouseY) && !area.stack().isEmpty()) {
                context.drawItemTooltip(this.textRenderer, area.stack(), mouseX, mouseY);
                return;
            }
        }
    }

    // =========================================================================
    // 鼠标与键盘交互
    // =========================================================================
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x();
        double my = click.y();

        // 1. 优先响应搜索框点击
        if (this.selectedNode == null && this.searchField != null
                && this.searchField.visible && this.searchField.mouseClicked(click, doubled)) {
            this.setFocused(this.searchField);
            return true;
        }

        // 2. 响应按钮与下拉检索项（后注册的下拉项在最上方，倒序匹配）
        if (click.button() == 0) {
            for (int i = this.buttons.size() - 1; i >= 0; i--) {
                UiButton btn = this.buttons.get(i);
                if (btn.contains(mx, my)) {
                    btn.onClick().run();
                    return true;
                }
            }
        }

        // 3. 右键关闭双页回星图
        if (this.selectedNode != null && click.button() == 1) {
            goBack();
            return true;
        }

        // 4. 星图画布点击节点 / 拖拽平移
        if (this.selectedNode == null && click.button() == 0) {
            int sx = scrollLeft();
            int sy = scrollTop();
            int canvasX = sx + 26;
            int canvasY = sy + 39;
            int canvasW = SCROLL_W - 52;
            int canvasH = SCROLL_H - 66;
            if (mx >= canvasX && mx <= canvasX + canvasW && my >= canvasY && my <= canvasY + canvasH) {
                this.draggingCanvas = true;
                this.dragMoved = false;
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (this.selectedNode == null && this.draggingCanvas) {
            this.panX = MathHelper.clamp(this.panX + offsetX, -220.0, 220.0);
            this.panY = MathHelper.clamp(this.panY + offsetY, -220.0, 220.0);
            if (Math.abs(offsetX) > 1.0 || Math.abs(offsetY) > 1.0) {
                this.dragMoved = true;
            }
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (this.selectedNode == null && this.draggingCanvas) {
            this.draggingCanvas = false;
            if (!this.dragMoved) {
                tryOpenNodeAt(click.x(), click.y());
            }
            return true;
        }
        return super.mouseReleased(click);
    }

    private void tryOpenNodeAt(double mx, double my) {
        int sx = scrollLeft();
        int sy = scrollTop();
        int canvasX = sx + 26;
        int canvasY = sy + 39;
        int canvasW = SCROLL_W - 52;
        int canvasH = SCROLL_H - 66;
        int originX = canvasX + canvasW / 2 + (int) Math.round(this.panX);
        int originY = canvasY + canvasH / 2 + (int) Math.round(this.panY);
        int half = Math.max(10, Math.round(NODE_HALF * Math.min(1.15F, this.zoom)));

        for (CompendiumNode node : CompendiumRegistry.nodesForTab(this.activeTabId)) {
            int nx = originX + Math.round(node.gridX() * GRID_STEP * this.zoom);
            int ny = originY + Math.round(node.gridY() * GRID_STEP * this.zoom);
            if (Math.abs(mx - nx) <= half && Math.abs(my - ny) <= half) {
                if (isNodeUnlocked(node)) {
                    openNode(node, false);
                } else {
                    playSound(SoundEvents.BLOCK_WOODEN_BUTTON_CLICK_OFF, 0.4F, 0.8F);
                }
                return;
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (this.selectedNode == null) {
            this.zoom = MathHelper.clamp(this.zoom + (float) verticalAmount * 0.10F, 0.70F, 1.45F);
            return true;
        }
        // 双页书模式下：悬停右侧要诀框优先滚轮滚动要诀，其余区域滚轮直接翻页！
        if (this.guideMaxScrollLines > 0
                && mouseX >= this.lastGuideX && mouseX <= this.lastGuideX + this.lastGuideW
                && mouseY >= this.lastGuideY && mouseY <= this.lastGuideY + this.lastGuideH) {
            int step = verticalAmount > 0 ? -1 : 1;
            this.guideScrollLines = Math.clamp(this.guideScrollLines + step, 0, this.guideMaxScrollLines);
            return true;
        }
        if (this.lastTotalLeftPages > 1 && verticalAmount != 0) {
            int nextPage = Math.clamp(this.currentPage + (verticalAmount > 0 ? -1 : 1), 0, this.lastTotalLeftPages - 1);
            if (nextPage != this.currentPage) {
                this.currentPage = nextPage;
                this.pageTurnedMs = Util.getMeasuringTimeMs();
                playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.5F, verticalAmount > 0 ? 1.05F : 1.12F);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (this.selectedNode != null) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
                closeSpread();
                return true;
            }
            if (input.key() == GLFW.GLFW_KEY_LEFT && this.currentPage > 0) {
                this.currentPage--;
                this.pageTurnedMs = Util.getMeasuringTimeMs();
                playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.5F, 1.05F);
                return true;
            }
            if (input.key() == GLFW.GLFW_KEY_RIGHT && this.currentPage + 1 < this.lastTotalLeftPages) {
                this.currentPage++;
                this.pageTurnedMs = Util.getMeasuringTimeMs();
                playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 0.5F, 1.12F);
                return true;
            }
        }
        if (this.selectedNode == null && this.searchField != null && this.searchField.isFocused()) {
            if (this.searchField.keyPressed(input)) {
                return true;
            }
        }
        return super.keyPressed(input);
    }

    // =========================================================================
    // 绘图辅助函数（星盘微光、流光连线、等轴测方块、分页排版、星屑粒子）
    // =========================================================================
    private void renderRotatingAstrolabe(DrawContext ctx, int cx, int cy, long now, boolean seeking) {
        double angle = (now * 0.00025) % (Math.PI * 2.0);
        int col = seeking ? 0x267AE8D8 : 0x26E8BA66;
        for (int k = 0; k < 8; k++) {
            double a = angle + k * (Math.PI / 4.0);
            int x1 = cx + (int) Math.round(Math.cos(a) * 48.0);
            int y1 = cy + (int) Math.round(Math.sin(a) * 48.0);
            int x2 = cx + (int) Math.round(Math.cos(a) * 96.0);
            int y2 = cy + (int) Math.round(Math.sin(a) * 96.0);
            drawThickLine(ctx, x1, y1, x2, y2, col);
        }
    }

    private void drawWrappedPageText(DrawContext ctx, String key, int x, int y, int maxW, int maxY, int color) {
        drawWrappedTextLiteral(ctx, Text.translatable(key), x, y, maxW, maxY, color);
    }

    private void drawWrappedTextLiteral(DrawContext ctx, Text text, int x, int y, int maxW, int maxY, int color) {
        List<OrderedText> lines = this.textRenderer.wrapLines(text, maxW);
        int cy = y;
        for (OrderedText line : lines) {
            if (cy + 10 > maxY) break;
            ctx.drawText(this.textRenderer, line, x, cy, color, false);
            cy += 11;
        }
    }

    private static void drawThickLine(DrawContext ctx, int x0, int y0, int x1, int y1, int argb) {
        int steps = Math.max(1, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) / 2);
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            int px = Math.round(x0 + (x1 - x0) * t);
            int py = Math.round(y0 + (y1 - y0) * t);
            ctx.fill(px, py, px + 2, py + 2, argb);
        }
    }

    private static void drawIsoCube(DrawContext ctx, int cx, int cy, int hw, int hh, int h,
                                    int topCol, int leftCol, int rightCol) {
        // 顶面菱形
        for (int dy = -hh; dy <= hh; dy++) {
            int span = Math.max(0, hw - Math.abs(dy) * hw / Math.max(1, hh));
            ctx.fill(cx - span, cy - h + dy, cx + span + 1, cy - h + dy + 1, topCol);
        }
        // 左右立面
        for (int dx = 0; dx <= hw; dx++) {
            int yOff = dx * hh / Math.max(1, hw);
            ctx.fill(cx - hw + dx, cy - h + yOff, cx - hw + dx + 1, cy + yOff + 1, leftCol);
            ctx.fill(cx + hw - dx, cy - h + yOff, cx + hw - dx + 1, cy + yOff + 1, rightCol);
        }
    }

    private void spawnSparks(float x, float y, int count, int color) {
        long now = Util.getMeasuringTimeMs();
        for (int i = 0; i < count; i++) {
            double a = (Math.PI * 2.0 * i) / count + (now % 13) * 0.1;
            float spd = 0.04F + (i % 3) * 0.025F;
            this.sparks.add(new SparkParticle(x, y, (float) Math.cos(a) * spd, (float) Math.sin(a) * spd, color, now));
        }
    }

    private void renderSparks(DrawContext ctx, long now) {
        this.sparks.removeIf(s -> now - s.bornMs() > 520L);
        for (SparkParticle s : this.sparks) {
            float dt = (now - s.bornMs());
            float life = 1.0F - dt / 520.0F;
            int px = Math.round(s.x() + s.vx() * dt);
            int py = Math.round(s.y() + s.vy() * dt);
            int alpha = Math.clamp(Math.round(life * 220.0F), 10, 220);
            ctx.fill(px, py, px + 2, py + 2, (alpha << 24) | (s.color() & 0xFFFFFF));
        }
    }

    private void playSound(net.minecraft.sound.SoundEvent sound, float vol, float pitch) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            mc.player.playSound(sound, vol, pitch);
        }
    }
}
