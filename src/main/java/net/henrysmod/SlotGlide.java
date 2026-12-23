package net.henrysmod;

import net.henrysmod.gui.RoundedUi;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.Scaling;
import net.minecraft.client.texture.Sprite;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** Wechsel-Animation: der Auswahl-Rahmen der Hotbar gleitet weich zum nächsten Slot statt zu springen. */
public final class SlotGlide {
	/** time = Dauer im Verhältnis zum Regler. */
	public record Move(String name, String info, float time) {}

	public static final Move[] MOVES = {
		new Move("Butterweich", "Schnell los, ganz weich ankommen", 1f),
		new Move("Sanft", "Ruhig und gleichmäßig weich", 1f),
		new Move("Zügig", "Fast sofort da, aber ohne Ruck", 0.6f),
		new Move("Seidig", "Sehr langes, feines Ausgleiten", 1.7f),
		new Move("Fließend", "Weich los und weich ankommen", 1.25f),
		new Move("Gleichmäßig", "Immer dasselbe Tempo", 0.8f),
		new Move("Zeitlupe", "Langsam und ruhig", 2.4f),
		new Move("Feder", "Schwingt am Ziel leicht nach", 1.9f),
		new Move("Gummi", "Schwingt stark nach", 2.6f),
		new Move("Hüpfer", "Prallt am Ziel kurz ab", 1.9f),
		new Move("Überschwung", "Rutscht etwas zu weit und zurück", 1.4f),
		new Move("Anlauf", "Holt kurz Schwung", 1.6f),
		new Move("Magnet", "Wird zum Slot hingezogen", 1f),
		new Move("Schnipsen", "Blitzschnell, dann weich", 1.5f),
	};
	public static final String[] FORMS = {"Normal", "Gummiband", "Nachzieher", "Bogen", "Klein werden", "Groß werden", "Durchsichtig", "Umklappen"};

	/** Strecke 0..1 zur Zeit p 0..1. */
	public static float ease(int move, float p) {
		if (p <= 0) return 0;
		if (p >= 1) return 1;
		double q = 1 - p, v = switch (move) {
			case 1 -> 0.5 - 0.5 * Math.cos(p * Math.PI);
			case 2 -> 1 - q * q * q;
			case 3 -> 1 - Math.pow(q, 5);
			case 4 -> p < 0.5 ? 4 * p * p * p : 1 - 4 * q * q * q;
			case 5 -> p;
			case 6 -> p * p * p * (p * (p * 6 - 15) + 10);
			case 7 -> 1 - Math.exp(-p * 7) * Math.cos(p * 13) * (1 - p * p * p);
			case 8 -> 1 - Math.exp(-p * 5) * Math.cos(p * 23) * (1 - p * p * p);
			case 9 -> p < 0.55 ? Math.pow(p / 0.55, 2) : p < 0.83 ? 1 - 0.16 * (1 - Math.pow((p - 0.69) / 0.14, 2)) : 1 - 0.04 * (1 - Math.pow((p - 0.915) / 0.085, 2));
			case 10 -> 1 - q * q * (2.7 * q - 1.7);
			case 11 -> {
				double k = 1.9 * 1.525;
				yield p < 0.5 ? Math.pow(2 * p, 2) * ((k + 1) * 2 * p - k) / 2 : (Math.pow(2 * p - 2, 2) * ((k * 0.35 + 1) * (p * 2 - 2) + k * 0.35) + 2) / 2;
			}
			case 12 -> p < 0.7 ? 0.35 * Math.pow(p / 0.7, 2.4) : 0.35 + 0.65 * (1 - Math.pow(1 - (p - 0.7) / 0.3, 2.6));
			case 13 -> 1 - Math.pow(2, -11 * p) * (1 - p);
			default -> 1 - q * q * q * q;
		};
		return (float) v;
	}

	/** Zustand eines Rahmens; das Menü hat für seine Vorschau eigene. */
	public static final class State {
		float from, to, base;
		long start, seen;
		boolean ready;
		float dur = 1;

		/** Ziel in Pixeln neben dem ersten Slot; Slots sind 20 breit. */
		public void aim(float target, int move, float time, boolean wrap) {
			long now = Util.getMeasuringTimeMs();
			if (!ready || now - seen > 400) {
				from = to = target;
				base = 0;
				start = 0;
				ready = true;
			}
			seen = now;
			float real = to - base;
			if (target != real) {
				float cur = at(now, move);
				// von Slot 9 auf 1 (und zurück) geht es über den Rand hinaus weiter
				if (wrap && Math.abs(target - real) >= 159) base += target < real ? 180 : -180;
				from = cur;
				to = target + base;
				start = now;
				dur = Math.max(1, time * 1000 * MOVES[move].time() * Math.min(1.7f, 0.85f + 0.15f * Math.abs(to - from) / 20));
			}
			if (base != 0 && now - start > dur) {
				from -= base;
				to -= base;
				base = 0;
			}
		}

		float progress(long ms) {
			return start == 0 ? 1 : Math.max(0, Math.min(1, (ms - start) / dur));
		}

		float at(long ms, int move) {
			return from + (to - from) * ease(move, progress(ms));
		}
	}

	private static final State HUD = new State();
	private static boolean busy;

	private SlotGlide() {
	}

	/** Zeichnet den Rahmen selbst; false = normal zeichnen lassen. */
	public static boolean hud(DrawContext c, Identifier id, Sprite sp, int x, int y, int w, int h, int color) {
		if (busy || !id.getPath().equals("hud/hotbar_selection") || !Config.on("swap")) return false;
		Config cfg = Config.get();
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!cfg.swHotbar || mc.player == null || w > 40) return false;
		int slot = mc.player.getInventory().getSelectedSlot();
		int move = Math.floorMod(cfg.swMove, MOVES.length);
		HUD.aim(slot * 20, move, cfg.swTime, cfg.swWrap);
		return draw(c, id, sp, HUD, move, Math.floorMod(cfg.swForm, FORMS.length), x - slot * 20, y, w, h, color);
	}

	/** x = Platz des Rahmens auf dem ersten Slot. */
	public static boolean draw(DrawContext c, Identifier id, Sprite sp, State st, int move, int form, int x, int y, int w, int h, int color) {
		long now = Util.getMeasuringTimeMs();
		float p = st.progress(now);
		if (p >= 1 && st.base == 0) return raw(c, id, x, y, w, h, color, st.to);
		boolean edge = st.base != 0;
		if (edge) c.enableScissor(x, y - 12, x + 160 + w, y + h + 4);
		for (int k = 0; k < (edge ? 2 : 1); k++) frame(c, id, sp, st, move, form, x, y, w, h, color, now, p, k == 0 ? 0 : -st.base);
		if (edge) c.disableScissor();
		return true;
	}

	private static boolean raw(DrawContext c, Identifier id, int x, int y, int w, int h, int color, float off) {
		busy = true;
		try {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(off, 0);
			c.drawGuiTexture(RenderPipelines.GUI_TEXTURED, id, x, y, w, h, color);
			c.getMatrices().popMatrix();
		} finally {
			busy = false;
		}
		return true;
	}

	private static int fade(int color, float a) {
		return Math.round((color >>> 24) * Math.max(0, Math.min(1, a))) << 24 | color & 0xFFFFFF;
	}

	private static void frame(DrawContext c, Identifier id, Sprite sp, State st, int move, int form, int x, int y, int w, int h, int color, long now, float p, float shift) {
		float off = st.at(now, move) + shift, mid = (float) Math.sin(Math.PI * p);
		if (form == 1) {
			// vordere Kante eilt voraus, hintere zieht nach
			float back = st.at(now - Math.round(st.dur * 0.24f), move) + shift, a = Math.min(off, back), len = w + Math.abs(off - back);
			int wide = (int) Math.ceil(len);
			if (wide > w) {
				c.getMatrices().pushMatrix();
				c.getMatrices().translate(x + a, y);
				c.getMatrices().scale(len / wide, 1);
				boolean ok = RoundedUi.sprite(c, id, sp, new Scaling.NineSlice(w, h, new Scaling.NineSlice.Border(8, 0, 8, 0), true), 0, 0, wide, h, color, Math.max(0.02f, RoundedUi.radius(id)));
				c.getMatrices().popMatrix();
				if (ok) return;
			}
		}
		if (form == 2) for (int i = 4; i > 0; i--) {
			float old = st.at(now - Math.round(st.dur * 0.075f * i), move) + shift;
			if (Math.abs(old - off) > 0.6f) raw(c, id, x, y, w, h, fade(color, 0.42f - i * 0.08f), old);
		}
		float sx = 1, sy = 1, dy = 0, al = 1;
		switch (form) {
			case 3 -> dy = -9 * mid;
			case 4 -> sx = sy = 1 - 0.45f * mid;
			case 5 -> sx = sy = 1 + 0.22f * mid;
			case 6 -> al = 1 - 0.8f * mid;
			case 7 -> sx = Math.max(0.05f, Math.abs((float) Math.cos(Math.PI * p)));
			default -> {
			}
		}
		if (dy == 0 && sx == 1 && sy == 1) {
			raw(c, id, x, y, w, h, fade(color, al), off);
			return;
		}
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + off + w / 2f, y + h / 2f + dy);
		c.getMatrices().scale(sx, sy);
		c.getMatrices().translate(-(x + w / 2f), -(y + h / 2f));
		raw(c, id, x, y, w, h, fade(color, al), 0);
		c.getMatrices().popMatrix();
	}

	public static boolean chat() {
		return Config.on("swap") && Config.get().swChat;
	}

	public static boolean lists() {
		return Config.on("swap") && Config.get().swLists;
	}
}
