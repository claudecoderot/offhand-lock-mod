package com.offhandlock.mixin;

import com.offhandlock.OffhandLockClient;
import com.offhandlock.OffhandLockConfig;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blocks inventory clicks that would put a disallowed item in the offhand.
 * Cancelling at HEAD skips both the local prediction and the packet, so client and server never desync.
 */
@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
    private static final int OFFHAND_SLOT = 45; // offhand slot id in the player inventory screen

    @Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    private void offhandlock$guard(int syncId, int slotId, int button, SlotActionType actionType,
                                   PlayerEntity player, CallbackInfo ci) {
        OffhandLockConfig cfg = OffhandLockConfig.get();
        if (!cfg.enabled) return;

        ScreenHandler handler = player.currentScreenHandler;
        if (handler.syncId != syncId) return;
        boolean inPlayerScreen = handler instanceof PlayerScreenHandler;
        ItemStack offending = ItemStack.EMPTY;

        switch (actionType) {
            // Placing / dragging the cursor stack onto the offhand slot
            case PICKUP, QUICK_CRAFT -> {
                if (inPlayerScreen && slotId == OFFHAND_SLOT) offending = handler.getCursorStack();
            }
            // Number keys or the swap-hands key while hovering a slot
            case SWAP -> {
                if (slotId >= 0 && slotId < handler.slots.size()) {
                    boolean onOffhandSlot = inPlayerScreen && slotId == OFFHAND_SLOT;
                    if (button == 40 && !onOffhandSlot) {
                        offending = handler.getSlot(slotId).getStack();
                    } else if (onOffhandSlot && button >= 0 && button < 9) {
                        offending = player.getInventory().getStack(button);
                    }
                }
            }
            // Shift-clicking a shield auto-equips it to an empty offhand
            case QUICK_MOVE -> {
                if (inPlayerScreen && slotId != OFFHAND_SLOT && slotId >= 0 && slotId < handler.slots.size()
                        && !handler.getSlot(OFFHAND_SLOT).hasStack()) {
                    ItemStack s = handler.getSlot(slotId).getStack();
                    if (s.isOf(Items.SHIELD)) offending = s;
                }
            }
            default -> { }
        }

        if (!offending.isEmpty() && !cfg.allows(offending)) {
            OffhandLockClient.notifyBlocked(offending);
            ci.cancel();
        }
    }
}
