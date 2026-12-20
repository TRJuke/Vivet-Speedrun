package com.vivet.speedrun.mixin;

import com.vivet.speedrun.client.replay.ReplayBody;
import com.vivet.speedrun.client.replay.SpectateEyes;

import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityPortraitWidget.class)
public abstract class ReplayPortraitMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
            at = @At("RETURN"))
    private static void vivet$noNameTag(Entity entity, CallbackInfoReturnable<EntityRenderState> callback) {
        if (entity instanceof ReplayBody || SpectateEyes.isBody(entity)) {
            callback.getReturnValue().nameTag = null;
        }
    }
}
