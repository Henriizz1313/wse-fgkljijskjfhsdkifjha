package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ladebildschirm: Bild, Animation und Leiste beim Starten, Verbinden und Betreten einer Welt. Beim Starten kennt Minecraft noch keine
 * Texturen und keine Schrift, deshalb kommen alle Bilder hier direkt aus den Spieldateien.
 */
public final class Loading {
	/** Bewegtes Motiv aus Minecraft-Texturen ("i/" = Item, "b/" = Block); move siehe {@link #place}. */
	private record Motif(String name, int top, int bottom, int glow, int move, float size, String... tex) {}

	public static final String MOTIF = "motif:";
	private static final int RAIN = 0, RISE = 1, DRIFT = 2, VORTEX = 3, GRID = 4, BURST = 5, FLOAT = 6;
	private static final Motif[] MOTIFS = {
		new Motif("Crystal-Sturm", 0xFF3A0F4E, 0xFF0C0618, 0xFFFF6BE0, VORTEX, 1.1f, "i/end_crystal", "i/end_crystal", "b/obsidian"),
		new Motif("Totem-Regen", 0xFF4A3A0A, 0xFF120C02, 0xFFFFD35C, RAIN, 1.1f, "i/totem_of_undying"),
		new Motif("Goldene Äpfel", 0xFF7A4A08, 0xFF1E0E02, 0xFFFFC83D, FLOAT, 1.1f, "i/golden_apple", "i/golden_apple", "i/gold_ingot"),
		new Motif("Netherite-Schwerter", 0xFF2A2230, 0xFF08060C, 0xFF9B5CFF, DRIFT, 1.3f, "i/netherite_sword"),
		new Motif("Diamant-Schwerter", 0xFF0E4A5A, 0xFF04121A, 0xFF4FF0E6, DRIFT, 1.3f, "i/diamond_sword"),
		new Motif("Mace-Hagel", 0xFF2C3440, 0xFF090B10, 0xFFBFE3FF, RAIN, 1.3f, "i/mace", "i/mace", "i/wind_charge"),
		new Motif("Enderperlen", 0xFF0A3A3A, 0xFF020C10, 0xFF2EE6C8, FLOAT, 1f, "i/ender_pearl", "i/ender_pearl", "i/ender_eye"),
		new Motif("Volle Rüstung", 0xFF33283C, 0xFF0A0810, 0xFFB08CFF, GRID, 1.2f, "i/netherite_helmet", "i/netherite_chestplate", "i/netherite_sword", "i/netherite_axe"),
		new Motif("Crystal-PvP", 0xFF240A34, 0xFF06020C, 0xFFE86BFF, BURST, 1.1f, "i/end_crystal", "b/obsidian", "i/totem_of_undying", "i/ender_pearl"),
		new Motif("Anker-Glut", 0xFF4A1408, 0xFF0C0306, 0xFFFF8A3D, RISE, 1f, "b/respawn_anchor_side0", "b/glowstone", "b/crying_obsidian"),
		new Motif("TNT-Explosion", 0xFF6A1408, 0xFF160404, 0xFFFFB03D, BURST, 1f, "b/tnt_side", "i/fire_charge", "i/blaze_powder"),
		new Motif("Diamanten-Regen", 0xFF0A4A6A, 0xFF03101E, 0xFF6FE8FF, RAIN, 1f, "i/diamond"),
		new Motif("Smaragd-Wirbel", 0xFF064A2A, 0xFF02120A, 0xFF3DFF8A, VORTEX, 1f, "i/emerald"),
		new Motif("Goldrausch", 0xFF6A4204, 0xFF160C02, 0xFFFFDF6A, RAIN, 1f, "i/gold_ingot", "b/gold_block"),
		new Motif("Erz-Wand", 0xFF22242C, 0xFF08090C, 0xFF7FB8FF, GRID, 1.35f, "b/diamond_ore", "b/emerald_ore", "b/gold_ore", "b/redstone_ore", "b/lapis_ore"),
		new Motif("Tiefe Mine", 0xFF14161C, 0xFF040506, 0xFF4FF0E6, GRID, 1.35f, "b/deepslate", "b/deepslate", "b/deepslate_diamond_ore", "b/deepslate"),
		new Motif("Netherite-Tresor", 0xFF1C1416, 0xFF060405, 0xFFFF7A4D, GRID, 1.35f, "b/netherite_block", "b/ancient_debris_side", "b/netherite_block"),
		new Motif("Feuerwerk", 0xFF101838, 0xFF04050F, 0xFFFF5CC0, RISE, 1.1f, "i/firework_rocket", "i/firework_rocket", "i/nether_star"),
		new Motif("Elytra-Flug", 0xFF5A8CE0, 0xFF1C2C6A, 0xFFFFFFFF, DRIFT, 1.2f, "i/elytra", "i/firework_rocket", "i/feather"),
		new Motif("XP-Flaschen", 0xFF1E5A14, 0xFF061404, 0xFFB6FF4D, RISE, 1f, "i/experience_bottle"),
		new Motif("Netherstern", 0xFF2A3A5A, 0xFF070A14, 0xFFFFFFFF, BURST, 1.1f, "i/nether_star"),
		new Motif("Blaze-Feuer", 0xFF8A3A04, 0xFF1C0802, 0xFFFFC23D, RISE, 1.1f, "i/blaze_rod", "i/blaze_powder", "i/fire_charge"),
		new Motif("Wind-Kugeln", 0xFF6A8CB8, 0xFF1E2A44, 0xFFE6F4FF, VORTEX, 1.1f, "i/wind_charge", "i/breeze_rod"),
		new Motif("Dreizack-Tiefe", 0xFF0A4A5E, 0xFF020E18, 0xFF3DD8E0, FLOAT, 1.3f, "i/trident", "i/heart_of_the_sea", "i/prismarine_crystals"),
		new Motif("Pfeilhagel", 0xFF4A4438, 0xFF100E0A, 0xFFFFE6A8, RAIN, 1.2f, "i/arrow", "i/arrow", "i/spectral_arrow"),
		new Motif("Kirschblüten-Hain", 0xFFE88AB4, 0xFF5A2A54, 0xFFFFE3F0, RAIN, 1f, "i/pink_petals", "b/cherry_leaves", "i/pink_petals"),
		new Motif("Blumenwiese", 0xFF6AB8E8, 0xFF2E7A34, 0xFFFFF6C4, FLOAT, 1.1f, "b/poppy", "b/dandelion", "b/cornflower", "b/pink_tulip", "b/oxeye_daisy"),
		new Motif("Amethyst-Höhle", 0xFF3E1E6A, 0xFF0E0620, 0xFFC79BFF, FLOAT, 1.1f, "i/amethyst_shard", "b/amethyst_block"),
		new Motif("Schneeballschlacht", 0xFF7FB4E0, 0xFF2A4470, 0xFFFFFFFF, DRIFT, 0.9f, "i/snowball", "b/blue_ice"),
		new Motif("Eiswürfel", 0xFF3D7FC4, 0xFF0C1E44, 0xFFBFE9FF, FLOAT, 1.3f, "b/ice", "b/blue_ice", "b/packed_ice"),
		new Motif("Süßes Buffet", 0xFFE8A05C, 0xFF5A2438, 0xFFFFE3B8, FLOAT, 1.1f, "i/cake", "i/cookie", "i/pumpkin_pie", "i/sweet_berries", "i/apple"),
		new Motif("Kürbis-Nacht", 0xFF5A2A08, 0xFF0C0410, 0xFFFF8A1A, FLOAT, 1.3f, "b/jack_o_lantern", "b/carved_pumpkin", "b/cobweb"),
		new Motif("Schleim-Party", 0xFF3A8A3A, 0xFF0A240E, 0xFF9BFF7A, BURST, 1.1f, "i/slime_ball", "i/magma_cream"),
		new Motif("Bunte Wolle", 0xFF5A3A8A, 0xFF160E2C, 0xFFFFFFFF, GRID, 1.35f, "b/pink_wool", "b/magenta_wool", "b/purple_wool", "b/light_blue_wool", "b/lime_wool", "b/yellow_wool", "b/orange_wool"),
		new Motif("Schallplatten", 0xFF3A1E4A, 0xFF0C0612, 0xFFFF7AC8, VORTEX, 1.2f, "i/music_disc_cat", "i/music_disc_pigstep"),
		new Motif("End-Reise", 0xFF2A2440, 0xFF06040E, 0xFFE0D68A, VORTEX, 1f, "b/end_stone", "b/purpur_block", "i/chorus_fruit", "i/ender_eye"),
		new Motif("Nether-Reise", 0xFF5A0E12, 0xFF120204, 0xFFFF6A3D, RISE, 1f, "b/netherrack", "b/crimson_stem", "b/shroomlight", "b/warped_stem"),
		new Motif("Block-Regen", 0xFF6AA8E8, 0xFF1E4A7A, 0xFFFFFFFF, RAIN, 1.1f, "b/grass_block_side", "b/dirt", "b/stone", "b/oak_log", "b/oak_planks"),
		new Motif("Warden-Echo", 0xFF06303A, 0xFF01080C, 0xFF29DFEB, BURST, 1.1f, "i/echo_shard", "i/echo_shard", "i/heart_of_the_sea"),
		new Motif("Werkzeug-Kiste", 0xFF2A4A5A, 0xFF0A141A, 0xFF9BE4FF, GRID, 1.2f, "i/diamond_pickaxe", "i/netherite_axe", "i/bow", "i/netherite_pickaxe", "i/name_tag"),
	};
	public static final String[] ANIMS = {"Logo", "Kreis", "Crystal", "Schwerter", "Blockbau", "Totem", "Enderperle", "Galaxie", "Herzen", "Wellen", "Mace", "Keine"};
	public static final String[] BARS = {"Glatt", "Pixel", "Herzen", "Erfahrung", "Unten am Rand"};
	private static final String[] TIPS = {
		"Mit der rechten Umschalt-Taste öffnest du das Mod-Menü.", "Rechtsklick auf ein Modul öffnet seine Einstellungen.", "Mit R wirbelst du deine Waffe herum.",
		"Bild auf und Bild ab ändern die Stärke vom Farbfilter.", "Du kannst mehrere Accessoires gleichzeitig tragen.",
		"Zieh ein eigenes Bild ins Fenster, dann wird es dein Ladebildschirm.", "In den Cosmetics findest du auch Capes und Haustiere.", "Im Sound Mixer gibt es neue Sounds für Treffer und Kills.",
		"Crosshair Studio färbt dein Crosshair rot, wenn ein Gegner in Reichweite ist.", "Beim Rennen lässt du mit Sprint-Nachbild farbige Schatten zurück.", "Wertvolle Items schützt du mit Drop Protection.",
	};

	private static final Map<String, Identifier> TEX = new HashMap<>();
	/** Nach einem Fehler: bis dahin zeichnet Minecraft selbst, danach neuer Versuch. */
	private static long broken = -1;
	/** Mods wie „Remove Reloading Screen“ blenden Minecrafts Ladebildschirm aus; dann zeichnen wir ihn selbst ans Ende des Bildes. */
	public static boolean hidden;
	public static float hiddenProgress, hiddenDone;
	private static long shown;
	private static String random;
	private static int tip;

	private Loading() {
	}

	// ================================================================ Bilder

	/** Alle Bilder: erst die Motive, dann die Hintergründe der Mod und die eigenen. */
	public static List<String> all() {
		List<String> out = motifs();
		out.addAll(Backgrounds.all());
		return out;
	}

	public static List<String> motifs() {
		List<String> out = new ArrayList<>();
		for (Motif m : MOTIFS) out.add(MOTIF + m.name);
		return out;
	}

	private static Motif motif(String key) {
		for (Motif m : MOTIFS) if (key.equals(MOTIF + m.name)) return m;
		return MOTIFS[0];
	}

	public static String known(String key) {
		if (key == null || key.isEmpty()) return MOTIF + MOTIFS[0].name;
		return key.startsWith(MOTIF) ? MOTIF + motif(key).name : Backgrounds.known(key);
	}

	public static String label(String key) {
		return key.startsWith(MOTIF) ? motif(key).name : Backgrounds.label(key);
	}

	/** Bild zeichnen; kleine Bilder bewegen sich erst, wenn die Maus darauf steht. */
	public static void image(DrawContext c, String key, int x, int y, int w, int h, double t) {
		if (!key.startsWith(MOTIF)) {
			Backgrounds.drawBg(c, key, x, y, w, h, t);
			return;
		}
		c.enableScissor(x, y, x + w, y + h);
		paint(c, motif(key), x, y, w, h, t, w < 220 ? 20 : 54);
		c.disableScissor();
	}

	/** Textur direkt aus den Spieldateien, unabhängig davon, ob Minecraft schon geladen hat. */
	private static Identifier tex(String name) {
		Identifier id = TEX.get(name);
		if (id != null) return id;
		boolean fx = name.startsWith("fx/");
		String path = fx ? "/assets/henrysmod/textures/" + name + ".png" : name.startsWith("g/") ? "/assets/minecraft/textures/gui/sprites/" + name.substring(2) + ".png"
			: "/assets/minecraft/textures/" + (name.startsWith("i/") ? "item/" : "block/") + name.substring(2) + ".png";
		NativeImage img;
		try (var in = (fx ? Loading.class : MinecraftClient.class).getResourceAsStream(path)) {
			img = NativeImage.read(in);
		} catch (Exception e) {
			img = new NativeImage(1, 1, true);
		}
		final NativeImage im = img;
		id = Identifier.of("henrysmod", "loading/" + TEX.size());
		MinecraftClient.getInstance().getTextureManager().registerTexture(id, fx ? new SmoothTexture("henrysmod loading", im) : new NativeImageBackedTexture(() -> "henrysmod loading", im));
		TEX.put(name, id);
		return id;
	}

	private static float r(int i, int k) {
		int n = i * 374761393 + k * 668265263;
		n = (n ^ n >>> 13) * 1274126177;
		return ((n ^ n >>> 16) & 0xFFFF) / 65535f;
	}

	private static float fr(double v) {
		return (float) (v - Math.floor(v));
	}

	private static int al(int col, float a) {
		return Math.round(255 * Math.max(0, Math.min(1, a))) << 24 | col & 0xFFFFFF;
	}

	private static void spot(DrawContext c, String tex, float cx, float cy, float rx, float ry, int col) {
		new Quads(c, tex(tex)).rect(cx - rx, cy - ry, rx * 2, ry * 2, 0, 0, 1, 1, col, col).draw();
	}

	/** Gedrehtes Quadrat mit ganzer Textur; sx = seitlich gestaucht (Drehung um die Hochachse). */
	private static void quad(Quads q, float cx, float cy, float s, float rot, float sx, int col) {
		float co = (float) Math.cos(rot) * s, si = (float) Math.sin(rot) * s, ax = co * sx, ay = si * sx;
		q.free(cx - ax + si, cy - ay - co, 0, 0, col, cx - ax - si, cy - ay + co, 0, 1, col, cx + ax - si, cy + ay + co, 1, 1, col, cx + ax + si, cy + ay - co, 1, 0, col);
	}

	private static void paint(DrawContext c, Motif m, int x, int y, int w, int h, double t, int n) {
		c.fillGradient(x, y, x + w, y + h, m.top, m.bottom);
		float cx = x + w / 2f, cy = y + h / 2f, diag = (float) Math.hypot(w, h) / 2;
		spot(c, "fx/glow", cx + w * 0.06f * (float) Math.sin(t * 0.3), cy - h * 0.06f, w * 0.62f, h * 0.85f, al(m.glow, 0.34f + 0.05f * (float) Math.sin(t * 0.9)));
		spot(c, "fx/glow", x + w * (0.2f + 0.08f * (float) Math.sin(t * 0.23)), y + h * 0.9f, w * 0.4f, h * 0.5f, al(m.glow, 0.16f));
		int k = m.tex.length;
		if (m.move == GRID) {
			float s = h * 0.105f * m.size, off = (float) (t * h * 0.045 % (s * 2 * k));
			Quads[] q = new Quads[k];
			for (int i = 0; i < k; i++) q[i] = new Quads(c, tex(m.tex[i]));
			int cols = (int) (w / (s * 2)) + k + 2, rows = (int) (h / (s * 2)) + 2;
			boolean block = m.tex[0].startsWith("b/");
			for (int row = -1; row < rows; row++) for (int col = -k; col < cols; col++) {
				float px = x + col * s * 2 + (row % 2 == 0 ? off : -off + s * 2 * k), py = y + row * s * 2 + s;
				if (px < x - s || px > x + w + s) continue;
				int id = Math.floorMod(col + row * 3, k);
				float far = (float) Math.hypot((px - cx) / w, (py - cy) / h) * 1.5f, wave = 0.5f + 0.5f * (float) Math.sin(t * 1.3 + col * 0.7 + row);
				int g = Math.round(255 * Math.max(0.12f, 0.9f - 0.75f * far + 0.12f * wave));
				quad(q[id], px, py, s * (block ? 0.985f : 0.72f), 0, 1, al(g << 16 | g << 8 | g, block ? 0.92f : 0.85f));
			}
			for (Quads v : q) v.draw();
		} else for (int depth = 0; depth < 3; depth++) {
			Quads[] q = new Quads[k];
			for (int i = 0; i < k; i++) q[i] = new Quads(c, tex(m.tex[i]));
			for (int i = depth; i < n; i += 3) {
				float[] p = place(m.move, i, t * (0.55 + 0.3 * depth), depth);
				float s = h * (0.030f + 0.024f * depth) * m.size * (0.8f + 0.45f * r(i, 9)) * p[3];
				float px = m.move == VORTEX || m.move == BURST ? cx + p[0] * diag * 1.15f : x + p[0] * w, py = m.move == VORTEX || m.move == BURST ? cy + p[1] * diag * 1.15f : y - s * 1.5f + p[1] * (h + s * 3);
				int g = 110 + 72 * depth;
				quad(q[i / 3 % k], px, py, s, p[2], 1, al(g << 16 | g << 8 | g, p[4]));
			}
			for (Quads v : q) v.draw();
		}
		// kleine Funken
		Quads dots = new Quads(c, tex("fx/glow"));
		for (int i = 0; i < n; i++) {
			float px = x + w * fr(r(i, 11) + t * 0.008 * (1 + r(i, 12))), py = y + h * fr(r(i, 13) - t * 0.02 * (0.4 + r(i, 14))), s = h * (0.006f + 0.010f * r(i, 15));
			int col = al(Ui.lerp(m.glow, 0xFFFFFFFF, 0.6f), 0.25f + 0.6f * (float) Math.pow(0.5 + 0.5 * Math.sin(t * (1 + 2 * r(i, 16)) + i), 2));
			dots.rect(px - s, py - s, s * 2, s * 2, 0, 0, 1, 1, col, col);
		}
		dots.draw();
		c.fillGradient(x, y + h * 2 / 3, x + w, y + h, 0x00000000, 0x70000000);
	}

	/** Platz eines Teils: x, y (0..1 oder um die Mitte -1..1), Drehung, Größe, Deckkraft. */
	private static float[] place(int move, int i, double t, int depth) {
		float a = r(i, 1), b = r(i, 2), e = r(i, 3), spin = (float) (e * 6.28 + t * (r(i, 4) - 0.5) * 1.6), full = 0.62f + 0.19f * depth;
		switch (move) {
			case RAIN: return new float[]{fr(a + 0.01 * t), fr(b + t * (0.10 + 0.05 * e)), spin, 1, full};
			case RISE: return new float[]{a + 0.02f * (float) Math.sin(t * 1.4 + i), 1 - fr(b + t * (0.10 + 0.06 * e)), (float) Math.sin(t + i) * 0.35f, 1, full};
			case DRIFT: return new float[]{fr(a + t * 0.09) * 1.2f - 0.1f, 1 - fr(b + t * 0.09), (float) Math.sin(t * 0.8 + i) * 0.12f, 1, full};
			case VORTEX: {
				float rad = 0.12f + 0.95f * (float) Math.sqrt(b);
				double ang = a * 6.2832 + t * 0.42 / (0.35 + rad);
				return new float[]{(float) Math.cos(ang) * rad, (float) Math.sin(ang) * rad * 0.62f, spin, 0.55f + 0.6f * rad, full};
			}
			case BURST: {
				float f = fr(b + t * 0.16);
				double ang = a * 6.2832;
				return new float[]{(float) Math.cos(ang) * f * f * 1.1f, (float) Math.sin(ang) * f * f * 0.85f, spin * 1.5f, 0.25f + 1.15f * f, full * Math.min(1, f * 5)};
			}
			default: return new float[]{a + 0.025f * (float) Math.sin(t * 0.7 + i * 1.7), b + 0.035f * (float) Math.sin(t * 0.9 + i * 2.3), (float) Math.sin(t * 0.6 + i) * 0.4f, 1, full};
		}
	}

	// ================================================================ Animation und Leiste

	private static final String[] H = {"XX..XX", "XX..XX", "XX..XX", "XXXXXX", "XXXXXX", "XX..XX", "XX..XX", "XX..XX"};

	private static void item(DrawContext c, String tex, float x, float y, float s, float rot, float sx, int col) {
		Quads q = new Quads(c, tex(tex));
		quad(q, x, y, s, rot, sx, col);
		q.draw();
	}

	/** Lade-Animation um cx, cy; u = halbe Höhe; p = Fortschritt 0..1. */
	public static void anim(DrawContext c, int style, float cx, float cy, float u, double t, float p) {
		int a = Config.get().accent() | 0xFF000000, b = second(), white = 0xFFFFFFFF;
		if (style == ANIMS.length - 1) return;
		spot(c, "fx/glow", cx, cy, u * 2.2f, u * 2.2f, al(a, 0.45f));
		switch (style) {
			case 1 -> {
				Quads q = new Quads(c, tex("fx/glow"));
				for (int i = 0; i < 12; i++) {
					double g = i / 12.0 * Math.PI * 2;
					float k = 1 - fr(t * 0.9 - i / 12.0), s = u * (0.12f + 0.20f * k * k), px = cx + (float) Math.cos(g) * u * 0.85f, py = cy + (float) Math.sin(g) * u * 0.85f;
					int col = al(Ui.lerp(b, white, k * k), 0.25f + 0.75f * k);
					q.rect(px - s, py - s, s * 2, s * 2, 0, 0, 1, 1, col, col).rect(px - s / 2, py - s / 2, s, s, 0, 0, 1, 1, col, col);
				}
				q.draw();
			}
			case 2 -> {
				for (int i = 0; i < 2; i++) {
					float g = (float) (t * (i == 0 ? 0.9 : -1.3)), s = u * (0.95f - 0.2f * i);
					frame(c, cx, cy, s, g, u * 0.07f, al(i == 0 ? a : b, 0.9f));
				}
				item(c, "i/end_crystal", cx, cy + u * 0.10f * (float) Math.sin(t * 3), u * 0.62f, 0, (float) Math.cos(t * 1.6), white);
			}
			case 3 -> {
				float f = fr(t * 0.8), sw = f < 0.35f ? (float) Math.pow(f / 0.35, 3) : 1 - (float) Math.pow((f - 0.35f) / 0.65f, 0.7), open = u * 0.75f * (1 - sw);
				item(c, "i/netherite_sword", cx - open - u * 0.05f, cy, u * 0.8f, -0.35f * (1 - sw), 1, white);
				item(c, "i/diamond_sword", cx + open + u * 0.05f, cy, u * 0.8f, 0.35f * (1 - sw), -1, white);
				float k = Math.max(0, 1 - Math.abs(f - 0.38f) * 7);
				if (k > 0) spot(c, "fx/flare", cx, cy - u * 0.25f, u * 1.1f * k, u * 1.1f * k, al(0xFFF6C4, k));
			}
			case 4 -> {
				String[] bl = {"b/grass_block_side", "b/diamond_ore", "b/oak_planks", "b/gold_ore", "b/amethyst_block", "b/redstone_ore", "b/obsidian", "b/emerald_ore", "b/tnt_side"};
				double run = t * 5 % 14;
				for (int i = 0; i < 9; i++) {
					float k = (float) Math.max(0, Math.min(1, run - i)), out = (float) Math.max(0, Math.min(1, run - 12.5));
					if (k <= 0) continue;
					float s = u * 0.31f, px = cx + (i % 3 - 1) * s * 2, py = cy + (1 - i / 3) * s * 2 - (1 - k) * (1 - k) * u * 1.2f;
					item(c, bl[i], px, py, s * (1 - out), 0, 1, al(0xFFFFFF, k));
				}
			}
			case 5 -> {
				float k = 0.5f + 0.5f * (float) Math.sin(t * 2.4);
				spot(c, "fx/glow", cx, cy, u * 1.5f, u * 1.5f, al(0xFFD35C, 0.35f + 0.3f * k));
				item(c, "i/totem_of_undying", cx, cy + u * 0.06f * (float) Math.sin(t * 2.4), u * 0.85f, 0, (float) Math.cos(t * 2), white);
				Quads q = new Quads(c, tex("fx/star"));
				for (int i = 0; i < 10; i++) {
					float f = fr(t * 0.6 + r(i, 1));
					double g = r(i, 2) * 6.283;
					quad(q, cx + (float) Math.cos(g) * u * (0.3f + 1.1f * f), cy + (float) Math.sin(g) * u * (0.3f + 1.1f * f), u * 0.14f * (1 - f), (float) g, 1, al(i % 2 == 0 ? 0x7CFF6A : 0xFFE36A, 1 - f));
				}
				q.draw();
			}
			case 6 -> {
				float f = fr(t * 0.75), up = 4 * f * (1 - f), px = cx + (f - 0.5f) * u * 2.4f * (((int) Math.floor(t * 0.75) & 1) == 0 ? 1 : -1), py = cy + u * 0.6f - up * u * 1.2f;
				for (int i = 5; i >= 1; i--) {
					float g = Math.max(0, f - i * 0.035f), o = 4 * g * (1 - g), qx = cx + (g - 0.5f) * u * 2.4f * (((int) Math.floor(t * 0.75) & 1) == 0 ? 1 : -1);
					spot(c, "fx/glow", qx, cy + u * 0.6f - o * u * 1.2f, u * 0.3f, u * 0.3f, al(0x2EE6C8, 0.5f - 0.08f * i));
				}
				item(c, "i/ender_pearl", px, py, u * 0.38f, (float) t * 5, 1, white);
				float k = Math.min(1, Math.min(f, 1 - f) * 9);
				spot(c, "fx/ring", f < 0.5f ? px : px, cy + u * 0.95f, u * 0.6f * (1 - k), u * 0.16f * (1 - k), al(0xD070FF, 1 - k));
			}
			case 7 -> {
				Quads q = new Quads(c, tex("fx/glow"));
				for (int i = 0; i < 90; i++) {
					float f = i / 90f, rad = u * (0.08f + 1.0f * f);
					double g = (i % 3) * 2.0944 + f * 3.6 - t * 1.3;
					float s = u * (0.05f + 0.09f * r(i, 1)), px = cx + (float) Math.cos(g) * rad * 1.25f, py = cy + (float) Math.sin(g) * rad * 0.62f;
					int col = al(Ui.lerp(Ui.lerp(white, a, Math.min(1, f * 2)), b, f), 0.95f - 0.4f * f);
					q.rect(px - s, py - s, s * 2, s * 2, 0, 0, 1, 1, col, col);
				}
				q.draw();
				spot(c, "fx/glow", cx, cy, u * 0.45f, u * 0.32f, white);
			}
			case 8 -> {
				double beat = t * 1.3 % 1;
				float k = (float) (Math.exp(-beat * 9) + 0.6 * Math.exp(-Math.pow((beat - 0.24) * 14, 2)));
				spot(c, "fx/glow", cx, cy, u * (1.1f + 0.4f * k), u * (1.1f + 0.4f * k), al(0xFF2B4E, 0.35f + 0.3f * k));
				item(c, "g/hud/heart/full", cx, cy, u * (0.62f + 0.12f * k), 0, 1, white);
				for (int i = 0; i < 6; i++) {
					double g = i / 6.0 * Math.PI * 2 + t * 0.8;
					item(c, "g/hud/heart/full", cx + (float) Math.cos(g) * u * 1.15f, cy + (float) Math.sin(g) * u * 0.95f, u * 0.17f, 0, 1, al(0xFFFFFF, 0.85f));
				}
			}
			case 9 -> {
				for (int i = 0; i < 9; i++) {
					float k = 0.18f + 0.82f * (float) Math.pow(0.5 + 0.5 * Math.sin(t * 4.2 - i * 0.6), 1.6), bw = u * 0.17f, px = cx + (i - 4) * u * 0.27f;
					spot(c, "fx/glow", px, cy, bw * 1.8f, u * k * 1.1f, al(Ui.lerp(a, b, i / 8f), 0.35f));
					box(c, px - bw / 2, cy - u * 0.85f * k, bw, u * 1.7f * k, Ui.lerp(a, white, 0.35f), Ui.lerp(b, a, 1 - i / 8f));
				}
			}
			case 10 -> {
				float f = fr(t * 0.7), fall = f < 0.45f ? (float) Math.pow(f / 0.45, 2.4) : 1, k = f < 0.45f ? 0 : (f - 0.45f) / 0.55f;
				if (k > 0) for (int i = 0; i < 2; i++) {
					float g = Math.max(0, k - 0.14f * i);
					spot(c, "fx/ring", cx, cy + u * 0.75f, u * 1.7f * g, u * 0.5f * g, al(i == 0 ? white : a, 1 - k));
				}
				item(c, "i/mace", cx, cy - u * 0.1f - (1 - fall) * u * 1.3f + (k > 0 && k < 0.2f ? u * 0.06f : 0), u * 0.72f, 2.36f + (1 - fall) * 2.2f, 1, al(0xFFFFFF, f < 0.08f ? f / 0.08f : k > 0.85f ? (1 - k) / 0.15f : 1));
				Quads q = new Quads(c, tex("b/dirt"));
				if (k > 0) for (int i = 0; i < 9; i++) {
					double g = -Math.PI * (0.12 + 0.76 * r(i, 1));
					float v = u * (1.0f + 1.1f * r(i, 2));
					quad(q, cx + (float) Math.cos(g) * v * k, cy + u * 0.7f + (float) Math.sin(g) * v * k + u * 1.8f * k * k, u * 0.09f, k * 7 + i, 1, al(0xFFFFFF, 1 - k));
				}
				q.draw();
			}
			default -> {
				float px = u * 1.24f / 8, x0 = cx - 3 * px, y0 = cy - 4 * px + u * 0.05f * (float) Math.sin(t * 2);
				orbit(c, cx, cy, u, t, a, b, false);
				for (int pass = 0; pass < 2; pass++) for (int j = 0; j < 8; j++) for (int i = 0; i < 6; i++) if (H[j].charAt(i) == 'X') {
					if (pass == 0) box(c, x0 + i * px + px * 0.45f, y0 + j * px + px * 0.45f, px, px, 0xFF000000 | Ui.lerp(b, 0xFF000000, 0.45f), 0xFF000000 | Ui.lerp(b, 0xFF000000, 0.45f));
					else {
						float sh = Math.max(0, 1 - Math.abs(fr(t * 0.35) * 3 - 0.6f - (i + j) / 13f) * 4);
						box(c, x0 + i * px, y0 + j * px, px + 0.02f, px + 0.02f, Ui.lerp(Ui.lerp(a, white, 0.45f - 0.03f * j), white, sh), Ui.lerp(Ui.lerp(a, b, j / 8f), white, sh));
					}
				}
				orbit(c, cx, cy, u, t, a, b, true);
			}
		}
	}

	private static int second() {
		return net.henrysmod.Themes.get(Config.get().theme).accent2() | 0xFF000000;
	}

	/** Punkte, die um das Logo kreisen: hintere Hälfte vor, vordere nach dem Logo gezeichnet. */
	private static void orbit(DrawContext c, float cx, float cy, float u, double t, int a, int b, boolean front) {
		Quads q = new Quads(c, tex("fx/glow"));
		for (int i = 0; i < 46; i++) {
			double g = i / 46.0 * Math.PI * 2;
			if (Math.sin(g) > 0 != front) continue;
			float k = 1 - fr(t * 0.45 - i / 46.0), s = u * (0.04f + 0.11f * k * k), px = cx + (float) Math.cos(g) * u * 1.35f, py = cy + (float) Math.sin(g) * u * 0.36f;
			int col = al(Ui.lerp(b, Ui.lerp(a, 0xFFFFFFFF, 0.5f), k), 0.25f + 0.75f * k);
			q.rect(px - s, py - s, s * 2, s * 2, 0, 0, 1, 1, col, col);
		}
		q.draw();
	}

	/** Volles Rechteck mit Verlauf auf halben Bildpunkten (Mitte der Lichttextur ist deckend). */
	private static void box(DrawContext c, float x, float y, float w, float h, int top, int bottom) {
		new Quads(c, white()).rect(x, y, w, h, 0, 0, 1, 1, top, bottom).draw();
	}

	private static Identifier white() {
		return TEX.computeIfAbsent("white", k -> {
			NativeImage im = new NativeImage(1, 1, false);
			im.setColorArgb(0, 0, 0xFFFFFFFF);
			Identifier id = Identifier.of("henrysmod", "loading/white");
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod white", im));
			return id;
		});
	}

	private static void frame(DrawContext c, float cx, float cy, float s, float rot, float th, int col) {
		Quads q = new Quads(c, white());
		for (int i = 0; i < 4; i++) {
			double g = rot + i * Math.PI / 2;
			float co = (float) Math.cos(g), si = (float) Math.sin(g), o = s, n = s - th;
			q.free(cx + co * o - si * o, cy + si * o + co * o, 0, 0, col, cx + co * o + si * o, cy + si * o - co * o, 1, 0, col,
				cx + co * n + si * n, cy + si * n - co * n, 1, 1, col, cx + co * n - si * n, cy + si * n + co * n, 0, 1, col);
		}
		q.draw();
	}

	/** Ladeleiste; p unter 0 = Fortschritt unbekannt, dann läuft ein Stück hin und her. */
	public static void bar(DrawContext c, int style, float x, float y, float w, float h, float p, double t) {
		int a = Config.get().accent() | 0xFF000000, b = second();
		float from = 0, to = Math.min(1, p);
		if (p < 0) {
			float m = 0.5f - 0.5f * (float) Math.cos(t * 2.2);
			from = 0.72f * m;
			to = from + 0.28f;
		}
		switch (style) {
			case 1, 3 -> {
				int n = style == 1 ? 20 : 18;
				float s = w / n;
				if (style == 3) box(c, x - 1, y - 1, w + 2, h + 2, 0xFF000000, 0xFF000000);
				for (int i = 0; i < n; i++) {
					float mid = (i + 0.5f) / n;
					boolean on = mid >= from && mid <= to;
					int top = style == 3 ? on ? 0xFFC8FF6A : 0xFF3A4430 : on ? Ui.lerp(a, 0xFFFFFFFF, 0.35f) : 0x60000000;
					int bot = style == 3 ? on ? 0xFF5CB81E : 0xFF1C2216 : on ? Ui.lerp(a, b, mid) : 0x60000000;
					box(c, x + i * s + (style == 1 ? s * 0.1f : 0.35f), y, s - (style == 1 ? s * 0.2f : 0.7f), h, top, bot);
				}
			}
			case 2 -> {
				float s = Math.min(w / 10, h * 2.4f);
				for (int i = 0; i < 10; i++) {
					float mid = (i + 0.5f) / 10, px = x + w / 2 + (i - 4.5f) * s;
					boolean on = mid >= from && mid <= to + 0.02f;
					item(c, "g/hud/heart/container", px, y + h / 2, s * 0.48f, 0, 1, 0xFFFFFFFF);
					if (on) item(c, "g/hud/heart/full", px, y + h / 2 - (float) Math.max(0, Math.sin(t * 5 - i * 0.6)) * s * 0.08f, s * 0.48f, 0, 1, 0xFFFFFFFF);
				}
			}
			default -> {
				pill(c, x, y, w, h, 0x90000000, 0x70101018);
				float px = x + w * from, pw = w * (to - from);
				if (pw > 1) {
					spot(c, "fx/glow", px + pw, y + h / 2, h * 3, h * 2.6f, al(a, 0.55f));
					pill(c, px, y, pw, h, Ui.lerp(a, 0xFFFFFFFF, 0.3f), Ui.lerp(a, b, 0.6f));
				}
			}
		}
	}

	private static void pill(DrawContext c, float x, float y, float w, float h, int top, int bottom) {
		float s = Math.min(1, h / 4);
		box(c, x + s, y, w - 2 * s, h, top, bottom);
		box(c, x, y + s, s, h - 2 * s, top, bottom);
		box(c, x + w - s, y + s, s, h - 2 * s, top, bottom);
	}

	// ================================================================ Ganzer Bildschirm

	public static boolean active() {
		return (broken < 0 || Util.getMeasuringTimeMs() - broken > 5000) && Config.on("loading");
	}

	/** Beim Starten und beim Neuladen der Texturen. */
	public static boolean splash() {
		return active() && Config.get().ldBoot;
	}

	public static void fail(Throwable e) {
		broken = Util.getMeasuringTimeMs();
		org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Ladebildschirm geht nicht, Minecraft zeigt den normalen", e);
	}

	/** Läuft gerade ein Ladebildschirm? Dann sagen die FPS nichts über den PC aus. */
	static boolean recent() {
		return Util.getMeasuringTimeMs() - shown < 1500;
	}

	private static String key() {
		Config cfg = Config.get();
		long now = Util.getMeasuringTimeMs();
		if (random == null || now - shown > 2500) {
			List<String> l = all();
			String old = random;
			do random = l.get((int) (Math.random() * l.size())); while (random.equals(old) && l.size() > 1);
			tip = (int) (Math.random() * TIPS.length);
		}
		shown = now;
		String k = cfg.ldRandom ? random : cfg.ldBg;
		// gelöschtes eigenes Bild
		if (k.startsWith(Backgrounds.CUSTOM) && !java.nio.file.Files.exists(Backgrounds.customDir().resolve(k.substring(Backgrounds.CUSTOM.length())))) return MOTIF + MOTIFS[0].name;
		return k;
	}

	/** Beim Start von Minecraft; done 0..1 = wird am Ende dunkel, 1..2 = das Menü dahinter erscheint. */
	public static void start(DrawContext c, int w, int h, float p, float done) {
		c.createNewRootLayer();
		if (done < 1) {
			c.fill(0, 0, w, h, 0xFF000000);
			full(c, w, h, null, done > 0 ? 1 : p, false);
			if (done <= 0) return;
			c.createNewRootLayer();
		}
		int a = Math.round(255 * Math.max(0, Math.min(1, done < 1 ? done : 2 - done)));
		if (a > 0) c.fill(0, 0, w, h, a << 24);
	}

	/** Ladebildschirm über das ganze Fenster; text = false, solange es noch keine Schrift gibt. */
	public static void full(DrawContext c, int w, int h, Text title, float p, boolean text) {
		String k = key();
		Backgrounds.quiet = !text;
		try {
			compose(c, k, 0, 0, w, h, title, p, text, 1);
		} finally {
			Backgrounds.quiet = false;
		}
	}

	/** Alles in ein Rechteck; fs = Schriftgröße (kleine Vorschau im Menü). */
	static void compose(DrawContext c, String key, int x, int y, int w, int h, Text title, float p, boolean text, float fs) {
		Config cfg = Config.get();
		double t = Util.getMeasuringTimeMs() % 36_000_000L / 1000.0;
		image(c, key, x, y, w, h, t);
		int dark = Math.round(255 * Math.max(0, Math.min(0.9f, cfg.ldDark)));
		if (dark > 0) c.fill(x, y, x + w, y + h, dark << 24);
		// weicher dunkler Schein, damit Schrift und Leiste vor jedem Bild gut zu lesen sind
		spot(c, "fx/glow", x + w / 2f, y + h * 0.60f, w * 0.44f, h * 0.24f, 0xD0000000);
		if (text && cfg.ldTips) spot(c, "fx/glow", x + w / 2f, y + h - (fs < 1 ? 17 : 46), w * 0.52f, 26 * fs, 0xC0000000);
		boolean none = cfg.ldAnim == ANIMS.length - 1;
		float cx = x + w / 2f, u = h * 0.115f;
		if (!none) anim(c, cfg.ldAnim, cx, y + h * 0.36f, u, t, p);
		float ty = y + h * (none ? 0.44f : 0.565f), by = ty + 16 * fs, bh = Math.max(3, 6 * fs), bw = Math.min(w * 0.46f, 320 * fs);
		if (text && title != null) label(c, title.getString(), cx, ty, 1.2f * fs, w * 0.9f, 0xFFFFFFFF);
		if (cfg.ldBar == BARS.length - 1) bar(c, 0, x, y + h - bh, w, bh, p, t);
		else bar(c, cfg.ldBar, cx - bw / 2, by, bw, bh, p, t);
		if (text && p >= 0) label(c, Math.round(Math.min(1, p) * 100) + " %", cx, cfg.ldBar == BARS.length - 1 ? by : by + bh + 5 * fs, fs, w, 0xFFE6E6F2);
		if (text && cfg.ldTips) label(c, net.henrysmod.Lang.t("Tipp") + ": " + net.henrysmod.Lang.t(TIPS[tip % TIPS.length]), cx, y + h - (fs < 1 ? 20 : 50), 0.9f * fs, w * 0.92f, 0xFFC4C4D8);
	}

	private static void label(DrawContext c, String s, float cx, float y, float k, float max, int col) {
		var tr = MinecraftClient.getInstance().textRenderer;
		int w = tr.getWidth(s);
		k = Math.min(k, max / Math.max(1, w));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, y);
		c.getMatrices().scale(k, k);
		c.drawTextWithShadow(tr, s, -w / 2, 0, col);
		c.getMatrices().popMatrix();
	}
}
