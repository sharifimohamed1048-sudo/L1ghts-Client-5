package com.l1ghts.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Duenne Zeichenschicht ueber GuiGraphicsExtractor (immediate mode). Nur hier werden Minecraft-Zeichenaufrufe
 * verwendet (fill, text, Font.width); die Panels rufen ausschliesslich diese Klasse auf.
 */
public final class Ui {
	public GuiGraphicsExtractor g;
	public Font font;
	public int mx, my;
	private final List<Hit> hits = new ArrayList<>();

	private record Hit(int x, int y, int w, int h, Runnable action) {}

	public void begin(GuiGraphicsExtractor g, Font font, int mx, int my) {
		this.g = g;
		this.font = font;
		this.mx = mx;
		this.my = my;
		hits.clear();
	}

	public int lh() {
		return font.lineHeight;
	}

	// ---------------------------------------------------------------- Formen

	public void rect(int x, int y, int w, int h, int color) {
		if (w <= 0 || h <= 0) return;
		g.fill(x, y, x + w, y + h, color);
	}

	/** Rechteck mit abgerundeten Ecken (Radius 3). */
	public void rrect(int x, int y, int w, int h, int color) {
		if (w < 12 || h < 12) {
			rect(x, y, w, h, color);
			return;
		}
		// Layered pixel-rounded corners approximate a frosted-glass surface.
		rect(x + 7, y, w - 14, h, color);
		rect(x + 3, y + 1, w - 6, h - 2, color);
		rect(x + 1, y + 3, w - 2, h - 6, color);
		rect(x, y + 7, w, h - 14, color);
	}

	public void card(int x, int y, int w, int h) {
		rrect(x - 2, y - 2, w + 4, h + 4, Theme.withAlpha(Theme.ACCENT, 0x18));
		rrect(x - 1, y - 1, w + 2, h + 2, Theme.BORDER);
		rrect(x, y, w, h, Theme.SURFACE);
	}

	public void hline(int x, int y, int w, int color) {
		rect(x, y, w, 1, color);
	}

	public boolean hover(int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	// ---------------------------------------------------------------- Text

	public int tw(String s) {
		return font.width(s);
	}

	public void text(String s, int x, int y, int color) {
		g.text(font, s, x, y, color, false);
	}

	public void textR(String s, int xRight, int y, int color) {
		text(s, xRight - tw(s), y, color);
	}

	public void textC(String s, int xCenter, int y, int color) {
		text(s, xCenter - tw(s) / 2, y, color);
	}

	/** Kuerzt einen Text auf maxW Pixel (mit "..."). */
	public String fit(String s, int maxW) {
		if (tw(s) <= maxW) return s;
		String e = "...";
		int n = s.length();
		while (n > 0 && tw(s.substring(0, n) + e) > maxW) n--;
		return s.substring(0, n) + e;
	}

	public List<String> wrap(String s, int maxW) {
		List<String> out = new ArrayList<>();
		for (String para : s.split("\n", -1)) {
			StringBuilder line = new StringBuilder();
			for (String word : para.split(" ")) {
				String cand = line.length() == 0 ? word : line + " " + word;
				if (tw(cand) <= maxW || line.length() == 0) {
					line = new StringBuilder(cand);
				} else {
					out.add(line.toString());
					line = new StringBuilder(word);
				}
			}
			out.add(line.toString());
		}
		return out;
	}

	// ---------------------------------------------------------------- Interaktion

	public void hit(int x, int y, int w, int h, Runnable action) {
		hits.add(new Hit(x, y, w, h, action));
	}

	/** Fuehrt die oberste Klickflaeche unter dem Mauszeiger aus. */
	public boolean click(double cx, double cy) {
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (cx >= h.x() && cx < h.x() + h.w() && cy >= h.y() && cy < h.y() + h.h()) {
				h.action().run();
				return true;
			}
		}
		return false;
	}

	public void button(int x, int y, int w, int h, String label, boolean active, Runnable action) {
		boolean hv = hover(x, y, w, h);
		int bg = active ? Theme.ACCENT_DIM : hv ? Theme.SURFACE3 : Theme.SURFACE2;
		if (active || hv) rrect(x - 1, y - 1, w + 2, h + 2, Theme.withAlpha(Theme.ACCENT, active ? 0x38 : 0x18));
		rrect(x, y, w, h, bg);
		if (active) rrect(x + 1, y + 1, w - 2, h - 2, Theme.withAlpha(Theme.ACCENT, 0x38));
		textC(fit(label, w - 6), x + w / 2, y + (h - lh()) / 2 + 1, active ? Theme.ACCENT_HI : hv ? Theme.TEXT : Theme.MUTED);
		hit(x, y, w, h, action);
	}

	public void badge(String s, int x, int y, int color) {
		int w = tw(s) + 10;
		rrect(x, y, w, lh() + 5, Theme.withAlpha(color, 0x38));
		text(s, x + 5, y + 3, color);
	}

	public int badgeWidth(String s) {
		return tw(s) + 10;
	}

	public void bar(int x, int y, int w, int h, double frac, int color) {
		rrect(x, y, w, h, Theme.SURFACE3);
		int fw = (int) Math.round(w * Math.max(0, Math.min(1, frac)));
		if (fw > 0) rrect(x, y, Math.max(fw, 4), h, color);
	}

	// ---------------------------------------------------------------- Diagramm

	/** Liniendiagramm mit Flaeche. v darf NaN enthalten (wird uebersprungen). */
	public void lineChart(int x, int y, int w, int h, double[] v, int color) {
		rrect(x, y, w, h, Theme.SURFACE2);
		if (v == null || v.length < 2) {
			textC("Keine Daten", x + w / 2, y + h / 2 - 4, Theme.FAINT);
			return;
		}
		double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
		for (double d : v) {
			if (Double.isNaN(d)) continue;
			lo = Math.min(lo, d);
			hi = Math.max(hi, d);
		}
		if (hi < lo) return;
		if (hi - lo < 1e-9) {
			hi += 1;
			lo -= 1;
		}
		int pad = 4, cw = w - 2 * pad, ch = h - 2 * pad;
		int prevY = -1;
		for (int px = 0; px < cw; px++) {
			double idx = px * (v.length - 1) / (double) Math.max(1, cw - 1);
			int i0 = (int) Math.floor(idx), i1 = Math.min(v.length - 1, i0 + 1);
			double a = v[i0], b = v[i1];
			if (Double.isNaN(a) || Double.isNaN(b)) continue;
			double val = a + (b - a) * (idx - i0);
			int py = y + pad + (int) Math.round((hi - val) / (hi - lo) * (ch - 1));
			int top = py, bottom = y + pad + ch;
			rect(x + pad + px, top, 1, bottom - top, Theme.withAlpha(color, 0x22));
			int from = prevY < 0 ? py : Math.min(prevY, py), to = prevY < 0 ? py : Math.max(prevY, py);
			rect(x + pad + px, from, 1, Math.max(1, to - from + 1), color);
			prevY = py;
		}
	}
}
