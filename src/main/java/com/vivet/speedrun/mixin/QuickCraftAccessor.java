package com.vivet.speedrun.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;
import java.util.Set;

@Mixin(AbstractContainerScreen.class)
public interface QuickCraftAccessor {
    @Accessor("isQuickCrafting")
    boolean vivet$dragging();

    @Accessor("isQuickCrafting")
    void vivet$setDragging(boolean dragging);

    @Accessor("quickCraftingType")
    int vivet$dragType();

    @Accessor("quickCraftingType")
    void vivet$setDragType(int type);

    @Accessor("quickCraftSlots")
    Set<SlotWidget> vivet$dragSlots();

    @Accessor("slotGroups")
    List<SlotGroup> vivet$slotGroups();

    @Invoker("recalculateQuickCraftRemaining")
    void vivet$recalculate();
}
