package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;

/** 50 animierte Hintergründe für HENRIIZZ Styles (Regen, Schnee, Sterne, Polarlicht, ...), nur aus Rechtecken gezeichnet. */
public final class Backgrounds {
	public record Bg(String name, int type, int top, int bottom, int a, int b, boolean extra) {}

	static final int RAIN = 0, SNOW = 1, STARS = 2, AURORA = 3, BUBBLES = 4, FIREFLIES = 5, MATRIX = 6, PETALS = 7,
		EMBERS = 8, STORM = 9, WAVES = 10, CLOUDS = 11, SYNTH = 12, CONFETTI = 13, LEAVES = 14, LAVA = 15, RAINBOW = 16, PLAIN = 17;

	public static final Bg[] ALL = {
		new Bg("Dunkel (Standard)", PLAIN, 0xFF14141C, 0xFF07070B, 0, 0, false),
		new Bg("Regennacht", RAIN, 0xFF0C1424, 0xFF04070E, 0xFF8AB0E0, 0xFF2A3A5A, false),
		new Bg("Regen in der Stadt", RAIN, 0xFF101828, 0xFF05080F, 0xFF9AB8E8, 0xFFFFD27A, true),
		new Bg("Grüner Regen", RAIN, 0xFF0C1E14, 0xFF030A06, 0xFF8AE0A8, 0xFF1E4A2A, false),
		new Bg("Lila Regen", RAIN, 0xFF1C1030, 0xFF08040E, 0xFFC8A0FF, 0xFF3A2060, false),
		new Bg("Gewitter", STORM, 0xFF141826, 0xFF05060A, 0xFFA8B8D8, 0xFFFFFFFF, false),
		new Bg("Sturm über dem Meer", STORM, 0xFF0A1A2A, 0xFF020810, 0xFF9AC8E8, 0xFFE0F0FF, true),
		new Bg("Schneefall", SNOW, 0xFF1A2A44, 0xFF0A1220, 0xFFFFFFFF, 0xFFD8E8FF, false),
		new Bg("Schneesturm", SNOW, 0xFF3A4A60, 0xFF1A2230, 0xFFFFFFFF, 0xFFE8F0FF, false),
		new Bg("Winterwald", SNOW, 0xFF16263C, 0xFF0A1220, 0xFFFFFFFF, 0xFF0E2A1E, true),
		new Bg("Weihnachtsnacht", SNOW, 0xFF1A0E24, 0xFF070410, 0xFFFFFFFF, 0xFFFF3048, true),
		new Bg("Eisblau", SNOW, 0xFF2A5A80, 0xFF0E2238, 0xFFE8F8FF, 0xFFA8E0FF, false),
		new Bg("Sternenhimmel", STARS, 0xFF0A0E24, 0xFF020308, 0xFFFFFFFF, 0xFFFFF2A8, false),
		new Bg("Galaxie", STARS, 0xFF1E0A3A, 0xFF05020E, 0xFFFFC8F8, 0xFF8A4AFF, true),
		new Bg("Sternschnuppen", STARS, 0xFF0E1430, 0xFF03040A, 0xFFFFFFFF, 0xFF8AD8FF, true),
		new Bg("Mitternacht", STARS, 0xFF05081A, 0xFF000000, 0xFFB8C8FF, 0xFF4A5AA8, false),
		new Bg("Polarlicht Grün", AURORA, 0xFF06101E, 0xFF020408, 0xFF3AFF8A, 0xFF1AD6FF, false),
		new Bg("Polarlicht Lila", AURORA, 0xFF0E0820, 0xFF030208, 0xFFC04DFF, 0xFFFF6AD5, false),
		new Bg("Polarlicht Winter", AURORA, 0xFF0A1428, 0xFF040810, 0xFF6AFFC8, 0xFFFFFFFF, true),
		new Bg("Unterwasser", BUBBLES, 0xFF0A4A7A, 0xFF02142A, 0xFFB8ECFF, 0xFF1A6AA8, false),
		new Bg("Seifenblasen Pink", BUBBLES, 0xFF5A1A4A, 0xFF1A0614, 0xFFFFC8F0, 0xFFFF6AD0, false),
		new Bg("Aquarium", BUBBLES, 0xFF0A5A5A, 0xFF021818, 0xFFC8FFF4, 0xFF2AC8A8, true),
		new Bg("Glühwürmchen", FIREFLIES, 0xFF0A1A12, 0xFF020604, 0xFFFFF27A, 0xFF1E3A22, false),
		new Bg("Magischer Wald", FIREFLIES, 0xFF101A2E, 0xFF04060C, 0xFF7AF0FF, 0xFF1A2A3A, true),
		new Bg("Sommernacht", FIREFLIES, 0xFF1A1430, 0xFF06040C, 0xFFFFD27A, 0xFF2A2040, false),
		new Bg("Matrix", MATRIX, 0xFF020A04, 0xFF000000, 0xFF3AFF6A, 0xFF0A3A14, false),
		new Bg("Cyber Blau", MATRIX, 0xFF020814, 0xFF000000, 0xFF3AC8FF, 0xFF0A2A4A, false),
		new Bg("Hacker Rot", MATRIX, 0xFF140204, 0xFF000000, 0xFFFF3A4A, 0xFF4A0A10, false),
		new Bg("Kirschblüten", PETALS, 0xFF3A2440, 0xFF140A18, 0xFFFFB8D8, 0xFFFF8AB8, false),
		new Bg("Frühling", PETALS, 0xFF5A8ABF, 0xFF2A4A6A, 0xFFFFFFFF, 0xFFFFD0E8, false),
		new Bg("Lagerfeuer", EMBERS, 0xFF1A0A04, 0xFF050201, 0xFFFFB03A, 0xFFFF5A1A, false),
		new Bg("Nether", EMBERS, 0xFF3A0808, 0xFF0E0202, 0xFFFF8A3A, 0xFFFF2A1A, true),
		new Bg("Vulkan", EMBERS, 0xFF2A0A0A, 0xFF000000, 0xFFFFD23A, 0xFFFF3A0A, true),
		new Bg("Ozeanwellen", WAVES, 0xFF4AA8E0, 0xFF0A2A5A, 0xFF1A6AB0, 0xFF0A3A7A, false),
		new Bg("Sonnenuntergang", WAVES, 0xFFFF8A4A, 0xFF5A1A4A, 0xFFE0506A, 0xFF7A2A5A, false),
		new Bg("Neon Wellen", WAVES, 0xFF0A0418, 0xFF000000, 0xFFFF3AD0, 0xFF3AD0FF, true),
		new Bg("Bonbon", WAVES, 0xFFFFC8E8, 0xFFB8E8FF, 0xFFFF8AC8, 0xFF8AC8FF, false),
		new Bg("Wolkenhimmel", CLOUDS, 0xFF5AA8E8, 0xFFB8E0FF, 0xFFFFFFFF, 0xFFE8F4FF, false),
		new Bg("Nebel", CLOUDS, 0xFF2A2E38, 0xFF101218, 0xFFC8CCD8, 0xFF8A90A0, false),
		new Bg("Rosa Wolken", CLOUDS, 0xFFFF9AC8, 0xFFFFD8A8, 0xFFFFFFFF, 0xFFFFE8F4, false),
		new Bg("Synthwave", SYNTH, 0xFF1A0438, 0xFFFF3A8A, 0xFFFF3AD0, 0xFFFFC83A, false),
		new Bg("Retro Grid Blau", SYNTH, 0xFF020A2A, 0xFF1A6AE0, 0xFF3AD0FF, 0xFF8AF0FF, false),
		new Bg("Miami", SYNTH, 0xFF3A0A5A, 0xFFFF8A4A, 0xFF3AFFE0, 0xFFFFE04A, false),
		new Bg("Party", CONFETTI, 0xFF1A0A2A, 0xFF05020A, 0xFFFF3A8A, 0xFF3AD0FF, false),
		new Bg("Silvester", CONFETTI, 0xFF05081A, 0xFF000000, 0xFFFFD23A, 0xFFFFFFFF, true),
		new Bg("Herbstwald", LEAVES, 0xFF3A2414, 0xFF140A04, 0xFFE0702A, 0xFFC8402A, false),
		new Bg("Goldener Herbst", LEAVES, 0xFF6A4A1A, 0xFF2A1A08, 0xFFFFC83A, 0xFFE08A2A, false),
		new Bg("Lavalampe", LAVA, 0xFF3A1A6A, 0xFF12061E, 0xFFFF8A2A, 0xFFFFD06A, false),
		new Bg("Lavalampe Blau", LAVA, 0xFF0A2A4A, 0xFF020A14, 0xFF3AE0FF, 0xFFB8F8FF, false),
		new Bg("Regenbogen", RAINBOW, 0, 0, 0, 0, false),
	};

	private Backgrounds() {
	}

	public static int index(String name) {
		for (int i = 0; i < ALL.length; i++) if (ALL[i].name().equals(name)) return i;
		return 1;
	}

	private static int hash(int x, int y) {
		int h = x * 73856093 ^ y * 19349663;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		return (h ^ h >>> 15) & 0x7FFFFFFF;
	}

	private static int al(int col, float a) {
		int aa = Math.max(0, Math.min(255, Math.round(((col >>> 24) / 255f) * a * 255)));
		return (aa << 24) | (col & 0xFFFFFF);
	}

	/** Rechteck, auf den Bereich begrenzt. */
	private static void box(DrawContext c, int bx, int by, int bw, int bh, float x, float y, float w, float h, int col) {
		int x1 = Math.max(bx, Math.round(x)), y1 = Math.max(by, Math.round(y));
		int x2 = Math.min(bx + bw, Math.round(x + Math.max(1, w))), y2 = Math.min(by + bh, Math.round(y + Math.max(1, h)));
		if (x2 > x1 && y2 > y1) c.fill(x1, y1, x2, y2, col);
	}

	/** Zeichnet Hintergrund i in den Bereich (x, y, w, h) zum Zeitpunkt t (Sekunden). */
	public static void draw(DrawContext c, int i, int x, int y, int w, int h, double t) {
		Bg b = ALL[Math.max(0, Math.min(ALL.length - 1, i))];
		float k = Math.max(0.25f, Math.min(1.6f, (w * h) / (480f * 270f))); // Menge an Teilchen nach Fläche
		if (b.type() == RAINBOW) {
			float hue = (float) (t * 0.05 % 1.0);
			c.fillGradient(x, y, x + w, y + h, 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.55f, 0.55f),
				0xFF000000 | java.awt.Color.HSBtoRGB((hue + 0.25f) % 1f, 0.6f, 0.3f));
			return;
		}
		c.fillGradient(x, y, x + w, y + h, b.top(), b.bottom());
		switch (b.type()) {
			case RAIN, STORM -> {
				if (b.extra() && b.type() == RAIN) city(c, x, y, w, h, b);
				if (b.extra() && b.type() == STORM) {
					for (int l = 0; l < 3; l++) {
						for (int px = 0; px < w; px += 4) {
							float yy = y + h * (0.72f + l * 0.08f) + (float) Math.sin(px * 0.04 + t * (1.2 + l * 0.4) + l) * 4;
							box(c, x, y, w, h, x + px, yy, 4, y + h - yy, al(0xFF0A2A44, 0.5f));
						}
					}
				}
				int n = (int) (150 * k * (b.type() == STORM ? 1.4f : 1f));
				float wind = b.type() == STORM ? 0.35f : 0.12f;
				for (int j = 0; j < n; j++) {
					int hh = hash(j, 31);
					float sp = 260 + hh % 220;
					float len = 7 + hh % 7;
					float yy = (float) ((hh % 997 + t * sp) % (h + 30)) - 20;
					float xx = (float) (((hh >> 8) % 1000) / 1000f * (w + 60) - 30 + yy * wind);
					int col = al(b.a(), 0.25f + (hh % 5) * 0.08f);
					box(c, x, y, w, h, x + xx, y + yy, 1, len * 0.5f, col);
					box(c, x, y, w, h, x + xx + wind * len * 0.5f, y + yy + len * 0.5f, 1, len * 0.5f, col);
				}
				// Spritzer am Boden
				for (int j = 0; j < 14 * k; j++) {
					int hh = hash(j, 77);
					double ph = (t * 1.3 + (hh % 100) / 100.0) % 1.0;
					float xx = (hh >> 7) % Math.max(1, w);
					float r = (float) (ph * 10);
					box(c, x, y, w, h, x + xx - r, y + h - 6 - (hh % 30), r * 2, 1, al(b.a(), (float) (0.5 * (1 - ph))));
				}
				if (b.type() == STORM) {
					double ph = (t * 0.45) % 7.0;
					if (ph < 0.25) {
						float a = (float) (ph < 0.08 ? 0.45 : ph < 0.14 ? 0.1 : 0.3);
						c.fill(x, y, x + w, y + h, al(b.b(), a));
						int bx = x + (hash((int) (t / 7), 3) % Math.max(1, w));
						float cx = bx, cy = y;
						for (int s = 0; s < 12; s++) {
							float nx = cx + (hash(s, (int) (t / 7)) % 21 - 10), ny = cy + h * 0.05f;
							box(c, x, y, w, h, Math.min(cx, nx), cy, Math.abs(nx - cx) + 2, ny - cy + 1, 0xEEFFFFFF);
							cx = nx;
							cy = ny;
						}
					}
				}
			}
			case SNOW -> {
				if (b.extra()) trees(c, x, y, w, h, b, t);
				int n = (int) ((b.name().contains("sturm") ? 260 : 140) * k);
				float wind = b.name().contains("sturm") ? 60 : 0;
				for (int j = 0; j < n; j++) {
					int hh = hash(j, 11);
					float sp = 18 + hh % 40;
					float sz = 1 + hh % 3;
					float yy = (float) ((hh % 991 + t * sp * (b.name().contains("sturm") ? 3 : 1)) % (h + 10)) - 5;
					float xx = (float) ((((hh >> 9) % 1000) / 1000f * w + Math.sin(t * 0.8 + j) * 8 + t * wind) % (w + 10));
					box(c, x, y, w, h, x + xx, y + yy, sz, sz, al(b.a(), 0.45f + (hh % 4) * 0.15f));
				}
				// Schnee am Boden
				for (int px = 0; px < w; px += 3) {
					float yy = y + h - 6 - (float) Math.sin(px * 0.05) * 3 - 3;
					box(c, x, y, w, h, x + px, yy, 3, y + h - yy, al(0xFFF4F8FF, 0.85f));
				}
			}
			case STARS -> {
				if (b.name().equals("Galaxie")) {
					for (int j = 0; j < 40 * k; j++) {
						int hh = hash(j, 91);
						float u = (hh % 1000) / 1000f;
						float xx = u * w, yy = h * 0.5f + (float) Math.sin(u * 6 + 1) * h * 0.18f + (hh >> 10) % 30 - 15;
						box(c, x, y, w, h, x + xx - 12, y + yy - 6, 24, 12, al(b.b(), 0.06f));
					}
				}
				for (int j = 0; j < 160 * k; j++) {
					int hh = hash(j, 5);
					float xx = (hh % 10007) / 10007f * w, yy = ((hh >> 4) % 10009) / 10009f * h;
					float tw = (float) (0.35 + 0.65 * Math.abs(Math.sin(t * (0.6 + (hh % 7) * 0.2) + j)));
					int sz = hh % 11 == 0 ? 2 : 1;
					box(c, x, y, w, h, x + xx, y + yy, sz, sz, al(hh % 5 == 0 ? b.b() : b.a(), tw));
				}
				if (b.extra()) {
					double ph = (t * 0.35) % 3.0;
					if (ph < 1) {
						int seed = (int) (t * 0.35 / 3.0);
						float sx = x + (hash(seed, 1) % Math.max(1, w)) * 0.8f + w * 0.2f, sy = y + (hash(seed, 2) % Math.max(1, h / 2));
						float px = (float) (sx - ph * w * 0.4), py = (float) (sy + ph * h * 0.3);
						for (int s = 0; s < 14; s++)
							box(c, x, y, w, h, px + s * 3, py - s * 2.2f, 2, 1, al(0xFFFFFFFF, (1 - s / 14f) * (float) (1 - ph)));
					}
				}
			}
			case AURORA -> {
				for (int j = 0; j < 90 * k; j++) {
					int hh = hash(j, 7);
					box(c, x, y, w, h, x + (hh % 10007) / 10007f * w, y + ((hh >> 4) % 10009) / 10009f * h * 0.7f, 1, 1, al(0xFFFFFFFF, 0.5f));
				}
				for (int band = 0; band < 3; band++) {
					int col = band == 1 ? b.b() : b.a();
					for (int px = 0; px < w; px += 3) {
						float yy = h * (0.22f + band * 0.1f) + (float) (Math.sin(px * 0.012 + t * 0.5 + band * 1.7) * h * 0.08
							+ Math.sin(px * 0.031 + t * 0.9 + band) * h * 0.03);
						float a = (float) (0.22 + 0.15 * Math.sin(px * 0.02 + t * 1.3 + band));
						int y1 = Math.max(y, y + Math.round(yy)), y2 = Math.min(y + h, y1 + Math.round(h * 0.22f));
						if (y2 > y1) c.fillGradient(x + px, y1, Math.min(x + w, x + px + 3), y2, al(col, a), al(col, 0));
					}
				}
				if (b.extra()) {
					for (int j = 0; j < 90 * k; j++) {
						int hh = hash(j, 13);
						float yy = (float) ((hh % 991 + t * (14 + hh % 20)) % (h + 10)) - 5;
						float xx = (float) (((hh >> 9) % 1000) / 1000f * w + Math.sin(t + j) * 6);
						box(c, x, y, w, h, x + xx, y + yy, 1 + hh % 2, 1 + hh % 2, al(0xFFFFFFFF, 0.7f));
					}
				}
			}
			case BUBBLES -> {
				for (int j = 0; j < 8; j++) {
					float lx = (float) ((hash(j, 3) % 1000) / 1000f * w + Math.sin(t * 0.3 + j) * 20);
					box(c, x, y, w, h, x + lx, y, 6 + hash(j, 4) % 14, h, al(0xFFFFFFFF, 0.025f));
				}
				for (int j = 0; j < 70 * k; j++) {
					int hh = hash(j, 17);
					float sz = 2 + hh % 6;
					float yy = h + 10 - (float) ((hh % 991 + t * (20 + hh % 35)) % (h + 20));
					float xx = (float) (((hh >> 9) % 1000) / 1000f * w + Math.sin(t * 1.5 + j) * 4);
					ring(c, x, y, w, h, x + xx, y + yy, sz, al(b.a(), 0.55f));
				}
				if (b.extra()) {
					for (int j = 0; j < 5; j++) {
						float fx = (float) (((hash(j, 8) % 1000) / 1000f * w + t * (15 + j * 4)) % (w + 40)) - 20;
						float fy = h * (0.3f + j * 0.12f) + (float) Math.sin(t + j) * 6;
						int col = new int[]{0xFFFF8A1A, 0xFFFFD21A, 0xFFFF4A6A, 0xFF4AD0FF, 0xFFFFFFFF}[j];
						box(c, x, y, w, h, x + fx, y + fy, 8, 4, col);
						box(c, x, y, w, h, x + fx - 3, y + fy - 1, 3, 6, col);
					}
				}
			}
			case FIREFLIES -> {
				if (b.extra()) trees(c, x, y, w, h, b, t);
				for (int j = 0; j < 45 * k; j++) {
					int hh = hash(j, 23);
					float xx = (float) ((hh % 1000) / 1000f * w + Math.sin(t * 0.4 + j) * 25);
					float yy = (float) (((hh >> 10) % 1000) / 1000f * h + Math.cos(t * 0.33 + j * 1.7) * 18);
					float gl = (float) (0.3 + 0.7 * Math.max(0, Math.sin(t * 1.6 + j * 2.3)));
					box(c, x, y, w, h, x + xx - 3, y + yy - 3, 7, 7, al(b.a(), 0.12f * gl));
					box(c, x, y, w, h, x + xx - 1, y + yy - 1, 3, 3, al(b.a(), 0.35f * gl));
					box(c, x, y, w, h, x + xx, y + yy, 1, 1, al(0xFFFFFFFF, gl));
				}
			}
			case MATRIX -> {
				for (int col = 0; col < w; col += 7) {
					int hh = hash(col, 41);
					float sp = 40 + hh % 70;
					float head = (float) ((hh % 997 + t * sp) % (h + 80)) - 20;
					for (int s = 0; s < 12; s++) {
						float yy = head - s * 6;
						float a = s == 0 ? 1f : 0.6f * (1 - s / 12f);
						box(c, x, y, w, h, x + col, y + yy, 3, 4, al(s == 0 ? 0xFFE8FFE8 : b.a(), a));
					}
				}
			}
			case PETALS, LEAVES, CONFETTI -> {
				int n = (int) ((b.type() == CONFETTI ? 120 : 70) * k);
				int[] cols = b.type() == CONFETTI ? new int[]{0xFFFF3A8A, 0xFF3AD0FF, 0xFFFFE04A, 0xFF7AFF5A, 0xFFB04AFF, b.b()}
					: new int[]{b.a(), b.b(), 0xFFFFFFFF};
				if (b.type() == CONFETTI && b.extra()) firework(c, x, y, w, h, t);
				for (int j = 0; j < n; j++) {
					int hh = hash(j, 29);
					float sp = 22 + hh % 30;
					float yy = (float) ((hh % 991 + t * sp) % (h + 10)) - 5;
					float xx = (float) ((((hh >> 9) % 1000) / 1000f * w + Math.sin(t * 1.1 + j) * 14 + t * 12) % (w + 10));
					double rot = t * (1 + hh % 3) + j;
					float ww = (float) (1 + Math.abs(Math.cos(rot)) * (b.type() == LEAVES ? 4 : 3)), hh2 = b.type() == LEAVES ? 3 : 2;
					box(c, x, y, w, h, x + xx, y + yy, ww, hh2, cols[hh % cols.length]);
				}
			}
			case EMBERS -> {
				if (b.extra()) {
					for (int px = 0; px < w; px += 4) {
						float yy = h * 0.85f + (float) Math.sin(px * 0.03 + t * 0.7) * 4;
						box(c, x, y, w, h, x + px, y + yy, 4, h - yy, al(b.b(), 0.55f));
					}
				}
				c.fillGradient(x, y + h * 2 / 3, x + w, y + h, al(b.b(), 0f), al(b.b(), 0.35f));
				for (int j = 0; j < 110 * k; j++) {
					int hh = hash(j, 37);
					float yy = h + 5 - (float) ((hh % 991 + t * (25 + hh % 50)) % (h + 10));
					float xx = (float) (((hh >> 9) % 1000) / 1000f * w + Math.sin(t * 2 + j) * 6);
					float life = yy / h;
					box(c, x, y, w, h, x + xx, y + yy, 1 + hh % 2, 1 + hh % 2, al(hh % 3 == 0 ? b.b() : b.a(), 0.3f + 0.7f * life));
				}
			}
			case WAVES -> {
				for (int l = 0; l < 4; l++) {
					int col = l % 2 == 0 ? b.a() : b.b();
					for (int px = 0; px < w; px += 3) {
						float yy = h * (0.45f + l * 0.13f) + (float) (Math.sin(px * (0.02 + l * 0.006) + t * (0.8 + l * 0.3) + l * 2) * (6 + l * 2));
						box(c, x, y, w, h, x + px, y + yy, 3, h - yy, al(col, b.extra() ? 0.35f : 0.45f));
						if (b.extra()) box(c, x, y, w, h, x + px, y + yy, 3, 1, al(col, 1f));
					}
				}
			}
			case CLOUDS -> {
				for (int j = 0; j < 9; j++) {
					int hh = hash(j, 43);
					float cw = 60 + hh % 90, ch = 16 + hh % 18;
					float xx = (float) (((hh % 1000) / 1000f * (w + cw) + t * (6 + hh % 10)) % (w + cw)) - cw;
					float yy = ((hh >> 10) % 1000) / 1000f * h * 0.8f;
					int col = j % 2 == 0 ? b.a() : b.b();
					for (int s = 0; s < 3; s++) {
						float ox = s * cw * 0.25f, oy = s == 1 ? -ch * 0.35f : 0;
						if (x + xx + ox < x + w && x + xx + ox + cw * 0.5f > x && y + yy + oy >= y && y + yy + oy + ch <= y + h)
							Ui.rrad(c, Math.round(x + xx + ox), Math.round(y + yy + oy), Math.round(Math.min(cw * 0.5f, x + w - (x + xx + ox))), Math.round(ch), ch / 2f, al(col, 0.35f));
					}
				}
			}
			case SYNTH -> {
				int hor = y + Math.round(h * 0.55f);
				int sr = Math.round(Math.min(w, h) * 0.2f), scx = x + w / 2, scy = hor - sr / 3;
				for (int r = 0; r < sr; r++) {
					int yy = scy - sr + r * 2 * sr / sr;
					int yRow = scy - sr + r;
					if (yRow >= hor) break;
					float dy = (yRow - scy) / (float) sr;
					int half = (int) (Math.sqrt(Math.max(0, 1 - dy * dy)) * sr);
					boolean gap = yRow > scy - sr * 0.2f && ((yRow - scy) / 3) % 2 == 0;
					if (!gap) c.fill(scx - half, yRow, scx + half, yRow + 1, Ui.lerp(b.b(), b.a(), (yRow - (scy - sr)) / (float) (sr * 2)));
				}
				c.fill(x, hor, x + w, y + h, 0xFF0A0418);
				for (int l = 0; l < 12; l++) {
					double f = ((l + (t * 0.6) % 1.0) / 12.0);
					int yy = hor + (int) (f * f * (y + h - hor));
					box(c, x, y, w, h, x, yy, w, 1, al(b.a(), 0.3f + 0.7f * (float) f));
				}
				for (int v = -10; v <= 10; v++) {
					for (int s = 0; s < 30; s++) {
						float f = s / 30f;
						float px = scx + v * (w / 20f) * (0.08f + f * 1.4f);
						float py = hor + f * (y + h - hor);
						box(c, x, y, w, h, px, py, 1, (y + h - hor) / 30f + 1, al(b.a(), 0.6f));
					}
				}
			}
			case LAVA -> {
				for (int j = 0; j < 7; j++) {
					int hh = hash(j, 53);
					float r = (8 + hh % 14) * Math.max(0.5f, k);
					float xx = (float) ((hh % 1000) / 1000f * w + Math.sin(t * 0.3 + j) * 20);
					float yy = (float) (h / 2f + Math.sin(t * (0.2 + (hh % 5) * 0.05) + j * 1.3) * h * 0.4f);
					int ix = Math.round(x + xx - r), iy = Math.round(y + yy - r), sz = Math.round(r * 2);
					if (ix >= x && iy >= y && ix + sz <= x + w && iy + sz <= y + h) {
						Ui.rrad(c, ix, iy, sz, sz, r, al(b.a(), 0.75f));
						Ui.rrad(c, ix + sz / 4, iy + sz / 5, sz / 3, sz / 3, sz / 6f, al(b.b(), 0.6f));
					}
				}
			}
			default -> {
			}
		}
		// leichte Vignette, damit der Inhalt lesbar bleibt
		c.fillGradient(x, y + h - h / 4, x + w, y + h, 0x00000000, 0x55000000);
	}

	private static void ring(DrawContext c, int bx, int by, int bw, int bh, float x, float y, float s, int col) {
		box(c, bx, by, bw, bh, x + 1, y, s - 2, 1, col);
		box(c, bx, by, bw, bh, x + 1, y + s - 1, s - 2, 1, col);
		box(c, bx, by, bw, bh, x, y + 1, 1, s - 2, col);
		box(c, bx, by, bw, bh, x + s - 1, y + 1, 1, s - 2, col);
		box(c, bx, by, bw, bh, x + 2, y + 2, 1, 1, 0xCCFFFFFF);
	}

	private static void city(DrawContext c, int x, int y, int w, int h, Bg b) {
		int px = 0, j = 0;
		while (px < w) {
			int hh = hash(j++, 61);
			int bw = 16 + hh % 30, bh = (int) (h * (0.18f + (hh % 100) / 100f * 0.3f));
			box(c, x, y, w, h, x + px, y + h - bh, bw - 2, bh, 0xFF070A12);
			for (int wy = y + h - bh + 4; wy < y + h - 4; wy += 6)
				for (int wx = x + px + 3; wx < x + px + bw - 5; wx += 5)
					if (hash(wx, wy) % 4 == 0) box(c, x, y, w, h, wx, wy, 2, 3, al(b.b(), 0.55f));
			px += bw;
		}
	}

	private static void trees(DrawContext c, int x, int y, int w, int h, Bg b, double t) {
		int col = b.name().equals("Weihnachtsnacht") ? 0xFF0E2A1E : b.b();
		for (int j = 0; j < 14; j++) {
			int hh = hash(j, 71);
			float tx = (hh % 1000) / 1000f * w, th = h * (0.18f + (hh >> 10) % 100 / 100f * 0.18f);
			for (int s = 0; s < th; s += 2) {
				float half = (s / th) * th * 0.32f;
				box(c, x, y, w, h, x + tx - half, y + h - th + s, half * 2, 2, col);
			}
			if (b.name().equals("Weihnachtsnacht")) {
				for (int s = 0; s < 6; s++) {
					float ly = h - th + th * (0.2f + s * 0.13f), lx = tx + (float) Math.sin(s * 2.1) * th * 0.1f;
					boolean on = Math.sin(t * 3 + s + j) > 0;
					box(c, x, y, w, h, x + lx, y + ly, 2, 2, on ? new int[]{0xFFFF3048, 0xFFFFD838, 0xFF38A8FF}[s % 3] : 0xFF3A3A3A);
				}
			}
		}
	}

	private static void firework(DrawContext c, int x, int y, int w, int h, double t) {
		for (int f = 0; f < 3; f++) {
			double ph = (t * 0.5 + f * 0.37) % 1.0;
			int seed = (int) (t * 0.5 + f * 0.37);
			float cx = x + (hash(seed, f) % Math.max(1, w)), cy = y + h * 0.15f + (hash(seed, f + 9) % Math.max(1, h / 3));
			int col = new int[]{0xFFFF3A8A, 0xFFFFD23A, 0xFF3AD0FF}[f];
			for (int s = 0; s < 16; s++) {
				double a = s * Math.PI / 8;
				float r = (float) (ph * Math.min(w, h) * 0.18);
				box(c, x, y, w, h, cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r + (float) (ph * ph * 10), 2, 2, al(col, (float) (1 - ph)));
			}
		}
	}
}
