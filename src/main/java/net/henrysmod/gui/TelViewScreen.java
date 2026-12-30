package net.henrysmod.gui;

import net.henrysmod.TelShare;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Bildschirmübertragung groß ansehen, mit den Knöpfen für Hologramm und kleines Fenster. */
public class TelViewScreen extends BaseScreen {
	public TelViewScreen(Screen parent) {
		super("Bildschirmübertragung", parent);
	}

	@Override
	protected void setup() {
		fill();
		TelShare.closed = false;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		if (!TelShare.live()) {
			close();
			return;
		}
		header(c, TelShare.who + "  ·  " + TelShare.sharp);
		TelShare.draw(c, px + 8, py + 30, pw - 16, ph - 60);
		String[] t = {"Als Hologramm anzeigen", "Kleines Fenster", "Schließen"};
		int gap = 6, w = Math.min(130, (pw - 24 - 3 * gap) / 4), x = px + (pw - 4 * w - 3 * gap) / 2, y = py + ph - 25;
		primary(c, x, y, w, 18, t[0], 0xFF34C759, () -> out(TelShare.View.HOLO));
		btn(c, x + w + gap, y, w, 18, t[1], () -> out(TelShare.View.PIP));
		toggle(c, x + 2 * (w + gap), y, w, 18, "Ton vom Bildschirm", cfg.telScreen, net.henrysmod.Tel::screenSound);
		btn(c, x + 3 * (w + gap), y, w, 18, t[2], () -> {
			TelShare.close();
			close();
		});
	}

	private void out(TelShare.View v) {
		TelShare.show(v);
		client.setScreen(null);
	}

	@Override
	protected void leave() {
		if (!TelShare.ask()) super.leave();
	}

	@Override
	public void close() {
		if (parent != null || !TelShare.ask()) super.close();
	}
}
