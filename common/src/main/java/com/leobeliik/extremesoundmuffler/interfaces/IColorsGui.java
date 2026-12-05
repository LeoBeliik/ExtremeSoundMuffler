package com.leobeliik.extremesoundmuffler.interfaces;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FastColor;

import java.util.Locale;

public interface IColorsGui {

    int whiteText =  0xffffffff;
    int aquaText = 0xff00dfdf;
    int greenText = 0xff00ff00;
    int grayText = 0xffBBBBBB;
    int redText = 0xffbb0000;
    int blackText = 0xff000000;
    int darkBG = FastColor.ARGB32.color(255, 0, 0, 0);
    int brightBG = FastColor.ARGB32.color(200, 50, 50, 50);
    int goldBG = FastColor.ARGB32.color(100, 255, 215, 0);
    int whiteBG = FastColor.ARGB32.color(255, 255, 255, 255);

    default void setFGColor(AbstractWidget button, String color) {
        MutableComponent message = button.getMessage().copy();
        switch (color) {
            case ("white") -> button.setMessage(message.withStyle(ChatFormatting.WHITE));
            case ("green") -> button.setMessage(message.withStyle(ChatFormatting.GREEN));
            case ("aqua") -> button.setMessage(message.withStyle(ChatFormatting.AQUA));
            default -> button.setMessage(message.withStyle(message.getStyle()));
        }
    }

    default Boolean getFGColor(MutableComponent message, String color) {
        return message.getStyle().getColor() != null && message.getStyle().getColor().toString().toLowerCase(Locale.ROOT).equals(color);
    }

}