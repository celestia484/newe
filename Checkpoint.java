package com.returnbydeath;

import java.util.List;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Snapshot of a player's state. Held in memory only (cleared on server restart / logout). */
public record Checkpoint(
        ResourceKey<Level> dimension,
        double x, double y, double z,
        float yRot, float xRot,
        float health,
        int food,
        float saturation,
        List<ItemStack> inventory,
        long gameTime) {
}
