package com.offhandlock.mixin;

import com.offhandlock.OffhandLockClient;
import com.offhandlock.OffhandLockConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blocks the "swap hands" key (default F) when it would put a disallowed item in the offhand. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
    private void offhandlock$filterSwap(Packet<?> packet, CallbackInfo ci) {
        if (packet instanceof PlayerActionC2SPacket action
                && action.getAction() == PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            ItemStack mainHand = mc.player.getMainHandStack(); // this is what would land in the offhand
            if (!OffhandLockConfig.get().allows(mainHand)) {
                OffhandLockClient.notifyBlocked(mainHand);
                ci.cancel();
            }
        }
    }
}
