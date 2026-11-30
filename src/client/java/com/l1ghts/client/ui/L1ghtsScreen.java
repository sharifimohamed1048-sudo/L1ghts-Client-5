package com.l1ghts.client.ui;

import com.l1ghts.client.L1ghts;
import com.l1ghts.client.L1ghtsClient;
import com.l1ghts.client.ui.panels.AiPanel;
import com.l1ghts.client.ui.panels.AuctionPanel;
import com.l1ghts.client.ui.panels.CraftingPanel;
import com.l1ghts.client.ui.panels.CalculatorPanel;
import com.l1ghts.client.ui.panels.DashboardPanel;
import com.l1ghts.client.ui.panels.HistoryPanel;
import com.l1ghts.client.ui.panels.InvestmentsPanel;
import com.l1ghts.client.ui.panels.MetaPanel;
import com.l1ghts.client.ui.panels.SettingsPanel;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Hauptfenster des L1ghts Client: macOS-inspiriertes Fenster in Schwarz/Lila mit Seitenleiste. */
public class L1ghtsScreen extends Screen {
	private static int lastTab = 0;

	private final Ui ui = new Ui();
	private final List<Panel> panels = new ArrayList<>();
	private int active;
	private EditBox input;
	private boolean inputWanted;
	private int ix, iy, iw, ih;
	private String hint = "";

	public L1ghtsScreen() {
		super(Component.literal("L1ghts Client"));
		panels.add(new DashboardPanel(this));
		panels.add(new AuctionPanel(this));
		panels.add(new CraftingPanel(this));
		panels.add(new InvestmentsPanel(this));
		panels.add(new MetaPanel(this));
		panels.add(new HistoryPanel(this));
		panels.add(new AiPanel(this));
		panels.add(new SettingsPanel(this));
		panels.add(new CalculatorPanel(this));
		active = Math.min(lastTab, panels.size() - 1);
	}

	@Override
	protected void init() {
		input = new EditBox(this.font, 0, 0, 100, 14, Component.empty());
		input.setBordered(false);
		input.setMaxLength(600);
		input.setResponder(s -> panels.get(active).onInput(s));
		input.visible = false;
		this.addWidget(input);
		panels.get(active).onShow();
	}

	// ---------------------------------------------------------------- API fuer Panels

	/** Fordert fuer diesen Frame das gemeinsame Eingabefeld an dieser Stelle an. */
	public void input(int x, int y, int w, int h, String hintText) {
		inputWanted = true;
		ix = x;
		iy = y;
		iw = w;
		ih = h;
		hint = hintText;
	}

	public void setInput(String text) {
		if (input != null) input.setValue(text);
	}

	public String inputText() {
		return input == null ? "" : input.getValue();
	}

	public void focusInput() {
		if (input != null) {
			input.visible = true;
			this.setFocused(input);
			input.setFocused(true);
		}
	}

	public void selectTab(int i) {
		if (i < 0 || i >= panels.size()) return;
		active = i;
		lastTab = i;
		input.setValue("");
		input.setFocused(false);
		panels.get(i).onShow();
	}

	/** Oeffnet einen Reiter und uebergibt ein Item. */
	public void openItem(int tab, String itemId) {
		selectTab(tab);
		panels.get(tab).selectItem(itemId);
	}

	public static final int TAB_INVESTMENTS = 3;
	public static final int TAB_HISTORY = 5;

	// ---------------------------------------------------------------- Rendering

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		ui.begin(graphics, this.font, mouseX, mouseY);
		ui.rect(0, 0, this.width, this.height, Theme.OVERLAY);

		int winW = Math.min(Math.max(320, this.width - 56), 860), winH = Math.min(Math.max(260, this.height - 56), 500);
		int wx = (this.width - winW) / 2, wy = (this.height - winH) / 2;
		// Soft violet halo and layered translucent glass frame.
		ui.rrect(wx - 4, wy - 4, winW + 8, winH + 8, Theme.GLOW_OUTER);
		ui.rrect(wx - 2, wy - 2, winW + 4, winH + 4, Theme.GLOW_INNER);
		ui.rrect(wx - 1, wy - 1, winW + 2, winH + 2, Theme.BORDER);
		ui.rrect(wx, wy, winW, winH, Theme.WINDOW);

		// Titelleiste mit "Ampel"-Punkten
		int tb = 32;
		ui.rect(wx + 3, wy + tb, winW - 6, 1, Theme.BORDER);
		dot(wx + 14, wy + 9, Theme.DOT_RED, this::onClose);
		dot(wx + 28, wy + 9, Theme.DOT_YELLOW, () -> {});
		dot(wx + 42, wy + 9, Theme.DOT_GREEN, () -> {});
		ui.textC("L1ghts Client", wx + winW / 2, wy + 8, Theme.MUTED);
		var snap = L1ghts.service.snapshot();
		String status = snap.size() + " Items  |  " + (L1ghts.service.lastRefresh() == 0 ? "keine Daten" : ageText(L1ghts.service.lastRefresh()));
		ui.textR(status, wx + winW - 12, wy + 8, Theme.FAINT);

		// Seitenleiste
		int sw = Math.min(164, Math.max(126, winW / 5));
		ui.rect(wx + 3, wy + tb + 1, sw, winH - tb - 4, Theme.SIDEBAR);
		ui.text("L1GHTS", wx + 16, wy + tb + 12, Theme.ACCENT_HI);
		ui.text("Market Intelligence", wx + 16, wy + tb + 24, Theme.FAINT);
		int ty = wy + tb + 50;
		for (int i = 0; i < panels.size(); i++) {
			final int idx = i;
			boolean act = i == active;
			boolean hv = ui.hover(wx + 8, ty, sw - 10, 20);
			if (act) {
				ui.rrect(wx + 8, ty, sw - 10, 20, Theme.ACCENT_DIM);
				ui.rect(wx + 8, ty + 4, 2, 12, Theme.ACCENT);
			} else if (hv) {
				ui.rrect(wx + 8, ty, sw - 10, 20, Theme.SURFACE2);
			}
			ui.text(panels.get(i).name(), wx + 20, ty + 6, act ? Theme.TEXT : Theme.MUTED);
			ui.hit(wx + 8, ty, sw - 10, 20, () -> selectTab(idx));
			ty += 24;
		}
		ui.text("RIGHT SHIFT  ·  CLOSE", wx + 10, wy + winH - 17, Theme.FAINT);

		// Inhalt
		int cx = wx + sw + 14, cy = wy + tb + 12, cw = winW - sw - 24, ch = winH - tb - 24;
		inputWanted = false;
		panels.get(active).render(ui, cx, cy, cw, ch);
		renderInput();
	}

	private static String ageText(long ts) {
		long s = Math.max(0, (System.currentTimeMillis() - ts) / 1000);
		return "aktualisiert " + (s < 90 ? "vor " + s + " s" : "vor " + (s / 60) + " min");
	}

	private void dot(int x, int y, int color, Runnable r) {
		boolean hv = ui.hover(x - 2, y - 2, 12, 12);
		ui.rrect(x, y, 8, 8, hv ? color : Theme.withAlpha(color, 0xCC));
		ui.hit(x - 2, y - 2, 12, 12, r);
	}

	private void renderInput() {
		if (!inputWanted) {
			if (input.visible) {
				input.visible = false;
				input.setFocused(false);
			}
			return;
		}
		boolean focused = input.isFocused();
		ui.rrect(ix, iy, iw, ih, focused ? Theme.ACCENT : Theme.BORDER);
		ui.rrect(ix + 1, iy + 1, iw - 2, ih - 2, Theme.SURFACE2);
		input.visible = true;
		input.setPosition(ix + 7, iy + (ih - 8) / 2);
		input.setWidth(iw - 14);
		if (input.getValue().isEmpty() && !focused) ui.text(ui.fit(hint, iw - 14), ix + 7, iy + (ih - 8) / 2, Theme.FAINT);
		ui.hit(ix, iy, iw, ih, this::focusInput);
		input.extractRenderState(ui.g, ui.mx, ui.my, 0f);
	}

	// ---------------------------------------------------------------- Eingabe

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		// Handle custom panel controls before vanilla widgets can consume the click.
		if (event.button() == 0 && ui.click(event.x(), event.y())) return true;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (panels.get(active).scroll(mouseX, mouseY, scrollY)) return true;
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		boolean typing = input != null && input.visible && input.isFocused();
		if (!typing && L1ghtsClient.OPEN_KEY.matches(event)) {
			this.onClose();
			return true;
		}
		if (typing && (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER)) {
			panels.get(active).onEnter();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(null);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
