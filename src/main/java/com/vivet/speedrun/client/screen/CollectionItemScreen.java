package com.vivet.speedrun.client.screen;

import com.vivet.speedrun.client.Cues;
import com.vivet.speedrun.client.ui.FlatButton;
import com.vivet.speedrun.client.ui.Theme;
import com.vivet.speedrun.client.ui.UiButtons;
import com.vivet.speedrun.game.ItemTiers;
import com.vivet.speedrun.game.Practice;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import org.joml.Matrix3x2fStack;

import java.util.List;

public class CollectionItemScreen extends VivetScreen {
    private static final int MIN_WIDTH = 320;
    private static final int PADDING = Theme.PANEL_PAD;
    private static final int RAIL_GAP = 10;
    private static final int LINE = 14;
    private static final int BUTTON_W = 140;
    private static final int BUTTON_H = 22;

    private static final int HEADER_H = 32 + PADDING;

    public record Line(Component text, int colour) {
    }

    private final CollectionScreen parent;
    private final ItemTiers.Entry entry;
    private final List<Line> lines;
    private final boolean canPractice;

    private int left;
    private int top;
    private int panelWidth;
    private int panelHeight;
    private boolean overBack;

    public CollectionItemScreen(CollectionScreen parent, ItemTiers.Entry entry, List<Line> lines,
                                boolean canPractice) {
        super(entry.target().displayName());
        this.parent = parent;
        this.entry = entry;
        this.lines = lines;
        this.canPractice = canPractice;
    }

    private Component name() {
        return this.entry.target().displayName().copy().withStyle(ChatFormatting.BOLD);
    }

    @Override
    protected void init() {
        super.init();

        int wanted = Math.max(MIN_WIDTH, PADDING + 40 + this.font.width(name()) + PADDING);
        this.panelWidth = Math.min(wanted, this.width - 16 - UiButtons.SIDE - RAIL_GAP);
        this.panelHeight = PADDING + HEADER_H + 10 + this.lines.size() * LINE
                + (this.canPractice ? 14 + BUTTON_H : 0) + PADDING;
        this.left = (this.width - this.panelWidth - UiButtons.SIDE - RAIL_GAP) / 2;
        this.top = (this.height - this.panelHeight) / 2;

        if (this.canPractice) {
            int y = this.top + this.panelHeight - PADDING - BUTTON_H;
            addRenderableWidget(new FlatButton(this.left + (this.panelWidth - BUTTON_W) / 2, y,
                    BUTTON_W, BUTTON_H, Component.translatable("vivet.collection.practice"),
                    this::practice, FlatButton.Style.PRIMARY));
        }
    }

    private void practice() {
        Cues.confirm();
        Practice.choose(this.entry.target().id());
        this.minecraft.gui.setScreen(new PracticeScreen(this));
    }

    @Override
    protected void drawScaled(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                              float partialTick) {
        this.overBack = onBack(mouseX, mouseY);

        Theme.fill(graphics, 0, 0, this.width, this.height, Theme.SCRIM);
        Theme.panel(graphics, this.left, this.top, this.panelWidth, this.panelHeight);

        int x = this.left + PADDING;
        int y = this.top + PADDING;

        ItemStack stack = this.entry.target().displayStack();
        if (!stack.isEmpty()) {
            Matrix3x2fStack pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(x, y);
            pose.scale(2.0F, 2.0F);
            graphics.item(stack, 0, 0);
            pose.popMatrix();
        }

        graphics.text(this.font, name(), x + 40, y + 5, Theme.TEXT);
        graphics.text(this.font, Component.literal(this.entry.difficulty().displayName()),
                x + 40, y + 19, this.entry.difficulty().color());

        Theme.divider(graphics, x, y + HEADER_H, this.panelWidth - PADDING * 2);

        int line = y + HEADER_H + 10;
        for (Line each : this.lines) {
            graphics.text(this.font, each.text(), x, line, each.colour());
            line += LINE;
        }

        UiButtons.button(graphics, UiButtons.Kind.BACK, backX(), this.top, this.overBack,
                true, false);

        drawWidgets(graphics, mouseX, mouseY, partialTick);
    }

    private int backX() {
        return this.left + this.panelWidth + RAIL_GAP;
    }

    private boolean onBack(int mouseX, int mouseY) {
        return mouseX >= backX() && mouseX < backX() + UiButtons.SIDE
                && mouseY >= this.top && mouseY < this.top + UiButtons.SIDE;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float scale = uiScale();
        if (onBack((int) (event.x() / scale), (int) (event.y() / scale))) {
            Cues.confirm();
            onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
