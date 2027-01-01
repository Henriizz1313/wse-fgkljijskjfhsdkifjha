package net.henrysmod.gui;

import net.henrysmod.Auction;
import net.henrysmod.Config;
import net.henrysmod.Pay;
import net.henrysmod.Skins;
import net.henrysmod.Themes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/** Kleines Auktions-Fenster (oben rechts), wenn das große Menü zu ist: Item, Restzeit, höchste Summe, beste Bieter. */
public final class AuctionHud {
	private record Line(String name, double value) {}

	private static final int W = 158;
	private static final long RESULT_MS = 12000;
	public static int rx, ry, rw, rh;

	private AuctionHud() {
	}

	public static boolean visible() {
		return Config.on("auction") && Config.get().auHud && (Auction.live() || Auction.sinceDone() < RESULT_MS);
	}

	public static boolean inside(double mx, double my) {
		return visible() && mx >= rx && mx < rx + rw && my >= ry && my < ry + rh;
	}

	public static void render(DrawContext c, boolean preview) {
		if (!preview && !visible()) return;
		Config cfg = Config.get();
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		Themes.Theme th = Themes.get(cfg.theme);
		List<Line> rows = new ArrayList<>();
		if (preview) {
			rows.add(new Line("Steve", 1020000));
			rows.add(new Line("Alex", 200000));
			rows.add(new Line("Notch", 110001));
		} else for (Auction.Bidder b : Auction.ranking()) if (rows.size() < 3) rows.add(new Line(b.name, b.value()));
		boolean led = preview || Auction.leader() != null;
		boolean done = !preview && Auction.state() == Auction.State.DONE;
		int h = 62 + Math.max(0, rows.size() - 1) * 12 + (rows.size() > 1 ? 5 : 0) + 12;
		int sw = c.getScaledWindowWidth();
		int x = cfg.auX < 0 ? sw - W - 6 : Math.max(0, Math.min(cfg.auX, sw - W));
		int y = Math.max(0, Math.min(cfg.auY, c.getScaledWindowHeight() - h));
		rx = x;
		ry = y;
		rw = W;
		rh = h;

		int acc = th.accent();
		hudBox(c, x, y, W, h, th, !preview && Auction.anti() ? 0xFFFF5A5A : acc);

		// Item
		ItemStack st = Auction.item();
		if (st.isEmpty() && preview) st = new ItemStack(net.minecraft.item.Items.SPAWNER);
		if (!st.isEmpty()) c.drawItem(st, x + 5, y + 4);
		String nm = (st.getCount() > 1 ? st.getCount() + "x " : "") + st.getName().getString();
		c.drawTextWithShadow(tr, cut(tr, !preview && Auction.anti() ? "Letzte Chance!" : nm, W - 64), x + 25, y + 8, 0xFFFFFFFF);

		// Restzeit als Ring
		int cx = x + W - 19, cy = y + 20;
		float p = preview ? 0.6f : Auction.progress();
		long sec = preview ? 36 : (long) Math.ceil(Auction.remainingMs() / 1000.0);
		if (done) {
			ring(c, cx, cy, 13, 1f, Auction.sold() ? 0xFF5EE6B4 : 0xFF8888A0);
			c.drawCenteredTextWithShadow(tr, Auction.sold() ? "✔" : "×", cx, cy - 4, Auction.sold() ? 0xFF5EE6B4 : 0xFFAAAAB8);
		} else {
			int col = !preview && (sec <= 5 || Auction.anti()) ? 0xFFFF5555 : acc;
			ring(c, cx, cy, 13, p, col);
			String t = sec >= 100 ? (sec + 59) / 60 + "m" : String.valueOf(sec);
			c.drawCenteredTextWithShadow(tr, !preview && Auction.paused() ? "II" : t, cx, cy - 4, col);
		}

		// höchste Summe
		String sum = led ? Pay.show(rows.get(0).value()) : "Noch kein Gebot";
		float sc = led ? Math.min(1.5f, (W - 44f) / tr.getWidth(sum)) : 1f;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + 6, y + 25);
		c.getMatrices().scale(sc, sc);
		c.drawTextWithShadow(tr, sum, 0, 0, led ? 0xFFFFD24A : 0xFF9999AA);
		c.getMatrices().popMatrix();

		// Platz 1
		int ly = y + 43;
		if (!rows.isEmpty() && led) {
			crown(c, x + 6, ly + 3);
			Skins.head(c, rows.get(0).name(), x + 18, ly, 12);
			boolean tag = done && Auction.sold();
			int tw = tag ? tr.getWidth("VERKAUFT") + 6 : 0;
			c.drawTextWithShadow(tr, cut(tr, rows.get(0).name(), W - 40 - tw), x + 34, ly + 2, 0xFF8CF0A8);
			if (tag) {
				Ui.rrad(c, x + W - tw - 5, ly, tw, 12, 3, 0xFFFFD24A);
				c.drawText(tr, "VERKAUFT", x + W - tw - 2, ly + 2, 0xFF2A1C00, false);
			}
		} else if (done) c.drawTextWithShadow(tr, "Nicht verkauft", x + 6, ly + 2, 0xFFAAAAB8);
		else c.drawTextWithShadow(tr, cut(tr, "/pay " + MinecraftClient.getInstance().getSession().getUsername(), W - 12), x + 6, ly + 2, 0xFFAAAAB8);

		// Platz 2 und 3
		if (rows.size() > 1) {
			c.fill(x + 6, y + 59, x + W - 6, y + 60, 0x30FFFFFF);
			for (int i = 1; i < rows.size(); i++) {
				int yy = y + 63 + (i - 1) * 12;
				c.drawTextWithShadow(tr, String.valueOf(i + 1), x + 7, yy + 1, i == 1 ? 0xFFD0D6E4 : 0xFFE0A070);
				Skins.head(c, rows.get(i).name(), x + 16, yy, 10);
				String v = Pay.show(rows.get(i).value());
				int vw = tr.getWidth(v);
				c.drawTextWithShadow(tr, v, x + W - 6 - vw, yy + 1, 0xFFBFC4D4);
				c.drawTextWithShadow(tr, cut(tr, rows.get(i).name(), W - 42 - vw), x + 29, yy + 1, 0xFFBFC4D4);
			}
		}
		c.drawCenteredTextWithShadow(tr, cut(tr, Pay.ign(), W - 12), x + W / 2, y + h - 12, 0xFFFFFFFF);
	}

	/** Gemeinsamer Kasten der kleinen Fenster im Spiel. */
	static void hudBox(DrawContext c, int x, int y, int w, int h, Themes.Theme th, int acc) {
		Ui.shadow(c, x, y + 2, w, h, 9, 0x90000000);
		Ui.rgrad(c, x - 1, y - 1, w + 2, h + 2, 10, Ui.alpha(acc, 0xD0), Ui.alpha(Ui.lerp(acc, th.accent2(), 0.7f), 0x50));
		Ui.rgrad(c, x, y, w, h, 9, 0xF01C1C2A, 0xF00C0C14);
		Ui.rgrad(c, x + 1, y + 1, w - 2, Math.min(22, h / 2), 8, Ui.alpha(acc, 0x48), Ui.alpha(acc, 0x06));
	}

	static String cut(TextRenderer tr, String s, int max) {
		if (tr.getWidth(s) <= max) return s;
		while (s.length() > 1 && tr.getWidth(s + "…") > max) s = s.substring(0, s.length() - 1);
		return s + "…";
	}

	/** Kleine Krone (9 x 6). */
	static void crown(DrawContext c, int x, int y) {
		int g = 0xFFFFC83A, d = 0xFFD08A10;
		c.fill(x, y, x + 1, y + 5, g);
		c.fill(x + 1, y + 2, x + 2, y + 5, g);
		c.fill(x + 2, y + 3, x + 3, y + 5, g);
		c.fill(x + 3, y + 1, x + 4, y + 5, g);
		c.fill(x + 4, y, x + 5, y + 5, g);
		c.fill(x + 5, y + 1, x + 6, y + 5, g);
		c.fill(x + 6, y + 3, x + 7, y + 5, g);
		c.fill(x + 7, y + 2, x + 8, y + 5, g);
		c.fill(x + 8, y, x + 9, y + 5, g);
		c.fill(x, y + 5, x + 9, y + 6, d);
	}

	/** Glatter Zeit-Ring mit leuchtender Spitze; part = gefüllter Anteil (im Uhrzeigersinn ab oben). */
	static void ring(DrawContext c, int cx, int cy, int r, float part, int col) {
		int n = Math.max(40, Math.min(110, Math.round(r * 2.6f))), len = Math.max(2, r / 6);
		float seg = (float) (Math.PI * 2 * r / n) + 0.7f;
		if (part > 0) Ui.tex(c, Ui.GLOW, cx - r * 3 / 2, cy - r * 3 / 2, r * 3, r * 3, 64, 64, Ui.alpha(col, 0x30));
		for (int i = 0; i < n; i++) {
			boolean on = i < Math.ceil(part * n - 1e-4);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, cy);
			c.getMatrices().rotate((float) (i * Math.PI * 2 / n));
			c.getMatrices().scale(seg / 4f, 1f);
			c.fill(-2, -r, 2, -r + len, on ? Ui.lerp(col, 0xFFFFFFFF, 0.45f * i / n) : 0x26FFFFFF);
			c.getMatrices().popMatrix();
		}
		if (part > 0.01f) {
			double a = part * Math.PI * 2 - Math.PI / 2, m = r - len / 2.0;
			int hx = (int) Math.round(cx + Math.cos(a) * m), hy = (int) Math.round(cy + Math.sin(a) * m);
			Ui.glowDot(c, hx, hy, len * 5, Ui.alpha(col, 0xC0));
			Ui.dot(c, hx, hy, len + 2, 0xFFFFFFFF);
		}
	}

	/** Pulsieren 0..1 (für die Live-Anzeige). */
	static float pulse() {
		return (float) (Math.sin(Util.getMeasuringTimeMs() / 260.0) * 0.5 + 0.5);
	}
}
