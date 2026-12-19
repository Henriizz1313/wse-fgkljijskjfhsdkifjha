package net.henrysmod.gui;

import static net.henrysmod.gui.SceneList.*;

/** 50 weitere Hintergrund-Szenen. */
final class SceneMore {
	private SceneMore() {
	}

	private static int m(int a, int b, float t) {
		return ScenePainter.mix(a, b, t);
	}

	static void field(ScenePainter p, float w, float h, float u, int[] sky, int sunCol, boolean night, int[] rows) {
		p.sky(sky);
		if (night) {
			p.stars(600, h * 0.55f, 0xFFFFFF);
			p.moon(w * 0.72f, h * 0.2f, 45 * u, sunCol);
		} else p.sun(w * 0.35f, h * 0.42f, 55 * u, sunCol);
		p.clouds(10, h * 0.05f, h * 0.35f, m(sunCol, 0xFFFFFF, 0.5f), 0.35f, 150);
		p.ridge(h * 0.55f, 40 * u, 0.5f, m(sky[sky.length - 1], 0x404060, 0.5f), m(sky[sky.length - 1], 0x202040, 0.6f));
		for (int i = 0; i < 16; i++) {
			float y = h * 0.58f + i * i * h * 0.0016f;
			int c = rows[i % rows.length];
			p.ridge(y + 10 * u, (2 + i) * u, 0.5f, c, m(c, 0x000000, 0.3f));
		}
		p.vignette(0.35f);
	}

	static void space(ScenePainter p, float w, float h, float u, int bg, int[] neb, float px, float py, float pr, int c1, int c2, boolean ring) {
		p.sky(m(bg, 0x000000, 0.4f), bg, m(bg, 0x000000, 0.5f));
		for (int i = 0; i < 24; i++) p.glow(p.rnd(0, w), p.rnd(0, h), p.rnd(150, 400) * u, neb[i % neb.length], 0.07f);
		p.stars(1300, h, 0xFFFFFF);
		p.planet(w * px, h * py, pr * u, c1, c2, ring);
		p.vignette(0.5f);
	}

	static void aurora(ScenePainter p, float w, float h, float u, int[] sky, int c1, int c2, boolean mountains, boolean lake) {
		p.sky(sky);
		p.stars(800, h * 0.7f, 0xFFFFFF);
		p.aurora(h * 0.3f, 65 * u, c1, c2, 0.55f);
		if (mountains) {
			java.awt.geom.Path2D r = p.ridge(h * 0.58f, 170 * u, 0.6f, 0x2A3448, 0x0E1420);
			p.snowCaps(r, h * 0.5f, m(c1, 0xFFFFFF, 0.6f));
		}
		if (lake) p.water(h * 0.7f, m(sky[2], 0x000000, 0.2f), 0x020406, c1, w * 0.5f, w * 0.45f);
		p.forest(h * (lake ? 0.72f : 0.8f), 120 * u, 260 * u, 0x03060A, sky[2], 0.08f, 0, 1.2f);
		p.vignette(0.5f);
	}

	static void underwater(ScenePainter p, float w, float h, float u, int top, int bottom, int ray, int kelp, int[] glows) {
		p.sky(top, m(top, bottom, 0.5f), bottom);
		p.rays(w * 0.5f, -80 * u, 14, ray, 0.18f, 35);
		for (int i = 0; i < glows.length * 6; i++) p.glow(p.rnd(0, w), p.rnd(h * 0.2f, h), p.rnd(20, 70) * u, glows[i % glows.length], 0.35f);
		p.kelp(26, kelp);
		p.ridge(h * 0.94f, 25 * u, 0.5f, m(bottom, 0xC8B080, 0.25f), bottom);
		p.vignette(0.55f);
	}

	static final Scene[] ALL = {
		// ---------- Regen & Gewitter ----------
		new Scene("Regen am See", RAIN, 0xC8D4E8, (p, w, h, u) -> {
			lake(p, w, h, u, new int[]{0x3A4658, 0x5A6678, 0x7A8494}, 0xC8D0DC, false, 0x1A242A);
			p.haze(0, h * 0.6f, 0x6A7484, 0.35f);
		}),
		new Scene("Regen über Feldern", RAIN, 0xD0D8E0, (p, w, h, u) -> {
			field(p, w, h, u, new int[]{0x4A5260, 0x6A7480, 0x8A929C}, 0xC8C8C8, false, new int[]{0x4A6A3A, 0x5A7A42, 0x3A5A2E});
			p.haze(0, h * 0.7f, 0x7A848E, 0.35f);
		}),
		new Scene("Regenbogen nach dem Regen", SPARKLE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x6A84A8, 0xA8BCD4, 0xE0E8EC);
			p.clouds(14, -20 * u, h * 0.3f, 0x8A94A4, 0.5f, 180);
			java.awt.BasicStroke st = new java.awt.BasicStroke(14 * u);
			int[] rb = {0xE84A4A, 0xF0964A, 0xF0E04A, 0x5AD06A, 0x4A8AF0, 0x8A5AE0};
			for (int i = 0; i < rb.length; i++) {
				float r = (520 - i * 14) * u;
				p.g.setStroke(st);
				p.g.setColor(new java.awt.Color((rb[i] >> 16) & 255, (rb[i] >> 8) & 255, rb[i] & 255, 90));
				p.g.draw(new java.awt.geom.Arc2D.Float(w * 0.62f - r, h * 0.72f - r, r * 2, r * 2, 0, 180, java.awt.geom.Arc2D.OPEN));
			}
			p.ridge(h * 0.66f, 60 * u, 0.5f, 0x6A9A5A, 0x4A7A3A);
			p.ridge(h * 0.8f, 50 * u, 0.5f, 0x4A8A3A, 0x2A5A22);
			p.grass(h * 1.02f, 0x2A6A26, 900, 80 * u);
			p.vignette(0.25f);
		}),
		new Scene("Regennacht in Tokio", RAIN, 0xF0C8E8, (p, w, h, u) -> {
			p.sky(0x0A0614, 0x180A28, 0x2A0E34);
			p.glow(w * 0.5f, h * 0.6f, 700 * u, 0xFF4A8A, 0.2f);
			p.city(h * 0.62f, 220 * u, 560 * u, 0x120818, new int[]{0xFF4A8A, 0xFFE04A, 0x4AE0FF}, 0.32f);
			p.haze(h * 0.4f, h * 0.68f, 0x4A1A4A, 0.4f);
			p.city(h * 0.8f, 300 * u, 700 * u, 0x06030A, new int[]{0xFF4A8A, 0x4AE0FF, 0xFFFFFF}, 0.35f);
			p.water(h * 0.8f, 0x1A0A22, 0x05020A, 0xFF6AA8, w * 0.5f, w * 0.5f);
			p.bokeh(70, h * 0.5f, h, new int[]{0xFF4A8A, 0x4AE0FF, 0xFFE04A});
			p.vignette(0.55f);
		}),
		new Scene("Regen im Dschungel", RAIN, 0xC8E0D0, (p, w, h, u) ->
			rainForest(p, w, h, u, new int[]{0x1A2A22, 0x2E4A3A, 0x4A6A54}, 0x4A6A58, 0x16301E, 0x081A0E, 0xD8FFB0, false)),
		new Scene("Gewitter über der Stadt", STORM, 0xC8D0E8, (p, w, h, u) -> {
			p.sky(0x0A0C14, 0x1A1E2C, 0x2A2E40);
			p.clouds(26, -60 * u, h * 0.45f, 0x14161E, 0.6f, 200);
			p.city(h * 0.7f, 180 * u, 500 * u, 0x0A0C14, new int[]{0xFFD27A, 0xFFFFFF}, 0.25f);
			p.water(h * 0.78f, 0x10121A, 0x040508, 0xFFD27A, w * 0.5f, w * 0.4f);
			p.vignette(0.6f);
		}),
		new Scene("Gewitter in der Wüste", STORM, 0xE0D0C0, (p, w, h, u) -> {
			p.sky(0x1A1414, 0x3A2A24, 0x6A4A34);
			p.clouds(24, -60 * u, h * 0.5f, 0x2A2020, 0.6f, 220);
			p.dunes(h * 0.62f, 0x9A6A3A, 0x4A2A14, 4);
			p.vignette(0.55f);
		}),
		new Scene("Sturm am Strand", STORM, 0xD0E0E8, (p, w, h, u) -> {
			sea(p, w, h, u, new int[]{0x14181E, 0x2A323C, 0x4A545E}, 0x8A9AA8, false, 0x2A3A44, 0x0A1014);
			p.clouds(20, -40 * u, h * 0.4f, 0x1A1E24, 0.6f, 220);
			p.palm(w * 0.15f, h * 1.02f, 600 * u, 0x05080A);
		}),
		// ---------- Schnee & Eis ----------
		new Scene("Schneenacht mit Mond", SNOW, 0xFFFFFF, (p, w, h, u) -> {
			snowForest(p, w, h, u, new int[]{0x050A1A, 0x10203E, 0x2A3A60}, 0x3A4A6A, true, true);
			p.vignette(0.45f);
		}),
		new Scene("Eisberge", SNOW, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x6A9AD0, 0xB0D0F0, 0xE8F4FF);
			p.sun(w * 0.7f, h * 0.25f, 45 * u, 0xFFFFF0);
			java.awt.geom.Path2D r = p.ridge(h * 0.6f, 160 * u, 0.7f, 0xE8F4FF, 0x9AC8E8);
			p.snowCaps(r, h * 0.5f, 0xFFFFFF);
			p.water(h * 0.66f, 0x3A7AB0, 0x0A2A4A, 0xFFFFFF, w * 0.7f, 120 * u);
			p.vignette(0.3f);
		}),
		new Scene("Schneebedeckte Gipfel", SNOW, 0xFFFFFF, (p, w, h, u) ->
			mountains(p, w, h, u, new int[]{0x3A6AB0, 0x8AB0E0, 0xE0ECF8}, 0xFFFFF0, h * 0.25f,
				new int[]{0xB8C8E0, 0x8A9AB8, 0x5A6A88, 0x34405A}, 0xE0E8F4, true)),
		new Scene("Polarnacht", SNOW, 0xE8F0FF, (p, w, h, u) -> {
			p.sky(0x020612, 0x0A1A30, 0x1A3048);
			p.stars(900, h * 0.6f, 0xFFFFFF);
			p.aurora(h * 0.25f, 40 * u, 0x4AFFB0, 0x4A8AFF, 0.35f);
			p.ridge(h * 0.7f, 50 * u, 0.5f, 0xC8D8EC, 0x8A9AC0);
			p.ridge(h * 0.85f, 30 * u, 0.5f, 0xE0E8F4, 0xA8B8D4);
			p.vignette(0.45f);
		}),
		new Scene("Winterdorf am See", SNOW, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x1A2040, 0x3A3A6A, 0x8A6A8A);
			p.stars(300, h * 0.4f, 0xFFFFFF);
			p.ridge(h * 0.55f, 100 * u, 0.55f, 0x6A7AA0, 0x3A4A6A);
			for (int i = 0; i < 5; i++) p.cabin(w * (0.15f + i * 0.17f), h * 0.66f, (110 + (i % 2) * 30) * u, 0x5A3A2A, 0xF4F8FF, 0xFFC060);
			p.water(h * 0.68f, 0x2A3050, 0x0A0C1A, 0xFFC060, w * 0.5f, w * 0.4f);
			p.vignette(0.45f);
		}),
		new Scene("Blizzard in den Bergen", BLIZZARD, 0xFFFFFF, (p, w, h, u) -> {
			mountains(p, w, h, u, new int[]{0x8A98A8, 0xB8C4D0, 0xDCE4EC}, 0xFFFFFF, h * 0.3f,
				new int[]{0x9AA8B8, 0x7A8898, 0x5A6878, 0x3A4858}, 0xE0E8F0, true);
			p.haze(0, h, 0xE8EEF4, 0.35f);
		}),
		// ---------- Polarlicht & Sterne ----------
		new Scene("Polarlicht Rosa", STARS, 0xFFFFFF, (p, w, h, u) ->
			aurora(p, w, h, u, new int[]{0x0A0410, 0x1E0A28, 0x2E1238}, 0xFF6AC8, 0xFFB04A, false, true)),
		new Scene("Polarlicht Blau", STARS, 0xFFFFFF, (p, w, h, u) ->
			aurora(p, w, h, u, new int[]{0x02040E, 0x061830, 0x0E2846}, 0x4AC8FF, 0x8A4AFF, true, false)),
		new Scene("Polarlicht über den Bergen", STARS, 0xFFFFFF, (p, w, h, u) ->
			aurora(p, w, h, u, new int[]{0x02060C, 0x08182A, 0x10283A}, 0x4AFF8A, 0xC84AFF, true, true)),
		new Scene("Sternschnuppennacht", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x02030C, 0x0A1030, 0x24204A);
			p.stars(1400, h * 0.85f, 0xFFFFFF);
			p.glow(w * 0.5f, h, 700 * u, 0x5A3A8A, 0.3f);
			p.ridge(h * 0.82f, 40 * u, 0.5f, 0x08060E, 0x020204);
			p.tree(w * 0.2f, h * 0.84f, 380 * u, new int[]{0x05040A, 0x080610}, 0x040308);
			p.vignette(0.5f);
		}),
		new Scene("Sterne über dem Meer", SPARKLE, 0xE8F0FF, (p, w, h, u) -> {
			p.sky(0x02030C, 0x0A1430, 0x1E2A50);
			p.stars(1200, h * 0.6f, 0xFFFFFF);
			p.milkyWay(0x9AB0FF);
			p.water(h * 0.62f, 0x0E1834, 0x02040A, 0xB8C8FF, w * 0.5f, w * 0.5f);
			p.vignette(0.5f);
		}),
		new Scene("Zwei Monde", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x0A0620, 0x1E1440, 0x4A2A5A);
			p.stars(900, h * 0.7f, 0xFFFFFF);
			p.moon(w * 0.3f, h * 0.22f, 80 * u, 0xF0E8FF);
			p.moon(w * 0.55f, h * 0.14f, 30 * u, 0xFFD8B0);
			p.ridge(h * 0.66f, 120 * u, 0.6f, 0x2A1E40, 0x140C24);
			p.ridge(h * 0.8f, 70 * u, 0.5f, 0x140C22, 0x060410);
			p.vignette(0.5f);
		}),
		new Scene("Mondfinsternis", STARS, 0xFFC8C0, (p, w, h, u) -> {
			p.sky(0x0A0204, 0x1E060A, 0x3A0E14);
			p.stars(800, h * 0.7f, 0xFFE8E8);
			p.glow(w * 0.6f, h * 0.25f, 260 * u, 0xC0302A, 0.3f);
			p.moon(w * 0.6f, h * 0.25f, 70 * u, 0xC8482A);
			p.ridge(h * 0.75f, 60 * u, 0.5f, 0x14060A, 0x050204);
			p.vignette(0.55f);
		}),
		new Scene("Blauer Sternennebel", STARS, 0xC8E8FF, (p, w, h, u) -> {
			p.sky(0x020414, 0x061030, 0x020414);
			for (int i = 0; i < 30; i++) p.glow(p.rnd(0, w), p.rnd(0, h), p.rnd(150, 420) * u, new int[]{0x2A6AFF, 0x3AD0FF, 0x6A3AFF}[i % 3], 0.08f);
			p.stars(1500, h, 0xFFFFFF);
			p.vignette(0.5f);
		}),
		// ---------- Weltraum ----------
		new Scene("Erde aus dem All", STARS, 0xFFFFFF, (p, w, h, u) ->
			space(p, w, h, u, 0x02040A, new int[]{0x1A2A6A, 0x2A1A4A}, 0.5f, 1.05f, 520, 0x4A9AE0, 0x1A4A2A, false)),
		new Scene("Roter Planet", STARS, 0xFFE0D0, (p, w, h, u) ->
			space(p, w, h, u, 0x0A0406, new int[]{0x6A1A1A, 0x3A1A4A}, 0.65f, 0.5f, 180, 0xE0703A, 0x6A2A14, false)),
		new Scene("Blauer Ringplanet", STARS, 0xFFFFFF, (p, w, h, u) ->
			space(p, w, h, u, 0x020610, new int[]{0x1A4A8A, 0x3A1A6A}, 0.4f, 0.5f, 190, 0x8AD0FF, 0x2A4A9A, true)),
		new Scene("Sternennebel", STARS, 0xFFE0F8, (p, w, h, u) ->
			space(p, w, h, u, 0x08020E, new int[]{0xFF3AB0, 0x8A3AFF, 0xFF8A3A}, 0.82f, 0.22f, 60, 0xD8C8FF, 0x6A4A9A, false)),
		// ---------- Meer & Strand ----------
		new Scene("Sonnenaufgang am Meer", SPARKLE, 0xFFE8C0, (p, w, h, u) ->
			sea(p, w, h, u, new int[]{0x4A6AA8, 0xE0A0A8, 0xFFD0A0}, 0xFFE0A0, false, 0xA0909A, 0x2A3A5A)),
		new Scene("Türkise Lagune", SPARKLE, 0xFFFFFF, (p, w, h, u) -> {
			sea(p, w, h, u, new int[]{0x3A8AE0, 0x8AC8F0, 0xE0F4FF}, 0xFFFFF0, false, 0x3AD0D0, 0x0A6A8A);
			p.palm(w * 0.85f, h * 1.02f, 620 * u, 0x2A4A2A);
		}),
		new Scene("Palmen bei Nacht", SPARKLE, 0xE8F0FF, (p, w, h, u) -> {
			sea(p, w, h, u, new int[]{0x05081A, 0x101E40, 0x2A3A6A}, 0xE8F0FF, true, 0x1A2A4A, 0x02040A);
			p.palm(w * 0.12f, h * 1.02f, 640 * u, 0x020306);
			p.palm(w * 0.9f, h * 1.04f, 560 * u, 0x020306);
		}),
		new Scene("Pastell-Meer", SPARKLE, 0xFFF0F8, (p, w, h, u) ->
			sea(p, w, h, u, new int[]{0xA8B8F0, 0xF0C8E0, 0xFFE0D0}, 0xFFF0E0, false, 0xD8B8D8, 0x6A7AB0)),
		new Scene("Leuchtende Bucht", SPARKLE, 0x6AFFF0, (p, w, h, u) -> {
			p.sky(0x02040C, 0x061428, 0x0A2034);
			p.stars(900, h * 0.55f, 0xFFFFFF);
			p.ridge(h * 0.56f, 90 * u, 0.55f, 0x050A10, 0x020408);
			p.water(h * 0.58f, 0x04141E, 0x010406, 0x3AFFE0, w * 0.5f, w * 0.5f);
			for (int i = 0; i < 60; i++) p.glow(p.rnd(0, w), p.rnd(h * 0.62f, h), p.rnd(8, 30) * u, 0x3AFFE0, 0.35f);
			p.vignette(0.5f);
		}),
		new Scene("Abendrot am Steg", SPARKLE, 0xFFD0A0, (p, w, h, u) -> {
			sea(p, w, h, u, new int[]{0x3A1A40, 0xC04A5A, 0xFFA04A}, 0xFFC070, false, 0xB0604A, 0x2A1428);
			java.awt.geom.Path2D.Float pier = new java.awt.geom.Path2D.Float();
			pier.moveTo(w * 0.5f - 8 * u, h * 0.6f);
			pier.lineTo(w * 0.5f + 8 * u, h * 0.6f);
			pier.lineTo(w * 0.5f + 190 * u, h);
			pier.lineTo(w * 0.5f - 190 * u, h);
			pier.closePath();
			p.g.setPaint(new java.awt.GradientPaint(0, h * 0.6f, new java.awt.Color(60, 30, 34), 0, h, new java.awt.Color(16, 8, 12)));
			p.g.fill(pier);
			for (int i = 0; i < 7; i++) {
				float k = (i + 1) / 8f, y = h * 0.6f + k * k * h * 0.4f, hw = 8 * u + k * k * 182 * u;
				p.g.setColor(new java.awt.Color(12, 6, 10));
				p.g.fill(new java.awt.geom.Rectangle2D.Float(w * 0.5f - hw - 3 * u * k, y, 4 * u + 6 * u * k, 30 * u * k));
				p.g.fill(new java.awt.geom.Rectangle2D.Float(w * 0.5f + hw - 3 * u * k, y, 4 * u + 6 * u * k, 30 * u * k));
			}
		}),
		// ---------- Unterwasser ----------
		new Scene("Quallen", BUBBLES, 0xC8E8FF, (p, w, h, u) ->
			underwater(p, w, h, u, 0x0A2A5A, 0x020814, 0x8AC8FF, 0x0A2030, new int[]{0xFF8AE0, 0xB08AFF, 0x8AE0FF})),
		new Scene("Seegras-Wald", BUBBLES, 0xE0FFE8, (p, w, h, u) ->
			underwater(p, w, h, u, 0x2A8A7A, 0x041814, 0xE0FFD0, 0x1A4A2A, new int[]{0xE0FF8A})),
		new Scene("Versunkene Lichter", BUBBLES, 0xFFE8C0, (p, w, h, u) ->
			underwater(p, w, h, u, 0x0A3040, 0x01060A, 0xFFE0A0, 0x0A1A1E, new int[]{0xFFC84A, 0xFF8A3A})),
		// ---------- Berge ----------
		new Scene("Lila Berge", FOG, 0xF0D8FF, (p, w, h, u) ->
			mountains(p, w, h, u, new int[]{0x3A2A6A, 0x8A5AA8, 0xE0A0C8}, 0xFFD0E0, h * 0.45f,
				new int[]{0x8A6AB0, 0x6A4A90, 0x4A2E6A, 0x2A1A44}, 0xD8A8D8, false)),
		new Scene("Berge bei Nacht", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x02040C, 0x0A1428, 0x18243E);
			p.stars(900, h * 0.6f, 0xFFFFFF);
			p.moon(w * 0.25f, h * 0.2f, 40 * u, 0xF0F4FF);
			java.awt.geom.Path2D r = p.ridge(h * 0.5f, 180 * u, 0.6f, 0x3A4A66, 0x1A2234);
			p.snowCaps(r, h * 0.42f, 0xC8D8F0);
			p.ridge(h * 0.68f, 110 * u, 0.55f, 0x141C2C, 0x080C14);
			p.forest(h * 0.84f, 120 * u, 240 * u, 0x03050A, 0x18243E, 0.05f, 0, 1.2f);
			p.vignette(0.5f);
		}),
		new Scene("Rote Felsen", FOG, 0xFFE0C0, (p, w, h, u) ->
			mountains(p, w, h, u, new int[]{0x4A8AD0, 0xA8C8E8, 0xFFE8C8}, 0xFFF0C0, h * 0.2f,
				new int[]{0xC8603A, 0xA0482A, 0x7A341E, 0x4A1E10}, 0xE8B890, false)),
		new Scene("Gletscher", FOG, 0xFFFFFF, (p, w, h, u) -> {
			mountains(p, w, h, u, new int[]{0x6AA0D8, 0xB8D8F0, 0xF0F8FF}, 0xFFFFFF, h * 0.2f,
				new int[]{0xD8ECFF, 0xA8D0F0, 0x6A9ACA, 0x3A6A9A}, 0xE8F4FF, true);
			p.water(h * 0.86f, 0x3AA0C8, 0x0A4A6A, 0xFFFFFF, w * 0.6f, 140 * u);
		}),
		new Scene("Blaue Stunde in den Bergen", FOG, 0xD8E0FF, (p, w, h, u) ->
			mountains(p, w, h, u, new int[]{0x0E1A40, 0x2A3A70, 0x6A7AB0}, 0xC8D0FF, h * 0.6f,
				new int[]{0x4A5A8A, 0x34446E, 0x222E50, 0x121A32}, 0x6A7AB0, true)),
		// ---------- Natur ----------
		new Scene("Frühlingswald", PETALS, 0xFFE0F0, (p, w, h, u) -> {
			p.sky(0x6AA8E0, 0xB8DCF4, 0xF0F8FF);
			p.sun(w * 0.8f, h * 0.15f, 45 * u, 0xFFFFE0);
			p.ridge(h * 0.6f, 60 * u, 0.5f, 0x8AC87A, 0x6AA85A);
			for (int i = 0; i < 6; i++) p.tree(w * (0.05f + i * 0.19f), h * (0.72f + (i % 2) * 0.05f), (300 + (i % 3) * 60) * u,
				new int[]{0xFFB8D8, 0xFFD0E4, 0xF098C0}, 0x5A3A2A);
			p.grass(h * 1.02f, 0x4A9A3A, 1000, 90 * u);
			p.vignette(0.2f);
		}),
		new Scene("Pilzwald bei Nacht", FIREFLIES, 0x8AFFE0, (p, w, h, u) -> {
			p.sky(0x05020E, 0x10082A, 0x1A1040);
			p.forest(h * 0.6f, 260 * u, 420 * u, 0x0A0818, 0x1A1040, 0.4f, 0, 1.2f);
			for (int i = 0; i < 18; i++) {
				float x = p.rnd(0, w), y = p.rnd(h * 0.72f, h * 0.98f), s = p.rnd(20, 60) * u;
				p.glow(x, y - s * 0.5f, s * 3, 0x6AFFE0, 0.25f);
				p.ellipse(x, y - s * 0.6f, s, s * 0.55f, new java.awt.Color(0x6A, 0xE8, 0xFF, 220));
				p.g.setColor(new java.awt.Color(0xD8, 0xF0, 0xFF, 200));
				p.g.fill(new java.awt.geom.Rectangle2D.Float(x - s * 0.15f, y - s * 0.6f, s * 0.3f, s * 0.6f));
			}
			p.grass(h * 1.02f, 0x0A1418, 900, 70 * u);
			p.vignette(0.55f);
		}),
		new Scene("Dschungel", FIREFLIES, 0xE0FFB0, (p, w, h, u) -> {
			p.sky(0x4A8A6A, 0x8AC08A, 0xD0E8B0);
			p.rays(w * 0.6f, -60 * u, 14, 0xFFFFD0, 0.2f, 25);
			for (int i = 0; i < 7; i++) p.palm(w * (i / 6f), h * (0.9f + (i % 2) * 0.1f), (420 + (i % 3) * 120) * u, 0x14301A);
			p.forest(h * 0.88f, 200 * u, 320 * u, 0x0A2010, 0x8AC08A, 0.2f, 0, 1.2f);
			p.grass(h * 1.02f, 0x1A4A1A, 1200, 110 * u);
			p.vignette(0.45f);
		}),
		new Scene("Sonnenblumenfeld", FOG, 0xFFF0C0, (p, w, h, u) ->
			field(p, w, h, u, new int[]{0x4A8AE0, 0x9AC8F0, 0xF0F4E0}, 0xFFFFE0, false, new int[]{0xF0C83A, 0x4A7A2A, 0xE0B02A})),
		new Scene("Mohnfeld", FOG, 0xFFE0E0, (p, w, h, u) ->
			field(p, w, h, u, new int[]{0x5A8AD0, 0xB0C8E8, 0xFFE8D0}, 0xFFF0D0, false, new int[]{0xE03A3A, 0x4A7A2A, 0xC82A2A})),
		new Scene("Herbst am See", LEAVES, 0xE8803A, (p, w, h, u) -> {
			lake(p, w, h, u, new int[]{0x5A80B8, 0xE0B090, 0xFFD8A0}, 0xFFE0B0, false, 0x8A3A14);
			for (int i = 0; i < 3; i++) p.tree(w * (0.7f + i * 0.12f), h * (0.9f + i * 0.04f), (380 + i * 60) * u,
				new int[]{0xE0702A, 0xF0A03A, 0xC0401A}, 0x3A2010);
		}),
		new Scene("Lavendel bei Nacht", FIREFLIES, 0xE8C8FF, (p, w, h, u) ->
			field(p, w, h, u, new int[]{0x0A0A24, 0x1E1A44, 0x3A2A5A}, 0xF0E8FF, true, new int[]{0x6A3AA8, 0x1A2A1A, 0x5A2A90})),
		// ---------- Stadt & Fantasie ----------
		new Scene("Skyline am Abend", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x1A2A5A, 0xC05A7A, 0xFFB06A);
			p.sun(w * 0.5f, h * 0.6f, 70 * u, 0xFFD08A);
			p.city(h * 0.72f, 200 * u, 560 * u, 0x1A1424, new int[]{0xFFD27A, 0xFFF0C0}, 0.2f);
			p.water(h * 0.78f, 0x3A2A40, 0x0A0810, 0xFFC070, w * 0.5f, 140 * u);
			p.vignette(0.45f);
		}),
		new Scene("Stadt im Nebel", FOG, 0xE0E4EC, (p, w, h, u) -> {
			p.sky(0x7A8494, 0xA8B0BC, 0xC8CED6);
			p.city(h * 0.66f, 200 * u, 520 * u, 0x6A7484, new int[]{0xFFE8B0}, 0.1f);
			p.haze(h * 0.3f, h * 0.75f, 0xC8CED6, 0.6f);
			p.city(h * 0.86f, 260 * u, 640 * u, 0x3A424E, new int[]{0xFFD27A, 0xFFFFFF}, 0.2f);
			p.haze(h * 0.6f, h, 0xC8CED6, 0.35f);
			p.vignette(0.35f);
		}),
		new Scene("Laternenfest", EMBERS, 0xFFC86A, (p, w, h, u) -> {
			p.sky(0x0A0820, 0x1E1440, 0x4A2A50);
			p.stars(500, h * 0.6f, 0xFFFFFF);
			for (int i = 0; i < 26; i++) p.lantern(p.rnd(0, w), p.rnd(h * 0.05f, h * 0.7f), p.rnd(14, 40) * u, 0xFFB04A);
			p.water(h * 0.74f, 0x1A1430, 0x05040A, 0xFFB04A, w * 0.5f, w * 0.45f);
			p.ridge(h * 0.74f, 40 * u, 0.5f, 0x0A0812, 0x05040A);
			p.vignette(0.5f);
		}),
		new Scene("Lava-See", EMBERS, 0xFFA83A, (p, w, h, u) -> {
			p.sky(0x140404, 0x3A0A06, 0x6A1A08);
			p.clouds(20, -40 * u, h * 0.4f, 0x1E0806, 0.55f, 200);
			p.ridge(h * 0.5f, 150 * u, 0.65f, 0x2A0E0A, 0x140604);
			p.water(h * 0.66f, 0xFF7A1A, 0xA0200A, 0xFFF07A, w * 0.5f, w * 0.5f);
			p.glow(w * 0.5f, h * 0.8f, 800 * u, 0xFF5A0A, 0.35f);
			p.vignette(0.6f);
		}),
	};
}
