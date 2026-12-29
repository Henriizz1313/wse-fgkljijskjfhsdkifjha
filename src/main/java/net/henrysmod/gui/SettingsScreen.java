package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Updater;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class SettingsScreen extends BaseScreen {
	private float applied;

	public SettingsScreen(Screen parent) {
		super("Einstellungen", parent);
		ph = 414;
	}

	@Override
	protected void setup() {
		applied = cfg.uiScale;
	}

	@Override
	protected void onScroll(double v) {
		cfg.uiScale = Math.max(0.5f, Math.min(1.5f, Math.round((cfg.uiScale + (float) Math.signum(v) * 0.05f) * 20f) / 20f));
		Config.save();
		client.setScreen(new SettingsScreen(parent));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Einstellungen");
		slider(c, "ui", px + 30, py + 50, pw - 60, "Größe der Mod", 0.5f, 1.5f, cfg.uiScale, v -> cfg.uiScale = v, Screens::pctF);
		text(c, "Mit dem Regler oder dem Mausrad einstellen", px + 30, py + 78, 0xFFA0A0B4);
		toggle(c, px + 30, py + 226, pw - 60, 24, "Glas-Modus (Menüs durchsichtig)", cfg.glassMode, () -> {
			cfg.glassMode = !cfg.glassMode;
			Config.save();
		});
		btn(c, px + 30, py + 104, pw - 60, 24, "Design", () -> client.setScreen(new ThemeScreen(this)));
		btn(c, px + 30, py + 134, pw - 60, 24, "Sprache: " + langName(), () -> client.setScreen(new LanguageScreen(this)));
		btn(c, px + 30, py + 164, pw - 60, 24, "Schriftart: " + FONTS[Math.floorMod(cfg.font, FONTS.length)], () -> client.setScreen(new FontScreen(this)));
		btn(c, px + 30, py + 194, pw - 60, 24, "Icon: " + (cfg.iconOn ? "AN" : "AUS"),
			() -> client.setScreen(new IconScreen(this)));
		btn(c, px + 30, py + 258, pw - 60, 24, "Umzug: Einstellungen in andere Launcher mitnehmen", () -> client.setScreen(new BackupScreen(this)));
		toggle(c, px + 30, py + 290, pw - 60, 24, "Automatische Updates", cfg.autoUpdate, () -> {
			cfg.autoUpdate = !cfg.autoUpdate;
			Config.save();
		});
		toggle(c, px + 30, py + 322, pw - 60, 24, "Handy-Modus (das Menü wird zum Handy)", cfg.phone, () -> {
			cfg.phone = !cfg.phone;
			Config.save();
			client.setScreen(new SettingsScreen(MenuScreen.root()));
		});
		btn(c, px + 30, py + 354, pw - 60, 24, "Handy-Hintergrund", () -> client.setScreen(new WallpaperScreen(this)));
		String up = Lang.t("Version") + " " + Updater.version() + (cfg.autoUpdate && !Updater.status().isEmpty() ? "  ·  " + Lang.t(Updater.status()) : "");
		centeredFit(c, up, px + pw / 2, py + 390, pw - 60, 0xFFA0A0B4);
		if (dragId == null && Math.abs(cfg.uiScale - applied) > 0.001f) {
			Config.save();
			client.setScreen(new SettingsScreen(parent));
		}
	}

	private String langName() {
		for (int i = 0; i < Lang.CODES.length; i++) if (Lang.CODES[i].equals(cfg.lang)) return Lang.NAMES[i];
		return "Deutsch";
	}
}
