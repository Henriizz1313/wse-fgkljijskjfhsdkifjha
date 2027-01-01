import net.henrysmod.FigMesh;
import net.henrysmod.FigShade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Modellieren mit Abstandsfunktionen: weiche Formen verschmelzen, ausschneiden, bemalen und daraus ein glattes Netz machen. */
class Sculpt {
	interface F {
		double d(double x, double y, double z);
	}

	/** Farbe und Material; tone verändert die Helligkeit je nach Stelle. */
	record Mat(int rgb, int type, F tone) {
		Mat(int rgb, int type) {
			this(rgb, type, null);
		}

		Mat tone(F f) {
			return new Mat(rgb, type, f);
		}

		/** Etwas fleckig wie in echt. */
		Mat worn(double amount, double freq) {
			return tone((x, y, z) -> 1 + amount * (fbm(x * freq + rgb % 97, y * freq, z * freq) * 2 - 1));
		}
	}

	// ------------------------------------------------------------ Formen
	static F sph(double cx, double cy, double cz, double r) {
		return (x, y, z) -> Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) + (z - cz) * (z - cz)) - r;
	}

	static F ell(double cx, double cy, double cz, double rx, double ry, double rz) {
		return (x, y, z) -> {
			double a = (x - cx) / rx, b = (y - cy) / ry, c = (z - cz) / rz, k = Math.sqrt(a * a + b * b + c * c), a2 = a / rx, b2 = b / ry, c2 = c / rz, g = Math.sqrt(a2 * a2 + b2 * b2 + c2 * c2);
			return g < 1e-9 ? -Math.min(rx, Math.min(ry, rz)) : k * (k - 1) / g;
		};
	}

	static F cap(double ax, double ay, double az, double bx, double by, double bz, double r0, double r1) {
		double ux = bx - ax, uy = by - ay, uz = bz - az, l = ux * ux + uy * uy + uz * uz;
		return (x, y, z) -> {
			double px = x - ax, py = y - ay, pz = z - az, h = Math.max(0, Math.min(1, (px * ux + py * uy + pz * uz) / l)), qx = px - ux * h, qy = py - uy * h, qz = pz - uz * h;
			return Math.sqrt(qx * qx + qy * qy + qz * qz) - (r0 + (r1 - r0) * h);
		};
	}

	/** Kette aus {x, y, z, Dicke}. */
	static F tube(double k, double[]... p) {
		F[] s = new F[p.length - 1];
		for (int i = 0; i < s.length; i++) s[i] = cap(p[i][0], p[i][1], p[i][2], p[i + 1][0], p[i + 1][1], p[i + 1][2], p[i][3], p[i + 1][3]);
		return any(k, s);
	}

	static double[] p(double... v) {
		return v;
	}

	static F box(double cx, double cy, double cz, double hx, double hy, double hz, double r) {
		return (x, y, z) -> {
			double a = Math.abs(x - cx) - hx + r, b = Math.abs(y - cy) - hy + r, c = Math.abs(z - cz) - hz + r, A = Math.max(a, 0), B = Math.max(b, 0), C = Math.max(c, 0);
			return Math.sqrt(A * A + B * B + C * C) + Math.min(Math.max(a, Math.max(b, c)), 0) - r;
		};
	}

	/** Rolle entlang der Achse 'x', 'y' oder 'z' mit halber Länge h. */
	static F cyl(char axis, double cx, double cy, double cz, double r, double h, double round) {
		return (x, y, z) -> {
			double u = x - cx, v = y - cy, w = z - cz, l = axis == 'x' ? u : axis == 'y' ? v : w, q = axis == 'x' ? Math.hypot(v, w) : axis == 'y' ? Math.hypot(u, w) : Math.hypot(u, v);
			double a = q - r + round, b = Math.abs(l) - h + round, A = Math.max(a, 0), B = Math.max(b, 0);
			return Math.sqrt(A * A + B * B) + Math.min(Math.max(a, b), 0) - round;
		};
	}

	static F torus(char axis, double cx, double cy, double cz, double R, double r) {
		return (x, y, z) -> {
			double u = x - cx, v = y - cy, w = z - cz, l = axis == 'x' ? u : axis == 'y' ? v : w, q = (axis == 'x' ? Math.hypot(v, w) : axis == 'y' ? Math.hypot(u, w) : Math.hypot(u, v)) - R;
			return Math.hypot(q, l) - r;
		};
	}

	/** Alles auf einer Seite der Ebene durch den Punkt; Normale zeigt nach draußen. */
	static F plane(double px, double py, double pz, double nx, double ny, double nz) {
		double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
		return (x, y, z) -> ((x - px) * nx + (y - py) * ny + (z - pz) * nz) / l;
	}

	static F above(double y0) {
		return (x, y, z) -> y0 - y;
	}

	static F below(double y0) {
		return (x, y, z) -> y - y0;
	}

	static F front(double z0) {
		return (x, y, z) -> z0 - z;
	}

	static F between(double y0, double y1) {
		return (x, y, z) -> Math.max(y0 - y, y - y1);
	}

	static F all() {
		return (x, y, z) -> -100;
	}

	/** Links und rechts gleich. */
	static F mx(F f) {
		return (x, y, z) -> f.d(Math.abs(x), y, z);
	}

	/** Drehung in Grad um einen Punkt: erst x, dann y, dann z. */
	static F rot(F f, double cx, double cy, double cz, double ax, double ay, double az) {
		double a = Math.toRadians(-ax), b = Math.toRadians(-ay), c = Math.toRadians(-az), sa = Math.sin(a), ca = Math.cos(a), sb = Math.sin(b), cb = Math.cos(b), sc = Math.sin(c), cc = Math.cos(c);
		return (x, y, z) -> {
			double u = x - cx, v = y - cy, w = z - cz, t = u * cc - v * sc;
			v = u * sc + v * cc;
			u = t;
			t = u * cb + w * sb;
			w = -u * sb + w * cb;
			u = t;
			t = v * ca - w * sa;
			w = v * sa + w * ca;
			return f.d(u + cx, t + cy, w + cz);
		};
	}

	static F any(double k, F... l) {
		return (x, y, z) -> {
			double d = l[0].d(x, y, z);
			for (int i = 1; i < l.length; i++) d = smin(d, l[i].d(x, y, z), k);
			return d;
		};
	}

	static F and(F... l) {
		return (x, y, z) -> {
			double d = l[0].d(x, y, z);
			for (int i = 1; i < l.length; i++) d = Math.max(d, l[i].d(x, y, z));
			return d;
		};
	}

	static F not(F f) {
		return (x, y, z) -> -f.d(x, y, z);
	}

	static F grow(F f, double t) {
		return (x, y, z) -> f.d(x, y, z) - t;
	}

	/** Nur die Haut einer Form, t dick nach beiden Seiten. */
	static F skin(F f, double t) {
		return (x, y, z) -> Math.abs(f.d(x, y, z)) - t;
	}

	static double smin(double a, double b, double k) {
		if (k <= 0) return Math.min(a, b);
		double h = Math.max(k - Math.abs(a - b), 0) / k;
		return Math.min(a, b) - h * h * k * .25;
	}

	static double step(double a, double b, double x) {
		double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}

	// ------------------------------------------------------------ Rauschen
	private static double hash(int x, int y, int z) {
		int h = x * 374761393 + y * 668265263 + z * 1440662683;
		h = (h ^ h >>> 13) * 1274126177;
		return ((h ^ h >>> 16) & 0xFFFFFF) / (double) 0xFFFFFF;
	}

	static double noise(double x, double y, double z) {
		int i = (int) Math.floor(x), j = (int) Math.floor(y), k = (int) Math.floor(z);
		double u = x - i, v = y - j, w = z - k;
		u = u * u * (3 - 2 * u);
		v = v * v * (3 - 2 * v);
		w = w * w * (3 - 2 * w);
		double o = 0;
		for (int a = 0; a < 8; a++) o += hash(i + (a & 1), j + (a >> 1 & 1), k + (a >> 2)) * ((a & 1) == 1 ? u : 1 - u) * ((a >> 1 & 1) == 1 ? v : 1 - v) * (a >> 2 == 1 ? w : 1 - w);
		return o;
	}

	static double fbm(double x, double y, double z) {
		return noise(x, y, z) * .55 + noise(x * 2.1, y * 2.1, z * 2.1) * .28 + noise(x * 4.3, y * 4.3, z * 4.3) * .17;
	}

	/** Risse oder Platten: Abstand zur nächsten Grenze zwischen Zellen (0 = auf der Grenze). */
	static double cells(double x, double y, double z) {
		int i = (int) Math.floor(x), j = (int) Math.floor(y), k = (int) Math.floor(z);
		double a = 9, b = 9;
		for (int p = -1; p <= 1; p++) for (int q = -1; q <= 1; q++) for (int r = -1; r <= 1; r++) {
			int X = i + p, Y = j + q, Z = k + r;
			double dx = X + hash(X, Y, Z) - x, dy = Y + hash(X + 31, Y, Z) - y, dz = Z + hash(X, Y + 57, Z) - z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (d < a) {
				b = a;
				a = d;
			} else if (d < b) b = d;
		}
		return b - a;
	}

	// ------------------------------------------------------------ Ein Teil der Figur
	private record Op(int kind, F f, F g, Mat m, double k, double t) {}

	static final class Part {
		final int bone, mode;
		final double cell;
		boolean mirror, thin;
		double[] lo, hi, pivot = {0, 0, 0};
		private final List<Op> ops = new ArrayList<>();
		F weight = (x, y, z) -> 0;
		/** Andere Teile, die Schatten auf dieses werfen. */
		final List<Part> near = new ArrayList<>();

		Part(int bone, int mode, double cell, double x0, double y0, double z0, double x1, double y1, double z1) {
			this.bone = bone;
			this.mode = mode;
			this.cell = cell;
			lo = new double[]{x0, y0, z0};
			hi = new double[]{x1, y1, z1};
		}

		/** Dünne Teile (Flügel, Knochen) auch von weitem fein genug bauen. */
		Part thin() {
			thin = true;
			return this;
		}

		Part mirror() {
			mirror = true;
			return this;
		}

		Part pivot(double x, double y, double z) {
			pivot = new double[]{x, y, z};
			return this;
		}

		Part weight(F f) {
			weight = f;
			return this;
		}

		/** Form dazu, weich verschmolzen. */
		Part add(double k, Mat m, F... f) {
			for (F g : f) ops.add(new Op(0, g, null, m, k, 0));
			return this;
		}

		/** Form wegschneiden; m = Farbe der Schnittfläche (null = bleibt). */
		Part cut(double k, Mat m, F... f) {
			for (F g : f) ops.add(new Op(1, g, null, m, k, 0));
			return this;
		}

		/** Was bisher da ist, innerhalb des Bereichs um t dicker machen: Kleidung, Platten, Riemen. */
		Part layer(double t, double k, Mat m, F region) {
			ops.add(new Op(2, region, null, m, k, t));
			return this;
		}

		/** Nur anmalen. */
		Part paint(Mat m, F region) {
			ops.add(new Op(3, region, null, m, 0, 0));
			return this;
		}

		/** Oberfläche im Bereich verformen: disp > 0 drückt nach außen. */
		Part bump(F region, double soft, F disp) {
			ops.add(new Op(4, region, disp, null, soft, 0));
			return this;
		}

		/** out: r, g, b (0..1), Material. Ergebnis ist der Abstand. */
		double eval(double x, double y, double z, double[] out) {
			double d = 1e3, r = 0, g = 0, b = 0, type = -1;
			int id = 0, at = 0;
			for (Op o : ops) {
				at++;
				double e = o.f.d(x, y, z), h = 0;
				switch (o.kind) {
					case 0 -> {
						h = o.k <= 0 ? e < d ? 1 : 0 : Math.max(0, Math.min(1, .5 + .5 * (d - e) / o.k));
						d = smin(d, e, o.k);
					}
					case 1 -> {
						double c = -e;
						h = c > d - 1e-3 ? 1 : 0;
						d = -smin(-d, -c, o.k);
					}
					case 2 -> {
						double c = -smin(-(d - o.t), -e, o.k);
						h = c < d ? 1 : 0;
						d = Math.min(d, c);
					}
					case 3 -> h = out == null ? 0 : step(.3, -.3, e);
					default -> {
						double w = o.k <= 0 ? e < 0 ? 1 : 0 : step(0, -o.k, e);
						if (w > 0 && Math.abs(d) < 2) d -= w * o.g.d(x, y, z);
					}
				}
				if (out != null && o.m != null && h > 0) {
					// Fell, Haut und Schuppen gehen weich ineinander über, alles andere hat scharfe Kanten
					boolean soft = o.m.type == type && (type == FigShade.FUR || type == FigShade.SKIN || type == FigShade.SCALE);
					if (!soft) {
						h = h > .5 ? 1 : 0;
						if (h > 0) id = at;
					}
					double s = o.m.tone == null ? 1 : o.m.tone.d(x, y, z);
					r += ((o.m.rgb >> 16 & 255) / 255.0 * s - r) * h;
					g += ((o.m.rgb >> 8 & 255) / 255.0 * s - g) * h;
					b += ((o.m.rgb & 255) / 255.0 * s - b) * h;
					if (h > .5) type = o.m.type;
				}
			}
			if (out != null) {
				out[0] = r;
				out[1] = g;
				out[2] = b;
				out[3] = type;
				out[4] = id;
			}
			return d;
		}

		double d(double x, double y, double z) {
			return eval(x, y, z, null);
		}

		/** Teile, mit denen dieses nahtlos verschmilzt (Schulter, Hüfte). */
		final List<Part> join = new ArrayList<>();
		double joinK = 1.2;

		/** Nur an der Schulter verschmelzen, nicht dort, wo der Arm neben dem Bauch hängt. */
		private double joinAt(Part p, double y) {
			return bone == FigMesh.ARM || p.bone == FigMesh.ARM ? joinK * step(21.3, 23.6, y) : joinK;
		}

		/** Abstand mit Übergang zu den Nachbarteilen. */
		private double joined(double x, double y, double z) {
			double d = d(x, y, z), b = 0;
			if (d > 2.5) return d;
			for (Part p : join) {
				double k = joinAt(p, y), h = k < .05 ? 0 : k - Math.abs(d - p.d(p.mirror ? Math.abs(x) : x, y, z));
				if (h > 0) b = Math.max(b, h * h / k / 4);
			}
			return d - b;
		}

		/** Form von beiden zusammen, für weiches Licht über die Naht hinweg. */
		private double whole(double x, double y, double z) {
			double d = d(x, y, z), o = d;
			for (Part p : join) {
				double k = joinAt(p, y);
				if (k > .05) o = Math.min(o, smin(Math.min(d, 9), Math.max(p.d(p.mirror ? Math.abs(x) : x, y, z), d - k), k));
			}
			return o;
		}

		private double[] normal(double x, double y, double z, double e) {
			double a = whole(x + e, y - e, z - e), b = whole(x - e, y - e, z + e), c = whole(x - e, y + e, z - e), f = whole(x + e, y + e, z + e);
			double nx = a - b - c + f, ny = -a - b + c + f, nz = -a + b - c + f, l = Math.sqrt(nx * nx + ny * ny + nz * nz);
			return l < 1e-12 ? new double[]{0, 1, 0} : new double[]{nx / l, ny / l, nz / l};
		}

		private double shade(double x, double y, double z) {
			double o = d(x, y, z);
			for (Part p : near) {
				if (x < p.lo[0] - 2 && !p.mirror || y < p.lo[1] - 2 || y > p.hi[1] + 2) continue;
				o = Math.min(o, p.d(p.mirror ? Math.abs(x) : x, y, z));
			}
			return o;
		}

		/** Glattes Netz: ein Punkt je Zelle an der Oberfläche, danach genau auf die Form geschoben. */
		FigMesh.Part mesh(double scale) {
			double c = cell * scale;
			int nx = (int) Math.ceil((hi[0] - lo[0]) / c) + 1, ny = (int) Math.ceil((hi[1] - lo[1]) / c) + 1, nz = (int) Math.ceil((hi[2] - lo[2]) / c) + 1;
			double[] g = new double[nx * ny * nz];
			java.util.stream.IntStream.range(0, nz).parallel().forEach(k -> {
				for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) g[(k * ny + j) * nx + i] = joined(lo[0] + i * c, lo[1] + j * c, lo[2] + k * c);
			});
			int[] id = new int[g.length];
			List<double[]> v = new ArrayList<>();
			int sy = nx, sz = nx * ny;
			for (int k = 0; k < nz - 1; k++) for (int j = 0; j < ny - 1; j++) for (int i = 0; i < nx - 1; i++) {
				int q = k * sz + j * sy + i, in = 0;
				id[q] = -1;
				for (int a = 0; a < 8; a++) if (g[q + (a & 1) + (a >> 1 & 1) * sy + (a >> 2) * sz] < 0) in++;
				if (in == 0 || in == 8) continue;
				double x = 0, y = 0, z = 0;
				int n = 0;
				for (int a = 0; a < 8; a++) for (int b = 1; b < 8; b <<= 1) {
					if ((a & b) != 0) continue;
					int e = a | b;
					double p = g[q + (a & 1) + (a >> 1 & 1) * sy + (a >> 2) * sz], w = g[q + (e & 1) + (e >> 1 & 1) * sy + (e >> 2) * sz];
					if (p < 0 == w < 0) continue;
					double t = p / (p - w);
					x += (a & 1) + (b == 1 ? t : 0);
					y += (a >> 1 & 1) + (b == 2 ? t : 0);
					z += (a >> 2) + (b == 4 ? t : 0);
					n++;
				}
				id[q] = v.size();
				v.add(new double[]{lo[0] + (i + x / n) * c, lo[1] + (j + y / n) * c, lo[2] + (k + z / n) * c});
			}
			List<int[]> quads = new ArrayList<>();
			for (int k = 1; k < nz - 1; k++) for (int j = 1; j < ny - 1; j++) for (int i = 1; i < nx - 1; i++) {
				int q = k * sz + j * sy + i;
				boolean in = g[q] < 0;
				if (in != g[q + 1] < 0) face(quads, in, id[q], id[q - sy], id[q - sy - sz], id[q - sz]);
				if (in != g[q + sy] < 0) face(quads, in, id[q], id[q - sz], id[q - sz - 1], id[q - 1]);
				if (in != g[q + sz] < 0) face(quads, in, id[q], id[q - 1], id[q - 1 - sy], id[q - sy]);
			}
			java.util.stream.IntStream.range(0, v.size()).parallel().forEach(i -> settle(v.get(i), c, c * .8));
			// Punkte genau auf die Farbgrenzen ziehen, dann bekommt jede Fläche ihre eigene, scharfe Farbe
			int n0 = v.size();
			int[] id0 = new int[n0];
			java.util.stream.IntStream.range(0, n0).parallel().forEach(i -> id0[i] = paintAt(v.get(i)));
			double[][] to = new double[n0][];
			for (int[] q : quads) for (int a = 0; a < 4; a++) {
				int s = q[a], e = q[(a + 1) % 4];
				if (id0[s] == id0[e] || s > e) continue;
				double[] A = v.get(s), B = v.get(e);
				double l = 0, h = 1;
				for (int it = 0; it < 7; it++) {
					double m = (l + h) / 2;
					if (paintAt(new double[]{A[0] + (B[0] - A[0]) * m, A[1] + (B[1] - A[1]) * m, A[2] + (B[2] - A[2]) * m}) == id0[s]) l = m;
					else h = m;
				}
				int w = l < .5 ? s : e;
				if (to[w] == null) to[w] = new double[4];
				for (int k = 0; k < 3; k++) to[w][k] += A[k] + (B[k] - A[k]) * l;
				to[w][3]++;
			}
			java.util.stream.IntStream.range(0, n0).parallel().forEach(i -> {
				if (to[i] == null) return;
				double[] p = v.get(i);
				for (int k = 0; k < 3; k++) p[k] = to[i][k] / to[i][3];
				settle(p, c, c * .15);
			});
			List<int[]> cut = new ArrayList<>();
			for (int[] q : quads) {
				int d1 = (to[q[0]] != null ? 1 : 0) + (to[q[2]] != null ? 1 : 0), d2 = (to[q[1]] != null ? 1 : 0) + (to[q[3]] != null ? 1 : 0), s = d1 == 2 && d2 < 2 ? 0 : d2 == 2 && d1 < 2 ? 1 : -1;
				if (s >= 0) {
					int[] x = {q[s], q[s + 1], q[s + 2], q[s + 2]}, y = {q[s + 2], q[(s + 3) % 4], q[s], q[s]};
					int px = paintAt(mid(v, x)), py = paintAt(mid(v, y));
					if (px != py) {
						cut.add(new int[]{x[0], x[1], x[2], x[3], px});
						cut.add(new int[]{y[0], y[1], y[2], y[3], py});
						continue;
					}
				}
				cut.add(new int[]{q[0], q[1], q[2], q[3], paintAt(mid(v, q))});
			}
			java.util.Map<Long, Integer> at = new java.util.HashMap<>();
			List<double[]> own = new ArrayList<>();
			FigMesh.Part o = new FigMesh.Part();
			o.quad = new int[cut.size() * 4];
			for (int i = 0; i < cut.size(); i++) {
				int[] q = cut.get(i);
				double[] m = mid(v, q);
				for (int a = 0; a < 4; a++) {
					int f = a;
					o.quad[i * 4 + a] = at.computeIfAbsent((long) q[a] << 20 | q[4], k -> {
						double[] p = v.get(q[f]);
						own.add(new double[]{p[0], p[1], p[2], m[0], m[1], m[2], q[4]});
						return own.size() - 1;
					});
				}
			}
			int n = own.size();
			o.bone = bone;
			o.mode = mode;
			o.mirror = mirror;
			for (int i = 0; i < 3; i++) o.pivot[i] = (float) pivot[i];
			o.pos = new float[n * 3];
			o.nrm = new float[n * 3];
			o.col = new int[n];
			o.mat = new byte[n];
			o.ao = new float[n];
			o.w = new float[n];
			java.util.stream.IntStream.range(0, n).parallel().forEach(i -> {
				double[] p = own.get(i), m = normal(p[0], p[1], p[2], Math.max(.05, c * .30)), out = new double[5];
				// Farbe dieser Fläche: vom Punkt aus so weit zur Mitte, bis sie stimmt
				for (double k = .05; ; k += .19) {
					eval(p[0] + (p[3] - p[0]) * k - m[0] * .015, p[1] + (p[4] - p[1]) * k - m[1] * .015, p[2] + (p[5] - p[2]) * k - m[2] * .015, out);
					if (out[4] == p[6] || k > .99) break;
				}
				double occ = 0, w = 1;
				for (int a = 1; a <= 5; a++) {
					double h = .12 + a * a * .11;
					occ += Math.max(0, h - shade(p[0] + m[0] * h, p[1] + m[1] * h, p[2] + m[2] * h)) / h * w;
					w *= .72;
				}
				for (int a = 0; a < 3; a++) {
					o.pos[i * 3 + a] = (float) p[a];
					o.nrm[i * 3 + a] = (float) m[a];
				}
				o.ao[i] = (float) Math.max(.06, Math.min(1, 1 - occ * .42));
				o.col[i] = by(out[0]) << 16 | by(out[1]) << 8 | by(out[2]);
				o.mat[i] = (byte) Math.max(0, out[3]);
				o.w[i] = (float) Math.max(0, Math.min(1, weight.d(p[0], p[1], p[2])));
			});
			if (n > 65535) throw new IllegalStateException("zu viele Punkte: " + n);
			return o;
		}

		private static double[] mid(List<double[]> v, int[] q) {
			double[] m = new double[3];
			int n = q[2] == q[3] ? 3 : 4;
			for (int a = 0; a < n; a++) for (int k = 0; k < 3; k++) m[k] += v.get(q[a])[k] / n;
			return m;
		}

		/** Nummer der Farbe an dieser Stelle. */
		private int paintAt(double[] p) {
			double[] o = new double[5];
			eval(p[0], p[1], p[2], o);
			return (int) o[4];
		}

		/** Punkt genau auf die Oberfläche schieben, aber nie weiter als lim, sonst klappen Flächen um. */
		private void settle(double[] p, double c, double lim) {
			double x = p[0], y = p[1], z = p[2], h = c * .25;
			for (int it = 0; it < 4; it++) {
				double a = joined(p[0] + h, p[1] - h, p[2] - h), b = joined(p[0] - h, p[1] - h, p[2] + h), q = joined(p[0] - h, p[1] + h, p[2] - h), f = joined(p[0] + h, p[1] + h, p[2] + h), nx = a - b - q + f, ny = -a - b + q + f, nz = -a + b - q + f, l = Math.sqrt(nx * nx + ny * ny + nz * nz);
				if (l < 1e-9) break;
				double e = Math.max(-c * .5, Math.min(c * .5, joined(p[0], p[1], p[2]))) / l;
				p[0] -= nx * e;
				p[1] -= ny * e;
				p[2] -= nz * e;
			}
			p[0] = Math.max(x - lim, Math.min(x + lim, p[0]));
			p[1] = Math.max(y - lim, Math.min(y + lim, p[1]));
			p[2] = Math.max(z - lim, Math.min(z + lim, p[2]));
		}

		private static void face(List<int[]> l, boolean in, int a, int b, int c, int d) {
			if (a < 0 || b < 0 || c < 0 || d < 0) return;
			l.add(in ? new int[]{a, b, c, d} : new int[]{a, d, c, b});
		}

		private static int by(double v) {
			return (int) Math.round(Math.max(0, Math.min(1, v)) * 255);
		}
	}
}
