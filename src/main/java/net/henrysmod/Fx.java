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

	/** kind: 0 = Quadrat mit Glow, 1 = Funken-Kreuz, 2 = Herz */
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

	/** Zeichnet alle Partikel als 2D-Overlay (Projektion der Weltposition auf den Bildschirm). */
	public static void render(DrawContext c) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (PARTS.isEmpty() || mc.player == null) return;
		float partial = Math.min(1f, (Util.getMeasuringTimeMs() - lastTickMs) / 50f);
		Vec3d cam = mc.player.getCameraPosVec(partial);
		double yaw = Math.toRadians(mc.player.getYaw(partial));
		double pitch = Math.toRadians(mc.player.getPitch(partial));
		double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		// up = right x forward (right hat y = 0)
		double ux = -0.0 * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - 0.0 * fx;
		int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
		double tanV = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0);
		double tanH = tanV * w / (double) h;
		for (P p : PARTS) {
			double dx = p.x + p.vx * partial - cam.x, dy = p.y + p.vy * partial - cam.y, dz = p.z + p.vz * partial - cam.z;
			double zc = dx * fx + dy * fy + dz * fz;
			if (zc < 0.3) continue;
			double xc = dx * rx + dz * rz;
			double yc = dx * ux + dy * uy + dz * uz;
			int sx = (int) (w / 2.0 + xc / (zc * tanH) * w / 2.0);
			int sy = (int) (h / 2.0 - yc / (zc * tanV) * h / 2.0);
			if (sx < -50 || sx > w + 50 || sy < -50 || sy > h + 50) continue;
			float t = (p.age + partial) / p.life;
			float size = (float) (p.s.size() / (zc * tanV) * h / 2.0);
			size = Math.max(1.5f, Math.min(90f, size));
			float fxa = Math.max(0.05f, Math.min(1f, Config.get().fxAlpha));
			int a = (int) (((p.s.color() >>> 24) / 255f) * 255 * (1f - t * t) * fxa);
			int col = ((Math.max(0, Math.min(255, a))) << 24) | (p.s.color() & 0xFFFFFF);
			int glow = ((Math.max(0, Math.min(255, a / 4))) << 24) | (p.s.color() & 0xFFFFFF);
			int half = Math.max(1, Math.round(size / 2));
			switch (p.s.kind()) {
				case 1 -> {
					c.fill(sx - half * 2, sy, sx + half * 2, sy + 1, col);
					c.fill(sx, sy - half * 2, sx + 1, sy + half * 2, col);
					c.fill(sx - half, sy - half, sx + half, sy + half, col);
					c.fill(sx - half * 2, sy - half * 2, sx + half * 2, sy + half * 2, glow);
				}
				case 2 -> heart(c, sx, sy, Math.max(1, Math.round(size / 4)), col);
				default -> {
					c.fill(sx - half - 2, sy - half - 2, sx + half + 2, sy + half + 2, glow);
					c.fill(sx - half, sy - half, sx + half, sy + half, col);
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
			if (PARTS.size() > 3500) return;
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

	/** Saubere, weiße Druckwelle am Boden. */
	private static void shockEffect(Ctx c) {
		Style ring = st(0xFFFFFFFF, 0.11f, 6, 0f, 0);
		Style soft = st(0x66FFFFFF, 0.22f, 6, 0f, 0);
		for (int t = 0; t < 12; t++) {
			final int tt = t;
			c.later(t, () -> {
				double r = 0.5 + tt * 0.36;
				int n = 36 + tt * 8;
				for (int i = 0; i < n; i++) {
					double ang = Math.PI * 2 * i / n;
					double x = c.x + Math.cos(ang) * r, z = c.z + Math.sin(ang) * r;
					c.p(ring, x, c.y + 0.06, z, 0, 0, 0);
					if (i % 2 == 0) c.p(soft, x, c.y + 0.06, z, 0, 0, 0);
				}
			});
		}
	}

	/** Blitz wie in Minecraft: grelle weiß-blaue Zickzack-Linie von oben, mit Ästen. Kein Sound. */
	private static void boltEffect(Ctx c) {
		Style core = st(0xFFFFFFFF, 0.14f, 9, 0f, 0);
		Style mid = st(0xCCD8D8FF, 0.30f, 9, 0f, 0);
		Style glow = st(0x55A0A0FF, 0.62f, 9, 0f, 0);
		bolt(c, c.x, c.y + 26, c.z, c.x, c.y, c.z, core, mid, glow, 0.8, 1);
		for (int b = 0; b < 3; b++) {
			double yy = c.y + 4 + R.nextDouble() * 18;
			double bx = c.x + (R.nextDouble() - 0.5) * 2, bz = c.z + (R.nextDouble() - 0.5) * 2;
			bolt(c, bx, yy, bz, bx + (R.nextDouble() - 0.5) * 6, yy - 5 - R.nextDouble() * 5, bz + (R.nextDouble() - 0.5) * 6, core, mid, glow, 0.5, 0);
		}
		c.ring(glow, 0.6, 14, 0.1, 0.18, 0.0);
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

	public static void spawnPreview(Def d, float cx, float feetY, float h, float mult) {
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
		for (PP p : PREVIEW) {
			int a = (int) (255 * (1f - (float) p.life / p.max));
			int col = (Math.max(0, Math.min(255, a)) << 24) | (p.color & 0xFFFFFF);
			int s = (int) p.size;
			c.fill((int) p.x, (int) p.y, (int) p.x + s, (int) p.y + s, col);
		}
	}
}
