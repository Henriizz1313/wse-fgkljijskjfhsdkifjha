package net.henrysmod.gui;

import java.awt.image.BufferedImage;

/** Die 50 Hintergrund-Szenen von HENRIIZZ Styles: gemaltes Bild plus Animation (Regen, Schnee, ...). */
public final class SceneList {
	public static final int NONE = 0, RAIN = 1, STORM = 2, SNOW = 3, BLIZZARD = 4, STARS = 5, FIREFLIES = 6, BUBBLES = 7,
		PETALS = 8, LEAVES = 9, EMBERS = 10, FOG = 11, SPARKLE = 12, RAVENS = 13;

	interface Paint {
		void paint(ScenePainter p, float w, float h, float u);
	}

	/** name, Animation, Farbe der Animation, Malfunktion. */
	public record Scene(String name, int fx, int fxColor, Paint paint) {}

	private SceneList() {
	}

	public static BufferedImage render(int idx, int w, int h) {
		Scene s = ALL[Math.max(0, Math.min(ALL.length - 1, idx))];
		BufferedImage img = new BufferedImage(Math.max(16, w), Math.max(16, h), BufferedImage.TYPE_INT_ARGB);
		ScenePainter p = new ScenePainter(img, 1000L + idx * 7919L);
		s.paint().paint(p, p.w(), p.h(), p.u());
		p.done();
		return img;
	}

	private static Scene[] merge() {
		java.util.List<Scene> l = new java.util.ArrayList<>(java.util.Arrays.asList(BASE).subList(0, BASE.length - 2));
		l.addAll(java.util.Arrays.asList(SceneMore.ALL));
		l.addAll(java.util.Arrays.asList(SceneHero.ALL));
		l.add(BASE[BASE.length - 2]);
		l.add(BASE[BASE.length - 1]);
		return l.toArray(new Scene[0]);
	}

	public static int index(String name) {
		for (int i = 0; i < ALL.length; i++) if (ALL[i].name().equals(name)) return i;
		return 0;
	}

	// ---------- gemeinsame Bausteine ----------

	static void rainForest(ScenePainter p, float w, float h, float u, int[] sky, int fog, int far, int near, int light, boolean night) {
		p.sky(sky);
		if (night) p.glow(w * 0.72f, h * 0.16f, 260 * u, 0x9AB0D0, 0.18f);
		p.clouds(16, -40 * u, h * 0.35f, ScenePainter.mix(sky[1], 0x000000, 0.2f), 0.45f, 170);
		p.ridge(h * 0.5f, 70 * u, 0.55f, ScenePainter.mix(far, fog, 0.6f), ScenePainter.mix(far, fog, 0.4f));
		p.haze(h * 0.38f, h * 0.62f, fog, 0.55f);
		p.forest(h * 0.6f, 200 * u, 360 * u, far, fog, 0.55f, 0, 1.1f);
		p.haze(h * 0.5f, h * 0.72f, fog, 0.4f);
		p.forest(h * 0.7f, 360 * u, 600 * u, near, fog, 0.25f, 0, 0.7f);
		p.path(h * 0.64f, 50 * u, ScenePainter.mix(near, 0x202830, 0.5f), light);
		p.haze(h * 0.6f, h * 0.8f, fog, 0.25f);
		p.lamp(w * 0.33f, h * 0.9f, 430 * u, light);
		p.lamp(w * 0.66f, h * 0.73f, 210 * u, light);
		p.lamp(w * 0.55f, h * 0.67f, 110 * u, light);
		p.pine(w * 0.03f, h * 1.04f, 1050 * u, ScenePainter.mix(near, 0x000000, 0.5f), 0);
		p.pine(w * 0.97f, h * 1.08f, 1150 * u, ScenePainter.mix(near, 0x000000, 0.5f), 0);
		p.vignette(0.6f);
	}

	static void snowForest(ScenePainter p, float w, float h, float u, int[] sky, int fog, boolean night, boolean moon) {
		p.sky(sky);
		if (night) p.stars(500, h * 0.55f, 0xFFFFFF);
		if (moon) p.moon(w * 0.75f, h * 0.18f, 55 * u, 0xE8F0FF);
		java.awt.geom.Path2D r1 = p.ridge(h * 0.45f, 150 * u, 0.55f, ScenePainter.mix(0x8A9AB8, fog, 0.4f), ScenePainter.mix(0x5A6A88, fog, 0.4f));
		p.snowCaps(r1, h * 0.38f, 0xF4F8FF);
		p.haze(h * 0.42f, h * 0.62f, fog, 0.55f);
		p.forest(h * 0.6f, 180 * u, 320 * u, 0x1E3A2E, fog, 0.6f, 0xF4F8FF, 1.2f);
		p.haze(h * 0.55f, h * 0.72f, fog, 0.35f);
		p.forest(h * 0.74f, 320 * u, 560 * u, 0x14281E, fog, 0.3f, 0xF4F8FF, 0.6f);
		p.ridge(h * 0.86f, 25 * u, 0.5f, night ? 0xC8D4EC : 0xF4F8FF, night ? 0x8A9AC0 : 0xD8E4F0);
	}

	static void mountains(ScenePainter p, float w, float h, float u, int[] sky, int sunCol, float sunY, int[] ridges, int fog, boolean caps) {
		p.sky(sky);
		p.sun(w * 0.62f, sunY, 50 * u, sunCol);
		p.clouds(10, h * 0.1f, h * 0.4f, ScenePainter.mix(sunCol, 0xFFFFFF, 0.5f), 0.25f, 140);
		for (int i = 0; i < ridges.length; i++) {
			float base = h * (0.45f + i * 0.11f);
			java.awt.geom.Path2D r = p.ridge(base, (180 - i * 30) * u, 0.55f, ScenePainter.mix(ridges[i], fog, 0.25f), ridges[i]);
			if (caps && i == 0) p.snowCaps(r, base - 90 * u, 0xFFF4F0);
			p.haze(base - 40 * u, base + 120 * u, fog, 0.35f);
		}
		p.vignette(0.35f);
	}

	static void sea(ScenePainter p, float w, float h, float u, int[] sky, int sunCol, boolean moon, int waterTop, int waterBottom) {
		p.sky(sky);
		float hor = h * 0.58f;
		if (moon) {
			p.stars(400, hor, 0xFFFFFF);
			p.moon(w * 0.5f, h * 0.24f, 60 * u, sunCol);
		} else p.sun(w * 0.5f, hor - 30 * u, 70 * u, sunCol);
		p.clouds(12, h * 0.08f, h * 0.45f, ScenePainter.mix(sunCol, sky[0], 0.5f), 0.3f, 150);
		p.water(hor, waterTop, waterBottom, sunCol, w * 0.5f, 120 * u);
		p.haze(hor - 30 * u, hor + 30 * u, sunCol, 0.25f);
		p.vignette(0.45f);
	}

	static void lake(ScenePainter p, float w, float h, float u, int[] sky, int light, boolean night, int treeCol) {
		p.sky(sky);
		float hor = h * 0.6f;
		if (night) {
			p.stars(600, hor, 0xFFFFFF);
			p.moon(w * 0.3f, h * 0.2f, 50 * u, light);
		} else p.sun(w * 0.3f, h * 0.4f, 45 * u, light);
		p.ridge(hor, 90 * u, 0.55f, ScenePainter.mix(treeCol, sky[sky.length - 1], 0.5f), treeCol);
		p.forest(hor + 5 * u, 80 * u, 160 * u, treeCol, sky[sky.length - 1], night ? 0.15f : 0.35f, 0, 1.4f);
		p.water(hor + 10 * u, ScenePainter.mix(sky[sky.length - 1], 0x000000, 0.3f), ScenePainter.mix(sky[0], 0x000000, 0.5f), light, w * 0.3f, 80 * u);
		p.haze(hor - 20 * u, hor + 60 * u, ScenePainter.mix(light, 0xFFFFFF, 0.5f), night ? 0.1f : 0.4f);
		p.grass(h, 0x05080A, 400, 90 * u);
		p.vignette(0.5f);
	}

	private static final Scene[] BASE = {
		new Scene("Regenwald bei Nacht", RAIN, 0xB8C8E0, (p, w, h, u) ->
			rainForest(p, w, h, u, new int[]{0x070B14, 0x111C2C, 0x1C2A3C}, 0x34465C, 0x0E1824, 0x07100C, 0xFFC870, true)),
		new Scene("Regen im Wald (Dämmerung)", RAIN, 0xD8D0D8, (p, w, h, u) ->
			rainForest(p, w, h, u, new int[]{0x2A3048, 0x5A5470, 0x9A7A80}, 0x7A7088, 0x1E2230, 0x0E1014, 0xFFB870, false)),
		new Scene("Nebelwald im Regen", RAIN, 0xD8E0E0, (p, w, h, u) ->
			rainForest(p, w, h, u, new int[]{0x4A5A5A, 0x7A8A88, 0x9AA8A4}, 0x8A9894, 0x2A3A34, 0x142018, 0xFFE0A0, false)),
		new Scene("Regen in der Stadt", RAIN, 0xB8C8E8, (p, w, h, u) -> {
			p.sky(0x080A14, 0x141A2C, 0x2A2A40);
			p.glow(w * 0.5f, h * 0.7f, 700 * u, 0xFF9A5A, 0.18f);
			p.city(h * 0.66f, 150 * u, 420 * u, 0x141A28, new int[]{0xFFD27A, 0xFFE8B0, 0x8AC8FF}, 0.3f);
			p.haze(h * 0.45f, h * 0.7f, 0x3A3A55, 0.45f);
			p.city(h * 0.74f, 200 * u, 560 * u, 0x0A0E16, new int[]{0xFFC870, 0xFFFFFF, 0xFF8A5A}, 0.35f);
			p.water(h * 0.74f, 0x10141E, 0x05070C, 0xFFC870, w * 0.5f, w * 0.45f);
			p.bokeh(45, h * 0.6f, h, new int[]{0xFFC870, 0xFF6A4A, 0x8AC8FF, 0xFFFFFF});
			p.lamp(w * 0.2f, h * 0.98f, 380 * u, 0xFFC870);
			p.lamp(w * 0.82f, h * 0.96f, 340 * u, 0xFFC870);
			p.vignette(0.55f);
		}),
		new Scene("Neonstadt im Regen", RAIN, 0xE0C8F0, (p, w, h, u) -> {
			p.sky(0x0A0418, 0x1A0A30, 0x3A1040);
			p.glow(w * 0.3f, h * 0.65f, 600 * u, 0xFF3AD0, 0.22f);
			p.glow(w * 0.75f, h * 0.6f, 600 * u, 0x3AD0FF, 0.2f);
			p.city(h * 0.68f, 180 * u, 500 * u, 0x140A22, new int[]{0xFF3AD0, 0x3AD0FF, 0xB04AFF}, 0.28f);
			p.haze(h * 0.5f, h * 0.72f, 0x5A2A70, 0.4f);
			p.city(h * 0.76f, 240 * u, 620 * u, 0x08040E, new int[]{0xFF3AD0, 0x3AFFE0, 0xFFFFFF}, 0.3f);
			p.water(h * 0.76f, 0x14081E, 0x05020A, 0xFF5AE0, w * 0.4f, w * 0.4f);
			p.bokeh(60, h * 0.55f, h, new int[]{0xFF3AD0, 0x3AD0FF, 0xB04AFF, 0x3AFFE0});
			p.vignette(0.55f);
		}),
		new Scene("Stadt bei Nacht", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x02040C, 0x0A1430, 0x1A2850);
			p.stars(700, h * 0.6f, 0xFFFFFF);
			p.moon(w * 0.8f, h * 0.15f, 45 * u, 0xF0F4FF);
			p.city(h * 0.7f, 150 * u, 480 * u, 0x0A0E1A, new int[]{0xFFD27A, 0xFFFFFF, 0x8AC8FF}, 0.4f);
			p.water(h * 0.72f, 0x0A1020, 0x02040A, 0xFFD27A, w * 0.5f, w * 0.48f);
			p.vignette(0.5f);
		}),
		new Scene("Gewitter über den Bergen", STORM, 0xC8D0E0, (p, w, h, u) -> {
			p.sky(0x1A1E2A, 0x3A4252, 0x5A6272);
			p.clouds(24, -60 * u, h * 0.4f, 0x14161E, 0.5f, 200);
			p.glow(w * 0.6f, h * 0.25f, 400 * u, 0xA8B8FF, 0.12f);
			p.ridge(h * 0.55f, 180 * u, 0.55f, 0x2A303C, 0x141820);
			p.haze(h * 0.45f, h * 0.7f, 0x3A4250, 0.5f);
			p.forest(h * 0.75f, 260 * u, 460 * u, 0x0A0E10, 0x3A4250, 0.2f, 0, 0.9f);
			p.vignette(0.65f);
		}),
		new Scene("Sturm über dem Meer", STORM, 0xC8D8E8, (p, w, h, u) -> {
			p.sky(0x18202C, 0x34424E, 0x56687A);
			p.clouds(26, -60 * u, h * 0.45f, 0x141C24, 0.5f, 210);
			p.water(h * 0.6f, 0x2A3A48, 0x0A1218, 0xA8C0D8, w * 0.5f, w * 0.5f);
			p.haze(h * 0.5f, h * 0.7f, 0x3A4A5A, 0.5f);
			p.vignette(0.6f);
		}),
		new Scene("Verschneiter Wald", SNOW, 0xFFFFFF, (p, w, h, u) -> {
			snowForest(p, w, h, u, new int[]{0x8AA4C4, 0xBCCCE0, 0xE8EEF6}, 0xDCE6F2, false, false);
			p.vignette(0.25f);
		}),
		new Scene("Winternacht", SNOW, 0xFFFFFF, (p, w, h, u) -> {
			snowForest(p, w, h, u, new int[]{0x050A1E, 0x142246, 0x2A3E6A}, 0x3A5080, true, true);
			p.vignette(0.5f);
		}),
		new Scene("Schneesturm", BLIZZARD, 0xFFFFFF, (p, w, h, u) -> {
			snowForest(p, w, h, u, new int[]{0x8A98A8, 0xB0BCC8, 0xD0D8E0}, 0xC8D2DC, false, false);
			p.haze(0, h, 0xE0E8F0, 0.45f);
			p.vignette(0.3f);
		}),
		new Scene("Weihnachtsdorf", SNOW, 0xFFFFFF, (p, w, h, u) -> {
			snowForest(p, w, h, u, new int[]{0x0A0A24, 0x1E1E4A, 0x3A3060}, 0x4A4070, true, true);
			for (int i = 0; i < 5; i++) p.cabin(w * (0.12f + i * 0.19f), h * 0.88f + (i % 2) * 18 * u, (140 + (i % 3) * 30) * u, 0x5A3A2A, 0xF4F8FF, 0xFFC060);
			for (int i = 0; i < 40; i++) {
				float x = w * i / 40f;
				int col = new int[]{0xFF3048, 0xFFD838, 0x38A8FF, 0x58FF78}[i % 4];
				p.glow(x, h * 0.93f + (float) Math.sin(i * 0.7) * 10 * u, 18 * u, col, 0.8f);
			}
			p.vignette(0.5f);
		}),
		new Scene("Polarlicht Grün", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x02060E, 0x061428, 0x0E2238);
			p.stars(700, h * 0.7f, 0xFFFFFF);
			p.aurora(h * 0.32f, 60 * u, 0x3AFF8A, 0x1AD6FF, 0.55f);
			java.awt.geom.Path2D r = p.ridge(h * 0.62f, 130 * u, 0.55f, 0x2A3A50, 0x0E1624);
			p.snowCaps(r, h * 0.56f, 0xC8FFE8);
			p.water(h * 0.7f, 0x0A2028, 0x020608, 0x3AFF8A, w * 0.5f, w * 0.45f);
			p.forest(h * 0.72f, 90 * u, 170 * u, 0x040A08, 0x0A2028, 0.05f, 0, 1.2f);
			p.water(h * 0.76f, 0x0A2028, 0x020608, 0x3AFF8A, w * 0.5f, w * 0.45f);
			p.vignette(0.5f);
		}),
		new Scene("Polarlicht Lila", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x05020E, 0x120828, 0x22103A);
			p.stars(700, h * 0.7f, 0xFFFFFF);
			p.aurora(h * 0.3f, 70 * u, 0xC04DFF, 0xFF6AD5, 0.55f);
			p.ridge(h * 0.66f, 110 * u, 0.55f, 0x2A2040, 0x100A1E);
			p.forest(h * 0.78f, 220 * u, 380 * u, 0x0A0612, 0x2A2040, 0.1f, 0xE8D8FF, 0.9f);
			p.vignette(0.5f);
		}),
		new Scene("Polarlicht über dem See", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x02040C, 0x081830, 0x10304A);
			p.stars(800, h * 0.6f, 0xFFFFFF);
			p.aurora(h * 0.25f, 50 * u, 0x6AFFC8, 0x3A8AFF, 0.5f);
			p.forest(h * 0.58f, 70 * u, 150 * u, 0x030608, 0x10304A, 0.05f, 0, 1.6f);
			p.water(h * 0.6f, 0x0E3040, 0x02060A, 0x6AFFC8, w * 0.5f, w * 0.5f);
			p.vignette(0.5f);
		}),
		new Scene("Berge im Sonnenuntergang", FOG, 0xFFD0B0, (p, w, h, u) ->
			mountains(p, w, h, u, new int[]{0x2A1A4A, 0xC0405A, 0xFF8A4A, 0xFFD08A}, 0xFFB060, h * 0.5f,
				new int[]{0x5A3A6A, 0x3A2450, 0x24163A, 0x140A22}, 0xFF9A7A, false)),
		new Scene("Berge am Morgen", FOG, 0xFFFFFF, (p, w, h, u) ->
			mountains(p, w, h, u, new int[]{0x5A8AD0, 0x9AC0E8, 0xE0ECF8}, 0xFFF4D0, h * 0.3f,
				new int[]{0x7A90B8, 0x5A7098, 0x3A5078, 0x24364E}, 0xC8D8F0, true)),
		new Scene("Alpenglühen", FOG, 0xFFE0E8, (p, w, h, u) ->
			mountains(p, w, h, u, new int[]{0x3A4A8A, 0xA07AB0, 0xFFB0A0}, 0xFFC0A0, h * 0.56f,
				new int[]{0xC08A9A, 0x7A5A80, 0x4A3A60, 0x241A38}, 0xFFB0B8, true)),
		new Scene("Nebelberge", FOG, 0xFFFFFF, (p, w, h, u) -> {
			mountains(p, w, h, u, new int[]{0x8A9AA8, 0xB8C4CC, 0xDCE2E6}, 0xFFFFFF, h * 0.3f,
				new int[]{0x6A7A88, 0x52626E, 0x3A4852, 0x22303A}, 0xD8E0E4, false);
			p.haze(h * 0.4f, h, 0xE8EEF0, 0.5f);
		}),
		new Scene("Milchstraße", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x02030A, 0x0A0E24, 0x1A1C3A);
			p.stars(900, h, 0xFFFFFF);
			p.milkyWay(0xA8B8FF);
			p.glow(w * 0.5f, h, 600 * u, 0x3A4A8A, 0.3f);
			p.ridge(h * 0.8f, 60 * u, 0.5f, 0x05060C, 0x020206);
			p.tree(w * 0.78f, h * 0.83f, 420 * u, new int[]{0x05060C, 0x080A12}, 0x05060C);
			p.vignette(0.5f);
		}),
		new Scene("Galaxie", STARS, 0xFFE8FF, (p, w, h, u) -> {
			p.sky(0x05020E, 0x0E0624, 0x05020E);
			for (int i = 0; i < 30; i++) p.glow(p.rnd(0, w), p.rnd(0, h), p.rnd(150, 420) * u, new int[]{0x8A3AFF, 0xFF3AB0, 0x3A8AFF, 0x3AFFD0}[i % 4], 0.08f);
			p.stars(1400, h, 0xFFFFFF);
			p.glow(w * 0.55f, h * 0.45f, 300 * u, 0xFFE0F8, 0.25f);
			p.vignette(0.55f);
		}),
		new Scene("Planet mit Ring", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x020208, 0x080A1A, 0x02020A);
			p.stars(1200, h, 0xFFFFFF);
			p.glow(w * 0.2f, h * 0.3f, 500 * u, 0x3A2A8A, 0.15f);
			p.planet(w * 0.62f, h * 0.55f, 210 * u, 0xE8B878, 0x8A5A3A, true);
			p.planet(w * 0.2f, h * 0.25f, 40 * u, 0x8AC8FF, 0x2A4A8A, false);
			p.vignette(0.5f);
		}),
		new Scene("Sternenhimmel über Hügeln", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x020414, 0x0A1438, 0x24305A);
			p.stars(1100, h * 0.8f, 0xFFFFFF);
			p.ridge(h * 0.72f, 70 * u, 0.5f, 0x0E1428, 0x080C18);
			p.ridge(h * 0.82f, 50 * u, 0.5f, 0x060810, 0x020306);
			p.vignette(0.5f);
		}),
		new Scene("Strand im Sonnenuntergang", SPARKLE, 0xFFE0A0, (p, w, h, u) ->
			sea(p, w, h, u, new int[]{0x2A1A4A, 0xD0506A, 0xFF9A4A, 0xFFD88A}, 0xFFC060, false, 0xD07050, 0x2A1A3A)),
		new Scene("Mondnacht am Meer", SPARKLE, 0xE8F0FF, (p, w, h, u) ->
			sea(p, w, h, u, new int[]{0x02040E, 0x0A1430, 0x1A2A50}, 0xE8F0FF, true, 0x142040, 0x02040A)),
		new Scene("Tropenstrand", SPARKLE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x2A8AE0, 0x7AC0F0, 0xD0ECFF);
			p.sun(w * 0.8f, h * 0.18f, 50 * u, 0xFFF8D0);
			p.clouds(10, h * 0.1f, h * 0.4f, 0xFFFFFF, 0.6f, 140);
			p.water(h * 0.55f, 0x2AC8D0, 0x0A6A9A, 0xFFFFFF, w * 0.8f, w * 0.3f);
			p.dunes(h * 0.82f, 0xF8E8B8, 0xD8B878, 2);
			p.palm(w * 0.12f, h * 1.0f, 620 * u, 0x2A6A2A);
			p.palm(w * 0.24f, h * 0.98f, 480 * u, 0x2A7A2A);
			p.palm(w * 0.9f, h * 1.02f, 560 * u, 0x2A6A2A);
			p.vignette(0.25f);
		}),
		new Scene("Unterwasser", BUBBLES, 0xC8F0FF, (p, w, h, u) -> {
			p.sky(0x2A9AD0, 0x0A5A8A, 0x02203A);
			p.rays(w * 0.5f, -80 * u, 14, 0xC8F0FF, 0.18f, 35);
			p.kelp(30, 0x1A6A4A);
			p.dunes(h * 0.88f, 0xC8B080, 0x6A5A3A, 2);
			p.vignette(0.5f);
		}),
		new Scene("Tiefsee", BUBBLES, 0x8AE0FF, (p, w, h, u) -> {
			p.sky(0x02203A, 0x020E1E, 0x000408);
			p.rays(w * 0.4f, -80 * u, 6, 0x5AB0E0, 0.08f, 25);
			for (int i = 0; i < 40; i++) p.glow(p.rnd(0, w), p.rnd(h * 0.3f, h), p.rnd(10, 40) * u, new int[]{0x3AFFE0, 0x3A8AFF, 0xB04AFF}[i % 3], 0.5f);
			p.kelp(14, 0x0A2A2A);
			p.vignette(0.6f);
		}),
		new Scene("Korallenriff", BUBBLES, 0xE0FFFF, (p, w, h, u) -> {
			p.sky(0x3ACAE0, 0x1A8AC0, 0x0A3A6A);
			p.rays(w * 0.6f, -80 * u, 12, 0xFFFFFF, 0.15f, 30);
			p.dunes(h * 0.8f, 0xE8D8A8, 0x8A7A5A, 2);
			int[] cols = {0xFF6A8A, 0xFFA84A, 0xC86AFF, 0xFF4A6A, 0xFFD84A};
			for (int i = 0; i < 26; i++) p.coral(p.rnd(0, w), h * p.rnd(0.82f, 0.98f), p.rnd(60, 160) * u, cols[i % cols.length]);
			p.kelp(12, 0x2A8A5A);
			p.vignette(0.35f);
		}),
		new Scene("Wüste am Abend", FOG, 0xFFE0B0, (p, w, h, u) -> {
			p.sky(0x3A2A5A, 0xC0605A, 0xFFB070);
			p.sun(w * 0.3f, h * 0.55f, 60 * u, 0xFFC070);
			p.dunes(h * 0.6f, 0xE0905A, 0x7A3A2A, 4);
			p.vignette(0.45f);
		}),
		new Scene("Wüstennacht", STARS, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x020410, 0x0A1030, 0x2A2448);
			p.stars(1000, h * 0.7f, 0xFFFFFF);
			p.milkyWay(0xC8B0FF);
			p.dunes(h * 0.7f, 0x3A3050, 0x100C18, 3);
			p.vignette(0.5f);
		}),
		new Scene("Kirschblüten", PETALS, 0xFFC8E0, (p, w, h, u) -> {
			p.sky(0x8AB8E8, 0xD8C8E8, 0xFFE0E8);
			p.sun(w * 0.75f, h * 0.25f, 40 * u, 0xFFF4F0);
			java.awt.geom.Path2D r = p.ridge(h * 0.55f, 200 * u, 0.45f, 0x8A90C0, 0x6A70A0);
			p.snowCaps(r, h * 0.45f, 0xFFFFFF);
			p.haze(h * 0.5f, h * 0.7f, 0xFFE8F0, 0.5f);
			for (int i = 0; i < 7; i++)
				p.tree(w * (0.05f + i * 0.15f), h * (0.86f + (i % 2) * 0.05f), (380 + (i % 3) * 120) * u, new int[]{0xFFB8D8, 0xFF9AC8, 0xFFD8E8, 0xF080B0}, 0x3A2A2A);
			p.ridge(h * 0.92f, 20 * u, 0.5f, 0x8AB870, 0x5A8A4A);
			p.vignette(0.25f);
		}),
		new Scene("Kirschblüten bei Nacht", PETALS, 0xFFB8D8, (p, w, h, u) -> {
			p.sky(0x0A0A24, 0x2A1A44, 0x4A2A5A);
			p.stars(400, h * 0.5f, 0xFFFFFF);
			p.moon(w * 0.2f, h * 0.18f, 50 * u, 0xFFF0F4);
			for (int i = 0; i < 6; i++)
				p.tree(w * (0.1f + i * 0.17f), h * 0.9f, (420 + (i % 3) * 100) * u, new int[]{0xE080B0, 0xC0609A, 0xFFA8D0}, 0x1A1018);
			for (int i = 0; i < 8; i++) p.lantern(w * (0.08f + i * 0.12f), h * (0.45f + (i % 2) * 0.06f), 22 * u, 0xFF8A3A);
			p.ridge(h * 0.92f, 20 * u, 0.5f, 0x1A1A2A, 0x0A0A14);
			p.vignette(0.5f);
		}),
		new Scene("Herbstwald", LEAVES, 0xE0702A, (p, w, h, u) -> {
			p.sky(0x6A8AB0, 0xC0B8A8, 0xF0D0A0);
			p.ridge(h * 0.55f, 90 * u, 0.55f, 0xA07A5A, 0x7A5A3A);
			p.haze(h * 0.45f, h * 0.65f, 0xF0D8B0, 0.45f);
			for (int i = 0; i < 12; i++)
				p.tree(p.rnd(0, w), h * p.rnd(0.82f, 0.95f), p.rnd(300, 560) * u, new int[]{0xE0702A, 0xC8402A, 0xF0A83A, 0x8A3A1A}, 0x3A2414);
			p.ridge(h * 0.95f, 15 * u, 0.5f, 0x8A4A2A, 0x4A2A14);
			p.vignette(0.35f);
		}),
		new Scene("Goldener Herbst", LEAVES, 0xFFC83A, (p, w, h, u) -> {
			p.sky(0xF0B060, 0xFFD890, 0xFFF0C8);
			p.sun(w * 0.7f, h * 0.35f, 60 * u, 0xFFE0A0);
			p.rays(w * 0.7f, h * 0.35f, 10, 0xFFF0C0, 0.12f, 60);
			for (int i = 0; i < 12; i++)
				p.tree(p.rnd(0, w), h * p.rnd(0.82f, 0.96f), p.rnd(300, 560) * u, new int[]{0xFFC83A, 0xE08A2A, 0xFFE070, 0xC86A1A}, 0x4A3018);
			p.ridge(h * 0.96f, 12 * u, 0.5f, 0xC88A3A, 0x7A4A1A);
			p.vignette(0.3f);
		}),
		new Scene("Vulkan", EMBERS, 0xFFA83A, (p, w, h, u) -> {
			p.sky(0x0A0404, 0x2A0A0A, 0x5A1A0A);
			p.clouds(22, -40 * u, h * 0.45f, 0x1A0A0A, 0.55f, 180);
			p.glow(w * 0.5f, h * 0.35f, 400 * u, 0xFF5A1A, 0.35f);
			p.volcano(w * 0.5f, h * 0.8f, h * 0.48f, w * 0.7f);
			p.ridge(h * 0.7f, 60 * u, 0.5f, 0x2A1410, 0x0A0505);
			p.glow(w * 0.5f, h * 0.95f, 700 * u, 0xFF4A0A, 0.3f);
			p.vignette(0.6f);
		}),
		new Scene("Nether", EMBERS, 0xFF6A2A, (p, w, h, u) -> {
			p.sky(0x2A0606, 0x4A0A0A, 0x7A1A0A);
			p.haze(0, h, 0x8A2A1A, 0.3f);
			p.ridge(h * 0.45f, 160 * u, 0.6f, 0x5A1A14, 0x3A0A0A);
			p.ridge(h * 0.65f, 120 * u, 0.6f, 0x3A0A0A, 0x1E0404);
			p.water(h * 0.8f, 0xFF6A1A, 0xC0300A, 0xFFE07A, w * 0.5f, w * 0.5f);
			p.glow(w * 0.5f, h * 0.85f, 800 * u, 0xFF6A1A, 0.35f);
			p.vignette(0.6f);
		}),
		new Scene("Synthwave", STARS, 0xFFC8F0, (p, w, h, u) -> {
			p.sky(0x0A0420, 0x2A0A4A, 0xA02A80);
			p.stars(400, h * 0.5f, 0xFFFFFF);
			p.synth(0xFFE04A, 0xFF2A8A, 0xFF3AD0);
			p.vignette(0.45f);
		}),
		new Scene("Retro Sonnenuntergang", STARS, 0xC8F0FF, (p, w, h, u) -> {
			p.sky(0x020A2A, 0x1A2A6A, 0xE05A8A);
			p.stars(300, h * 0.45f, 0xFFFFFF);
			p.synth(0xFFF07A, 0xFF5A3A, 0x3AD0FF);
			p.vignette(0.45f);
		}),
		new Scene("Glühwürmchen-Wiese", FIREFLIES, 0xFFF27A, (p, w, h, u) -> {
			p.sky(0x050A1A, 0x0E1A30, 0x1A2A3A);
			p.stars(500, h * 0.6f, 0xFFFFFF);
			p.moon(w * 0.8f, h * 0.2f, 40 * u, 0xFFF8E0);
			p.ridge(h * 0.62f, 60 * u, 0.5f, 0x0E1A1E, 0x08100E);
			for (int i = 0; i < 4; i++) p.tree(w * (0.1f + i * 0.28f), h * 0.66f, (340 + i * 40) * u, new int[]{0x0A1410, 0x0E1A14}, 0x060A08);
			p.ridge(h * 0.8f, 30 * u, 0.5f, 0x08120C, 0x030604);
			p.grass(h * 1.02f, 0x0A160E, 1500, 140 * u);
			p.vignette(0.5f);
		}),
		new Scene("Sommernacht", FIREFLIES, 0xFFD27A, (p, w, h, u) ->
			lake(p, w, h, u, new int[]{0x140A2A, 0x3A2050, 0x8A4A6A}, 0xFFD8B0, true, 0x0A0810)),
		new Scene("Mondsee", STARS, 0xFFFFFF, (p, w, h, u) ->
			lake(p, w, h, u, new int[]{0x02040E, 0x0A1430, 0x1A2850}, 0xE8F0FF, true, 0x03050A)),
		new Scene("See am Morgen", FOG, 0xFFFFFF, (p, w, h, u) ->
			lake(p, w, h, u, new int[]{0x8AA8D0, 0xE0C8D0, 0xFFE0C0}, 0xFFF0D0, false, 0x3A4A50)),
		new Scene("Morgennebel im Wald", FOG, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0xA8B8B0, 0xD8DCC8, 0xF0E8D0);
			p.glow(w * 0.6f, h * 0.15f, 500 * u, 0xFFF4D0, 0.5f);
			p.forest(h * 0.55f, 260 * u, 420 * u, 0x4A5A50, 0xD8DCC8, 0.6f, 0, 1.2f);
			p.rays(w * 0.6f, -40 * u, 12, 0xFFF4D0, 0.22f, 30);
			p.haze(h * 0.45f, h * 0.7f, 0xE8ECE0, 0.6f);
			p.forest(h * 0.78f, 420 * u, 700 * u, 0x1A2A20, 0xD8DCC8, 0.25f, 0, 0.6f);
			p.haze(h * 0.7f, h, 0xE8ECE0, 0.45f);
			p.vignette(0.3f);
		}),
		new Scene("Lichtstrahlen im Wald", FIREFLIES, 0xFFF0B0, (p, w, h, u) -> {
			p.sky(0x2A4A30, 0x5A7A4A, 0x8AA060);
			p.forest(h * 0.6f, 300 * u, 520 * u, 0x1A3020, 0x7A9A6A, 0.5f, 0, 1.3f);
			p.rays(w * 0.35f, -60 * u, 16, 0xFFF4C0, 0.25f, 25);
			p.forest(h * 0.85f, 500 * u, 800 * u, 0x0A140C, 0x5A7A4A, 0.15f, 0, 0.5f);
			p.grass(h * 1.02f, 0x2A4A20, 900, 90 * u);
			p.vignette(0.45f);
		}),
		new Scene("Hütte im Schnee", SNOW, 0xFFFFFF, (p, w, h, u) -> {
			snowForest(p, w, h, u, new int[]{0x2A2A50, 0x6A5A80, 0xD8A0A0}, 0xB8A8C0, false, false);
			p.cabin(w * 0.5f, h * 0.9f, 260 * u, 0x6A4A30, 0xF8FAFF, 0xFFC060);
			p.vignette(0.4f);
		}),
		new Scene("Grüne Hügel", FOG, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x3A8AE0, 0x8AC0F0, 0xE0F0FF);
			p.sun(w * 0.2f, h * 0.15f, 45 * u, 0xFFF8D8);
			p.clouds(14, h * 0.05f, h * 0.35f, 0xFFFFFF, 0.65f, 150);
			p.ridge(h * 0.6f, 80 * u, 0.5f, 0x7AB86A, 0x5A9A4A);
			p.ridge(h * 0.72f, 70 * u, 0.5f, 0x5AA84A, 0x3A8A2A);
			p.ridge(h * 0.86f, 60 * u, 0.5f, 0x3A9A3A, 0x1E6A1E);
			p.tree(w * 0.75f, h * 0.78f, 360 * u, new int[]{0x2A8A2A, 0x3AA83A, 0x1E6A1E}, 0x4A3020);
			p.grass(h * 1.02f, 0x2A7A2A, 800, 80 * u);
			p.vignette(0.2f);
		}),
		new Scene("Lavendelfeld", FOG, 0xFFF0FF, (p, w, h, u) -> {
			p.sky(0x6A7AC8, 0xC0A8D8, 0xFFD8C8);
			p.sun(w * 0.5f, h * 0.48f, 50 * u, 0xFFE8C8);
			p.ridge(h * 0.55f, 40 * u, 0.5f, 0x8A80B0, 0x6A609A);
			for (int i = 0; i < 18; i++) {
				float y = h * 0.58f + i * i * h * 0.0013f;
				p.ridge(y + 10 * u, (2 + i) * u, 0.5f, i % 2 == 0 ? 0x8A5AC8 : 0x5A7A3A, i % 2 == 0 ? 0x6A3AA8 : 0x3A5A2A);
			}
			p.vignette(0.3f);
		}),
		new Scene("Dunkel (Standard)", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x14141C, 0x0C0C12, 0x07070B);
			p.glow(w * 0.2f, h * 0.2f, 500 * u, 0x3A3A6A, 0.2f);
			p.glow(w * 0.8f, h * 0.8f, 500 * u, 0x3A2A5A, 0.15f);
			p.vignette(0.4f);
		}),
		new Scene("Verlauf Lila", NONE, 0xFFFFFF, (p, w, h, u) -> {
			p.sky(0x1A0A3A, 0x3A1A6A, 0x6A2A8A);
			p.glow(w * 0.3f, h * 0.3f, 600 * u, 0xFF6AD5, 0.2f);
			p.glow(w * 0.75f, h * 0.7f, 600 * u, 0x3AD0FF, 0.15f);
			p.vignette(0.4f);
		}),
	};

	/** Alle 100 Szenen: die ersten 48, dann 50 neue, am Ende die zwei schlichten. */
	static final Scene[] ALL = merge();

}
