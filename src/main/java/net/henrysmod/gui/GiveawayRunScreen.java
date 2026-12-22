package net.henrysmod.gui;

import net.henrysmod.Giveaway;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

import java.util.List;

/** Großes Fenster für das laufende Giveaway (Timer, Preis, Teilnehmer). */
public class GiveawayRunScreen extends BaseScreen {
	public GiveawayRunScreen() {
		super("Giveaway", null);
		ph = 300;
	}

	private int scroll;

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, Math.min(Math.max(0, Giveaway.entrants.size() - 12), scroll - (int) Math.signum(v)));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, Giveaway.active ? "Giveaway läuft" : "Giveaway");
		ItemStack prize = Giveaway.prize();
		int ix = px + 30, iy = py + 56;
		boolean hv = hit(ix, iy, 64, 64);
		Ui.rr(c, ix - 8, iy - 8, 80, 80, hv ? 0xEE262636 : 0xEE13131D);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(ix, iy);
		c.getMatrices().scale(4f, 4f);
		c.drawItem(prize, 0, 0);
		c.getMatrices().popMatrix();
		if (hv) tooltipStack = prize;
		String name = prize.getName().getString();
		centered(c, name.length() > 16 ? name.substring(0, 16) : name, ix + 32, iy + 76, 0xFFFFFFFF);
		centered(c, "x" + cfg.gaCount, ix + 32, iy + 88, cfg.accent());
		text(c, "Maus über den Preis = Verzauberungen", px + 20, py + 168, 0xFF777788);

		long s = Giveaway.remainingMs() / 1000;
		String time = Giveaway.active ? (s / 60) + ":" + String.format("%02d", s % 60) : "--:--";
		bigCentered(c, time, px + 200, py + 56, 3.2f, Giveaway.active ? cfg.accent() : 0xFF888888);
		text(c, "Gebühr: " + cfg.gaFee, px + 140, py + 100, 0xFFFFFFFF);
		text(c, "Teilnehmer: " + Giveaway.entrants.size() + " / " + cfg.gaMin, px + 140, py + 114, 0xFFFFFFFF);
		int bw = 130;
		Ui.rr(c, px + 140, py + 130, bw, 8, 0xFF1B1B28);
		float f = Math.min(1f, Giveaway.entrants.size() / (float) Math.max(1, cfg.gaMin));
		Ui.rr(c, px + 140, py + 130, Math.max(4, (int) (bw * f)), 8, cfg.accent());
		if (!Giveaway.active) centered(c, "Beendet", px + 205, py + 150, 0xFFAAAAAA);

		text(c, "Teilnehmer (Klick = Name kopieren)", px + 290, py + 44, 0xFFAAAAB8);
		List<String> names = Giveaway.entrants;
		scroll = Math.max(0, Math.min(scroll, names.size() - 12));
		int shown = Math.min(names.size() - scroll, 12);
		for (int i = 0; i < shown; i++) {
			String n = names.get(names.size() - 1 - i - scroll);
			int y = py + 60 + i * 14;
			boolean h2 = hit(px + 288, y - 1, 150, 13);
			if (h2) Ui.rr(c, px + 288, y - 1, 150, 13, 0x55FFFFFF);
			text(c, "• " + n, px + 292, y, 0xFF9CFFB0);
			add(px + 288, y - 1, 150, 13, () -> client.keyboard.setClipboard(n));
		}
		if (names.size() > 12) text(c, "Mausrad = mehr (" + names.size() + ")", px + 292, py + 60 + 12 * 14, 0xFF777788);
		if (names.isEmpty()) text(c, "noch niemand", px + 292, py + 60, 0xFF777788);

		btn(c, px + 20, py + ph - 38, 130, 22, "Fenster verschieben ✎", () -> client.setScreen(new PositionScreen(this)));
		if (Giveaway.active) btn(c, px + 160, py + ph - 38, 130, 22, "Giveaway stoppen", Giveaway::stop);
		btn(c, px + pw - 150, py + ph - 38, 130, 22, "Schließen", () -> client.setScreen(null));
	}
}
