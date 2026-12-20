package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Eigene Effekt-Engine: unabhängig von den Vanilla-Partikeln, auch sichtbar wenn Partikel aus sind. */
public final class Fx {
	public enum Shape { BURST, RING, COLUMN, SPIRAL, SHOCK }

	public interface Effect {
		void play(Ctx c);
	}

	public record Def(String name, Effect fn, Shape shape, int c1, int c2) {}

	/** kind: 0 = Kugel mit Glow, 1 = Funke, 2 = Herz, 3 = Schneeflocke, 4 = Musiknote, 5 = Glitzerstern, 6 = Blase, 7 = Blatt */
	public record Style(int color, float size, int life, float gravity, int kind) {}

	private static Style st(int c, float size, int life, float grav, int kind) {
		return new Style(c, size, life, grav, kind);
	}

	static final Style FIRE = st(0xFFFF9A2A, 0.22f, 24, -0.003f, 0), SMOKE = st(0xAA666666, 0.32f, 30, -0.001f, 0),
		HEARTS = st(0xFFFF4D7A, 0.30f, 34, -0.003f, 2), SOUL = st(0xFF8FB8FF, 0.20f, 36, -0.002f, 0),
		SFIRE = st(0xFF3FD8FF, 0.20f, 26, -0.002f, 0), FW1 = st(0xFFFF4D6D, 0.18f, 30, 0.006f, 1),
		FW2 = st(0xFFFFD166, 0.18f, 30, 0.006f, 1), PUFF = st(0xCCDDDDDD, 0.34f, 14, 0f, 0),
		SNOW = st(0xFFEAF6FF, 0.16f, 40, 0.003f, 1), CLOUD = st(0x99FFFFFF, 0.40f, 18, 0f, 0),
		BOOM = st(0xFFFFB347, 0.90f, 10, 0f, 0), TOT1 = st(0xFF7BE35A, 0.16f, 34, 0.012f, 1),
		TOT2 = st(0xFFFFD84A, 0.16f, 34, 0.012f, 1), WITCH = st(0xFFB45CFF, 0.17f, 28, 0f, 0),
		ROD = st(0xFFFFFFFF, 0.15f, 36, 0f, 1), ANG = st(0xFFFF3030, 0.30f, 20, -0.002f, 0),
		ENCH = st(0xFFB9A5FF, 0.13f, 30, -0.002f, 1), SWEEP = st(0xFFFFFFFF, 0.90f, 8, 0f, 0),
		SPARK = st(0xFF9FD8FF, 0.13f, 14, 0.004f, 1), CRIT = st(0xFFFFE066, 0.13f, 16, 0.010f, 1),
		BOLT = st(0xFFFFFFFF, 0.20f, 8, 0f, 0), BOLT2 = st(0xFF9FC8FF, 0.34f, 8, 0f, 0);

	static final Style FLAKE = st(0xFFF2FAFF, 0.20f, 70, 0.0006f, 3), FLAKE2 = st(0xFFBFE4FF, 0.14f, 50, 0.0004f, 3),
		NOTE_C = st(0xFF5CE1FF, 0.22f, 40, -0.0015f, 4), NOTE_P = st(0xFFFF7AC8, 0.22f, 40, -0.0015f, 4), NOTE_Y = st(0xFFFFE066, 0.22f, 40, -0.0015f, 4),
		GLIT = st(0xFFFFD84A, 0.16f, 22, 0f, 5), GLIT_W = st(0xFFFFFFFF, 0.12f, 18, 0f, 5),
		GAL1 = st(0xFFB06CFF, 0.15f, 34, 0f, 5), GAL2 = st(0xFF4FA8FF, 0.13f, 34, 0f, 5),
		BUBBLE = st(0xCCAEEBFF, 0.22f, 44, -0.0012f, 6), TBUB = st(0xCC8CFF4A, 0.20f, 36, -0.0015f, 6),
		SAKURA = st(0xFFFFA8C8, 0.17f, 70, 0.0005f, 7), SAKURA2 = st(0xFFFFD0E0, 0.15f, 70, 0.0005f, 7),
		LEAF1 = st(0xFFFF8A1A, 0.18f, 70, 0.0006f, 7), LEAF2 = st(0xFFE0401A, 0.18f, 70, 0.0006f, 7), LEAF3 = st(0xFFFFC21A, 0.18f, 70, 0.0006f, 7),
		TOXIC = st(0x998CFF4A, 0.36f, 34, -0.0012f, 0), EMBER = st(0xFFFF6A1A, 0.09f, 26, -0.004f, 1),
		ENDER = st(0xFFD07AFF, 0.12f, 30, 0f, 0), ELEC = st(0xFFCFEFFF, 0.12f, 6, 0f, 1),
		FLY = st(0xFFD8FF6A, 0.11f, 80, 0f, 0), VOID = st(0xCC6A3ACF, 0.22f, 40, 0f, 0), VOID2 = st(0xFF1A1030, 0.18f, 40, 0f, 0),
		MIST = st(0x66E6F4FF, 0.40f, 30, -0.0005f, 0),
		RAVEN = st(0xFF3A3C42, 0.20f, 50, -0.0008f, 0), FROST = st(0x99DFF6FF, 0.30f, 36, -0.0006f, 0),
		GOLD = st(0xFFFFD24A, 0.09f, 40, 0.0008f, 5), SMOKE2 = st(0x889A9AA4, 0.34f, 40, -0.0015f, 0),
		DROP = st(0xDD6AD8FF, 0.10f, 26, 0.012f, 1), LAVA = st(0xFFFF6A1A, 0.12f, 30, 0.010f, 1),
		WISP = st(0xFF8AF0FF, 0.16f, 60, -0.0004f, 0), STAR2 = st(0xFFE0D0FF, 0.10f, 40, 0f, 5),
		DFLAME = st(0xFF6A3ACF, 0.22f, 26, -0.004f, 0), DFLAME2 = st(0xFF1A0A2A, 0.26f, 30, -0.003f, 0);

	private static Style tint(int argb) {
		return st(argb, 0.13f, 24, 0f, 0);
	}

	public static final Def[] DEFS = {
		new Def("Strahlenstern", Fx::rays, Shape.BURST, 0xFF8FD0FF, 0xFFFFFFFF),
		new Def("Flammen-Tornado", Fx::tornado, Shape.SPIRAL, 0xFFFF8A1F, 0xFFFFD23F),
		new Def("Herz-Hologramm", Fx::heart, Shape.COLUMN, 0xFFFF5A8A, 0xFFFF9EBB),
		new Def("Seelen-Aufstieg", Fx::souls, Shape.COLUMN, 0xFF7FA8FF, 0xFF3FD8FF),
		new Def("Feuerwerk", Fx::firework, Shape.BURST, 0xFFFF4D6D, 0xFFFFD166),
		new Def("Eis-Nova", Fx::iceNova, Shape.SHOCK, 0xFFE8F6FF, 0xFFA9D6FF),
		new Def("Meteor-Regen", Fx::meteors, Shape.BURST, 0xFFFF7A1A, 0xFF999999),
		new Def("Totem-Fontäne", Fx::fountain, Shape.COLUMN, 0xFF7BE35A, 0xFFE9D85A),
		new Def("Hexen-Vortex", Fx::vortex, Shape.SPIRAL, 0xFFB45CFF, 0xFFE0A8FF),
		new Def("Kristall-Stern", Fx::star, Shape.BURST, 0xFFFFFFFF, 0xFFD9C8FF),
		new Def("Zorn-Puls", Fx::anger, Shape.RING, 0xFFFF4040, 0xFF999999),
		new Def("Nova-Explosion", Fx::nova, Shape.SHOCK, 0xFFFFB347, 0xFFFF5A1F),
		new Def("Galaxie-Wirbel", Fx::galaxy, Shape.SPIRAL, 0xFFB06CFF, 0xFF4FA8FF),
		new Def("Kreuz-Slash", Fx::slash, Shape.BURST, 0xFFFFE066, 0xFFFFFFFF),
		new Def("Shockwave", Fx::shockEffect, Shape.SHOCK, 0xFFA855F7, 0xFFE8E8E8),
		new Def("Blitzschlag", Fx::boltEffect, Shape.COLUMN, 0xFFFFFFFF, 0xFF9FC8FF),
	};

	private static final Random R = new Random();

	public static String nameOf(int idx) {
		return idx <= 0 || idx > DEFS.length ? "Aus" : DEFS[idx - 1].name();
	}

	// ---------------- Zeitplan ----------------
	private static long tickNow;
	private static long lastTickMs;
	private static final List<Object[]> TASKS = new ArrayList<>();

	static void schedule(int ticks, Runnable r) {
		TASKS.add(new Object[]{tickNow + Math.max(1, ticks), r});
	}

	// ---------------- Partikel ----------------
	static final class P {
		double x, y, z, vx, vy, vz;
		Style s;
		int age, life;
	}

	private static final List<P> PARTS = new ArrayList<>();

	/** Saubere Schallwelle am Boden: wird als glatte Linie gezeichnet, nicht als Partikel. */
	static final class Ring {
		double x, y, z, maxR;
		int age, life, color;
		float thick;
	}

	private static final List<Ring> RINGS = new ArrayList<>();

	/** Einmal pro Client-Tick aufrufen. */
	public static void tick() {
		tickNow++;
		lastTickMs = Util.getMeasuringTimeMs();
		if (!TASKS.isEmpty()) {
			List<Runnable> due = new ArrayList<>();
			Iterator<Object[]> it = TASKS.iterator();
			while (it.hasNext()) {
				Object[] o = it.next();
				if ((long) o[0] <= tickNow) {
					due.add((Runnable) o[1]);
					it.remove();
				}
			}
			for (Runnable r : due) r.run();
		}
		RINGS.removeIf(r -> ++r.age >= r.life);
		Iterator<P> it = PARTS.iterator();
		while (it.hasNext()) {
			P p = it.next();
			p.x += p.vx;
			p.y += p.vy;
			p.z += p.vz;
			p.vy -= p.s.gravity();
			p.vx *= 0.96;
			p.vz *= 0.96;
			if (++p.age >= p.life) it.remove();
		}
	}

	private static double[] CAM = new double[12];

	/** Projiziert einen Weltpunkt auf den Bildschirm: {x, y, tiefe} oder null, wenn hinter der Kamera. */
	private static double[] project(double x, double y, double z, int w, int h) {
		double dx = x - CAM[0], dy = y - CAM[1], dz = z - CAM[2];
		double zc = dx * CAM[3] + dy * CAM[4] + dz * CAM[5];
		if (zc < 0.3) return null;
		double xc = dx * CAM[6] + dz * CAM[7];
		double yc = dx * CAM[8] + dy * CAM[9] + dz * CAM[10];
		double tanV = CAM[11], tanH = tanV * w / (double) h;
		return new double[]{w / 2.0 + xc / (zc * tanH) * w / 2.0, h / 2.0 - yc / (zc * tanV) * h / 2.0, zc};
	}

	/** Höchstzahl an Zeichenaufrufen pro Bild, damit die FPS stabil bleiben. */
	private static final int BUDGET = 2200;
	private static int budget;

	private static void f(DrawContext c, int x0, int y0, int x1, int y1, int col) {
		if (budget-- <= 0) return;
		c.fill(x0, y0, x1, y1, col);
	}

	/** Weiche, runde Kugel: Glow-Textur + glatter Kreis + heller Kern (3 Zeichenaufrufe). */
	private static void disc(DrawContext c, int x, int y, int r, int col, int glow) {
		if (budget <= 0) return;
		budget -= 3;
		if (glow != 0) net.henrysmod.gui.Ui.glowDot(c, x, y, r * 5, glow);
		net.henrysmod.gui.Ui.dot(c, x, y, Math.max(2, r * 2), col);
		net.henrysmod.gui.Ui.glowDot(c, x, y, Math.max(2, r), 0x99FFFFFF & col | 0x00FFFFFF);
	}

	/** Linie mit Dicke (für Funken und Ringe). */
	/** 3D-Aura, die in der Ich-Ansicht gezeichnet werden soll (sonst null). */
	private static Cosmetics.Item auraFP(MinecraftClient mc) {
		if (!mc.options.getPerspective().isFirstPerson() || !Config.on("cosmetics") || mc.options.hudHidden || !Config.get().cosAuraFP) return null;
		Cosmetics.Item it = Cosmetics.find(Cosmetics.AURA, Config.get().cosAura);
		return it != null && "3d".equals(it.tex()) ? it : null;
	}

	private static int W, H;

	private static double[] pr(double x, double y, double z) {
		return project(x, y, z, W, H);
	}

	/** Kreis in der Welt (waagrecht) als glatte Linie. */
	private static void wRing(DrawContext c, double cx, double cy, double cz, double r, int col, float th, int seg) {
		double[] prev = null;
		for (int i = 0; i <= seg; i++) {
			double a = Math.PI * 2 * i / seg;
			double[] q = pr(cx + Math.cos(a) * r, cy, cz + Math.sin(a) * r);
			if (q != null && prev != null) smooth(c, prev[0], prev[1], q[0], q[1], wTh(th, q), col);
			prev = q;
		}
	}

	private static void wLine(DrawContext c, double x0, double y0, double z0, double x1, double y1, double z1, int col, float th) {
		double[] a = pr(x0, y0, z0), b = pr(x1, y1, z1);
		if (a != null && b != null) smooth(c, a[0], a[1], b[0], b[1], wTh(th, b), col);
	}

	private static float wTh(float th, double[] q) {
		return (float) Math.max(0.8, Math.min(8, th * 0.05 / (q[2] * CAM[11]) * H));
	}

	private static void wDot(DrawContext c, double x, double y, double z, float size, int col) {
		double[] q = pr(x, y, z);
		if (q == null) return;
		int s = (int) Math.max(2, Math.min(40, size / (q[2] * CAM[11]) * H));
		net.henrysmod.gui.Ui.glowDot(c, (int) q[0], (int) q[1], s * 3, argb(col, ((col >>> 24) / 255f) * 0.45f));
		net.henrysmod.gui.Ui.dot(c, (int) q[0], (int) q[1], Math.max(1, s / 2), argb(0xFFFFFFFF, (col >>> 24) / 255f));
	}

	/** Die 3D-Auren in der Ich-Ansicht: gleiche Formen wie in F5, auf den Bildschirm projiziert. */
	private static void drawAuraFP(DrawContext c, MinecraftClient mc, int w, int h, float partial) {
		Cosmetics.Item it = auraFP(mc);
		Config cf = Config.get();
		W = w;
		H = h;
		int col = 0xFF000000 | (cf.cosAuraColor != 0 ? cf.cosAuraColor : it.color() & 0xFFFFFF);
		int light = net.henrysmod.Models.Util.mixColor(col, 0xFFFFFFFF, 0.5f);
		float sz = Math.max(0.4f, Math.min(2.2f, cf.cosAuraSize));
		Vec3d p = mc.player.getLerpedPos(partial);
		double x = p.x, y = p.y + 0.03, z = p.z, t = Util.getMeasuringTimeMs() / 1000.0;
		double R = 0.75 * sz;
		float fa = Math.max(0.05f, Math.min(1f, cf.fxAlpha));
		int cA = argb(col, 0.85f * fa), lA = argb(light, 0.9f * fa);
		switch (it.id()) {
			case "glow_rings" -> {
				for (int k = 0; k < 3; k++) {
					double ph = (t * 0.5 + k / 3.0) % 1.0;
					wRing(c, x, y + ph * 1.9 * sz, z, R * (1 - ph * 0.3), argb(col, (float) Math.sin(ph * Math.PI) * fa), 1.4f, 64);
				}
			}
			case "helix", "petal_swirl" -> {
				for (int k = 0; k < 36; k++) {
					double f = k / 36.0, a = f * Math.PI * 4 + t * 2.2;
					for (int s2 = 0; s2 < 2; s2++) {
						double aa = a + s2 * Math.PI;
						wDot(c, x + Math.cos(aa) * R * 0.8, y + f * 2 * sz, z + Math.sin(aa) * R * 0.8, 0.05f, s2 == 0 ? cA : lA);
					}
				}
			}
			case "magic_circle" -> {
				wRing(c, x, y, z, R, cA, 1.6f, 72);
				wRing(c, x, y, z, R * 0.82, lA, 1f, 72);
				for (int k = 0; k < 5; k++) {
					double a0 = t * 0.4 + k * Math.PI * 4 / 5, a1 = a0 + Math.PI * 4 / 5;
					wLine(c, x + Math.cos(a0) * R * 0.82, y, z + Math.sin(a0) * R * 0.82, x + Math.cos(a1) * R * 0.82, y, z + Math.sin(a1) * R * 0.82, cA, 1.1f);
				}
			}
			case "ripples" -> {
				for (int k = 0; k < 3; k++) {
					double ph = (t * 0.45 + k / 3.0) % 1.0;
					wRing(c, x, y, z, R * 1.3 * ph, argb(col, (float) (1 - ph) * fa), 1.4f, 64);
				}
			}
			case "flame_ring" -> {
				wRing(c, x, y, z, R, cA, 1.4f, 64);
				for (int k = 0; k < 16; k++) {
					double a = k * Math.PI / 8 + t * 0.4, hh = (0.25 + 0.15 * Math.sin(t * 9 + k)) * sz;
					double fx2 = x + Math.cos(a) * R, fz2 = z + Math.sin(a) * R;
					wLine(c, fx2, y, fz2, fx2, y + hh, fz2, argb(0xFFFFB040, 0.8f * fa), 2.2f);
					wDot(c, fx2, y + hh, fz2, 0.04f, argb(0xFFFFE08A, 0.8f * fa));
				}
			}
			case "pillar" -> {
				for (int k = 0; k < 10; k++) {
					double a = k * Math.PI / 5 + t * 0.3;
					double fx2 = x + Math.cos(a) * R, fz2 = z + Math.sin(a) * R;
					for (int s2 = 0; s2 < 6; s2++)
						wLine(c, fx2, y + s2 * 0.35 * sz, fz2, fx2, y + (s2 + 1) * 0.35 * sz, fz2, argb(col, (0.55f - s2 * 0.09f) * fa), 1.6f);
				}
				wRing(c, x, y, z, R, cA, 1.2f, 64);
			}
			case "lightning" -> {
				java.util.Random r = new java.util.Random((long) Math.floor(t * 8));
				for (int b = 0; b < 3; b++) {
					double a = r.nextDouble() * Math.PI * 2, px0 = x + Math.cos(a) * R, pz0 = z + Math.sin(a) * R, py0 = y + 2 * sz;
					for (int s2 = 0; s2 < 6; s2++) {
						double nx = px0 + (r.nextDouble() - 0.5) * 0.25, nz = pz0 + (r.nextDouble() - 0.5) * 0.25, ny = py0 - 0.33 * sz;
						wLine(c, px0, py0, pz0, nx, ny, nz, lA, 1.4f);
						px0 = nx;
						pz0 = nz;
						py0 = ny;
					}
				}
			}
			case "snow_globe", "sparkles" -> {
				for (int k = 0; k < 30; k++) {
					double ph = (t * 0.25 + k * 0.137) % 1.0, a = k * 2.4;
					double rr = R * (0.4 + 0.6 * ((k * 0.618) % 1.0));
					double yy = it.id().equals("snow_globe") ? y + (1 - ph) * 2.2 * sz : y + ((k * 0.31) % 1.0) * 2 * sz;
					float tw = it.id().equals("sparkles") ? (float) Math.max(0, Math.sin(t * 3 + k)) : 1f;
					wDot(c, x + Math.cos(a + t * 0.3) * rr, yy, z + Math.sin(a + t * 0.3) * rr, 0.035f, argb(k % 3 == 0 ? light : col, tw * fa));
				}
			}
			case "galaxy_disc" -> {
				for (int arm = 0; arm < 3; arm++)
					for (int k = 0; k < 24; k++) {
						double f = k / 24.0, a = arm * Math.PI * 2 / 3 + f * 3.5 + t * 0.6;
						wDot(c, x + Math.cos(a) * R * f * 1.2, y, z + Math.sin(a) * R * f * 1.2, 0.03f + 0.02f * (float) (1 - f), k % 4 == 0 ? lA : cA);
					}
			}
			default -> { // orbs, crystal_ring, heart_ring ...
				wRing(c, x, y, z, R, argb(col, 0.4f * fa), 1f, 64);
				int n = it.id().equals("orbs") ? 5 : 10;
				for (int k = 0; k < n; k++) {
					double a = k * Math.PI * 2 / n + t * 1.1;
					double yy = it.id().equals("orbs") ? y + 1 * sz + Math.sin(t * 2 + k) * 0.2 : y + 0.15 + Math.sin(t * 2 + k) * 0.05;
					wDot(c, x + Math.cos(a) * R, yy, z + Math.sin(a) * R, it.id().equals("orbs") ? 0.09f : 0.05f, k % 2 == 0 ? cA : lA);
				}
			}
		}
	}

	/** Glatte Linie als gedrehtes Rechteck, mittig auf der Strecke (für saubere Ringe). */
	private static void smooth(DrawContext c, double x0, double y0, double x1, double y1, float th, int col) {
		double dx = x1 - x0, dy = y1 - y0, len = Math.sqrt(dx * dx + dy * dy);
		if (len < 0.05 || len > 400 || (col >>> 24) == 0) return;
		var m = c.getMatrices();
		m.pushMatrix();
		m.translate((float) x0, (float) y0);
		m.rotate((float) Math.atan2(dy, dx));
		m.translate(0f, -th / 2f);
		m.scale((float) (len + 0.25) / 16f, th / 16f);
		c.fill(0, 0, 16, 16, col);
		m.popMatrix();
	}

	private static void line(DrawContext c, double x0, double y0, double x1, double y1, int t, int col) {
		line(c, x0, y0, x1, y1, t, col, 8);
	}

	/** Linie aus wenigen, leicht überlappenden Rechtecken (maxSteps begrenzt die Kosten). */
	private static void line(DrawContext c, double x0, double y0, double x1, double y1, int t, int col, int maxSteps) {
		double dx = x1 - x0, dy = y1 - y0;
		double len = Math.max(Math.abs(dx), Math.abs(dy));
		int steps = (int) Math.max(1, Math.min(maxSteps, len / Math.max(1, t)));
		double seg = len / steps;
		int h = t / 2;
		for (int i = 0; i < steps; i++) {
			double a = (double) i / steps, b = (double) (i + 1) / steps;
			int xa = (int) Math.round(x0 + dx * a), ya = (int) Math.round(y0 + dy * a);
			int xb = (int) Math.round(x0 + dx * b), yb = (int) Math.round(y0 + dy * b);
			f(c, Math.min(xa, xb) - h, Math.min(ya, yb) - h, Math.max(xa, xb) + t - h, Math.max(ya, yb) + t - h, col);
		}
	}

	private static int argb(int color, float alpha) {
		int a = Math.max(0, Math.min(255, (int) (((color >>> 24) / 255f) * 255 * alpha)));
		return (a << 24) | (color & 0xFFFFFF);
	}

	/** Zeichnet alle Effekte als weiches 2D-Overlay (Projektion der Weltposition auf den Bildschirm). */
	public static void render(DrawContext c) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;
		boolean fpAura = auraFP(mc) != null;
		if (PARTS.isEmpty() && RINGS.isEmpty() && !fpAura) return;
		float partial = Math.min(1f, (Util.getMeasuringTimeMs() - lastTickMs) / 50f);
		Vec3d cam = mc.player.getCameraPosVec(partial);
		double yaw = Math.toRadians(mc.player.getYaw(partial));
		double pitch = Math.toRadians(mc.player.getPitch(partial));
		double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		CAM = new double[]{cam.x, cam.y, cam.z, fx, fy, fz, rx, rz, -rz * fy, rz * fx - rx * fz, rx * fy,
			Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0)};
		int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
		float fxa = Math.max(0.05f, Math.min(1f, Config.get().fxAlpha));
		budget = BUDGET;
		if (fpAura) drawAuraFP(c, mc, w, h, partial);

		for (Ring r : RINGS) {
			float t = Math.min(1f, (r.age + partial) / r.life);
			double rad = r.maxR * (1 - Math.pow(1 - t, 2.2));
			float a = (float) Math.min(1, t * 6) * (float) Math.pow(1 - t, 1.2) * fxa;
			double[] ctr = project(r.x, r.y, r.z, w, h);
			float thPx = ctr == null ? 2f : (float) Math.max(0.9, Math.min(6, r.thick * 0.07 / (ctr[2] * CAM[11]) * h));
			// Umfang auf dem Bildschirm schätzen: jedes Stück soll deutlich länger als dick sein,
			// sonst zerfällt der Kreis in kleine Vierecke
			double circ = 0;
			double[] p0 = null, pf = null;
			for (int i = 0; i <= 16; i++) {
				double ang = Math.PI * 2 * i / 16;
				double[] q = project(r.x + Math.cos(ang) * rad, r.y, r.z + Math.sin(ang) * rad, w, h);
				if (q != null && p0 != null) circ += Math.hypot(q[0] - p0[0], q[1] - p0[1]);
				p0 = q;
			}
			int seg = (int) Math.max(10, Math.min(160, circ / Math.max(4.0, thPx * 3.5)));
			if (circ < thPx * 4) continue;
			double[] prev = null;
			for (int i = 0; i <= seg; i++) {
				double ang = Math.PI * 2 * i / seg;
				double[] q = project(r.x + Math.cos(ang) * rad, r.y, r.z + Math.sin(ang) * rad, w, h);
				if (q != null && prev != null && budget > 0) {
					budget -= 1;
					float px = (float) (r.thick * 0.07 / (q[2] * CAM[11]) * h);
					px = Math.max(0.9f, Math.min(6f, px));
					px = (float) Math.min(px, Math.max(0.9, circ / 25));
					smooth(c, prev[0], prev[1], q[0], q[1], px, argb(r.color, a));
				}
				prev = q;
			}
		}

		for (P p : PARTS) {
			if (budget <= 0) break;
			double px = p.x + p.vx * partial, py = p.y + p.vy * partial, pz = p.z + p.vz * partial;
			double[] q = project(px, py, pz, w, h);
			if (q == null) continue;
			int sx = (int) q[0], sy = (int) q[1];
			if (sx < -60 || sx > w + 60 || sy < -60 || sy > h + 60) continue;
			float t = (p.age + partial) / p.life;
			float size = (float) (p.s.size() / (q[2] * CAM[11]) * h / 2.0);
			int half = Math.max(1, Math.min(18, Math.round(size / 2)));
			float a = (1f - t * t) * fxa;
			int col = argb(p.s.color(), a);
			switch (p.s.kind()) {
				case 1 -> {
					// Funke: kurzer, leuchtender Strich in Flugrichtung
					double[] e = project(px - p.vx * 2.5, py - p.vy * 2.5, pz - p.vz * 2.5, w, h);
					if (e == null) e = new double[]{sx, sy};
					int th = Math.max(1, half / 2);
					line(c, e[0], e[1], sx, sy, th, argb(p.s.color(), a * 0.7f), 3);
					if (budget-- > 0) net.henrysmod.gui.Ui.glowDot(c, sx, sy, Math.max(4, half * 4), argb(p.s.color(), a * 0.6f));
				}
				case 2 -> {
					int hs = Math.max(4, Math.round(size * 1.6f));
					if (budget-- > 0) net.henrysmod.gui.Ui.tex(c, net.henrysmod.gui.Ui.HEART, sx - hs / 2, sy - hs / 2, hs, hs, 64, 64, col);
				}
				case 3 -> { // Schneeflocke: drei gekreuzte Linien mit Glanz
					int r = Math.max(2, half + 1);
					double rot = (p.age + partial) * 0.05;
					int th = Math.max(1, r / 4);
					for (int k = 0; k < 3; k++) {
						double an = rot + k * Math.PI / 3;
						int dx = (int) Math.round(Math.cos(an) * r), dy = (int) Math.round(Math.sin(an) * r);
						line(c, sx - dx, sy - dy, sx + dx, sy + dy, th, col, 3);
					}
					if (budget-- > 0) net.henrysmod.gui.Ui.glowDot(c, sx, sy, r * 4, argb(p.s.color(), a * 0.35f));
				}
				case 4 -> { // Musiknote
					int r = Math.max(2, half);
					net.henrysmod.gui.Ui.dot(c, sx - r, sy + r, Math.max(3, r * 2), col);
					f(c, sx, sy - r * 3, sx + Math.max(1, r / 2), sy + r, col);
					f(c, sx, sy - r * 3, sx + r * 2, sy - r * 2, col);
					if (budget-- > 0) net.henrysmod.gui.Ui.glowDot(c, sx, sy, r * 6, argb(p.s.color(), a * 0.25f));
				}
				case 5 -> { // funkelnder Stern
					float tw = 0.5f + 0.5f * (float) Math.sin((p.age + partial) * 0.6 + p.x * 13);
					int r = Math.max(2, Math.round((half + 2) * (0.6f + tw)));
					int th = Math.max(1, r / 4);
					f(c, sx - r, sy - th / 2, sx + r + 1, sy + th / 2 + 1, col);
					f(c, sx - th / 2, sy - r, sx + th / 2 + 1, sy + r + 1, col);
					if (budget-- > 0) net.henrysmod.gui.Ui.glowDot(c, sx, sy, r * 4, argb(p.s.color(), a * 0.4f * tw));
				}
				case 6 -> { // Blase: Ring mit Lichtpunkt
					int r = Math.max(3, half + 2);
					for (int k = 0; k < 10; k++) {
						double an = k * Math.PI / 5;
						if (budget-- > 0) net.henrysmod.gui.Ui.dot(c, sx + (int) Math.round(Math.cos(an) * r), sy + (int) Math.round(Math.sin(an) * r), Math.max(2, r / 3), col);
					}
					if (budget-- > 0) net.henrysmod.gui.Ui.dot(c, sx - r / 3, sy - r / 3, Math.max(2, r / 2), argb(0xFFFFFFFF, a));
				}
				case 7 -> { // Blatt/Blüte: flatternd
					float fl = (float) Math.abs(Math.sin((p.age + partial) * 0.18 + p.z * 7));
					int w2 = Math.max(2, Math.round((half + 1) * (0.4f + fl))), h2 = Math.max(2, half + 1);
					net.henrysmod.gui.Ui.rrad(c, sx - w2, sy - h2 / 2, w2 * 2, h2, Math.max(1, h2 / 2), col);
				}
				default -> {
					// weiche, runde Kugel mit Glow
					disc(c, sx, sy, half, col, half >= 3 ? argb(p.s.color(), a * 0.16f) : 0);
				}
			}
		}
	}

	private static void heart(DrawContext c, int cx, int cy, int px, int col) {
		String[] rows = {"0110110", "1111111", "1111111", "0111110", "0011100", "0001000"};
		for (int r = 0; r < rows.length; r++)
			for (int k = 0; k < 7; k++)
				if (rows[r].charAt(k) == '1') c.fill(cx + (k - 3) * px, cy + (r - 3) * px, cx + (k - 2) * px, cy + (r - 2) * px, col);
	}

	// ---------------- Kontext ----------------
	public static final class Ctx {
		final double x, y, z, h, rx, rz;
		final float mult;

		Ctx(double x, double y, double z, double h, double rx, double rz, float mult) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.h = h;
			this.rx = rx;
			this.rz = rz;
			this.mult = mult;
		}

		int n(int base) {
			return Math.max(1, Math.round(base * mult));
		}

		void p(Style s, double px, double py, double pz, double vx, double vy, double vz) {
			if (PARTS.size() > 1200) return;
			if (R.nextFloat() > Config.get().fxDensity) return;
			P p = new P();
			p.x = px;
			p.y = py;
			p.z = pz;
			p.vx = vx;
			p.vy = vy;
			p.vz = vz;
			p.s = s;
			p.life = Math.max(2, s.life() + R.nextInt(6) - 3);
			PARTS.add(p);
		}

		void plane(Style e, double u, double v, double vu, double vv) {
			p(e, x + rx * u, y + v, z + rz * u, rx * vu, vv, rz * vu);
		}

		void ring(Style e, double r, int n, double yo, double out, double up) {
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n;
				p(e, x + Math.cos(a) * r, y + yo, z + Math.sin(a) * r, Math.cos(a) * out, up, Math.sin(a) * out);
			}
		}

		void burst(Style e, int n, double speed) {
			for (int i = 0; i < n; i++) {
				double a = R.nextDouble() * Math.PI * 2;
				double b = R.nextDouble() * Math.PI - Math.PI / 2;
				double sp = speed * (0.6 + R.nextDouble() * 0.4);
				p(e, x, y + h * 0.55, z, Math.cos(a) * Math.cos(b) * sp, Math.sin(b) * sp, Math.sin(a) * Math.cos(b) * sp);
			}
		}

		void column(Style e, int n, double rad, double up) {
			for (int i = 0; i < n; i++) {
				p(e, x + (R.nextDouble() - 0.5) * rad, y + R.nextDouble() * h * 0.4, z + (R.nextDouble() - 0.5) * rad,
					0, up * (0.7 + R.nextDouble() * 0.6), 0);
			}
		}

		void later(int ticks, Runnable r) {
			schedule(ticks, r);
		}
	}

	// ---------------- Die Effekte ----------------
	private static void rays(Ctx c) {
		for (int a = 0; a < 8; a++) {
			double ang = a * Math.PI / 4;
			for (int k = 1; k <= 9; k++) {
				double r = k * 0.2;
				c.plane(SPARK, Math.cos(ang) * r, c.h * 0.55 + Math.sin(ang) * r, Math.cos(ang) * 0.1, Math.sin(ang) * 0.1);
			}
		}
		c.ring(CRIT, 1.0, c.n(24), 0.1, 0.25, 0.05);
	}

	private static void tornado(Ctx c) {
		for (int t = 0; t < 16; t++) {
			final int tt = t;
			c.later(t, () -> {
				for (int i = 0; i < 4; i++) {
					double ang = tt * 0.7 + i * Math.PI / 2;
					double r = 0.4 + tt * 0.1;
					c.p(FIRE, c.x + Math.cos(ang) * r, c.y + tt * 0.14, c.z + Math.sin(ang) * r, -Math.sin(ang) * 0.06, 0.05, Math.cos(ang) * 0.06);
				}
				if (tt % 3 == 0) c.p(SMOKE, c.x, c.y + tt * 0.14, c.z, 0, 0.05, 0);
			});
		}
	}

	private static void heart(Ctx c) {
		int n = c.n(46);
		for (int i = 0; i < n; i++) {
			double t = Math.PI * 2 * i / n;
			double u = 0.07 * 16 * Math.pow(Math.sin(t), 3);
			double v = 0.07 * (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t));
			c.plane(tint(0xFFFF4D7A), u, c.h * 0.9 + 0.5 + v, 0, 0);
		}
		c.burst(HEARTS, c.n(6), 0.12);
		c.column(HEARTS, c.n(5), 0.8, 0.12);
	}

	private static void souls(Ctx c) {
		c.column(SOUL, c.n(14), 0.9, 0.1);
		for (int t = 0; t < 14; t++) {
			final int tt = t;
			c.later(t, () -> {
				for (int i = 0; i < 3; i++) {
					double ang = tt * 0.55 + i * Math.PI * 2 / 3;
					c.p(SFIRE, c.x + Math.cos(ang) * 1.0, c.y + tt * 0.16, c.z + Math.sin(ang) * 1.0, 0, 0.03, 0);
				}
			});
		}
	}

	private static void firework(Ctx c) {
		c.burst(FW1, c.n(40), 0.5);
		c.burst(FW2, c.n(40), 0.4);
		c.burst(PUFF, c.n(12), 0.2);
		c.later(4, () -> {
			for (int i = 0; i < c.n(50); i++) {
				double a = R.nextDouble() * Math.PI * 2, b = R.nextDouble() * Math.PI - Math.PI / 2, sp = 0.3;
				c.p(i % 2 == 0 ? FW1 : FW2, c.x, c.y + c.h + 1.0, c.z, Math.cos(a) * Math.cos(b) * sp, Math.sin(b) * sp, Math.sin(a) * Math.cos(b) * sp);
			}
		});
	}

	private static void iceNova(Ctx c) {
		for (int t = 0; t < 7; t++) {
			final int tt = t;
			c.later(t, () -> {
				double r = 0.6 + tt * 0.45;
				c.ring(SNOW, r, 18 + tt * 3, 0.15, 0.06, 0.02);
				c.ring(CLOUD, r, 8 + tt, 0.1, 0.02, 0.0);
				c.ring(tint(0xCC9FDCFF), r, 14 + tt * 2, 0.1, 0.0, 0.0);
			});
		}
		c.burst(SNOW, c.n(40), 0.25);
	}

	private static void meteors(Ctx c) {
		for (int i = 0; i < 12; i++) {
			final double ox = (R.nextDouble() - 0.5) * 5, oz = (R.nextDouble() - 0.5) * 5;
			final int delay = R.nextInt(8);
			c.later(delay, () -> {
				c.p(FIRE, c.x + ox, c.y + 7, c.z + oz, 0, -0.9, 0);
				c.p(FIRE, c.x + ox, c.y + 7.4, c.z + oz, 0, -0.9, 0);
				c.p(SMOKE, c.x + ox, c.y + 7.8, c.z + oz, 0, -0.9, 0);
			});
			c.later(delay + 7, () -> {
				c.p(BOOM, c.x + ox, c.y + 0.3, c.z + oz, 0, 0, 0);
				for (int k = 0; k < 6; k++) c.p(FIRE, c.x + ox, c.y + 0.2, c.z + oz, (R.nextDouble() - 0.5) * 0.2, 0.15, (R.nextDouble() - 0.5) * 0.2);
			});
		}
	}

	private static void fountain(Ctx c) {
		for (int t = 0; t < 10; t++) {
			c.later(t, () -> {
				for (int i = 0; i < 8; i++) {
					double a = R.nextDouble() * Math.PI * 2;
					c.p(i % 2 == 0 ? TOT1 : TOT2, c.x, c.y + 0.5, c.z, Math.cos(a) * 0.22, 0.5 + R.nextDouble() * 0.2, Math.sin(a) * 0.22);
				}
			});
		}
		c.ring(tint(0xFFFFD84A), 1.2, c.n(24), 0.1, 0.0, 0.0);
	}

	private static void vortex(Ctx c) {
		for (int t = 0; t < 12; t++) {
			final int tt = t;
			c.later(t, () -> {
				double r = 2.8 - tt * 0.22;
				for (int i = 0; i < 12; i++) {
					double ang = tt * 0.6 + i * Math.PI / 6;
					c.p(WITCH, c.x + Math.cos(ang) * r, c.y + 0.3 + tt * 0.08, c.z + Math.sin(ang) * r, 0, 0, 0);
				}
			});
		}
		c.later(12, () -> c.burst(WITCH, c.n(40), 0.3));
	}

	private static void star(Ctx c) {
		double[] ux = new double[10], vy = new double[10];
		for (int i = 0; i < 10; i++) {
			double ang = Math.PI / 2 + i * Math.PI / 5;
			double r = (i % 2 == 0) ? 1.1 : 0.45;
			ux[i] = Math.cos(ang) * r;
			vy[i] = Math.sin(ang) * r;
		}
		for (int i = 0; i < 10; i++) {
			int j = (i + 1) % 10;
			for (int k = 0; k < 7; k++) {
				double f = k / 7.0;
				c.plane(ROD, ux[i] + (ux[j] - ux[i]) * f, c.h * 0.9 + 0.6 + vy[i] + (vy[j] - vy[i]) * f, 0, 0);
			}
		}
		for (int i = 0; i < 18; i++) c.p(ROD, c.x, c.y + i * 0.15, c.z, 0, 0.2, 0);
	}

	private static void anger(Ctx c) {
		for (int pulse = 0; pulse < 3; pulse++) {
			final int pp = pulse;
			c.later(pulse * 4, () -> {
				double r = 0.8 + pp * 0.7;
				c.ring(ANG, r, 8, c.h * 0.6, 0.0, 0.0);
				c.ring(tint(0xDDFF3030), r, 26, 0.15, 0.0, 0.0);
				if (pp == 0) c.burst(SMOKE, c.n(12), 0.15);
			});
		}
	}

	private static void nova(Ctx c) {
		c.burst(BOOM, 3, 0.25);
		c.burst(FIRE, c.n(60), 0.55);
		for (int t = 0; t < 5; t++) {
			final int tt = t;
			c.later(t, () -> c.ring(CLOUD, 0.8 + tt * 0.6, 20 + tt * 4, 0.1, 0.15, 0.0));
		}
	}

	private static void galaxy(Ctx c) {
		for (int t = 0; t < 22; t++) {
			final int tt = t;
			c.later(t, () -> {
				for (int arm = 0; arm < 3; arm++) {
					double ang = tt * 0.5 + arm * Math.PI * 2 / 3;
					double r = 0.5 + tt * 0.1;
					double y = c.h * 0.5 + Math.sin(tt * 0.3) * 0.4;
					c.p(ROD, c.x + Math.cos(ang) * r, c.y + y, c.z + Math.sin(ang) * r, 0, 0, 0);
					c.p(ENCH, c.x + Math.cos(ang) * r, c.y + y + 0.2, c.z + Math.sin(ang) * r, 0, 0.02, 0);
				}
			});
		}
		c.ring(tint(0xAA7B5CFF), 1.6, c.n(28), 0.1, 0.0, 0.0);
	}

	private static void slash(Ctx c) {
		for (int line = 0; line < 2; line++) {
			double dir = line == 0 ? 1 : -1;
			for (int k = -9; k <= 9; k++) {
				double u = k * 0.14;
				c.plane(CRIT, u, c.h * 0.6 + 0.2 + dir * u, 0.15 * Math.signum(u), 0.15 * Math.signum(u) * dir);
			}
		}
		c.plane(SWEEP, 0, c.h * 0.6 + 0.2, 0, 0);
		c.burst(CRIT, c.n(20), 0.35);
	}

	private static void ring(double x, double y, double z, double maxR, int life, int color, float thick) {
		Ring r = new Ring();
		r.x = x;
		r.y = y;
		r.z = z;
		r.maxR = maxR;
		r.life = life;
		r.color = color;
		r.thick = thick;
		RINGS.add(r);
	}

	/** Schallwelle: zwei glatte, weiße Ringe, die über den Boden laufen. */
	private static void shockEffect(Ctx c) {
		// wie Schallwellen auf dem Boden: ein großer und ein kleiner Ring gleichzeitig, dann noch einer nach
		Config cf = Config.get();
		int col = 0xFF000000 | cf.shockColor;
		float th = Math.max(0.3f, Math.min(4f, cf.shockThick));
		ring(c.x, c.y + 0.05, c.z, 6.0, 26, col, 1.5f * th);
		ring(c.x, c.y + 0.05, c.z, 3.0, 24, col, 1.3f * th);
		c.later(5, () -> ring(c.x, c.y + 0.05, c.z, 4.5, 24, col, 1.2f * th));
	}

	/** Echter Minecraft-Blitz (nur Optik, kein Schaden, Ton stumm). */
	private static void boltEffect(Ctx c) {
		MinecraftClient mc = MinecraftClient.getInstance();
		net.minecraft.client.world.ClientWorld w = mc.world;
		if (w == null) return;
		SoundMixer.muteBoltUntil = Util.getMeasuringTimeMs() + 3000;
		net.minecraft.entity.LightningEntity bolt = new net.minecraft.entity.LightningEntity(net.minecraft.entity.EntityType.LIGHTNING_BOLT, w);
		bolt.refreshPositionAfterTeleport(c.x, c.y, c.z);
		bolt.setCosmetic(true);
		w.addEntity(bolt);
		ring(c.x, c.y + 0.05, c.z, 2.5, 10, 0xFFCFE0FF, 1.5f);
	}

	private static void bolt(Ctx c, double x0, double y0, double z0, double x1, double y1, double z1, Style core, Style mid, Style glow, double jitter, int end) {
		int segs = Math.max(4, (int) (Math.abs(y0 - y1) / 1.2));
		double px = x0, py = y0, pz = z0;
		for (int i = 1; i <= segs; i++) {
			double f = i / (double) segs;
			double nx = x0 + (x1 - x0) * f + (i == segs && end == 1 ? 0 : (R.nextDouble() - 0.5) * jitter * 2);
			double ny = y0 + (y1 - y0) * f;
			double nz = z0 + (z1 - z0) * f + (i == segs && end == 1 ? 0 : (R.nextDouble() - 0.5) * jitter * 2);
			int steps = 7;
			for (int k = 0; k < steps; k++) {
				double g = k / (double) steps;
				double bx = px + (nx - px) * g, by = py + (ny - py) * g, bz = pz + (nz - pz) * g;
				c.p(glow, bx, by, bz, 0, 0, 0);
				c.p(mid, bx, by, bz, 0, 0, 0);
				c.p(core, bx, by, bz, 0, 0, 0);
			}
			px = nx;
			py = ny;
			pz = nz;
		}
	}

	// ---------------- Abspielen ----------------
	public static void spawnWorld(Def d, Entity e, float mult) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || e == null || d == null) return;
		double dx = 0, dz = 1;
		if (mc.player != null) {
			dx = e.getX() - mc.player.getX();
			dz = e.getZ() - mc.player.getZ();
		}
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 0.01) {
			dx = 0;
			dz = 1;
			len = 1;
		}
		dx /= len;
		dz /= len;
		d.fn().play(new Ctx(e.getX(), e.getY(), e.getZ(), Math.max(1.0, e.getHeight()), dz, -dx, mult));
	}

	/** Aura-Cosmetic: ein paar Funken rund um den Spieler. */
	/** Aura um den Spieler. In der Ego-Perspektive weiter außen und unterhalb der Augen, damit sie die Sicht nicht stört. */
	public static void aura(Entity e, String kind, boolean firstPerson) {
		aura(e, kind, firstPerson, 1f);
	}

	public static void aura(Entity e, String kind, boolean firstPerson, float size) {
		if (e == null) return;
		Cosmetics.Item it = Cosmetics.find(Cosmetics.AURA, kind);
		if (it != null && "3d".equals(it.tex())) return; // 3D-Auren zeichnet CosmeticFeature
		size = Math.max(0.4f, Math.min(2.2f, size));
		double h = Math.max(1.0, e.getHeight());
		double rad = (firstPerson ? 1.15 : 0.7) * size, top = firstPerson ? 1.15 : h * Math.min(1.3, size);
		Ctx c = new Ctx(e.getX(), e.getY(), e.getZ(), h, 1, 0, 1f);
		double ex = e.getX(), ey = e.getY(), ez = e.getZ();
		double a = R.nextDouble() * Math.PI * 2, a2 = a + Math.PI;
		double ca = Math.cos(a), sa = Math.sin(a);
		double y = ey + R.nextDouble() * top;
		double t = tickNow * 0.12;
		switch (kind) {
			case "fire" -> { c.p(FIRE, ex + ca * rad, y, ez + sa * rad, 0, 0.03, 0); c.p(SMOKE, ex + Math.cos(a2) * rad, y, ez + Math.sin(a2) * rad, 0, 0.02, 0); }
			case "soul" -> { c.p(SFIRE, ex + ca * rad, y, ez + sa * rad, 0, 0.03, 0); c.p(SOUL, ex + Math.cos(a2) * rad, y, ez + Math.sin(a2) * rad, 0, 0.02, 0); }
			case "magic" -> { for (int i = 0; i < 2; i++) { double b = t + i * Math.PI; c.p(ENCH, ex + Math.cos(b) * rad, y, ez + Math.sin(b) * rad, -Math.sin(b) * 0.04, 0.01, Math.cos(b) * 0.04); } }
			case "snow" -> { for (int i = 0; i < 2; i++) { double b = R.nextDouble() * Math.PI * 2, r = rad * (0.5 + R.nextDouble() * 0.8);
				c.p(i == 0 ? FLAKE : FLAKE2, ex + Math.cos(b) * r, ey + (firstPerson ? 1.9 : h + 0.5), ez + Math.sin(b) * r, (R.nextDouble() - 0.5) * 0.01, -0.012, (R.nextDouble() - 0.5) * 0.01); } }
			case "blizzard" -> { for (int i = 0; i < 3; i++) { double b = t * 2 + i * 2.1, r = rad * 1.1;
				c.p(i == 2 ? MIST : FLAKE2, ex + Math.cos(b) * r, ey + R.nextDouble() * top, ez + Math.sin(b) * r, -Math.sin(b) * 0.09, -0.004, Math.cos(b) * 0.09); } }
			case "hearts" -> c.p(HEARTS, ex + ca * rad, y, ez + sa * rad, 0, 0.02, 0);
			case "notes" -> { Style[] n = {NOTE_C, NOTE_P, NOTE_Y}; c.p(n[R.nextInt(3)], ex + ca * rad, y, ez + sa * rad, ca * 0.005, 0.02, sa * 0.005); }
			case "sakura" -> { double r = rad * (0.6 + R.nextDouble() * 0.7);
				c.p(R.nextBoolean() ? SAKURA : SAKURA2, ex + ca * r, ey + (firstPerson ? 1.8 : h + 0.4), ez + sa * r, 0.015, -0.01, 0.008); }
			case "leaves" -> { Style[] l = {LEAF1, LEAF2, LEAF3}; double r = rad * (0.6 + R.nextDouble() * 0.7);
				c.p(l[R.nextInt(3)], ex + ca * r, ey + (firstPerson ? 1.8 : h + 0.4), ez + sa * r, 0.012, -0.012, -0.006); }
			case "bubbles" -> c.p(BUBBLE, ex + ca * rad, ey + R.nextDouble() * top * 0.5, ez + sa * rad, 0, 0.012, 0);
			case "glitter" -> { c.p(GLIT, ex + ca * rad * R.nextDouble(), y, ez + sa * rad * R.nextDouble(), 0, 0.002, 0);
				c.p(GLIT_W, ex + Math.cos(a2) * rad, y, ez + Math.sin(a2) * rad, 0, 0, 0); }
			case "galaxy" -> { for (int i = 0; i < 2; i++) { double b = t * 1.6 + i * Math.PI, yy = ey + ((t * 0.3 + i * 0.5) % 1.0) * top;
				c.p(i == 0 ? GAL1 : GAL2, ex + Math.cos(b) * rad, yy, ez + Math.sin(b) * rad, -Math.sin(b) * 0.03, 0.01, Math.cos(b) * 0.03); } }
			case "toxic" -> { c.p(TOXIC, ex + ca * rad, ey + R.nextDouble() * 0.5, ez + sa * rad, 0, 0.015, 0);
				c.p(TBUB, ex + Math.cos(a2) * rad, ey + R.nextDouble() * top * 0.6, ez + Math.sin(a2) * rad, 0, 0.015, 0); }
			case "embers" -> { for (int i = 0; i < 2; i++) { double b = R.nextDouble() * Math.PI * 2;
				c.p(EMBER, ex + Math.cos(b) * rad, ey + R.nextDouble() * 0.4, ez + Math.sin(b) * rad, (R.nextDouble() - 0.5) * 0.02, 0.06 + R.nextDouble() * 0.04, (R.nextDouble() - 0.5) * 0.02); } }
			case "ender" -> { double r = rad * 1.5; c.p(ENDER, ex + ca * r, y + 0.3, ez + sa * r, -ca * 0.03, -0.01, -sa * 0.03); }
			case "electric" -> { double r = rad * (0.8 + R.nextDouble() * 0.3);
				c.p(ELEC, ex + ca * r, y, ez + sa * r, (R.nextDouble() - 0.5) * 0.25, (R.nextDouble() - 0.5) * 0.25, (R.nextDouble() - 0.5) * 0.25);
				c.p(SPARK, ex + ca * r, y, ez + sa * r, 0, 0.01, 0); }
			case "rainbow" -> { for (int i = 0; i < 2; i++) { double b = t * 1.4 + i * Math.PI;
				int rgb = java.awt.Color.HSBtoRGB((float) ((t * 0.08 + i * 0.5) % 1.0), 0.75f, 1f);
				c.p(st(0xFF000000 | rgb, 0.15f, 30, -0.001f, 0), ex + Math.cos(b) * rad, ey + ((t * 0.25) % 1.0) * top, ez + Math.sin(b) * rad, 0, 0.005, 0); } }
			case "fireflies" -> { if (R.nextInt(3) == 0) c.p(FLY, ex + ca * rad * (0.6 + R.nextDouble()), y, ez + sa * rad * (0.6 + R.nextDouble()),
				(R.nextDouble() - 0.5) * 0.02, (R.nextDouble() - 0.5) * 0.01, (R.nextDouble() - 0.5) * 0.02); }
			case "void" -> { double r = rad * 1.4; c.p(R.nextBoolean() ? VOID : VOID2, ex + ca * r, y, ez + sa * r, -ca * 0.025 - sa * 0.02, -0.005, -sa * 0.025 + ca * 0.02); }
			case "raven_swarm" -> { double b = t * 1.3 + R.nextDouble() * 0.4, r = rad * 1.4;
				c.p(RAVEN, ex + Math.cos(b) * r, ey + top * (0.6 + R.nextDouble() * 0.5), ez + Math.sin(b) * r, -Math.sin(b) * 0.06, 0.004, Math.cos(b) * 0.06); }
			case "frost_breath" -> { c.p(FROST, ex + ca * rad, y, ez + sa * rad, ca * 0.01, 0.006, sa * 0.01); if (R.nextInt(3) == 0) c.p(FLAKE2, ex + Math.cos(a2) * rad, y, ez + Math.sin(a2) * rad, 0, -0.004, 0); }
			case "cherry_rain" -> { for (int i = 0; i < 2; i++) { double b = R.nextDouble() * Math.PI * 2, r = rad * (0.3 + R.nextDouble());
				c.p(i == 0 ? SAKURA : SAKURA2, ex + Math.cos(b) * r, ey + (firstPerson ? 2.0 : h + 0.8), ez + Math.sin(b) * r, 0.01, -0.02, 0.006); } }
			case "gold_dust" -> { c.p(GOLD, ex + ca * rad * R.nextDouble(), y, ez + sa * rad * R.nextDouble(), 0, 0.003, 0); c.p(GLIT_W, ex + Math.cos(a2) * rad, y, ez + Math.sin(a2) * rad, 0, 0, 0); }
			case "smoke_ring" -> { double b = t * 2, r = rad * 1.1; c.p(SMOKE2, ex + Math.cos(b) * r, ey + 0.15, ez + Math.sin(b) * r, -Math.sin(b) * 0.02, 0.004, Math.cos(b) * 0.02);
				c.p(SMOKE2, ex + Math.cos(b + Math.PI) * r, ey + 0.15, ez + Math.sin(b + Math.PI) * r, Math.sin(b) * 0.02, 0.004, -Math.cos(b) * 0.02); }
			case "water_drops" -> { c.p(DROP, ex + ca * rad, ey + top, ez + sa * rad, 0, -0.02, 0); if (R.nextInt(4) == 0) c.p(BUBBLE, ex + Math.cos(a2) * rad, ey + 0.1, ez + Math.sin(a2) * rad, 0, 0.01, 0); }
			case "lava_drip" -> { c.p(LAVA, ex + ca * rad, ey + top, ez + sa * rad, 0, -0.01, 0); c.p(EMBER, ex + Math.cos(a2) * rad, ey + 0.1, ez + Math.sin(a2) * rad, 0, 0.05, 0); }
			case "spirit_wisps" -> { for (int i = 0; i < 3; i++) { double b = t * 0.9 + i * Math.PI * 2 / 3, yy = ey + top * (0.5 + 0.3 * Math.sin(t * 1.3 + i));
				c.p(WISP, ex + Math.cos(b) * rad * 1.2, yy, ez + Math.sin(b) * rad * 1.2, 0, 0.002, 0); } }
			case "stardust_trail" -> { for (int i = 0; i < 2; i++) { double b = t * 2.2 + i * Math.PI, yy = ey + ((t * 0.4 + i * 0.5) % 1.0) * top;
				c.p(STAR2, ex + Math.cos(b) * rad, yy, ez + Math.sin(b) * rad, 0, 0, 0); c.p(GLIT_W, ex + Math.cos(b) * rad, yy, ez + Math.sin(b) * rad, 0, -0.002, 0); } }
			case "dark_flame" -> { c.p(DFLAME, ex + ca * rad, y, ez + sa * rad, 0, 0.03, 0); c.p(DFLAME2, ex + Math.cos(a2) * rad, y, ez + Math.sin(a2) * rad, 0, 0.025, 0); }
			default -> { for (int i = 0; i < 2; i++) { double b = R.nextDouble() * Math.PI * 2;
				c.p(ROD, ex + Math.cos(b) * rad, ey + R.nextDouble() * top, ez + Math.sin(b) * rad, -Math.sin(b) * 0.03, 0.03, Math.cos(b) * 0.03); } }
		}
	}

	public static Def byName(String n) {
		for (Def d : DEFS) if (d.name().equals(n)) return d;
		return DEFS[0];
	}

	// ---- 2D-Vorschau im Menü ----
	public static final class PP {
		float x, y, vx, vy, size;
		int life, max, color;
	}

	public static final List<PP> PREVIEW = new ArrayList<>();
	private static long lastStep;

	/** Vorschau-Ringe der Shockwave: {x, y, maxR, start(ms), dauer(ms), dicke}. */
	private static final List<float[]> PRINGS = new ArrayList<>();

	public static void spawnPreview(Def d, float cx, float feetY, float h, float mult) {
		if (d.name().equals("Shockwave")) {
			float th = Math.max(0.3f, Math.min(4f, Config.get().shockThick));
			long now = Util.getMeasuringTimeMs();
			PRINGS.add(new float[]{cx, feetY, 82, now, 1100, 1.6f * th});
			PRINGS.add(new float[]{cx, feetY, 45, now, 1100, 1.4f * th});
			PRINGS.add(new float[]{cx, feetY, 68, now + 250, 1000, 1.3f * th});
			return;
		}
		pLayer(d.shape(), Math.max(12, Math.round(40 * mult)), cx, feetY, h, d.c1());
		pLayer(d.shape(), Math.max(8, Math.round(24 * mult)), cx, feetY, h, d.c2());
	}

	private static void pLayer(Shape shape, int n, float cx, float feetY, float h, int color) {
		for (int i = 0; i < n; i++) {
			PP p = new PP();
			double a = R.nextDouble() * Math.PI * 2;
			double t = (double) i / n;
			p.x = cx;
			p.y = feetY - h * 0.55f;
			switch (shape) {
				case BURST -> {
					double sp = 3.0 + R.nextDouble() * 2.0;
					p.vx = (float) (Math.cos(a) * sp);
					p.vy = (float) (Math.sin(a) * sp);
				}
				case RING -> {
					p.x = cx + (float) Math.cos(a) * 36f;
					p.y = feetY - h * 0.5f + (float) Math.sin(a) * 8f;
					p.vx = (float) Math.cos(a) * 0.7f;
					p.vy = -0.3f;
				}
				case COLUMN -> {
					p.x = cx + (float) (R.nextDouble() - 0.5) * 30f;
					p.y = feetY - (float) R.nextDouble() * h * 0.3f;
					p.vy = -(1.8f + (float) R.nextDouble() * 1.6f);
				}
				case SPIRAL -> {
					double ang = t * Math.PI * 8;
					p.x = cx + (float) Math.cos(ang) * 30f;
					p.y = feetY - (float) t * h * 1.2f;
					p.vx = (float) -Math.sin(ang) * 0.6f;
					p.vy = -0.6f;
				}
				case SHOCK -> {
					p.y = feetY - 4f;
					p.vx = (float) Math.cos(a) * 3.6f;
					p.vy = (float) Math.sin(a) * 0.6f;
				}
			}
			p.max = 24 + R.nextInt(20);
			p.color = color;
			p.size = 2 + R.nextInt(3);
			PREVIEW.add(p);
		}
	}

	public static void drawPreview(DrawContext c) {
		long now = Util.getMeasuringTimeMs();
		if (now - lastStep >= 50) {
			lastStep = now;
			Iterator<PP> it = PREVIEW.iterator();
			while (it.hasNext()) {
				PP p = it.next();
				p.x += p.vx;
				p.y += p.vy;
				p.vx *= 0.95f;
				p.vy *= 0.95f;
				if (++p.life >= p.max) it.remove();
			}
		}
		int scol = Config.get().shockColor & 0xFFFFFF;
		PRINGS.removeIf(r -> now > (long) r[3] + (long) r[4]);
		for (float[] r : PRINGS) {
			if (now < (long) r[3]) continue;
			float t = Math.min(1f, (now - r[3]) / r[4]);
			double rad = r[2] * (1 - Math.pow(1 - t, 2.2));
			float a = (float) Math.min(1, t * 6) * (float) Math.pow(1 - t, 1.2);
			double[] prev = null;
			int ps = (int) Math.max(10, Math.min(96, rad * 4.2 / Math.max(3.0, r[5] * 3.5)));
			for (int i = 0; i <= ps; i++) {
				double ang = Math.PI * 2 * i / ps;
				double[] q = {r[0] + Math.cos(ang) * rad, r[1] + Math.sin(ang) * rad * 0.3};
				if (prev != null) smooth(c, prev[0], prev[1], q[0], q[1], r[5], argb(0xFF000000 | scol, a));
				prev = q;
			}
		}
		for (PP p : PREVIEW) {
			int a = (int) (255 * (1f - (float) p.life / p.max));
			int col = (Math.max(0, Math.min(255, a)) << 24) | (p.color & 0xFFFFFF);
			int s = (int) p.size;
			c.fill((int) p.x, (int) p.y, (int) p.x + s, (int) p.y + s, col);
		}
	}
}
