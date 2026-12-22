package net.henrysmod;

import static net.henrysmod.SkyPresets.*;

/** 50 weitere Himmel, zusammengesetzt aus Bausteinen (Verlauf, Wolken, Sterne, Polarlicht, Nebel, Planeten ...). */
final class SkyMore {
	private SkyMore() {
	}

	/** Baukasten für einen Himmel. */
	static final class S implements Dir {
		final String name;
		boolean night;
		double[] g = {-1, 0x101418, 0, 0x8AB0E0, 1, 0x3A6AC0};
		int ground = 0x30343C;
		double stars;
		double cScale, cCover = 0.55, cSoft = 0.18, cStretch = 1, cAlpha = 0.9, cMaxY = 2;
		int cLit = 0xFFFFFF, cDark = 0x8A94A8;
		int seed = 1;
		int aur1 = -1, aur2;
		int neb1 = -1, neb2 = -1, neb3 = -1;
		double nebAmt = 0.6;
		int milky = -1;
		double[] sun;
		int sunCol;
		double sunR, sunGlow = 0.5;
		boolean eclipse;
		double[] moon;
		int moonCol;
		double moonR;
		double[] moon2;
		int moon2Col;
		double moon2R;
		double[] planet;
		int pc1, pc2;
		double pr;
		boolean ring;
		double[] halo;
		int haloCol;
		double haloR, haloW;
		boolean rainbow;
		boolean caustics;
		int horizonGlow = -1;
		double horizonAmt;

		// ---- Superhelden- & Wallpaper-Bausteine ----
		int skyCol = -1, skyLight;
		double skyH = 0.1, skyLit = 0.35;
		int beamCol = -1, beams;
		double[] emblem;
		int emblemCol;
		double emblemR;
		int toneCol = -1;
		double toneAmt;
		double[] pop;
		int popCol;
		int webCol = -1;
		double[] webAt;
		int gridCol = -1;
		int glitch = 0;
		int fogCol = -1;
		double fogAmt;
		/** Welche Vögel an diesem Himmel fliegen: 0 = keine, 1 = Vögel, 2 = Raben, 3 = Möwen. */
		static final java.util.Map<String, Integer> BIRDS = new java.util.HashMap<>();

		S(String name) {
			this.name = name;
		}

		/** Stadt-Silhouette rundherum am Horizont mit leuchtenden Fenstern. */
		S skyline(int col, int light, double height, double lit) {
			skyCol = col;
			skyLight = light;
			skyH = height;
			skyLit = lit;
			return this;
		}

		/** Suchscheinwerfer, die aus der Stadt in den Himmel strahlen. */
		S beams(int col, int n) {
			beamCol = col;
			beams = n;
			return this;
		}

		/** Leuchtendes Helden-Zeichen (Stern im Kreis) in den Wolken. */
		S emblem(double x, double y, double z, int col, double r) {
			emblem = norm(x, y, z);
			emblemCol = col;
			emblemR = r;
			return this;
		}

		/** Comic-Punkteraster. */
		S halftone(int col, double amt) {
			toneCol = col;
			toneAmt = amt;
			return this;
		}

		/** Pop-Art-Strahlen um eine Richtung. */
		S pop(double x, double y, double z, int col) {
			pop = norm(x, y, z);
			popCol = col;
			return this;
		}

		/** Großes Netz über den Himmel gespannt. */
		S web(double x, double y, double z, int col) {
			webAt = norm(x, y, z);
			webCol = col;
			return this;
		}

		/** Neon-Gitter auf dem Boden (Synthwave). */
		S grid(int col) {
			gridCol = col;
			return this;
		}

		/** Nebel: Himmel wird zum Horizont hin milchig. */
		S fog(int col, double amt) {
			fogCol = col;
			fogAmt = amt;
			return this;
		}

		S birds(int kind) {
			BIRDS.put(name, kind);
			return this;
		}

		S glitch() {
			glitch = 1;
			return this;
		}

		private static double h2(int a, int b) {
			int n = a * 374761393 + b * 668265263;
			n = (n ^ (n >>> 13)) * 1274126177;
			return ((n ^ (n >>> 16)) & 0x7fffffff) / (double) 0x7fffffff;
		}

		private static double frac(double v) {
			return v - Math.floor(v);
		}

		/** Lokale Koordinaten in der Tangentialebene um Richtung e: {u, v} (in tan-Einheiten) oder null hinter. */
		private static double[] tan(double x, double y, double z, double[] e) {
			double dp = x * e[0] + y * e[1] + z * e[2];
			if (dp <= 0.05) return null;
			double[] e1 = Math.abs(e[1]) > 0.9 ? norm(1, 0, 0) : norm(-e[2], 0, e[0]);
			double[] e2 = {e[1] * e1[2] - e[2] * e1[1], e[2] * e1[0] - e[0] * e1[2], e[0] * e1[1] - e[1] * e1[0]};
			return new double[]{(x * e1[0] + y * e1[1] + z * e1[2]) / dp, (x * e2[0] + y * e2[1] + z * e2[2]) / dp};
		}

		private void heroFx(double[] c, double x, double y, double z) {
			double az = Math.atan2(x, -z), azN = (az + Math.PI) / (Math.PI * 2);
			if (toneCol != -1) {
				double k = 70, cu = azN * k * 4, cv = y * k;
				double fx = frac(cu) - 0.5, fy = frac(cv) - 0.5;
				double rad = 0.48 * (0.25 + 0.75 * smooth(0.9, 0, Math.abs(y)));
				double d = Math.sqrt(fx * fx + fy * fy);
				blend(c, toneCol, (1 - smooth(rad - 0.06, rad, d)) * toneAmt);
			}
			if (pop != null) {
				double[] t = tan(x, y, z, pop);
				if (t != null) {
					double phi = Math.atan2(t[1], t[0]);
					double st = Math.sin(phi * 14);
					blend(c, popCol, smooth(-0.05, 0.05, st) * 0.55 * smooth(0.05, 0.35, Math.sqrt(t[0] * t[0] + t[1] * t[1])));
				}
			}
			if (glitch > 0) {
				int band = (int) Math.floor((y + 1) * 60);
				double g1 = h2(band, 7);
				if (g1 > 0.82) {
					int col = g1 > 0.94 ? 0xFF2A6A : g1 > 0.88 ? 0x2AF0FF : 0xF0F0F0;
					double seg = h2(band, (int) Math.floor(azN * 18));
					if (seg > 0.4) blend(c, col, 0.35);
				}
			}
			if (webCol != -1) {
				double[] t = tan(x, y, z, webAt);
				if (t != null) {
					double rho = Math.sqrt(t[0] * t[0] + t[1] * t[1]), phi = Math.atan2(t[1], t[0]);
					int n = 12;
					double step = Math.PI * 2 / n, k = Math.floor(phi / step + 0.5);
					double dl = rho * Math.abs(Math.sin(phi - k * step));
					double line = 1 - smooth(0.0025, 0.006, dl);
					double local = (phi / step) - Math.floor(phi / step);
					double sag = 1 - 0.12 * Math.sin(local * Math.PI);
					double ring = 0;
					for (int i = 1; i <= 9; i++) {
						double rr = i * 0.19 * sag;
						ring = Math.max(ring, 1 - smooth(0.003, 0.007, Math.abs(rho - rr)));
					}
					double fade = 1 - smooth(1.4, 1.9, rho);
					blend(c, webCol, Math.max(line, ring) * fade * 0.9);
				}
			}
			if (beamCol != -1 && y > -0.02) {
				for (int b = 0; b < beams; b++) {
					double a0 = h2(b, 31) * Math.PI * 2, tilt = 0.25 + 0.5 * h2(b, 32);
					double[] d = norm(Math.sin(a0) * Math.cos(1.2 - tilt), Math.sin(1.2 - tilt) + 0.6, -Math.cos(a0) * Math.cos(1.2 - tilt));
					double[] base = norm(Math.sin(a0), 0, -Math.cos(a0));
					double[] n = norm(base[1] * d[2] - base[2] * d[1], base[2] * d[0] - base[0] * d[2], base[0] * d[1] - base[1] * d[0]);
					double off = Math.abs(x * n[0] + y * n[1] + z * n[2]);
					double side = x * base[0] + z * base[2];
					if (side <= 0) continue;
					double width = 0.02 + 0.05 * y;
					add(c, beamCol, Math.exp(-Math.pow(off / width, 2)) * 0.45 * (1 - smooth(0.3, 0.95, y)));
				}
			}
			if (emblem != null) {
				double[] t = tan(x, y, z, emblem);
				if (t != null) {
					double rr = Math.sqrt(t[0] * t[0] + t[1] * t[1]) / Math.tan(emblemR), phi = Math.atan2(t[1], t[0]) + Math.PI / 2;
					add(c, emblemCol, Math.exp(-rr * 1.2) * 0.35);
					double ringD = Math.abs(rr - 0.92);
					double starR = 0.32 + 0.38 * Math.pow(Math.abs(Math.cos(phi * 5 / 2)), 3);
					double inStar = 1 - smooth(starR - 0.04, starR, rr);
					double disc = 1 - smooth(0.98, 1.02, rr);
					// heller Lichtkreis, das Zeichen bleibt als dunkle Form darin stehen
					blend(c, mix(emblemCol, 0xFFFFFF, 0.45), disc * (1 - inStar) * 0.85);
					blend(c, mix(emblemCol, 0x000000, 0.75), disc * inStar * 0.9);
					add(c, 0xFFFFFF, (1 - smooth(0.0, 0.05, ringD)) * 0.4);
				}
			}
			if (skyCol != -1 && y < skyH * 1.6 + 0.05 && y > -0.4) {
				// hintere Reihe: höher, etwas heller (Dunst), vordere Reihe: dunkel mit Fenstern
				for (int layer = 0; layer < 2; layer++) {
					int bins = layer == 0 ? 70 : 110;
					double shift = layer == 0 ? 0.37 : 0;
					double pos = (azN + shift) * bins;
					int bin = (int) Math.floor(pos);
					double fr = pos - bin;
					double hb = 0.02 + skyH * (0.3 + 0.7 * Math.pow(h2(bin, 3 + layer * 17), 1.4)) * (layer == 0 ? 1.35 : 1);
					if (h2(bin, 9 + layer) > 0.9) hb += skyH * 0.45;
					double w0 = 0.06 + 0.12 * h2(bin, 11 + layer);
					if (fr < w0 || fr > 1 - w0 * 0.5) hb *= 0.55;
					boolean antenna = layer == 1 && h2(bin, 5) > 0.82 && y < hb + skyH * 0.3 && Math.abs(fr - 0.5) < 0.03;
					if (!(y < hb || antenna)) continue;
					int col = layer == 0 ? mix(skyCol, out(c), 0.35) : skyCol;
					double wx = frac(pos * 7), wy = frac(y * 170);
					if (!antenna && wx > 0.25 && wx < 0.7 && wy > 0.2 && wy < 0.7 && y < hb - 0.008 && y > 0.004) {
						int wcol = (int) Math.floor(pos * 7), wrow = (int) Math.floor(y * 170);
						if (h2(wcol + layer * 999, wrow) < skyLit * (layer == 0 ? 0.6 : 1)) col = mix(col, skyLight, (layer == 0 ? 0.35 : 0.6) + 0.4 * h2(wrow, wcol));
					}
					if (antenna && y > hb + skyH * 0.27) col = 0xFF3030;
					double[] k = c3(col);
					for (int i = 0; i < 3; i++) c[i] = k[i];
				}
			}
		}

		private void gridFloor(double[] c, double x, double y, double z) {
			if (gridCol == -1 || y >= -0.005) return;
			double t = -1 / y, gx = x * t, gz = z * t;
			double dist = Math.sqrt(gx * gx + gz * gz);
			double lw = 0.03 + dist * 0.004;
			double l = Math.max(1 - smooth(0, lw, Math.abs(frac(gx * 0.5) - 0.5) * 2 - (1 - lw * 2)), 0);
			double lx = Math.abs(frac(gx * 0.5) - 0.5), lz = Math.abs(frac(gz * 0.5) - 0.5);
			double line = Math.max(smooth(0.5 - lw, 0.5, lx), smooth(0.5 - lw, 0.5, lz));
			double fade = Math.exp(-dist * 0.02);
			add(c, gridCol, line * fade * 1.2 + Math.exp(-Math.abs(y) * 30) * 0.4);
		}

		S grad(double... st) {
			g = st;
			return this;
		}

		S ground(int c) {
			ground = c;
			return this;
		}

		S night() {
			night = true;
			if (ground == 0x30343C) ground = 0x05060A;
			return this;
		}

		S stars(double d) {
			stars = d;
			return this;
		}

		S clouds(double scale, double cover, double stretch, int lit, int dark, double alpha) {
			cScale = scale;
			cCover = cover;
			cStretch = stretch;
			cLit = lit;
			cDark = dark;
			cAlpha = alpha;
			return this;
		}

		S lowClouds(double maxY) {
			cMaxY = maxY;
			return this;
		}

		S seed(int s) {
			seed = s;
			return this;
		}

		S aurora(int a, int b) {
			aur1 = a;
			aur2 = b;
			return this;
		}

		S nebula(int a, int b, int c, double amt) {
			neb1 = a;
			neb2 = b;
			neb3 = c;
			nebAmt = amt;
			return this;
		}

		S milky(int col) {
			milky = col;
			return this;
		}

		S sun(double x, double y, double z, int col, double r, double glow) {
			sun = norm(x, y, z);
			sunCol = col;
			sunR = r;
			sunGlow = glow;
			return this;
		}

		S eclipse() {
			eclipse = true;
			return this;
		}

		S moon(double x, double y, double z, int col, double r) {
			moon = norm(x, y, z);
			moonCol = col;
			moonR = r;
			return this;
		}

		S moon2(double x, double y, double z, int col, double r) {
			moon2 = norm(x, y, z);
			moon2Col = col;
			moon2R = r;
			return this;
		}

		S planet(double x, double y, double z, int c1, int c2, double r, boolean ring) {
			planet = norm(x, y, z);
			pc1 = c1;
			pc2 = c2;
			pr = r;
			this.ring = ring;
			return this;
		}

		S halo(double x, double y, double z, int col, double r, double w) {
			halo = norm(x, y, z);
			haloCol = col;
			haloR = r;
			haloW = w;
			return this;
		}

		S rainbow() {
			rainbow = true;
			return this;
		}

		S caustics() {
			caustics = true;
			return this;
		}

		S horizon(int col, double amt) {
			horizonGlow = col;
			horizonAmt = amt;
			return this;
		}

		private static void disc(double[] c, double x, double y, double z, double[] dir, int col, double r, int seed) {
			double a = ang(x, y, z, dir);
			if (a > r + 0.01) return;
			double crater = fbm(x * 45, y * 45, z * 45, 4, seed);
			double limb = Math.sqrt(Math.max(0, 1 - (a / r) * (a / r)));
			int m = mix(mix(col, 0x000000, 0.35), col, 0.4 + 0.6 * limb);
			m = mix(m, mix(col, 0x000000, 0.4), smooth(0.5, 0.75, crater) * 0.5);
			blend(c, m, 1 - smooth(r * 0.94, r, a));
		}

		@Override
		public int at(double x, double y, double z) {
			double[] c = SkyPresets.grad(y, g);
			if (horizonGlow != -1) add(c, horizonGlow, Math.exp(-Math.abs(y) * 9) * horizonAmt);
			double vis = smooth(-0.03, 0.18, y);
			if (neb1 != -1) {
				double wx = fbm(x * 1.5, y * 1.5, z * 1.5, 4, seed + 101), wy = fbm(x * 1.5 + 5, y * 1.5, z * 1.5, 4, seed + 102);
				double n1 = fbm(x * 2.2 + wx * 1.8, y * 2.2 + wy * 1.8, z * 2.2, 6, seed + 103);
				double n2 = fbm(x * 3.1 - wy * 1.5, y * 3.1, z * 3.1 + wx * 1.5, 6, seed + 104);
				add(c, neb1, smooth(0.45, 0.8, n1) * nebAmt * vis);
				if (neb2 != -1) add(c, neb2, smooth(0.55, 0.85, n2) * nebAmt * 0.8 * vis);
				if (neb3 != -1) add(c, neb3, smooth(0.5, 0.8, (n1 + n2) / 2) * nebAmt * 0.45 * vis);
			}
			if (milky != -1) {
				double[] gn = norm(0.35, 0.55, 0.75);
				double gd = x * gn[0] + y * gn[1] + z * gn[2];
				double dust = fbm(x * 3, y * 3, z * 3, 6, seed + 9);
				double band = Math.exp(-Math.pow(gd / (0.2 + 0.08 * dust), 2));
				add(c, milky, band * (0.25 + 0.6 * dust) * vis);
				if (stars > 0) add(c, 0xFFFFFF, starField(x, y, z, band * 3) * vis);
			}
			if (stars > 0) add(c, 0xFFFFFF, starField(x, y, z, stars) * vis);
			if (aur1 != -1) {
				double hl = Math.sqrt(x * x + z * z) + 1e-6;
				double qx = x / hl * 2.2, qz = z / hl * 2.2;
				double base = 0.18 + 0.12 * (fbm(qx * 0.8, 0, qz * 0.8, 3, seed + 41) - 0.5) * 2;
				double rib = smooth(0.42, 0.7, fbm(qx * 1.3, 1.7, qz * 1.3, 4, seed + 42));
				double rays = 0.6 + 0.4 * fbm(qx * 9, 0.3, qz * 9, 3, seed + 43);
				double v = y - base;
				double prof = v < 0 ? Math.exp(-Math.pow(v / 0.03, 2)) : Math.exp(-v / 0.22);
				double a = rib * rays * prof * smooth(0, 0.08, y);
				double[] k1 = c3(aur1), k2 = c3(aur2);
				double top = smooth(0, 0.3, v);
				for (int i = 0; i < 3; i++) c[i] += (k1[i] + (k2[i] - k1[i]) * top) * a * 1.1;
			}
			if (halo != null) {
				double a = ang(x, y, z, halo);
				add(c, haloCol, Math.exp(-Math.pow((a - haloR) / haloW, 2)) * 0.9 + Math.exp(-a * 5) * 0.15);
			}
			if (sun != null) {
				double a = ang(x, y, z, sun);
				add(c, sunCol, Math.exp(-a * 4) * sunGlow);
				add(c, mix(sunCol, 0xFFFFFF, 0.5), Math.exp(-a * 22) * sunGlow * 1.6);
				if (eclipse) {
					add(c, 0xFFF4E0, Math.exp(-Math.max(0, a - sunR) * 60) * 0.9);
					blend(c, 0x050505, 1 - smooth(sunR * 0.96, sunR, a));
				} else blend(c, mix(sunCol, 0xFFFFFF, 0.7), 1 - smooth(sunR * 0.85, sunR, a));
			}
			if (moon != null) {
				add(c, moonCol, Math.exp(-ang(x, y, z, moon) * 6) * 0.25);
				disc(c, x, y, z, moon, moonCol, moonR, seed + 7);
			}
			if (moon2 != null) disc(c, x, y, z, moon2, moon2Col, moon2R, seed + 8);
			if (planet != null) {
				double a = ang(x, y, z, planet);
				if (a < pr + 0.01) {
					double lat = (y - planet[1]) / pr;
					double bands = fbm(0, lat * 3, 0.5, 4, seed + 133) + 0.25 * Math.sin(lat * 9);
					double limb = Math.sqrt(Math.max(0, 1 - (a / pr) * (a / pr)));
					int pcol = mix(pc2, pc1, bands);
					pcol = mix(0x000000, pcol, 0.15 + 0.85 * limb);
					blend(c, pcol, 1 - smooth(pr * 0.97, pr, a));
				}
				add(c, pc1, Math.exp(-Math.max(0, a - pr) * 25) * 0.12);
				double dp = x * planet[0] + y * planet[1] + z * planet[2];
				if (ring && dp > 0) {
					double[] e1 = norm(-planet[2], 0, planet[0]);
					double[] e2 = {planet[1] * e1[2] - planet[2] * e1[1], planet[2] * e1[0] - planet[0] * e1[2], planet[0] * e1[1] - planet[1] * e1[0]};
					double u = (x * e1[0] + y * e1[1] + z * e1[2]) / dp, v = (x * e2[0] + y * e2[1] + z * e2[2]) / dp;
					double tp = Math.tan(pr), th = 0.45;
					double ru = u * Math.cos(th) + v * Math.sin(th), rv = (-u * Math.sin(th) + v * Math.cos(th)) / 0.28;
					double ringR = Math.sqrt(ru * ru + rv * rv) / tp, rr = Math.sqrt(u * u + v * v) / tp;
					double band = smooth(1.35, 1.42, ringR) * (1 - smooth(2.05, 2.15, ringR)) * (0.55 + 0.45 * Math.sin(ringR * 40));
					if (rv >= 0 && rr < 1) band = 0;
					blend(c, mix(pc1, 0xFFFFFF, 0.4), band * 0.75);
				}
			}
			if (rainbow && sun != null) {
				double anti = Math.toDegrees(ang(x, y, z, new double[]{-sun[0], -sun[1], -sun[2]}));
				double t = (anti - 40.2) / 2.6;
				if (t > -0.3 && t < 1.3 && y > 0) {
					int[] cols = {0x8A4CE0, 0x3C6CF0, 0x3CC0E0, 0x5CE06C, 0xF0E04C, 0xF0963C, 0xE83C3C};
					double f = Math.max(0, Math.min(1, t)) * (cols.length - 1);
					int i0 = (int) Math.floor(f), i1 = Math.min(cols.length - 1, i0 + 1);
					blend(c, mix(cols[i0], cols[i1], f - i0), smooth(-0.3, 0.05, t) * (1 - smooth(0.95, 1.3, t)) * 0.45 * smooth(0, 0.1, y));
				}
			}
			if (cScale > 0 && y < cMaxY) {
				double cl = SkyPresets.clouds(x, y, z, cScale, cCover, cSoft, seed + 51, cStretch);
				if (cMaxY < 2) cl *= 1 - smooth(cMaxY * 0.5, cMaxY, y);
				if (cl > 0) {
					double sh = fbm(x * 8, y * 8, z * 8, 3, seed + 52);
					int col = mix(cDark, cLit, 0.35 + 0.65 * sh);
					if (sun != null && !eclipse) col = mix(col, mix(sunCol, 0xFFFFFF, 0.3), Math.exp(-ang(x, y, z, sun) * 3) * 0.6);
					blend(c, col, cl * cAlpha);
				}
			}
			if (caustics) {
				double n = Math.abs(fbm(x * 6, y * 6 + 3, z * 6, 4, seed + 61) - 0.5) * 2;
				add(c, 0xC8FFF8, Math.pow(1 - n, 8) * 0.35 * smooth(0, 0.6, y));
			}
			heroFx(c, x, y, z);
			if (fogCol != -1) blend(c, fogCol, fogAmt * (0.35 + 0.65 * Math.exp(-Math.abs(y) * 3.5)) * (0.85 + 0.3 * (fbm(x * 2, y * 2, z * 2, 3, seed + 77) - 0.5)));
			double[] fin = below(y, c, ground);
			if (skyCol != -1 && y < 0) fin = c3(skyCol);
			gridFloor(fin, x, y, z);
			return out(fin);
		}

		Preset preset() {
			return new Preset(name, night, this);
		}
	}

	static Preset[] all() {
		S[] l = {
			// ---------- Tag & Wolken ----------
			new S("Sommerhimmel").grad(-1, 0x6E8AA6, 0, 0xD0E8FF, 0.15, 0x8EC4FF, 0.6, 0x4A8AE8, 1, 0x2A64CC)
				.sun(0.4, 0.75, -0.5, 0xFFF6DA, 0.034, 0.4).clouds(1.3, 0.56, 1, 0xFFFFFF, 0x9AA8C0, 0.95).seed(3),
			new S("Federwolken").grad(-1, 0x6E8AA6, 0, 0xD8ECFF, 0.2, 0x9ACBFF, 1, 0x3A78D8)
				.sun(-0.5, 0.6, -0.6, 0xFFF8E0, 0.032, 0.35).clouds(0.7, 0.55, 5, 0xFFFFFF, 0xC8D8EC, 0.7).seed(5),
			new S("Schäfchenwolken").grad(-1, 0x6E8AA6, 0, 0xD0E6FF, 0.25, 0x8ABEF8, 1, 0x3A72D0)
				.sun(0.6, 0.5, 0.6, 0xFFF4D8, 0.032, 0.35).clouds(3.2, 0.52, 1, 0xFFFFFF, 0xA8B4C8, 0.9).seed(7),
			new S("Bewölkt").grad(-1, 0x4A5058, 0, 0xB8C0C8, 0.4, 0x9AA4B0, 1, 0x808A98)
				.clouds(0.9, 0.35, 1.3, 0xE0E4EA, 0x6A7484, 0.95).seed(9),
			new S("Nach dem Regen").grad(-1, 0x4A5462, 0, 0xC8D4E0, 0.3, 0x8AA8CC, 1, 0x4E74B0)
				.sun(-0.9, 0.25, 0.3, 0xFFF0D0, 0.03, 0.4).rainbow().clouds(1.0, 0.5, 1.4, 0xF4F6FA, 0x6A7484, 0.9).seed(11),
			new S("Hoher Mittag").grad(-1, 0x5A7898, 0, 0xB8DCFF, 0.3, 0x5A9CF4, 1, 0x1E52C0)
				.sun(0.1, 0.95, -0.2, 0xFFFFF0, 0.035, 0.5).clouds(1.5, 0.62, 1, 0xFFFFFF, 0xB0BCD0, 0.9).seed(13),
			new S("Diesiger Morgen").grad(-1, 0x8A8E96, 0, 0xF0E8DC, 0.2, 0xD8DCE4, 1, 0x9AB0D0)
				.sun(0.9, 0.12, -0.4, 0xFFE8C0, 0.035, 0.6).horizon(0xFFF0E0, 0.3).seed(15),
			new S("Frühlingshimmel").grad(-1, 0x7A9A8A, 0, 0xE0F4FF, 0.3, 0xA8D8FF, 1, 0x5A9AEA)
				.sun(-0.3, 0.7, -0.6, 0xFFFBE0, 0.033, 0.4).clouds(1.1, 0.6, 1.2, 0xFFFFFF, 0xC0CCE0, 0.85).seed(17),
			new S("Herbstabend").grad(-1, 0x2A1E14, 0, 0xF0B070, 0.15, 0xC8885A, 0.5, 0x6A6080, 1, 0x2E3460)
				.sun(-0.95, 0.08, 0.2, 0xFFB050, 0.034, 0.6).clouds(0.9, 0.5, 2.2, 0xFFB878, 0x5A4050, 0.9).seed(19),
			new S("Winterhimmel").grad(-1, 0x8A96A8, 0, 0xEEF4FA, 0.25, 0xC8DAEC, 1, 0x8AA8CC)
				.sun(0.7, 0.18, -0.6, 0xFFFFFF, 0.03, 0.45).clouds(0.8, 0.55, 3, 0xFFFFFF, 0xB8C4D4, 0.6).seed(21),
			// ---------- Sonnenauf- und -untergänge ----------
			new S("Feuerhimmel").grad(-1, 0x1A0A08, 0, 0xFF7A20, 0.1, 0xF0402A, 0.35, 0x8A1A3A, 1, 0x200A24)
				.sun(-1, 0.03, 0, 0xFF9A3A, 0.04, 0.7).clouds(0.9, 0.48, 3, 0xFFA040, 0x5A1420, 0.95).lowClouds(0.7).seed(23),
			new S("Rosa Abend").grad(-1, 0x2A1828, 0, 0xFFB0C8, 0.15, 0xF08AB0, 0.45, 0x9A6AB8, 1, 0x3A3A78)
				.sun(-1, 0.05, 0.3, 0xFFD0D8, 0.033, 0.5).clouds(1.0, 0.52, 2.5, 0xFFC8DC, 0x8A5A8A, 0.85).lowClouds(0.8).seed(25),
			new S("Lila Dämmerung").grad(-1, 0x140A1E, 0, 0xC87AD8, 0.15, 0x8A4AB8, 0.5, 0x3A2070, 1, 0x120A30)
				.stars(0.4).horizon(0xFF9AD8, 0.3).seed(27),
			new S("Zitronen-Sonnenaufgang").grad(-1, 0x3A3420, 0, 0xFFF0A0, 0.12, 0xFFE070, 0.4, 0xA8C8E8, 1, 0x5A8AD8)
				.sun(1, 0.06, -0.2, 0xFFF0A0, 0.034, 0.6).clouds(1.1, 0.55, 2, 0xFFF4C0, 0x9A9AA8, 0.8).seed(29),
			new S("Tropischer Sonnenuntergang").grad(-1, 0x1A0A20, 0, 0xFF8A3A, 0.08, 0xFF4A8A, 0.3, 0x8A3AB0, 0.6, 0x2A5AB0, 1, 0x0A2060)
				.sun(-1, 0.04, -0.3, 0xFFB050, 0.036, 0.6).clouds(1.0, 0.5, 2.8, 0xFF9AB0, 0x4A2A5A, 0.85).lowClouds(0.6).seed(31),
			new S("Wüstenabend").grad(-1, 0x4A2A14, 0, 0xF0A050, 0.2, 0xD87A4A, 0.6, 0x7A5A70, 1, 0x3A3858)
				.sun(-1, 0.1, 0.4, 0xFFC070, 0.035, 0.55).horizon(0xFFC080, 0.25).seed(33),
			new S("Pfirsich-Morgen").grad(-1, 0x3A2E30, 0, 0xFFCCA8, 0.15, 0xFFB8A8, 0.5, 0xC0C0E8, 1, 0x7A9AE0)
				.sun(1, 0.08, 0.3, 0xFFE0C0, 0.034, 0.55).clouds(1.2, 0.56, 1.6, 0xFFE4D0, 0xC09AA8, 0.85).seed(35),
			new S("Blaue Stunde").grad(-1, 0x0A1020, 0, 0x5A7AC0, 0.2, 0x2A4A90, 1, 0x0A1440)
				.horizon(0xFFB080, 0.2).stars(0.3).night().seed(37),
			new S("Abendrot mit Mond").grad(-1, 0x1E1018, 0, 0xFF9060, 0.12, 0xC05A7A, 0.4, 0x4A3A80, 1, 0x141A44)
				.sun(-1, 0.02, 0, 0xFFA060, 0.035, 0.55).moon(0.7, 0.3, 0.6, 0xF0F0FF, 0.05).stars(0.3).seed(39),
			new S("Smaragd-Dämmerung").grad(-1, 0x081410, 0, 0x6AE0B0, 0.15, 0x2A9A8A, 0.5, 0x10406A, 1, 0x061430)
				.stars(0.5).horizon(0xB0FFD8, 0.25).night().seed(41),
			// ---------- Nacht ----------
			new S("Klare Nacht").grad(-1, 0x04060C, 0, 0x1E2C50, 0.2, 0x101A3A, 1, 0x03060F).stars(1.2).night().seed(43),
			new S("Vollmondnacht").grad(-1, 0x04060C, 0, 0x263A60, 0.3, 0x142444, 1, 0x060C1C)
				.moon(0.3, 0.45, -0.85, 0xF4F4EC, 0.09).stars(0.6).night().seed(45),
			new S("Mondaufgang").grad(-1, 0x06080E, 0, 0x3A3A58, 0.2, 0x181E3A, 1, 0x050814)
				.moon(0.95, 0.06, -0.3, 0xFFE0B0, 0.1).stars(0.8).night().seed(47),
			new S("Sternenmeer").grad(-1, 0x020308, 0, 0x101838, 1, 0x02030A).stars(3).night().seed(49),
			new S("Milchstraße am Horizont").grad(-1, 0x020308, 0, 0x1A1E3A, 0.2, 0x080C20, 1, 0x020308)
				.milky(0x7A78B0).stars(1.2).horizon(0x6A4A8A, 0.3).night().seed(51),
			new S("Polarlicht Rosa").grad(-1, 0x06040A, 0, 0x2A1430, 0.3, 0x14081E, 1, 0x05030A)
				.aurora(0xFF5AB0, 0xFFC04A).stars(0.8).night().seed(53),
			new S("Polarlicht Blau").grad(-1, 0x02060A, 0, 0x0E2238, 0.3, 0x071424, 1, 0x030812)
				.aurora(0x3AB0FF, 0x8A4AFF).stars(0.8).night().seed(55),
			new S("Polarlicht Regenbogen").grad(-1, 0x03060A, 0, 0x12223A, 0.3, 0x08142A, 1, 0x030812)
				.aurora(0x3AFF8A, 0xFF3A6A).stars(0.8).night().seed(57),
			new S("Wolkennacht").grad(-1, 0x05080E, 0, 0x203450, 0.3, 0x0E1A30, 1, 0x060C18)
				.moon(-0.4, 0.5, -0.75, 0xF0F0E8, 0.06).stars(0.6).clouds(0.9, 0.5, 1.5, 0xC8D4F0, 0x101828, 0.9).night().seed(59),
			new S("Gewitternacht").grad(-1, 0x06080C, 0, 0x2A3040, 0.3, 0x181C28, 1, 0x0A0C12)
				.clouds(0.6, 0.3, 1.2, 0x5A6478, 0x0C0E14, 1).night().seed(61),
			// ---------- Weltraum & Fantasie ----------
			new S("Roter Nebel").grad(-1, 0x080204, 0, 0x200810, 1, 0x060104).nebula(0xF03A3A, 0xFF8A3A, 0x8A1A5A, 0.8).stars(1.4).night().seed(63),
			new S("Blauer Nebel").grad(-1, 0x02040C, 0, 0x081430, 1, 0x02040C).nebula(0x3A7CF0, 0x3AD8F0, 0x6A3AF0, 0.8).stars(1.4).night().seed(65),
			new S("Grüner Nebel").grad(-1, 0x020604, 0, 0x082014, 1, 0x020604).nebula(0x3AF08A, 0xB0F03A, 0x3AB0F0, 0.7).stars(1.4).night().seed(67),
			new S("Kosmischer Staub").grad(-1, 0x060402, 0, 0x1E140A, 1, 0x060402).nebula(0xF0B03A, 0xF06A3A, 0xFFF0B0, 0.6).stars(1.6).night().seed(69),
			new S("Zwei Monde").grad(-1, 0x0A0614, 0, 0x2A1E4A, 0.3, 0x1A1238, 1, 0x08061A)
				.moon(0.3, 0.4, -0.85, 0xF0E8FF, 0.12).moon2(-0.2, 0.6, -0.75, 0xFFC8A0, 0.045).stars(1).night().seed(71),
			new S("Riesenplanet").grad(-1, 0x020308, 0, 0x0A1024, 1, 0x020308)
				.planet(0.2, 0.35, -0.9, 0x8AC8FF, 0x2A4A9A, 0.42, false).stars(1.4).night().seed(73),
			new S("Eisplanet").grad(-1, 0x02040A, 0, 0x0E1A30, 1, 0x02040A)
				.planet(-0.5, 0.4, -0.75, 0xE8F4FF, 0x8AB0D0, 0.22, true).stars(1.4).night().seed(75),
			new S("Gasriese").grad(-1, 0x040202, 0, 0x180E0A, 1, 0x040202)
				.planet(0.6, 0.3, -0.75, 0xF0B070, 0x8A4A2A, 0.3, true).stars(1.3).night().seed(77),
			new S("Schwarzes Loch").grad(-1, 0x010102, 0, 0x08060E, 1, 0x010102)
				.halo(0.1, 0.45, -0.9, 0xFF9A3A, 0.11, 0.025).planet(0.1, 0.45, -0.9, 0x000000, 0x000000, 0.09, false)
				.nebula(0x6A3AF0, 0xF03A8A, -1, 0.35).stars(1.4).night().seed(79),
			new S("Fremde Welt").grad(-1, 0x0A1A10, 0, 0x8AE0A0, 0.3, 0x4AA88A, 1, 0x1A4A5A)
				.planet(-0.4, 0.5, -0.75, 0xF0A0E0, 0x8A3A9A, 0.2, true).clouds(1.0, 0.58, 1.4, 0xE0FFE8, 0x4A8A6A, 0.7).seed(81),
			new S("Nether-Himmel").grad(-1, 0x1A0404, 0, 0x8A2A10, 0.3, 0x4A0E0A, 1, 0x1E0404)
				.clouds(0.7, 0.4, 1.3, 0xC85A2A, 0x2A0604, 0.85).horizon(0xFF7A2A, 0.35).night().seed(83),
			new S("End-Himmel").grad(-1, 0x04020A, 0, 0x1A0E2A, 1, 0x04020A).nebula(0x8A3AF0, 0xE0D0FF, 0x3A1A6A, 0.5).stars(1.2).night().seed(85),
			new S("Candy-Himmel").grad(-1, 0xF0C0E0, 0, 0xFFD0F0, 0.3, 0xC8B0FF, 1, 0x8AE0FF)
				.clouds(1.1, 0.5, 1.2, 0xFFFFFF, 0xFFA8D8, 0.9).seed(87),
			new S("Vaporwave").grad(-1, 0x1A0A2A, 0, 0xFF6AC8, 0.2, 0xA04AE0, 0.6, 0x3A3AB0, 1, 0x0A1A50)
				.sun(0, 0.12, -1, 0xFFE05A, 0.18, 0.4).stars(0.6).horizon(0x3AF0F0, 0.3).night().seed(89),
			new S("Unterwasser-Licht").grad(-1, 0x021014, 0, 0x0A5A6A, 0.5, 0x1A9AA8, 1, 0x6AE0E0)
				.caustics().horizon(0x0A2A3A, 0.2).seed(91),
			new S("Giftiger Himmel").grad(-1, 0x141A04, 0, 0xB8D04A, 0.3, 0x6A8A1A, 1, 0x1E2A0A)
				.clouds(0.8, 0.4, 1.5, 0xD8F05A, 0x2A3A0A, 0.85).seed(93),
			new S("Eiskristall").grad(-1, 0x4A6A88, 0, 0xE8FAFF, 0.3, 0xB0E8FF, 1, 0x5AB0E8)
				.stars(0.8).clouds(1.0, 0.6, 3, 0xFFFFFF, 0xA8D0E8, 0.6).seed(95),
			new S("Blutroter Himmel").grad(-1, 0x140202, 0, 0x8A1010, 0.3, 0x4A0606, 1, 0x140204)
				.clouds(0.8, 0.45, 1.6, 0xD03A2A, 0x200404, 0.9).moon(0.5, 0.3, -0.8, 0xFF5A3A, 0.07).night().seed(97),
			new S("Mitternachtsblau").grad(-1, 0x040814, 0, 0x14284A, 0.25, 0x0A1834, 1, 0x030814)
				.stars(0.7).horizon(0xFFA050, 0.22).night().seed(99),
			new S("Sonnenfinsternis").grad(-1, 0x06080C, 0, 0x3A4058, 0.3, 0x141A2C, 1, 0x05070E)
				.sun(0.3, 0.55, -0.78, 0xFFE8C0, 0.06, 0.25).eclipse().stars(0.6).night().seed(101),
			// ---------- Superhelden ----------
			new S("Helden-Nacht").grad(-1, 0x04060C, 0, 0x1A2440, 0.3, 0x0C1430, 1, 0x04060E)
				.clouds(0.8, 0.5, 1.4, 0x7A8AB0, 0x0C1020, 0.85).moon(-0.6, 0.35, -0.7, 0xF0F0E8, 0.05).stars(0.4)
				.beams(0xE8F0FF, 5).emblem(0.15, 0.5, -0.85, 0xFFE07A, 0.14).skyline(0x05070C, 0xFFD27A, 0.204, 0.35).night().seed(103),
			new S("Netz-Abend").grad(-1, 0x0A0406, 0, 0xE04A2A, 0.2, 0x8A1A3A, 0.6, 0x2A0A3A, 1, 0x0A0418)
				.sun(0.5, 0.05, -0.85, 0xFFB050, 0.07, 0.6).web(-0.3, 0.75, -0.6, 0xE8E8F0)
				.skyline(0x0A0408, 0xFFC86A, 0.221, 0.3).night().seed(105),
			new S("Helden-Morgen").grad(-1, 0x1A1E2A, 0, 0xFFC88A, 0.2, 0x8AC0F0, 1, 0x2A6ACC)
				.sun(0.1, 0.08, -1, 0xFFE0A0, 0.05, 0.7).clouds(1.0, 0.5, 1.3, 0xFFFFFF, 0xC8A0A0, 0.8)
				.skyline(0x1A2030, 0xFFE8A0, 0.187, 0.15).seed(107),
			new S("Comic-Himmel").grad(-1, 0x1A1A2A, 0, 0xFFE04A, 0.3, 0xFF8A2A, 1, 0xE03A3A)
				.pop(0, 0.4, -0.9, 0xFFF4A0).halftone(0xB02020, 0.45).skyline(0x10101A, 0xFFF0A0, 0.17, 0.25).seed(109),
			new S("Comic-Nacht").grad(-1, 0x05030C, 0, 0x3A2A8A, 0.3, 0x1A1A5A, 1, 0x0A0820)
				.halftone(0x6A5AE0, 0.4).moon(0.4, 0.45, -0.8, 0xFFF4C8, 0.09).stars(0.5)
				.skyline(0x05040C, 0x7AE0FF, 0.204, 0.3).night().seed(111),
			new S("Blitzheld-Sturm").grad(-1, 0x06080C, 0, 0x2A3448, 0.3, 0x141A28, 1, 0x080A10)
				.clouds(0.6, 0.35, 1.2, 0x8A9AC8, 0x0A0C14, 1).beams(0xA8D8FF, 3).skyline(0x05060A, 0x9AD8FF, 0.204, 0.2).night().seed(113),
			// ---------- Wallpaper-Welten ----------
			new S("Cyberpunk-Stadt").grad(-1, 0x0A0414, 0, 0xFF3AB0, 0.15, 0x7A2AD0, 0.5, 0x1A1A5A, 1, 0x060418)
				.stars(0.3).beams(0x3AF0FF, 4).skyline(0x0A0612, 0xFF5AE0, 0.255, 0.5).night().seed(115),
			new S("Synthwave-Gitter").grad(-1, 0x12041E, 0, 0xFF6AC8, 0.15, 0xA04AE0, 0.5, 0x2A1A7A, 1, 0x0A0628)
				.sun(0, 0.1, -1, 0xFFC04A, 0.2, 0.5).stars(0.8).grid(0xFF3AD8).ground(0x0A0214).night().seed(117),
			new S("Anime-Abend").grad(-1, 0x2A1A3A, 0, 0xFFB08A, 0.2, 0xFF8AB0, 0.55, 0x8A7AE0, 1, 0x3A4AB0)
				.sun(-0.3, 0.06, -0.95, 0xFFE8B0, 0.06, 0.8).clouds(1.2, 0.48, 1.0, 0xFFE8F0, 0xC86A9A, 0.95)
				.skyline(0x2A1A3A, 0xFFE0A0, 0.119, 0.25).seed(119),
			new S("Glitch-Welt").grad(-1, 0x05050A, 0, 0x1A2A3A, 0.4, 0x0A1420, 1, 0x05080E)
				.glitch().stars(0.6).grid(0x2AF0FF).ground(0x020408).night().seed(121),
			new S("Galaxie-Wirbel").grad(-1, 0x020208, 0, 0x0A0A24, 1, 0x020208)
				.nebula(0xB04AFF, 0x3A8AFF, 0xFF4AB0, 0.9).milky(0xB0A0FF).stars(2).night().seed(123),
			new S("Roter Riesenmond").grad(-1, 0x0A0204, 0, 0x3A0A14, 0.3, 0x1A040A, 1, 0x060104)
				.moon(0.2, 0.3, -0.9, 0xFF5A3A, 0.3).stars(1).night().seed(125),
			// ---------- Nebel, Raben & Vögel ----------
			new S("Rabennebel").grad(-1, 0x2A2C30, 0, 0x6A6E76, 0.3, 0x54585F, 1, 0x3A3D44)
				.clouds(0.8, 0.48, 1.3, 0x9A9EA6, 0x2A2C32, 1).fog(0x7A7E86, 0.4).ground(0x3A3C40).birds(2).seed(131),
			new S("Nebelmorgen").grad(-1, 0x8A8C90, 0, 0xD8D4CC, 0.25, 0xB8C0CC, 1, 0x8A9AB0)
				.sun(0.4, 0.12, -0.9, 0xFFF0D0, 0.06, 0.35).fog(0xE0DCD4, 0.6).ground(0x8A8C88).birds(1).seed(133),
			new S("Düsterwald-Himmel").grad(-1, 0x141818, 0, 0x3A4440, 0.35, 0x2A3230, 1, 0x141A1A)
				.clouds(0.7, 0.55, 1.4, 0x4A5450, 0x141A18, 1).moon(-0.3, 0.3, -0.9, 0xD8E0D8, 0.06).fog(0x3A4440, 0.45).night().birds(2).seed(135),
			new S("Gewitterfront").grad(-1, 0x1A1C20, 0, 0x5A606A, 0.2, 0x3A404A, 1, 0x1A1E26)
				.clouds(0.55, 0.32, 1.1, 0x9AA0AA, 0x1A1E26, 1).fog(0x4A505A, 0.25).birds(2).seed(137),
			new S("Klarer Sommertag").grad(-1, 0x6A8AA8, 0, 0xCCE4F8, 0.2, 0x7AB8F0, 1, 0x2A6ADA)
				.sun(0.3, 0.6, -0.7, 0xFFF8E0, 0.035, 0.6).clouds(1.2, 0.58, 1.1, 0xFFFFFF, 0xB8C8D8, 0.95).birds(1).seed(139),
			new S("Meeresbrise").grad(-1, 0x2A5A7A, 0, 0xD8EEF8, 0.25, 0x8AC8F0, 1, 0x3A8AD0)
				.sun(-0.5, 0.35, -0.8, 0xFFF4D8, 0.04, 0.5).clouds(1.5, 0.62, 2.2, 0xFFFFFF, 0xC0D0E0, 0.85).birds(3).seed(141),
			new S("Goldener Abend").grad(-1, 0x3A2A1A, 0, 0xFFC07A, 0.15, 0xF0A0A0, 0.5, 0x8A9AD8, 1, 0x4A6AC0)
				.sun(0.6, 0.06, -0.8, 0xFFD890, 0.05, 0.9).clouds(1.1, 0.55, 1.6, 0xFFE0B8, 0xA06A7A, 0.9).birds(1).seed(143),
			new S("Mondnebel").grad(-1, 0x0A0C14, 0, 0x2A3448, 0.3, 0x141C2C, 1, 0x06080E)
				.moon(0.2, 0.4, -0.85, 0xF0F0E8, 0.07).stars(0.6).fog(0x3A4458, 0.45).night().birds(2).seed(145),
			new S("Rosa Wolkenmeer").grad(-1, 0xF0B8C8, 0, 0xFFD8E0, 0.3, 0xE8A8D8, 1, 0x8A7AE0)
				.sun(-0.2, 0.1, -1, 0xFFF0E0, 0.05, 0.6).clouds(1.0, 0.45, 1.2, 0xFFF0F4, 0xD890B8, 0.95).ground(0xF0C8D8).birds(1).seed(147),
			new S("Herbstnebel").grad(-1, 0x5A4A3A, 0, 0xD8B890, 0.3, 0xA8A0A0, 1, 0x6A7A90)
				.sun(-0.6, 0.15, -0.75, 0xFFD8A0, 0.05, 0.4).fog(0xC8B498, 0.5).ground(0x6A5A48).birds(2).seed(149),
			new S("Zwei Sonnen").grad(-1, 0x3A2A1A, 0, 0xFFD8A0, 0.3, 0xE8A060, 1, 0x8A5A3A)
				.sun(0.4, 0.1, -0.9, 0xFFE0A0, 0.05, 0.6).moon2(0.15, 0.16, -0.95, 0xFFA060, 0.07).seed(127),
				new S("Karibik-Mittag").grad(-1, 0x2E8FA8, -0.02, 0x9EE4EC, 0.12, 0x6CCBEF, 0.45, 0x2A9BE6, 1, 0x0F62C4).clouds(2.6, 0.60, 2.2, 0xFFFFFF, 0xC4DCEC, 0.95).sun(0.5, 0.75, -0.45, 0xFFF6D8, 0.035, 0.45).seed(150).ground(0x1B6E86).birds(1),
			new S("Regenbogenhimmel").grad(-1, 0x4A5A5A, 0, 0xDDE8EA, 0.2, 0xA9C6DA, 0.6, 0x5F93C2, 1, 0x35689E).clouds(2.2, 0.52, 1.8, 0xFFFFFF, 0x8E9CAE, 0.9).sun(0.35, 0.28, 0.9, 0xFFEFC4, 0.03, 0.4).rainbow().seed(151).birds(1),
			new S("Wolken im Sonnenuntergang").grad(-1, 0x3A2030, -0.02, 0xFFC27A, 0.08, 0xFF8E5A, 0.22, 0xD8587A, 0.5, 0x6A3F92, 1, 0x241C52).clouds(1.9, 0.50, 2.6, 0xFFB98A, 0x7A3A6C, 0.95).sun(0.2, 0.05, -1, 0xFFD08A, 0.045, 0.75).seed(152).birds(1),
			new S("Violette Galaxie").grad(-1, 0x05030E, 0, 0x1A0D38, 0.4, 0x100726, 1, 0x070314).stars(1.6).nebula(0x8A2CFF, 0xFF4FC4, 0x3C6CFF, 0.75).milky(0xC49CFF).night().seed(153),
			new S("Türkise Galaxie").grad(-1, 0x02080C, 0, 0x06283A, 0.4, 0x04162A, 1, 0x020A18).stars(1.6).nebula(0x12C8C0, 0x2A7CFF, 0x9CFFE0, 0.65).milky(0x8CE8FF).night().seed(154),
			new S("Goldene Galaxie").grad(-1, 0x080402, 0, 0x2C1808, 0.4, 0x170C0A, 1, 0x080512).stars(1.5).nebula(0xFFA63A, 0xFF5A2E, 0xFFE09A, 0.6).milky(0xFFD9A0).night().seed(155),
			new S("Polarlicht Türkis-Lila").grad(-1, 0x04070C, 0, 0x0E2436, 0.3, 0x081528, 1, 0x040814).stars(1.1).aurora(0x2CFFD0, 0xA04CFF).night().seed(156).birds(2),
			new S("Polarlicht Feuerrot").grad(-1, 0x0A0406, 0, 0x2A1020, 0.3, 0x140A1C, 1, 0x07060F).stars(1.1).aurora(0xFF5A3C, 0xD41C7C).night().seed(157),
			new S("Ringplanet").grad(-1, 0x07070E, 0, 0x2A2348, 0.35, 0x151430, 1, 0x080818).stars(1.4).planet(-0.45, 0.45, -0.8, 0xF0CFA0, 0xA8744C, 0.24, true).moon(0.6, 0.55, -0.5, 0xC8D0E4, 0.045).nebula(0x3C3CA0, 0x7A3C8C, -1, 0.3).night().seed(158),
			new S("Neon-Metropole").grad(-1, 0x04040C, 0, 0x5A1E78, 0.12, 0x2E1458, 0.4, 0x120C34, 1, 0x070618).stars(0.5).skyline(0x0A0A1C, 0x4CF0FF, 0.20, 0.55).beams(0xFF4CD0, 4).night().seed(159),
			new S("Skyline am Abend").grad(-1, 0x241820, 0, 0xFFB070, 0.12, 0xF07A6A, 0.32, 0x9A4C86, 0.65, 0x3C2C6A, 1, 0x1A1840).clouds(2.4, 0.58, 3.2, 0xFFC09A, 0x74406E, 0.8).sun(-0.3, 0.06, -1, 0xFFD49A, 0.05, 0.6).skyline(0x2A1C36, 0xFFD890, 0.15, 0.4).seed(160).birds(1),
			new S("Minz-Morgen").grad(-1, 0x4C7A70, 0, 0xEAFFF0, 0.15, 0xB6F2DC, 0.45, 0x72D4C6, 1, 0x3A9CAE).clouds(2.5, 0.56, 2.4, 0xFFFFFF, 0xA8DCD0, 0.85).sun(0.6, 0.2, -0.75, 0xFFFBE0, 0.035, 0.4).seed(161).birds(1),
			new S("Schneegestöber").grad(-1, 0x9AA6B4, 0, 0xD8E0EA, 0.3, 0xB4C2D2, 1, 0x8496AC).clouds(3.2, 0.36, 1.6, 0xF2F6FC, 0x98A6B8, 0.85).fog(0xE6ECF4, 0.7).seed(162),
			new S("Vulkan-Himmel").grad(-1, 0x120404, 0, 0xFF5A1C, 0.08, 0xA82810, 0.28, 0x4A1210, 0.6, 0x1E0A0C, 1, 0x0C0608).clouds(2.8, 0.44, 1.6, 0x8C3420, 0x1C0E10, 0.92).horizon(0xFF7A2A, 0.6).night().seed(163),
			new S("Sandsturm").grad(-1, 0x7A5A34, 0, 0xE2B878, 0.2, 0xCC9A5C, 0.6, 0xA87844, 1, 0x7E5832).clouds(2.4, 0.40, 3.4, 0xE8C48C, 0xA47848, 0.7).sun(0.4, 0.35, -0.85, 0xFFE8B4, 0.045, 0.35).fog(0xDDB478, 0.6).seed(164),
			new S("Tiefsee").grad(-1, 0x010810, 0, 0x04304C, 0.35, 0x0A5A7C, 0.7, 0x1C94AC, 1, 0x7CE4E0).caustics().fog(0x063A58, 0.45).seed(165),
			new S("Drei Monde").grad(-1, 0x05070E, 0, 0x24305C, 0.3, 0x141C40, 1, 0x080B20).stars(1.3).moon(-0.5, 0.5, -0.75, 0xDCE4FF, 0.10).moon2(0.35, 0.62, -0.7, 0xFFB48C, 0.05).planet(0.75, 0.3, -0.55, 0x8CE0D0, 0x3C8C98, 0.075, false).clouds(2.4, 0.66, 3, 0x5C6CA0, 0x1C2444, 0.6).night().seed(166).birds(2),
			new S("Lagunen-Nacht").grad(-1, 0x02100F, 0, 0x1C7C80, 0.12, 0x0F4A60, 0.4, 0x0A2444, 1, 0x050E24).stars(1.4).moon(0.2, 0.3, -0.9, 0xF4F0D8, 0.075).clouds(2.2, 0.62, 3.2, 0x4CA0A8, 0x0E3044, 0.6).night().seed(167).birds(2),
	};
		Preset[] out = new Preset[l.length];
		for (int i = 0; i < l.length; i++) out[i] = l[i].preset();
		return out;
	}
}
