package com.vivet.speedrun.mixin;

import com.vivet.speedrun.client.replay.ReplayPlayback;
import com.vivet.speedrun.replay.ReplayContainer;

import com.vivet.speedrun.client.ui.DrawnMouse;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import org.spongepowered.asm.mixin.Mixin;

@Mixin(Screen.class)
public abstract class ReplayPointerMixin {
    @WrapMethod(method = "extractRenderStateWithTooltipAndSubtitles")
    private void vivet$racerPointer(GuiGraphicsExtractor graphics, Operation<Void> drawing) {
        Screen screen = (Screen) (Object) this;
        if (com.vivet.speedrun.client.replay.OwnScreens.isMirror(this)) {
            ReplayContainer.Pointer over = ReplayPlayback.mirrorPointer();
            int x = over == null ? -1000 : screen.width / 2 + Math.floorDiv(over.x(), 4);
            int y = over == null ? -1000 : screen.height / 2 + Math.floorDiv(over.y(), 4);
            DrawnMouse.during(x, y, () -> drawing.call(graphics));

            if (over != null) {
                com.vivet.speedrun.client.replay.RacerCursor.draw(graphics, screen.width / 2, screen.height / 2, over.x(), over.y());
            }
            return;
        }
        ReplayContainer.Pointer pointer = racerPointer();
        if (pointer == null) {
            drawing.call(graphics);
            return;
        }
        ContainerScreenAccessor corner = (ContainerScreenAccessor) (Object) this;
        DrawnMouse.during(corner.vivet$leftPos() + Math.floorDiv(pointer.x(), 4),
                corner.vivet$topPos() + Math.floorDiv(pointer.y(), 4), () -> drawing.call(graphics));
        com.vivet.speedrun.client.replay.RacerCursor.draw(graphics, corner.vivet$leftPos(), corner.vivet$topPos(),
                pointer.x(), pointer.y());
    }

    private ReplayContainer.Pointer racerPointer() {
        if (!((Object) this instanceof AbstractContainerScreen<?> screen)) return null;
        return ReplayPlayback.pointerOver(screen.getMenu());
    }
}
