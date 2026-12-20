package com.vivet.speedrun.mixin;

import com.vivet.speedrun.client.replay.ReplayPlayback;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SlotWidget.class)
public abstract class ReplaySlotMixin {
    @Shadow
    @Final
    protected Minecraft minecraft;

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void vivet$noBundleScroll(double x, double y, double scrollX, double scrollY,
                                      CallbackInfoReturnable<Boolean> callback) {
        if (replayed()) callback.setReturnValue(true);
    }

    @Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
    private void vivet$noBundlePick(ContainerInput input, CallbackInfo callback) {
        if (replayed()) callback.cancel();
    }

    private boolean replayed() {
        return this.minecraft.gui.screen() instanceof AbstractContainerScreen<?> screen
                && ReplayPlayback.isReplayMenu(screen.getMenu());
    }
}
