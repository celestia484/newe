package com.returnbydeath;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue AUTOSAVE_SECONDS = BUILDER
            .comment("Seconds between automatic checkpoints (only saved while the player is somewhere safe). 0 disables autosave.")
            .defineInRange("autosaveSeconds", 300, 0, 86400);

    public static final ModConfigSpec.BooleanValue SAVE_ON_SLEEP = BUILDER
            .comment("Save a checkpoint whenever the player wakes up from a bed.")
            .define("saveOnSleep", true);

    public static final ModConfigSpec.BooleanValue ALLOW_MANUAL_SAVE = BUILDER
            .comment("Let players set a checkpoint themselves with /returnbydeath save.")
            .define("allowManualSave", true);

    public static final ModConfigSpec.BooleanValue RESTORE_INVENTORY = BUILDER
            .comment("Restore the inventory to what it was at the checkpoint (items gained since then are lost).")
            .define("restoreInventory", true);

    public static final ModConfigSpec.IntValue MAX_RETURNS = BUILDER
            .comment("How many times in a row the same checkpoint may be used. Prevents infinite death loops",
                    "(e.g. a checkpoint next to lava). After this, the player dies normally.")
            .defineInRange("maxReturnsPerCheckpoint", 3, 1, 100);

    public static final ModConfigSpec.BooleanValue AFTER_EFFECTS = BUILDER
            .comment("Apply a short nausea/darkness effect after returning.")
            .define("afterEffects", true);

    static final ModConfigSpec SPEC = BUILDER.build();
}
