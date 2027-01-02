package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Skins;
import net.henrysmod.SubAlarm;
import net.henrysmod.SubAlarm.Alert;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Random;

/**
 * Alle Designs vom Sub-Alarm. Gezeichnet wird um den Punkt (0, 0) herum, etwa 300 breit und 150 hoch;
 * hw und hh sagen, wie viel Platz nach außen da ist (Bänder gehen über den ganzen Bildschirm).
 */
public final class SubAlarmHud {
	private enum Form {CARD, STAGE, BAND, PIXEL, TOAST, BOSS, TEXT, MEDAL, GIFT, TERMINAL, TICKET, CINEMA, SIGN, SCROLL, SPLIT, PILL, HOLO, SUNSET, PORTAL, LEVEL, LAMPS}

	private enum Fx {NONE, CONFETTI, ROCKETS, COINS, HEARTS, PETALS, EMBERS, FLAMES, SNOW, STARS, CODE, BUBBLES, TOTEM, FLASH, COMETS, LEAVES, ORBS, BATS, DISCO, GLITCH, GALAXY, ENDER}

	public record Style(String name, Form form, Fx fx, int a, int b, int dark, Item icon) {}

	private static Style s(String n, Form f, Fx x, int a, int b, int d, Item i) {
		return new Style(n, f, x, 0xFF000000 | a, 0xFF000000 | b, 0xFF000000 | d, i);
	}

	public static final List<Style> ALL = List.of(
		s("Goldregen", Form.CARD, Fx.COINS, 0xFFC83A, 0xFFF0A8, 0x2A1C06, Items.GOLD_INGOT),
		s("Feuerwerk", Form.TEXT, Fx.ROCKETS, 0xFF5CA8, 0xFFD24A, 0x1A1030, Items.FIREWORK_ROCKET),
		s("Bühne", Form.STAGE, Fx.CONFETTI, 0xB06CFF, 0xFF7AD0, 0x1C1030, Items.NETHER_STAR),
		s("Neon", Form.LAMPS, Fx.NONE, 0xFF2EC8, 0x2EE6FF, 0x0C0818, Items.MUSIC_DISC_PIGSTEP),
		s("8-Bit", Form.PIXEL, Fx.STARS, 0x5CE65A, 0xFFE14A, 0x10142C, Items.DIAMOND_SWORD),
		s("Totem", Form.MEDAL, Fx.TOTEM, 0xF6D84A, 0x6CE85A, 0x1E2A0C, Items.TOTEM_OF_UNDYING),
		s("Enderdrache", Form.BOSS, Fx.ENDER, 0xC24AFF, 0xF0A8FF, 0x180820, Items.DRAGON_HEAD),
		s("Herzen", Form.CARD, Fx.HEARTS, 0xFF5C92, 0xFFC0D6, 0x34101E, Items.PINK_TULIP),
		s("Kirschblüten", Form.SCROLL, Fx.PETALS, 0xFF9CC8, 0xFFE0EE, 0x5A2440, Items.CHERRY_SAPLING),
		s("Glitch", Form.TEXT, Fx.GLITCH, 0xFF2E5C, 0x2EF0FF, 0x0A0A12, Items.REPEATING_COMMAND_BLOCK),
		s("Hologramm", Form.HOLO, Fx.NONE, 0x3CD8FF, 0xB8F4FF, 0x06202C, Items.BEACON),
		s("Geschenk", Form.GIFT, Fx.CONFETTI, 0xFF4A5C, 0xFFD24A, 0x2C0A14, Items.DIAMOND),
		s("Blitz", Form.BAND, Fx.FLASH, 0x5AA8FF, 0xFFF6A0, 0x0A1230, Items.TRIDENT),
		s("Eiszeit", Form.CARD, Fx.SNOW, 0x8CDCFF, 0xFFFFFF, 0x0C2438, Items.BLUE_ICE),
		s("Inferno", Form.TEXT, Fx.FLAMES, 0xFF6A1A, 0xFFE05A, 0x2A0A04, Items.BLAZE_POWDER),
		s("Galaxie", Form.MEDAL, Fx.GALAXY, 0x8A6CFF, 0xFF9CF0, 0x0C0824, Items.NETHER_STAR),
		s("Disco", Form.BAND, Fx.DISCO, 0xFF4AC8, 0x4AF0FF, 0x160A26, Items.JUKEBOX),
		s("Regenbogen", Form.LAMPS, Fx.STARS, 0xFF5A5A, 0x5AC8FF, 0x14141E, Items.GLOW_INK_SAC),
		s("Erfolg", Form.TOAST, Fx.NONE, 0xFF8CFF, 0xFFFF55, 0x212121, Items.DIAMOND),
		s("Hacker", Form.TERMINAL, Fx.CODE, 0x3CFF6E, 0xC8FFD6, 0x04140A, Items.COMMAND_BLOCK),
		s("Kinofilm", Form.CINEMA, Fx.EMBERS, 0xF0C878, 0xFFFFFF, 0x08080A, Items.SPYGLASS),
		s("Holzschild", Form.SIGN, Fx.LEAVES, 0xC08A4A, 0xFFE8B8, 0x4A2C12, Items.OAK_SAPLING),
		s("Goldenes Ticket", Form.TICKET, Fx.STARS, 0xFFC83A, 0xFFF4C0, 0x4A3004, Items.GOLD_NUGGET),
		s("Duell", Form.SPLIT, Fx.EMBERS, 0xFF3A4A, 0x3A78FF, 0x10101A, Items.NETHERITE_SWORD),
		s("Diamant", Form.MEDAL, Fx.STARS, 0x4AF0E0, 0xE0FFFC, 0x06282C, Items.DIAMOND),
		s("Unterwasser", Form.CARD, Fx.BUBBLES, 0x2EC0E6, 0xB0FFF0, 0x062A44, Items.PUFFERFISH),
		s("Halloween", Form.SIGN, Fx.BATS, 0xFF8A1A, 0xFFD08A, 0x1E1026, Items.JACK_O_LANTERN),
		s("Weihnachten", Form.GIFT, Fx.SNOW, 0x2EA84A, 0xFF4A4A, 0x0A2412, Items.EMERALD),
		s("Königlich", Form.SCROLL, Fx.COINS, 0xB0203A, 0xFFD870, 0x4A0A18, Items.GOLDEN_HELMET),
		s("Schlicht", Form.PILL, Fx.NONE, 0xB98CFF, 0xFFFFFF, 0x16121F, Items.AMETHYST_SHARD),
		s("Synthwave", Form.SUNSET, Fx.NONE, 0xFF4AA8, 0xFFC84A, 0x1C0838, Items.MUSIC_DISC_OTHERSIDE),
		s("Netherportal", Form.PORTAL, Fx.ENDER, 0x9A3CFF, 0xE0A8FF, 0x16061E, Items.OBSIDIAN),
		s("Level Up", Form.LEVEL, Fx.ORBS, 0x7CFC3A, 0xF0FF6A, 0x12240A, Items.EXPERIENCE_BOTTLE),
		s("Show-Tafel", Form.LAMPS, Fx.CONFETTI, 0xFF3A4A, 0xFFE08A, 0x3A0A12, Items.GLOWSTONE),
		s("Kometen", Form.TEXT, Fx.COMETS, 0x5CC8FF, 0xFFFFFF, 0x060C20, Items.ENDER_EYE),
		s("Lava", Form.BAND, Fx.FLAMES, 0xFF7A1A, 0xFFE070, 0x2C0A04, Items.LAVA_BUCKET),
		s("Liebesbrief", Form.TICKET, Fx.HEARTS, 0xFF9CB8, 0xFFF4F6, 0x6A1834, Items.ROSE_BUSH),
		s("Amethyst", Form.HOLO, Fx.STARS, 0xB46CFF, 0xF0DCFF, 0x1A0A30, Items.AMETHYST_CLUSTER),
		s("Champion", Form.STAGE, Fx.ROCKETS, 0xFFC83A, 0xFF7A3A, 0x241604, Items.GOLDEN_SWORD),
		s("Wither", Form.BOSS, Fx.EMBERS, 0x8A98B0, 0xFFFFFF, 0x0C0C10, Items.WITHER_SKELETON_SKULL));

	private static final Random RND = new Random();
	// gelten nur für das Bild, das gerade gezeichnet wird
	private static DrawContext c;
	private static TextRenderer tr;
	private static float t, al, hw, hh;
	private static int a, b, dark;
	private static Style st;
	private static Alert al0;

	private SubAlarmHud() {
	}

	public static Style of(String name) {
		for (Style s : ALL) if (s.name.equals(name)) return s;
		return ALL.get(0);
	}

	/** Name vom Design; bei Zufall irgendeins, aber nicht zweimal dasselbe. */
	public static String pick(String want, String last) {
		if (!want.equals(SubAlarm.RANDOM)) return want;
		String n;
		do n = ALL.get(RND.nextInt(ALL.size())).name;
		while (n.equals(last));
		return n;
	}

	public static void render(DrawContext ctx) {
		Alert x = SubAlarm.now();
		if (x == null) return;
		Config cfg = Config.get();
		float w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight(), k = Math.min(cfg.saSize, Math.min(w / 300f, h / 165f));
		float cy = cfg.saPos == 0 ? Math.min(h / 2, 82 * k + 4) : cfg.saPos == 1 ? h / 2 : Math.max(h / 2, h - 82 * k - 44);
		draw(ctx, of(SubAlarm.style()), x, w / 2, cy, k, w / 2 / k, Math.min(150, h / 2 / k), SubAlarm.age(), SubAlarm.time());
	}

	/** Ein Design zeichnen: Mitte, Größe, Platz nach außen, Sekunden seit dem Start und Dauer. */
	static void draw(DrawContext ctx, Style style, Alert alert, float cx, float cy, float scale, float w, float h, float age, float time) {
		if (age < 0 || age > time) return;
		Config cfg = Config.get();
		c = ctx;
		tr = MinecraftClient.getInstance().textRenderer;
		st = style;
		al0 = alert;
		t = age;
		hw = w;
		hh = h;
		a = st.a;
		b = st.b;
		dark = st.dark;
		if (cfg.saOwn) {
			a = 0xFF000000 | cfg.saColor;
			b = Ui.lerp(a, 0xFFFFFFFF, 0.55f);
			dark = Ui.lerp(a, 0xFF000000, 0.84f);
		}
		float in = Math.min(1, t / 0.5f), out = Math.min(1, (time - t) / 0.35f);
		al = Math.min(1, t / 0.25f) * out;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy);
		c.getMatrices().scale(scale, scale);
		if (cfg.saFx) fx();
		float pop = back(in) * (0.6f + 0.4f * out), soft = 1 - (1 - in) * (1 - in) * (1 - in);
		switch (st.form) {
			case BAND, CINEMA, SPLIT, SCROLL, TERMINAL -> {
			}
			case TOAST, PILL, BOSS -> c.getMatrices().translate(0, -60 * (1 - soft) - 60 * (1 - out));
			case SIGN -> c.getMatrices().translate(0, -110 * (1 - back(in)) - 110 * (1 - out));
			case HOLO, LAMPS -> c.getMatrices().scale(1, Math.max(0.02f, soft * out));
			default -> c.getMatrices().scale(pop, pop);
		}
		switch (st.form) {
			case CARD -> card();
			case STAGE -> stage();
			case BAND -> band(soft * out);
			case PIXEL -> pixel();
			case TOAST -> toast();
			case BOSS -> boss();
			case TEXT -> big();
			case MEDAL -> medal();
			case GIFT -> gift();
			case TERMINAL -> terminal();
			case TICKET -> ticket();
			case CINEMA -> cinema(soft * out);
			case SIGN -> sign();
			case SCROLL -> scroll(soft * out);
			case SPLIT -> split(soft * out);
			case PILL -> pill();
			case HOLO -> holo();
			case SUNSET -> sunset();
			case PORTAL -> portal();
			case LEVEL -> level();
			case LAMPS -> lamps();
		}
		c.getMatrices().popMatrix();
	}

	// ------------------------------------------------------------ Texte
	static String title(Alert x) {
		String own = Config.get().saTitle.strip();
		if (x.kind() == SubAlarm.GIFTS) return Lang.t("SUB-GESCHENKE!");
		if (x.kind() == SubAlarm.GIFT) return Lang.t("SUB GESCHENKT!");
		return own.isEmpty() ? Lang.t(x.kind() == SubAlarm.AGAIN ? "WIEDER DABEI!" : "NEUER SUB!") : own;
	}

	static String detail(Alert x) {
		String s = switch (x.kind()) {
			case SubAlarm.AGAIN -> Lang.t("schon %s Monate dabei").formatted(x.count());
			case SubAlarm.GIFT -> Lang.t("geschenkt von %s").formatted(x.from());
			case SubAlarm.GIFTS -> x.count() == 1 ? Lang.t("verschenkt einen Sub") : Lang.t("verschenkt %s Subs").formatted(x.count());
			default -> Lang.t("Danke für deinen Support");
		};
		return s + (x.tier() > 1 ? " · " + Lang.t("Stufe") + " " + x.tier() : x.prime() ? " · Prime" : "");
	}

	// ------------------------------------------------------------ Bausteine
	private static float back(float x) {
		float y = x - 1;
		return 1 + 2.7f * y * y * y + 1.7f * y * y;
	}

	private static int f(int col, float k) {
		return Ui.alpha(col, Math.round((col >>> 24) * k * al));
	}

	private static int f(int col) {
		return f(col, 1);
	}

	private static void text(String s, float x, float y, float sc, float max, int col, int align, boolean shadow) {
		if (al < 0.05f || s.isEmpty()) return;
		int w = tr.getWidth(s);
		sc = Math.min(sc, max / w);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x - (align == 0 ? w * sc / 2 : 0), y - 4 * sc);
		c.getMatrices().scale(sc, sc);
		c.drawText(tr, s, 0, 0, f(col), shadow);
		c.getMatrices().popMatrix();
	}

	/** Zentriert, y ist die Mitte der Zeile. */
	private static void mid(String s, float x, float y, float sc, float max, int col) {
		text(s, x, y, sc, max, col, 0, true);
	}

	private static void left(String s, float x, float y, float sc, float max, int col) {
		text(s, x, y, sc, max, col, 1, true);
	}

	private static void box(float x, float y, float w, float h, float r, int top, int bottom) {
		Quads q = new Quads(c, Ui.CIRCLE);
		Ui.round(q, x, y, w, h, Math.min(r, Math.min(w, h) / 2), f(top), f(bottom));
		q.draw();
	}

	private static void fill(float x, float y, float w, float h, int top, int bottom) {
		new Quads(c, Ui.CIRCLE).rect(x, y, w, h, .5f, .5f, .5f, .5f, f(top), f(bottom)).draw();
	}

	private static void side(float x, float y, float w, float h, int l, int r) {
		new Quads(c, Ui.CIRCLE).rect(x, y, w, h, .5f, .5f, .5f, .5f, f(l), f(r), f(r), f(l)).draw();
	}

	private static void tex(Identifier id, float cx, float cy, float w, float h, float ang, int col) {
		Quads q = new Quads(c, id);
		turn(q, cx, cy, w, h, ang, 0, 1, f(col));
		q.draw();
	}

	private static void glow(float cx, float cy, float w, float h, int col) {
		tex(Ui.GLOW, cx, cy, w, h, 0, col);
	}

	/** Gedrehtes Viereck; u0 und u1 = Ausschnitt der Textur (0.5/0.5 = volle Farbe). */
	private static void turn(Quads q, float cx, float cy, float w, float h, float ang, float u0, float u1, int col) {
		float s = (float) Math.sin(ang), k = (float) Math.cos(ang), x = w / 2, y = h / 2;
		q.free(cx - x * k + y * s, cy - x * s - y * k, u0, u0, col, cx - x * k - y * s, cy - x * s + y * k, u0, u1, col,
			cx + x * k - y * s, cy + x * s + y * k, u1, u1, col, cx + x * k + y * s, cy + x * s - y * k, u1, u0, col);
	}

	/** Schräges Viereck in einer Farbe, Ecken reihum. */
	private static void poly(float ax, float ay, int ac, float bx, float by, int bc, float cx, float cy, int cc, float dx, float dy, int dc) {
		new Quads(c, Ui.CIRCLE).free(ax, ay, .5f, .5f, f(ac), bx, by, .5f, .5f, f(bc), cx, cy, .5f, .5f, f(cc), dx, dy, .5f, .5f, f(dc)).draw();
	}

	/** Kopf vom Spieler, oder der Anfangsbuchstabe, wenn man seinen Minecraft-Namen nicht kennt. */
	private static void head(float cx, float cy, int size) {
		if (al0.mc().isEmpty()) {
			box(cx - size / 2f, cy - size / 2f, size, size, size / 6f, Ui.lerp(a, 0xFFFFFFFF, 0.15f), Ui.lerp(a, 0xFF000000, 0.45f));
			mid(al0.name().substring(0, 1).toUpperCase(java.util.Locale.ROOT), cx + 0.5f, cy + 0.5f, size / 13f, size, 0xFFFFFFFF);
			return;
		}
		if (al < 0.3f) return;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx - size / 2f, cy - size / 2f);
		Skins.head(c, al0.mc(), 0, 0, size);
		c.getMatrices().popMatrix();
	}

	private static void item(float cx, float cy, float sc) {
		if (al < 0.3f) return;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy);
		c.getMatrices().scale(sc, sc);
		c.drawItem(new ItemStack(st.icon), -8, -8);
		c.getMatrices().popMatrix();
	}

	private static float sin(double x) {
		return (float) Math.sin(x);
	}

	private static float r(int i, int s) {
		int n = i * 374761393 + s * 668265263;
		n = (n ^ (n >>> 13)) * 1274126177;
		return ((n ^ (n >>> 16)) & 0xFFFF) / 65535f;
	}

	private static float frac(float x) {
		return x - (float) Math.floor(x);
	}

	private static int mix(float k) {
		return Ui.lerp(a, b, k);
	}

	private static int rainbow(float k) {
		return java.awt.Color.HSBtoRGB(k, 0.62f, 1f);
	}

	private static String T() {
		return title(al0);
	}

	private static String D() {
		return detail(al0);
	}

	// ------------------------------------------------------------ Formen
	private static void card() {
		glow(0, 0, 340, 150, Ui.alpha(a, 0x90));
		box(-137, -37, 274, 74, 15, b, Ui.lerp(a, 0xFF000000, 0.25f));
		box(-135, -35, 270, 70, 13, Ui.lerp(dark, a, 0.22f), dark);
		box(-131, -33, 262, 28, 11, 0x26FFFFFF, 0x04FFFFFF);
		box(-127, -26, 52, 52, 9, b, a);
		head(-101, 0, 46);
		left(T(), -64, -20, 1.3f, 160, b);
		left(al0.name(), -64, 0, 2.2f, 188, 0xFFFFFFFF);
		left(D(), -64, 20, 1f, 188, Ui.lerp(b, 0xFFFFFFFF, 0.35f));
		item(118, -20 + 2 * sin(t * 3), 1.3f);
		// Glanz, der alle paar Sekunden drüberzieht
		float k = frac(t / 2.6f) * 2.2f;
		if (k < 1) {
			float x = -125 + 226 * k;
			poly(x, -35, 0x00FFFFFF, x - 14, 35, 0x00FFFFFF, x + 2, 35, 0x50FFFFFF, x + 16, -35, 0x50FFFFFF);
		}
	}

	private static void stage() {
		tex(Ui.RAYS, 0, -20, 250, 250, t * 0.25f, Ui.alpha(a, 0x90));
		tex(Ui.RAYS, 0, -20, 210, 210, -t * 0.18f, Ui.alpha(b, 0x70));
		for (int i = -1; i <= 1; i += 2) tex(Ui.BEAM, i * 46, -22, 62, 116, i * (0.34f + 0.1f * sin(t * 1.3 + i)), Ui.alpha(b, 0x70));
		glow(0, 32, 190, 40, Ui.alpha(a, 0xC0));
		tex(Ui.CIRCLE, 0, 35, 112, 22, 0, Ui.lerp(a, 0xFF000000, 0.65f));
		tex(Ui.CIRCLE, 0, 31, 112, 22, 0, mix(0.3f));
		tex(Ui.CIRCLE, 0, 31, 102, 18, 0, Ui.lerp(a, 0xFF10101A, 0.6f));
		if (al0.mc().isEmpty()) head(0, -12, 60);
		else if (al > 0.3f) {
			// die Figur rechnet in echten Bildschirm-Koordinaten
			var m = c.getMatrices();
			float s = m.m00, x = m.m20, y = m.m21;
			if (s > 0.02f) WinScene.figure(c, al0.mc(), Math.round(x - 70 * s), Math.round(y - 95 * s), Math.round(x + 70 * s), Math.round(y + 61 * s), Math.max(1, Math.round(46 * s)), 34 * sin(t * 1.5), 8);
		}
		box(-112, 43, 224, 35, 12, Ui.alpha(dark, 0xE8), Ui.alpha(dark, 0xE8));
		mid(al0.name(), 0, 54, 2f, 214, 0xFFFFFFFF);
		mid(T() + "  " + D(), 0, 70, 0.95f, 214, b);
	}

	private static void band(float k) {
		float h = 66 * k;
		glow(0, 0, hw * 2.4f, 150, Ui.alpha(a, 0x70));
		side(-hw, -h / 2, hw, h, Ui.alpha(dark, 0x90), Ui.alpha(Ui.lerp(dark, a, 0.35f), 0xF4));
		side(0, -h / 2, hw, h, Ui.alpha(Ui.lerp(dark, a, 0.35f), 0xF4), Ui.alpha(dark, 0x90));
		for (int i = -1; i <= 1; i += 2) {
			fill(-hw, i * h / 2 - 1.2f, hw * 2, 2.4f, a, a);
			glow(hw * sin(t * 1.4 + i), i * h / 2, 130, 9, b);
		}
		if (k < 0.5f) return;
		float w = Math.min(hw - 8, 190), nw = Math.min(200, tr.getWidth(al0.name()) * 2.8f);
		mid(T(), 0, -21, 1.35f, 220, b);
		mid(al0.name(), 0, 2, 2.8f, 200, 0xFFFFFFFF);
		mid(D(), 0, 23, 1f, 220, Ui.lerp(b, 0xFFFFFFFF, 0.4f));
		float x = Math.min(w - 20, nw / 2 + 34);
		head(-x, 0, 34);
		item(x, 2 * sin(t * 4), 2f);
	}

	private static void pixel() {
		// Ecken in Stufen wie in alten Spielen
		for (int i = 0; i < 2; i++) {
			int col = i == 0 ? a : dark, o = i * 4;
			c.fill(-130 + o, -34 + o, 130 - o, 34 - o, f(col));
			c.fill(-126 + o, -38 + o, 126 - o, 38 - o, f(col));
		}
		for (int i = 0; i < 9; i++) c.fill(-122, -30 + i * 7, 122, -29 + i * 7, f(0x12FFFFFF));
		head(-96, 0, 40);
		if (frac(t * 1.6f) < 0.75f) left("▶ " + T(), -66, -19, 1f, 180, b);
		// Name kommt Buchstabe für Buchstabe
		String n = al0.name();
		left(n.substring(0, Math.min(n.length(), (int) (t * 14))), -66, 0, 2f, 184, 0xFFFFFFFF);
		left(D(), -66, 19, 1f, 184, a);
		for (int i = 0; i < 5; i++) {
			int x = 76 + i * 9, on = (int) (t * 5) % 6;
			c.fill(x, -22, x + 6, -16, f(i < on ? b : 0xFF3A3E5A));
		}
	}

	private static void toast() {
		glow(0, 0, 300, 110, 0x70000000);
		box(-122, -27, 244, 54, 7, 0xFF000000, 0xFF000000);
		box(-120, -25, 240, 50, 5, 0xFF5A5A5A, 0xFF2E2E2E);
		box(-117, -22, 234, 44, 4, Ui.lerp(dark, 0xFFFFFFFF, 0.05f), dark);
		box(-112, -17, 34, 34, 4, Ui.lerp(a, 0xFF000000, 0.35f), Ui.lerp(a, 0xFF000000, 0.65f));
		head(-95, 0, 28);
		left(T(), -70, -11, 1.1f, 150, b);
		left(al0.name(), -70, 2, 1.4f, 158, 0xFFFFFFFF);
		left(D(), -70, 14, 0.85f, 158, 0xFFBBBBBB);
		item(100, 0, 1.5f);
	}

	private static void boss() {
		glow(0, 0, 340, 130, Ui.alpha(dark, 0xD0));
		glow(0, 14, 290, 50, Ui.alpha(a, 0xA0));
		mid(T(), 0, -33, 1.2f, 220, b);
		mid(al0.name(), 0, -10, 2.8f, 240, 0xFFFFFFFF);
		float k = Math.min(1, Math.max(0, (t - 0.3f) / 1.1f));
		box(-112, 10, 224, 12, 3, 0xFF000000, 0xFF000000);
		box(-110, 12, 220, 8, 2, Ui.lerp(a, 0xFF000000, 0.75f), Ui.lerp(a, 0xFF000000, 0.6f));
		if (k > 0.03f) {
			box(-110, 12, 220 * k, 8, 2, b, a);
			glow(-110 + 220 * k, 16, 30, 22, 0xC0FFFFFF);
		}
		for (int i = 1; i < 10; i++) fill(-110 + i * 22, 12, 1, 8, 0x90000000, 0x90000000);
		item(-126, 16, 1.6f);
		head(126, 16, 24);
		mid(D(), 0, 34, 1f, 240, Ui.lerp(b, 0xFFFFFFFF, 0.4f));
	}

	private static void big() {
		// beim Feuer nur wenig abdunkeln, sonst sieht man die Flammen nicht
		glow(0, 0, 330, 150, Ui.alpha(dark, st.fx == Fx.FLAMES ? 0x50 : 0xE0));
		glow(0, 2, 290, 70, Ui.alpha(a, 0x80));
		boolean glitch = st.fx == Fx.GLITCH;
		float j = glitch && frac(t * 1.7f) < 0.35f ? 3.5f * (r((int) (t * 22), 3) - 0.5f) * 2 : glitch ? 1.3f : 0;
		float beat = glitch ? 1 : 1 + 0.035f * sin(t * 5);
		mid(T(), 0, -30, 1.7f, 250, b);
		if (glitch) {
			text(al0.name(), j, 2 + j * 0.3f, 3.6f, 260, Ui.alpha(a, 0xD0), 0, false);
			text(al0.name(), -j, 2 - j * 0.3f, 3.6f, 260, Ui.alpha(b, 0xD0), 0, false);
			text(al0.name(), 0, 2, 3.6f, 260, 0xFFFFFFFF, 0, false);
		} else {
			// Kontur in der Farbe vom Design
			for (int i = 0; i < 8; i++) text(al0.name(), 1.6f * sin(i * Math.PI / 4), 2 + 1.6f * sin(i * Math.PI / 4 + 1.57), 3.6f * beat, 260, a, 0, false);
			text(al0.name(), 0, 2, 3.6f * beat, 260, 0xFFFFFFFF, 0, false);
		}
		mid(D(), 0, 30, 1.15f, 250, Ui.lerp(b, 0xFFFFFFFF, 0.5f));
	}

	private static void medal() {
		tex(Ui.RAYS, 0, -24, 190, 190, t * 0.35f, Ui.alpha(a, 0xA0));
		glow(0, -24, 130, 130, Ui.alpha(a, 0xB0));
		tex(Ui.CIRCLE, 0, -24, 82, 82, 0, b);
		tex(Ui.CIRCLE, 0, -24, 78, 78, 0, Ui.lerp(a, 0xFF000000, 0.25f));
		tex(Ui.CIRCLE, 0, -24, 66, 66, 0, dark);
		Quads q = new Quads(c, Ui.CIRCLE);
		for (int i = 0; i < 16; i++) {
			double w = i * Math.PI / 8 + t * 0.8;
			turn(q, 36 * (float) Math.cos(w), -24 + 36 * sin(w), 4, 4, 0, 0, 1, f(i % 2 == 0 ? 0xFFFFFFFF : b));
		}
		q.draw();
		head(0, -24, 38);
		item(27, 4, 1.5f);
		// Schleife mit dem Namen
		for (int i = -1; i <= 1; i += 2) poly(i * 92, 24, Ui.lerp(a, 0xFF000000, 0.55f), i * 92, 44, Ui.lerp(a, 0xFF000000, 0.65f), i * 124, 48, Ui.lerp(a, 0xFF000000, 0.5f), i * 114, 28, Ui.lerp(a, 0xFF000000, 0.4f));
		box(-104, 18, 208, 26, 5, Ui.lerp(a, 0xFF000000, 0.3f), Ui.lerp(a, 0xFF000000, 0.55f));
		mid(al0.name(), 0, 31, 2f, 196, 0xFFFFFFFF);
		mid(T(), 0, -71, 1.3f, 200, b);
		mid(D(), 0, 54, 1f, 220, Ui.lerp(b, 0xFFFFFFFF, 0.4f));
	}

	private static void gift() {
		// Deckel springt auf, dann fliegt der Name heraus
		float open = back(Math.min(1, Math.max(0, (t - 0.55f) / 0.4f))), rise = open;
		int lo = Ui.lerp(a, 0xFF000000, 0.35f);
		tex(Ui.RAYS, 0, 20, 230 * open, 230 * open, t * 0.3f, Ui.alpha(b, 0x90));
		glow(0, 22, 200, 110, Ui.alpha(b, Math.round(0xB0 * Math.min(1, open))));
		box(-34, 26, 68, 46, 4, a, lo);
		fill(-6, 26, 12, 46, b, Ui.lerp(b, 0xFF000000, 0.25f));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(34 * Math.min(1, open) * 1.35f, 24 - 6 * open);
		c.getMatrices().rotate(0.75f * open);
		box(-39 - 20 * Math.min(1, open) * 0.2f, -12, 78, 14, 3, Ui.lerp(a, 0xFFFFFFFF, 0.15f), a);
		fill(-6, -12, 12, 14, b, b);
		tex(Ui.CIRCLE, -8, -16, 16, 10, 0.5f, b);
		tex(Ui.CIRCLE, 8, -16, 16, 10, -0.5f, b);
		c.getMatrices().popMatrix();
		if (rise < 0.15f) {
			mid("?", 0, -20, 3f, 60, b);
			return;
		}
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(0, 40 * (1 - Math.min(1.1f, rise)));
		c.getMatrices().scale(rise, rise);
		glow(0, -24, 320, 110, Ui.alpha(dark, 0xD8));
		head(0, 8, 26);
		mid(T(), 0, -54, 1.4f, 230, b);
		mid(al0.name(), 0, -32, 2.9f, 240, 0xFFFFFFFF);
		mid(D(), 0, -13, 1f, 230, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
	}

	private static void terminal() {
		glow(0, 0, 330, 170, Ui.alpha(a, 0x50));
		box(-132, -48, 264, 96, 7, Ui.alpha(a, 0xC0), Ui.alpha(a, 0x60));
		box(-131, -47, 262, 94, 6, Ui.alpha(dark, 0xF6), Ui.alpha(Ui.lerp(dark, 0xFF000000, 0.5f), 0xF6));
		box(-131, -47, 262, 15, 6, Ui.lerp(dark, a, 0.3f), Ui.lerp(dark, a, 0.18f));
		int[] dots = {0xFFFF5F57, 0xFFFEBC2E, 0xFF28C840};
		for (int i = 0; i < 3; i++) tex(Ui.CIRCLE, -121 + i * 11, -39.5f, 6, 6, 0, dots[i]);
		mid("twitch.exe", 0, -39.5f, 0.9f, 120, b);
		String[] l = {"> " + T(), al0.name(), "> " + D()};
		float left = t * 26;
		for (int i = 0; i < 3; i++) {
			int n = Math.max(0, Math.min(l[i].length(), (int) left));
			left -= l[i].length();
			String s = l[i].substring(0, n) + (left <= 0 && left > -l[i].length() || i == 2 && left > 0 && frac(t * 1.5f) < 0.5f ? "_" : "");
			left(s, -122, i == 0 ? -20 : i == 1 ? 4 : 30, i == 1 ? 2.7f : 1.1f, 190, i == 1 ? 0xFFFFFFFF : a);
			if (left <= 0) break;
		}
		if (t > 0.5f) head(106, 22, 34);
		for (int i = 0; i < 23; i++) fill(-131, -47 + i * 4, 262, 1, 0x14000000, 0x14000000);
	}

	private static void ticket() {
		c.getMatrices().rotate(-0.055f + 0.02f * sin(t * 2));
		glow(0, 0, 330, 150, Ui.alpha(a, 0x80));
		box(-131, -34, 262, 72, 6, 0x60000000, 0x60000000);
		box(-132, -37, 264, 72, 6, b, a);
		box(-127, -32, 254, 62, 4, Ui.alpha(dark, 0x70), Ui.alpha(dark, 0x70));
		box(-126, -31, 252, 60, 3, Ui.lerp(a, b, 0.75f), Ui.lerp(a, b, 0.25f));
		// Abriss-Kante und Löcher
		for (int i = 0; i < 9; i++) fill(66, -30 + i * 7, 1.6f, 4, dark, dark);
		for (int i = -1; i <= 1; i += 2) tex(Ui.CIRCLE, 67, i * 36 - 1, 15, 15, 0, dark);
		head(-100, -1, 40);
		text(T(), -72, -20, 1.15f, 130, dark, 1, false);
		text(al0.name(), -72, 0, 2.1f, 132, Ui.lerp(dark, 0xFF000000, 0.4f), 1, false);
		text(D(), -72, 19, 0.9f, 132, dark, 1, false);
		item(97, -8, 1.9f);
		text("No. 00" + (1000 + Math.floorMod(al0.name().hashCode(), 9000)), 97, 18, 0.8f, 50, dark, 0, false);
	}

	private static void cinema(float k) {
		float h = Math.min(hh, 78), bar = 20 * k;
		side(-hw, -h, hw, h * 2, Ui.alpha(dark, 0x50), Ui.alpha(dark, 0xC8));
		side(0, -h, hw, h * 2, Ui.alpha(dark, 0xC8), Ui.alpha(dark, 0x50));
		fill(-hw, -h, hw * 2, bar, 0xFF000000, 0xFF000000);
		fill(-hw, h - bar, hw * 2, bar, 0xFF000000, 0xFF000000);
		String s = T();
		StringBuilder w = new StringBuilder();
		for (char x : s.toCharArray()) w.append(x).append(' ');
		mid(w.toString().strip(), 0, -32, 1f, 240, a);
		// langsamer Zoom wie im Vorspann
		float z = 2.9f + Math.min(0.5f, t * 0.06f);
		mid(al0.name(), 0, -6, z, 270, b);
		float lw = 110 * Math.min(1, t / 1.2f);
		side(-lw, 12, lw, 1, Ui.alpha(a, 0), a);
		side(0, 12, lw, 1, a, Ui.alpha(a, 0));
		mid(D(), 0, 26, 1f, 240, 0xFFD8D8E0);
		head(0, 46, 18);
	}

	private static void sign() {
		c.getMatrices().translate(0, -70);
		c.getMatrices().rotate(0.05f * sin(t * 2.2) * (1 + 2 / (1 + t * 2)));
		c.getMatrices().translate(0, 70);
		for (int i = -1; i <= 1; i += 2) for (int n = 0; n < 9; n++) fill(i * 92 - 1.5f, -96 + n * 7, n % 2 == 0 ? 3 : 1.5f, 5.5f, 0xFF9A9AA6, 0xFF5A5A66);
		int w = Ui.lerp(a, 0xFF3A2410, 0.35f), d = Ui.lerp(w, 0xFF000000, 0.4f);
		box(-122, -37, 244, 80, 4, 0x70000000, 0x70000000);
		box(-124, -40, 248, 80, 4, d, Ui.lerp(d, 0xFF000000, 0.3f));
		for (int i = 0; i < 4; i++) {
			fill(-121, -37 + i * 18.7f, 242, 17.7f, Ui.lerp(w, 0xFFFFFFFF, 0.06f + 0.05f * (i % 2)), Ui.lerp(w, 0xFF000000, 0.14f));
			// Maserung
			for (int n = 0; n < 5; n++) fill(-112 + 220 * r(i * 7 + n, 5), -34 + i * 18.7f + 12 * r(i * 9 + n, 6), 14 + 24 * r(n + i, 7), 1, Ui.alpha(d, 0x80), Ui.alpha(d, 0x80));
		}
		for (int i = 0; i < 4; i++) tex(Ui.CIRCLE, i % 2 == 0 ? -114 : 114, i < 2 ? -31 : 31, 5, 5, 0, 0xFFB8B8C4);
		head(-86, 0, 42);
		mid(T(), 22, -23, 1.25f, 160, b);
		mid(al0.name(), 22, 0, 2.2f, 166, 0xFFFFFFFF);
		mid(D(), 22, 22, 1f, 166, b);
		item(104, 28, 1.6f);
	}

	private static void scroll(float k) {
		float w = 122 * k;
		glow(0, 0, 330 * k, 150, Ui.alpha(a, 0x70));
		fill(-w, -34, w * 2, 70, 0x50000000, 0x50000000);
		side(-w, -36, w, 70, 0xFFD8B880, 0xFFF8E8C4);
		side(0, -36, w, 70, 0xFFF8E8C4, 0xFFD8B880);
		fill(-w, -33, w * 2, 1.4f, a, a);
		fill(-w, 29.5f, w * 2, 1.4f, a, a);
		if (k > 0.75f) {
			int ink = Ui.lerp(dark, 0xFF2A1408, 0.35f);
			text(T(), 20, -21, 1.25f, 170, Ui.lerp(a, 0xFF000000, 0.25f), 0, false);
			text(al0.name(), 20, 0, 2.3f, 174, ink, 0, false);
			text(D(), 20, 20, 1f, 174, ink, 0, false);
			head(-90, -1, 40);
			tex(Ui.CIRCLE, 103, 24, 22, 22, 0, Ui.lerp(a, 0xFF000000, 0.35f));
			tex(Ui.CIRCLE, 103, 24, 18, 18, 0, a);
			tex(Ui.HEART, 103, 24.5f, 9, 9, 0, Ui.lerp(a, 0xFFFFFFFF, 0.6f));
		}
		for (int i = -1; i <= 1; i += 2) {
			box(i * w - 5, -43, 10, 84, 4, Ui.lerp(a, 0xFFFFFFFF, 0.1f), Ui.lerp(a, 0xFF000000, 0.45f));
			tex(Ui.CIRCLE, i * w, -45, 12, 12, 0, b);
			tex(Ui.CIRCLE, i * w, 43, 12, 12, 0, Ui.lerp(b, 0xFF000000, 0.2f));
		}
	}

	private static void split(float k) {
		float o = (1 - k) * (hw + 60), h = 42;
		poly(-hw - o, -h, Ui.alpha(a, 0x60), -hw - o, h, Ui.alpha(Ui.lerp(a, 0xFF000000, 0.5f), 0x60), -52 - o, h, Ui.lerp(a, 0xFF000000, 0.45f), -24 - o, -h, a);
		poly(-20 + o, -h, b, -48 + o, h, Ui.lerp(b, 0xFF000000, 0.55f), hw + o, h, Ui.alpha(Ui.lerp(b, 0xFF000000, 0.6f), 0x60), hw + o, -h, Ui.alpha(b, 0x60));
		if (k > 0.8f) poly(-24, -h - 5, 0xFFFFFFFF, -53.3f, h + 5, 0xFFFFFFFF, -48.7f, h + 5, 0xFFFFFFFF, -19.3f, -h - 5, 0xFFFFFFFF);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(-o, 0);
		head(-82, 0, 58);
		c.getMatrices().popMatrix();
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(o, 0);
		left(T(), -14, -24, 1.3f, 146, 0xFFFFE9A0);
		left(al0.name(), -20, 0, 2.5f, 158, 0xFFFFFFFF);
		left(D(), -28, 24, 1f, 160, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		float hit = (t - 0.45f) * 3;
		if (hit > 0 && hit < 1) glow(-36, 0, 260 * hit, 180 * hit, Ui.alpha(0xFFFFFF, Math.round(0xE0 * (1 - hit))));
	}

	private static void pill() {
		float w = Math.min(230, 62 + Math.max(tr.getWidth(al0.name()) * 1.5f, tr.getWidth(T() + " · " + D()) * 0.85f));
		glow(0, 0, w + 70, 90, Ui.alpha(a, 0x50));
		box(-w / 2 - 1, -18, w + 2, 36, 18, Ui.alpha(a, 0xE0), Ui.alpha(a, 0x80));
		box(-w / 2, -17, w, 34, 17, Ui.alpha(dark, 0xF4), Ui.alpha(dark, 0xF4));
		head(-w / 2 + 21, 0, 20);
		left(al0.name(), -w / 2 + 39, -5, 1.5f, w - 52, 0xFFFFFFFF);
		left(T() + " · " + D(), -w / 2 + 39, 8, 0.85f, w - 52, a);
	}

	private static void holo() {
		float fl = 0.86f + 0.14f * sin(t * 23) * sin(t * 7);
		// Lichtkegel vom Boden
		poly(-122, 36, Ui.alpha(a, 0x38), -16, 74, Ui.alpha(a, 0xB0), 16, 74, Ui.alpha(a, 0xB0), 122, 36, Ui.alpha(a, 0x38));
		glow(0, 74, 90, 18, b);
		fill(-122, -44, 244, 80, Ui.alpha(Ui.lerp(dark, a, 0.25f), 0xA0), Ui.alpha(Ui.lerp(dark, a, 0.5f), 0xB0));
		for (int i = 0; i < 20; i++) fill(-122, -44 + i * 4, 244, 1.2f, Ui.alpha(a, 0x2C), Ui.alpha(a, 0x2C));
		float y = -44 + 80 * frac(t * 0.45f);
		fill(-122, Math.max(-44, y - 12), 244, y - Math.max(-44, y - 12), Ui.alpha(b, 0), Ui.alpha(b, 0x70));
		for (int i = 0; i < 4; i++) {
			float x = i % 2 == 0 ? -125 : 125, yy = i < 2 ? -47 : 39, dx = i % 2 == 0 ? 0 : -18, dy = i < 2 ? 0 : -12;
			fill(x + dx, yy - (i < 2 ? 0 : 2), 18, 2, b, b);
			fill(x - (i % 2 == 0 ? 0 : 2), yy + dy, 2, 12, b, b);
		}
		head(-90, -4, 42);
		mid(T(), 24, -28, 1.3f, 166, Ui.alpha(b, Math.round(255 * fl)));
		text(al0.name(), 24 + (fl < 0.78f ? 2 : 0), -5, 2.4f, 172, Ui.alpha(0xFFFFFF, Math.round(255 * fl)), 0, false);
		mid(D(), 24, 19, 1f, 172, b);
	}

	private static void sunset() {
		glow(0, 0, 350, 200, Ui.alpha(a, 0x60));
		box(-132, -66, 264, 132, 10, a, a);
		box(-130, -64, 260, 128, 8, dark, Ui.lerp(dark, a, 0.5f));
		// Sonne mit Streifen
		tex(Ui.GLOW, 0, -14, 150, 150, 0, Ui.alpha(b, 0x90));
		new Quads(c, Ui.CIRCLE).rect(-42, -58, 84, 84, 0, 0, 1, 1, f(b), f(a)).draw();
		for (int i = 0; i < 5; i++) fill(-43, -18 + i * 9 + frac(t * 0.4f) * 2, 86, 1.5f + i * 0.8f, Ui.lerp(dark, a, 0.25f), Ui.lerp(dark, a, 0.3f));
		fill(-130, 26, 260, 30, Ui.lerp(dark, 0xFF000000, 0.4f), Ui.lerp(dark, 0xFF000000, 0.2f));
		box(-130, 46, 260, 18, 8, Ui.lerp(dark, 0xFF000000, 0.2f), Ui.lerp(dark, 0xFF000000, 0.1f));
		// Gitter läuft auf einen zu
		for (int i = 0; i < 6; i++) {
			float k = (i + frac(t * 0.9f)) / 6, y = 26 + 37 * k * k;
			fill(-129, y, 258, 1, Ui.alpha(a, Math.round(0xE0 * k)), Ui.alpha(a, Math.round(0xE0 * k)));
		}
		for (int i = -6; i <= 6; i++) {
			float x0 = i * 10, x1 = Math.max(-129, Math.min(129, i * 27));
			poly(x0, 26, Ui.alpha(a, 0x70), x1, 63, a, x1 + 1, 63, a, x0 + 1, 26, Ui.alpha(a, 0x70));
		}
		fill(-130, 25, 260, 1.6f, b, b);
		mid(T(), 0, -45, 1.5f, 230, 0xFFFFFFFF);
		for (int i = 3; i > 0; i--) text(al0.name(), i, i - 8, 3.1f, 240, Ui.lerp(a, dark, i * 0.2f), 0, false);
		text(al0.name(), 0, -8, 3.1f, 240, 0xFFFFFFFF, 0, false);
		mid(D(), 0, 14, 1.05f, 230, 0xFFFFFFFF);
		head(0, 44, 26);
	}

	private static void portal() {
		glow(0, -12, 200, 190, Ui.alpha(a, 0xB0));
		int ob = 0xFF1A1028;
		for (int i = 0; i < 12; i++) {
			float x = i < 4 ? -32 + i * 16 : i < 8 ? -32 + (i - 4) * 16 : i < 10 ? -48 : 32, y = i < 4 ? -72 : i < 8 ? 24 : 0;
			if (i < 8) brick(x, y, ob, i);
		}
		for (int i = 0; i < 5; i++) {
			brick(-48, -56 + i * 16, ob, i + 20);
			brick(32, -56 + i * 16, ob, i + 30);
		}
		fill(-32, -56, 64, 80, Ui.lerp(a, 0xFF000000, 0.45f), Ui.lerp(a, 0xFF000000, 0.25f));
		for (int i = 0; i < 26; i++) {
			double w = i * 0.62 - t * 2.2;
			float d = i / 26f, x = 27 * d * (float) Math.cos(w), y = -16 + 35 * d * sin(w);
			glow(x, y, 22 - 8 * d, 22 - 8 * d, Ui.alpha(i % 3 == 0 ? b : a, 0x90));
		}
		head(0, -16 + 2 * sin(t * 2), 36);
		glow(0, 54, 330, 66, Ui.alpha(dark, 0xE0));
		mid(al0.name(), 0, 53, 2.5f, 240, 0xFFFFFFFF);
		mid(T() + "  " + D(), 0, 71, 1f, 250, b);
	}

	private static void brick(float x, float y, int col, int i) {
		fill(x, y, 16, 16, 0xFF0A0612, 0xFF0A0612);
		fill(x + 0.7f, y + 0.7f, 14.6f, 14.6f, Ui.lerp(col, a, 0.1f + 0.18f * r(i, 3)), col);
		fill(x + 2 + 7 * r(i, 1), y + 2 + 8 * r(i, 2), 4, 2, Ui.alpha(a, 0x70), Ui.alpha(a, 0x70));
	}

	private static void level() {
		glow(0, 0, 330, 160, Ui.alpha(dark, 0xD8));
		float k = Math.min(1, t / 1.1f);
		boolean up = t > 1.1f;
		mid(T(), 0, -46, 1.5f, 240, b);
		if (up) tex(Ui.RAYS, 0, -14, 120, 120, t * 0.5f, Ui.alpha(a, 0x80));
		head(0, -14, 34);
		if (up) {
			float z = 1 + 0.5f * Math.max(0, 1 - (t - 1.1f) * 4);
			text("+1", 32, -24, 2f * z, 60, 0xFF102808, 1, false);
			text("+1", 31, -25, 2f * z, 60, a, 1, false);
		}
		mid(al0.name(), 0, 18, 2.4f, 250, 0xFFFFFFFF);
		box(-112, 33, 224, 9, 2, 0xFF000000, 0xFF000000);
		box(-111, 34, 222, 7, 2, 0xFF2A3A20, 0xFF1A2812);
		if (k > 0.02f) box(-111, 34, 222 * k, 7, 2, b, a);
		for (int i = 1; i < 18; i++) fill(-111 + i * 12.33f, 34, 1, 7, 0xA0000000, 0xA0000000);
		mid(D(), 0, 54, 1f, 250, Ui.lerp(b, 0xFFFFFFFF, 0.4f));
	}

	private static void lamps() {
		boolean rain = st.name.equals("Regenbogen") && !Config.get().saOwn, neon = st.fx == Fx.NONE;
		glow(0, 0, 350, 170, Ui.alpha(a, 0x90));
		box(-136, -44, 272, 88, 10, neon ? 0xFF1A1A26 : Ui.lerp(a, 0xFF000000, 0.25f), neon ? 0xFF0C0C14 : Ui.lerp(a, 0xFF000000, 0.55f));
		box(-124, -32, 248, 64, 5, dark, Ui.lerp(dark, 0xFF000000, 0.4f));
		if (neon) {
			// Leuchtröhre läuft um den Rahmen
			float fl = frac(t * 0.37f) < 0.05f && t > 1 ? 0.35f : 1;
			for (int i = 0; i < 2; i++) {
				int col = Ui.alpha(i == 0 ? a : b, Math.round(255 * fl));
				float y = i == 0 ? -39 : 37;
				glow(0, y + 1, 290, 20, Ui.alpha(col, Math.round(0xC0 * fl)));
				box(-128, y, 256, 2.6f, 1.3f, col, col);
				box(i == 0 ? -131.5f : 129, -36, 2.6f, 72, 1.3f, col, col);
				glow(i == 0 ? -130 : 130, 0, 20, 100, Ui.alpha(col, Math.round(0xC0 * fl)));
			}
		} else {
			Quads g = new Quads(c, Ui.GLOW), q = new Quads(c, Ui.CIRCLE);
			for (int i = 0; i < 52; i++) {
				float x = i < 19 ? -129 + i * 14.33f : i < 26 ? 129 : i < 45 ? 129 - (i - 26) * 14.33f : -129, y = i < 19 ? -38 : i < 26 ? -38 + (i - 18) * 9.5f : i < 45 ? 38 : 38 - (i - 44) * 9.5f;
				boolean on = Math.floorMod(i - (int) (t * 8), 3) != 0;
				int col = rain ? rainbow(i / 52f + t * 0.3f) : on ? b : Ui.lerp(b, 0xFF000000, 0.6f);
				if (on || rain) turn(g, x, y, 16, 16, 0, 0, 1, f(Ui.alpha(col, 0xB0)));
				turn(q, x, y, 6, 6, 0, 0, 1, f(col));
			}
			g.draw();
			q.draw();
		}
		head(-95, 0, 44);
		mid(T(), 26, -20, 1.35f, 176, rain ? rainbow(t * 0.3f) : b);
		if (neon) for (int i = 0; i < 8; i++) text(al0.name(), 26 + 1.2f * sin(i * Math.PI / 4), 2 + 1.2f * sin(i * Math.PI / 4 + 1.57), 2.4f, 178, a, 0, false);
		text(al0.name(), 26, 2, 2.4f, 178, 0xFFFFFFFF, 0, !neon);
		mid(D(), 26, 22, 1f, 178, neon ? b : 0xFFFFFFFF);
	}

	// ------------------------------------------------------------ Teilchen hinter dem Alarm
	private static final int[] PARTY = {0xFFFFD24A, 0xFFFF5C7A, 0xFF5CD8FF, 0xFF7CF08C, 0xFFC890FF, 0xFFFFFFFF};

	private static void fx() {
		float w = Math.min(hw, 215), h = hh;
		switch (st.fx) {
			case NONE -> {
			}
			case CONFETTI -> drift(Ui.CIRCLE, 60, 1, 5, 3, 0.28f, true, true, PARTY);
			case COINS -> drift(Ui.CIRCLE, 42, 1, 7, 7, 0.34f, true, false, a, Ui.lerp(a, 0xFFFFFFFF, 0.4f), Ui.lerp(a, 0xFF000000, 0.2f));
			case HEARTS -> drift(Ui.HEART, 30, -1, 11, 11, 0.2f, false, false, a, b, 0xFFFFFFFF);
			case PETALS -> drift(Ui.CIRCLE, 42, 1, 7, 4, 0.16f, true, false, a, b, 0xFFFFC0DC);
			case LEAVES -> drift(Ui.CIRCLE, 34, 1, 8, 4, 0.17f, true, false, 0xFF6AA83A, 0xFFE0A83A, 0xFFC8602A, 0xFF8AC84A);
			case SNOW -> drift(Ui.GLOW, 60, 1, 8, 8, 0.15f, false, false, 0xFFFFFFFF, b);
			case EMBERS -> drift(Ui.GLOW, 46, -1, 7, 7, 0.24f, false, false, a, b);
			case ORBS -> {
				drift(Ui.GLOW, 30, -1, 14, 14, 0.3f, false, false, a, b);
				drift(Ui.CIRCLE, 30, -1, 5, 5, 0.3f, false, false, a, b);
			}
			case ENDER -> drift(Ui.CIRCLE, 50, -1, 4, 4, 0.2f, false, true, a, b, Ui.lerp(a, 0xFF000000, 0.35f));
			case BUBBLES -> {
				drift(Ui.CIRCLE, 32, -1, 11, 11, 0.2f, false, false, Ui.alpha(b, 0x50));
				drift(Ui.HALO, 32, -1, 13, 13, 0.2f, false, false, b, 0xFFFFFFFF);
			}
			case STARS -> {
				Quads q = new Quads(c, Ui.GLOW);
				for (int i = 0; i < 26; i++) {
					float p = t * (0.5f + 0.4f * r(i, 4)) + r(i, 3);
					int n = i + (int) p * 31;
					float k = sin(frac(p) * Math.PI), x = (2 * r(n, 1) - 1) * w * 0.95f, y = (2 * r(n, 2) - 1) * Math.min(h, 74), z = (12 + 14 * r(n, 5)) * k;
					int col = f(i % 3 == 0 ? a : i % 3 == 1 ? b : 0xFFFFFFFF, k);
					turn(q, x, y, z * 1.6f, 2.4f, 0, 0, 1, col);
					turn(q, x, y, 2.4f, z * 1.6f, 0, 0, 1, col);
					turn(q, x, y, z * 0.6f, z * 0.6f, 0, 0, 1, col);
				}
				q.draw();
			}
			case ROCKETS -> rockets(w, h);
			case TOTEM -> {
				Quads q = new Quads(c, Ui.CIRCLE);
				for (int i = 0; i < 70; i++) {
					float p = frac(t * 0.55f + r(i, 9)), ang = r(i, 1) * 6.283f, d = (1 - (1 - p) * (1 - p)) * (60 + 130 * r(i, 2));
					turn(q, d * (float) Math.cos(ang), -20 + d * 0.6f * sin(ang) + 50 * p * p, 5, 5, p * 4, .4f, .6f, f(r(i, 3) < 0.5f ? a : b, Math.min(1, (1 - p) * 2.5f)));
				}
				q.draw();
			}
			case GALAXY -> {
				Quads q = new Quads(c, Ui.GLOW);
				for (int i = 0; i < 90; i++) {
					float d = 20 + 190 * r(i, 1);
					double ang = (i % 3) * 2.094 + d * 0.03 - t * (0.9 - d * 0.003) + r(i, 2) * 0.7;
					float z = 4 + 7 * r(i, 3);
					turn(q, d * (float) Math.cos(ang), -18 + d * 0.42f * sin(ang), z, z, 0, 0, 1, f(i % 4 == 0 ? 0xFFFFFFFF : i % 2 == 0 ? a : b));
				}
				q.draw();
			}
			case FLAMES -> {
				boolean band = st.form == Form.BAND;
				float x1 = band ? hw : 150;
				int n = Math.min(90, Math.round(x1 / 3.4f));
				Quads q = new Quads(c, Ui.GLOW);
				for (int pass = 0; pass < 3; pass++) for (int i = 0; i < n; i++) {
					float p = frac(t * (0.9f + 0.6f * r(i, 1)) + r(i, pass + 2)), x = -x1 + 2 * x1 * (i + 0.5f) / n + 5 * sin(t * 4 + i), edge = band ? 1 : 1 - Math.abs(x) / x1;
					float z = ((band ? 34 : 54) - 9 * pass) * (1 - p * 0.75f) * (0.45f + 0.55f * edge);
					turn(q, x, (band ? -26 : 34) - p * (26 + (band ? 50 : 74) * edge) * (1 - pass * 0.2f), z, z * 1.5f, 0, 0, 1, f(pass == 0 ? Ui.lerp(a, 0xFFFF2A0A, 0.5f) : pass == 1 ? a : b, (1 - p) * 0.75f));
				}
				q.draw();
			}
			case FLASH -> {
				for (int i = 0; i < 4; i++) {
					float p = t * 1.1f + i * 0.27f;
					int n = (int) p * 7 + i;
					float k = Math.max(0, 1 - frac(p) * 2.6f);
					if (k <= 0) continue;
					float x = (2 * r(n, 1) - 1) * w * 0.9f, y = -Math.min(h, 90);
					glow(x, 0, 120, 200, Ui.alpha(a, Math.round(0x90 * k)));
					for (int j = 0; j < 9; j++) {
						float nx = x + (r(n * 9 + j, 2) - 0.5f) * 34, ny = y + Math.min(h, 90) / 4.5f;
						for (int l = 0; l < 2; l++) {
							float z = l == 0 ? 3 : 1;
							int col = Ui.alpha(l == 0 ? a : 0xFFFFFF, Math.round((l == 0 ? 0xA0 : 0xFF) * k));
							poly(x - z, y, col, nx - z, ny, col, nx + z, ny, col, x + z, y, col);
						}
						x = nx;
						y = ny;
					}
				}
			}
			case COMETS -> {
				Quads q = new Quads(c, Ui.GLOW);
				for (int i = 0; i < 12; i++) {
					float p = frac(t * (0.45f + 0.3f * r(i, 1)) + r(i, 2)), x = -w - 60 + (2 * w + 160) * p + 60 * r(i, 4), y = -Math.min(h, 90) + 110 * r(i, 3) + 90 * p;
					float k = sin(p * Math.PI);
					for (int j = 0; j < 9; j++) turn(q, x - j * 7, y - j * 3.1f, 15 - j * 1.4f, 15 - j * 1.4f, 0, 0, 1, f(j == 0 ? b : a, k * (1 - j / 9f)));
				}
				q.draw();
			}
			case CODE -> {
				for (int i = 0; i < 16; i++) {
					float x = -w + 2 * w * (i + 0.5f) / 16, p = frac(t * (0.3f + 0.25f * r(i, 1)) + r(i, 2));
					for (int j = 0; j < 7; j++) {
						float y = -Math.min(h, 88) + (2 * Math.min(h, 88) + 60) * p - j * 9;
						if (Math.abs(y) < Math.min(h, 88)) text(String.valueOf((char) ('0' + (int) (10 * r(i * 13 + j + (int) (t * 6), 3)))), x, y, 1, 20, Ui.alpha(j == 0 ? b : a, 230 - j * 32), 0, false);
					}
				}
			}
			case BATS -> {
				for (int i = 0; i < 9; i++) {
					float p = frac(t * (0.16f + 0.14f * r(i, 1)) + r(i, 2)), d = i % 2 == 0 ? 1 : -1, x = d * (-w - 20 + (2 * w + 40) * p), y = -Math.min(h, 80) * (0.95f - 1.5f * r(i, 3)) + 9 * sin(t * 3 + i), z = 10 + 7 * r(i, 4), up = z * 0.7f * sin(t * 17 + i * 2);
					int col = i % 3 == 0 ? 0xFF3A1E4A : 0xFF150A1E;
					for (int j = -1; j <= 1; j += 2) poly(x, y - 2, col, x, y + 3, col, x + j * z * 0.6f, y + 2 - up * 0.3f, col, x + j * z, y - up, col);
					tex(Ui.CIRCLE, x, y, 6, 7, 0, col);
					tex(Ui.CIRCLE, x - 1.3f, y - 1.5f, 1.4f, 1.4f, 0, a);
					tex(Ui.CIRCLE, x + 1.3f, y - 1.5f, 1.4f, 1.4f, 0, a);
				}
			}
			case DISCO -> {
				for (int i = 0; i < 6; i++) tex(Ui.BEAM, (i - 2.5f) * w / 3, 0, 90, Math.min(h, 90) * 2, 0.5f * sin(t * 1.6 + i * 1.7), Ui.alpha(rainbow(i / 6f + t * 0.2f), 0xA0));
				Quads q = new Quads(c, Ui.GLOW);
				for (int i = 0; i < 40; i++) {
					double ang = t * 0.8 + i * 2.4;
					float d = 30 + 190 * r(i, 1);
					turn(q, d * (float) Math.cos(ang), d * 0.4f * sin(ang), 13, 13, 0, 0, 1, f(rainbow(r(i, 2) + t * 0.3f), 0.5f + 0.5f * sin(t * 6 + i)));
				}
				q.draw();
			}
			case GLITCH -> {
				int n = (int) (t * 14);
				for (int i = 0; i < 16; i++) {
					float x = (2 * r(n * 17 + i, 1) - 1) * 160, y = (2 * r(n * 17 + i, 2) - 1) * 52, bw = 10 + 60 * r(n + i, 3);
					fill(x - bw / 2, y, bw, 1 + 5 * r(n + i, 4), Ui.alpha(i % 2 == 0 ? a : b, 0x90), Ui.alpha(i % 2 == 0 ? a : b, 0x90));
				}
			}
		}
	}

	/** Viele Teilchen, die fallen (dir 1) oder steigen (-1). spin = drehen sich, solid = eckig statt mit Form. */
	private static void drift(Identifier tex, int n, int dir, float w, float h, float speed, boolean spin, boolean solid, int... cols) {
		float x1 = Math.min(hw, 215), y1 = Math.min(hh, 96);
		Quads q = new Quads(c, tex);
		for (int i = 0; i < n; i++) {
			float p = frac(t * speed * (0.7f + 0.6f * r(i, 3)) + r(i, 2)), x = (2 * r(i, 1) - 1) * x1 + 9 * sin(t * (1 + r(i, 6)) + i), y = dir * (-y1 + 2 * y1 * p), z = 0.65f + 0.7f * r(i, 4);
			float k = Math.min(1, Math.min(p, 1 - p) * 6), flip = spin ? 0.25f + 0.75f * Math.abs(sin(t * (2 + 3 * r(i, 5)) + i)) : 1;
			turn(q, x, y, w * z * (solid || !spin ? 1 : flip), h * z * (solid && spin ? flip : 1), spin ? t * (1 + 2 * r(i, 7)) + i : 0, solid ? .5f : 0, solid ? .5f : 1, f(cols[i % cols.length], k));
		}
		q.draw();
	}

	private static void rockets(float w, float h) {
		float y1 = Math.min(h, 84);
		Quads q = new Quads(c, Ui.GLOW);
		for (int i = 0; i < 7; i++) {
			float p = t * (0.55f + 0.15f * r(i, 1)) + i * 0.37f;
			int n = i + (int) p * 13;
			p = frac(p);
			float x = (2 * r(n, 2) - 1) * w * 0.85f, y = -y1 + y1 * 1.1f * r(n, 3);
			int col = PARTY[Math.floorMod(n, 5)], col2 = i % 2 == 0 ? a : b;
			if (p < 0.25f) {
				float k = p / 0.25f;
				for (int j = 0; j < 6; j++) turn(q, x, y + (y1 - y) * (1 - k) + j * 5, 6 - j * 0.7f, 8, 0, 0, 1, f(0xFFFFE0A0, 1 - j / 6f));
				continue;
			}
			float k = (p - 0.25f) / 0.75f, d = (1 - (1 - k) * (1 - k) * (1 - k)) * (34 + 26 * r(n, 4));
			turn(q, x, y, 110 * (1 - k), 110 * (1 - k), 0, 0, 1, f(col, 0.5f * (1 - k)));
			for (int j = 0; j < 34; j++) {
				double ang = j * Math.PI / 8.5;
				float e = j < 17 ? d : d * 0.55f;
				for (int l = 0; l < 3; l++) turn(q, x + e * (1 - l * 0.1f) * (float) Math.cos(ang), y + e * (1 - l * 0.1f) * sin(ang) + 22 * k * k, 7 - l * 1.6f, 7 - l * 1.6f, 0, 0, 1, f(j < 17 ? col : col2, (1 - k) * (1 - l * 0.3f)));
			}
		}
		q.draw();
	}
}
