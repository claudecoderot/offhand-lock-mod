package com.offhandlock;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

public class OffhandLockClient implements ClientModInitializer {
    private static KeyBinding toggleKey;
    private static KeyBinding modeKey;
    private static volatile long lastBlockedMs = 0;
    private static long lastMessageMs = 0;

    @Override
    public void onInitializeClient() {
        OffhandLockConfig.get();
        // Defaults are K / J; rebind them under Controls > "Offhand Lock".
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.offhandlock.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, "category.offhandlock"));
        modeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.offhandlock.mode", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, "category.offhandlock"));

        ClientTickEvents.END_CLIENT_TICK.register(OffhandLockClient::tick);
        HudRenderCallback.EVENT.register(OffhandLockHud::render);
    }

    private static void tick(MinecraftClient client) {
        OffhandLockConfig cfg = OffhandLockConfig.get();

        while (toggleKey.wasPressed()) {
            if (client.player == null) continue;
            cfg.enabled = !cfg.enabled;
            OffhandLockConfig.save();
            client.player.sendMessage(Text.translatable(cfg.enabled
                    ? "message.offhandlock.enabled" : "message.offhandlock.disabled")
                    .formatted(cfg.enabled ? Formatting.GREEN : Formatting.GRAY), true);
            click(client, cfg.enabled ? 1.3f : 0.8f);
        }

        while (modeKey.wasPressed()) {
            if (client.player == null) continue;
            cfg.mode = cfg.mode.next();
            OffhandLockConfig.save();
            client.player.sendMessage(Text.translatable("message.offhandlock.mode",
                    Text.translatable(cfg.mode.translationKey)).formatted(Formatting.AQUA), true);
            click(client, 1.0f);
        }
    }

    private static void click(MinecraftClient client, float pitch) {
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    /** Called by the mixins whenever an offhand change is blocked. */
    public static void notifyBlocked(ItemStack offending) {
        long now = System.currentTimeMillis();
        lastBlockedMs = now;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && now - lastMessageMs > 600) { // rate-limit so spam-clicking isn't noisy
            lastMessageMs = now;
            client.player.sendMessage(Text.translatable("message.offhandlock.blocked",
                    offending.getName()).formatted(Formatting.RED), true);
        }
    }

    public static long lastBlockedMs() { return lastBlockedMs; }
}
