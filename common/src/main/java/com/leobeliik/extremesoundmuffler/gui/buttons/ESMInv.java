package com.leobeliik.extremesoundmuffler.gui.buttons;

import com.leobeliik.extremesoundmuffler.SoundMufflerCommon;
import com.leobeliik.extremesoundmuffler.interfaces.IColorsGui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;
import static com.leobeliik.extremesoundmuffler.Constants.font;
import static com.leobeliik.extremesoundmuffler.SoundMufflerCommon.getIconsTextureID;

public class ESMInv extends AbstractButton implements IColorsGui {

    public boolean hold = false;
    public ESMInv(int x, int y) {
        super(x, y, 11, 11, Component.empty());
    }

    private boolean drag = false;

    @Override
    public void onPress(@NonNull InputWithModifiers inputWithModifiers) {
        SoundMufflerCommon.openMainScreen();
    }

    @Override
    protected void extractContents(@NonNull GuiGraphicsExtractor stack) {
        renderScrollingString(stack);
    }

    private void renderScrollingString(GuiGraphicsExtractor stack) {
        if (this.visible) {
            stack.blit(GuiPipeline.TEXTURED, getIconsTextureID(), getX(), getY(), 132f, 47f, 11, 11, 256, 256); //button texure
            if (isHovered && !hold) {
                stack.textWithBackdrop(font, Component.translatable("inventory.btn"), getX() - 8, getY() + this.height + 1, darkBG, whiteText);
            }
            drag = isMouseOver(stack.mouseX(), stack.mouseY());
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return super.isMouseOver(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean success) {
        if (mouseButtonEvent.button() == 3 && isMouseOver(mouseButtonEvent.x(), mouseButtonEvent.y())) {
            hold = true;
        }
        return super.mouseClicked(mouseButtonEvent, success);
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput elementOutput) {
        elementOutput.add(NarratedElementType.TITLE, Component.translatable("inventory.btn"));
    }

    public boolean isDrag() {
        return drag;
    }

}