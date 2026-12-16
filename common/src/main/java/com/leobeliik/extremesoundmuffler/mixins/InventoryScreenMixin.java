package com.leobeliik.extremesoundmuffler.mixins;

import com.leobeliik.extremesoundmuffler.CommonConfig;
import com.leobeliik.extremesoundmuffler.gui.buttons.ESMInv;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractRecipeBookScreen<InventoryMenu> {

    @Unique
    private ESMInv esm_invButton = new ESMInv(esm_getIBX(), esm_getIBY());

    public InventoryScreenMixin(Player player) {
        super(player.inventoryMenu, new CraftingRecipeBookComponent(player.inventoryMenu), player.getInventory(), Component.translatable("container.crafting"));
    }

    //Renders the inventory button if enabled in config
    @SuppressWarnings("unchecked")
    @Inject(method = "getRecipeBookButtonPosition", at = @At("HEAD"))
    private void esm_init(CallbackInfoReturnable cir) {
        if (!CommonConfig.get().disableInventoryButton().get()) {
            List<GuiEventListener> children = (List<GuiEventListener>) this.children();
            //Do this bullshit to keep the button in the renderables but also move it to the front of the list, making it clickable
            this.addRenderableWidget(esm_invButton);
            children.remove(esm_invButton);
            children.add(0, esm_invButton);
        }
    }

    //Move the button when the recipe book gui opens
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void esm_inventoryScreenRender(GuiGraphicsExtractor stack, CallbackInfo ci) {
        if (esm_invButton.hold) {
            esm_invButton.setX(stack.mouseX() - 6);
            esm_invButton.setY(stack.mouseY() - 6);
        } else {
            esm_invButton.setX(esm_getIBX());
            esm_invButton.setY(esm_getIBY());
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"))
    private void esm_onMouseReleased(MouseButtonEvent mouseButtonEvent, CallbackInfoReturnable cir) {
        if (esm_invButton.hold && mouseButtonEvent.button() == 3) {
            esm_invButton.setX(esm_invButton.getX() - leftPos);
            esm_invButton.setY(esm_invButton.getY() - topPos);
            esm_invButton.hold = false;
        }
    }

    //equivalent of AbstractContainerScreen#getGuiLeft() in forge
    @Unique
    private int esm_getIBX() {
        return leftPos + CommonConfig.get().invButtonHorizontal().get();
    }

    //equivalent of AbstractContainerScreen#getGuiTop() in forge
    @Unique
    private int esm_getIBY() {
        return topPos + CommonConfig.get().invButtonVertical().get();
    }

}
