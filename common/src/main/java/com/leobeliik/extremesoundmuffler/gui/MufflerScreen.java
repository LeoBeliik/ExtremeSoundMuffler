package com.leobeliik.extremesoundmuffler.gui;

import com.leobeliik.extremesoundmuffler.CommonConfig;
import com.leobeliik.extremesoundmuffler.gui.buttons.ESMAnchor;
import com.leobeliik.extremesoundmuffler.gui.buttons.ESMButton;
import com.leobeliik.extremesoundmuffler.gui.buttons.ESMTab;
import com.leobeliik.extremesoundmuffler.gui.buttons.soundSlider.ESMSlider;
import com.leobeliik.extremesoundmuffler.interfaces.IColorsGui;
import com.leobeliik.extremesoundmuffler.interfaces.ISoundLists;
import com.leobeliik.extremesoundmuffler.utils.Anchor;
import com.leobeliik.extremesoundmuffler.utils.DataManager;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.jspecify.annotations.NonNull;
import java.net.URI;
import java.util.*;
import static com.leobeliik.extremesoundmuffler.Constants.*;
import static com.leobeliik.extremesoundmuffler.SoundMufflerCommon.*;

public class MufflerScreen extends Screen implements ISoundLists, IColorsGui {

	private static boolean isMuffling;
	private static Component toggleSoundsListMessage, screenTitle, tip;
	private final CommonConfig.ConfigAccess cfg = CommonConfig.get();
	private final int maxAnchorRange = cfg.maxAnchorRange().get(), ySize = 212, xSize = 256;
	private final boolean isAnchorsDisabled = cfg.disableAnchors().get() || isCustomSkinLoader, isLawful = cfg.lawfulAllList().get(), leftButtons = cfg.leftButtons().get();
	private final Screen parent;
	public ESMButton btnMuffled, btnMods, btnBlocks, btnGlobal, btnNever;
	private boolean isAnchorNewScreen, isAnchorList, isDragging, isNameInUse;
	private int minYButton, maxYButton, minYAnchorButton, maxYAnchorButton, scrollDelta;
	private double scrollerY, step;
	private List<AbstractWidget> newAnchorScreenButtons = new ArrayList<>(9), anchorButtonsList = new ArrayList<>(), sliderButtonList = new ArrayList<>();
	private String tabCurrent = "general", btnCurrent = "recent";
	private Anchor anchor;
	private EditBox barSearch, barAnchorName, barAnchorX, barAnchorY, barAnchorZ, barAnchorDim, barAnchorRange;
	private ESMTab tabGeneral, tabAnchors;
	private ESMSlider firstSoundButton, lastSoundButton;
	private ESMAnchor firstAnchorButton, lastAnchorButton;
	private ESMButton btnTMS, btnDelete, btnNextSounds, btnPrevSounds, btnRecent, btnAll, btnKofi, btnLater;
	private ESMButton btnAnchorNew, btnAnchorEdit, btnAnchorList, btnAnchorPickCoords, btnAnchorDelete;
	private Button btnAccept;

	//TODO check if customskinloader still breaks the anchor loading and add tooltip
	private MufflerScreen(Component title, Anchor anchor) {
		super(title);
		screenTitle = title;
		this.isAnchorNewScreen = false;
		this.parent = minecraft.gui.screen();
		minecraft.setScreenAndShow(this);
		setNewAnchorButtons();
		scrollerY = minYAnchorButton;
	}

	public static void open() {
		new MufflerScreen(Component.translatable("main_screen.main_title"), null);
	}

	public static boolean isMuffling() {
		return isMuffling;
	}

	public static void setMuffling(boolean muffling) {
		isMuffling = muffling;
	}

	@Override
	protected void init() {
		super.init();

		minYButton = getY() + 55;
		maxYButton = getY() + 174;
		minYAnchorButton = getY() + 33;
		maxYAnchorButton = getY() + 180;
		addTabs(!isAnchorsDisabled);
		addButtons();
		//add anchor buttons AFTER addButtons() cuz rendering stuff
		addAnchorButtons();

		addSoundListButtons();
		postInit();
		updateButtons();
	}

	@Override
	public void resize(int width, int height) {
		Anchor tempAnchor = anchor;
		String currentButton = btnCurrent;
		String currentTab = tabCurrent;
		String searchBar = barSearch.getValue();
		String anchorBarName = barAnchorName.getValue();
		String anchorBarX = barAnchorX.getValue();
		String anchorBarY = barAnchorY.getValue();
		String anchorBarZ = barAnchorZ.getValue();
		String anchorBarDim = barAnchorDim.getValue();
		String anchorBarRange = barAnchorRange.getValue();
		boolean anchorScreenOn = isAnchorNewScreen;
		boolean isEdit = btnAnchorEdit.isSelected();
		toggleAnchorScreen(false);

		super.resize(width, height);

		this.anchor = tempAnchor;
		tabCurrent = currentTab;
		btnCurrent = currentButton;
		barSearch.setValue(searchBar);

		postInit();

		btnAnchorEdit.selected(isEdit);
		toggleAnchorScreen(anchorScreenOn);

		barAnchorName.setValue(anchorBarName);
		barAnchorX.setValue(anchorBarX);
		barAnchorY.setValue(anchorBarY);
		barAnchorZ.setValue(anchorBarZ);
		barAnchorDim.setValue(anchorBarDim);
		barAnchorRange.setValue(anchorBarRange);

		setAnchorListButtons();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor stack) {
		stack.blit(GuiPipeline.TEXTURED, getMainScreenTextureID(), getX(), getY(), 0, 0, xSize, ySize, 256, 256); //Main screen bounds
		if (isAnchorsDisabled || tabGeneral.isSelected()) {
			//render backgroung behind the local/global muffling config
			stack.blit(GuiPipeline.TEXTURED, getIconsTextureID(), btnGlobal.getX() - 2, btnGlobal.getY() - 2, 95, 13, 15, 15, 256, 256);
		}

		//Render plug tip when allowed
		if (muffledSounds.size() >= 10 && !tempDisabledPlug && cfg.showTip().get()) renderPlugTooltip(stack);
		else if (btnKofi.isVisible()) showTipButtons(false);

		super.extractRenderState(stack);

		//--------------- My Renders ---------------//
		//Screen title
		if (isAnchorsDisabled || tabGeneral.isSelected()) {
			screenTitle = Component.translatable("main_screen.main_title");
			stack.centeredText(font, screenTitle, getX() + 128, getY() + 22, whiteText);
		} else if (tabAnchors.isSelected()) {
			if (anchorList.isEmpty()) {
				screenTitle = Component.translatable("main_screen.main_title.no_anchors");
				//make fancy arrow for new anchor indicator.
				int pos = (Util.getMillis() / 1000) % 3 == 0 ? 15 : 13;
				stack.text(font, Component.literal("◀").withStyle(ChatFormatting.BOLD),
						btnAnchorNew.getX() + pos, btnAnchorNew.getY() + 2, redText);

			} else screenTitle = Component.nullToEmpty(anchorList.get(0).getName());

			stack.centeredText(font, screenTitle, getX() + 128, getY() + 22, whiteText);
		}

		//if we are at the start don't try going back and disable the button
		renderNavButtons(btnPrevSounds, firstSoundButton == null || firstSoundButton.getY() == minYButton);

		//if we are at the end don't try going forward and disable the button
		renderNavButtons(btnNextSounds, lastSoundButton == null || lastSoundButton.getY() <= maxYButton);


		if (!isAnchorsDisabled) {
			//render anchor fake "screen"
			if (isAnchorNewScreen) {
				renderNewAnchorScreen(stack, stack.mouseX(), stack.mouseY());
			}

			//render a separator for the selected anchor and the anchor list dropdown and a bottom for the list
			if (btnAnchorList.isToggled()) {
				//top
				stack.blit(GuiPipeline.TEXTURED, getIconsTextureID(), getX() + 17, getY() + 32, 0, 101, 222, 1, 256, 256);
				//bottom
				stack.blit(GuiPipeline.TEXTURED, getIconsTextureID(), getX() + 17, Math.min(getY() + 183, anchorButtonsList.getLast().getY() + 15), 0, 100, 222, 1, 256, 256);
			}

			//render the scroller when necesary
			if (btnAnchorList.isToggled() && anchorList.size() > 11) {
				renderScroller(stack, stack.mouseX(), stack.mouseY());
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent keyEvent) {
		//Search bar, Edit title bar & Edit Anchor Radius bar looses focus when pressed "Enter" or "Intro"
		if (keyEvent.isConfirmation()) {
			barSearch.setFocused(false);
			return true;
		}
		//Close screen when press "E" or the mod hotkey outside the search bar and when this screen is focused
		if ((minecraft.options.keyInventory.matches(keyEvent) || soundMufflerKey.matches(keyEvent))) {
			if (isAnchorList) {
				btnAnchorList.toggle();
				isAnchorList = false;
				toggleButtons(!btnAnchorList.isToggled());
				setAnchorListButtons();
			} else if (isAnchorNewScreen && noBarsFocused()) {
				toggleAnchorScreen(false);
			} else if (noBarsFocused()) {
				this.onClose();
			}
			return true;
		}

		//Reset barAnchorName color to white
		if (isNameInUse && barAnchorName.isFocused()) {
			restartNameBar();
		}
		return super.keyPressed(keyEvent);
	}

	@Override
	public boolean keyReleased(@NonNull KeyEvent keyEvent) {
		if (barSearch.isFocused()) {
			updateButtons();
		}
		return super.keyReleased(keyEvent);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double directionH, double directionV) {
		if (isAnchorNewScreen) return false;
		double dir = directionH == 0 ? directionV : directionH;

		if (anchor != null && btnAnchorList.isToggled()) {
			if (firstAnchorButton == null || (dir > 0 && firstAnchorButton.getY() == minYAnchorButton) || (dir < 0 && lastAnchorButton.getY() <= maxYAnchorButton)) {
				return false;
			}
			for (AbstractWidget b : anchorButtonsList) {
				b.setY((int) (b.getY() + b.getHeight() * Math.signum(dir)));
				b.setVisible(b.getY() >= minYAnchorButton && b.getY() <= maxYAnchorButton);
			}
			if (!isDragging) {
				scrollerY = Math.clamp(scrollerY - Math.clamp(directionV, -1, 1) * step, minYAnchorButton, maxYAnchorButton - 8);
			}
		} else {
			if (firstSoundButton == null || (dir > 0 && firstSoundButton.getY() == minYButton) || (dir < 0 && lastSoundButton.getY() <= maxYButton)) {
				return false;
			}

			for (AbstractWidget slider : sliderButtonList) {
				slider.setY((int) (slider.getY() + (slider.getHeight() * 10) * Math.signum(dir)));
				slider.setVisible(slider.getY() >= minYButton && slider.getY() <= maxYButton);
			}
		}
		return super.mouseScrolled(mouseX, mouseY, directionH, directionV);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean success) {
		//right click
		if (event.button() == 3) {
			if (barSearch.isMouseOver(event.x(), event.y())) {
				barSearch.setValue("");
				barSearch.setFocused(true);
				updateButtons();
				return true;
			}
		} //allow bars in new anchor screen to be unfocused
		if (isAnchorNewScreen) {
			barAnchorName.setFocused(barAnchorName.isHovered());
			barAnchorX.setFocused(barAnchorX.isHovered());
			barAnchorY.setFocused(barAnchorY.isHovered());
			barAnchorZ.setFocused(barAnchorZ.isHovered());
			barAnchorDim.setFocused(barAnchorDim.isHovered());
			barAnchorRange.setFocused(barAnchorRange.isHovered());
		} else {
			barSearch.setFocused(barSearch.isHovered());
			if (btnAnchorList.isToggled() && event.x() >= getX() + 19 && event.x() <= getX() + 32) {
				isDragging = true;
			}
		}

		return super.mouseClicked(event, success);
	}

	//-----------------------------------My functions-----------------------------------//

    @Override
    public boolean mouseDragged(@NonNull MouseButtonEvent event, double deltaX, double deltaY) {
        double x = event.x();
        double y = event.y();
        if (isDragging) {
            scrollerY = (int) Math.clamp(y, minYAnchorButton, maxYAnchorButton - 8);
			//I don't like this but it works.. ugh
	        for (int i = 0; i < anchorButtonsList.size(); i++) {
		        AbstractWidget b = anchorButtonsList.get(i);
				b.setY((int) (minYAnchorButton + 15 * (i - Math.round((scrollerY - minYAnchorButton) / step))));
		        b.setVisible(b.getY() >= minYAnchorButton && b.getY() <= maxYAnchorButton);
	        }
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

	@Override
	public boolean mouseReleased(@NonNull MouseButtonEvent event) {
		if (btnAnchorList.isToggled() && isDragging) {
			isDragging = false;
		}
		return super.mouseReleased(event);
	}

	@Override
	public void onClose() {
		DataManager.saveData();
		super.onClose();
		if (parent != null) {
			minecraft.setScreenAndShow(parent);
		}
	}

	private void open(Component title, Anchor anchor) {
		new MufflerScreen(title, anchor);
	}

	//----------------------------------- Buttons init -----------------------------------//

	private void postInit() {
		swapTabs(tabCurrent.equals("anchor") ? tabAnchors : tabGeneral);
		switch (btnCurrent) {
			case "recent" -> setSelected(btnRecent);
			case "all" -> setSelected(btnAll);
			case "muffled" -> setSelected(btnMuffled);
			case "blocks" -> setSelected(btnBlocks);
			case "mods" -> setSelected(btnMods);
		}
	}

	private boolean noBarsFocused() {
		return !barSearch.isFocused() &&
				!barAnchorName.isFocused() &&
				!barAnchorX.isFocused() &&
				!barAnchorY.isFocused() &&
				!barAnchorZ.isFocused() &&
				!barAnchorDim.isFocused() &&
				!barAnchorRange.isFocused();
	}

	private void addTabs(boolean enabled) {
		addRenderableWidget(tabGeneral = new ESMTab(getX() + 34, getY(), Component.translatable("main_screen.tab.general"), b -> {
			DataManager.saveData();
			swapTabs((ESMTab) b);
		})).setVisible(enabled);
		addRenderableWidget(tabAnchors = new ESMTab(getX() + 136, getY(), Component.translatable("main_screen.tab.anchors"), b -> {
			DataManager.saveData();
			swapTabs((ESMTab) b);
		})).setVisible(enabled);
	}

	private void swapTabs(ESMTab tab) {
		tabGeneral.hide();
		tabAnchors.hide();

		tab.show();

		if (tabGeneral.isSelected()) {
			btnGlobal.show();
			btnAnchorNew.hide();
			btnAnchorList.hide();
			btnAnchorEdit.hide();
			btnAnchorDelete.hide();
			this.anchor = null;
			toggleButtons(true);
			tabCurrent = "general";
		}
		if (tabAnchors.isSelected()) {
			btnGlobal.hide();
			btnAnchorNew.show();
			updateAnchorButtons();
			tabCurrent = "anchor";
		}

		updateButtons();
	}

	private void addButtons() {
		addRenderableWidget(btnGlobal = new ESMButton(getX() + 233, getY() + 187, 0, 47, 11, b -> {
			((ESMButton) b).toggle();
			((ESMButton) b).setTooltip(((ESMButton) b).isToggled() ?
					Component.translatable("main_screen.btn.local.tooltip") : Component.translatable("main_screen.btn.global.tooltip"));
			updateButtons();
		}, useGlobalConfig ? Component.translatable("main_screen.btn.local.tooltip") : Component.translatable("main_screen.btn.global.tooltip")));
		btnGlobal.setToggle(useGlobalConfig);
		btnGlobal.setVisible(tabGeneral.isSelected());

		addRenderableWidget(barSearch = new EditBox(font, getX() + 44, getY() + 193, 128, 13, Component.empty())).setBordered(false);
		barSearch.setMaxLength(20);
		barSearch.setHint(Component.translatable("main_screen.searchbar.hint"));

		//toggle muffling sounds on/off
		addRenderableWidget(new ESMButton(getX() + 210, getY() + 189, 0, 13, 17, b -> {
			((ESMButton) b).toggle();
			setMuffling(!isMuffling);
			((ESMButton) b).setTooltip(getTMSTooltip());
		}, getTMSTooltip())).setToggle(!isMuffling);

		//backwards list of sounds
		addRenderableWidget(btnPrevSounds = new ESMButton(getX() + 12, getY() + 187, 22, 47, 11, b ->
				mouseScrolled(0D, 0D, 1D, 0D), Component.translatable("main_screen.btn.previous_sounds.tooltip")));
		//forward list of sounds
		addRenderableWidget(btnNextSounds = new ESMButton(getX() + 24, getY() + 187, 44, 47, 11, b ->
				mouseScrolled(0D, 0D, -1D, 0D), Component.translatable("main_screen.btn.next_sounds.tooltip")));

		//deletes current muffled list or the recent list if shifting
		addRenderableWidget(btnDelete = new ESMButton(getX() + 189, getY() + 189, 34, 13, 17, b -> {
			if (btnRecent.isSelected()) {
				recentSoundsList.clear();
			} else {
				muffledSounds.clear();
				muffledBlocks.clear();
				DataManager.saveData();
			}
			updateButtons();
		}, Component.empty()));

		int smallTabsXTexture = 51, smallTabsYTexture = 13;
		//Recent sounds button
		addRenderableWidget(btnRecent = new ESMButton(getX() + 12, getY() + 38, smallTabsXTexture, smallTabsYTexture, 44, 13, Component.translatable("main_screen.btn.recent"), b -> {
			setSelected((ESMButton) b);
			updateButtons();
		}, Component.translatable("main_screen.btn.recent.tooltip")));

		//All sounds button
		addRenderableWidget(btnAll = new ESMButton(getX() + 59, getY() + 38, smallTabsXTexture, smallTabsYTexture, 44, 13, Component.translatable("main_screen.btn.all"), b -> {
			setSelected((ESMButton) b);
			updateButtons();
		}, Component.translatable("main_screen.btn.all.tooltip")));

		//Muffled sounds button
		addRenderableWidget(btnMuffled = new ESMButton(getX() + 106, getY() + 38, smallTabsXTexture, smallTabsYTexture, 44, 13, Component.translatable("main_screen.btn.muffled"), b -> {
			setSelected((ESMButton) b);
			updateButtons();
		}, Component.translatable("main_screen.btn.muffled.tooltip")));

		//Mods list button
		addRenderableWidget(btnMods = new ESMButton(getX() + 153, getY() + 38, smallTabsXTexture, smallTabsYTexture, 44, 13, Component.translatable("main_screen.btn.mods"), b -> {
			setSelected((ESMButton) b);
			updateButtons();
		}, Component.translatable("main_screen.btn.mods.tooltip")));

		//Blocks list button
		addRenderableWidget(btnBlocks = new ESMButton(getX() + 200, getY() + 38, smallTabsXTexture, smallTabsYTexture, 44, 13, Component.translatable("main_screen.btn.blocks"), b -> {
			setSelected((ESMButton) b);
			updateButtons();
		}, Component.translatable("main_screen.btn.blocks.tooltip")));

		//Tip buttons
		addRenderableWidget(btnKofi = new ESMButton(getX() + 59, getY() + 230, smallTabsXTexture, smallTabsYTexture, 44, 13, Component.literal("   Ko-Fi"), b ->
				ConfirmLinkScreen.confirmLink(this, URI.create("https://ko-fi.com/LeoBeliik")).onPress(btnKofi),
				Component.translatable("main_screen.btn.tip.kofi.tooltip"))).hide();


		addRenderableWidget(btnLater = new ESMButton(getX() + 106, getY() + 230, smallTabsXTexture, smallTabsYTexture, 44, 13, Component.translatable("main_screen.btn.tip.later"), b -> {
			tempDisabledPlug = true;
			showTipButtons(false);
		}, Component.translatable("main_screen.btn.tip.later.tooltip"))).hide();

		addRenderableWidget(btnNever = new ESMButton(getX() + 153, getY() + 230, smallTabsXTexture, smallTabsYTexture, 44, 13, Component.translatable("main_screen.btn.tip.never"), b ->
				showTipButtons(false), Component.translatable("main_screen.btn.tip.never.tooltip"))).hide();
	}

	private Component getTMSTooltip() {
		return isMuffling ?
				Component.translatable("main_screen.btn.tms.tooltip.stop") : Component.translatable("main_screen.btn.tms.tooltip.start");
	}

	private void updateDeleteButtonTooltip() {
		btnDelete.setTooltip(btnRecent.isSelected() ?
				Component.translatable("main_screen.btn.delete.recent.tooltip") : Component.translatable("main_screen.btn.delete.muffled.tooltip"));
	}

	private void setSelected(ESMButton button) {
		btnRecent.selected(false);
		btnAll.selected(false);
		btnMuffled.selected(false);
		btnMods.selected(false);
		btnBlocks.selected(false);

		button.selected(true);

		if (btnRecent.isSelected()) btnCurrent = "recent";
		else if (btnAll.isSelected()) btnCurrent = "all";
		else if (btnMuffled.isSelected()) btnCurrent = "muffled";
		else if (btnBlocks.isSelected()) btnCurrent = "blocks";
		else if (btnMods.isSelected()) btnCurrent = "mods";

		updateDeleteButtonTooltip();
	}

	private void showTipButtons(boolean show) {
		btnKofi.setVisible(show);
		btnLater.setVisible(show);
		btnNever.setVisible(show);
	}

	private void addAnchorButtons() {
		addRenderableWidget(btnAnchorList = new ESMButton(getX() + 20, getY() + 20, 66, 47, 11, b -> {
			((ESMButton) b).toggle();
			step = (double) ((maxYAnchorButton - minYAnchorButton) - 8) / (anchorList.size() - 11);
			setAnchorListButtons();
			btnAnchorNew.setVisible(!((ESMButton) b).isToggled());
			btnAnchorEdit.setVisible(!((ESMButton) b).isToggled());
			btnAnchorDelete.setVisible(!((ESMButton) b).isToggled());

			if (((ESMButton) b).isToggled()) {
				firstAnchorButton = (ESMAnchor) anchorButtonsList.getFirst();
				lastAnchorButton = (ESMAnchor) anchorButtonsList.getLast();
				scrollerY = minYAnchorButton;
			}

		}, Component.translatable("main_screen.btn.anchor_list.tooltip"))).hide();

		addRenderableWidget(btnAnchorNew = new ESMButton(getX() + 33, getY() + 20, 99, 47, 11, b -> toggleAnchorScreen(true), Component.translatable("main_screen.btn.anchor_new.tooltip"))).hide();

		addRenderableWidget(btnAnchorEdit = new ESMButton(getX() + 214, getY() + 20, 88, 47, 11, b -> {
			((ESMButton) b).selected(true);
			updateAnchor();
		}, Component.translatable("main_screen.btn.anchor_edit.tooltip"))).hide();

		addRenderableWidget(btnAnchorDelete = new ESMButton(getX() + 226, getY() + 20, 162, 47, 11, b -> {
			anchorList.remove(this.anchor);
			this.anchor = null;
			setAnchorListButtons();
			updateAnchorButtons();
			updateButtons();
		}, Component.translatable("main_screen.btn.anchor_delete.tooltip"))).hide();

	}

	private void updateAnchorButtons() {
		boolean empty = anchorList.isEmpty();
		this.anchor = empty ? null : anchorList.getFirst();
		btnAnchorList.setVisible(anchorList.size() > 1);
		btnAnchorEdit.setVisible(!empty);
		btnAnchorDelete.setVisible(!empty);
		//disable all buttons when you can only create new anchor
		if (tabAnchors.isSelected() && this.anchor == null) {
			for (GuiEventListener child : this.children()) {
				if (child instanceof AbstractWidget btn) {
					btn.active = btn.equals(btnAnchorNew) || btn.equals(tabGeneral);
				}
			}
		}
	}

	private void setAnchorListButtons() {
		if (btnAnchorList.isToggled()) {
			isAnchorList = true;
			toggleButtons(false);
			int y = 33;
			for (int i = 1, anchorListSize = anchorList.size(); i < anchorListSize; i++) {
				Anchor firstAnchor = anchorList.get(i);
				anchorButtonsList.add(new ESMAnchor(getX() + 17, getY() + y, anchorButton -> {
					Anchor selectedAnchor = ((ESMAnchor) anchorButton).getAnchor();
					if (anchorList.remove(selectedAnchor)) {
						anchorList.addFirst(selectedAnchor);
					}
					this.anchor = selectedAnchor;
					btnAnchorList.setToggle(false);
					isAnchorList = false;

					btnAnchorNew.setVisible(true);
					btnAnchorEdit.setVisible(true);
					btnAnchorDelete.setVisible(true);

					toggleButtons(!btnAnchorList.isToggled());
					setAnchorListButtons();
					updateButtons();
				}, firstAnchor, anchorList.size() > 11));
				y += 15;
			}
			// Only show 10 anchors
			for (AbstractWidget widget : anchorButtonsList) {
				var btn = ((ESMAnchor) widget);
				addRenderableWidget(btn).setVisible(widget.getY() >= minYAnchorButton && widget.getY() <= maxYAnchorButton);
			}
		} else {
			isAnchorList = false;
			firstAnchorButton = null;
			lastAnchorButton = null;
			toggleButtons(true);

			anchorButtonsList.removeIf(ESMAnchor -> {
				// remove all the buttons as the widget is closed now
				removeWidget(ESMAnchor);
				return true;
			});
		}
	}

	private void setNewAnchorButtons() {
		ESMButton btnAnchorPickCoords;
		Button btnCancel;
		//anchor name bar
		addRenderableWidget(barAnchorName = new EditBox(font, (int) (getXd() + 94.5), (int) (getYd() + 57.5), 100, 13, Component.empty())).setVisible(isAnchorNewScreen);
		barAnchorName.setMaxLength(20);
		barAnchorName.setHint(Component.translatable("new_anchor.namebar.hint"));

		int coordBarsX = 77;
		//anchor X bar
		addRenderableWidget(barAnchorX = new EditBox(font, (int) (getXd() + 76.5), (int) (getYd() + 73.5), 66, 13, Component.empty())).setVisible(isAnchorNewScreen);
		//only accepts numbers
		barAnchorX.setResponder(s -> {
			String filtered = s.replaceAll(NUMBERS, "");
			if (!s.equals(filtered)) {
				barAnchorX.setValue(filtered);
			}
		});
		barAnchorX.setMaxLength(8);
		barAnchorX.setHint(Component.translatable("new_anchor.xbar.hint"));

		//anchor Y bar
		addRenderableWidget(barAnchorY = new EditBox(font, (int) (getXd() + 76.5), (int) (getYd() + 89.5), 66, 13, Component.empty())).setVisible(isAnchorNewScreen);
		//only accepts numbers
		barAnchorY.setResponder(s -> {
			String filtered = s.replaceAll(NUMBERS, "");
			if (!s.equals(filtered)) {
				barAnchorY.setValue(filtered);
			}
		});
		barAnchorY.setMaxLength(4);
		barAnchorY.setHint(Component.translatable("new_anchor.ybar.hint"));

		//anchor Z bar
		addRenderableWidget(barAnchorZ = new EditBox(font, (int) (getXd() + 76.5), (int) (getYd() + 105.5), 66, 13, Component.empty())).setVisible(isAnchorNewScreen);
		//only accepts numbers
		barAnchorZ.setResponder(s -> {
			String filtered = s.replaceAll(NUMBERS, "");
			if (!s.equals(filtered)) {
				barAnchorZ.setValue(filtered);
			}
		});
		barAnchorZ.setMaxLength(8);
		barAnchorZ.setHint(Component.translatable("new_anchor.zbar.hint"));

		//anchor dimension bar
		addRenderableWidget(barAnchorDim = new EditBox(font, (int) (getXd() + 81.5), (int) (getYd() + 121.5), 117, 13, Component.empty())).setVisible(isAnchorNewScreen);
		barAnchorDim.setHint(Component.translatable("new_anchor.dimensionbar.hint"));

		//anchor range bar
		addRenderableWidget(barAnchorRange = new EditBox(font, (int) (getXd() + 96.5), (int) (getYd() + 139.5), 49, 13, Component.empty())).setVisible(isAnchorNewScreen);
		//only accepts numbers
		barAnchorRange.setResponder(s -> {
			String filtered = s.replaceAll(NUMBERS, "");
			if (!s.equals(filtered)) {
				barAnchorRange.setValue(filtered);
			}
		});
		barAnchorRange.setMaxLength(6);
		barAnchorRange.setHint(Component.translatable("new_anchor.rangebar.hint", this.cfg.maxAnchorRange().get()));

		//anchor coords selector
		addRenderableWidget(btnAnchorPickCoords = new ESMButton((int) (getXd() + 160.5), (int) (getYd() + 83.5), 204, 0, 22, b -> {
			LocalPlayer player = minecraft.player;
			if (player != null) {
				var pos = player.blockPosition();
				barAnchorX.setValue(String.valueOf(pos.getX()));
				barAnchorY.setValue(String.valueOf(pos.getY()));
				barAnchorZ.setValue(String.valueOf(pos.getZ()));
				barAnchorDim.setValue(player.level().dimension().identifier().toString());
				barAnchorRange.setValue(String.valueOf(maxAnchorRange));
			} else {
				ESM_LOG.error(Component.translatable("log.error.no_player").getString());
			}
		}, Component.translatable("new_anchor.btn.anchors.set"))).setVisible(isAnchorNewScreen);

		//accept and save anchor
		addRenderableWidget(btnAccept = Button.builder(Component.literal("✔").withStyle(ChatFormatting.GREEN), b -> {
			boolean barsFilled = newAnchorScreenButtons.stream().noneMatch(widget -> widget instanceof EditBox box && box.getValue().isEmpty());

			if (barsFilled) {
				if (btnAnchorEdit.isSelected()) {
					this.anchor.editAnchor(barAnchorName.getValue(),
							new BlockPos(Integer.parseInt(barAnchorX.getValue()), Integer.parseInt(barAnchorY.getValue()), Integer.parseInt(barAnchorZ.getValue())),
							Identifier.tryParse(barAnchorDim.getValue()),
							Math.clamp(Integer.parseInt(barAnchorRange.getValue()), 1, maxAnchorRange));
					btnAnchorEdit.selected(false);
				} else {
					Anchor anchor = new Anchor(barAnchorName.getValue(),
							new BlockPos(Integer.parseInt(barAnchorX.getValue()), Integer.parseInt(barAnchorY.getValue()), Integer.parseInt(barAnchorZ.getValue())),
							Identifier.tryParse(barAnchorDim.getValue()),
							Math.clamp(Integer.parseInt(barAnchorRange.getValue()), 1, maxAnchorRange));

					if (anchorList.stream().noneMatch(a -> a.getName().equals(anchor.getName()))) {
						anchorList.add(0, anchor);
						this.anchor = anchor;
					} else {
						isNameInUse = true;
						barAnchorName.setTextColor(redText);
						return;
					}
				}

				toggleAnchorScreen(false);
				updateAnchorButtons();
				updateButtons();
			}
		}).bounds((int) (getXd() + 153.5), (int) (getYd() + 137.5), 17, 17).build()).setVisible(isAnchorNewScreen);
		btnAccept.active = false;
		btnAccept.setTooltip(Tooltip.create(Component.translatable("new_anchor.btn.accept.tooltip")));

		//cancel and forget anchor
		addRenderableWidget(btnCancel = Button.builder(Component.literal("✘").withStyle(ChatFormatting.RED), b -> toggleAnchorScreen(false)).bounds((int) (getXd() + 173.5), (int) (getYd() + 137.5), 17, 17).build()).setVisible(isAnchorNewScreen);
		btnCancel.setTooltip(Tooltip.create(Component.translatable("new_anchor.btn.cancel.tooltip")));

		newAnchorScreenButtons.clear();
		newAnchorScreenButtons.addAll(List.of(btnAnchorPickCoords, btnAccept, btnCancel, barAnchorName, barAnchorX, barAnchorY, barAnchorZ, barAnchorDim, barAnchorRange));
	}

	private void toggleAnchorScreen(boolean toggle) {
		this.isAnchorNewScreen = toggle;
		restartNameBar();
		newAnchorScreenButtons.forEach(widget -> {
			if (widget instanceof EditBox box) box.setValue("");
			widget.setVisible(isAnchorNewScreen);
		});
		this.toggleButtons(!toggle);
	}

	private void updateAnchor() {
		toggleAnchorScreen(true);
		barAnchorName.setValue(anchor.getName());
		barAnchorX.setValue(anchor.getX());
		barAnchorY.setValue(anchor.getY());
		barAnchorZ.setValue(anchor.getZ());
		barAnchorDim.setValue(anchor.getDimension().toString());
		barAnchorRange.setValue(String.valueOf(anchor.getRange()));
	}

	private void toggleButtons(boolean active) {
		for (GuiEventListener child : this.children()) {
			if (child instanceof AbstractWidget btn && !newAnchorScreenButtons.contains(btn)) {
				btn.active = btn.equals(btnAnchorList) && ((ESMButton) btn).isToggled() || active;
			}
		}
	}

	private void restartNameBar() {
		isNameInUse = false;
		barAnchorName.setTextColor(-2039584); //default color
	}

	private void addSoundListButtons() {
		sliderButtonList.clear();
		int by = minYButton;
		//set x depending of config
		int bx = leftButtons ? getX() + 35 : getX() + 11;
		//easiest way to assure this is the first one
		firstSoundButton = null;
		lastSoundButton = null;
		soundsList.clear();

		//remove muffled blocks if all the sounds from said block are not muffled.
		if (!muffledBlocks.isEmpty())
			muffledBlocks.removeIf(muffledBlocks -> !muffledSounds.keySet().containsAll(CACHE_BLOCK_SOUNDS.getOrDefault(muffledBlocks, Collections.emptyList())));
		if (this.anchor != null && !this.anchor.getMuffledBlocks().isEmpty())
			this.anchor.getMuffledBlocks().removeIf(muffledBlocks ->
					this.anchor.getMuffledSounds().keySet().containsAll(CACHE_BLOCK_SOUNDS.getOrDefault(muffledBlocks, Collections.emptyList())));

		if (btnRecent.isSelected()) {
			soundsList.addAll(recentSoundsList);
			if (tabAnchors.isSelected()) soundsList.add(EVERYTHING);
		} else if (btnAll.isSelected()) {
			soundsList.addAll(ALL_SOUNDS_CACHE);
		} else if (btnMuffled.isSelected()) {
			soundsList.addAll(this.anchor != null ? this.anchor.getMuffledSounds().keySet() : muffledSounds.keySet());
		} else if (btnMods.isSelected()) {
			soundsList.addAll(modsList.keySet());
		} else if (btnBlocks.isSelected()) {
			soundsList.addAll(CACHE_BLOCK_SOUNDS.keySet());
		}

		soundsList.removeIf(s -> {
			//get rid of any null that somehow arived here
			if (s == null) {
				ESM_LOG.warn("NULL SOUND DETECTED IN CURRENT LIST! (button: {}, anchor: {})", btnCurrent, this.anchor != null);
				return true;
			}
			//removes blacklisted sounds when necessary
			if (isLawful && btnAll.isSelected()) {
				for (String fs : forbiddenSounds) if (s.contains(fs)) return true;
			}
			return false;
		});

		if (soundsList.isEmpty()) return;

		if (btnRecent.isSelected()) Collections.reverse(soundsList); //makes the recent sounds sort in chronological order
		else Collections.sort(soundsList); //makes the list sort in alphabetically order

		for (var sound : soundsList) {

			if (!sound.toLowerCase(Locale.ROOT).contains(barSearch.getValue().toLowerCase(Locale.ROOT))) {
				continue;
			}

			double volume;

			if (tabAnchors.isSelected() && this.anchor != null) {
				if (btnBlocks.isSelected() && this.anchor.getMuffledBlocks().contains(sound)) {
					volume = this.anchor.getMuffledSounds().getOrDefault(CACHE_BLOCK_SOUNDS.get(sound).getFirst(), 1D);
				} else {
					volume = this.anchor.getMuffledSounds().getOrDefault(sound, 1.0);
				}
			} else if (btnBlocks.isSelected() && muffledBlocks.contains(sound)) {
				//get one of the sounds of the block just to have the slider in the correct position
				volume = muffledSounds.getOrDefault(CACHE_BLOCK_SOUNDS.get(sound).getFirst(), 1D);
			} else {
				volume = muffledSounds.getOrDefault(sound, 1.0);
			}

			//row highlight
			int bg = children().size() % 2 == 0 ? darkBG : brightBG;

			ESMSlider btnSound = new ESMSlider(bx, by, bg, sound, volume, this);
			setFGColor(btnSound, "white");

			if (tabAnchors.isSelected() && this.anchor != null) {
				if (btnBlocks.isSelected() && this.anchor.getMuffledBlocks().contains(sound) ||
						this.anchor.getMuffledSounds().containsKey(sound)
						|| btnMods.isSelected() && this.anchor.getMuffledSounds().containsKey(sound.toLowerCase(Locale.ROOT)))
					setFGColor(btnSound, "green");
			} else if (!muffledSounds.isEmpty()) {
				if (btnBlocks.isSelected() && muffledBlocks.contains(sound) ||
						muffledSounds.containsKey(sound) ||
						btnMods.isSelected() && muffledSounds.containsKey(sound.toLowerCase(Locale.ROOT)))
					setFGColor(btnSound, "green");
			} else {
				muffledBlocks.clear();
			}

			addRenderableWidget(btnSound);
			addRenderableWidget(btnSound.getBtnToggleSound());
			addRenderableWidget(btnSound.getBtnPlaySound());
			by += btnSound.getHeight();
			btnSound.setVisible(btnSound.getY() < maxYButton && !(tabAnchors.isSelected() && this.anchor == null));
			if (firstSoundButton == null) {
				firstSoundButton = btnSound;
			}

			sliderButtonList.add(btnSound);
			lastSoundButton = btnSound;

		}
	}

	public void updateButtons() {
		children().removeIf(child -> {
			if (child instanceof AbstractWidget widget) {
				if (widget instanceof ESMSlider button) {
					button.setVisible(false);
					return true;
				}
				return newAnchorScreenButtons.contains(widget);
			}
			return false;
		});
		addSoundListButtons();
		setNewAnchorButtons();
	}

	//----------------------------------- Rendering -----------------------------------//
	//render previous and next buttons textures depending on if they can be used
	private void renderNavButtons(ESMButton btn, boolean b) {
		if (btn == null) return;
		if (btnAnchorList.isToggled()) b = true;
		btn.setToggle(b);
		btn.canHover(!b);
		btn.active = !b;
	}

	private void renderNewAnchorScreen(GuiGraphicsExtractor stack, int mouseX, int mouseY) {
		int xras = (width - 153) / 2;
		stack.blit(GuiPipeline.TEXTURED, getAnchorScreenTextureID(), xras, (height - 119) / 2, 0, 0, 153, 118, 256, 256);
		stack.text(font, Component.translatable("new_anchor.namebar"), xras + 10, barAnchorName.getY() + 2, darkMode ? grayText : blackText, false);
		stack.text(font, Component.translatable("new_anchor.xbar"), xras + 10, barAnchorX.getY() + 2, darkMode ? grayText : blackText, false);
		stack.text(font, Component.translatable("new_anchor.ybar"), xras + 10, barAnchorY.getY() + 2, darkMode ? grayText : blackText, false);
		stack.text(font, Component.translatable("new_anchor.zbar"), xras + 10, barAnchorZ.getY() + 2, darkMode ? grayText : blackText, false);
		stack.text(font, Component.translatable("new_anchor.dimensionbar"), xras + 10, barAnchorDim.getY() + 2, darkMode ? grayText : blackText, false);
		stack.text(font, Component.translatable("new_anchor.rangebar"), xras + 10, barAnchorRange.getY() + 2, darkMode ? grayText : blackText, false);

		//Keep accept anchor disabled and show why till all bars are filled.
		MutableComponent errors = Component.translatable("new_anchor.btn.accept.tooltip.error");
		if (barAnchorName.getValue().isEmpty())
			errors.append(Component.translatable("new_anchor.btn.accept.tooltip.error.name"));
		if (barAnchorX.getValue().isEmpty())
			errors.append(Component.translatable("new_anchor.btn.accept.tooltip.error.x"));
		if (barAnchorY.getValue().isEmpty())
			errors.append(Component.translatable("new_anchor.btn.accept.tooltip.error.y"));
		if (barAnchorZ.getValue().isEmpty())
			errors.append(Component.translatable("new_anchor.btn.accept.tooltip.error.z"));
		if (barAnchorDim.getValue().isEmpty())
			errors.append(Component.translatable("new_anchor.btn.accept.tooltip.error.dim"));
		if (barAnchorRange.getValue().isEmpty())
			errors.append(Component.translatable("new_anchor.btn.accept.tooltip.error.range"));
		if (errors.equals(Component.translatable("new_anchor.btn.accept.tooltip.error")))
			errors = Component.translatable("new_anchor.btn.accept.tooltip");
		btnAccept.setTooltip(Tooltip.create(errors));
		btnAccept.active = errors.equals(Component.translatable("new_anchor.btn.accept.tooltip"));

		if (isNameInUse) {
			stack.tooltip(font, List.of(ClientTooltipComponent.create(Component.translatable("new_anchor.namebar.nameuse").getVisualOrderText())),
					barAnchorName.getX() - 12,
					barAnchorName.getY() - 1, DefaultTooltipPositioner.INSTANCE, null, 0);
		}
	}

	private void renderPlugTooltip(GuiGraphicsExtractor stack) {
		showTipButtons(true);

		stack.fill(getX() + 3, getY() + 213, getX() + 253, getY() + 247, darkBG); //outer dark bg
		stack.fill(getX() + 4, getY() + 214, getX() + 252, getY() + 246, goldBG); //middle gold bg
		stack.fill(getX() + 5, getY() + 215, getX() + 251, getY() + 245, darkBG); //inner dark bg*

		stack.centeredText(font, Component.translatable("main_screen.tip"), getX() + 128, getY() + 218, whiteText);

	}


	//----------------------------------- Other functions -----------------------------------//

	private void renderTip(GuiGraphicsExtractor stack, int x, int y, Component message) {
		stack.fill(x - 4, y - 4, x + font.width(message) + 3, y + font.lineHeight + 2, darkBG); //outer dark bg
		stack.fill(x - 3, y - 3, x + font.width(message) + 2, y + font.lineHeight + 1, goldBG); //middle gold bg
		stack.fill(x - 2, y - 2, x + font.width(message) + 1, y + font.lineHeight, darkBG); //inner dark bg
		stack.textWithWordWrap(font, message, x, y, 245, whiteText);
	}

	private void renderScroller(GuiGraphicsExtractor stack, int mouseX, int mouseY) {
		if (mouseX >= firstAnchorButton.getX() && mouseX <= firstAnchorButton.getX() + 20)
			stack.requestCursor(isDragging ? CursorTypes.RESIZE_NS : CursorType.DEFAULT);
		stack.blit(GuiPipeline.TEXTURED, getIconsTextureID(), this.getX() + 20, (int) this.scrollerY, 154, 47, 8, 11, 256, 256);
	}

	private void editTitle() {
		barAnchorName.setVisible(!barAnchorName.isVisible());
		barAnchorX.setVisible(!barAnchorX.isVisible());

		barAnchorX.setTextColor(whiteText);
	}

	public void removeSoundMuffled(String sound) {
		if (this.anchor != null) {
			this.anchor.removeSound(sound);
		} else {
			muffledSounds.remove(sound);
		}
	}

	public void addSoundMuffled(String sound, double volume) {
		if (this.anchor != null) {
			this.anchor.addSound(sound, volume);
		} else {
			muffledSounds.put(sound, volume);
		}
	}

	public void removeModsMuffled(String sound) {
		if (this.anchor != null) {
			this.anchor.removeSound(sound);
		} else {
			muffledSounds.remove(sound);
		}
	}

	public void addModsMuffled(String sound, double volume) {
		if (this.anchor != null) {
			this.anchor.addSound(sound, volume);
		} else {
			muffledSounds.put(sound, volume);
		}
	}

	public void removeBlocksMuffled(String sound) {
		if (this.anchor != null) {
			this.anchor.removeBlock(sound);
		} else {
			muffledBlocks.remove(sound);
		}
	}

	public void addBlocksMuffled(String block) {
		if (this.anchor != null) {
			this.anchor.addBlock(block);
		} else {
			muffledBlocks.add(block);
		}
	}

	public void replaceVolume(String sound, double volume) {
		if (this.anchor != null) {
			if (btnBlocks.isSelected())
				CACHE_BLOCK_SOUNDS.get(sound).forEach(s -> anchor.replaceSound(s, volume));
			else
				this.anchor.replaceSound(sound, volume);
		} else {
			if (btnBlocks.isSelected())
				CACHE_BLOCK_SOUNDS.get(sound).forEach(s -> muffledSounds.replace(s, volume));
			else
				muffledSounds.replace(sound, volume);
		}

	}

	private double getXd() {
		return (this.width - xSize) / 2D;
	}

	private double getYd() {
		return (this.height - ySize) / 2D;
	}

	private int getX() {
		return (this.width - xSize) / 2;
	}

	private int getY() {
		return (this.height - ySize) / 2;
	}
}
