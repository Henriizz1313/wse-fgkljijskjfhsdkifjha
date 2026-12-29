package net.henrysmod;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.henrysmod.gui.HoloBrowserScreen;
import net.henrysmod.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** Holo-TV, das Pop-out: als Hologramm in der Welt oder als Fenster auf dem Bildschirm. Nur für dich zu sehen. */
public final class Holo {
	/** Klebt am Blick, schwebt um den Spieler herum mit, steht fest in der Welt, flaches Fenster. */
	public static final String[] MODES = {"Vor der Nase", "Schwebt mit", "Fester Platz", "Fenster"};
	public static final int NOSE = 0, FOLLOW = 1, FIXED = 2, WINDOW = 3;
	private static final Identifier WHITE = Identifier.of("henrysmod", "holo_white");
	/** Höhe der Griffleiste im Verhältnis zur halben Höhe des Bilds. */
	private static final float BAR = 0.15f;

	public static boolean shown;
	/** Griffleiste zeigen (Bedien-Modus), 0 bis 1 = Maus darauf. */
	public static float grip = -1;

	private static boolean white;
	// letzte Lage, Mitte relativ zur Kamera
	private static final Vector3f mid = new Vector3f(), right = new Vector3f(), up = new Vector3f(), out = new Vector3f();
	private static float hw, hh;
	private static float yaw, pitch;
	private static long last;
	private static Vec3d pinned;
	private static Object pinWorld;
	// Fenster in Bildschirm-Koordinaten
	private static float wx, wy, ww, wh;

	private Holo() {
	}

	private static boolean active() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return shown && mc.world != null && mc.player != null && Config.on("holo") && !(mc.currentScreen instanceof HoloBrowserScreen);
	}

	public static void show(boolean on) {
		shown = on;
		last = 0;
		if (on && HoloWeb.state == HoloWeb.State.OFF && !Config.get().hoUrl.isEmpty()) HoloWeb.open(Config.get().hoUrl);
	}

	/** Browser hat sich nach langer Pause selbst beendet: wieder anwerfen, sobald das Hologramm zu sehen ist. */
	public static void tick() {
		if (active() && HoloWeb.state == HoloWeb.State.OFF && !Config.get().hoUrl.isEmpty()) HoloWeb.open(Config.get().hoUrl);
	}

	public static void mode(int m) {
		// beim Festsetzen bleibt es genau da, wo es gerade schwebt
		Config c = Config.get();
		if (m == FIXED && c.hoMode != WINDOW && last != 0) pin();
		else pinned = null;
		c.hoMode = m;
		last = 0;
	}

	private static void pin() {
		MinecraftClient mc = MinecraftClient.getInstance();
		pinned = mc.gameRenderer.getCamera().getCameraPos().add(mid.x, mid.y, mid.z);
		pinWorld = mc.world;
	}

	/** Lage aus Mitte und Blickpunkt: das Bild schaut immer genau dorthin. */
	private static void face(Vector3f to, Vector3f upHint) {
		out.set(to).sub(mid);
		if (out.lengthSquared() < 1e-5f) out.set(0, 0, 1);
		out.normalize();
		upHint.cross(out, right);
		if (right.lengthSquared() < 1e-4f) right.set(1, 0, 0);
		right.normalize();
		out.cross(right, up);
	}

	private static void place() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		var cam = mc.gameRenderer.getCamera();
		Vec3d cp = cam.getCameraPos();
		long now = Util.getMeasuringTimeMs();
		float r = HoloWeb.ratio();
		hw = cfg.hoSize * (float) Math.sqrt(r / (16f / 9f)) / 2;
		hh = hw / r;
		// kurz hinterherziehen, das wirkt schwebend statt festgeklebt
		float k = last == 0 ? 1 : 1 - (float) Math.exp(-Math.min(200, now - last) / 1000f * 16);
		boolean follow = cfg.hoMode == FOLLOW;
		float ty = follow ? mc.player.getYaw(cam.getLastTickProgress()) : cam.getYaw(), tp = follow ? 0 : cam.getPitch();
		yaw += net.minecraft.util.math.MathHelper.wrapDegrees(ty - yaw) * k;
		pitch += (tp - pitch) * k;
		last = now;
		if (cfg.hoMode == FIXED) {
			if (pinned != null && pinWorld == mc.world) {
				mid.set((float) (pinned.x - cp.x), (float) (pinned.y - cp.y), (float) (pinned.z - cp.z));
				// dreht sich nur waagerecht zum Spieler, wie ein Fernseher auf einem Ständer
				face(new Vector3f(0, mid.y, 0), new Vector3f(0, 1, 0));
				return;
			}
		}
		Vector3f f = forward(yaw, pitch), rt = f.cross(new Vector3f(0, 1, 0), new Vector3f());
		// gerade nach oben oder unten gibt es kein „rechts“ aus der Blickrichtung
		double a = Math.toRadians(yaw);
		rt.set(-(float) Math.cos(a), 0, -(float) Math.sin(a));
		Vector3f u = rt.cross(f, new Vector3f());
		mid.set(f).mul(cfg.hoDist).add(rt.x * cfg.hoSide + u.x * cfg.hoUp, u.y * cfg.hoUp, rt.z * cfg.hoSide + u.z * cfg.hoUp);
		Vector3f eye = new Vector3f();
		if (follow) {
			Vec3d e = mc.player.getCameraPosVec(cam.getLastTickProgress());
			eye.set((float) (e.x - cp.x), (float) (e.y - cp.y), (float) (e.z - cp.z));
			mid.add(eye);
		}
		face(eye, u);
		if (cfg.hoMode == FIXED) pin();
	}

	private static Vector3f forward(float yaw, float pitch) {
		double a = Math.toRadians(yaw), b = Math.toRadians(pitch);
		return new Vector3f((float) (-Math.sin(a) * Math.cos(b)), (float) -Math.sin(b), (float) (Math.cos(a) * Math.cos(b)));
	}

	// ------------------------------------------------------------ Zeichnen

	private static Vector3f at(float x, float y, float z) {
		return new Vector3f(mid).add(right.x * x + up.x * y + out.x * z, right.y * x + up.y * y + out.y * z, right.z * x + up.z * y + out.z * z);
	}

	private static void quad(WorldRenderContext ctx, int order, RenderLayer layer, boolean glow, float x0, float y0, float x1, float y1, float z, int top, int bottom) {
		// oben links, unten links, unten rechts, oben rechts
		Vector3f[] p = {at(x0, y1, z), at(x0, y0, z), at(x1, y0, z), at(x1, y1, z)};
		ctx.commandQueue().getBatchingQueue(order).submitCustom(ctx.matrices(), layer, (e, vc) -> {
			for (int i = 0; i < 4; i++) {
				var v = vc.vertex(e, p[i].x, p[i].y, p[i].z).color(i == 0 || i == 3 ? top : bottom).texture(i < 2 ? 0 : 1, i == 0 || i == 3 ? 0 : 1);
				if (glow) v.overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(e, 0, 1, 0);
				else v.light(0xF000F0);
			}
		});
	}

	private static int rgb(int col, float a) {
		return Math.round(255 * Math.max(0, Math.min(1, a))) << 24 | col & 0xFFFFFF;
	}

	public static void render(WorldRenderContext ctx) {
		Config cfg = Config.get();
		if (!active() || cfg.hoMode == WINDOW) return;
		place();
		if (!white) {
			NativeImage n = new NativeImage(2, 2, false);
			n.fillRect(0, 0, 2, 2, 0xFFFFFFFF);
			MinecraftClient.getInstance().getTextureManager().registerTexture(WHITE, new NativeImageBackedTexture(() -> "henrysmod holo", n));
			white = true;
		}
		Identifier id = HoloWeb.texture();
		// vor der Nase soll keine Wand das Bild verdecken, am festen Platz schon
		boolean through = cfg.hoMode != FIXED;
		RenderLayer flat = through ? RenderLayers.textSeeThrough(WHITE) : RenderLayers.text(WHITE);
		float t = Util.getMeasuringTimeMs() % 600_000 / 1000f, a = Math.min(1, Math.max(0.15f, cfg.hoAlpha));
		int col = cfg.hoColor;
		if (id != null) {
			// die durchsichtige Schicht allein verdeckt nichts, Wolken und Wasser lägen sonst davor: darum das Bild ein zweites Mal
			// normal, beide zusammen ergeben die eingestellte Deckkraft
			int full = rgb(0xFFFFFF, through ? 1 - (float) Math.sqrt(1 - a) : a);
			if (through) quad(ctx, 1, RenderLayers.textSeeThrough(id), false, -hw, -hh, hw, hh, 0, full, full);
			quad(ctx, 2, RenderLayers.text(id), false, -hw, -hh, hw, hh, 0.001f, full, full);
		}
		else {
			quad(ctx, 1, flat, false, -hw, -hh, hw, hh, 0, rgb(0x0A1420, 0.8f * a), rgb(0x10283A, 0.8f * a));
			float s = hw * 0.05f;
			for (int i = 0; i < 3; i++) quad(ctx, 2, flat, false, (i - 1) * s * 3 - s, -s, (i - 1) * s * 3 + s, s, 0.003f, rgb(col, 0.35f + 0.6f * (float) Math.max(0, Math.sin(t * 5 - i))), rgb(col, 0.35f + 0.6f * (float) Math.max(0, Math.sin(t * 5 - i))));
		}
		float b = hw * 0.008f;
		if (cfg.hoFx) {
			RenderLayer g = RenderLayers.eyes(WHITE);
			float fl = 0.85f + 0.1f * (float) Math.sin(t * 2.3) + 0.05f * (float) Math.sin(t * 17);
			int edge = rgb(col, 0.9f * fl * a);
			quad(ctx, 3, g, true, -hw - b, hh, hw + b, hh + b, 0.002f, edge, edge);
			quad(ctx, 3, g, true, -hw - b, -hh - b, hw + b, -hh, 0.002f, edge, edge);
			quad(ctx, 3, g, true, -hw - b, -hh, -hw, hh, 0.002f, edge, edge);
			quad(ctx, 3, g, true, hw, -hh, hw + b, hh, 0.002f, edge, edge);
			// weicher Schein nach oben und unten, dazu ein Lichtstreifen, der langsam durchs Bild läuft
			int soft = rgb(col, 0.30f * fl * a);
			quad(ctx, 3, g, true, -hw, hh + b, hw, hh + hh * 0.12f, 0, rgb(col, 0), soft);
			quad(ctx, 3, g, true, -hw, -hh - hh * 0.22f, hw, -hh - b, 0, soft, rgb(col, 0));
			float y = hh - (t * 0.22f % 1) * 2 * hh, tail = Math.min(hh * 0.16f, hh - y);
			if (tail > 0.001f) quad(ctx, 3, g, true, -hw, y, hw, y + tail, 0.004f, rgb(col, 0), rgb(col, 0.13f * a));
		}
		if (grip >= 0) {
			float y0 = hh + b * 2, y1 = y0 + hh * BAR;
			int bar = rgb(HitFx.mix(0x101826, col & 0xFFFFFF, 0.25f + 0.35f * grip), 0.92f);
			quad(ctx, 4, flat, false, -hw, y0, hw, y1, 0.002f, bar, bar);
			quad(ctx, 4, RenderLayers.text(WHITE), false, -hw, y0, hw, y1, 0.003f, bar, bar);
			float s = hh * BAR * 0.12f, cy = (y0 + y1) / 2;
			for (int i = -2; i <= 2; i++) quad(ctx, 5, flat, false, i * s * 5 - s, cy - s, i * s * 5 + s, cy + s, 0.006f, 0xFFFFFFFF, 0xFFFFFFFF);
		}
	}

	public static void hud(DrawContext c) {
		Config cfg = Config.get();
		if (!active() || cfg.hoMode != WINDOW) return;
		int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
		float r = HoloWeb.ratio();
		ww = Math.max(60, sw * cfg.hoWin * (float) Math.sqrt(r / (16f / 9f)));
		wh = ww / r;
		if (wh > sh - 12) {
			wh = sh - 12;
			ww = wh * r;
		}
		wx = Math.round((sw - ww) * Math.max(0, Math.min(1, cfg.hoX)));
		wy = Math.round((sh - wh) * Math.max(0, Math.min(1, cfg.hoY)));
		int x = (int) wx, y = (int) wy, w = Math.round(ww), h = Math.round(wh);
		if (cfg.hoFx) Ui.shadow(c, x, y, w, h, 8, Ui.alpha(cfg.hoColor, 0x90));
		Ui.outline(c, x - 1, y - 1, w + 2, h + 2, Ui.alpha(cfg.hoColor, 0xC0));
		Identifier id = HoloWeb.texture();
		int a = Math.round(255 * Math.max(0.15f, cfg.hoAlpha));
		if (id == null) c.fill(x, y, x + w, y + h, a << 24 | 0x0E1826);
		else c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, w, h, a << 24 | 0xFFFFFF);
		if (grip >= 0) {
			int by = bar();
			Ui.rrad(c, x, by, w, 9, 4, Ui.alpha(Ui.lerp(0xFF101826, 0xFF000000 | cfg.hoColor, 0.25f + 0.35f * grip), 0xEC));
			for (int i = -2; i <= 2; i++) c.fill(x + w / 2 + i * 5 - 1, by + 4, x + w / 2 + i * 5 + 1, by + 6, 0xFFFFFFFF);
		}
	}

	/** Griffleiste über dem Fenster, ganz oben am Rand darunter. */
	private static int bar() {
		return wy >= 12 ? (int) wy - 11 : (int) (wy + wh) + 2;
	}

	// ------------------------------------------------------------ Maus

	/** Blickstrahl durch die Maus, Anteil nach vorne = 1; Koordinaten in GUI-Punkten. */
	private static Vector3f ray(double mx, double my) {
		MinecraftClient mc = MinecraftClient.getInstance();
		var cam = mc.gameRenderer.getCamera();
		double tan = Math.tan(Math.toRadians(mc.gameRenderer.getFov(cam, cam.getLastTickProgress(), true)) / 2);
		int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
		double x = (mx / sw * 2 - 1) * tan * sw / sh, y = (1 - my / sh * 2) * tan;
		float[] ax = HitFx.camAxes();
		return new Vector3f((float) (ax[6] + ax[0] * x + ax[3] * y), (float) (ax[7] + ax[1] * x + ax[4] * y), (float) (ax[8] + ax[2] * x + ax[5] * y));
	}

	/** Stelle auf der Seite unter der Maus (0 bis 1), v = -1 auf der Griffleiste, null = daneben. */
	public static float[] pick(double mx, double my) {
		if (!active()) return null;
		if (Config.get().hoMode == WINDOW) {
			if (mx < wx || mx >= wx + ww) return null;
			if (my >= bar() && my < bar() + 9) return new float[]{0, -1};
			return my < wy || my >= wy + wh ? null : new float[]{(float) (mx - wx) / ww, (float) (my - wy) / wh};
		}
		if (last == 0) return null;
		Vector3f d = ray(mx, my);
		float dn = d.dot(out);
		if (dn > -1e-4f) return null;
		d.mul(mid.dot(out) / dn).sub(mid);
		float x = d.dot(right) / hw, y = d.dot(up) / hh;
		if (Math.abs(x) > 1 || y < -1 || y > 1.04f + BAR) return null;
		return new float[]{(x + 1) / 2, y > 1 ? -1 : (1 - y) / 2};
	}

	private static double gx, gy;
	private static final Vector3f gv = new Vector3f();

	private static double[] offsets(double mx, double my) {
		Config cfg = Config.get();
		Vector3f d = ray(mx, my);
		Vector3f f = forward(yaw, pitch), rt = new Vector3f(-(float) Math.cos(Math.toRadians(yaw)), 0, -(float) Math.sin(Math.toRadians(yaw))), u = rt.cross(f, new Vector3f());
		float n = Math.max(0.12f, d.dot(f));
		return new double[]{d.dot(rt) / n * cfg.hoDist, d.dot(u) / n * cfg.hoDist};
	}

	public static void grab(double mx, double my) {
		Config cfg = Config.get();
		if (cfg.hoMode == WINDOW) {
			gx = mx - wx;
			gy = my - wy;
		} else if (cfg.hoMode == FIXED) gv.set(ray(mx, my)).normalize().mul(mid.length()).sub(mid);
		else {
			double[] o = offsets(mx, my);
			gx = o[0] - cfg.hoSide;
			gy = o[1] - cfg.hoUp;
		}
	}

	public static void drag(double mx, double my) {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		if (cfg.hoMode == WINDOW) {
			int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
			cfg.hoX = clamp((mx - gx) / Math.max(1, sw - ww), 0, 1);
			cfg.hoY = clamp((my - gy) / Math.max(1, sh - wh), 0, 1);
		} else if (cfg.hoMode == FIXED) {
			float len = mid.length();
			Vector3f v = ray(mx, my).normalize().mul(len).sub(gv);
			pinned = mc.gameRenderer.getCamera().getCameraPos().add(v.x, v.y, v.z);
			pinWorld = mc.world;
		} else {
			double[] o = offsets(mx, my);
			cfg.hoSide = clamp(o[0] - gx, -4, 4);
			cfg.hoUp = clamp(o[1] - gy, -2, 4);
		}
	}

	private static float clamp(double v, double lo, double hi) {
		return (float) Math.max(lo, Math.min(hi, v));
	}

	/** Größer oder kleiner. */
	public static void grow(float f) {
		Config cfg = Config.get();
		if (cfg.hoMode == WINDOW) cfg.hoWin = clamp(cfg.hoWin * f, 0.12, 0.95);
		else cfg.hoSize = clamp(cfg.hoSize * f, 0.4, 8);
	}

	/** Näher oder weiter weg. */
	public static void move(float f) {
		Config cfg = Config.get();
		if (cfg.hoMode == WINDOW) grow(1 / f);
		else if (cfg.hoMode == FIXED) {
			if (pinned == null) return;
			Vector3f v = new Vector3f(mid).mul(clamp(mid.length() * f, 0.6, 24) / Math.max(0.01f, mid.length()));
			pinned = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos().add(v.x, v.y, v.z);
		} else cfg.hoDist = clamp(cfg.hoDist * f, 0.5, 8);
	}

	/** Fertige Plätze: vor mir, über mir, links, rechts, kleines Fenster. */
	public static void preset(int i) {
		Config c = Config.get();
		pinned = null;
		last = 0;
		float[][] p = {{NOSE, 0, 0.05f, 1.5f, 1.7f}, {FOLLOW, 0, 1.9f, 2.0f, 2.4f}, {FOLLOW, -1.7f, 0.1f, 2.1f, 1.7f}, {FOLLOW, 1.7f, 0.1f, 2.1f, 1.7f}};
		if (i >= p.length) {
			c.hoMode = WINDOW;
			c.hoX = 0.98f;
			c.hoY = 0.06f;
			c.hoWin = 0.32f;
			return;
		}
		c.hoMode = (int) p[i][0];
		c.hoSide = p[i][1];
		c.hoUp = p[i][2];
		c.hoDist = p[i][3];
		c.hoSize = p[i][4];
	}
}
