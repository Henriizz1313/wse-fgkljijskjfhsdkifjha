package net.henrysmod.gui;

import net.henrysmod.Backup;
import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/** Umzug: gesicherte Stände aus anderen Launchern ansehen und holen. */
public class BackupScreen extends BaseScreen {
	private static final int ROW = 34, LIST = 146;
	private static boolean packs = true, options = true;
	private List<Backup.Saved> saved = Backup.list();
	private int ask = -1;
	private float scroll, anim;
	private String msg = "";

	public BackupScreen(Screen parent) {
		super("Umzug", parent);
		pw = 480;
		ph = 312;
	}

	private float max() {
		return Math.max(0, saved.size() * (ROW + 5) - 5 - LIST);
	}

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, Math.min(max(), scroll - (float) v * 39));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Umzug");
		int x = px + 16, y = py + 42, w = pw - 32, half = (w - 8) / 2;
		textFit(c, "Aktivierst du die Mod in einem anderen Launcher, kommt der neueste Stand von selbst.", x + 2, y, w - 4, 0xFFDDDDE6);
		textFit(c, "Alles bleibt auf diesem PC. Keys werden nicht mitgesichert.", x + 2, y + 13, w - 4, 0xFF9C9CB0);
		toggle(c, x, y + 28, w, 20, "Automatisch sichern", cfg.bkOn, () -> {
			cfg.bkOn = !cfg.bkOn;
			Config.save();
		});
		int ly = y + 56;
		anim = glide(anim, scroll);
		if (Backup.busy()) {
			centered(c, Lang.t("Wird geholt") + ".".repeat(1 + (int) (Util.getMeasuringTimeMs() / 300 % 3)), px + pw / 2, ly + 54, 0xFFFFFFFF);
			centeredFit(c, Backup.progress(), px + pw / 2, ly + 70, w - 20, 0xFF9C9CB0);
			return;
		}
		if (saved.isEmpty()) {
			Ui.softOutline(c, x, ly, w, LIST, 0x40FFFFFF);
			centeredFit(c, "Noch nichts gesichert", px + pw / 2, ly + 60, w - 20, 0xFFFFFFFF);
			centeredFit(c, "Der erste Stand entsteht kurz nach dem Start", px + pw / 2, ly + 76, w - 20, 0xFF9C9CB0);
		}
		boolean in = hit(x, ly, w, LIST);
		c.enableScissor(x - 3, ly - 2, x + w + 3, ly + LIST + 2);
		for (int i = 0; i < saved.size(); i++) {
			final int f = i;
			Backup.Saved s = saved.get(i);
			int by = ly + i * (ROW + 5) - Math.round(anim), bw = w - (max() > 0 ? 8 : 0);
			if (by + ROW < ly || by > ly + LIST) continue;
			Ui.card(c, x, by, bw, ROW, 8, 0);
			String dir = java.nio.file.Path.of(s.from()).getFileName() + "";
			textFit(c, Backup.launcher(s.from()) + " · " + dir + (Backup.isMine(s) ? " (" + Lang.t("dieser hier") + ")" : ""), x + 10, by + 7, bw - 130, 0xFFFFFFFF);
			textFit(c, new SimpleDateFormat("dd.MM.yyyy HH:mm").format(new Date(s.time())), x + 10, by + 20, bw - 130, 0xFF9C9CB0);
			Runnable go = () -> {
				if (ask != f) ask = f;
				else {
					ask = -1;
					Backup.restore(s, packs, options, ok -> {
						if (!ok) msg = "Das hat nicht geklappt, es wurde nichts geändert";
						else if (client.currentScreen == this) client.setScreen(MenuScreen.root());
					});
				}
			};
			if (!Backup.isMine(s)) {
				if (!in) btnFace(c, x + bw - 108, by + 8, ask == i);
				else if (ask == i) primary(c, x + bw - 108, by + 8, 98, 18, "Wirklich holen?", go);
				else btn(c, x + bw - 108, by + 8, 98, 18, "Holen", go);
			}
		}
		c.disableScissor();
		scrollbar(c, x + w - 4, ly, LIST, anim, max());
		if (!msg.isEmpty()) centeredFit(c, msg, px + pw / 2, ly + LIST - 12, w - 20, 0xFFFF7070);
		toggle(c, x, ly + LIST + 8, half, 20, "Texture Packs mitholen", packs, () -> packs = !packs);
		toggle(c, x + half + 8, ly + LIST + 8, half, 20, "Minecraft-Einstellungen mitholen", options, () -> options = !options);
		textFit(c, "Beim Holen werden die Einstellungen in diesem Launcher ersetzt.", x + 2, ly + LIST + 35, w - 4, 0xFF9C9CB0);
	}

	/** Knopf ohne Klickfläche, solange die Maus außerhalb der Liste ist. */
	private void btnFace(DrawContext c, int x, int y, boolean sure) {
		Ui.card(c, x, y, 98, 18, 8, 0);
		centeredFit(c, sure ? "Wirklich holen?" : "Holen", x + 49, y + 5, 92, 0xFFFFFFFF);
	}
}
