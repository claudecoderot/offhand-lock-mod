package com.offhandlock;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class OffhandLockConfig {
    public enum Mode {
        TOTEM_AND_SHIELD("mode.offhandlock.both"),
        TOTEM_ONLY("mode.offhandlock.totem"),
        SHIELD_ONLY("mode.offhandlock.shield");

        public final String translationKey;
        Mode(String key) { this.translationKey = key; }
        public Mode next() { return values()[(ordinal() + 1) % values().length]; }
    }

    public boolean enabled = true;
    public Mode mode = Mode.TOTEM_AND_SHIELD;
    public boolean showHud = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("offhandlock.json");
    private static OffhandLockConfig instance;

    public static synchronized OffhandLockConfig get() {
        if (instance == null) {
            OffhandLockConfig loaded = null;
            try {
                if (Files.exists(PATH)) {
                    loaded = GSON.fromJson(Files.readString(PATH), OffhandLockConfig.class);
                }
            } catch (Exception ignored) { /* corrupt config -> defaults */ }
            instance = loaded != null ? loaded : new OffhandLockConfig();
            if (instance.mode == null) instance.mode = Mode.TOTEM_AND_SHIELD;
        }
        return instance;
    }

    public static synchronized void save() {
        try {
            Files.writeString(PATH, GSON.toJson(get()));
        } catch (IOException ignored) { }
    }

    /** True if this stack may enter the offhand. Empty stacks and a disabled lock always pass. */
    public boolean allows(ItemStack stack) {
        if (!enabled || stack.isEmpty()) return true;
        boolean totem = stack.isOf(Items.TOTEM_OF_UNDYING);
        boolean shield = stack.isOf(Items.SHIELD);
        return switch (mode) {
            case TOTEM_AND_SHIELD -> totem || shield;
            case TOTEM_ONLY -> totem;
            case SHIELD_ONLY -> shield;
        };
    }
}
