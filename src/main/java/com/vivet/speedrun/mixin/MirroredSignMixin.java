package com.vivet.speedrun.mixin;

import com.vivet.speedrun.client.replay.OwnScreens;

import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSignEditScreen.class)
public abstract class MirroredSignMixin {
    @Redirect(method = "removed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void vivet$saveNothing(ClientPacketListener connection, Packet<?> save) {
        if (!OwnScreens.isMirror(this)) connection.send(save);
    }

    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void vivet$stillValid(CallbackInfoReturnable<Boolean> callback) {
        if (OwnScreens.isMirror(this)) callback.setReturnValue(true);
    }
}
