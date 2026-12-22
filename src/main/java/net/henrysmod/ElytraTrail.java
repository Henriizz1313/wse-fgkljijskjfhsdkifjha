package net.henrysmod;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.henrysmod.gui.Quads;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Elytra-Spuren: leuchtende Bänder an beiden Flügelspitzen und Tempo-Linien am Bildschirmrand. */
public final class ElytraTrail {
	public static final String[] NAMES = {"Neonband", "Feuer", "Sternschnuppe", "Polarlicht", "Rauch", "Regenbogen"};
	private static final int[][] COLORS = {{0xFF20E6FF, 0xFFFF3DD2}, {0xFFFFC23D, 0xFFFF3A1A}, {0xFFFFFFFF, 0xFF7FA8FF}, {0xFF3DFFA0, 0xFF9B5CFF}, {0xFFF2F4FA, 0xFFB4BCCC}, {0xFFFF5C5C, 0xFF5C8CFF}};
	private static final long STEP = 40;

	private record P(double lx, double ly, double lz, double rx, double ry, double rz, long time, int id) {}

	private static final class Track {
		final List<P> pts = new ArrayList<>();
		P head;
		long seen;
		int n;
	}

	private static final Map<Integer, Track> TRACKS = new HashMap<>();

	private ElytraTrail() {
	}

	public static void render(WorldRenderContext ctx) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!Config.on("elytra") || mc.world == null || mc.player == null) {
			TRACKS.clear();
			return;
		}
		Config cfg = Config.get();
		long now = Util.getMeasuringTimeMs(), life = (long) (Math.max(0.3f, cfg.etLen) * 1000);
		float td = mc.getRenderTickCounter().getTickProgress(false);
		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			if (!p.isGliding() || p.isInvisible() || p != mc.player && (!cfg.etOthers || p.squaredDistanceTo(mc.player) > 128 * 128)) continue;
			Track t = TRACKS.computeIfAbsent(p.getId(), k -> new Track());
			// nach einer Pause oder einem Teleport neu anfangen
			P h = tips(p, td, now, t.n);
			if (now - t.seen > 400 || t.head != null && Math.abs(t.head.lx - h.lx) + Math.abs(t.head.ly - h.ly) + Math.abs(t.head.lz - h.lz) > 24) t.pts.clear();
			t.seen = now;
			t.head = h;
			if (t.pts.isEmpty() || now - t.pts.getLast().time >= STEP) {
				t.pts.add(h);
				t.n++;
			}
		}
		if (TRACKS.isEmpty()) return;
		Vec3d cp = mc.gameRenderer.getCamera().getCameraPos();
		float[] cam = HitFx.camAxes();
		TRACKS.entrySet().removeIf(e -> {
			Track t = e.getValue();
			t.pts.removeIf(q -> now - q.time > life);
			return t.pts.isEmpty();
		});
		for (Map.Entry<Integer, Track> e : TRACKS.entrySet()) {
			// die eigene Spur läuft hinter dir: in der Ich-Ansicht würde sie nur stören
			if (e.getKey() == mc.player.getId() && mc.options.getPerspective().isFirstPerson()) continue;
			Track t = e.getValue();
			boolean live = now - t.seen < 60;
			int n = t.pts.size() + (live ? 1 : 0);
			float[][] l = new float[n][], r = new float[n][];
			for (int i = 0; i < n; i++) {
				P q = live && i == 0 ? t.head : t.pts.get(n - 1 - i);
				float age = Math.min(1, (now - q.time) / (float) life);
				l[i] = new float[]{(float) (q.lx - cp.x), (float) (q.ly - cp.y), (float) (q.lz - cp.z), age, q.id};
				r[i] = new float[]{(float) (q.rx - cp.x), (float) (q.ry - cp.y), (float) (q.rz - cp.z), age, q.id};
			}
			HitFx.Draw d = new HitFx.Draw(cam, 1.8f, color(0), color(1), Math.max(0.1f, Math.min(1, cfg.etAlpha)), 1, 77);
			paint(d, cfg.etStyle, l, 0, now / 1000f % 1000, cfg.etWidth, live, false);
			paint(d, cfg.etStyle, r, 5000, now / 1000f % 1000, cfg.etWidth, live, false);
			d.world(ctx, ctx.matrices(), 0, 0, 0, 1, 0, 1);
		}
	}

	private static int color(int k) {
		Config c = Config.get();
		return color(c.etStyle, k, c.etColor);
	}

	private static int color(int style, int k, int own) {
		if (own != 0) return k == 0 ? HitFx.mix(0xFF000000 | own, 0xFFFFFFFF, 0.25f) : 0xFF000000 | own;
		return COLORS[Math.max(0, Math.min(COLORS.length - 1, style))][k];
	}

	/** Zeichenfläche für die Vorschau im Menü. */
	public static HitFx.Draw menu(int style) {
		Config c = Config.get();
		return HitFx.flat(color(style, 0, c.etColor), color(style, 1, c.etColor), Math.max(0.1f, Math.min(1, c.etAlpha)), 1, 77);
	}

	/** Flügelspitzen: beim Gleiten liegt der Körper in Blickrichtung, die Flügel stehen zu beiden Seiten ab. */
	private static P tips(AbstractClientPlayerEntity p, float td, long now, int id) {
		Vec3d pos = p.getLerpedPos(td), look = p.getRotationVec(td);
		double yaw = Math.toRadians(p.getYaw(td)), rx = -Math.cos(yaw), rz = -Math.sin(yaw), k = p.getScale();
		double ux = -rz * look.y, uy = rz * look.x - rx * look.z, uz = rx * look.y;
		// Flügelwinkel aus dem Spiel: im Sturzflug legen sich die Flügel an
		double open = Math.min(1.6, Math.abs(p.elytraFlightController.leftWingRoll(td)));
		double f = (0.9 - 0.75 * Math.cos(open)) * k, w = (0.3 + 1.06 * Math.sin(open)) * k, u = (0.3 + 0.32 * Math.sin(open)) * k;
		double cx = pos.x + look.x * f + ux * u, cy = pos.y + look.y * f + uy * u, cz = pos.z + look.z * f + uz * u;
		return new P(cx - rx * w, cy, cz - rz * w, cx + rx * w, cy, cz + rz * w, now, id);
	}

	/** Eine Spur; Punkte vom Flügel nach hinten: x, y, z, Alter 0..1, laufende Nummer. */
	public static void paint(HitFx.Draw d, int style, float[][] p, int seed, float t, float w, boolean live, boolean flat) {
		if (p.length < 2) return;
		int a = d.c1, b = d.c2;
		switch (style) {
			case 1 -> {
				d.ribbon(p, 0.30f * w, b, b, 0.5f, flat);
				d.ribbon(p, 0.10f * w, 0xFFFFF0B0, a, 0.9f, flat);
				for (float[] q : p) {
					int id = seed + (int) q[4];
					float age = q[3], up = age * (0.5f + 0.7f * d.r(id, 1)) * w, sx = (d.r(id, 2) - 0.5f) * age * 0.9f * w, sz = (d.r(id, 3) - 0.5f) * age * 0.9f * w;
					float s = (0.16f + 0.16f * d.r(id, 4)) * w * (0.5f + 1.8f * age * (1.3f - age));
					d.sprite(HitFx.FLAME, q[0] + sx, q[1] + up, q[2] + (flat ? 0 : sz), s, s * 1.3f, (float) Math.sin(t * 6 + id) * 0.25f, HitFx.mix(a, b, Math.min(1, age * 1.6f)), (1 - age) * 0.9f);
					if (id % 2 == 0) d.light(q[0] - sx * 1.4f, q[1] + up * 1.7f, q[2] - (flat ? 0 : sz), 0.028f * w, a, (1 - age) * 0.9f);
				}
			}
			case 2 -> {
				d.ribbon(p, 0.34f * w, b, b, 0.28f, flat);
				d.ribbon(p, 0.07f * w, a, a, 1f, flat);
				for (float[] q : p) {
					int id = seed + (int) q[4];
					float age = q[3], tw = 0.5f + 0.5f * (float) Math.sin(t * 11 + id * 2.1f), r = (0.1f + 0.5f * age) * w;
					d.sprite(HitFx.STAR, q[0] + (d.r(id, 2) - 0.5f) * r * 2, q[1] + (d.r(id, 1) - 0.7f) * r * 2, q[2] + (flat ? 0 : (d.r(id, 3) - 0.5f) * r * 2), (0.05f + 0.07f * d.r(id, 5)) * w, d.r(id, 6) * 6, HitFx.mix(a, b, d.r(id, 7)), (1 - age) * tw);
				}
				if (live) {
					d.sprite(HitFx.GLOW, p[0][0], p[0][1], p[0][2], 0.5f * w, 0, b, 0.7f);
					d.sprite(HitFx.FLARE, p[0][0], p[0][1], p[0][2], 0.42f * w, t * 1.5f, a, 0.95f);
				}
			}
			case 3 -> {
				d.curtain(p, 1.5f * w, a, b, 0.5f);
				d.ribbon(p, 0.12f * w, HitFx.mix(a, 0xFFFFFFFF, 0.5f), a, 0.9f, flat);
				for (float[] q : p) if ((int) q[4] % 3 == 0) {
					int id = seed + (int) q[4];
					d.light(q[0], q[1] + (0.3f + 1.1f * d.r(id, 1)) * w, q[2], 0.022f * w, b, (1 - q[3]) * (0.5f + 0.5f * (float) Math.sin(t * 5 + id)));
				}
			}
			case 4 -> {
				d.ribbon(p, 0.12f * w, a, b, 0.55f, flat);
				for (float[] q : p) {
					int id = seed + (int) q[4];
					float age = q[3], s = (0.12f + 0.62f * (float) Math.sqrt(age)) * w;
					d.sprite(HitFx.SMOKE, q[0] + (d.r(id, 2) - 0.5f) * age * 0.5f, q[1] + age * 0.35f * d.r(id, 1), q[2], s, d.r(id, 3) * 6 + age, HitFx.mix(a, b, age), 0.42f * (1 - age) * Math.min(1, age * 12 + 0.2f));
				}
			}
			case 5 -> {
				for (int k = 0; k < 6; k++) {
					float[][] q = new float[p.length][];
					for (int i = 0; i < q.length; i++) q[i] = new float[]{p[i][0], p[i][1] + (2.5f - k) * 0.085f * w, p[i][2], p[i][3], p[i][4]};
					int c = 0xFF000000 | java.awt.Color.HSBtoRGB(new float[]{0, 0.08f, 0.15f, 0.36f, 0.56f, 0.78f}[k], 0.72f, 1f);
					d.ribbon(q, 0.075f * w, c, c, 0.85f, flat);
				}
			}
			default -> {
				d.ribbon(p, 0.42f * w, a, b, 0.30f, flat);
				d.ribbon(p, 0.17f * w, a, b, 0.85f, flat);
				d.ribbon(p, 0.055f * w, 0xFFFFFFFF, HitFx.mix(b, 0xFFFFFFFF, 0.6f), 1f, flat);
			}
		}
	}

	// ================================================================ Tempo-Linien

	private static float power;
	private static long hudTime;

	public static void hud(DrawContext c) {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		float want = 0;
		if (mc.player != null && mc.player.isGliding() && cfg.etLines && Config.on("elytra") && !mc.options.hudHidden)
			want = Math.max(0, Math.min(1, ((float) mc.player.getVelocity().length() - 0.55f) / 1.1f));
		long now = Util.getMeasuringTimeMs();
		power += (want - power) * (1 - (float) Math.exp(-Math.min(200, now - hudTime) / 220.0));
		hudTime = now;
		if (power < 0.02f) return;
		lines(c, 0, 0, c.getScaledWindowWidth(), c.getScaledWindowHeight(), power * cfg.etLineAmount, Util.getMeasuringTimeMs() / 1000.0);
	}

	/** Strahlen, die vom Rand nach außen ziehen; die Mitte bleibt frei. */
	public static void lines(DrawContext c, int x, int y, int w, int h, float k, double t) {
		if (k <= 0.01f) return;
		int n = 54, col = Config.get().etColor != 0 ? HitFx.mix(0xFF000000 | Config.get().etColor, 0xFFFFFFFF, 0.55f) : 0xFFFFFFFF;
		Quads q = new Quads(c, HitFx.BEAM);
		float cx = x + w / 2f, cy = y + h / 2f, diag = (float) Math.sqrt(w * w + h * h) / 2;
		for (int i = 0; i < n; i++) {
			double rate = 1.6 + (i * 37 % 17) / 9.0, ph = t * rate + i * 0.618;
			int run = (int) Math.floor(ph);
			float f = (float) (ph - run);
			long seed = (i * 7919L + run * 104729L) * 2654435761L;
			float r1 = (seed >>> 8 & 1023) / 1023f, r2 = (seed >>> 20 & 1023) / 1023f;
			double ang = (i + r1) / n * Math.PI * 2;
			float co = (float) Math.cos(ang), si = (float) Math.sin(ang);
			// bis zum Rand in dieser Richtung
			float edge = Math.min(w / 2f / Math.max(0.001f, Math.abs(co)), h / 2f / Math.max(0.001f, Math.abs(si)));
			float a0 = edge * (0.60f + 0.14f * r2 + 0.24f * f), a1 = a0 + diag * (0.16f + 0.20f * r2);
			float al = k * (float) Math.sin(Math.PI * f) * (0.65f + 0.5f * r1), wd = h / 480f * (3.2f + 4.2f * r2);
			int c1 = Math.round(255 * Math.max(0, Math.min(1, al))) << 24 | col & 0xFFFFFF, c0 = col & 0xFFFFFF | 0x01000000;
			// dunkler Rand, damit die Linien auch vor hellem Himmel zu sehen sind
			float dw = wd * 1.7f;
			int s1 = Math.round(110 * Math.max(0, Math.min(1, al))) << 24 | 0x16243C, s0 = 0x0116243C;
			q.free(cx + co * a0 - si * dw * 0.3f, cy + si * a0 + co * dw * 0.3f, 0, 0.4f, s0, cx + co * a1 - si * dw, cy + si * a1 + co * dw, 0, 0.6f, s1,
				cx + co * a1 + si * dw, cy + si * a1 - co * dw, 1, 0.6f, s1, cx + co * a0 + si * dw * 0.3f, cy + si * a0 - co * dw * 0.3f, 1, 0.4f, s0);
			q.free(cx + co * a0 - si * wd * 0.3f, cy + si * a0 + co * wd * 0.3f, 0, 0.4f, c0, cx + co * a1 - si * wd, cy + si * a1 + co * wd, 0, 0.6f, c1,
				cx + co * a1 + si * wd, cy + si * a1 - co * wd, 1, 0.6f, c1, cx + co * a0 + si * wd * 0.3f, cy + si * a0 - co * wd * 0.3f, 1, 0.4f, c0);
		}
		q.draw();
	}
}
