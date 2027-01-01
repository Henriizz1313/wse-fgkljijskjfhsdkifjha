package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.CreamyKeys;
import net.henrysmod.Lang;
import net.henrysmod.Soundboard;
import net.henrysmod.Synth;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Soundboard: links die Boards, rechts die Sounds. Klick spielt ab, das Tastenfeld auf der Kachel legt den Hotkey fest. */
public class BoardScreen extends BaseScreen {
	private static final int LW = 128, COLS = 4, TH = 42, STEP = 47, GH = 229;
	/** 0 = meine Tasten, 1 = Favoriten, dann die Boards, zuletzt eigene Dateien. */
	private static int board = 2;
	private static String sel = "s:airhorn";
	private String listen = "", query = "", status = "";
	private float scroll, anim, lscroll, lanim;
	private List<Soundboard.Snd> files = Soundboard.files();

	public BoardScreen(Screen parent) {
		super("Soundboard", parent);
		pw = 664;
		ph = 392;
	}

	@Override
	protected void setup() {
		var f = makeField(px + pw - 178, py + 40, 164, 17, Lang.t("Sound suchen …"));
		f.setText(query);
		f.setChangedListener(t -> {
			query = t;
			scroll = 0;
		});
		f.setFocused(false);
		setFocused(null);
	}

	private int own() {
		return Soundboard.BOARDS.size() + 2;
	}

	private String title(int i) {
		return i == 0 ? "Meine Tasten" : i == 1 ? "Favoriten" : i == own() ? "Eigene Sounds" : Soundboard.BOARDS.get(i - 2).name();
	}

	private int color(int i) {
		return 0xFF000000 | (i == 0 ? 0xFFFFFF : i == 1 ? 0xFFD84A : i == own() ? 0x7AD8FF : Soundboard.BOARDS.get(i - 2).color());
	}

	private List<Soundboard.Snd> sounds() {
		List<Soundboard.Snd> out = new ArrayList<>();
		String q = query.strip().toLowerCase(Locale.ROOT);
		if (!q.isEmpty()) {
			java.util.Set<String> seen = new java.util.HashSet<>();
			for (var b : Soundboard.BOARDS) for (var s : b.sounds()) if ((s.name() + " " + Lang.t(s.name()) + " " + b.name()).toLowerCase(Locale.ROOT).contains(q) && seen.add(s.key())) out.add(s);
			for (var s : files) if (s.name().toLowerCase(Locale.ROOT).contains(q)) out.add(s);
			return out;
		}
		if (board == 0) for (String k : cfg.sbKeys.keySet()) {
			if (!k.equals(Soundboard.STOP)) out.add(new Soundboard.Snd(k, Soundboard.name(k)));
		} else if (board == 1) for (String k : cfg.sbFavs) out.add(new Soundboard.Snd(k, Soundboard.name(k)));
		else if (board == own()) return files;
		else return Soundboard.BOARDS.get(board - 2).sounds();
		if (board == 0) out.sort((a, b) -> cfg.sbKeys.get(a.key()) - cfg.sbKeys.get(b.key()));
		return out;
	}

	private int size(int i) {
		return i == 0 ? (int) cfg.sbKeys.keySet().stream().filter(k -> !k.equals(Soundboard.STOP)).count() : i == 1 ? cfg.sbFavs.size() : i == own() ? files.size() : Soundboard.BOARDS.get(i - 2).sounds().size();
	}

	private float max(int n) {
		return Math.max(0, (n + COLS - 1) / COLS * STEP - 5 - GH);
	}

	private int listH() {
		return ph - 52;
	}

	private float lmax() {
		return Math.max(0, (own() + 1) * 22 - 3 - listH());
	}

	@Override
	protected void onScroll(double v) {
		if (hit(px, py + 34, LW + 18, ph)) lscroll = Math.max(0, Math.min(lmax(), lscroll - (float) v * 33));
		else scroll = Math.max(0, Math.min(max(sounds().size()), scroll - (float) v * STEP));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Soundboard");
		int x = px + 14, y = py + 40;
		lanim = glide(lanim, Math.min(lscroll, lmax()));
		boolean lin = hit(x - 4, y, LW + 8, listH());
		c.enableScissor(x - 5, y - 2, x + LW + 5, y + listH() + 2);
		for (int i = 0; i <= own(); i++) {
			final int f = i;
			int ey = y + i * 22 - Math.round(lanim);
			if (ey + 19 < y || ey > y + listH()) continue;
			boolean on = board == i && query.isBlank();
			Ui.card(c, x, ey, LW, 19, 7, on ? 1f : lin ? hover(x, ey, LW, 19) : 0);
			Ui.glowDot(c, x + 11, ey + 9, 16, Ui.alpha(color(i), 0x90));
			Ui.dot(c, x + 11, ey + 9, 6, color(i));
			textFit(c, title(i), x + 21, ey + 6, LW - 44, on ? 0xFFFFFFFF : 0xFFC4C4D2);
			String n = String.valueOf(size(i));
			c.drawTextWithShadow(textRenderer, n, x + LW - 7 - textRenderer.getWidth(n), ey + 6, 0xFF8888A0);
			if (lin) addSelf(x, ey, LW, 19, () -> {
				board = f;
				scroll = anim = 0;
				if (field != null) field.setText("");
				files = Soundboard.files();
			});
		}
		c.disableScissor();
		scrollbar(c, x + LW + 5, y, listH(), lanim, lmax());

		int rx = x + LW + 16, rw = px + pw - 14 - rx;
		bigText(c, query.isBlank() ? title(board) : "Gefunden", rx + 2, y + 3);
		field.render(c, mx, my, delta);
		primary(c, px + pw - 272, y, 86, 17, "Twitch-Sounds", 0xFF7A4AE0, () -> client.setScreen(new TwitchSoundScreen(this)));
		List<Soundboard.Snd> l = sounds();
		int gy = y + 23, tw = (rw - 6 - (COLS - 1) * 5) / COLS;
		anim = glide(anim, Math.min(scroll, max(l.size())));
		boolean in = hit(rx - 3, gy - 2, rw, GH + 2);
		c.enableScissor(rx - 3, gy - 3, rx + rw - 3, gy + GH + 1);
		for (int i = 0; i < l.size(); i++) {
			int bx = rx + i % COLS * (tw + 5), by = gy + i / COLS * STEP - Math.round(anim);
			if (by + TH >= gy && by <= gy + GH) sound(c, l.get(i), bx, by, tw, in);
		}
		c.disableScissor();
		scrollbar(c, rx + rw - 1, gy, GH, anim, max(l.size()));
		if (l.isEmpty() || board == own() && query.isBlank() && l.size() <= 12) {
			int dy = gy + (l.size() + COLS - 1) / COLS * STEP + 8, cx = rx + rw / 2;
			String a = !query.isBlank() ? "Kein Sound gefunden" : board == 0 ? "Noch keine Tasten vergeben" : board == 1 ? "Noch keine Favoriten" : "Sounds einfach ins Fenster ziehen";
			String b = !query.isBlank() ? "" : board == 0 ? "Klick bei einem Sound auf das Tastenfeld und drück eine Taste" : board == 1 ? "Der Stern unten merkt sich den gewählten Sound" : status.isEmpty() ? "MP3, WAV oder OGG, bis zu 3 Minuten" : status;
			if (board == own() && query.isBlank()) Ui.softOutline(c, rx, dy, rw - 8, 48, Ui.alpha(cfg.accent(), 0x90));
			centeredFit(c, a, cx, dy + 13, rw - 20, 0xFFFFFFFF);
			centeredFit(c, b, cx, dy + 27, rw - 20, status.isEmpty() ? 0xFF9C9CB0 : 0xFF9CFFB0);
		}
		bottom(c, rx, gy + GH + 6, rw);
	}

	private void bigText(DrawContext c, String t, int x, int y) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(1.25f, 1.25f);
		text(c, t, 0, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
	}

	private void sound(DrawContext c, Soundboard.Snd s, int x, int y, int w, boolean in) {
		String key = s.key();
		boolean on = key.equals(sel), lis = key.equals(listen);
		Integer hot = cfg.sbKeys.get(key);
		String badge = lis ? "Taste …" : hot == null ? "+" : Soundboard.label(hot);
		int bw = Math.min(w - 40, textRenderer.getWidth(tx(badge)) + 10), bx = x + w - bw - 5, by = y + 4;
		if (on) Ui.shadow(c, x, y, w, TH, 6, Ui.alpha(cfg.accent(), 0x90));
		Ui.card(c, x, y, w, TH, 8, on ? 1f : in ? hover(x, y, w, TH) : 0);
		if (cfg.sbFavs.contains(key)) text(c, "★", x + 6, y + 6, 0xFFFFD84A);
		int nx = x + (cfg.sbFavs.contains(key) ? 16 : 7);
		textFit(c, s.name(), nx, y + 6, bx - nx - 4, on ? 0xFFFFFFFF : 0xFFD6D6E2);

		// Klangkurve; beim Abspielen läuft sie hell durch
		String syn = Soundboard.synth(key);
		float[] wv = syn.isEmpty() ? null : Synth.wave(syn, 28);
		float len = (syn.isEmpty() ? 1.2f : Synth.seconds(syn)) / Soundboard.pitch(key), t = key.equals(Soundboard.last) ? (Util.getMeasuringTimeMs() - Soundboard.lastMs) / 1000f / len : 2;
		Quads q = new Quads(c, Ui.CIRCLE);
		float step = (w - 14) / 28f;
		for (int i = 0; i < 28; i++) {
			float v = wv != null ? wv[i] : syn.isEmpty() ? 0.18f + 0.5f * Math.abs((float) Math.sin(i * 1.9 + key.hashCode() % 9)) * (1 - i / 34f) : 0.06f;
			int col = t < 1 && i / 28f <= t ? 0xFFFFFFFF : Ui.alpha(Ui.lerp(cfg.accent(), 0xFFFFFFFF, on ? 0.35f : 0.1f), on ? 0xF0 : 0x98);
			float h = Math.max(1.4f, 16 * v);
			q.rect(x + 7 + i * step, y + 28 - h / 2, step - 1, h, .5f, .5f, .5f, .5f, col, col);
		}
		q.draw();
		// Tastenfeld
		float bk = in ? hover(bx, by, bw, 13) : 0;
		int face = lis ? cfg.accent() : hot == null ? Ui.lerp(0xFF30303E, 0xFF6A6A80, bk) : Ui.lerp(0xFFF2EADC, 0xFFFFFFFF, bk);
		Ui.rrad(c, bx, by, bw, 13, 4, Ui.lerp(face, 0xFF000000, 0.45f));
		Ui.rrad(c, bx, by, bw, 11, 4, face);
		centeredKey(c, badge, bx + bw / 2, by + 2, bw - 6, hot != null && !lis ? 0xFF2A2430 : 0xFFFFFFFF);
		if (!in) return;
		addQuiet(x, y, w, TH, () -> {
			sel = key;
			listen = "";
			Soundboard.play(key);
		});
		addSelf(bx - 2, by - 2, bw + 4, 16, () -> {
			sel = key;
			listen = lis ? "" : key;
		});
		addR(x, y, w, TH, () -> {
			cfg.sbKeys.remove(key);
			listen = "";
			Config.save();
		});
	}

	private void centeredKey(DrawContext c, String t, int cx, int y, int max, int col) {
		var s = tx(t);
		float k = Math.min(0.9f, max / (float) Math.max(1, textRenderer.getWidth(s)));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx - textRenderer.getWidth(s) * k / 2, y + 4 - 4 * k);
		c.getMatrices().scale(k, k);
		c.drawText(textRenderer, s, 0, 0, col, false);
		c.getMatrices().popMatrix();
	}

	private void bottom(DrawContext c, int x, int y, int w) {
		int h = py + ph - 10 - y, third = (w - 176) / 2;
		panel(c, x, y, w, h, null);
		Integer hot = cfg.sbKeys.get(sel);
		boolean lis = sel.equals(listen), fav = cfg.sbFavs.contains(sel);
		textFit(c, Soundboard.name(sel), x + 10, y + 9, 150, 0xFFFFFFFF);
		String clash = hot == null ? "" : Soundboard.clash(hot);
		String info = lis ? "Drück eine Taste (auch Strg, Umschalt, Alt dazu)" : !clash.isEmpty() ? Lang.t("Doppelt belegt:") + " " + clash : hot == null ? "Ohne Taste" : Lang.t("Taste:") + " " + Soundboard.label(hot);
		textFit(c, info, x + 10, y + 21, 150, !clash.isEmpty() && !lis ? 0xFFFFC04A : 0xFF9C9CB0);
		if (lis) primary(c, x + 10, y + 34, 74, 18, "Abbrechen", () -> listen = "");
		else btn(c, x + 10, y + 34, 74, 18, hot == null ? "Taste setzen" : "Taste ändern", () -> listen = sel);
		btn(c, x + 88, y + 34, 48, 18, hot == null ? "Spielen" : "Entfernen", () -> {
			if (hot == null) Soundboard.play(sel);
			else {
				cfg.sbKeys.remove(sel);
				Config.save();
			}
		});
		btn(c, x + 140, y + 34, 20, 18, fav ? "★" : "☆", () -> {
			if (!cfg.sbFavs.remove(sel)) cfg.sbFavs.add(sel);
			Config.save();
		});
		int sx = x + 172;
		slider(c, "sbv", sx, y + 9, third - 8, "Lautstärke", 0f, Soundboard.LOUD, cfg.sbVol.getOrDefault(sel, 1f), v -> cfg.sbVol.put(sel, Math.abs(v - 1) < 0.05f ? 1f : v), BaseScreen::pct);
		slider(c, "sbp", sx, y + 34, third - 8, "Tonhöhe", 0.5f, 2f, cfg.sbPitch.getOrDefault(sel, 1f), v -> cfg.sbPitch.put(sel, Math.abs(v - 1) < 0.03f ? 1f : v), BaseScreen::pct);
		int ox = sx + third + 2, ow = x + w - 10 - ox, half = (ow - 5) / 2;
		slider(c, "sba", ox, y + 9, ow, "Alle Sounds", 0f, Soundboard.LOUD, cfg.sbVolume, v -> cfg.sbVolume = Math.abs(v - 1) < 0.05f ? 1f : v, BaseScreen::pct);
		Integer stop = cfg.sbKeys.get(Soundboard.STOP);
		btn(c, ox, y + 34, half, 18, "Stopp", Soundboard::stop);
		btn(c, ox + half + 5, y + 34, half, 18, listen.equals(Soundboard.STOP) ? "Taste …" : stop == null ? "Stopp-Taste" : "Stopp: " + Soundboard.label(stop), () -> listen = listen.isEmpty() ? Soundboard.STOP : "");
		if (h > 76) {
			toggle(c, x + 10, y + 57, (w - 25) / 2, 17, "Neuer Sound stoppt den alten", cfg.sbSolo, () -> cfg.sbSolo = !cfg.sbSolo);
			toggle(c, x + 15 + (w - 25) / 2, y + 57, (w - 25) / 2, 17, "Tasten auch in Menüs", cfg.sbMenus, () -> cfg.sbMenus = !cfg.sbMenus);
		}
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (listen.isEmpty()) return super.keyPressed(in);
		if (in.key() == 256) {
			listen = "";
			return true;
		}
		int k = Soundboard.combo(in.key(), in.modifiers());
		if (k < 0) return true;
		Soundboard.bind(listen, k);
		listen = "";
		return true;
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (!listen.isEmpty() && click.button() > 1) {
			int k = Soundboard.combo(CreamyKeys.MOUSE + click.button(), click.modifiers());
			if (k >= 0) Soundboard.bind(listen, k);
			listen = "";
			return true;
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		int n = Soundboard.importFiles(paths);
		status = n > 0 ? n + " Datei(en) hinzugefügt" : "Nur .mp3, .wav und .ogg werden unterstützt";
		files = Soundboard.files();
		board = own();
		scroll = anim = 0;
	}
}
