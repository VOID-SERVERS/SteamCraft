package dev.steamcraft.common.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
//? if >=26.4 {
/*import java.util.HashMap;
import java.util.Map;
*///?}
import java.util.function.Consumer;
//? if <1.21.5
import com.mojang.blaze3d.systems.RenderSystem;
//? if >=26.4 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
*///?} else if >=1.21.6 {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?} else if >=1.21.2 {
/*import net.minecraft.client.renderer.RenderType;
*///?}
//? if <26.4
import net.minecraft.client.renderer.texture.DynamicTexture;
//? if >=1.21.2
/*import net.minecraft.util.ARGB;*/

public final class Gfx {
	private static final List<Consumer<GuiGraphics>> OVERLAYS = new ArrayList<>();
	//? if >=26.4
	/*private static final Map<ResourceLocation, TextureResources> TEXTURES = new HashMap<>();*/

	private Gfx() {
	}

	public static final class LiveTexture {
		private final ResourceLocation id;
		private final NativeImage image;
		//? if >=26.4 {
		/*private final TextureResources resources;
		*///?} else {
		private final DynamicTexture texture;
		//?}

		public LiveTexture(ResourceLocation id, NativeImage image) {
			this.id = id;
			this.image = image;
			//? if >=26.4 {
			/*releaseTexture(id);
			resources = TextureResources.from2dImage(id::toString, image);
			TEXTURES.put(id, resources);
			Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
			*///?} else if >=1.21.5 {
			/*texture = new DynamicTexture(id::toString, image);
			Minecraft.getInstance().getTextureManager().register(id, texture);
			*///?} else {
			texture = new DynamicTexture(image);
			Minecraft.getInstance().getTextureManager().register(id, texture);
			//?}
		}

		public NativeImage image() {
			return image;
		}

		public void upload() {
			//? if >=26.4 {
			/*image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), resources.texture());
			*///?} else {
			texture.upload();
			//?}
		}

		public void release() {
			releaseTexture(id);
			//? if >=26.4
			/*image.close();*/
		}
	}

	public static void registerTexture(ResourceLocation id, NativeImage image) {
		//? if >=26.4 {
		/*releaseTexture(id);
		TextureResources resources = TextureResources.from2dImage(id::toString, image);
		image.close();
		TEXTURES.put(id, resources);
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
		*///?} else {
		new LiveTexture(id, image);
		//?}
	}

	public static void releaseTexture(ResourceLocation id) {
		Minecraft.getInstance().getTextureManager().release(id);
		//? if >=26.4 {
		/*TextureResources resources = TEXTURES.remove(id);
		if (resources != null) resources.close();
		*///?}
	}

	public static int clamp(int value, int min, int max) {
		return value < min ? min : Math.min(value, max);
	}

	public static double clamp(double value, double min, double max) {
		return value < min ? min : Math.min(value, max);
	}

	public static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int height,
							float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
		//? if >=26.4 {
		/*graphics.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight);
		*///?} else if >=1.21.6 {
		/*graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight);
		*///?} else if >=1.21.2 {
		/*graphics.blit(RenderType::guiTextured, texture, x, y, u, v, width, height, regionWidth, regionHeight, textureWidth, textureHeight);
		*///?} else {
		graphics.blit(texture, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
		//?}
	}

	public static void sprite(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height) {
		//? if >=26.4 {
		/*graphics.blitSprite(GuiPipeline.TEXTURED, sprite, x, y, width, height);
		*///?} else if >=1.21.6 {
		/*graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
		*///?} else if >=1.21.2 {
		/*graphics.blitSprite(RenderType::guiTextured, sprite, x, y, width, height);
		*///?} else {
		graphics.blitSprite(sprite, x, y, width, height);
		//?}
	}

	public static void outline(GuiGraphics graphics, int x, int y, int width, int height, int color) {
		//? if >=1.21.11 {
		/*graphics.renderOutline(x, y, width, height, color);
		*///?} else if >=1.21.9 {
		/*graphics.submitOutline(x, y, width, height, color);
		*///?} else {
		graphics.renderOutline(x, y, width, height, color);
		//?}
	}

	public static void label(GuiGraphics graphics, Font font, Component text, int left, int top, int right, int bottom, int color) {
		FormattedCharSequence line = fit(font, text, right - left);
		int x = left + Math.max(0, (right - left - font.width(line)) / 2);
		int y = top + (bottom - top - font.lineHeight) / 2 + 1;
		graphics.drawString(font, line, x, y, color);
	}

	public static FormattedCharSequence fit(Font font, Component text, int maxWidth) {
		if (font.width(text) <= maxWidth) return text.getVisualOrderText();
		FormattedText cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width("...")));
		return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("...")));
	}

	public static void tooltip(GuiGraphics graphics, Font font, List<FormattedCharSequence> lines, int x, int y) {
		//? if >=1.21.6 {
		/*graphics.setTooltipForNextFrame(lines, x, y);
		*///?} else {
		graphics.renderTooltip(font, lines, x, y);
		//?}
	}

	public static boolean isVisible(AbstractWidget widget) {
		//? if >=26.4 {
		/*return widget.isVisible();
		*///?} else {
		return widget.visible;
		//?}
	}

	public static void setVisible(AbstractWidget widget, boolean visible) {
		//? if >=26.4 {
		/*widget.setVisible(visible);
		*///?} else {
		widget.visible = visible;
		//?}
	}

	public static double guiMouseX() {
		Minecraft minecraft = Minecraft.getInstance();
		Window window = minecraft.getWindow();
		//? if >=26.4 {
		/*return minecraft.mouseHandler.getScaledXPos(window);
		*///?} else {
		return minecraft.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
		//?}
	}

	public static void overlay(Consumer<GuiGraphics> draw) {
		OVERLAYS.add(draw);
	}

	public static boolean clickPopup(double mouseX, double mouseY) {
		return PopupMenu.consumeClick(mouseX, mouseY);
	}

	public static void closePopup() {
		PopupMenu.close();
	}

	public static void drawOverlays(GuiGraphics graphics, int mouseX, int mouseY) {
		if (PopupMenu.isOpen()) overlay(popup -> PopupMenu.drawShown(popup, mouseX, mouseY));
		if (OVERLAYS.isEmpty()) return;
		List<Consumer<GuiGraphics>> pending = new ArrayList<>(OVERLAYS);
		OVERLAYS.clear();
		//? if >=1.21.6 {
		/*graphics.nextStratum();
		for (Consumer<GuiGraphics> draw : pending) draw.accept(graphics);
		*///?} else {
		graphics.pose().pushPose();
		graphics.pose().translate(0, 0, 300);
		for (Consumer<GuiGraphics> draw : pending) draw.accept(graphics);
		graphics.pose().popPose();
		//?}
	}

	public static void setPixel(NativeImage image, int x, int y, int abgr) {
		//? if >=1.21.2 {
		/*image.setPixel(x, y, ARGB.fromABGR(abgr));
		*///?} else {
		image.setPixelRGBA(x, y, abgr);
		//?}
	}

	public static int argb(NativeImage image, int x, int y) {
		//? if >=1.21.2 {
		/*return image.getPixel(x, y);
		*///?} else {
		return swapRedBlue(image.getPixelRGBA(x, y));
		//?}
	}

	public static void setArgb(NativeImage image, int x, int y, int argb) {
		//? if >=1.21.2 {
		/*image.setPixel(x, y, argb);
		*///?} else {
		image.setPixelRGBA(x, y, swapRedBlue(argb));
		//?}
	}

	private static int swapRedBlue(int color) {
		return color & 0xFF00FF00 | color >> 16 & 0xFF | (color & 0xFF) << 16;
	}

	public static void playClick() {
		Ui.notePress();
		//? if >=26.4 {
		/*Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
		*///?} else {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
		//?}
	}

	public static void blended(Runnable draw) {
		//? if >=1.21.5 {
		/*draw.run();
		*///?} else {
		RenderSystem.enableBlend();
		draw.run();
		RenderSystem.disableBlend();
		//?}
	}
}
