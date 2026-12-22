package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Custom Backgrounds: eigenes Bild statt Minecraft-Panorama im Hauptmenü und in der Serverliste. */
public class MenuBgScreen extends PickerScreen {
	public MenuBgScreen(Screen parent) {
		super("Custom Backgrounds", parent);
		pw = 600;
		ph = 352;
		glass = true;
	}

	/** Im Hauptmenü dahinter gleich den gewählten Hintergrund zeigen. */
	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
		if (client != null && client.world == null) {
			if (cfg.menuBg.isEmpty()) renderPanoramaBackground(c, delta);
			else Backgrounds.drawBg(c, cfg.menuBg, 0, 0, width, height, Util.getMeasuringTimeMs() / 1000.0);
		}
	}

	private static String label(String k) {
		return k.isEmpty() ? "Minecraft (Standard)" : k.contains(":") ? Backgrounds.label(k) : k;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		Ui.rrad(c, px, py, pw, ph, 10, 0x9A0A0A12);
		header(c, "Custom Backgrounds");
		text(c, "Aktuell: " + label(cfg.menuBg), px + 16, py + 38, 0xFFFFFFFF);
		btn(c, px + pw - 430, py + 34, 134, 16, LinkImport.busy() ? "Lädt …" : "Bild aus Link laden", () -> {
			status = "Bild wird geladen …";
			LinkImport.start(client.keyboard.getClipboard(), f -> filesDropped(List.of(f)), e -> status = e);
		});
		toggle(c, px + pw - 290, py + 34, 134, 16, "Ganzes Bild", cfg.bgFit, () -> {
			cfg.bgFit = !cfg.bgFit;
			Config.save();
		});
		toggle(c, px + pw - 150, py + 34, 134, 16, "Unschärfe", cfg.menuBgBlur, () -> {
			cfg.menuBgBlur = !cfg.menuBgBlur;
			Config.save();
		});
		List<String> keys = new ArrayList<>();
		keys.add("");
		keys.addAll(Backgrounds.lives());
		for (SceneList.Scene sc : Backgrounds.ALL) keys.add(sc.name());
		keys.addAll(Backgrounds.customs());
		double t = Util.getMeasuringTimeMs() / 1000.0;
		grid(c, px + 16, py + 58, pw - 40, ph - 92, keys, cfg.menuBg,
			(cc, k, x, y, w, h) -> {
				if (k.isEmpty()) {
					cc.fillGradient(x, y, x + w, y + h, 0xFF6E9CD8, 0xFF3C5E3A);
					small(cc, "Minecraft", x + w / 2, y + h / 2 - 3, w, 0xFFFFFFFF);
				} else Backgrounds.drawBg(cc, k, x, y, w, h, t);
			},
			MenuBgScreen::label,
			k -> {
				cfg.menuBg = k;
				Config.save();
				status = k.isEmpty() ? "Normales Minecraft-Panorama" : label(k) + " ist jetzt dein Menü-Hintergrund!";
			},
			k -> k.startsWith(Backgrounds.CUSTOM),
			k -> {
				Backgrounds.delete(k);
				if (cfg.menuBg.equals(k)) cfg.menuBg = "";
				if (cfg.stylesBg.equals(k)) cfg.stylesBg = Backgrounds.ALL[0].name();
				Config.save();
			},
			Backgrounds.customDir(), "Bild / GIF");
		String info = status.isEmpty() ? "Klick = setzen · Bild reinziehen oder Bild-Link kopieren → „Bild aus Link laden“ · Mausrad = mehr" : status;
		centered(c, info, px + pw / 2, py + ph - 20, status.isEmpty() ? 0xFF8888A0 : 0xFF9CFFB0);
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		String last = null;
		int bad = 0;
		for (Path f : paths) {
			try {
				String n = Backgrounds.importFile(f);
				if (n == null) bad++;
				else last = n;
			} catch (Exception e) {
				bad++;
			}
		}
		if (last != null) {
			cfg.menuBg = last;
			Config.save();
			status = label(last) + " hinzugefügt und gesetzt!";
		} else if (bad > 0) status = "Nur PNG, JPG, BMP, GIF oder MP4-Video gehen als Hintergrund.";
	}
}
