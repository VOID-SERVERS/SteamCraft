package dev.steamcraft.common.client.gui;

import dev.steamcraft.common.SteamRuntime;
import dev.steamcraft.common.client.SkinChoice;
import dev.steamcraft.common.client.Skins;
import dev.steamcraft.core.config.SkinModel;
import dev.steamcraft.core.config.SkinSource;
import dev.steamcraft.core.identity.PlayerUuids;
import dev.steamcraft.core.skin.SkinImages;
import dev.steamcraft.core.steam.SteamClient;
import net.minecraft.ChatFormatting;
//? if >=26.3 {
/*import com.mojang.blaze3d.Blaze3D;
*///?} else {
import net.minecraft.Util;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.PlayerSkinWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.Tab;
//? if >=26.2 {
/*import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.Layout;
*///?}
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class SkinTab implements Tab {
	//? if >=26.2
	/*private static final Layout EMPTY_LAYOUT = new GridLayout();*/
	private static final ResourceLocation PREVIEW_SKIN = ResourceLocation.fromNamespaceAndPath("steamcraft", "preview/skin");
	private static final ResourceLocation PREVIEW_CAPE = ResourceLocation.fromNamespaceAndPath("steamcraft", "preview/cape");
	private static final int FRAME_WIDTH = 104;
	private static final int MAX_WIDTH = 400;
	private static final int STACK_BELOW = 300;
	private static final int ROW = 22;
	private static final int CONTROL_HEIGHT = 18;

	private record RowLabel(Component text, int x, int y, AbstractWidget owner) {
	}

	private final Minecraft minecraft = Minecraft.getInstance();
	private final PlayerSkinWidget model;
	private final CapePreview cape;
	private final FlatChoice<SkinSource> skinSource;
	private final Dropdown<Path> skinFile;
	private final Segmented<SkinModel> arms;
	private final FlatChoice<SkinSource> capeSource;
	private final Dropdown<Path> capeFile;
	private final FlatButton openSkins;
	private final FlatButton openCapes;
	private final MultiLineTextWidget status;
	private final MultiLineTextWidget hint;
	private final Decoration decoration = new Decoration(this::decorate);
	private final List<RowLabel> labels = new ArrayList<>();
	private Supplier<PlayerSkin> preview;
	private ScreenRectangle area;
	private int frameX;
	private int frameY;
	private int frameHeight;
	private int separatorX;
	private int separatorRight;
	private int separatorY = -1;

	SkinTab() {
		model = new PlayerSkinWidget(FRAME_WIDTH, 150, minecraft.getEntityModels(), () -> preview.get());
		cape = new CapePreview();
		skinSource = new FlatChoice<>(Component.translatable("steamcraft.skin.skin"), List.of(SkinSource.MOJANG, SkinSource.FILE, SkinSource.NONE),
				source -> Component.translatable("steamcraft.skin.source." + id(source)), () -> SkinChoice.current().source, this::skinSourceChanged)
				.valueOnly();
		skinFile = new Dropdown<>(minecraft.font, Component.translatable("steamcraft.skin.file"), () -> filesForList(true),
				file -> Component.literal(file.getFileName().toString()), file -> pickFile(file, true))
				.icon((graphics, file, x, y, size) -> SkinThumbnails.drawFace(graphics, file, x, y, size))
				.valueOnly();
		arms = new Segmented<>(Component.translatable("steamcraft.skin.arms"), List.of(SkinModel.CLASSIC, SkinModel.SLIM),
				value -> Component.translatable("steamcraft.skin.arms." + id(value)), () -> SkinChoice.current().model, this::armsChanged);
		capeSource = new FlatChoice<>(Component.translatable("steamcraft.skin.cape"), List.of(SkinSource.MOJANG, SkinSource.FILE, SkinSource.NONE),
				source -> Component.translatable("steamcraft.skin.cape_source." + id(source)), () -> SkinChoice.current().cape, this::capeSourceChanged)
				.valueOnly();
		capeFile = new Dropdown<>(minecraft.font, Component.translatable("steamcraft.skin.cape_file"), () -> filesForList(false),
				file -> Component.literal(file.getFileName().toString()), file -> pickFile(file, false))
				.icon((graphics, file, x, y, size) -> SkinThumbnails.drawCape(graphics, file, x + 2, y, size))
				.valueOnly();
		openSkins = new FlatButton(Component.translatable("steamcraft.skin.open_skins"), () -> openFolder(true));
		openCapes = new FlatButton(Component.translatable("steamcraft.skin.open_capes"), () -> openFolder(false));
		status = new MultiLineTextWidget(CommonComponents.EMPTY, minecraft.font);
		hint = new MultiLineTextWidget(Component.translatable("steamcraft.skin.drop_hint").withStyle(ChatFormatting.GRAY), minecraft.font);
		hint.setCentered(true);
		update();
	}

	private static String id(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}

	public Component getTabTitle() {
		return Component.translatable("steamcraft.tab.skin");
	}

	//? if >=1.21.6 {
	/*@Override
	public Component getTabExtraNarration() {
		return Component.empty();
	}
	*///?}

	//? if >=26.2 {
	/*@Override
	public Layout getLayout() {
		return EMPTY_LAYOUT;
	}
	*///?}

	@Override
	public void visitChildren(Consumer<AbstractWidget> visitor) {
		visitor.accept(decoration);
		visitor.accept(skinFile);
		visitor.accept(capeFile);
		visitor.accept(model);
		visitor.accept(cape);
		visitor.accept(skinSource);
		visitor.accept(arms);
		visitor.accept(capeSource);
		visitor.accept(openSkins);
		visitor.accept(openCapes);
		visitor.accept(status);
		visitor.accept(hint);
	}

	@Override
	public void doLayout(ScreenRectangle area) {
		this.area = area;
		Font font = minecraft.font;
		int width = Math.min(MAX_WIDTH, area.width() - 16);
		int left = area.left() + (area.width() - width) / 2;
		int top = area.top() + 10;
		boolean stacked = width < STACK_BELOW;
		int hintHeight = font.split(Component.translatable("steamcraft.skin.drop_hint"), width).size() * font.lineHeight;
		frameHeight = stacked ? Math.min(110, area.height() / 3) : Math.min(170, area.height() - 30 - hintHeight);
		frameX = stacked ? left + (width - FRAME_WIDTH) / 2 : left;
		frameY = top;
		model.setRectangle(FRAME_WIDTH - 28, frameHeight - 18, frameX + 4, frameY + 4);
		cape.setRectangle(20, 32, frameX + FRAME_WIDTH - 24, frameY + frameHeight - 18 - 32);

		int x = stacked ? left : left + FRAME_WIDTH + 12;
		int columnWidth = stacked ? width : width - FRAME_WIDTH - 12;
		Component sourceLabel = Component.translatable("steamcraft.skin.label.source");
		Component fileLabel = Component.translatable("steamcraft.skin.label.file");
		Component armsLabel = Component.translatable("steamcraft.skin.arms");
		Component capeLabel = Component.translatable("steamcraft.skin.cape");
		Component capeFileLabel = Component.translatable("steamcraft.skin.label.cape_file");
		int labelWidth = 0;
		for (Component text : List.of(sourceLabel, fileLabel, armsLabel, capeLabel, capeFileLabel)) labelWidth = Math.max(labelWidth, font.width(text));
		labelWidth = Math.min(labelWidth + 8, columnWidth / 2);
		int controlX = x + labelWidth;
		int controlWidth = columnWidth - labelWidth;
		labels.clear();
		int y = stacked ? frameY + frameHeight + 8 : top;
		y = row(sourceLabel, skinSource, x, controlX, controlWidth, y);
		y = row(fileLabel, skinFile, x, controlX, controlWidth, y);
		y = row(armsLabel, arms, x, controlX, controlWidth, y);
		separatorX = x;
		separatorRight = x + columnWidth;
		separatorY = y + 2;
		y += 7;
		y = row(capeLabel, capeSource, x, controlX, controlWidth, y);
		y = row(capeFileLabel, capeFile, x, controlX, controlWidth, y);
		y += 4;
		int half = (columnWidth - 4) / 2;
		openSkins.setRectangle(half, 20, x, y);
		openCapes.setRectangle(columnWidth - half - 4, 20, x + half + 4, y);
		y += 26;
		skinFile.setLimits(area.top(), area.bottom());
		capeFile.setLimits(area.top(), area.bottom());
		status.setMaxWidth(columnWidth);
		status.setPosition(x, y);
		hint.setMaxWidth(width);
		hint.setPosition(area.left() + (area.width() - hint.getWidth()) / 2, area.bottom() - 6 - hint.getHeight());
	}

	private int row(Component label, AbstractWidget control, int x, int controlX, int controlWidth, int y) {
		if (!Gfx.isVisible(control)) return y;
		control.setRectangle(controlWidth, CONTROL_HEIGHT, controlX, y);
		labels.add(new RowLabel(label, x, y + (CONTROL_HEIGHT - 8) / 2, control));
		return y + ROW;
	}

	private void decorate(GuiGraphics graphics) {
		Font font = minecraft.font;
		graphics.fill(frameX, frameY, frameX + FRAME_WIDTH, frameY + frameHeight, 0xA0000000);
		graphics.fillGradient(frameX + 1, frameY + 1, frameX + FRAME_WIDTH - 1, frameY + frameHeight - 16, 0x30355F5B, 0x00000000);
		Gfx.outline(graphics, frameX, frameY, FRAME_WIDTH, frameHeight, Ui.PANEL_BORDER);
		Gfx.label(graphics, font, Component.translatable("steamcraft.skin.rotate_hint"), frameX + 2, frameY + frameHeight - 14,
				frameX + FRAME_WIDTH - 2, frameY + frameHeight - 2, Ui.TEXT_DIM);
		for (RowLabel label : labels) {
			if (Gfx.isVisible(label.owner())) graphics.drawString(font, label.text(), label.x(), label.y(), Ui.TEXT_DIM);
		}
		if (separatorY >= 0) graphics.fill(separatorX, separatorY, separatorRight, separatorY + 1, Ui.SEPARATOR);
	}

	private void skinSourceChanged(SkinSource source) {
		if (source == SkinSource.FILE && !Files.isRegularFile(SkinChoice.copyOf(true))) {
			List<Path> files = SkinChoice.folderPngs(true);
			if (files.isEmpty()) {
				error(Component.translatable("steamcraft.skin.no_skins"));
				return;
			}
			if (!useFile(files.get(0), true)) {
				return;
			}
		} else {
			SkinChoice.setSkinSource(source);
		}
		saveAndUpload(false);
	}

	private void capeSourceChanged(SkinSource source) {
		if (source == SkinSource.FILE && !Files.isRegularFile(SkinChoice.copyOf(false))) {
			List<Path> files = SkinChoice.folderPngs(false);
			if (files.isEmpty()) {
				error(Component.translatable("steamcraft.skin.no_capes"));
				return;
			}
			if (!useFile(files.get(0), false)) {
				return;
			}
		} else {
			SkinChoice.setCapeSource(source);
		}
		saveAndUpload(true);
	}

	private void armsChanged(SkinModel value) {
		SkinChoice.setModel(value);
		saveAndUpload(false);
	}

	private static List<Path> filesForList(boolean skin) {
		List<Path> files = SkinChoice.folderPngs(skin);
		SkinThumbnails.prepare(files);
		return files;
	}

	private void pickFile(Path file, boolean skin) {
		if (useFile(file, skin)) saveAndUpload(!skin);
	}

	private boolean useFile(Path file, boolean skin) {
		try {
			if (skin) {
				SkinChoice.useSkinFile(file);
			} else {
				SkinChoice.useCapeFile(file);
			}
			return true;
		} catch (IllegalArgumentException e) {
			error(Component.translatable("steamcraft.skin.bad_file", file.getFileName().toString(), e.getMessage()));
		} catch (IOException e) {
			error(Component.translatable("steamcraft.skin.bad_file", file.getFileName().toString(), e.getMessage()));
		}
		return false;
	}

	void filesDropped(List<Path> files, boolean skin) {
		Path dir = SkinChoice.dir(skin);
		Path first = null;
		Component problem = null;
		for (Path file : files) {
			String name = file.getFileName().toString();
			if (!name.toLowerCase(Locale.ROOT).endsWith(".png") || !Files.isRegularFile(file)) {
				if (problem == null) problem = Component.translatable("steamcraft.skin.not_png");
				continue;
			}
			try {
				byte[] png = Files.readAllBytes(file);
				if (skin) {
					SkinImages.skin(png, SkinImages.MAX_FILE_BYTES);
				} else {
					SkinImages.cape(png, SkinImages.MAX_FILE_BYTES);
				}
				Files.createDirectories(dir);
				Path copy = dir.resolve(name);
				if (!copy.toAbsolutePath().equals(file.toAbsolutePath())) Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
				if (first == null) first = copy;
			} catch (IllegalArgumentException e) {
				if (problem == null) problem = Component.translatable("steamcraft.skin.bad_file", name, e.getMessage());
			} catch (IOException e) {
				if (problem == null) problem = Component.translatable("steamcraft.skin.copy_failed", e.getMessage());
			}
		}
		if (first != null && useFile(first, skin)) saveAndUpload(!skin);
		if (problem != null) error(problem);
	}

	private void openFolder(boolean skin) {
		Path dir = SkinChoice.dir(skin);
		try {
			Files.createDirectories(dir);
		} catch (IOException e) {
			error(Component.translatable("steamcraft.skin.copy_failed", e.getMessage()));
			return;
		}
		//? if >=26.3 {
		/*Blaze3D.openPath(dir);
		*///?} else {
		Util.getPlatform().openPath(dir);
		//?}
	}

	private void saveAndUpload(boolean capeChanged) {
		status.setMessage(Component.translatable("steamcraft.skin.saved").withStyle(ChatFormatting.GREEN));
		SkinChoice.saveAndUpload(sent -> {
			if (!capeChanged && SkinChoice.current().source == SkinSource.MOJANG && sent.skin == null) {
				error(Component.translatable("steamcraft.skin.no_account_skin"));
			} else if (capeChanged && SkinChoice.current().cape == SkinSource.MOJANG && sent.cape == null) {
				error(Component.translatable("steamcraft.skin.no_account_cape"));
			}
		});
		update();
	}

	private void error(Component message) {
		status.setMessage(message.copy().withStyle(ChatFormatting.RED));
	}

	private void update() {
		SkinSource source = SkinChoice.current().source;
		SkinSource capeChoice = SkinChoice.current().cape;
		Gfx.setVisible(arms, source == SkinSource.FILE);
		Gfx.setVisible(skinFile, source == SkinSource.FILE);
		showFile(skinFile, SkinChoice.current().file, true);
		Gfx.setVisible(capeFile, capeChoice == SkinSource.FILE);
		showFile(capeFile, SkinChoice.current().capeFile, false);
		boolean account = SkinChoice.hasAccount();
		skinSource.setTooltip(account ? null : Tooltip.create(Component.translatable("steamcraft.skin.no_account")));
		capeSource.setTooltip(account ? null : Tooltip.create(Component.translatable("steamcraft.skin.no_account")));
		updatePreview();
		if (area != null) doLayout(area);
	}

	private static void showFile(Dropdown<Path> dropdown, String name, boolean skin) {
		Path file = name != null ? SkinChoice.dir(skin).resolve(name) : null;
		if (file != null && Files.isRegularFile(file)) {
			SkinThumbnails.prepare(List.of(file));
			dropdown.setSelected(file, CommonComponents.EMPTY);
		} else {
			dropdown.setSelected(null, Component.translatable(name != null ? "steamcraft.skin.file.current" : "steamcraft.skin.file.none"));
		}
	}

	private void updatePreview() {
		SkinSource source = SkinChoice.current().source;
		Supplier<PlayerSkin> account = Skins.account(minecraft);
		PlayerSkin fallback = defaultSkin();
		ResourceLocation fileSkin = source == SkinSource.FILE ? SkinThumbnails.loadPreview(SkinChoice.copyOf(true), PREVIEW_SKIN) : null;
		ResourceLocation fileCape = SkinChoice.current().cape == SkinSource.FILE ? SkinThumbnails.loadPreview(SkinChoice.copyOf(false), PREVIEW_CAPE) : null;
		boolean slim = SkinChoice.current().model == SkinModel.SLIM;
		preview = () -> {
			PlayerSkin base = source == SkinSource.MOJANG && SkinChoice.hasAccount() ? account.get() : fallback;
			ResourceLocation texture = fileSkin != null ? fileSkin : Skins.body(base);
			boolean arms = fileSkin != null ? slim : Skins.slim(base);
			return Skins.of(texture, Skins.cape(base), Skins.elytra(base), arms);
		};
		SkinSource capeChoice = SkinChoice.current().cape;
		cape.texture = () -> capeChoice == SkinSource.FILE ? fileCape
				: capeChoice == SkinSource.MOJANG ? Skins.cape(account.get()) : null;
	}

	static PlayerSkin defaultSkin() {
		Minecraft minecraft = Minecraft.getInstance();
		SteamClient steam = SteamRuntime.client();
		return steam != null ? DefaultPlayerSkin.get(PlayerUuids.fromSteam(steam.localSteamId())) : DefaultPlayerSkin.get(minecraft.getGameProfile());
	}
}
