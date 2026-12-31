package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.CreamyKeys;
import net.henrysmod.SoundMixer;
import net.henrysmod.Synth;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.IntPredicate;

/** Creamy Keys: oben die Tastatur (Tasten anklicken oder drücken), unten der Sound für die Auswahl oder für alle Tasten. */
public class CreamyKeysScreen extends BaseScreen {
	private static final int U = 26, TH = 38, LH = 98;
	private static final String[] LIGHTS = {"Aus", "Design", "Regenbogen", "Welle beim Tippen", "Atmen", "Nur gedrückte"}, WHERE = {"Überall", "In Menüs und Chat", "Nur im Spiel"},
		TABS = {"Tastaturen", "Sound Mixer", "Eigene Dateien", "Optionen"};
	private static int tab;
	private static boolean multi;
	private final Set<Integer> sel = new LinkedHashSet<>();
	private final String[] labels = new String[CreamyKeys.KEYS.size()];
	private List<String> files = SoundMixer.files();
	private String status = "";
	private float scroll, anim;

	public CreamyKeysScreen(Screen parent) {
		super("Creamy Keys", parent);
		pw = 634;
		ph = 398;
		tabPad = 16;
		for (int i = 0; i < labels.length; i++) labels[i] = CreamyKeys.label(CreamyKeys.KEYS.get(i));
	}

	/** Kleine Tastatur als Symbol fürs Hauptmenü (Mitte bei 0, 0). */
	static void icon(DrawContext c) {
		c.fill(-10, -6, 10, 7, 0xFF15151F);
		c.fill(-9, -7, 9, 8, 0xFF15151F);
		c.fill(-9, -6, 9, 6, 0xFF3A3A4E);
		c.fill(-9, 6, 9, 7, 0xFF24242F);
		int[] col = {0xFFFFE9C8, 0xFFFFC9DE, 0xFFC9DCFF};
		for (int r = 0; r < 2; r++) for (int i = 0; i < 5; i++) {
			int x = -8 + i * 3 + r, y = -5 + r * 4;
			c.fill(x, y, x + 2, y + 3, 0xFF9C8FA6);
			c.fill(x, y, x + 2, y + 2, col[(i + r) % 3]);
		}
		c.fill(-5, 3, 5, 6, 0xFF9C8FA6);
		c.fill(-5, 3, 5, 5, 0xFFFFE9C8);
	}

	@Override
	public void removed() {
		CreamyKeys.reset();
		super.removed();
	}

	/** Echte Taste drücken wählt sie aus; Esc schließt wie immer. */
	@Override
	public boolean keyPressed(KeyInput in) {
		if (in.key() == 256) return super.keyPressed(in);
		if (CreamyKeys.key(in.key()) != null) choose(in.key(), false);
		return true;
	}

	private void choose(int code, boolean toggle) {
		if (!multi) {
			boolean only = sel.size() == 1 && sel.contains(code);
			sel.clear();
			if (!only || !toggle) sel.add(code);
		} else if (!sel.remove(code) || !toggle) sel.add(code);
	}

	private void group(IntPredicate p) {
		Set<Integer> n = new LinkedHashSet<>();
		for (CreamyKeys.Key k : CreamyKeys.KEYS) if (p.test(k.code())) n.add(k.code());
		if (sel.containsAll(n)) sel.removeAll(n);
		else {
			if (!multi) sel.clear();
			sel.addAll(n);
		}
	}

	private Config.KeySet first() {
		return sel.isEmpty() ? null : CreamyKeys.own(sel.iterator().next());
	}

	/** Etwas an allen gewählten Tasten ändern; Tasten ohne Besonderheit werden wieder vergessen. */
	private void each(BiConsumer<Config.KeySet, Integer> f) {
		for (int code : sel) {
			String id = String.valueOf(code);
			Config.KeySet k = cfg.ckKeys.computeIfAbsent(id, z -> new Config.KeySet());
			f.accept(k, code);
			if (!k.mute && k.sound.isEmpty() && k.vol == 1f && k.pitch == 1f) cfg.ckKeys.remove(id);
		}
	}

	private String current() {
		return sel.isEmpty() ? cfg.ckSound : CreamyKeys.sound(sel.iterator().next());
	}

	private void setSound(String key) {
		if (sel.isEmpty()) cfg.ckSound = key;
		else each((k, code) -> k.sound = key.equals(cfg.ckSound) ? "" : key);
		Config.save();
		CreamyKeys.tap(sel.isEmpty() ? 71 : sel.iterator().next());
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		CreamyKeys.tick();
		header(c, "Creamy Keys");
		int x0 = px + 14, w = pw - 28, y = py + 40;
		// Schnell-Auswahl
		String[] gn = {"Ganze Tastatur", "WASD", "Buchstaben", "Zahlen", "F-Tasten", "Leertaste", "Numpad", "Maus"};
		int[] gw = {88, 46, 68, 48, 58, 60, 54, 44};
		int x = x0;
		for (int i = 0; i < gn.length; i++) {
			final int f = i;
			Runnable r = () -> pick(f);
			if (i == 0 && sel.isEmpty()) primary(c, x, y, gw[i], 17, gn[i], r);
			else btn(c, x, y, gw[i], 17, gn[i], r);
			x += gw[i] + 4;
		}
		toggle(c, x, y, x0 + w - x, 17, "Mehrere wählen", multi, () -> multi = !multi);
		board(c, x0, y + 22, w);

		int by = y + 22 + Math.round(CreamyKeys.ROWS * U) + 20, lw = 378, rx = x0 + lw + 12, rw = w - lw - 12;
		tabs(c, x0 + 2, by + 2, 17, TABS, tab, i -> {
			tab = i;
			scroll = 0;
			files = SoundMixer.files();
		});
		if (tab == 3) options(c, x0, by + 27, lw);
		else sounds(c, x0, by + 27, lw);
		side(c, rx, by, rw);
	}

	private void pick(int g) {
		switch (g) {
			case 1 -> group(k -> k == 87 || k == 65 || k == 83 || k == 68);
			case 2 -> group(k -> k >= 65 && k <= 90 || k == 91 || k == 59 || k == 39);
			case 3 -> group(k -> k >= 48 && k <= 57);
			case 4 -> group(k -> k >= 290 && k <= 301);
			case 5 -> group(k -> k == 32);
			case 6 -> group(k -> k >= 320 && k <= 335 || k == 282);
			case 7 -> {
				cfg.ckMouse = true;
				group(k -> k >= CreamyKeys.MOUSE);
			}
			default -> sel.clear();
		}
	}

	// ------------------------------------------------------------ Tastatur

	private int light(CreamyKeys.Key k, long now, float press) {
		float cx = k.x() + k.w() / 2, cy = k.y() + k.h() / 2;
		double t = now / 1000.0;
		int a = cfg.accent(), b = net.henrysmod.Themes.get(cfg.theme).accent2();
		float on;
		int col = Ui.lerp(a, b, cx / CreamyKeys.COLS);
		switch (cfg.ckLight) {
			case 1 -> on = 0.75f;
			case 2 -> {
				col = 0xFF000000 | java.awt.Color.HSBtoRGB((float) ((cx * 0.045 + cy * 0.03 - t * 0.25) % 1.0), 0.75f, 1f);
				on = 0.85f;
			}
			case 3 -> {
				on = 0.12f;
				for (CreamyKeys.Key o : CreamyKeys.KEYS) {
					float age = (now - CreamyKeys.pressedAt(o.code())) / 1000f;
					if (age > 1.1f || age < 0) continue;
					double d = Math.hypot(cx - o.x() - o.w() / 2, cy - o.y() - o.h() / 2), q = d - age * 15;
					float g = (float) Math.exp(-q * q * 0.7) * (1 - age / 1.1f);
					if (g > on) {
						on = g;
						col = 0xFF000000 | java.awt.Color.HSBtoRGB((float) (d * 0.05 + o.x() * 0.04), 0.7f, 1f);
					}
				}
			}
			case 4 -> on = 0.2f + 0.65f * (float) (0.5 + 0.5 * Math.sin(t * 2));
			default -> on = 0;
		}
		return Ui.alpha(col, Math.round(255 * Math.max(on, press)));
	}

	private void board(DrawContext c, int x0, int y0, int w) {
		int bh = Math.round(CreamyKeys.ROWS * U) + 14;
		long now = Util.getMeasuringTimeMs();
		// Gehäuse
		Ui.shadow(c, x0, y0 + 2, w, bh, 8, 0x80000000);
		if (Ui.glass()) Ui.pane(c, x0, y0, w, bh, 10, 0xFF15151F, cfg.accent(), 0x70);
		else {
			Ui.rgrad(c, x0 - 1, y0 - 1, w + 2, bh + 2, 11, Ui.lerp(0xFF50505E, cfg.accent(), 0.35f), 0xFF22222C);
			Ui.rgrad(c, x0, y0, w, bh, 10, 0xFF2B2B37, 0xFF17171F);
		}
		float ox = x0 + (w - CreamyKeys.COLS * U) / 2f, oy = y0 + 7;
		int n = CreamyKeys.KEYS.size();
		Quads glow = new Quads(c, Ui.GLOW), caps = new Quads(c, Ui.CIRCLE);
		int[] lights = new int[n];
		for (int i = 0; i < n; i++) {
			CreamyKeys.Key k = CreamyKeys.KEYS.get(i);
			float age = (now - CreamyKeys.pressedAt(k.code())) / 260f, press = CreamyKeys.down(k.code()) ? 1f : Math.max(0, 1 - age);
			lights[i] = light(k, now, press);
			float kx = ox + k.x() * U, ky = oy + k.y() * U, kw = k.w() * U, kh = k.h() * U;
			glow.rect(kx - 9, ky - 9, kw + 18, kh + 18, 0, 0, 1, 1, lights[i], lights[i]);
		}
		glow.draw();
		for (int i = 0; i < n; i++) {
			CreamyKeys.Key k = CreamyKeys.KEYS.get(i);
			Config.KeySet own = CreamyKeys.own(k.code());
			boolean s = sel.contains(k.code()), d = CreamyKeys.down(k.code()), mouse = k.code() >= CreamyKeys.MOUSE, mute = own != null && own.mute || mouse && !cfg.ckMouse;
			float kx = ox + k.x() * U + 1.2f, ky = oy + k.y() * U + 1.2f, kw = k.w() * U - 2.4f, kh = k.h() * U - 2.4f, dn = d ? 1.6f : 0;
			boolean hv = mx >= kx && mx < kx + kw && my >= ky && my < ky + kh;
			boolean accentKey = k.code() == 256 || k.code() == 257 || k.code() == 335;
			// cremefarbene Kappen, Sondertasten etwas dunkler, Esc und Enter in Designfarbe
			int top = accentKey ? Ui.lerp(cfg.accent(), 0xFFFFFFFF, 0.35f) : special(k.code()) ? 0xFFCDBFB4 : 0xFFF6ECDD;
			if (mute) top = Ui.lerp(top, 0xFF50505C, 0.72f);
			if (hv) top = Ui.lerp(top, 0xFFFFFFFF, 0.5f);
			if (d) top = Ui.lerp(top, lights[i] | 0xFF000000, 0.35f);
			// Licht unter der Taste, dann Sockel, Flanke, Oberseite
			int al = lights[i] >>> 24;
			if (al > 6) Ui.round(caps, kx - 1.6f, ky - 1.2f, kw + 3.2f, kh + 3.4f, 5.5f, Ui.alpha(lights[i], al * 7 / 10), Ui.alpha(lights[i], al));
			if (!mute) top = Ui.lerp(top, lights[i] | 0xFF000000, al / 255f * 0.16f);
			Ui.round(caps, kx, ky, kw, kh, 4, Ui.lerp(top, 0xFF000000, 0.36f), Ui.lerp(top, 0xFF000000, 0.62f));
			Ui.round(caps, kx + 0.6f, ky + dn * 0.5f, kw - 1.2f, kh - 1.6f, 4, Ui.lerp(top, 0xFF000000, 0.12f), Ui.lerp(top, 0xFF000000, 0.34f));
			Ui.round(caps, kx + 2.4f, ky + 0.8f + dn, kw - 4.8f, kh - 5.6f, 3.4f, Ui.lerp(top, 0xFFFFFFFF, 0.35f), top);
			if (s) {
				// gewählt: weißer Rand um die Kappe
				Ui.round(caps, kx - 1.6f, ky - 1.6f, kw + 3.2f, kh + 3.2f, 5.5f, 0xFFFFFFFF, 0xFFFFFFFF);
				Ui.round(caps, kx, ky, kw, kh, 4, Ui.lerp(top, 0xFF000000, 0.36f), Ui.lerp(top, 0xFF000000, 0.55f));
				Ui.round(caps, kx + 2.4f, ky + 0.8f + dn, kw - 4.8f, kh - 5.6f, 3.4f, 0xFFFFFFFF, Ui.lerp(top, cfg.accent(), 0.45f));
			}
			// farbiger Punkt: diese Taste hat einen eigenen Klang
			if (own != null && !own.mute) Ui.round(caps, kx + kw - 7.5f, ky + 2.6f + dn, 3.6f, 3.6f, 1.8f, tint(CreamyKeys.sound(k.code())), tint(CreamyKeys.sound(k.code())));
			final int code = k.code();
			addQuiet((int) (ox + k.x() * U), (int) (oy + k.y() * U), Math.round(k.w() * U), Math.round(k.h() * U), () -> {
				choose(code, true);
				CreamyKeys.tap(code);
			});
		}
		caps.draw();
		for (int i = 0; i < n; i++) {
			CreamyKeys.Key k = CreamyKeys.KEYS.get(i);
			Config.KeySet own = CreamyKeys.own(k.code());
			String l = own != null && own.mute ? "×" : labels[i];
			net.minecraft.text.Text t = styled(l, cfg.font);
			float kw = k.w() * U, max = l.length() == 1 ? 0.95f : 0.72f, z = Math.min(max, (kw - 8) / Math.max(1, textRenderer.getWidth(t)));
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(ox + k.x() * U + kw / 2f - textRenderer.getWidth(t) * z / 2f + 0.3f, oy + k.y() * U + k.h() * U / 2f - 1.6f - 4 * z + (CreamyKeys.down(k.code()) ? 1.6f : 0));
			c.getMatrices().scale(z, z);
			c.drawText(textRenderer, t, 0, 0, 0xFF3A3038, false);
			c.getMatrices().popMatrix();
		}
	}

	private static boolean special(int k) {
		return k >= 256 && k != 256 && !(k >= 320 && k <= 334) && k < CreamyKeys.MOUSE;
	}

	/** Eigene Farbe je Sound, damit man auf der Tastatur sieht, was gleich klingt. */
	private static int tint(String key) {
		for (int i = 0; i < CreamyKeys.BOARDS.length; i++) if (key.equals("k:" + CreamyKeys.BOARDS[i].id())) return 0xFF000000 | java.awt.Color.HSBtoRGB((float) (i * 0.6180339887 % 1), 0.8f, 0.95f);
		return 0xFF000000 | java.awt.Color.HSBtoRGB((float) (Math.floorMod(key.hashCode() * 31 + key.length() * 977, 1009) * 0.6180339887 % 1), 0.8f, 0.95f);
	}

	// ------------------------------------------------------------ Sounds

	private List<String> keys() {
		List<String> o = new ArrayList<>();
		if (tab == 0) for (CreamyKeys.Board b : CreamyKeys.boards()) o.add("k:" + b.id());
		else if (tab == 1) {
			// kurze Klicks und lustige Sounds zuerst, der Rest danach
			for (int cat : new int[]{4, 6, 3, 5, 2, 1, 0}) for (SoundMixer.Preset p : SoundMixer.PRESETS) if (p.cat() == cat) o.add("p:" + p.name());
		} else for (String f : files) o.add("f:" + f);
		return o;
	}

	private float maxScroll() {
		return tab == 3 ? 0 : Math.max(0, (keys().size() + 2) / 3 * (TH + 5) - 5 - LH);
	}

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) v * (TH + 5)));
	}

	private void sounds(DrawContext c, int x, int y, int w) {
		List<String> ks = keys();
		anim = glide(anim, Math.min(scroll, maxScroll()));
		int tw = (w - 18) / 3;
		String cur = current();
		boolean inside = hit(x, y, w, LH);
		c.enableScissor(x - 3, y - 3, x + w, y + LH + 1);
		for (int i = 0; i < ks.size(); i++) {
			int tx = x + i % 3 * (tw + 5), ty = y + i / 3 * (TH + 5) - Math.round(anim);
			if (ty + TH < y || ty > y + LH) continue;
			tile(c, ks.get(i), tx, ty, tw, ks.get(i).equals(cur), inside);
		}
		c.disableScissor();
		scrollbar(c, x + w - 5, y, LH, anim, maxScroll());
		if (tab == 2 && ks.size() <= 3) {
			int dy = ks.isEmpty() ? y : y + TH + 6;
			Ui.softOutline(c, x, dy, w - 8, 40, Ui.alpha(cfg.accent(), 0x90));
			centeredFit(c, "MP3- oder WAV-Dateien einfach ins Fenster ziehen", x + w / 2 - 4, dy + 9, w - 20, 0xFFFFFFFF);
			centeredFit(c, status.isEmpty() ? "Am besten kurze WAV-Dateien, die reagieren am schnellsten" : status, x + w / 2 - 4, dy + 23, w - 20, 0xFF9090A6);
		}
	}

	private void tile(DrawContext c, String key, int x, int y, int w, boolean on, boolean inside) {
		float hk = inside ? hover(x, y, w, TH) : 0;
		Ui.card(c, x, y, w, TH, 8, on ? 1f : hk);
		boolean kb = key.startsWith("k:");
		CreamyKeys.Board b = kb ? CreamyKeys.board(key.substring(2)) : null;
		String info = kb && net.henrysmod.KeyTakes.all().containsKey(b.id()) ? "♪ Deine Aufnahme" : kb ? b.info() : "";
		c.enableScissor(x, y, x + w, y + TH);
		Ui.dot(c, x + 10, y + 11, 5, tint(key));
		textFit(c, kb ? b.name() : SoundMixer.label(key), x + 17, y + 7, w - 23, on ? 0xFFFFFFFF : 0xFFD8D8E4);
		if (kb) textFit(c, info, x + 8, y + 23, w - 14, on ? 0xFFE8E8F4 : 0xFF9090A6);
		else {
			SoundMixer.Preset p = SoundMixer.find(key.length() > 2 ? key.substring(2) : "");
			float[] wv = key.startsWith("p:") && p != null && p.synth() != null ? Synth.wave(p.synth(), 24) : null;
			Quads q = new Quads(c, Ui.CIRCLE);
			float bw = (w - 16) / 24f;
			for (int i = 0; i < 24; i++) {
				float h = wv != null && i < wv.length ? Math.max(1.2f, 13 * wv[i]) : 1.5f + 5 * (float) Math.abs(Math.sin(i * 1.7 + key.length()));
				int col = Ui.alpha(Ui.lerp(cfg.accent(), 0xFFFFFFFF, on ? 0.6f : 0.1f), 0xD0);
				q.rect(x + 8 + i * bw, y + 27 - h / 2, bw - 1, h, .5f, .5f, .5f, .5f, col, col);
			}
			q.draw();
		}
		c.disableScissor();
		if (inside) addQuiet(x, y, w, TH, () -> setSound(key));
	}

	private void options(DrawContext c, int x, int y, int w) {
		int h = (w - 6) / 2;
		btn(c, x, y, h, 20, "Licht: " + LIGHTS[Math.floorMod(cfg.ckLight, LIGHTS.length)], () -> cfg.ckLight = (cfg.ckLight + 1) % LIGHTS.length);
		btn(c, x + h + 6, y, h, 20, "Wo: " + WHERE[Math.floorMod(cfg.ckWhere, WHERE.length)], () -> cfg.ckWhere = (cfg.ckWhere + 1) % WHERE.length);
		toggle(c, x, y + 25, h, 20, "Ton beim Loslassen", cfg.ckUp, () -> cfg.ckUp = !cfg.ckUp);
		toggle(c, x + h + 6, y + 25, h, 20, "Raumklang (links/rechts)", cfg.ckPan, () -> cfg.ckPan = !cfg.ckPan);
		toggle(c, x, y + 50, h, 20, "Auch Maustasten", cfg.ckMouse, () -> cfg.ckMouse = !cfg.ckMouse);
		slider(c, "ckvary", x + h + 8, y + 50, h - 4, "Jeder Anschlag etwas anders", 0f, 1f, cfg.ckVary, v -> cfg.ckVary = v, BaseScreen::pct);
		btn(c, x, y + 76, h, 20, "Tasten zurücksetzen (" + cfg.ckKeys.size() + ")", () -> {
			cfg.ckKeys.clear();
			Config.save();
		});
		btn(c, x + h + 6, y + 76, h, 20, "Aufnahmen entfernen (" + net.henrysmod.KeyTakes.all().size() + ")", net.henrysmod.KeyTakes::clear);
	}

	/** Rechts: was ist gewählt, dazu Lautstärke und Tonhöhe. */
	private void side(DrawContext c, int x, int y, int w) {
		boolean all = sel.isEmpty();
		StringBuilder sb = new StringBuilder();
		if (all) sb.append("Ganze Tastatur");
		else {
			sb.append(sel.size() == 1 ? "Taste " : sel.size() + " Tasten: ");
			int n = 0;
			for (int i = 0; i < labels.length; i++) if (sel.contains(CreamyKeys.KEYS.get(i).code()) && n++ < 6) sb.append(n > 1 ? " " : "").append(labels[i]);
			if (n > 6) sb.append(" …");
		}
		panel(c, x, y, w, 127, sb.toString());
		String cur = current();
		Ui.dot(c, x + 14, y + 29, 5, tint(cur));
		textFit(c, cur.startsWith("k:") ? CreamyKeys.board(cur.substring(2)).name() : SoundMixer.label(cur), x + 21, y + 25, w - 30, Ui.lerp(cfg.accent(), 0xFFFFFFFF, 0.35f));
		Config.KeySet k = first();
		slider(c, "ckvol", x + 12, y + (all ? 37 : 41), w - 24, "Lautstärke", 0f, all ? 1f : 2f, all ? cfg.ckVol : k == null ? 1f : k.vol, v -> {
			if (sel.isEmpty()) cfg.ckVol = v;
			else each((s, i) -> s.vol = v);
		}, BaseScreen::pct);
		slider(c, "ckpit", x + 12, y + (all ? 61 : 69), w - 24, "Tonhöhe", 0.5f, 1.6f, all ? cfg.ckPitch : k == null ? 1f : k.pitch, v -> {
			if (sel.isEmpty()) cfg.ckPitch = v;
			else each((s, i) -> s.pitch = v);
		}, BaseScreen::pct);
		int by = y + 101, h = (w - 28) / 2;
		if (all) {
			slider(c, "ckcream", x + 12, y + 85, w - 24, "Cremigkeit", 0f, 1f, cfg.ckCream, v -> cfg.ckCream = Math.round(v * 10) / 10f, BaseScreen::pct);
			centeredFit(c, status.isEmpty() ? "Tipp-Aufnahmen einfach reinziehen" : status, x + w / 2, y + 113, w - 16, 0xFF9090A6);
		}
		else {
			boolean mute = k != null && k.mute;
			btn(c, x + 11, by, h, 18, mute ? "Ton an" : "Stumm", () -> {
				each((s, i) -> s.mute = !mute);
				Config.save();
			});
			btn(c, x + 17 + h, by, h, 18, "Zurücksetzen", () -> {
				for (int i : sel) cfg.ckKeys.remove(String.valueOf(i));
				Config.save();
			});
		}
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		status = "Wird gelesen …";
		net.henrysmod.KeyTakes.add(paths, (n, m) -> {
			status = n > 0 ? n + (n == 1 ? " Aufnahme" : " Aufnahmen") + " hinzugefügt" : m > 0 ? m + " Datei(en) hinzugefügt" : "Nur .mp3, .wav und .ogg gehen";
			files = SoundMixer.files();
			tab = n > 0 ? 0 : 2;
			scroll = 0;
		});
	}
}
