package com.vivet.speedrun.mixin;

import com.vivet.speedrun.client.ui.DrawnMouse;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsMouseMixin {
    @Shadow
    private boolean mouseSuppressed;

    @Inject(method = "mouseX", at = @At("HEAD"), cancellable = true)
    private void vivet$scaledX(CallbackInfoReturnable<Integer> answer) {
        if (DrawnMouse.active() && !this.mouseSuppressed) answer.setReturnValue(DrawnMouse.x());
    }

    @Inject(method = "mouseY", at = @At("HEAD"), cancellable = true)
    private void vivet$scaledY(CallbackInfoReturnable<Integer> answer) {
        if (DrawnMouse.active() && !this.mouseSuppressed) answer.setReturnValue(DrawnMouse.y());
    }
}
