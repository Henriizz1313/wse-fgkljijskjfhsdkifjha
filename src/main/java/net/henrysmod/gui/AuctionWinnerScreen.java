package net.henrysmod.gui;

import net.henrysmod.Auction;
import net.henrysmod.Pay;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;

/** Ploppt auf, wenn eine Auktion verkauft ist: Gewinner als 3D-Figur, Summe, Item und „/tpa“ zum Kopieren. */
public class AuctionWinnerScreen extends BaseScreen {
	private static final int GOLD = 0xFFFFD24A;
	private final String name;
	private final double sum;
	private final ItemStack item;
	private final int bidders, payments;
	private final Gavel gavel;
	private long start, copied;

	public AuctionWinnerScreen(Screen parent, String name, double sum, ItemStack item, int bidders, int payments, boolean hammer) {
		super("Gewinner", parent);
		this.name = name;
		this.sum = sum;
		this.item = item.copy();
		this.bidders = bidders;
		this.payments = payments;
		gavel = hammer ? new Gavel() : null;
		pw = 470;
		ph = 304;
	}

	private int feet() {
		return py + ph - 44;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		long now = Util.getMeasuringTimeMs();
		if (start == 0) start = now;
		float age = (now - start) / 1000f;
		if (gavel != null && (age -= Gavel.TIME) < 0) {
			header(c, "Auktion endet");
			gavel.draw(c, textRenderer, px, py, pw, ph, age + Gavel.TIME, name, Pay.show(sum), item);
			btn(c, px + pw - 104, py + ph - 30, 90, 18, "Überspringen", () -> start = Util.getMeasuringTimeMs() - (long) (Gavel.TIME * 1000));
			return;
		}
		Themes.Theme th = Themes.get(cfg.theme);
		header(c, "Auktion beendet");
		int sx = px + 12, sy = py + 42, sw = 200, sh = ph - 54;
		Ui.card(c, sx, sy, sw, sh, 12, 0f);
		WinScene.back(c, sx + 2, sy + 2, sw - 4, sh - 4, feet(), th.accent(), th.accent2());

		int x = px + 226, w = pw - 240, cx = x + w / 2;
		float pop = Math.min(1f, age / 0.45f), q = pop - 1, k = 1 + 2.7f * q * q * q + 1.7f * q * q;
		Ui.glowDot(c, cx, py + 62, 190, Ui.alpha(GOLD, 0x40));
		bigCentered(c, "GEWINNER", cx, py + 48, 2.4f * Math.max(0.01f, k), Ui.lerp(GOLD, 0xFFFFFFFF, 0.35f + 0.35f * (float) Math.sin(age * 3)));
		Ui.hline(c, x, py + 73, w, GOLD, th.accent(), 0xE0);
		float ns = Math.min(1.7f, (w - 34f) / textRenderer.getWidth(name));
		int nw = Math.round(textRenderer.getWidth(name) * ns);
		AuctionHud.crown(c, cx - nw / 2 - 14, py + 84);
		bigCentered(c, name, cx, py + 80, ns, 0xFFFFFFFF);

		// Betrag zählt hoch
		float cnt = Math.min(1f, Math.max(0f, (age - 0.25f) / 0.9f));
		cnt = 1 - (1 - cnt) * (1 - cnt) * (1 - cnt);
		String v = Pay.show(cnt >= 1 ? sum : Math.floor(sum * cnt));
		panel(c, x, py + 102, w, 48, null);
		centered(c, "Gebot", cx, py + 108, 0xFFA6A6B8);
		bigCentered(c, v, cx, py + 122, Math.min(2.2f, (w - 20f) / Math.max(1, textRenderer.getWidth(Pay.show(sum)))), GOLD);

		// Item
		panel(c, x, py + 158, w, 44, null);
		Ui.glowDot(c, x + 24, py + 180, 46, Ui.alpha(th.accent(), 0x70));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + 24, py + 180 + (float) Math.sin(age * 2.4) * 1.5f);
		c.getMatrices().scale(1.9f, 1.9f);
		c.drawItem(item, -8, -8);
		c.drawStackOverlay(textRenderer, item, -8, -8);
		c.getMatrices().popMatrix();
		if (hit(x + 8, py + 164, 32, 32)) tooltipStack = item;
		textFit(c, (item.getCount() > 1 ? item.getCount() + "x " : "") + item.getName().getString(), x + 48, py + 168, w - 56, 0xFFFFFFFF);
		textFit(c, bidders + (bidders == 1 ? " Bieter" : " Bieter") + "  ·  " + payments + (payments == 1 ? " Zahlung" : " Zahlungen"), x + 48, py + 182, w - 56, 0xFFA6A6B8);

		boolean ok = now - copied < 1800;
		primary(c, x, py + 212, w, 26, ok ? "Kopiert: /tpa " + name : "Spielername kopieren", ok ? 0xFF2FA85A : Ui.lerp(cfg.accent(), 0xFF000000, 0.12f), () -> {
			client.keyboard.setClipboard("/tpa " + name);
			copied = Util.getMeasuringTimeMs();
		});
		int bw = (w - 8) / 2;
		btn(c, x, py + 246, bw, 20, "Neue Auktion", () -> {
			Auction.reset();
			client.setScreen(parent instanceof AuctionScreen ? parent : new AuctionScreen(null));
		});
		btn(c, x + bw + 8, py + 246, bw, 20, "Schließen", this::close);
		centeredFit(c, "Der Knopf kopiert \"/tpa " + name + "\" – im Chat mit Strg+V einfügen.", cx, py + 276, w, 0xFF8C8CA0);
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		float age = (Util.getMeasuringTimeMs() - start) / 1000f - (gavel == null ? 0 : Gavel.TIME);
		if (age < 0) return;
		int sx = px + 14, sy = py + 44, sw = 196, sh = ph - 58, size = Math.round(84 * s);
		// Mitte der Figur so, dass die Füße auf dem Podest stehen
		int half = Math.round(size * 1.45f), mid = real(feet()) - Math.round(size * 0.93f);
		WinScene.figure(c, name, real(sx), mid - half, real(sx + sw), mid + half, size, age * 48f + 20, -9);
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		WinScene.front(c, sx, sy, sw, sh, age);
		c.getMatrices().popMatrix();
	}
}
