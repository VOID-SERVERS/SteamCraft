package dev.steamcraft.common.client.gui;

import dev.steamcraft.common.SteamCraftServer;
import dev.steamcraft.common.SteamRuntime;
import dev.steamcraft.common.client.CoopHosting;
import dev.steamcraft.core.access.Invites;
import dev.steamcraft.core.config.CoopAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.9
/*import net.minecraft.client.input.MouseButtonEvent;*/
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;

import java.util.List;
import java.util.Locale;

public final class HostSettingsScreen extends Screen {
	private static final int PANEL_WIDTH = 340;
	private static final int PADDING = 10;
	private static final int GAP = 6;

	private final Screen parent;
	private final boolean change;
	private CoopAccess access;
	private boolean cheats;
	private GameType guestMode;
	private Difficulty difficulty;
	private Component error;
	private int panelX;
	private int panelY;
	private int panelWidth;
	private int panelHeight;

	private HostSettingsScreen(Screen parent, boolean change, CoopAccess access, boolean cheats, GameType guestMode, Difficulty difficulty) {
		super(Component.translatable(change ? "steamcraft.host.title.change" : "steamcraft.host.title"));
		this.parent = parent;
		this.change = change;
		this.access = access;
		this.cheats = cheats;
		this.guestMode = guestMode;
		this.difficulty = difficulty;
	}

	public static HostSettingsScreen forNew(Screen parent) {
		return new HostSettingsScreen(parent, false, SteamRuntime.config().coop.access, false, CoopHosting.guestMode(), worldDifficulty());
	}

	public static HostSettingsScreen forCurrent(Screen parent) {
		SteamCraftServer host = CoopHosting.hostedWorld();
		if (host == null) return forNew(parent);
		return new HostSettingsScreen(parent, true, host.access(), host.cheats(), CoopHosting.guestMode(), worldDifficulty());
	}

	private static Difficulty worldDifficulty() {
		IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
		return server != null ? server.getWorldData().getDifficulty() : Difficulty.NORMAL;
	}

	@Override
	protected void init() {
		Gfx.closePopup();
		panelWidth = Math.min(PANEL_WIDTH, width - 16);
		panelX = (width - panelWidth) / 2;
		panelY = Math.max(8, height / 2 - 120);
		panelHeight = Math.min(240, height - 16);
		int inner = panelWidth - 2 * PADDING;
		int half = (inner - GAP) / 2;
		int left = panelX + PADDING;
		int right = left + half + GAP;
		int top = panelY + 28;

		FlatChoice<CoopAccess> accessChoice = new FlatChoice<>(Component.translatable("steamcraft.host.access"), List.of(CoopAccess.values()),
				FriendRows::access, () -> access, value -> access = value);
		accessChoice.setRectangle(half, 20, left, top);
		addRenderableWidget(accessChoice);
		FlatChoice<Boolean> cheatsChoice = new FlatChoice<>(Component.translatable("steamcraft.host.cheats"), List.of(true, false),
				on -> on ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF, () -> cheats, value -> cheats = value);
		cheatsChoice.setRectangle(half, 20, right, top);
		addRenderableWidget(cheatsChoice);
		FlatChoice<GameType> modeChoice = new FlatChoice<>(Component.translatable("steamcraft.host.guest_mode"),
				List.of(GameType.SURVIVAL, GameType.SPECTATOR, GameType.CREATIVE, GameType.ADVENTURE),
				GameType::getShortDisplayName, () -> guestMode, value -> guestMode = value);
		modeChoice.setRectangle(half, 20, left, top + 24);
		addRenderableWidget(modeChoice);
		FlatChoice<Difficulty> difficultyChoice = new FlatChoice<>(Component.translatable("options.difficulty"), List.of(Difficulty.values()),
				Difficulty::getDisplayName, () -> difficulty, value -> difficulty = value);
		difficultyChoice.setRectangle(half, 20, right, top + 24);
		addRenderableWidget(difficultyChoice);
		if (difficultyLocked()) {
			difficultyChoice.active = false;
			difficultyChoice.setTooltip(Tooltip.create(Component.translatable("steamcraft.host.difficulty_locked")));
		}

		int buttonsY = panelY + panelHeight - PADDING - 20;
		FlatButton confirm = new FlatButton(Component.translatable(change ? "steamcraft.host.save" : "steamcraft.host.open"), this::confirm).primary();
		confirm.setRectangle(half, 20, left, buttonsY);
		addRenderableWidget(confirm);
		FlatButton cancel = new FlatButton(CommonComponents.GUI_CANCEL, this::onClose);
		cancel.setRectangle(half, 20, right, buttonsY);
		addRenderableWidget(cancel);
	}

	private boolean difficultyLocked() {
		IntegratedServer server = minecraft.getSingleplayerServer();
		return server != null && server.getWorldData().isDifficultyLocked();
	}

	private void confirm() {
		try {
			CoopHosting.open(access, cheats, guestMode, difficultyLocked() ? null : difficulty);
		} catch (CoopHosting.Failure e) {
			error = Component.translatable("steamcraft.host.failed." + e.problem.name().toLowerCase(Locale.ROOT));
			return;
		}
		minecraft.setScreen(parent);
	}

	//? if >=1.21.9 {
	/*@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return Gfx.clickPopup(event.x(), event.y()) || super.mouseClicked(event, doubleClick);
	}
	*///?} else {
	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return Gfx.clickPopup(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
	}
	//?}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.renderBackground(graphics, mouseX, mouseY, partialTick);
		Ui.panel(graphics, panelX, panelY, panelWidth, panelHeight);
		graphics.fill(panelX + 1, panelY + 1, panelX + panelWidth - 1, panelY + 21, 0x40000000);
		graphics.fill(panelX + 1, panelY + 21, panelX + panelWidth - 1, panelY + 22, Ui.SEPARATOR);
		graphics.fill(panelX + 1, panelY + 1, panelX + 3, panelY + 21, Ui.ACCENT);
		graphics.drawString(font, title, panelX + PADDING, panelY + 7, Ui.TEXT);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		int y = panelY + 82;
		int textWidth = panelWidth - 2 * PADDING;
		y = paragraph(graphics, Component.translatable("steamcraft.host.about_access." + access.id(), Invites.VALID_MINUTES), y, textWidth, 0xFFC0C0C0);
		y = paragraph(graphics, Component.translatable(cheats ? "steamcraft.host.about_cheats.on" : "steamcraft.host.about_cheats.off"), y + 4, textWidth, 0xFFC0C0C0);
		y = paragraph(graphics, Component.translatable("steamcraft.host.about_ops"), y + 4, textWidth, Ui.TEXT_DIM);
		if (error != null) paragraph(graphics, error, y + 6, textWidth, 0xFFFF5555);
		Gfx.drawOverlays(graphics, mouseX, mouseY);
	}

	private int paragraph(GuiGraphics graphics, Component text, int y, int textWidth, int color) {
		for (FormattedCharSequence line : font.split(text, textWidth)) {
			graphics.drawString(font, line, panelX + PADDING, y, color, false);
			y += font.lineHeight + 1;
		}
		return y;
	}

	@Override
	public void removed() {
		Gfx.closePopup();
		super.removed();
	}

	@Override
	public void onClose() {
		minecraft.setScreen(parent);
	}
}
