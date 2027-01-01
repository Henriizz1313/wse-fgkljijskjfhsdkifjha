package net.henrysmod.gui;

import net.henrysmod.Browsers;
import net.henrysmod.Config;
import net.henrysmod.HoloWeb;
import net.henrysmod.Lang;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

/** Browser für Holo-TV aussuchen. */
public class HoloPickScreen extends BaseScreen {
	public HoloPickScreen(Screen parent) {
		super("Browser aussuchen", parent);
		pw = 300;
		ph = 350;
		Browsers.rescan();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Browser aussuchen");
		int x = px + 14, w = pw - 28, y = py + 40;
		var found = Browsers.found();
		boolean own = found.containsKey(cfg.hoBrowser);
		row(c, x, y, w, "Automatisch", own ? "Nimmt am liebsten Google Chrome" : Lang.t("Gerade:") + " " + Browsers.name(Browsers.current()), !own, true, "");
		for (int i = 0; i < Browsers.ALL.size(); i++) {
			var k = Browsers.ALL.get(i);
			boolean here = found.containsKey(k.id());
			row(c, x, y + 28 * (i + 1), w, k.name(), here ? "" : "Nicht installiert", own && cfg.hoBrowser.equals(k.id()), here, k.id());
		}
		boolean wait = busy();
		centeredFit(c, wait ? "Warte kurz, der Browser ist gerade beschäftigt" : "Firefox geht leider nicht, er hat eine andere Technik.", px + pw / 2, y + 260, w, wait ? 0xFFFFC04A : 0xFFA0A0B4);
		centeredFit(c, "In jedem Browser meldest du dich einmal neu an.", px + pw / 2, y + 274, w, 0xFFA0A0B4);
	}

	private static boolean busy() {
		return HoloWeb.state == HoloWeb.State.STARTING || HoloWeb.state == HoloWeb.State.LOGIN;
	}

	private void row(DrawContext c, int x, int y, int w, String name, String info, boolean on, boolean here, String id) {
		Ui.card(c, x, y, w, 24, 7, here ? hover(x, y, w, 24) : 0);
		if (on) Ui.outline(c, x, y, w, 24, 0xFF34C759);
		Ui.dot(c, x + 13, y + 12, 7, on ? 0xFF34C759 : here ? 0x60FFFFFF : 0x20FFFFFF);
		textFit(c, name, x + 24, y + 8, 110, here ? 0xFFFFFFFF : 0xFF77778A);
		if (!info.isEmpty()) textFit(c, info, x + 138, y + 8, w - 146, here ? 0xFFA0A0B4 : 0xFF66667A);
		if (here && !on) addSelf(x, y, w, 24, () -> {
			if (busy()) return;
			cfg.hoBrowser = id;
			Config.save();
			HoloWeb.changed();
		});
	}
}
