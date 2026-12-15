package com.qingning.aura_recovery.animation;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.text.Text;

/**
 * 客户端动作引擎快捷调试命令：
 * <ul>
 *   <li>{@code /aura_anim reload}：热重载内置与本地 {@code config/aura_recovery/animations/} 下的全部 JSON 动作；</li>
 *   <li>{@code /aura_anim list}：列出当前已加载的所有动作剪辑 ID；</li>
 *   <li>{@code /aura_anim play <id>}：在当前玩家身上立即播放指定动作（按 F5 观察多关节效果）；</li>
 *   <li>{@code /aura_anim stop}：停止正在播放的测试动作。</li>
 * </ul>
 */
@Environment(EnvType.CLIENT)
public final class AnimationClientCommands {

    private AnimationClientCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("aura_anim")
                        .then(ClientCommandManager.literal("reload")
                                .executes(ctx -> {
                                    AnimationRegistry.reload();
                                    ctx.getSource().sendFeedback(Text.literal("✦ 已热重载 " + AnimationRegistry.allIds().size() + " 个仙侠关键帧动作。")
                                            .withColor(0xFF7BE8D4));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("list")
                                .executes(ctx -> {
                                    String list = String.join(", ", AnimationRegistry.allIds());
                                    ctx.getSource().sendFeedback(Text.literal("✦ 已加载动作 [" + AnimationRegistry.allIds().size() + "]：" + list)
                                            .withColor(0xFFF7DF9C));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("play")
                                .then(ClientCommandManager.argument("id", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            for (String id : AnimationRegistry.allIds()) {
                                                builder.suggest(id);
                                            }
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            String id = StringArgumentType.getString(ctx, "id");
                                            var player = ctx.getSource().getPlayer();
                                            if (EntityAnimationController.play(player.getId(), id, 1.0F)) {
                                                ctx.getSource().sendFeedback(Text.literal("✦ 正在播放动作：" + id + "（可按 F5 观察）")
                                                        .withColor(0xFF7BE8D4));
                                                return 1;
                                            }
                                            ctx.getSource().sendError(Text.literal("未找到动作 ID：" + id + "（可用 /aura_anim list 查看）"));
                                            return 0;
                                        })))
                        .then(ClientCommandManager.literal("editor")
                                .executes(ctx -> {
                                    com.qingning.aura_recovery.animation.client.AnimationEditorScreen.open("");
                                    return 1;
                                })
                                .then(ClientCommandManager.argument("id", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            for (String id : AnimationRegistry.allIds()) {
                                                builder.suggest(id);
                                            }
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            String id = StringArgumentType.getString(ctx, "id");
                                            com.qingning.aura_recovery.animation.client.AnimationEditorScreen.open(id);
                                            return 1;
                                        })))
                        .then(ClientCommandManager.literal("stop")
                                .executes(ctx -> {
                                    EntityAnimationController.stop(ctx.getSource().getPlayer().getId());
                                    ctx.getSource().sendFeedback(Text.literal("✦ 已停止动作预览。").withColor(0xFFD2AD62));
                                    return 1;
                                }))
                )
        );
    }
}
