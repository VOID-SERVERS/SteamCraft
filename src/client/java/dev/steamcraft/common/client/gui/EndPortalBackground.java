package dev.steamcraft.common.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.steamcraft.core.Log;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

final class EndPortalBackground {
	private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("steamcraft", "background/end_portal");
	private static final ResourceLocation SKY = ResourceLocation.withDefaultNamespace("textures/environment/end_sky.png");
	private static final ResourceLocation[] PORTAL = {
			ResourceLocation.withDefaultNamespace("textures/entity/end_portal/end_portal.png"),
			ResourceLocation.withDefaultNamespace("textures/entity/end_portal.png")
	};
	private static final int LAYERS = 15;
	private static final float[][] COLORS = {
			{0.022087F, 0.098399F, 0.110818F},
			{0.011892F, 0.095924F, 0.089485F},
			{0.027636F, 0.101689F, 0.100326F},
			{0.046564F, 0.109883F, 0.114838F},
			{0.064901F, 0.117696F, 0.097189F},
			{0.063761F, 0.086895F, 0.123646F},
			{0.084817F, 0.111994F, 0.166380F},
			{0.097489F, 0.154120F, 0.091064F},
			{0.106152F, 0.131144F, 0.195191F},
			{0.097721F, 0.110188F, 0.187229F},
			{0.133516F, 0.138278F, 0.148582F},
			{0.070006F, 0.243332F, 0.235792F},
			{0.196766F, 0.142899F, 0.214696F},
			{0.047281F, 0.315338F, 0.321970F},
			{0.204675F, 0.390010F, 0.302066F},
			{0.080955F, 0.314821F, 0.661491F}
	};
	private static final int MAX_IMAGE_WIDTH = 256;
	private static final double REFERENCE_WIDTH = 960.0;
	private static final long FRAME_MILLIS = 33;
	private static final double MILLIS_PER_GAME_TIME = 1_200_000.0;
	private static final double PARALLAX = 0.15;

	private record Frame(int width, int height, int[] argb) {
	}

	private record Sampler(int width, int height, int[] argb) {
		int at(double u, double v) {
			int x = Math.floorMod((int) Math.floor(u * width), width);
			int y = Math.floorMod((int) Math.floor(v * height), height);
			return argb[y * width + x];
		}
	}

	private final Minecraft minecraft = Minecraft.getInstance();
	private final double[] cos = new double[LAYERS + 1];
	private final double[] sin = new double[LAYERS + 1];
	private final double[] scale = new double[LAYERS + 1];
	private Sampler sky;
	private Sampler portal;
	private boolean unavailable;
	private NativeImage image;
	private DynamicTexture texture;
	private long paintedAt;
	private CompletableFuture<Frame> painting;

	EndPortalBackground() {
		for (int layer = 1; layer <= LAYERS; layer++) {
			double angle = Math.toRadians((layer * layer * 4321.0 + layer * 9.0) * 2.0);
			cos[layer] = Math.cos(angle);
			sin[layer] = Math.sin(angle);
			scale[layer] = (4.5 - layer / 4.0) * 2.0;
		}
	}

	void draw(GuiGraphics graphics, int width, int height, int mouseX, int mouseY) {
		if (!texturesLoaded()) {
			graphics.fill(0, 0, width, height, 0xFF000000);
			return;
		}
		int pixel = Math.max(2, (width + MAX_IMAGE_WIDTH - 1) / MAX_IMAGE_WIDTH);
		int imageWidth = Math.max(1, (width + pixel - 1) / pixel);
		int imageHeight = Math.max(1, (height + pixel - 1) / pixel);
		if (image == null || image.getWidth() != imageWidth || image.getHeight() != imageHeight) {
			close();
			image = new NativeImage(imageWidth, imageHeight, false);
			texture = Gfx.texture(TEXTURE.toString(), image);
			minecraft.getTextureManager().register(TEXTURE, texture);
			paintedAt = 0;
		}
		showPaintedFrame();
		long now = System.currentTimeMillis();
		if (painting == null && now - paintedAt >= FRAME_MILLIS) {
			paintedAt = now;
			double gameTime = now / MILLIS_PER_GAME_TIME;
			double parallaxX = mouseX / (double) width - 0.5;
			double parallaxY = mouseY / (double) height - 0.5;
			painting = CompletableFuture.supplyAsync(() -> paint(imageWidth, imageHeight, gameTime, parallaxX, parallaxY), Util.backgroundExecutor());
		}
		Gfx.blit(graphics, TEXTURE, 0, 0, imageWidth * pixel, imageHeight * pixel, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
	}

	private void showPaintedFrame() {
		if (painting == null || !painting.isDone()) return;
		Frame frame = painting.isCompletedExceptionally() ? null : painting.join();
		painting = null;
		if (frame == null || frame.width() != image.getWidth() || frame.height() != image.getHeight()) return;
		for (int y = 0; y < frame.height(); y++) {
			for (int x = 0; x < frame.width(); x++) Gfx.setArgb(image, x, y, frame.argb()[y * frame.width() + x]);
		}
		texture.upload();
	}

	private Frame paint(int width, int height, double gameTime, double mouseX, double mouseY) {
		int[] argb = new int[width * height];
		double zoom = width / REFERENCE_WIDTH;
		for (int py = 0; py < height; py++) {
			double screenY = (1.0 - (py + 0.5) / height) * zoom;
			for (int px = 0; px < width; px++) {
				double screenX = (px + 0.5) / width * zoom;
				int base = sky.at(screenX, screenY);
				double red = (base >> 16 & 0xFF) * COLORS[0][0];
				double green = (base >> 8 & 0xFF) * COLORS[0][1];
				double blue = (base & 0xFF) * COLORS[0][2];
				for (int layer = 1; layer <= LAYERS; layer++) {
					double depth = PARALLAX * zoom * layer / LAYERS;
					double x = screenX + mouseX * depth;
					double y = screenY - mouseY * depth;
					double u = scale[layer] * (x * cos[layer] - y * sin[layer]) + 17.0 / layer;
					double v = scale[layer] * (x * sin[layer] + y * cos[layer]) + (2.0 + layer / 1.5) * gameTime * 1.5;
					int star = portal.at(u * 0.5 + 0.25, v * 0.5 + 0.25);
					float[] color = COLORS[layer - 1];
					red += (star >> 16 & 0xFF) * color[0];
					green += (star >> 8 & 0xFF) * color[1];
					blue += (star & 0xFF) * color[2];
				}
				argb[py * width + px] = 0xFF000000 | channel(red) << 16 | channel(green) << 8 | channel(blue);
			}
		}
		return new Frame(width, height, argb);
	}

	private static int channel(double value) {
		return (int) Math.min(255, value);
	}

	private boolean texturesLoaded() {
		if (sky != null && portal != null) return true;
		if (unavailable) return false;
		sky = load(SKY);
		for (ResourceLocation candidate : PORTAL) {
			if (portal == null) portal = load(candidate);
		}
		unavailable = sky == null || portal == null;
		if (unavailable) Log.warn("End portal textures are missing, the SteamCraft screen uses a plain background");
		return !unavailable;
	}

	private Sampler load(ResourceLocation id) {
		Optional<Resource> resource = minecraft.getResourceManager().getResource(id);
		if (resource.isEmpty()) return null;
		try (InputStream in = resource.get().open(); NativeImage loaded = NativeImage.read(in)) {
			int width = loaded.getWidth();
			int height = loaded.getHeight();
			int[] argb = new int[width * height];
			for (int y = 0; y < height; y++) {
				for (int x = 0; x < width; x++) argb[y * width + x] = Gfx.argb(loaded, x, y);
			}
			return new Sampler(width, height, argb);
		} catch (IOException e) {
			Log.warn("Could not read " + id, e);
			return null;
		}
	}

	void close() {
		painting = null;
		if (texture == null) return;
		minecraft.getTextureManager().release(TEXTURE);
		texture = null;
		image = null;
	}
}
