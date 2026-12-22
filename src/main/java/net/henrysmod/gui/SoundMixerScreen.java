package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.SoundMixer;
import net.henrysmod.Synth;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Sound Mixer: links das Ereignis wählen, rechts den Sound; jede Kachel zeigt die echte Klangkurve. */
public class SoundMixerScreen extends BaseScreen {
	private static final Item[] ICONS = {Items.MACE, Items.DIAMOND_SWORD, Items.TOTEM_OF_UNDYING, Items.WITHER_SKELETON_SKULL, Items.STONE_BUTTON, Items.COMPARATOR, Items.END_CRYSTAL, Items.OBSIDIAN};
	private static final int LW = 208, TH = 46, STEP = 52, BARS = 26;
	private static int event = 1, cat;
	private String status = "", playing = "";
	private long playedAt;
	private float scroll, anim;

	public SoundMixerScreen(Screen parent) {
		super("Sound Mixer", parent);
		pw = 14 + LW + 12 + 396 + 14;
		ph = 368;
	}

	private String ev() {
		return SoundMixer.EVENTS[event];
	}

	private void play(String key) {
		if (key.isEmpty() && ev().equals("click")) key = "p:Original Klick";
		playing = key;
		playedAt = Util.getMeasuringTimeMs();
		if (key.isEmpty() && ev().equals("mcclick")) {
			SoundMixer.playVanilla("ui.button.click", SoundMixer.pitch(ev()), 0.25f * SoundMixer.volume(ev()));
			return;
		}
		SoundMixer.playKey(key, SoundMixer.volume(ev()), SoundMixer.pitch(ev()));
	}

	private void choose(String key) {
		if (key.isEmpty()) cfg.sounds.remove(ev());
		else cfg.sounds.put(ev(), key);
		// ein Totem-Sound soll auch zu hören sein
		if (ev().equals("totem") && !key.isEmpty()) cfg.totemSilent = false;
		Config.save();
		play(key);
	}

	private List<String> keys() {
		List<String> o = new ArrayList<>();
		if (cat < SoundMixer.CATS.length) {
			for (SoundMixer.Preset p : SoundMixer.PRESETS) if (p.cat() == cat) o.add("p:" + p.name());
		} else for (String f : files) o.add("f:" + f);
		return o;
	}

	private List<String> files = SoundMixer.files();

	private float maxScroll() {
		return Math.max(0, (keys().size() + 2) / 3 * STEP - 6 - 196);
	}

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) v * STEP));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Sound Mixer");
		int x = px + 14, y = py + 44;
		for (int i = 0; i < SoundMixer.EVENTS.length; i++) {
			final int f = i;
			int ey = y + i * 39;
			String sel = SoundMixer.selection(SoundMixer.EVENTS[i]);
			boolean on = i == event;
			if (on) Ui.shadow(c, x, ey, LW, 35, 6, Ui.alpha(cfg.accent(), 0x90));
			Ui.card(c, x, ey, LW, 35, 10, on ? 1f : hover(x, ey, LW, 35));
			Ui.glowDot(c, x + 21, ey + 17, 50, Ui.alpha(cfg.accent(), on ? 0x80 : 0x38));
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x + 9.4f, ey + 5.6f);
			c.getMatrices().scale(1.45f, 1.45f);
			c.drawItem(new ItemStack(ICONS[i]), 0, 0);
			c.getMatrices().popMatrix();
			textFit(c, SoundMixer.EVENT_NAMES[i], x + 42, ey + 7, LW - 50, 0xFFFFFFFF);
			textFit(c, SoundMixer.label(sel), x + 42, ey + 20, LW - 50, sel.isEmpty() ? 0xFF8080A0 : Ui.lerp(cfg.accent(), 0xFFFFFFFF, 0.3f));
			addSelf(x, ey, LW, 35, () -> event = f);
		}
		int rx = x + LW + 12, rw = pw - LW - 40;
		String cur = SoundMixer.selection(ev());
		String[] names = java.util.Arrays.copyOf(SoundMixer.CATS, SoundMixer.CATS.length + 1);
		names[names.length - 1] = "Eigene";
		tabs(c, rx + 2, y + 2, 18, names, cat, i -> {
			cat = i;
			scroll = 0;
			files = SoundMixer.files();
		});
		int bw = 76;
		if (cur.isEmpty()) primary(c, rx + rw - bw, y + 1, bw, 20, "Standard", () -> play(""));
		else btn(c, rx + rw - bw, y + 1, bw, 20, "Standard", () -> choose(""));

		// Sounds als Kacheln
		int ty = y + 30, th = 198, tw = (rw - 12) / 3;
		anim = glide(anim, Math.min(scroll, maxScroll()));
		List<String> ks = keys();
		boolean inside = hit(rx, ty, rw, th);
		c.enableScissor(rx - 3, ty - 3, rx + rw + 3, ty + th + 1);
		for (int i = 0; i < ks.size(); i++) {
			int bx = rx + i % 3 * (tw + 6), by = ty + i / 3 * STEP - Math.round(anim);
			if (by + TH < ty || by > ty + th) continue;
			sound(c, ks.get(i), bx, by, tw, cur.equals(ks.get(i)), inside);
		}
		c.disableScissor();
		scrollbar(c, rx + rw + 4, ty, th, anim, maxScroll());
		if (cat == SoundMixer.CATS.length && ks.size() <= 9) {
			int dy = ty + (ks.size() + 2) / 3 * STEP;
			Ui.softOutline(c, rx, dy, rw, 42, Ui.alpha(cfg.accent(), 0x90));
			centeredFit(c, "MP3- oder WAV-Dateien einfach ins Fenster ziehen", rx + rw / 2, dy + 10, rw - 12, 0xFFFFFFFF);
			centeredFit(c, status.isEmpty() ? "Sie landen in config/henrysmod/sounds" : status, rx + rw / 2, dy + 24, rw - 12, status.isEmpty() ? 0xFF8888A0 : 0xFF9CFFB0);
		}

		// Regler für das gewählte Ereignis
		int sy = ty + th + 8, half = (rw - 42) / 2;
		panel(c, rx, sy, rw, 72, SoundMixer.EVENT_NAMES[event] + ": " + SoundMixer.label(cur));
		String e = ev();
		slider(c, "vol", rx + 14, sy + 27, half, "Lautstärke", 0f, 1f, SoundMixer.volume(e), v -> cfg.soundVol.put(e, v), Screens::pctF);
		slider(c, "pit", rx + 28 + half, sy + 27, half, "Tonhöhe", 0.5f, 2f, SoundMixer.pitch(e), v -> cfg.soundPitch.put(e, v), Screens::pctF);
		textFit(c, cur.startsWith("f:") ? "Eigene Dateien: Tonhöhe geht nicht, Lautstärke nur bei WAV" : cur.isEmpty() && e.equals("mcclick") ? "Der Klick auf Knöpfe und Optionen in Minecraft: Regler gelten auch hier" : cur.isEmpty() ? "Standard ist der normale Minecraft-Sound ohne Regler" : "Klick auf eine Kachel spielt den Sound und wählt ihn aus", rx + 14, sy + 57, rw - 28, 0xFF8080A0);
	}

	private void sound(DrawContext c, String key, int x, int y, int w, boolean sel, boolean inside) {
		float hk = inside ? hover(x, y, w, TH) : 0;
		if (sel) Ui.shadow(c, x, y, w, TH, 5, Ui.alpha(cfg.accent(), 0x90));
		Ui.card(c, x, y, w, TH, 9, sel ? 1f : hk);
		textFit(c, SoundMixer.label(key), x + 9, y + 7, w - 18, sel ? 0xFFFFFFFF : 0xFFD0D0DC);
		SoundMixer.Preset p = key.startsWith("p:") ? SoundMixer.find(key.substring(2)) : null;
		float len = p != null && p.synth() != null ? Synth.seconds(p.synth()) : 0.8f, t = key.equals(playing) ? (Util.getMeasuringTimeMs() - playedAt) / 1000f / len : 2f;
		float[] wv = p != null && p.synth() != null ? Synth.wave(p.synth(), BARS) : null;
		Quads q = new Quads(c, Ui.CIRCLE);
		float bw = (w - 18) / (float) BARS;
		for (int i = 0; i < BARS; i++) {
			// eigene Dateien und der Original-Klick haben keine berechnete Kurve: gleichmäßiges Muster
			float v = wv != null ? wv[i] : p != null && p.synth() != null ? 0.06f : (float) (0.2 + 0.45 * Math.abs(Math.sin(i * 1.7 + key.length()))) * (1 - i / 34f);
			boolean played = t < 1 && i / (float) BARS <= t;
			int col = played ? 0xFFFFFFFF : Ui.alpha(Ui.lerp(cfg.accent(), 0xFFFFFFFF, sel ? 0.35f : 0.1f), sel ? 0xF0 : 0xA0);
			float h = Math.max(1.5f, 19 * v);
			q.rect(x + 9 + i * bw, y + 30 - h / 2, bw - 1.1f, h, .5f, .5f, .5f, .5f, col, col);
		}
		q.draw();
		if (inside) addSelf(x, y, w, TH, () -> choose(key));
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		int n = SoundMixer.importFiles(paths);
		status = n > 0 ? n + " Datei(en) hinzugefügt" : "Nur .mp3 und .wav werden unterstützt";
		files = SoundMixer.files();
		cat = SoundMixer.CATS.length;
	}
}
