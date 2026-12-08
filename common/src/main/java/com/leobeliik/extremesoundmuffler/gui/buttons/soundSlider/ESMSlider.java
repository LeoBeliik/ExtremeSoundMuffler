package com.leobeliik.extremesoundmuffler.gui.buttons.soundSlider;

import com.leobeliik.extremesoundmuffler.CommonConfig;
import com.leobeliik.extremesoundmuffler.gui.MufflerScreen;
import com.leobeliik.extremesoundmuffler.gui.buttons.ESMButton;
import com.leobeliik.extremesoundmuffler.interfaces.IColorsGui;
import com.leobeliik.extremesoundmuffler.interfaces.ISoundLists;
import com.leobeliik.extremesoundmuffler.utils.DataManager;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import org.jspecify.annotations.NonNull;
import java.util.Locale;
import static com.leobeliik.extremesoundmuffler.Constants.*;
import static com.leobeliik.extremesoundmuffler.SoundMufflerCommon.getIconsTextureID;

@SuppressWarnings("EmptyMethod")
public class ESMSlider extends AbstractWidget implements ISoundLists, IColorsGui {

	private static boolean showSlider = false;
	private final String sound;
	final MufflerScreen screen;
	private final int bg;
	private double sliderValue;
	private double targetAnimationValue;
	private boolean isMuffling = false;
	private ESMButton btnToggleSound;
	private ESMPlay btnPlaySound;

	public ESMSlider(int x, int y, int bg, String sound, double sliderValue, MufflerScreen screen) {
		super(x, y, 211, 13, Component.nullToEmpty(sound));
		this.bg = bg;
		this.sound = sound;
		this.sliderValue = sliderValue;
		this.screen = screen;
		setBtnToggleSound(sound);
		setBtnPlaySound(sound);
	}

	@Override
	protected void extractWidgetRenderState(GuiGraphicsExtractor stack) {
		//--------------- Render Button when not hovering ---------------//
		isMuffling = getFGColor(getText(), "green");
		//row highlight
		stack.fill(getX(), getY(), getX() + width - 1, getY() + height, bg);
		drawGradient(stack, sliderValue);
		renderAnimation(stack);
		float v = isMuffling ? 202F : 213F;

		//--------------- Render buttons BG ---------------//
		btnToggleSound.setToggle(isMuffling);
		//--------------- Render Slider Text ---------------//
		if (targetAnimationValue == 0)
			this.drawMessage(stack);

		//render slider icon when hovered
		if (this.isHovered() && this.isMuffling && targetAnimationValue == 0) {
			drawSlider(stack, sliderValue);
		}
	}

	private void drawMessage(GuiGraphicsExtractor stack) {
		int v = Math.max(width, font.width(getMessage().getString()));
		if (showSlider && isFocused() && isHovered()) {
			drawVolumeText(stack, sliderValue);
		} else {
			String msgTruncated = getMessage().getString();

			if (msgTruncated.contains(":")) {
				String[] s = msgTruncated.split(":");
				if (s.length == 2)
					msgTruncated = s[1] + ":" + s[0];
			}

			//make the text scroll horizontally if is too long and the button is being hovered
			if (this.isHovered() && !(btnToggleSound.isHovered() || btnPlaySound.isHovered()) && font.width(msgTruncated) > 205) {
				extractScrollingStringOverContents(stack.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.TOOLTIP_AND_CURSOR), Component.literal(msgTruncated).withColor(aquaText), 2);
			} else {
				msgTruncated = font.plainSubstrByWidth(msgTruncated, 205);
				//if is mufflind use green text, if hovering use aqua, otherwise use white!
				stack.text(font, msgTruncated, getX() + 2, getY() + 2, this.isHovered() ? aquaText : isMuffling ? greenText : whiteText, true); //title
			}
		}
	}

	@Override
	public void extractScrollingStringOverContents(@NonNull ActiveTextCollector textCollector, @NonNull Component component, int offset) {
		int x1 = this.getX() + offset;
		int x2 = this.getX() + this.getWidth() - offset;
		int y1 = this.getY() - offset;
		int y2 = this.getY() + this.getHeight();
		textCollector.acceptScrolling(component, x1, x1, x2, y1, y2);
	}

	private void renderAnimation(GuiGraphicsExtractor stack) {
		if (targetAnimationValue != 0) {
			targetAnimationValue = Mth.lerp(0.035, targetAnimationValue, sliderValue);
			drawGradient(stack, targetAnimationValue);
			drawVolumeText(stack, targetAnimationValue);
			drawSlider(stack, targetAnimationValue);
			if (Math.abs(targetAnimationValue) < sliderValue + 0.0005) targetAnimationValue = 0;
		}
	}

	private void drawSlider(GuiGraphicsExtractor stack, double value) {
		stack.blit(GuiPipeline.TEXTURED, getIconsTextureID(), getX() + (int) (value * (width - 3)) + 1, getY() + 2, 154, 59, 4, 9, 256, 256); //Slider
	}

	//draws the "rainbow" gradient in the background
	private void drawGradient(GuiGraphicsExtractor stack, double value) {
		if (isMuffling) {
			stack.blit(GuiPipeline.OPAQUE_TEXTURED_BACKGROUND, getIconsTextureID(), getX(), getY(), 0, 0, (int) (value * (width - 6)) + 5, height, 256, 256); //draw bg
		}
	}

	private void drawVolumeText(GuiGraphicsExtractor stack, double value) {
		stack.centeredText(font, Component.translatable("slider.btn.volume", (int) (value * 100)), getX() + (width / 2), getY() + 2, aquaText); //text volume
	}

	@Override
	public void setVisible(boolean b) {
		this.visible = b;
		this.getBtnToggleSound().setVisible(b);
		this.getBtnPlaySound().setVisible(b);
	}

	@Override
	public void setY(int y) {
		super.setY(y);
		this.getBtnToggleSound().setY(y + 1);
		this.getBtnPlaySound().setY(y + 1);
	}

	private void setBtnToggleSound(String sound) {
		int x = CommonConfig.get().leftButtons().get() ? getX() - 23 : getX() + getWidth();
		btnToggleSound = new ESMButton(x, getY() + 1, 132, 47, 11, b -> {
			targetAnimationValue = ((ESMButton) b).isToggled() ?  0D : 0.95D;
			if (screen.btnBlocks.isSelected()) {
				setMufflingBlocks(sound);
			} else if (screen.btnMods.isSelected()) {
				setMufflingMods(sound);
			} else {
				setMufflingSounds(sound);
			}

			((ESMButton) b).toggle();

			DataManager.saveData();
		}, isMuffling ? Component.translatable("slider.btn.muffler.unmuffle") : Component.translatable("slider.btn.muffler.muffle"));
	}

	private void setMufflingSounds(String sound) {
		if (isMuffling) {
			screen.removeSoundMuffled(sound);
			setFGColor(this, "white");
			if (screen.btnMuffled.isSelected()) {
				screen.updateButtons();
			}
		} else {
			setSliderValue(CommonConfig.get().defaultMuteVolume().get());
			screen.addSoundMuffled(sound, sliderValue);
			setFGColor(this, "green");
		}
	}

	private void setMufflingMods(String sound) {
		if (isMuffling) {
			screen.removeModsMuffled(sound.toLowerCase(Locale.ROOT));
			setFGColor(this, "white");
		} else {
			setSliderValue(CommonConfig.get().defaultMuteVolume().get());
			screen.addModsMuffled(sound.toLowerCase(Locale.ROOT), sliderValue);
			setFGColor(this, "green");
		}
	}

	private void setMufflingBlocks(String block) {
		CACHE_BLOCK_SOUNDS.get(block).forEach(this::setMufflingSounds);

		if (isMuffling) {
			screen.removeBlocksMuffled(block);
			setFGColor(this, "white");
		} else {
			screen.addBlocksMuffled(block);
			setFGColor(this, "green");
		}
	}

	public ESMButton getBtnToggleSound() {
		return btnToggleSound;
	}

	private void setBtnPlaySound(String sound) {
		//prevent it to work when the Mods tabs is selected or on "EVERYTHING"
		boolean shouldExist = !this.screen.btnMods.isSelected() && !sound.equals(EVERYTHING);

		btnPlaySound = new ESMPlay(btnToggleSound.getX() + 12, getY() + 1, sound, this, Component.translatable("slider.btn.play.play_sound"));
		btnPlaySound.setToggle(!shouldExist);
		btnPlaySound.canHover(shouldExist);
		btnPlaySound.active = shouldExist;
	}

	public ESMPlay getBtnPlaySound() {
		return btnPlaySound;
	}

	private void changeSliderValue(double mouseX) {
		targetAnimationValue = 0;
		setSliderValue((mouseX - (getX() + 4)) / (width - 8));
	}

	//from vanilla
	private void setSliderValue(double value) {
		double d0 = sliderValue;
		sliderValue = Math.clamp(value, 0.0D, 0.95D);
		if (d0 != sliderValue) {
			func_230972_a_();
		}
		func_230979_b_();
		screen.replaceVolume(sound, sliderValue);
	}

	@Override
	protected void onDrag(MouseButtonEvent mouseButtonEvent, double d1, double d2) {
		changeSliderValue((float) mouseButtonEvent.x());
		super.onDrag(mouseButtonEvent, d1, d2);
	}

	@Override
	public boolean mouseClicked(@NonNull MouseButtonEvent mouseButtonEvent, boolean success) {
		if (this.visible && isMuffling && mouseButtonEvent.button() == 1) {
			this.btnToggleSound.mouseClicked(mouseButtonEvent, success);
			this.btnPlaySound.mouseClicked(mouseButtonEvent, success);

			if (isHovered && isMuffling) {
				changeSliderValue((float) mouseButtonEvent.x());
				showSlider = true;
				setFocused(true);
			}
		}
		return super.mouseClicked(mouseButtonEvent, success);
	}

	@Override
	public boolean mouseReleased(@NonNull MouseButtonEvent mouseButtonEvent) {
		setFocused(false);
		return super.mouseReleased(mouseButtonEvent);
	}

	private void func_230979_b_() {
	}

	private void func_230972_a_() {
	}

	@Override
	public boolean isHovered() {
		return super.isHovered() && this.active;
	}

	private MutableComponent getText() {
		return this.getMessage().copy();
	}

	@Override
	public void updateWidgetNarration(NarrationElementOutput elementOutput) {
		elementOutput.add(NarratedElementType.TITLE, isMuffling ? Component.translatable("slider.btn.volume").toString() + (int) (sliderValue * 100) : this.sound);
	}
}