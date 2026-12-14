package com.returnbydeath;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ReturnManager {
    private static final Map<UUID, Checkpoint> CHECKPOINTS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> RETURNS_USED = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> TOTAL_DEATHS = new ConcurrentHashMap<>();

    private ReturnManager() {}

    /** A spot is "safe enough" to be worth saving: standing on the ground, healthy, not burning or swimming. */
    public static boolean isSafeSpot(ServerPlayer player) {
        return player.isAlive()
                && !player.isSpectator()
                && !player.isSleeping()
                && player.onGround()
                && !player.isOnFire()
                && !player.isInWater()
                && !player.isInLava()
                && player.getHealth() >= player.getMaxHealth() * 0.5f;
    }

    public static void save(ServerPlayer player) {
        Inventory inv = player.getInventory();
        List<ItemStack> copy = new ArrayList<>(inv.getContainerSize());
        for (int i = 0; i < inv.getContainerSize(); i++) {
            copy.add(inv.getItem(i).copy());
        }

        Checkpoint checkpoint = new Checkpoint(
                player.level().dimension(),
                player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(),
                player.getHealth(),
                player.getFoodData().getFoodLevel(),
                player.getFoodData().getSaturationLevel(),
                copy,
                player.level().getGameTime());

        CHECKPOINTS.put(player.getUUID(), checkpoint);
        RETURNS_USED.remove(player.getUUID());
    }

    public static boolean hasCheckpoint(ServerPlayer player) {
        return CHECKPOINTS.containsKey(player.getUUID());
    }

    public static Checkpoint getCheckpoint(ServerPlayer player) {
        return CHECKPOINTS.get(player.getUUID());
    }

    public static int getReturnsUsed(ServerPlayer player) {
        return RETURNS_USED.getOrDefault(player.getUUID(), 0);
    }

    public static int getTotalDeaths(ServerPlayer player) {
        return TOTAL_DEATHS.getOrDefault(player.getUUID(), 0);
    }

    public static void forget(ServerPlayer player) {
        CHECKPOINTS.remove(player.getUUID());
        RETURNS_USED.remove(player.getUUID());
        TOTAL_DEATHS.remove(player.getUUID());
    }

    /**
     * Called when the player is about to die.
     *
     * @return true if the player was returned (the death must be cancelled), false if they should die normally.
     */
    public static boolean tryReturn(ServerPlayer player) {
        UUID id = player.getUUID();
        Checkpoint cp = CHECKPOINTS.get(id);
        if (cp == null) {
            return false;
        }

        int used = RETURNS_USED.getOrDefault(id, 0);
        if (used >= Config.MAX_RETURNS.get()) {
            // This checkpoint keeps killing the player. Give up on it and let them die for real.
            CHECKPOINTS.remove(id);
            RETURNS_USED.remove(id);
            return false;
        }

        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return false;
        }
        ServerLevel target = server.getLevel(cp.dimension());
        if (target == null) {
            return false;
        }

        RETURNS_USED.put(id, used + 1);
        TOTAL_DEATHS.merge(id, 1, Integer::sum);

        // Clear everything that could kill the player again right away.
        player.removeAllEffects();
        player.clearFire();
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.setAirSupply(player.getMaxAirSupply());

        // Rewind position (and dimension).
        player.teleportTo(target, cp.x(), cp.y(), cp.z(), Set.of(), cp.yRot(), cp.xRot(), true);

        // Rewind body.
        player.setHealth(Math.max(1.0f, Math.min(cp.health(), player.getMaxHealth())));
        player.getFoodData().setFoodLevel(cp.food());
        player.getFoodData().setSaturation(cp.saturation());

        if (Config.RESTORE_INVENTORY.get()) {
            Inventory inv = player.getInventory();
            int size = Math.min(inv.getContainerSize(), cp.inventory().size());
            for (int i = 0; i < size; i++) {
                inv.setItem(i, cp.inventory().get(i).copy());
            }
            player.inventoryMenu.broadcastChanges();
        }

        // Experience is deliberately left untouched: you lose the world, not your memories.

        if (Config.AFTER_EFFECTS.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0));
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0));
        }

        target.playSound(null, cp.x(), cp.y(), cp.z(),
                SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0f, 0.5f);

        int left = Config.MAX_RETURNS.get() - (used + 1);
        player.sendSystemMessage(Component.literal(
                "You died. The world rewinds... (Return by Death #" + getTotalDeaths(player)
                        + ", " + left + " more from this checkpoint)"));
        return true;
    }
}
