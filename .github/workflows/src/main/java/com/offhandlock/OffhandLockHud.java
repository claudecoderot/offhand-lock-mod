package com.offhandlock;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** Small badge above the offhand slot showing what is allowed (or OFF). */
public final class OffhandLockHud {
    private static final ItemStack TOTEM = new ItemStack(Items.TOTEM_OF_UNDYING);
    private static final ItemStack SHIELD = new ItemStack(Items.SHIELD);

    private OffhandLockHud() {}

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        OffhandLockConfig cfg = OffhandLockConfig.get();
        if (mc.player == null || mc.options.hudHidden || !cfg.showHud) return;

        int icons = cfg.mode == OffhandLockConfig.Mode.TOTEM_AND_SHIELD ? 2 : 1;
        Text off = Text.translatable("hud.offhandlock.off");
        int textW = cfg.enabled ? 0 : mc.textRenderer.getWidth(off) + 4;
        int w = icons * 18 + 4 + textW;
        int h = 22;

        int right = ctx.getScaledWindowWidth() / 2 - 91 - 4;     // just left of the hotbar
        int x = right - w;
        int y = ctx.getScaledWindowHeight() - 23 - h - 2;        // just above the offhand slot

        boolean flash = System.currentTimeMillis() - OffhandLockClient.lastBlockedMs() < 350;
        int border = flash ? 0xFFFF5555 : (cfg.enabled ? 0xFF55FF55 : 0xFF777777);

        ctx.fill(x, y, x + w, y + h, 0x90000000);
        ctx.drawBorder(x, y, w, h, border);

        int ix = x + 3;
        boolean showTotem = cfg.mode != OffhandLockConfig.Mode.SHIELD_ONLY;
        boolean showShield = cfg.mode != OffhandLockConfig.Mode.TOTEM_ONLY;
        if (showTotem) { ctx.drawItem(TOTEM, ix, y + 3); ix += 18; }
        if (showShield) { ctx.drawItem(SHIELD, ix, y + 3); ix += 18; }

        if (!cfg.enabled) {
            ctx.fill(x + 1, y + 1, x + 3 + icons * 18, y + h - 1, 0xA0000000); // dim icons
            ctx.drawText(mc.textRenderer, off, ix + 1, y + 7, 0xFFAAAAAA, true);
        }
    }
}
