package com.l1ghts.client.ui.panels;

import com.l1ghts.client.analysis.ImpactAnalyzer;
import com.l1ghts.client.analysis.InvestmentAnalyzer;
import com.l1ghts.client.model.ItemMarket;
import com.l1ghts.client.model.Opportunity;
import com.l1ghts.client.storage.MarketDb;
import com.l1ghts.client.ui.L1ghtsScreen;
import com.l1ghts.client.ui.Panel;
import com.l1ghts.client.ui.Theme;
import com.l1ghts.client.ui.Ui;
import com.l1ghts.client.util.ItemNames;
import com.l1ghts.client.util.Money;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class DashboardPanel extends Panel {
	private record Line(String left, String right, int color, String item) {}

	private record Data(List<Opportunity> metas, List<Line> invest, List<Line> movers, List<Line> chances, long at) {}

	private volatile Data data = new Data(List.of(), List.of(), List.of(), List.of(), 0);
	private volatile boolean loading;

	public DashboardPanel(L1ghtsScreen scr) {
		super(scr);
	}

	@Override
	public String name() {
		return "Dashboard";
	}

	@Override
	public void onShow() {
		if (loading || System.currentTimeMillis() - data.at() < 20_000) return;
		loading = true;
		svc.async(() -> {
			try {
				data = compute();
			} catch (RuntimeException e) {
				com.l1ghts.client.L1ghts.LOG.warn("Dashboard: {}", e.toString());
			} finally {
				loading = false;
			}
		});
	}

	private Data compute() {
		long now = System.currentTimeMillis();
		var snap = svc.snapshot();
		List<Opportunity> metas = new ArrayList<>();
		for (Opportunity o : svc.opportunities()) {
			if (o.quantity() > 0) metas.add(o);
			if (metas.size() >= 10) break;
		}
		List<ItemMarket> items = new ArrayList<>();
		for (ItemMarket m : snap.all()) if (m.hasAh()) items.add(m);
		items.sort(Comparator.comparingLong(ItemMarket::units).reversed());
		if (items.size() > 200) items = items.subList(0, 200);

		List<double[]> mov = new ArrayList<>();
		List<String> movIds = new ArrayList<>();
		List<Object[]> inv = new ArrayList<>();
		for (ItemMarket m : items) {
			var s = svc.db.series(m.item(), now - MarketDb.DAY, 600_000L);
			double ch = ImpactAnalyzer.changePct(s);
			if (!Double.isNaN(ch)) {
				mov.add(new double[]{ch});
				movIds.add(m.item());
			}
			var a = svc.assess(m.item());
			if (a.rating() != com.l1ghts.client.model.Rating.INSUFFICIENT_DATA) inv.add(new Object[]{m.item(), a});
		}
		List<Line> movers = new ArrayList<>();
		List<Integer> idx = new ArrayList<>();
		for (int i = 0; i < mov.size(); i++) idx.add(i);
		idx.sort((a, b) -> Double.compare(Math.abs(mov.get(b)[0]), Math.abs(mov.get(a)[0])));
		for (int i : idx) {
			if (movers.size() >= 10) break;
			double ch = mov.get(i)[0];
			movers.add(new Line(ItemNames.pretty(movIds.get(i)), Money.pct(ch), Theme.signColor(ch), movIds.get(i)));
		}
		inv.sort((a, b) -> Double.compare(((InvestmentAnalyzer.Assessment) b[1]).score(), ((InvestmentAnalyzer.Assessment) a[1]).score()));
		List<Line> invest = new ArrayList<>();
		for (Object[] o : inv) {
			if (invest.size() >= 10) break;
			var a = (InvestmentAnalyzer.Assessment) o[1];
			invest.add(new Line(ItemNames.pretty((String) o[0]), a.rating().label, Theme.ratingColor(a.rating().label), (String) o[0]));
		}
		List<Line> chances = new ArrayList<>();
		for (String[] s : ImpactAnalyzer.belowAverage(snap, svc.db, now - 30 * MarketDb.DAY, 3_600_000L, 8, 10)) {
			chances.add(new Line(ItemNames.pretty(s[0]), "-" + s[1] + "%", Theme.GREEN, s[0]));
		}
		return new Data(metas, invest, movers, chances, now);
	}

	@Override
	public void render(Ui ui, int x, int y, int w, int h) {
		Data d = data;
		var snap = svc.snapshot();
		int withAh = 0;
		for (ItemMarket m : snap.all()) if (m.hasAh()) withAh++;
		var counts = svc.db.counts();

		ui.text("Marktueberblick", x, y, Theme.TEXT);
		ui.text(loading ? "aktualisiere..." : (d.at() == 0 ? "" : "Stand " + ago(d.at())), x + w - 120, y, Theme.FAINT);
		int cardW = (w - 3 * 8) / 4, cy = y + 16, ch = 40;
		stat(ui, x, cy, cardW, ch, "Items im Auction House", String.valueOf(withAh), Theme.TEXT);
		stat(ui, x + (cardW + 8), cy, cardW, ch, "Scans / Messpunkte", counts.scans() + " / " + counts.observations(), Theme.TEXT);
		double best = d.metas().isEmpty() ? Double.NaN : d.metas().get(0).profit();
		stat(ui, x + 2 * (cardW + 8), cy, cardW, ch, "Beste Meta (Gewinn)", Double.isNaN(best) ? "keine" : Money.format(best), Theme.GREEN);
		boolean ai = com.l1ghts.client.L1ghts.agent.hasModel();
		stat(ui, x + 3 * (cardW + 8), cy, cardW, ch, "L1ghts AI", ai ? "Modell aktiv" : "Regel-Modus", ai ? Theme.ACCENT_HI : Theme.AMBER);

		int top = cy + ch + 10;
		int colW = (w - 8) / 2, rowH = (h - (top - y) - 8) / 2;
		listCard(ui, x, top, colW, rowH, "Top 10 profitable Metas", d.metas().stream().map(o -> new Line(o.name(), "+" + Money.format(o.profit()), Theme.GREEN, o.product())).toList(), true);
		listCard(ui, x + colW + 8, top, colW, rowH, "Top 10 Investments", d.invest(), false);
		listCard(ui, x, top + rowH + 8, colW, rowH, "Groesste Preisaenderungen (24h)", d.movers(), false);
		listCard(ui, x + colW + 8, top + rowH + 8, colW, rowH, "Neue Marktchancen (unter Durchschnitt)", d.chances(), false);

		if (!svc.cfg.feesConfirmed) {
			ui.badge("Gebuehren nicht bestaetigt (Settings)", x + w - ui.badgeWidth("Gebuehren nicht bestaetigt (Settings)"), y - 3 + 0, Theme.AMBER);
		}
	}

	private void stat(Ui ui, int x, int y, int w, int h, String label, String value, int color) {
		ui.card(x, y, w, h);
		ui.text(ui.fit(label, w - 12), x + 8, y + 7, Theme.MUTED);
		ui.text(ui.fit(value, w - 12), x + 8, y + 22, color);
	}

	private void listCard(Ui ui, int x, int y, int w, int h, String title, List<Line> lines, boolean money) {
		ui.card(x, y, w, h);
		ui.text(title, x + 8, y + 7, Theme.ACCENT_HI);
		ui.hline(x + 8, y + 19, w - 16, Theme.BORDER);
		int ry = y + 24, max = Math.max(0, (h - 28) / 12);
		if (lines.isEmpty()) {
			ui.text("Noch keine Daten – Menues im Spiel oeffnen.", x + 8, ry, Theme.FAINT);
			return;
		}
		for (int i = 0; i < Math.min(max, lines.size()); i++) {
			Line l = lines.get(i);
			boolean hv = ui.hover(x + 4, ry - 2, w - 8, 12);
			if (hv) ui.rect(x + 4, ry - 2, w - 8, 12, Theme.SURFACE3);
			ui.text((i + 1) + ".", x + 8, ry, Theme.FAINT);
			ui.text(ui.fit(l.left(), w - 90), x + 24, ry, Theme.TEXT);
			ui.textR(l.right(), x + w - 8, ry, l.color());
			if (!money && l.item() != null) {
				final String it = l.item();
				ui.hit(x + 4, ry - 2, w - 8, 12, () -> scr.openItem(L1ghtsScreen.TAB_INVESTMENTS, it));
			}
			ry += 12;
		}
	}
}
