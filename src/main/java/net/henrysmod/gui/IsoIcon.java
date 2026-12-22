package net.henrysmod.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.henrysmod.Models;
import net.henrysmod.RoundBox;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 3D-Vorschau für Menü-Karten: rechnet die Modelle mit runden Kanten, weichem Licht, Glanz und Schatten aus mehreren
 * Blickwinkeln in eine Textur (im Hintergrund, vierfache Kantenglättung). Im Menü schwenkt das Modell sanft hin und her.
 */
public final class IsoIcon {
	private static final int S = 128, AA = 2, FRAMES = 20, KEEP = 60;
	private static final double SWAY = Math.toRadians(32), BASE = Math.toRadians(-24), TIME = 5.2;

	private static final Map<String, Identifier> CACHE = new LinkedHashMap<>(64, 0.75f, true);
	private static final Map<String, NativeImage> READY = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> PENDING = new ConcurrentHashMap<>();
	private static final ExecutorService WORKER = Executors.newFixedThreadPool(3, r -> {
		Thread t = new Thread(r, "HENRIIZZ-Icons");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});
	private static int counter;

	private IsoIcon() {
	}

	/** Zeichnet das Modell in das Quadrat (x, y, size). Solange es noch gerechnet wird, bleibt die Karte leer. */
	public static void draw(DrawContext c, String key, List<Models.Box> boxes, int x, int y, int size) {
		draw(c, key, boxes, x, y, size, false, 0);
	}

	/** back = von hinten ansehen (Sachen, die auf dem Rücken sitzen), roll = schräg gelegt (Grad). */
	public static void draw(DrawContext c, String key, List<Models.Box> boxes, int x, int y, int size, boolean back, float roll) {
		Identifier id = CACHE.get(key);
		if (id == null) {
			NativeImage img = READY.remove(key);
			if (img == null) {
				if (boxes != null && !boxes.isEmpty() && PENDING.putIfAbsent(key, true) == null) WORKER.submit(() -> {
					try {
						READY.put(key, render(boxes, back, (float) Math.toRadians(roll)));
					} catch (Throwable t) {
						org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Vorschau {} geht nicht", key, t);
					}
				});
				return;
			}
			id = Identifier.of("henrysmod", "iso/i" + (counter++));
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new SmoothTexture("henrysmod_iso", img));
			CACHE.put(key, id);
			PENDING.remove(key);
			for (Iterator<Identifier> it = CACHE.values().iterator(); CACHE.size() > KEEP && it.hasNext(); ) {
				MinecraftClient.getInstance().getTextureManager().destroyTexture(it.next());
				it.remove();
			}
		}
		// Schwenk: weich zwischen zwei Bildern überblenden
		double t = Util.getMeasuringTimeMs() / 1000.0;
		float f = (float) (0.5 - 0.5 * Math.cos(t * Math.PI * 2 / TIME)) * (FRAMES - 1);
		int a = Math.min(FRAMES - 2, (int) f);
		int mix = Math.round((f - a) * 255);
		frame(c, id, a, x, y, size, 0xFFFFFFFF);
		if (mix > 3) frame(c, id, a + 1, x, y, size, (mix << 24) | 0xFFFFFF);
	}

	private static void frame(DrawContext c, Identifier id, int f, int x, int y, int size, int col) {
		c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, (float) (f * S), 0f, size, size, S, S, S * FRAMES, S, col);
	}

	/** Alle Bilder freigeben (beim Schließen des Menüs). */
	public static void clear() {
		RenderSystem.assertOnRenderThread();
		for (Identifier id : CACHE.values()) MinecraftClient.getInstance().getTextureManager().destroyTexture(id);
		CACHE.clear();
	}

	private static NativeImage render(List<Models.Box> boxes, boolean back, float roll) {
		float minX = 1e9f, minY = 1e9f, minZ = 1e9f, maxX = -1e9f, maxY = -1e9f, maxZ = -1e9f;
		for (Models.Box b : boxes) {
			minX = Math.min(minX, b.x0());
			minY = Math.min(minY, b.y0());
			minZ = Math.min(minZ, b.z0());
			maxX = Math.max(maxX, b.x1());
			maxY = Math.max(maxY, b.y1());
			maxZ = Math.max(maxZ, b.z1());
		}
		float cx = (minX + maxX) / 2, cy = (minY + maxY) / 2, cz = (minZ + maxZ) / 2;
		int n = S * AA;
		float pitch = (float) Math.toRadians(20), cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
		float cr = (float) Math.cos(roll), sr = (float) Math.sin(roll);
		// Größe so wählen, dass das Modell in jedem Bild ganz zu sehen ist
		float w = 0.5f, h = 0.5f;
		for (int f = 0; f < FRAMES; f++) {
			float cw = (float) Math.cos(yaw(f, back)), sw = (float) Math.sin(yaw(f, back));
			for (Models.Box b : boxes)
				for (int k = 0; k < 8; k++) {
					float qx = ((k & 1) == 0 ? b.x0() : b.x1()) - cx, qy = ((k & 2) == 0 ? b.y0() : b.y1()) - cy, px = qx * cr - qy * sr, py = qx * sr + qy * cr, pz = ((k & 4) == 0 ? b.z0() : b.z1()) - cz;
					w = Math.max(w, Math.abs(px * cw - pz * sw));
					h = Math.max(h, Math.abs(py * cp - (px * sw + pz * cw) * sp));
				}
		}
		float scale = Math.min(n * 0.44f / w, n * 0.42f / h);
		NativeImage out = new NativeImage(S * FRAMES, S, false);
		float[] zb = new float[n * n];
		int[] px = new int[n * n];
		for (int f = 0; f < FRAMES; f++) {
			Arrays.fill(zb, Float.MAX_VALUE);
			Arrays.fill(px, 0);
			float cw = (float) Math.cos(yaw(f, back)), sw = (float) Math.sin(yaw(f, back));
			for (Models.Box b : boxes) {
				float dx = b.x1() - b.x0(), dy = b.y1() - b.y0(), dz = b.z1() - b.z0();
				float[] q = new float[24];
				int[] at = {0};
				RoundBox.mesh(b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), RoundBox.radius(dx, dy, dz), 3, (vx, vy, vz, mx, my, nz) -> {
					float ux = vx - cx, uy = vy - cy, x = ux * cr - uy * sr, y = ux * sr + uy * cr, z = vz - cz, nx = mx * cr - my * sr, ny = mx * sr + my * cr;
					float rz = x * sw + z * cw, nz1 = nx * sw + nz * cw;
					int o = at[0];
					q[o] = n / 2f + (x * cw - z * sw) * scale;
					q[o + 1] = n * 0.49f + (y * cp - rz * sp) * scale;
					q[o + 2] = rz * cp + y * sp;
					q[o + 3] = nx * cw - nz * sw;
					q[o + 4] = ny * cp - nz1 * sp;
					q[o + 5] = nz1 * cp + ny * sp;
					at[0] = (o + 6) % 24;
					if (at[0] == 0) {
						// nur Flächen, die zur Kamera zeigen (Kamera schaut nach +z)
						if (q[5] < 0.12f || q[11] < 0.12f || q[17] < 0.12f || q[23] < 0.12f) {
							tri(px, zb, n, q, 0, 6, 12, b.color(), b.glow());
							tri(px, zb, n, q, 0, 12, 18, b.color(), b.glow());
						}
					}
				});
			}
			finish(out, f * S, px, n);
		}
		return out;
	}

	private static double yaw(int f, boolean back) {
		return BASE + SWAY * (2.0 * f / (FRAMES - 1) - 1) + (back ? Math.PI : 0);
	}

	private static void tri(int[] px, float[] zb, int n, float[] q, int a, int b, int c, int col, boolean glow) {
		float ax = q[a], ay = q[a + 1], bx = q[b], by = q[b + 1], cx = q[c], cy = q[c + 1];
		float area = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
		if (Math.abs(area) < 1e-6f) return;
		int x0 = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)))), x1 = Math.min(n - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
		int y0 = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy)))), y1 = Math.min(n - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
		for (int y = y0; y <= y1; y++)
			for (int x = x0; x <= x1; x++) {
				float sx = x + 0.5f, sy = y + 0.5f;
				float wb = ((sx - ax) * (cy - ay) - (sy - ay) * (cx - ax)) / area, wc = ((bx - ax) * (sy - ay) - (by - ay) * (sx - ax)) / area, wa = 1 - wb - wc;
				if (wa < -1e-4f || wb < -1e-4f || wc < -1e-4f) continue;
				float z = wa * q[a + 2] + wb * q[b + 2] + wc * q[c + 2];
				int i = y * n + x;
				if (z >= zb[i]) continue;
				zb[i] = z;
				px[i] = light(col, glow, wa * q[a + 3] + wb * q[b + 3] + wc * q[c + 3], wa * q[a + 4] + wb * q[b + 4] + wc * q[c + 4],
					wa * q[a + 5] + wb * q[b + 5] + wc * q[c + 5]);
			}
	}

	/** Licht von links oben vorne, Himmelslicht, heller Rand und ein weicher Glanzpunkt. */
	private static int light(int col, boolean glow, float nx, float ny, float nz) {
		float l = 1f / (float) Math.sqrt(nx * nx + ny * ny + nz * nz + 1e-9f);
		nx *= l;
		ny *= l;
		nz *= l;
		float d = Math.max(0, -0.46f * nx - 0.68f * ny - 0.57f * nz), sky = 0.5f - 0.5f * ny, rim = (float) Math.pow(1 - Math.min(1, Math.abs(nz)), 3);
		// Halbvektor zwischen Licht und Blickrichtung (0, 0, -1)
		float hd = Math.max(0, -0.26f * nx - 0.384f * ny - 0.886f * nz), spec = (float) Math.pow(hd, 42);
		float k = glow ? 0.92f + 0.22f * d : 0.36f + 0.24f * sky + 0.58f * d, add = (glow ? 0.10f : 0.20f) * spec + 0.10f * rim * sky;
		int out = 0xFF000000;
		for (int s = 16; s >= 0; s -= 8) {
			float v = ((col >> s) & 255) / 255f * k + add;
			out |= Math.max(0, Math.min(255, Math.round(v * 255))) << s;
		}
		return out;
	}

	/** Verkleinern (Kantenglättung), Schatten am Boden. */
	private static void finish(NativeImage out, int ox, int[] px, int n) {
		int low = 0, left = n, right = 0;
		for (int i = 0; i < px.length; i++)
			if (px[i] != 0) {
				low = Math.max(low, i / n);
				left = Math.min(left, i % n);
				right = Math.max(right, i % n);
			}
		float fy = Math.min(S - 5f, low / (float) AA), fx = (left + right) / 2f / AA, rx = Math.max(6f, (right - left) * 0.42f / AA), ry = Math.max(3f, rx * 0.16f);
		for (int y = 0; y < S; y++)
			for (int x = 0; x < S; x++) {
				int a = 0, r = 0, g = 0, b = 0;
				for (int j = 0; j < AA; j++)
					for (int i = 0; i < AA; i++) {
						int p = px[(y * AA + j) * n + x * AA + i];
						if (p == 0) continue;
						a++;
						r += (p >> 16) & 255;
						g += (p >> 8) & 255;
						b += p & 255;
					}
				float cov = a / (float) (AA * AA);
				float ex = (x - fx) / rx, ey = (y - fy) / ry, sh = Math.max(0, 1 - ex * ex - ey * ey);
				float sa = 0.42f * sh * sh * (1 - cov), al = cov + sa;
				if (al <= 0.003f) {
					out.setColorArgb(ox + x, y, 0);
					continue;
				}
				float k = a == 0 ? 0 : cov / al / a;
				out.setColorArgb(ox + x, y, (Math.round(al * 255) << 24) | (Math.round(r * k) << 16) | (Math.round(g * k) << 8) | Math.round(b * k));
			}
	}
}
