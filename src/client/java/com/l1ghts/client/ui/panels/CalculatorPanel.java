package com.l1ghts.client.ui.panels;

import com.l1ghts.client.calc.Calculator;
import com.l1ghts.client.ui.L1ghtsScreen;
import com.l1ghts.client.ui.Panel;
import com.l1ghts.client.ui.Theme;
import com.l1ghts.client.ui.Ui;

/** Compact calculator for prices, stacks, percentages, ROI and profit expressions. */
public final class CalculatorPanel extends Panel {
	private String result = "0";
	private String error = "";
	private String lastExpression = "";

	public CalculatorPanel(L1ghtsScreen scr) { super(scr); }

	@Override public String name() { return "Calculator"; }

	@Override public void onShow() {
		if (scr.inputText().isBlank()) scr.setInput("");
	}

	@Override public void onInput(String text) {
		lastExpression = text;
		error = "";
	}

	@Override public void onEnter() { calculate(); }

	private void calculate() {
		String expression = scr.inputText().trim();
		if (expression.isEmpty()) return;
		try {
			result = Calculator.evalFormatted(expression);
			lastExpression = expression;
			error = "";
		} catch (RuntimeException ex) {
			error = ex.getMessage() == null ? "Ausdruck konnte nicht berechnet werden" : ex.getMessage();
		}
	}

	private void append(String value) { scr.setInput(scr.inputText() + value); }
	private void clear() { scr.setInput(""); result = "0"; error = ""; }
	private void backspace() {
		String s = scr.inputText();
		if (!s.isEmpty()) scr.setInput(s.substring(0, s.length() - 1));
	}

	@Override public void render(Ui ui, int x, int y, int w, int h) {
		ui.text("Calculator", x, y, Theme.TEXT);
		ui.text("Preise · Stacks · ROI · Gewinn", x + 94, y, Theme.FAINT);
		int cardY = y + 22;
		int cardW = Math.min(390, w - 8);
		int cardX = x + (w - cardW) / 2;
		ui.card(cardX, cardY, cardW, Math.min(340, h - 28));
		ui.text("AUSDRUCK", cardX + 16, cardY + 14, Theme.FAINT);
		int fieldY = cardY + 31;
		scr.input(cardX + 14, fieldY, cardW - 28, 27, "z. B. 250 stacks * 85k");
		ui.text("ERGEBNIS", cardX + 16, fieldY + 43, Theme.FAINT);
		ui.text(ui.fit(result, cardW - 32), cardX + 16, fieldY + 61, Theme.ACCENT_HI);
		if (!error.isEmpty()) ui.text(ui.fit(error, cardW - 32), cardX + 16, fieldY + 82, Theme.RED);
		else ui.text("Enter oder = zum Berechnen", cardX + 16, fieldY + 82, Theme.FAINT);

		String[][] keys = {
			{"7", "8", "9", "÷"},
			{"4", "5", "6", "×"},
			{"1", "2", "3", "-"},
			{"0", ".", "%", "+"},
			{"(", ")", "^", "⌫"}
		};
		int gap = 7, cols = 4, keyW = (cardW - 32 - gap * (cols - 1)) / cols;
		int keyH = 25, startY = fieldY + 108;
		for (int r = 0; r < keys.length; r++) {
			for (int c = 0; c < cols; c++) {
				String key = keys[r][c];
				int bx = cardX + 16 + c * (keyW + gap), by = startY + r * (keyH + 6);
				ui.button(bx, by, keyW, keyH, key, false, () -> {
					if (key.equals("⌫")) backspace();
					else append(key.equals("÷") ? "/" : key.equals("×") ? "*" : key);
				});
			}
		}
		int actionY = startY + keys.length * (keyH + 6) + 1;
		ui.button(cardX + 16, actionY, (cardW - 39) / 2, 25, "AC", false, this::clear);
		ui.button(cardX + 23 + (cardW - 39) / 2, actionY, (cardW - 39) / 2, 25, "Berechnen  =", true, this::calculate);
		ui.text("Beispiele: 40m · 64 stacks · roi(10m; 13m) · profit(5m; 8m)", cardX + 16, actionY + 34, Theme.FAINT);
	}
}
