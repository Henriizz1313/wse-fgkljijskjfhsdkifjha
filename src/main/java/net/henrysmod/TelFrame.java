package net.henrysmod;

import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.stream.IntStream;

/** Bilder für die Übertragung umrechnen: Aufnahme (BGRA) in I420 und empfangene Bilder zurück in RGBA. */
final class TelFrame {
	private TelFrame() {
	}

	/** Größe, auf die ein Bild passt (gerade Zahlen, nie vergrößert). */
	static int[] fit(int w, int h, int maxW, int maxH) {
		double k = Math.min(1, Math.min(maxW / (double) w, maxH / (double) h));
		return new int[]{Math.max(2, (int) Math.round(w * k) / 2 * 2), Math.max(2, (int) Math.round(h * k) / 2 * 2)};
	}

	private interface Rows {
		/** Quellzeile y als ARGB nach o schreiben. */
		void row(int y, int[] o);
	}

	static void i420(long bgra, int pitch, int w, int h, byte[] out, int at, int tw, int th) {
		i420((y, o) -> MemoryUtil.memByteBuffer(bgra + (long) y * pitch, w * 4).asIntBuffer().get(o, 0, w), w, h, out, at, tw, th);
	}

	/** Ausschnitt (x, y, w, h) aus einem RGBA-Bild mit der Zeilenlänge full. */
	static void i420rgba(long px, int full, int x, int y, int w, int h, byte[] out, int at, int tw, int th) {
		i420((r, o) -> {
			MemoryUtil.memByteBuffer(px + ((long) (y + r) * full + x) * 4, w * 4).asIntBuffer().get(o, 0, w);
			for (int i = 0; i < w; i++) {
				int c = o[i];
				o[i] = c & 0xFF00FF00 | c >> 16 & 255 | (c & 255) << 16;
			}
		}, w, h, out, at, tw, th);
	}

	static void i420(int[] rgb, int w, int h, byte[] out, int at, int tw, int th) {
		i420((y, o) -> System.arraycopy(rgb, y * w, o, 0, w), w, h, out, at, tw, th);
	}

	private static void i420(Rows src, int w, int h, byte[] out, int at, int tw, int th) {
		int parts = Math.max(1, Math.min(4, th / 90)), up = at + tw * th, vp = up + tw / 2 * (th / 2);
		int[] xs = new int[tw];
		double rx = w / (double) tw, ry = h / (double) th;
		int n = Math.max(1, (int) Math.round(rx));
		boolean same = w == tw && h == th;
		for (int x = 0; x < tw; x++) xs[x] = (int) Math.max(0, Math.min((w - 1) * 256.0, n > 1 ? Math.floor(x * rx) * 256 : ((x + 0.5) * rx - 0.5) * 256));
		IntStream.range(0, parts).parallel().forEach(p -> {
			int from = th / 2 * p / parts * 2, to = th / 2 * (p + 1) / parts * 2;
			int[] a = new int[w], b = new int[w], l0 = new int[tw], l1 = new int[tw];
			int[] sum = n > 1 ? new int[tw * 3] : null;
			for (int y = from; y < to; y += 2) {
				line(src, y, l0, a, b, sum, xs, w, h, tw, ry, n, same);
				line(src, y + 1, l1, a, b, sum, xs, w, h, tw, ry, n, same);
				int o0 = at + y * tw, o1 = o0 + tw, cu = up + y / 2 * (tw / 2), cv = vp + y / 2 * (tw / 2);
				for (int x = 0; x < tw; x += 2) {
					int c0 = l0[x], c1 = l0[x + 1], c2 = l1[x], c3 = l1[x + 1];
					out[o0 + x] = luma(c0);
					out[o0 + x + 1] = luma(c1);
					out[o1 + x] = luma(c2);
					out[o1 + x + 1] = luma(c3);
					int r = (c0 >> 16 & 255) + (c1 >> 16 & 255) + (c2 >> 16 & 255) + (c3 >> 16 & 255), g = (c0 >> 8 & 255) + (c1 >> 8 & 255) + (c2 >> 8 & 255) + (c3 >> 8 & 255), bl = (c0 & 255) + (c1 & 255) + (c2 & 255) + (c3 & 255);
					out[cu + x / 2] = (byte) ((-6596 * r - 22189 * g + 28784 * bl + (128 << 18) + (1 << 17)) >> 18);
					out[cv + x / 2] = (byte) ((28784 * r - 26145 * g - 2639 * bl + (128 << 18) + (1 << 17)) >> 18);
				}
			}
		});
	}

	/** BT.709, begrenzter Bereich. */
	private static byte luma(int c) {
		return (byte) ((11966 * (c >> 16 & 255) + 40254 * (c >> 8 & 255) + 4064 * (c & 255) + (16 << 16) + 32768) >> 16);
	}

	private static void line(Rows src, int y, int[] o, int[] a, int[] b, int[] sum, int[] xs, int w, int h, int tw, double ry, int n, boolean same) {
		if (same) {
			src.row(y, a);
			System.arraycopy(a, 0, o, 0, tw);
			return;
		}
		if (n > 1) {
			java.util.Arrays.fill(sum, 0);
			int y0 = (int) (y * ry), m = 0;
			for (int k = 0; k < n && y0 + k < h; k++, m++) {
				src.row(y0 + k, a);
				for (int x = 0, i = 0; x < tw; x++, i += 3) {
					int s = xs[x] >> 8;
					for (int q = 0; q < n; q++) {
						int c = a[Math.min(w - 1, s + q)];
						sum[i] += c >> 16 & 255;
						sum[i + 1] += c >> 8 & 255;
						sum[i + 2] += c & 255;
					}
				}
			}
			int d = n * Math.max(1, m);
			for (int x = 0, i = 0; x < tw; x++, i += 3) o[x] = sum[i] / d << 16 | sum[i + 1] / d << 8 | sum[i + 2] / d;
			return;
		}
		double sy = Math.max(0, Math.min(h - 1, (y + 0.5) * ry - 0.5));
		int y0 = (int) sy, fy = (int) ((sy - y0) * 256);
		src.row(y0, a);
		src.row(Math.min(h - 1, y0 + 1), b);
		for (int x = 0; x < tw; x++) {
			int s = xs[x] >> 8, fx = xs[x] & 255, e = Math.min(w - 1, s + 1);
			o[x] = mix(mix(a[s], a[e], fx), mix(b[s], b[e], fx), fy);
		}
	}

	private static int mix(int p, int q, int f) {
		int g = 256 - f;
		return ((p & 0xFF00FF) * g + (q & 0xFF00FF) * f >>> 8) & 0xFF00FF | ((p & 0xFF00) * g + (q & 0xFF00) * f >>> 8) & 0xFF00;
	}

	/** Empfangenes Bild nach RGBA. fmt: 0 = I420, 1 = NV12, 2 = RGBA. */
	static ByteBuffer rgba(byte[] d, int at, int fmt, int w, int h) {
		ByteBuffer o = MemoryUtil.memAlloc(w * h * 4);
		if (fmt == 2) return o.put(d, at, w * h * 4).flip();
		long base = MemoryUtil.memAddress(o);
		int cw = (w + 1) / 2, ch = (h + 1) / 2, up = at + w * h, vp = up + cw * ch, parts = Math.max(1, Math.min(4, h / 90));
		IntStream.range(0, parts).parallel().forEach(p -> {
			int[] l = new int[w];
			for (int y = h * p / parts; y < h * (p + 1) / parts; y++) {
				int yp = at + y * w, c = fmt == 1 ? up + y / 2 * cw * 2 : y / 2 * cw;
				for (int x = 0; x < w; x += 2) {
					int i = x >> 1, u = (fmt == 1 ? d[c + i * 2] : d[up + c + i]) & 255, v = (fmt == 1 ? d[c + i * 2 + 1] : d[vp + c + i]) & 255;
					u -= 128;
					v -= 128;
					int r = 117489 * v + 32768, g = -13975 * u - 34925 * v + 32768, b = 138438 * u + 32768;
					for (int k = x; k < x + 2 && k < w; k++) {
						int q = 76309 * ((d[yp + k] & 255) - 16);
						l[k] = 0xFF000000 | clip(q + b) << 16 | clip(q + g) << 8 | clip(q + r);
					}
				}
				MemoryUtil.memIntBuffer(base + (long) y * w * 4, w).put(l, 0, w);
			}
		});
		return o;
	}

	private static int clip(int v) {
		v >>= 16;
		return v < 0 ? 0 : Math.min(v, 255);
	}
}
