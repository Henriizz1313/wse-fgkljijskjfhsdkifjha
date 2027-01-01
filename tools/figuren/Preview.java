import net.henrysmod.FigMesh;
import net.henrysmod.FigRig;
import net.henrysmod.FigShade;
import org.joml.Matrix4f;

import java.awt.image.BufferedImage;
import java.util.List;

/** Zeichnet eine Figur ohne Minecraft, mit demselben Licht wie im Spiel. */
final class Preview {
	static final int[] ATLAS = FigShade.atlas();

	static BufferedImage draw(FigMesh m, int lod, int w, int h, double yaw, double pitch, int pose, double zoom, double cy) {
		return draw(m, lod, w, h, yaw, pitch, pose, zoom, cy, false);
	}

	/** clear = durchsichtiger Hintergrund. */
	static BufferedImage draw(FigMesh m, int lod, int w, int h, double yaw, double pitch, int pose, double zoom, double cy, boolean clear) {
		int S = clear ? 4 : 2, W = w * S, H = h * S;
		float[] zb = new float[W * H];
		java.util.Arrays.fill(zb, -1e9f);
		int[] px = new int[W * H];
		for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
			int a = 74 - y * 34 / H;
			px[y * W + x] = a << 16 | (a + 6) << 8 | a + 18;
		}
		FigRig.Bones b = new FigRig.Bones();
		b.joint[FigRig.RARM].roll = .06f;
		b.joint[FigRig.LARM].roll = -.06f;
		if (pose == 1) {
			float k = .7f;
			b.joint[FigRig.RLEG].pitch = -.75f * k;
			b.joint[FigRig.LLEG].pitch = .75f * k;
			b.joint[FigRig.RARM].pitch = .7f * k;
			b.joint[FigRig.LARM].pitch = -.7f * k;
			b.kr = .25f;
			b.kl = .55f;
			b.er = b.el = .6f;
			b.cape = .5f;
			b.tail = .3f;
			b.wing = .4f;
		}
		b.solve();
		// Minecraft-Raum (y nach unten, vorne = -z) auf den Bildschirm, Kamera bei +z
		float sc = (float) (H / 36.0 * zoom);
		Matrix4f v = new Matrix4f().translate(W / 2f, (float) (H / 2f), 0).scale(sc * 16, sc * 16, sc * 16).rotateX((float) Math.toRadians(pitch)).rotateY((float) Math.toRadians(yaw + 180)).translate(0, (float) (-(24 - cy) / 16), 0);
		for (FigMesh.Part p : m.lod[lod]) {
			float[] q = new float[4 * 9];
			int[] n = {0};
			FigRig.draw(p, b, v, 1, -1, 0xFFFFFF, (x, y, z, c, tu, tv, glow) -> {
				int i = n[0]++ * 9;
				q[i] = x;
				q[i + 1] = y;
				q[i + 2] = z;
				q[i + 3] = c >> 16 & 255;
				q[i + 4] = c >> 8 & 255;
				q[i + 5] = c & 255;
				q[i + 6] = tu * FigShade.AW;
				q[i + 7] = tv * FigShade.AH;
				if (n[0] == 4) {
					tri(px, zb, W, H, q, 0, 1, 2);
					tri(px, zb, W, H, q, 0, 2, 3);
					n[0] = 0;
				}
			});
		}
		BufferedImage o = new BufferedImage(w, h, clear ? 2 : 1);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			int r = 0, g = 0, l = 0, n = 0;
			for (int a = 0; a < S * S; a++) {
				int i = (y * S + a / S) * W + x * S + a % S, c = px[i];
				if (clear && zb[i] < -1e8f) continue;
				n++;
				r += c >> 16 & 255;
				g += c >> 8 & 255;
				l += c & 255;
			}
			if (n > 0) o.setRGB(x, y, n * 255 / (S * S) << 24 | r / n << 16 | g / n << 8 | l / n);
		}
		return o;
	}

	private static void tri(int[] px, float[] zb, int W, int H, float[] q, int a, int b, int c) {
		a *= 9;
		b *= 9;
		c *= 9;
		float ax = q[a], ay = q[a + 1], bx = q[b], by = q[b + 1], cx = q[c], cy = q[c + 1], ar = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
		if (Math.abs(ar) < 1e-6) return;
		int x0 = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)))), x1 = Math.min(W - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx)))), y0 = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy)))), y1 = Math.min(H - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
		for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
			float u = x + .5f, v = y + .5f, w1 = ((u - ax) * (cy - ay) - (v - ay) * (cx - ax)) / ar, w2 = ((bx - ax) * (v - ay) - (by - ay) * (u - ax)) / ar, w0 = 1 - w1 - w2;
			if (w0 < -1e-4 || w1 < -1e-4 || w2 < -1e-4) continue;
			float z = q[a + 2] * w0 + q[b + 2] * w1 + q[c + 2] * w2;
			if (z <= zb[y * W + x]) continue;
			zb[y * W + x] = z;
			int tx = Math.max(0, Math.min(FigShade.AW - 1, (int) (q[a + 6] * w0 + q[b + 6] * w1 + q[c + 6] * w2))), ty = Math.max(0, Math.min(FigShade.AH - 1, (int) (q[a + 7] * w0 + q[b + 7] * w1 + q[c + 7] * w2)));
			float t = (ATLAS[ty * FigShade.AW + tx] & 255) / 255f;
			px[y * W + x] = (int) ((q[a + 3] * w0 + q[b + 3] * w1 + q[c + 3] * w2) * t) << 16 | (int) ((q[a + 4] * w0 + q[b + 4] * w1 + q[c + 4] * w2) * t) << 8 | (int) ((q[a + 5] * w0 + q[b + 5] * w1 + q[c + 5] * w2) * t);
		}
	}
}
