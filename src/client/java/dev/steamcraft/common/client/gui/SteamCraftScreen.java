package dev.steamcraft.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.steamcraft.common.SteamRuntime;
import dev.steamcraft.common.client.SteamOverlay;
import dev.steamcraft.core.steam.SteamClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9 {
/*import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.List;

public final class SteamCraftScreen extends Screen {
	private static final int MARGIN = 6;
	private static final int NARROW_BELOW = 320;

	private final Screen parent;
	private final TabManager tabManager = new TabManager(this::addRenderableWidget, this::removeWidget);
	private final EndPortalBackground background = new EndPortalBackground();
	private List<Tab> tabs;
	private SkinTab skinTab;
	private SideBar sideBar;
	private FlatButton back;
	private ScreenRectangle content = ScreenRectangle.empty();

	public SteamCraftScreen(Screen parent) {
		super(Component.translatable("steamcraft.screen.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		PopupMenu.close();
		FriendsTab friendsTab = new FriendsTab(this);
		skinTab = new SkinTab();
		SettingsTab settingsTab = new SettingsTab();
		tabs = List.of(friendsTab, skinTab, settingsTab);
		sideBar = new SideBar(font, List.of(
				new SideBar.Entry(friendsTab, "☺"),
				new SideBar.Entry(skinTab, "♙"),
				new SideBar.Entry(settingsTab, "⚙")
		), tabManager::getCurrentTab, this::select, SteamCraftScreen::openOwnProfile);
		addRenderableWidget(sideBar);
		back = addRenderableWidget(new FlatButton(backLabel(), this::onClose));
		select(friendsTab);
		repositionElements();
	}

	private static Component backLabel() {
		return Component.literal("← ").append(CommonComponents.GUI_BACK);
	}

	private static void openOwnProfile() {
		SteamClient steam = SteamRuntime.client();
		if (steam != null) SteamOverlay.openProfile(steam.localSteamId());
	}

	private void select(Tab tab) {
		PopupMenu.close();
		tabManager.setCurrentTab(tab, false);
	}

	@Override
	public void repositionElements() {
		if (sideBar == null) return;
		PopupMenu.close();
		boolean narrow = width < NARROW_BELOW;
		int barWidth = narrow ? SideBar.NARROW_WIDTH : SideBar.WIDTH;
		sideBar.setNarrow(narrow);
		sideBar.setRectangle(barWidth, height - 2 * MARGIN, MARGIN, MARGIN);
		back.setMessage(narrow ? Component.literal("←") : backLabel());
		back.setTooltip(narrow ? Tooltip.create(CommonComponents.GUI_BACK) : null);
		back.setRectangle(barWidth - 8, 20, MARGIN + 4, height - MARGIN - 4 - 20);
		int contentLeft = MARGIN + barWidth + 4;
		content = new ScreenRectangle(contentLeft, MARGIN, width - MARGIN - contentLeft, height - 2 * MARGIN);
		tabManager.setTabArea(content);
	}

	//? if >=1.21.9 {
	/*@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return PopupMenu.consumeClick(event.x(), event.y()) || super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == InputConstants.KEY_ESCAPE && PopupMenu.isOpen()) {
			PopupMenu.close();
			return true;
		}
		if (event.key() == InputConstants.KEY_TAB && event.hasControlDown()) {
			cycleTab(event.hasShiftDown() ? -1 : 1);
			return true;
		}
		return super.keyPressed(event);
	}
	*///?} else {
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return PopupMenu.consumeClick(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (keyCode == InputConstants.KEY_ESCAPE && PopupMenu.isOpen()) {
			PopupMenu.close();
			return true;
		}
		if (keyCode == InputConstants.KEY_TAB && hasControlDown()) {
			cycleTab(hasShiftDown() ? -1 : 1);
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}
	//?}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		PopupMenu.close();
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void cycleTab(int step) {
		int index = tabs.indexOf(tabManager.getCurrentTab());
		select(tabs.get(Math.floorMod(index + step, tabs.size())));
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		boolean parallax = SteamRuntime.config().ui.backgroundParallax;
		background.draw(graphics, width, height, parallax ? mouseX : width / 2, parallax ? mouseY : height / 2);
		Ui.panel(graphics, content.left(), content.top(), content.width(), content.height());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		Gfx.drawOverlays(graphics, mouseX, mouseY);
	}

	@Override
	public void onFilesDrop(List<Path> files) {
		if (tabManager.getCurrentTab() != skinTab) return;
		Window window = minecraft.getWindow();
		double mouseX = minecraft.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
		skinTab.filesDropped(files, mouseX < content.left() + content.width() / 2.0);
	}

	@Override
	public void removed() {
		PopupMenu.close();
		background.close();
		super.removed();
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
