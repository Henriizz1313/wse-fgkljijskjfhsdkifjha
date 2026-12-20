package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/**
 * Vögel, Raben oder Möwen, die am eigenen Himmel kreisen und vorbeiziehen. Sie werden als weiche Silhouetten
 * mit Flügelschlag gezeichnet und verschwinden hinter Blöcken (Sichtprüfung alle paar Ticks).
 */
public final class SkyBirds {
	private SkyBirds() {
	}

	private static final int N = 14;
	private static final boolean[] VISIBLE = new boolean[N];
	private static long lastCheck;

	/** 0 = keine, 1 = Vögel, 2 = Raben, 3 = Möwen. */
	public static int kind() {
		Config cf = Config.get();
		if (!cf.skyBirds || cf.sky == null || cf.sky.isEmpty() || cf.sky.startsWith(SkyBox.CUSTOM)) return 0;
		Integer k = SkyMore.S.BIRDS.get(cf.sky);
		if (k != null) return k;
		for (SkyPresets.Preset p : SkyPresets.ALL) if (p.name().equals(cf.sky)) return p.night() ? 0 : 1;
		return 0;
	}

	private static float hash(int i, int salt) {
		int h = i * 73856093 ^ salt * 19349663;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return (h & 0xFFFFFF) / (float) 0xFFFFFF;
	}

	/** Position eines Vogels in der Welt (relativ zum Spieler, kreist langsam). */
	private static double[] pos(int i, double t, Vec3d center, int kind) {
		int flock = i % 3;
		double r = 70 + hash(flock, 1) * 60 + hash(i, 2) * 8;
		double speed = (0.035 + hash(flock, 3) * 0.03) * (hash(flock, 4) < 0.5 ? -1 : 1) * (kind == 2 ? 0.8 : 1);
		double a = hash(flock, 5) * Math.PI * 2 + t * speed + hash(i, 6) * 0.12;
		double hgt = 30 + hash(flock, 7) * 35 + Math.sin(t * 0.3 + i) * 2 + hash(i, 8) * 5;
		// Abstand innerhalb des Schwarms (V-Form)
		double off = (i / 3 - 2) * 2.2;
		double ox = Math.cos(a + Math.PI / 2) * off * 0.6, oz = Math.sin(a + Math.PI / 2) * off * 0.6;
		double back = Math.abs(i / 3 - 2) * 1.8;
		return new double[]{center.x + Math.cos(a) * r + ox - Math.cos(a + Math.signum(speed) * Math.PI / 2) * back,
			center.y + hgt, center.z + Math.sin(a) * r + oz - Math.sin(a + Math.signum(speed) * Math.PI / 2) * back, a, Math.signum(speed)};
	}

	public static void render(DrawContext c, float partial) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null || mc.options.hudHidden) return;
		int kind = kind();
		if (kind == 0) return;
		double t = Util.getMeasuringTimeMs() / 1000.0;
		var camObj = mc.gameRenderer.getCamera();
		Vec3d cam = camObj.getCameraPos();
		Vec3d center = mc.player.getLerpedPos(partial);
		double yaw = Math.toRadians(camObj.getYaw()), pitch = Math.toRadians(camObj.getPitch());
		double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
		double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
		double ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
		int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
		double tanV = Math.tan(Math.toRadians(mc.options.getFov().getValue()) / 2.0), tanH = tanV * w / (double) h;
		long now = Util.getMeasuringTimeMs();
		boolean check = now - lastCheck > 250;
		if (check) lastCheck = now;
		int count = kind == 2 ? 9 : N;
		for (int i = 0; i < count; i++) {
			double[] p = pos(i, t, center, kind);
			double dx = p[0] - cam.x, dy = p[1] - cam.y, dz = p[2] - cam.z;
			if (check) {
				// sichtbar, wenn auf dem Weg dorthin (bis 48 Blöcke) kein Block im Weg ist
				double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
				double k = Math.min(1, 48 / len);
				Vec3d end = cam.add(dx * k, dy * k, dz * k);
				VISIBLE[i] = mc.world.raycast(new RaycastContext(cam, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player)).getType() == HitResult.Type.MISS;
			}
			if (!VISIBLE[i]) continue;
			double zc = dx * fx + dy * fy + dz * fz;
			if (zc < 1) continue;
			double xc = dx * rx + dz * rz, yc = dx * ux + dy * uy + dz * uz;
			float sx = (float) (w / 2.0 + xc / (zc * tanH) * w / 2.0), sy = (float) (h / 2.0 - yc / (zc * tanV) * h / 2.0);
			if (sx < -40 || sx > w + 40 || sy < -40 || sy > h + 40) continue;
			float size = (float) ((kind == 2 ? 1.6 : kind == 3 ? 1.4 : 0.9) / (zc * tanV) * h * 0.5);
			size = Math.max(2.2f, Math.min(28f, size));
			// Flugrichtung auf dem Bildschirm
			double a = p[3] + p[4] * Math.PI / 2;
			double vx = Math.cos(a), vz = Math.sin(a);
			double sxv = vx * rx + vz * rz;
			float dir = sxv >= 0 ? 1 : -1;
			double flapSpeed = kind == 2 ? 5 : kind == 3 ? 4 : 9;
			boolean glide = Math.sin(t * 0.4 + i * 1.7) > (kind == 3 ? 0.0 : 0.5);
			float flap = glide ? 0.15f : (float) Math.sin(t * flapSpeed + i * 1.3);
			int col = kind == 2 ? 0xFF3A3C42 : kind == 3 ? 0xFFE8ECF0 : 0xFF202226;
			bird(c, sx, sy, size, flap, dir, col, kind);
		}
	}

	/** Vogel als weiche Silhouette: zwei geknickte Flügel und ein kleiner Körper. */
	private static void bird(DrawContext c, float x, float y, float s, float flap, float dir, int col, int kind) {
		float th = Math.max(0.8f, s * (kind == 2 ? 0.16f : 0.11f));
		float span = s * (kind == 3 ? 1.25f : 1f);
		float lift = flap * s * 0.45f;
		for (int side = -1; side <= 1; side += 2) {
			float ex = x + side * span * 0.42f, ey = y - lift - s * 0.08f;
			float tx = x + side * span, ty = y - lift * 0.4f + s * (kind == 3 ? 0.05f : 0.18f);
			line(c, x, y, ex, ey, th, col);
			line(c, ex, ey, tx, ty, th * 0.75f, col);
		}
		// Körper und Kopf
		line(c, x - dir * s * 0.22f, y + s * 0.03f, x + dir * s * 0.2f, y - s * 0.02f, th * (kind == 2 ? 1.6f : 1.3f), col);
		if (kind == 2) line(c, x - dir * s * 0.22f, y + s * 0.03f, x - dir * s * 0.38f, y + s * 0.1f, th * 1.4f, col);
	}

	private static void line(DrawContext c, double x0, double y0, double x1, double y1, float th, int col) {
		double dx = x1 - x0, dy = y1 - y0, len = Math.sqrt(dx * dx + dy * dy);
		if (len < 0.05) return;
		var m = c.getMatrices();
		m.pushMatrix();
		m.translate((float) x0, (float) y0);
		m.rotate((float) Math.atan2(dy, dx));
		m.translate(-th / 2f, -th / 2f);
		m.scale((float) (len + th) / 16f, th / 16f);
		c.fill(0, 0, 16, 16, col);
		m.popMatrix();
	}
}
