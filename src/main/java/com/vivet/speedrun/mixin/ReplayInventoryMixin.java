package com.vivet.speedrun.mixin;

import com.vivet.speedrun.client.screen.ReplayInventoryScreen;

import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(InventoryScreen.class)
public abstract class ReplayInventoryMixin {
    @ModifyArg(method = "extractBackground",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/social/EntityPortraitWidget;extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFLnet/minecraft/world/entity/Entity;)V"),
            index = 7)
    private Entity vivet$watchedPlayer(Entity entity) {
        return (Object) this instanceof ReplayInventoryScreen replay ? replay.doll() : entity;
    }
}
