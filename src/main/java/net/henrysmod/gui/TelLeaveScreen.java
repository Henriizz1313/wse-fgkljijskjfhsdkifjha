package net.henrysmod.gui;

import net.henrysmod.TelShare;
import net.minecraft.client.gui.DrawContext;

/** Beim Rausgehen aus dem Handy: Übertragung weiter ansehen oder schließen. */
public class TelLeaveScreen extends BaseScreen {
	public TelLeaveScreen() {
		super("Bildschirmübertragung", null);
		pw = 224;
		ph = 404;
	}

	private void out(TelShare.View v) {
		TelShare.show(v);
		client.setScreen(null);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		if (!TelShare.live()) {
			client.setScreen(null);
			return;
		}
		int cx = px + pw / 2, w = pw - 28;
		bigCentered(c, TelShare.who, cx, py + 44, 1.4f, 0xFFFFFFFF);
		TelShare.draw(c, px + 14, py + 66, w, w * 9 / 16);
		centeredFit(c, "Übertragung weiter ansehen?", cx, py + 192, w, 0xFFFFFFFF);
		primary(c, px + 14, py + 212, w, 24, "Kleines Fenster", 0xFF34C759, () -> out(TelShare.View.PIP));
		btn(c, px + 14, py + 242, w, 22, "Als Hologramm anzeigen", () -> out(TelShare.View.HOLO));
		btn(c, px + 14, py + 270, w, 22, "Übertragung schließen", () -> {
			TelShare.close();
			client.setScreen(null);
		});
		centeredFit(c, "Im Chat oder Inventar kannst du es", cx, py + 304, w, 0xFFA0A0B4);
		centeredFit(c, "mit der Maus verschieben.", cx, py + 316, w, 0xFFA0A0B4);
	}

	/** Esc = weiter ansehen. */
	@Override
	public void close() {
		out(TelShare.View.PIP);
	}
}
