package net.henrysmod.gui;

/** Kleiner Software-Rasterizer: zeichnet texturierte Dreiecke mit Alpha in ein Pixel-Array. */
final class Raster {
	final int w, h;
	final int[] px;

	Raster(int w, int h) {
		this.w = w;
		this.h = h;
		this.px = new int[w * h];
	}

	void blend(int x, int y, int c) {
		if (x < 0 || y < 0 || x >= w || y >= h) return;
		int a = c >>> 24;
		if (a == 0) return;
		int i = y * w + x;
		if (a == 255) {
			px[i] = c;
			return;
		}
		int d = px[i];
		float sa = a / 255f, da = (d >>> 24) / 255f;
		float oa = sa + da * (1 - sa);
		if (oa <= 0) return;
		int r = (int) ((((c >> 16) & 255) * sa + ((d >> 16) & 255) * da * (1 - sa)) / oa);
		int g = (int) ((((c >> 8) & 255) * sa + ((d >> 8) & 255) * da * (1 - sa)) / oa);
		int b = (int) (((c & 255) * sa + (d & 255) * da * (1 - sa)) / oa);
		px[i] = ((int) (oa * 255) << 24) | (r << 16) | (g << 8) | b;
	}

	/** Viereck p0..p3 (UV 0,0 / 1,0 / 1,1 / 0,1) mit einem Texturausschnitt füllen. */
	void quad(double[][] p, Mini3D.Face f, float shade, float alpha) {
		if (f == null) return;
		tri(p[0], p[1], p[2], 0, 0, 1, 0, 1, 1, f, shade, alpha);
		tri(p[0], p[2], p[3], 0, 0, 1, 1, 0, 1, f, shade, alpha);
	}

	private void tri(double[] a, double[] b, double[] c, double ua, double va, double ub, double vb, double uc, double vc,
					 Mini3D.Face f, float shade, float alpha) {
		int minX = (int) Math.max(0, Math.floor(Math.min(a[0], Math.min(b[0], c[0]))));
		int maxX = (int) Math.min(w - 1, Math.ceil(Math.max(a[0], Math.max(b[0], c[0]))));
		int minY = (int) Math.max(0, Math.floor(Math.min(a[1], Math.min(b[1], c[1]))));
		int maxY = (int) Math.min(h - 1, Math.ceil(Math.max(a[1], Math.max(b[1], c[1]))));
		double area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0]);
		if (Math.abs(area) < 1e-6) return;
		int iw = f.img().getWidth(), ih = f.img().getHeight();
		for (int y = minY; y <= maxY; y++) {
			for (int x = minX; x <= maxX; x++) {
				double qx = x + 0.5, qy = y + 0.5;
				double w0 = ((b[0] - qx) * (c[1] - qy) - (b[1] - qy) * (c[0] - qx)) / area;
				double w1 = ((c[0] - qx) * (a[1] - qy) - (c[1] - qy) * (a[0] - qx)) / area;
				double w2 = 1 - w0 - w1;
				if (w0 < -0.001 || w1 < -0.001 || w2 < -0.001) continue;
				double u = w0 * ua + w1 * ub + w2 * uc, v = w0 * va + w1 * vb + w2 * vc;
				int tx = f.u() + Math.min(f.w() - 1, Math.max(0, (int) (u * f.w())));
				int ty = f.v() + Math.min(f.h() - 1, Math.max(0, (int) (v * f.h())));
				if (tx >= iw || ty >= ih) continue;
				int t = f.img().getRGB(tx, ty);
				int al = (int) ((t >>> 24) * alpha);
				if (al < 8) continue;
				int r = Math.min(255, (int) (((t >> 16) & 255) * shade));
				int g = Math.min(255, (int) (((t >> 8) & 255) * shade));
				int bb = Math.min(255, (int) ((t & 255) * shade));
				blend(x, y, (al << 24) | (r << 16) | (g << 8) | bb);
			}
		}
	}

	/** 2x2-Mittelwert: glatte Kanten statt Treppen. */
	int[] downsample() {
		int ow = w / 2, oh = h / 2;
		int[] out = new int[ow * oh];
		for (int y = 0; y < oh; y++)
			for (int x = 0; x < ow; x++) {
				int a = 0, r = 0, g = 0, b = 0;
				for (int k = 0; k < 4; k++) {
					int c = px[(y * 2 + k / 2) * w + x * 2 + k % 2];
					int ca = c >>> 24;
					a += ca;
					r += ((c >> 16) & 255) * ca;
					g += ((c >> 8) & 255) * ca;
					b += (c & 255) * ca;
				}
				if (a == 0) continue;
				out[y * ow + x] = ((a / 4) << 24) | ((r / a) << 16) | ((g / a) << 8) | (b / a);
			}
		return out;
	}
}
