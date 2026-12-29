package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** App „Hintergrund“: fertige Bilder, eigene zum Reinziehen und die Fotos aus dem Spiel. */
public class WallpaperScreen extends BaseScreen {
	private static final int TW = 62, TH = 100, GAP = 6;
	private static int tab;
	private List<Path> photos = List.of();
	private float scroll;
	private int target;
	private String status = "";
	private long statusMs;

	public WallpaperScreen(Screen parent) {
		super("Hintergrund", parent);
		pw = 224;
		ph = cfg.phone ? 404 : 330;
	}

	@Override
	protected void setup() {
		photos = PhotosScreen.files();
	}

	@Override
	public void removed() {
		super.removed();
		PhoneWall.freeSmall();
		PhotosScreen.free();
	}

	@Override
	protected void onScroll(double v) {
		target -= (int) Math.round(v * 50);
	}

	private void say(String t) {
		status = t;
		statusMs = Util.getMeasuringTimeMs();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Hintergrund");
		String[] names = {"Fertige", "Eigene", "Fotos"};
		tabPad = 22;
		int tw = 0;
		for (String n : names) tw += textRenderer.getWidth(tx(n)) + tabPad;
		tabs(c, px + (pw - tw) / 2, py + 38, 17, names, tab, i -> {
			tab = i;
			target = 0;
			scroll = 0;
		});
		int x0 = px + (pw - 3 * TW - 2 * GAP) / 2, y0 = py + 62, h = ph - 62 - 70;
		List<String> keys = tab == 0 ? PhoneWall.ready() : tab == 1 ? PhoneWall.own() : List.of();
		// bei „Eigene“ ist das erste Feld zum Reinziehen
		int plus = tab == 1 ? 1 : 0, n = tab == 2 ? photos.size() : keys.size() + plus, line = TH + 13 + GAP;
		int max = Math.max(0, (n + 2) / 3 * line - GAP - h);
		target = Math.max(0, Math.min(max, target));
		scroll = glide(scroll, target);
		if (n == 0) {
			centeredFit(c, "Noch keine Fotos.", px + pw / 2, y0 + 60, pw - 20, 0xFFD0D0DC);
			centeredFit(c, "Mach eins mit der Kamera-App oder F2.", px + pw / 2, y0 + 74, pw - 20, 0xFFB0B0C4);
		}
		c.enableScissor(px + 2, y0 - 2, px + pw - 2, y0 + h);
		for (int i = 0; i < n; i++) {
			int x = x0 + i % 3 * (TW + GAP), y = y0 + i / 3 * line - Math.round(scroll);
			if (y + TH + 13 < y0 || y > y0 + h) continue;
			int vy = Math.max(y, y0), vh = Math.min(y + TH, y0 + h) - vy;
			boolean hv = vh > 0 && hit(x, vy, TW, vh);
			if (plus == 1 && i == 0) {
				Ui.rrad(c, x, y, TW, TH, 7, hv ? 0x60FFFFFF : 0x38FFFFFF);
				centered(c, "+", x + TW / 2, y + 26, 0xFFFFFFFF);
				centeredFit(c, "Bild hier", x + TW / 2, y + 44, TW - 8, 0xFFFFFFFF);
				centeredFit(c, "reinziehen", x + TW / 2, y + 55, TW - 8, 0xFFFFFFFF);
				centeredFit(c, "Ordner öffnen", x + TW / 2, y + TH + 3, TW, 0xFFC0C0D0);
				if (vh > 0) addSelf(x, vy, TW, vh, () -> {
					try {
						Files.createDirectories(PhoneWall.dir());
						Util.getOperatingSystem().open(PhoneWall.dir().toFile());
					} catch (java.io.IOException ignored) {
					}
				});
				continue;
			}
			if (tab == 2) {
				Path f = photos.get(i);
				var id = PhotosScreen.thumb(f);
				c.fill(x, y, x + TW, y + TH, 0xFF1A1C28);
				if (id != null) PhotosScreen.cover(c, id, f, x, y, TW, TH);
				if (hv) c.fill(x, y, x + TW, y + TH, 0x28FFFFFF);
				if (vh > 0) addSelf(x, vy, TW, vh, () -> say(PhoneWall.use(f) ? "Foto ist jetzt dein Hintergrund!" : "Dieses Foto geht nicht."));
				continue;
			}
			String key = keys.get(i - plus);
			boolean sel = key.equals(cfg.phWall);
			c.fill(x - 2, y - 2, x + TW + 2, y + TH + 2, sel ? 0xFFFFFFFF : hv ? 0x90FFFFFF : 0x30FFFFFF);
			PhoneWall.thumb(c, key, x, y, TW, TH);
			centeredFit(c, PhoneWall.label(key), x + TW / 2, y + TH + 4, TW, sel ? 0xFFFFFFFF : 0xFFC8C8D6);
			if (vh > 0) addSelf(x, vy, TW, vh, () -> {
				PhoneWall.set(key);
				say("Neuer Hintergrund!");
			});
			if (tab == 1 && hv && y >= y0) btn(c, x + TW - 15, y + 2, 13, 13, "×", () -> PhoneWall.delete(key));
		}
		c.disableScissor();
		scrollbar(c, px + pw - 7, y0, h, scroll, max);
		int sy = py + ph - 62, sw = pw - 28;
		boolean file = cfg.phWall.startsWith(PhoneWall.FILE);
		if (file) sw = (sw - 14) / 2;
		slider(c, "hell", px + 14, sy, sw, "Hell", 0.3f, 1, cfg.phBright, v -> cfg.phBright = v, BaseScreen::pct);
		if (file) slider(c, "pos", px + 28 + sw, sy, sw, "Ausschnitt", 0, 1, cfg.phWallPos, v -> cfg.phWallPos = v, BaseScreen::pct);
		boolean fresh = Util.getMeasuringTimeMs() - statusMs < 3000 && !status.isEmpty();
		centeredFit(c, fresh ? status : cfg.phone ? "Bilder kannst du einfach aufs Handy ziehen" : "Zu sehen im Handy-Modus (Einstellungen)", px + pw / 2, py + ph - 26, pw - 20, fresh ? 0xFF9CFFB0 : 0xFFC0C0D0);
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		tab = 1;
		target = 0;
		say(PhoneWall.drop(paths));
	}
}
