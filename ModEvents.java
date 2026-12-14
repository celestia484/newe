package com.returnbydeath;

import com.mojang.brigadier.CommandDispatcher;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = ReturnByDeath.MOD_ID)
public class ModEvents {

    /** The heart of the mod: cancel the death and rewind the player. Totems of Undying still take priority. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && ReturnManager.tryReturn(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !ReturnManager.hasCheckpoint(player)) {
            ReturnManager.save(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ReturnManager.forget(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        int seconds = Config.AUTOSAVE_SECONDS.get();
        if (seconds <= 0 || player.tickCount == 0 || player.tickCount % (seconds * 20) != 0) {
            return;
        }
        if (ReturnManager.isSafeSpot(player)) {
            ReturnManager.save(player);
            player.sendSystemMessage(Component.literal("Checkpoint saved."));
        }
    }

    @SubscribeEvent
    public static void onWake(PlayerWakeUpEvent event) {
        if (!Config.SAVE_ON_SLEEP.get() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        MinecraftServer server = player.level().getServer();
        if (server != null) {
            // Wait a tick so the player has actually left the bed before we snapshot.
            server.execute(() -> {
                if (player.isAlive() && ReturnManager.isSafeSpot(player)) {
                    ReturnManager.save(player);
                    player.sendSystemMessage(Component.literal("Checkpoint saved."));
                }
            });
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("returnbydeath")
                .then(Commands.literal("save").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (!Config.ALLOW_MANUAL_SAVE.get()) {
                        ctx.getSource().sendFailure(Component.literal("Manual checkpoints are disabled on this server."));
                        return 0;
                    }
                    if (!ReturnManager.isSafeSpot(player)) {
                        ctx.getSource().sendFailure(Component.literal(
                                "Not a safe spot: stand on solid ground, out of water/lava/fire, with at least half health."));
                        return 0;
                    }
                    ReturnManager.save(player);
                    ctx.getSource().sendSuccess(() -> Component.literal("Checkpoint saved."), false);
                    return 1;
                }))
                .then(Commands.literal("status").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    Checkpoint cp = ReturnManager.getCheckpoint(player);
                    if (cp == null) {
                        ctx.getSource().sendSuccess(() -> Component.literal("No checkpoint saved."), false);
                        return 1;
                    }
                    long ageSeconds = Math.max(0, (player.level().getGameTime() - cp.gameTime()) / 20);
                    String msg = String.format("Checkpoint at %.0f, %.0f, %.0f (%s), saved %ds ago. Returns used: %d/%d. Total returns: %d.",
                            cp.x(), cp.y(), cp.z(), cp.dimension().identifier(), ageSeconds,
                            ReturnManager.getReturnsUsed(player), Config.MAX_RETURNS.get(),
                            ReturnManager.getTotalDeaths(player));
                    ctx.getSource().sendSuccess(() -> Component.literal(msg), false);
                    return 1;
                })));
    }
}
