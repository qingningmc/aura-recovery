package com.qingning.aura_recovery.npc;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.qingning.aura_recovery.entity.ModEntities;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.command.DefaultPermissions;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import java.util.Arrays;

/**
 * 九州匠人快捷调试与基地安置指令：
 * <ul>
 *   <li>{@code /artisan spawn <id>}：在当前位置召唤指定匠人并自动将其固定居所锚定于此；</li>
 *   <li>{@code /artisan list}：列出 6 位九州匠人编号与所属州域。</li>
 * </ul>
 */
public final class ArtisanCommands {

    private ArtisanCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
                CommandManager.literal("artisan")
                        .then(CommandManager.literal("list")
                                .executes(ctx -> {
                                    for (ArtisanProfile p : ArtisanProfile.values()) {
                                        ctx.getSource().sendFeedback(() -> Text.literal(
                                                "• " + p.id() + " — " + p.realName() + "（「" + p.nickname()
                                                        + "」 · " + p.craftName() + " · " + p.homeProvinceName() + "）"), false);
                                    }
                                    return 1;
                                }))
                        .then(CommandManager.literal("spawn")
                                .requires(src -> src.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS))
                                .then(CommandManager.argument("id", StringArgumentType.word())
                                        .suggests((ctx, b) -> CommandSource.suggestMatching(
                                                Arrays.stream(ArtisanProfile.values()).map(ArtisanProfile::id), b))
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                            String raw = StringArgumentType.getString(ctx, "id");
                                            ArtisanProfile profile = ArtisanProfile.byId(raw);
                                            ServerWorld sw = (ServerWorld) player.getEntityWorld();
                                            ArtisanNpcEntity npc = ModEntities.ARTISAN_NPC.create(sw, SpawnReason.COMMAND);
                                            if (npc == null) {
                                                return 0;
                                            }
                                            npc.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), 0.0F);
                                            npc.setProfile(profile);
                                            npc.setHomeAnchor(player.getBlockPos(), 14);
                                            sw.spawnEntity(npc);
                                            ctx.getSource().sendFeedback(() -> Text.literal(
                                                    "✦ 已安置九州匠人【" + profile.realName() + "（「" + profile.nickname()
                                                            + "」）】并锚定居所于当前坐标！"), true);
                                            return 1;
                                        })))
        ));
    }
}
