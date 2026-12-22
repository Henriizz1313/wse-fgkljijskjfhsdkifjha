package net.henrysmod;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;

/**
 * Arena-Wetter: Teilchen rund um den Spieler, nur Optik. Jedes Teilchen hat einen festen Weg durch die Welt; der Ausschnitt um die
 * Kamera wiederholt sich, dadurch muss nichts gespeichert werden.
 */
public final class ArenaWeather {
	public static final String[] NAMES = {"Aus", "Glut", "Blüten", "Schnee", "Glühwürmchen", "Sternschnuppen", "Herbstlaub", "Blutmond", "Asche", "Seifenblasen", "Federn", "Herzen"};
	/** Anzahl, Steigen (+) oder Fallen (-) in Blöcken pro Sekunde, Wind, Schlenkern, Grundfarbe. */
	private static final float[][] MOVE = {{0, 0, 0, 0}, {260, 0.75f, 0.35f, 0.35f}, {330, -0.55f, 0.55f, 0.55f}, {620, -1.15f, 0.25f, 0.30f}, {190, 0.06f, 0.05f, 1.1f},
		{200, -0.10f, 0.05f, 0.25f}, {240, -0.75f, 0.6f, 0.75f}, {240, 0.35f, 0.15f, 0.4f}, {420, -0.35f, 0.3f, 0.3f}, {130, 0.40f, 0.15f, 0.5f}, {170, -0.40f, 0.2f, 0.7f}, {150, 0.45f, 0.08f, 0.35f}};
	private static final int[] COLORS = {0, 0xFFFF8A2A, 0xFFFFA8CE, 0xFFFFFFFF, 0xFFE6FF5A, 0xFFBFD4FF, 0xFFE8742A, 0xFFFF2A3D, 0xFFB8B4B4, 0xFFBFEFFF, 0xFFFFFFFF, 0xFFFF5C8A};

	public interface Roof {
		boolean under(float x, float y, float z);
	}

	private ArenaWeather() {
	}

	public static void render(WorldRenderContext ctx) {
		Config cfg = Config.get();
		MinecraftClient mc = MinecraftClient.getInstance();
		if (cfg.awStyle <= 0 || cfg.awStyle >= NAMES.length || mc.world == null || !Config.on("weather")) return;
		Vec3d cp = mc.gameRenderer.getCamera().getCameraPos();
		double t = (Util.getMeasuringTimeMs() % 36_000_000L) / 1000.0;
		int col = color(cfg.awStyle);
		HitFx.Draw d = new HitFx.Draw(HitFx.camAxes(), 1.8f, col, col, alpha(), Math.max(0.1f, Math.min(2.5f, cfg.awAmount)), 4711);
		Roof roof = cfg.awOutside ? (x, y, z) -> {
			int bx = MathHelper.floor(cp.x + x), bz = MathHelper.floor(cp.z + z);
			return cp.y + y < mc.world.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz) - 0.1;
		} : null;
		paint(d, cfg.awStyle, cp.x, cp.y, cp.z, 9.5f, 6, t, cfg.awSize * 1.25f, cfg.awSpeed, roof, false);
		d.world(ctx, ctx.matrices(), 0, 0, 0, 1, 0, 1);
	}

	private static float alpha() {
		return Math.max(0.1f, Math.min(1, Config.get().awAlpha));
	}

	private static int color(int style) {
		int own = Config.get().awColor;
		return own != 0 ? 0xFF000000 | own : COLORS[style];
	}

	/** Zeichenfläche fürs Menü. */
	public static HitFx.Draw menu(int style, float density) {
		int c = color(style);
		return HitFx.flat(c, c, alpha(), density, 4711);
	}

	private static float wrap(double v, float r) {
		double k = v % (2 * r);
		return (float) (k < 0 ? k + 2 * r : k) - r;
	}

	private static int hue(int c, float a, float b, float k) {
		return Config.get().awColor != 0 ? HitFx.mix(c, k < 0.5f ? 0xFFFFFFFF : 0xFF000000, Math.abs(k - 0.5f) * 0.6f) : 0xFF000000 | java.awt.Color.HSBtoRGB(a + (b - a) * k, 0.85f, 1f - 0.25f * k);
	}

	/** Kasten mit halber Breite rad und halber Höhe up um die Kamera. */
	public static void paint(HitFx.Draw d, int style, double cx, double cy, double cz, float rad, float up, double t, float size, float speed, Roof roof, boolean flat) {
		float[] mv = MOVE[style];
		int n = d.n((int) mv[0]), col = d.c1;
		t *= Math.max(0.1f, speed);
		for (int i = 0; i < n; i++) {
			float r1 = d.r(i, 1), r2 = d.r(i, 2), r3 = d.r(i, 3), r4 = d.r(i, 4), r5 = d.r(i, 5), pace = 0.7f + 0.6f * r4;
			double ph = t * (0.6 + 0.8 * r5) + i * 1.7;
			float sw = mv[3];
			float x = wrap(r1 * 2 * rad + mv[2] * t * pace + Math.sin(ph) * sw - cx, rad);
			float y = wrap(r2 * 2 * up + mv[1] * t * pace + Math.sin(ph * 0.8 + 2) * sw * 0.3 - cy, up);
			float z = wrap(r3 * 2 * rad + mv[2] * 0.4 * t * pace + Math.cos(ph * 0.9) * sw - cz, rad);
			float dist = (float) Math.sqrt(x * x + z * z + y * y);
			// weich an den Rändern des Kastens und direkt vor den Augen
			float a = Math.min(1, (1 - Math.abs(x) / rad) * 5) * Math.min(1, (1 - Math.abs(y) / up) * 4) * (flat ? 1 : Math.min(1, (1 - Math.abs(z) / rad) * 5) * Math.max(0, Math.min(1, (dist - 0.8f) / 1.2f)));
			if (a <= 0.02f || roof != null && roof.under(x, y, z)) continue;
			float s = size * (0.75f + 0.5f * r5), rot = (float) (ph * 0.9 + r1 * 6);
			// flache Teile drehen sich in der Luft: mal schmal, mal breit
			float turn = 0.35f + 0.65f * (float) Math.abs(Math.sin(ph * 1.3));
			switch (style) {
				case 1 -> {
					float fl = 0.55f + 0.45f * (float) Math.sin(t * 7 + i * 2.3);
					int ember = HitFx.mix(col, r1 < 0.4f ? 0xFFFFD25A : 0xFFFF3A1A, 0.55f * r2);
					// fester Kern, damit die Funken auch am Tag zu sehen sind
					d.sprite(HitFx.ORB, x, y, z, 0.034f * s, 0, ember, a * fl);
					d.light(x, y, z, 0.045f * s, ember, a * fl);
				}
				case 2 -> {
					boolean whole = i % 7 == 0;
					d.sprite(whole ? HitFx.BLOSSOM : HitFx.PETAL, x, y, z, (whole ? 0.13f : 0.10f) * s, (whole ? 0.13f : 0.10f) * s * turn, rot, HitFx.mix(col, 0xFFFFFFFF, 0.45f * r2), a * 0.95f);
				}
				case 3 -> {
					if (i % 4 == 0) d.sprite(HitFx.FLAKE, x, y, z, 0.085f * s, rot, col, a * 0.95f);
					else d.sprite(HitFx.ORB, x, y, z, 0.034f * s, 0, col, a * 0.9f);
				}
				case 4 -> {
					float b = (float) Math.sin(t * (0.9 + r4) + i * 2.4);
					b = Math.max(0, b);
					d.light(x, y, z, 0.055f * s, col, a * Math.min(1, b * 1.4f));
				}
				case 5 -> d.sprite(i % 3 == 0 ? HitFx.STAR : HitFx.ORB, x, y, z, (i % 3 == 0 ? 0.07f : 0.022f) * s, rot * 0.3f, HitFx.mix(col, 0xFFFFFFFF, r2), a * (0.45f + 0.55f * (float) Math.sin(t * 3 + i * 2.2)));
				case 6 -> d.sprite(HitFx.LEAF, x, y, z, 0.13f * s, 0.13f * s * turn, rot, hue(col, 0.0f, 0.13f, r2), a);
				case 7 -> d.light(x, y, z, 0.026f * s, col, a * (0.5f + 0.4f * (float) Math.sin(t * 2 + i)));
				case 8 -> {
					if (i % 9 == 0) d.light(x, y, z, 0.022f * s, 0xFFFF6A2A, a * (0.5f + 0.5f * (float) Math.sin(t * 6 + i)));
					else d.sprite(i % 2 == 0 ? HitFx.PETAL : HitFx.ORB, x, y, z, 0.045f * s, 0.045f * s * turn, rot, HitFx.mix(col, 0xFF3A3838, r2), a * 0.85f);
				}
				case 9 -> d.sprite(HitFx.BUBBLE, x, y, z, (0.09f + 0.12f * r1) * s, 0, HitFx.mix(col, 0xFFFFC8F4, r2), a * 0.85f);
				case 10 -> d.sprite(HitFx.FEATHER, x, y, z, 0.16f * s, (float) Math.sin(ph * 1.2) * 0.9f + r1 * 6, col, a * 0.9f);
				default -> d.sprite(HitFx.HEART, x, y, z, 0.085f * s * (1 + 0.12f * (float) Math.sin(t * 5 + i)), (float) Math.sin(ph) * 0.3f, HitFx.mix(col, 0xFFFFFFFF, 0.35f * r2), a * 0.9f);
			}
		}
		if (style == 5) meteors(d, t, size, flat, rad, up);
		if (style == 7) moon(d, t, flat, rad, up, col);
	}

	private static void meteors(HitFx.Draw d, double t, float size, boolean flat, float rad, float up) {
		for (int i = 0; i < (flat ? 5 : 14); i++) {
			double ph = t / 2.6 + i * 0.37;
			int run = (int) Math.floor(ph), id = 900 + i * 31 + run * 7 % 5000;
			float f = (float) (ph - run) / 0.42f;
			if (f >= 1) continue;
			float x, y, z, dx, dy, dz, w;
			if (flat) {
				x = (d.r(id, 1) * 1.4f - 0.2f) * rad;
				y = (0.35f + 0.65f * d.r(id, 2)) * up;
				z = 0;
				dx = -rad * 0.6f;
				dy = -up * 0.55f;
				dz = 0;
				w = 0.05f;
			} else {
				double ang = d.r(id, 1) * Math.PI * 2;
				x = (float) Math.cos(ang) * 46;
				z = (float) Math.sin(ang) * 46;
				y = 18 + 24 * d.r(id, 2);
				double run2 = ang + Math.PI / 2 * (d.r(id, 3) < 0.5f ? -1 : 1);
				dx = (float) Math.cos(run2) * 22;
				dz = (float) Math.sin(run2) * 22;
				dy = -11;
				w = 0.32f;
			}
			w *= size;
			float hx = x + dx * f, hy = y + dy * f, hz = z + dz * f, a = (float) Math.sin(Math.PI * Math.min(1, f)), l = 0.45f;
			d.ray(hx, hy, hz, hx - dx * l, hy - dy * l, hz - dz * l, w, d.c1, a, 0);
			d.sprite(HitFx.FLARE, hx, hy, hz, w * 6, 0, 0xFFFFFFFF, a);
		}
	}

	private static void moon(HitFx.Draw d, double t, boolean flat, float rad, float up, int col) {
		float x = flat ? rad * 0.5f : 30, y = flat ? up * 0.45f : 26, z = flat ? 0 : 34, s = flat ? up * 0.36f : 7.5f, p = 1 + 0.04f * (float) Math.sin(t * 1.1);
		d.sprite(HitFx.GLOW, x, y, z, s * 3.4f * p, 0, col, 0.45f);
		d.sprite(HitFx.GLOW, x, y, z, s * 2.1f * p, 0, col, 0.75f);
		d.sprite(HitFx.ORB, x, y, z, s * 2.35f, 0, HitFx.mix(col, 0xFF50000A, 0.45f), 1);
		d.sprite(HitFx.BUBBLE, x, y, z, s, 0, HitFx.mix(col, 0xFFFFB0A0, 0.6f), 0.9f);
		float[][] cr = {{-0.35f, 0.25f, 0.20f}, {0.28f, 0.38f, 0.13f}, {0.10f, -0.20f, 0.26f}, {-0.30f, -0.42f, 0.12f}, {0.52f, -0.08f, 0.10f}};
		for (float[] k : cr) {
			float[] q = d.at(x, y, z, k[0] * s, k[1] * s);
			d.sprite(HitFx.ORB, q[0], q[1], q[2], k[2] * s * 2, 0, HitFx.mix(col, 0xFF30000A, 0.75f), 0.7f);
		}
	}
}
