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
	private enum Form {CARD, STAGE, BAND, PIXEL, TOAST, BOSS, TEXT, MEDAL, GIFT, TERMINAL, TICKET, CINEMA, SIGN, SCROLL, SPLIT, PILL, HOLO, SUNSET, PORTAL, LEVEL, LAMPS,
		RUSH, SHIP, ALARM, RADAR, SIEGE, METEOR, GEMS, CRYSTAL, COUNTER, PULSE, DOOR}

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

	public static final List<Style> RAID = List.of(
		s("Ansturm", Form.RUSH, Fx.EMBERS, 0xFF5A2A, 0xFFD08A, 0x1A0A08, Items.IRON_SWORD),
		s("Wikingerschiff", Form.SHIP, Fx.NONE, 0xC8323A, 0xF2E2C0, 0x0A1A30, Items.SHIELD),
		s("Alarmstufe Rot", Form.ALARM, Fx.NONE, 0xFF2A35, 0xFFD23A, 0x22060A, Items.BELL),
		s("Radar", Form.RADAR, Fx.NONE, 0x35F08A, 0xC8FFE0, 0x03160E, Items.COMPASS),
		s("Überfall", Form.SIEGE, Fx.EMBERS, 0xD83A4A, 0xFFE0B0, 0x160A12, Items.GOAT_HORN),
		s("Meteor", Form.METEOR, Fx.NONE, 0xFF7A1E, 0xFFE9A0, 0x180A0A, Items.FIRE_CHARGE));

	public static final List<Style> BITS = List.of(
		s("Kristallregen", Form.GEMS, Fx.NONE, 0xB45CFF, 0xF0D8FF, 0x140826, Items.AMETHYST_SHARD),
		s("Riesenkristall", Form.CRYSTAL, Fx.STARS, 0xB45CFF, 0xF0D8FF, 0x140826, Items.AMETHYST_CLUSTER),
		s("Zählwerk", Form.COUNTER, Fx.COINS, 0xB45CFF, 0xF0D8FF, 0x140826, Items.GOLD_NUGGET));

	public static final List<Style> FOLLOW = List.of(
		s("Herzschlag", Form.PULSE, Fx.NONE, 0xFF4A78, 0xFFD0DC, 0x1C0812, Items.POPPY),
		s("Lichttür", Form.DOOR, Fx.EMBERS, 0xFFB84A, 0xFFF4D8, 0x1A1008, Items.OAK_DOOR));

	/** Passende Designs der Gruppe zuerst, danach alle anderen. */
	private static final List<List<Style>> LISTS = List.of(ALL, join(RAID), join(BITS), join(FOLLOW));

	private static List<Style> join(List<Style> own) {
		List<Style> l = new java.util.ArrayList<>(own);
		l.addAll(ALL);
		return List.copyOf(l);
	}

	public static List<Style> list(int group) {
		return LISTS.get(group);
	}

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
		for (List<Style> l : LISTS) for (Style s : l) if (s.name.equals(name)) return s;
		return ALL.get(0);
	}

	/** Name vom Design; bei Zufall irgendeins (bei Raids, Bits und Followern eins der passenden), aber nicht zweimal dasselbe. */
	public static String pick(String want, String last, int group) {
		if (!want.equals(SubAlarm.RANDOM)) return want;
		String n;
		List<Style> l = own(group);
		do n = l.get(RND.nextInt(l.size())).name;
		while (n.equals(last));
		return n;
	}

	static List<Style> own(int group) {
		return group == 1 ? RAID : group == 2 ? BITS : group == 3 ? FOLLOW : ALL;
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
		if (!cfg.saOwn && BITS.contains(st) && alert.kind() == SubAlarm.BITS) {
			// Farbe je nach Menge, wie man es von Twitch kennt
			int n = alert.count();
			a = 0xFF000000 | (n >= 10000 ? 0xFF4A5A : n >= 5000 ? 0x4A8CFF : n >= 1000 ? 0x2EE0C0 : n >= 100 ? 0xB45CFF : 0xA8B0C4);
			b = Ui.lerp(a, 0xFFFFFFFF, 0.65f);
			dark = Ui.lerp(a, 0xFF000000, 0.86f);
		}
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
			case BAND, CINEMA, SPLIT, SCROLL, TERMINAL, RUSH, ALARM, METEOR, GEMS, PULSE, DOOR -> {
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
			case RUSH -> rush();
			case SHIP -> ship();
			case ALARM -> alarm(soft * out);
			case RADAR -> radar();
			case SIEGE -> siege();
			case METEOR -> meteor();
			case GEMS -> gems();
			case CRYSTAL -> crystal();
			case COUNTER -> counter();
			case PULSE -> pulse(soft * out);
			case DOOR -> door();
		}
		c.getMatrices().popMatrix();
	}

	// ------------------------------------------------------------ Texte
	static String title(Alert x) {
		int g = SubAlarm.group(x.kind());
		String own = (g == 0 ? Config.get().saTitle : SubAlarm.extra(g).title).strip();
		if (g > 0) return own.isEmpty() ? Lang.t(g == 1 ? "RAID!" : g == 2 ? "BITS!" : "NEUER FOLLOWER!") : own;
		if (x.kind() == SubAlarm.GIFTS) return Lang.t("SUB-GESCHENKE!");
		if (x.kind() == SubAlarm.GIFT) return Lang.t("SUB GESCHENKT!");
		return own.isEmpty() ? Lang.t(x.kind() == SubAlarm.AGAIN ? "WIEDER DABEI!" : "NEUER SUB!") : own;
	}

	static String detail(Alert x) {
		String s = switch (x.kind()) {
			case SubAlarm.AGAIN -> Lang.t("schon %s Monate dabei").formatted(x.count());
			case SubAlarm.GIFT -> Lang.t("geschenkt von %s").formatted(x.from());
			case SubAlarm.GIFTS -> x.count() == 1 ? Lang.t("verschenkt einen Sub") : Lang.t("verschenkt %s Subs").formatted(x.count());
			case SubAlarm.RAID -> x.count() == 1 ? Lang.t("bringt einen Zuschauer mit") : Lang.t("bringt %s Leute mit").formatted(dots(x.count()));
			case SubAlarm.BITS -> Lang.t("schenkt %s Bits").formatted(dots(x.count()));
			case SubAlarm.FOLLOW -> Lang.t("Schön, dass du da bist");
			default -> Lang.t("Danke für deinen Support");
		};
		return s + (x.tier() > 1 ? " · " + Lang.t("Stufe") + " " + x.tier() : x.prime() ? " · Prime" : "");
	}

	/** 12500 wird zu 12.500. */
	static String dots(int n) {
		return String.format(java.util.Locale.GERMANY, "%,d", n);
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

	// ------------------------------------------------------------ Raids
	/** Zahl, die hochzählt. */
	private static int up(float from, float dur) {
		float k = Math.min(1, Math.max(0, (t - from) / dur));
		return Math.round(al0.count() * (1 - (1 - k) * (1 - k) * (1 - k)));
	}

	private static void quad(Quads q, int col, float ax, float ay, float bx, float by, float cx, float cy, float dx, float dy) {
		q.free(ax, ay, .5f, .5f, col, bx, by, .5f, .5f, col, cx, cy, .5f, .5f, col, dx, dy, .5f, .5f, col);
	}

	/** Arm oder Bein: hängt am Punkt (x, y) und schwingt um den Winkel. */
	private static void limb(Quads q, float x, float y, float w, float len, float ang, int col) {
		turn(q, x - sin(ang) * len / 2, y + (float) Math.cos(ang) * len / 2, w, len, ang, .5f, .5f, col);
	}

	/** Großer Name mit farbiger Kontur. */
	private static void loud(String s, float x, float y, float sc, float max) {
		for (int i = 0; i < 8; i++) text(s, x + 1.5f * sin(i * Math.PI / 4), y + 1.5f * sin(i * Math.PI / 4 + 1.57), sc, max, Ui.lerp(a, 0xFF000000, 0.25f), 0, false);
		text(s, x, y, sc, max, 0xFFFFFFFF, 0, false);
	}

	/** Eine ganze Menge läuft durchs Bild, je mehr Leute, desto voller. */
	private static void rush() {
		float w = Math.min(hw, 270), in = Math.min(1, t / 0.9f);
		glow(0, 46, w * 2.1f, 120, Ui.alpha(a, 0xB0));
		glow(0, -18, 330, 110, Ui.alpha(dark, 0xE8));
		int n = Math.max(12, Math.min(44, 12 + al0.count() / 4));
		Quads q = new Quads(c, Ui.CIRCLE), g = new Quads(c, Ui.GLOW);
		for (int row = 0; row < 3; row++) {
			float s = 0.95f + row * 0.28f, y = 54 + row * 9, gap = 2 * w / Math.max(4, n / 3f);
			for (int i = 0; i < Math.max(4, n / 3); i++) {
				float x = frac((i + 0.35f * r(i, row)) / Math.max(4, n / 3) + t * (0.13f + 0.035f * row) + row * 0.3f) * 2 * w - w - (1 - in) * w * 1.4f;
				float edge = Math.min(1, (w - Math.abs(x)) / 46f);
				if (edge <= 0) continue;
				float ph = t * (10 + 2 * r(i, row + 3)) + i * 1.9f, hop = Math.abs(sin(ph)) * 2.2f * s, yy = y - hop;
				int col = f(Ui.lerp(Ui.lerp(a, 0xFF000000, 0.55f), 0xFF0A0608, row * 0.48f), edge), skin = f(Ui.lerp(Ui.lerp(a, 0xFF000000, 0.35f), 0xFF140A0C, row * 0.45f), edge);
				limb(q, x, yy - 12 * s, 4 * s, 12 * s, 0.85f * sin(ph), col);
				limb(q, x, yy - 12 * s, 4 * s, 12 * s, -0.85f * sin(ph), col);
				limb(q, x + 1.5f * s, yy - 23 * s, 3.4f * s, 11 * s, -0.9f * sin(ph), skin);
				turn(q, x + 1.2f * s, yy - 17.5f * s, 5.6f * s, 12 * s, 0.16f, .5f, .5f, col);
				turn(q, x + 3 * s, yy - 27.5f * s, 8 * s, 8 * s, 0.06f, .5f, .5f, skin);
				boolean flag = (i + row) % 5 == 0, torch = (i + row) % 5 == 2;
				if (flag) {
					float px = x + 7 * s, top = yy - 43 * s;
					limb(q, px, top, 1.3f * s, 27 * s, 0.05f, col);
					for (int j = 0; j < 5; j++) {
						float x0 = px - j * 4 * s, x1 = x0 - 4 * s, y0 = 1.6f * s * sin(t * 9 + j) * j / 4, y1 = 1.6f * s * sin(t * 9 + j + 1) * (j + 1) / 4;
						quad(q, f(Ui.lerp(a, 0xFF000000, 0.12f + 0.10f * (j % 2)), edge), x0, top + y0, x0, top + 13 * s + y0, x1, top + 12 * s + y1, x1, top + 1 * s + y1);
					}
				} else if (torch) {
					limb(q, x + 6 * s, yy - 30 * s, 1.6f * s, 12 * s, -0.25f, col);
					float fl = 1 + 0.25f * sin(t * 23 + i);
					turn(g, x + 7 * s, yy - 33 * s, 26 * s * fl, 26 * s * fl, 0, 0, 1, f(a, edge * 0.8f));
					turn(g, x + 7 * s, yy - 33 * s, 9 * s * fl, 12 * s * fl, 0, 0, 1, f(0xFFFFF0B0, edge));
				} else limb(q, x + 1.5f * s, yy - 23 * s, 3.4f * s, 11 * s, 0.9f * sin(ph), skin);
			}
		}
		q.draw();
		g.draw();
		// Staub an den Füßen
		Quads d = new Quads(c, Ui.GLOW);
		for (int i = 0; i < 34; i++) {
			float p = frac(t * 0.8f + r(i, 5)), x = (2 * r(i, 6) - 1) * w * 0.92f - 30 * p, z = 20 + 30 * p;
			turn(d, x, 72 - 9 * p, z, z * 0.6f, 0, 0, 1, f(Ui.lerp(a, 0xFFE8D0B8, 0.55f), 0.30f * (1 - p) * in));
		}
		d.draw();
		mid(T(), 0, -58, 1.7f, 240, b);
		loud(al0.name(), 0, -30, 3.3f, 270);
		mid(al0.kind() == SubAlarm.RAID ? Lang.t("bringt %s Leute mit").formatted(dots(up(0.5f, 1.4f))) : D(), 0, -5, 1.25f, 250, 0xFFFFFFFF);
	}

	private static void ship() {
		glow(0, 0, 350, 200, Ui.alpha(a, 0x50));
		box(-140, -66, 280, 132, 10, Ui.lerp(b, 0xFF000000, 0.35f), Ui.lerp(b, 0xFF000000, 0.6f));
		box(-138, -64, 276, 128, 8, Ui.lerp(dark, 0xFF000000, 0.35f), Ui.lerp(dark, 0xFF5A86B8, 0.45f));
		Quads st = new Quads(c, Ui.GLOW);
		for (int i = 0; i < 34; i++) turn(st, -132 + 264 * r(i, 1), -60 + 62 * r(i, 2), 4, 4, 0, 0, 1, f(0xFFFFFFFF, 0.35f + 0.45f * sin(t * 2 + i * 3) * sin(t + i)));
		st.draw();
		glow(-112, -42, 70, 70, 0x90E8F0FF);
		tex(Ui.CIRCLE, -112, -42, 22, 22, 0, 0xFFF4F0DC);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(-68 - 90 * (float) Math.pow(1 - Math.min(1, t / 1.6f), 3) * 0.4f, 22 + 2.2f * sin(t * 1.7));
		c.getMatrices().rotate(0.045f * sin(t * 1.7 + 1));
		Quads q = new Quads(c, Ui.CIRCLE);
		int wood = f(0xFF4A2A16), lite = f(0xFF7A4A28), dk = f(0xFF2A160C);
		quad(q, dk, -1.5f, -66, -1.5f, 6, 1.5f, 6, 1.5f, -66);
		quad(q, dk, -36, -60, -36, -57, 36, -57, 36, -60);
		// Segel bläht sich: acht Streifen, unten breiter
		for (int i = 0; i < 8; i++) {
			float x0 = -34 + i * 8.5f, x1 = x0 + 8.5f, k0 = 1.12f, bulge = 3 * sin(t * 1.3), y0 = -13 + 5 * sin((i) * Math.PI / 8) + bulge * 0.4f, y1 = -13 + 5 * sin((i + 1) * Math.PI / 8) + bulge * 0.4f;
			int top = f(i % 2 == 0 ? a : b), bot = f(Ui.lerp(i % 2 == 0 ? a : b, 0xFF000000, 0.28f));
			q.free(x0, -57, .5f, .5f, top, x0 * k0, y0, .5f, .5f, bot, x1 * k0, y1, .5f, .5f, bot, x1, -57, .5f, .5f, top);
		}
		// Rumpf mit hochgezogenen Enden
		for (int i = -1; i <= 1; i += 2) {
			quad(q, wood, i * 42, 4, i * 32, 25, i * 52, 15, i * 58, -2);
			quad(q, wood, i * 58, -2, i * 52, 15, i * 63, 0, i * 64, -14);
			quad(q, wood, i * 64, -14, i * 58, -2, i * 63, 0, i * 69, -22);
		}
		quad(q, lite, 64, -14, 60, -25, 72, -30, 70, -19);
		quad(q, lite, 70, -28, 70, -20, 80, -19, 79, -24);
		quad(q, lite, -64, -14, -60, -24, -66, -32, -70, -22);
		quad(q, wood, -44, 4, -34, 26, 34, 26, 44, 4);
		quad(q, lite, -46, 3, -44, 7, 44, 7, 46, 3);
		quad(q, dk, -40, 14, -39, 15.4f, 39, 15.4f, 40, 14);
		for (int i = 0; i < 6; i++) {
			float x = -30 + i * 12, sw = 0.5f * sin(t * 2.6);
			limb(q, x, 12, 1.5f, 22, 0.45f + sw, lite);
		}
		q.draw();
		for (int i = 0; i < 6; i++) {
			float x = -32 + i * 12.8f;
			tex(Ui.CIRCLE, x, 7, 13, 13, 0, dark);
			tex(Ui.CIRCLE, x, 7, 11.5f, 11.5f, 0, i % 2 == 0 ? a : b);
			tex(Ui.CIRCLE, x, 7, 4, 4, 0, 0xFFD8D8E0);
		}
		head(0, -37, 24);
		c.getMatrices().popMatrix();
		// drei Wellen hintereinander
		for (int l = 0; l < 3; l++) {
			Quads s = new Quads(c, Ui.CIRCLE);
			int top = f(Ui.alpha(Ui.lerp(Ui.lerp(dark, 0xFF3A7AB8, 0.75f), 0xFFFFFFFF, 0.10f - l * 0.03f), 0xF0)), bot = f(Ui.lerp(dark, 0xFF0A1830, 0.5f)), foam = f(0xB0DCEEFF);
			for (int i = 0; i < 46; i++) {
				float x0 = -138 + i * 6, x1 = x0 + 6, y0 = wave(x0, l), y1 = wave(x1, l);
				s.free(x0, y0, .5f, .5f, top, x0, 58, .5f, .5f, bot, x1, 58, .5f, .5f, bot, x1, y1, .5f, .5f, top);
				s.free(x0, y0, .5f, .5f, foam, x0, y0 + 1.3f, .5f, .5f, foam, x1, y1 + 1.3f, .5f, .5f, foam, x1, y1, .5f, .5f, foam);
			}
			s.draw();
		}
		box(-138, 56, 276, 8, 4, Ui.lerp(dark, 0xFF0A1830, 0.5f), Ui.lerp(dark, 0xFF0A1830, 0.5f));
		mid(T(), 66, -44, 1.6f, 130, b);
		mid(al0.name(), 66, -17, 2.4f, 134, 0xFFFFFFFF);
		mid(D(), 66, 6, 1.05f, 134, Ui.lerp(b, 0xFFFFFFFF, 0.4f));
	}

	private static float wave(float x, int l) {
		return 30 + l * 9 + 3.2f * sin(x * 0.055 + t * (1.5 + l * 0.5) + l * 2) + 1.4f * sin(x * 0.13 - t * 1.9 + l);
	}

	private static void alarm(float k) {
		float h = 84 * k, puls = 0.5f + 0.5f * sin(t * 6.5);
		glow(0, 0, hw * 2.4f, 190, Ui.alpha(a, Math.round(0x50 + 0x70 * puls)));
		fill(-hw, -h / 2, hw * 2, h, Ui.alpha(Ui.lerp(dark, a, 0.10f + 0.22f * puls), 0xF0), Ui.alpha(dark, 0xF0));
		// Warnstreifen laufen oben nach links, unten nach rechts
		Quads q = new Quads(c, Ui.CIRCLE);
		for (int i = -1; i <= 1; i += 2) {
			float y0 = i < 0 ? -h / 2 : h / 2 - 9 * k, y1 = y0 + 9 * k, off = frac(t * 0.9f) * 20 * i;
			quad(q, f(0xFF0C0A0A), -hw, y0, -hw, y1, hw, y1, hw, y0);
			for (float x = -hw - 20 + off; x < hw + 20; x += 20) quad(q, f(b), x + 6, y0, x, y1, x + 10, y1, x + 16, y0);
		}
		q.draw();
		if (k < 0.5f) return;
		float x = Math.min(hw - 30, 168);
		for (int i = -1; i <= 1; i += 2) {
			float spin = t * 5.2f + (i < 0 ? 0 : 1.57f), z = Math.abs(sin(spin));
			glow(i * x, -4, 130 * z + 30, 74, Ui.alpha(a, Math.round(0xE0 * z)));
			glow(i * x + 36 * sin(spin), -4, 90, 24, Ui.alpha(0xFFFFFF, Math.round(0x60 * z)));
			box(i * x - 13, 9, 26, 7, 2, 0xFF5A5E68, 0xFF26282E);
			box(i * x - 10, -14, 20, 24, 9, Ui.lerp(a, 0xFFFFFFFF, 0.35f * z), Ui.lerp(a, 0xFF000000, 0.35f));
			box(i * x - 2.5f + 6 * sin(spin), -9, 5, 15, 2.5f, Ui.alpha(0xFFFFFF, Math.round(0xE0 * Math.max(0.15f, (float) Math.cos(spin)))), Ui.alpha(b, 0x90));
		}
		mid(T(), 0, -22, 1.5f, 230, b);
		mid(al0.name(), 0, 1, 2.9f, 250, 0xFFFFFFFF);
		mid(D(), 0, 23, 1.1f, 240, 0xFFFFE6E6);
	}

	private static void ring(Quads q, float cx, float cy, float rad, float w, int col) {
		for (int i = 0; i < 48; i++) {
			double w0 = i * Math.PI / 24, w1 = (i + 1) * Math.PI / 24;
			float c0 = (float) Math.cos(w0), s0 = sin(w0), c1 = (float) Math.cos(w1), s1 = sin(w1);
			quad(q, col, cx + c0 * rad, cy + s0 * rad, cx + c0 * (rad - w), cy + s0 * (rad - w), cx + c1 * (rad - w), cy + s1 * (rad - w), cx + c1 * rad, cy + s1 * rad);
		}
	}

	private static void radar() {
		glow(0, 0, 360, 190, Ui.alpha(a, 0x60));
		box(-142, -63, 284, 126, 12, Ui.lerp(a, 0xFF000000, 0.35f), Ui.lerp(a, 0xFF000000, 0.7f));
		box(-140, -61, 280, 122, 10, Ui.lerp(dark, a, 0.10f), dark);
		float cx = -80, rad = 53, turn = t * 2.4f;
		tex(Ui.CIRCLE, cx, 0, rad * 2 + 5, rad * 2 + 5, 0, Ui.lerp(a, 0xFF000000, 0.4f));
		tex(Ui.CIRCLE, cx, 0, rad * 2, rad * 2, 0, Ui.lerp(dark, 0xFF000000, 0.35f));
		Quads q = new Quads(c, Ui.CIRCLE);
		for (int i = 1; i < 4; i++) ring(q, cx, 0, rad * i / 3.05f, 0.9f, f(a, 0.4f));
		quad(q, f(a, 0.3f), cx - rad, -0.4f, cx - rad, 0.4f, cx + rad, 0.4f, cx + rad, -0.4f);
		quad(q, f(a, 0.3f), cx - 0.4f, -rad, cx - 0.4f, rad, cx + 0.4f, rad, cx + 0.4f, -rad);
		for (int i = 0; i < 40; i++) {
			float w0 = turn - i * 0.035f, w1 = w0 - 0.036f;
			quad(q, f(a, 0.55f * (1 - i / 40f) * (1 - i / 40f)), cx, 0, cx + rad * (float) Math.cos(w0), rad * sin(w0), cx + rad * (float) Math.cos(w1), rad * sin(w1), cx, 0);
		}
		q.draw();
		Quads g = new Quads(c, Ui.GLOW);
		int n = Math.max(3, Math.min(30, al0.count()));
		for (int i = 0; i < n; i++) {
			float ang = r(i, 1) * 6.283f, d = rad * Math.max(0.30f, 0.95f - 0.11f * t * (0.6f + 0.8f * r(i, 2))) * (0.75f + 0.25f * r(i, 3)), behind = frac((turn - ang) / 6.2832f), k = Math.max(0.12f, 1 - behind * 1.3f);
			float x = cx + d * (float) Math.cos(ang), y = d * sin(ang);
			turn(g, x, y, 11, 11, 0, 0, 1, f(a, k));
			turn(g, x, y, 4.5f, 4.5f, 0, 0, 1, f(0xFFFFFFFF, k));
		}
		g.draw();
		head(cx, 0, 22);
		if (frac(t * 1.5f) < 0.7f) left("● " + T(), -14, -44, 1.35f, 148, a);
		left(al0.name(), -14, -20, 2.3f, 148, 0xFFFFFFFF);
		left(D(), -14, -1, 0.95f, 148, b);
		fill(-14, 10, 146, 0.8f, Ui.alpha(a, 0x80), Ui.alpha(a, 0x20));
		left(dots(up(0.4f, 2f)), -14, 31, 3.2f, 90, a);
		text(Lang.t("Kontakte"), 132 - tr.getWidth(Lang.t("Kontakte")) * 0.9f, 42, 0.9f, 60, Ui.alpha(b, 0xB0), 1, false);
	}

	private static void siege() {
		glow(0, 0, 350, 170, Ui.alpha(dark, 0xE0));
		glow(0, 6, 300, 90, Ui.alpha(a, 0x90));
		// zwei Banner wehen an den Seiten
		for (int s = -1; s <= 1; s += 2) {
			float bx = s * 122;
			Quads q = new Quads(c, Ui.CIRCLE);
			quad(q, f(0xFF6A4A2A), bx - 24, -58, bx - 24, -54, bx + 24, -54, bx + 24, -58);
			for (int i = 0; i < 14; i++) {
				float y0 = -55 + i * 7, y1 = y0 + 7, x0 = bx + i * 0.32f * sin(t * 2.4 - i * 0.45 + s), x1 = bx + (i + 1) * 0.32f * sin(t * 2.4 - (i + 1) * 0.45 + s), sh = 0.15f + 0.14f * sin(t * 2.4 - i * 0.45 + s + 1.2);
				int base = f(Ui.lerp(a, 0xFF000000, Math.max(0, sh))), trim = f(Ui.lerp(b, 0xFF000000, Math.max(0, sh)));
				quad(q, base, x0 - 20, y0, x1 - 20, y1, x1 + 20, y1, x0 + 20, y0);
				quad(q, trim, x0 - 20, y0, x1 - 20, y1, x1 - 16.5f, y1, x0 - 16.5f, y0);
				quad(q, trim, x0 + 16.5f, y0, x1 + 16.5f, y1, x1 + 20, y1, x0 + 20, y0);
				if (i == 13) for (int j = 0; j < 4; j++) quad(q, base, x1 - 20 + j * 10, y1, x1 - 15 + j * 10, y1 + 8, x1 - 15 + j * 10, y1 + 8, x1 - 10 + j * 10, y1);
			}
			q.draw();
			float mx = bx + 2 * sin(t * 2.4 - 3 + s);
			if (s < 0) head(mx, -14, 25);
			else item(mx, -14, 1.9f);
		}
		mid(T(), 0, -48, 1.5f, 190, b);
		mid(al0.name(), 0, -22, 2.7f, 194, 0xFFFFFFFF);
		float k = Math.min(1, Math.max(0, (t - 0.3f) / 1.5f));
		k = 1 - (1 - k) * (1 - k);
		box(-94, 1, 188, 13, 3, 0xFF000000, 0xFF000000);
		box(-92, 3, 184, 9, 2, Ui.lerp(a, 0xFF000000, 0.75f), Ui.lerp(a, 0xFF000000, 0.6f));
		if (k > 0.03f) {
			box(-92, 3, 184 * k, 9, 2, Ui.lerp(a, 0xFFFFFFFF, 0.3f), a);
			glow(-92 + 184 * k, 7.5f, 28, 24, 0xC0FFFFFF);
		}
		for (int i = 1; i < 10; i++) fill(-92 + i * 18.4f, 3, 1, 9, 0x90000000, 0x90000000);
		if (al0.kind() == SubAlarm.RAID) {
			mid(Lang.t("%s Leute").formatted(dots(up(0.3f, 1.5f))), 0, 34, 2.2f, 190, Ui.lerp(a, 0xFFFFFFFF, 0.55f));
		} else mid(D(), 0, 30, 1.1f, 190, Ui.lerp(b, 0xFFFFFFFF, 0.4f));
	}

	private static void meteor() {
		float hit = 0.75f, k = t / hit;
		if (k < 1) {
			// Anflug von rechts oben, mit Schweif
			float x = 210 * (1 - k), y = 20 - 150 * (1 - k);
			Quads q = new Quads(c, Ui.GLOW);
			for (int i = 22; i >= 0; i--) turn(q, x + i * 9, y - i * 6.4f, 46 - i * 1.5f, 46 - i * 1.5f, 0, 0, 1, f(i < 5 ? b : a, (1 - i / 23f) * 0.9f));
			turn(q, x, y, 130, 130, 0, 0, 1, f(a, 0.7f));
			q.draw();
			rock(x, y, 13, t * 7);
			return;
		}
		float s = t - hit, quick = Math.min(1, s / 0.9f), ease = 1 - (1 - quick) * (1 - quick);
		glow(0, 20, 340, 190, Ui.alpha(dark, 0xC8));
		glow(0, 36, 330, 90, Ui.alpha(a, Math.round(0xB0 + 0x30 * sin(t * 7))));
		Quads q = new Quads(c, Ui.CIRCLE);
		if (quick < 1) for (int i = 0; i < 2; i++) {
			float rr = (i == 0 ? 210 : 140) * ease;
			for (int j = 0; j < 48; j++) {
				double w0 = j * Math.PI / 24, w1 = (j + 1) * Math.PI / 24;
				float e = rr - 12 * (1 - quick);
				quad(q, f(i == 0 ? b : a, (1 - quick) * 0.9f), rr * (float) Math.cos(w0), 30 + rr * 0.34f * sin(w0), e * (float) Math.cos(w0), 30 + e * 0.34f * sin(w0), e * (float) Math.cos(w1), 30 + e * 0.34f * sin(w1), rr * (float) Math.cos(w1), 30 + rr * 0.34f * sin(w1));
			}
		}
		// aufgerissener Boden mit glühenden Rissen
		for (int i = 0; i < 16; i++) {
			float ang = i * 0.3927f + 0.2f * r(i, 1), len = (60 + 75 * r(i, 2)) * ease, x1 = len * (float) Math.cos(ang), y1 = 38 + len * 0.28f * sin(ang);
			quad(q, f(Ui.lerp(a, b, 0.5f + 0.5f * sin(t * 4 + i)), 0.9f), 0, 35, 0, 41, x1, y1 + 0.5f, x1, y1);
		}
		for (int i = 0; i < 26; i++) {
			float p = s * (0.8f + 0.5f * r(i, 3)), vx = (2 * r(i, 4) - 1) * 170, y = 30 - (90 + 90 * r(i, 5)) * p + 150 * p * p, z = 3 + 6 * r(i, 6);
			if (y < 60 && p < 1.4f) turn(q, vx * p, y, z, z, p * 9 + i, .5f, .5f, f(i % 3 == 0 ? a : Ui.lerp(a, 0xFF1A1214, 0.85f)));
		}
		q.draw();
		drift(Ui.GLOW, 40, -1, 7, 7, 0.3f, false, false, a, b);
		if (s < 0.35f) glow(0, 10, 700, 400, Ui.alpha(0xFFFFFF, Math.round(0xF0 * (1 - s / 0.35f))));
		float pop = back(Math.min(1, Math.max(0, (s - 0.12f) / 0.45f)));
		if (pop <= 0.02f) return;
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(pop, pop);
		mid(T(), 0, -50, 1.7f, 240, b);
		loud(al0.name(), 0, -20, 3.5f, 270);
		mid(D(), 0, 8, 1.25f, 250, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		head(0, 40 + 1.5f * sin(t * 2), 28);
	}

	private static void rock(float x, float y, float s, float ang) {
		Quads q = new Quads(c, Ui.CIRCLE);
		for (int i = 0; i < 3; i++) turn(q, x, y, s * 2 - i * 5, s * 2 - i * 5, ang + i * 0.6f, .5f, .5f, f(i == 0 ? 0xFF2A1612 : i == 1 ? Ui.lerp(a, 0xFF2A1612, 0.55f) : Ui.lerp(a, 0xFF2A1612, 0.2f)));
		q.draw();
	}

	// ------------------------------------------------------------ Bits
	/** Geschliffener Kristall; spin dreht ihn um die eigene Achse. */
	private static void gem(Quads q, float x, float y, float s, double spin, float k) {
		int lite = f(Ui.lerp(a, 0xFFFFFFFF, 0.72f), k), half = f(Ui.lerp(a, 0xFFFFFFFF, 0.28f), k), full = f(a, k), deep = f(Ui.lerp(a, 0xFF000000, 0.42f), k);
		float e = 0.78f * s, m = e * 0.55f * sin(spin), t0 = y - 1.2f * s, t1 = y - 0.42f * s, lo = y + 1.25f * s, mid = y - 0.22f * s;
		// links und rechts der Kante je zwei Flächen, oben hell und unten dunkel
		quad(q, half, x + m * 0.3f, t0, x - e, t1, x + m, mid, x + m * 0.3f, t0);
		quad(q, lite, x + m * 0.3f, t0, x + m, mid, x + e, t1, x + m * 0.3f, t0);
		quad(q, full, x - e, t1, x, lo, x + m, mid, x - e, t1);
		quad(q, deep, x + m, mid, x, lo, x + e, t1, x + m, mid);
		quad(q, f(0xFFFFFFFF, k * 0.55f), x - e * 0.86f, t1 + 0.02f * s, x - e * 0.55f, y + 0.25f * s, x - e * 0.46f, y + 0.18f * s, x - e * 0.66f, t1 - 0.02f * s);
	}

	private static void gems() {
		float w = Math.min(hw, 215), h = Math.min(hh, 92), in = Math.min(1, t / 0.5f);
		glow(0, 0, 350, 170, Ui.alpha(dark, 0xD8));
		glow(0, 0, 320, 110, Ui.alpha(a, 0x90));
		int n = Math.max(18, Math.min(60, 18 + al0.count() / 60));
		Quads g = new Quads(c, Ui.GLOW), q = new Quads(c, Ui.CIRCLE);
		for (int i = 0; i < n; i++) {
			float p = frac(t * (0.26f + 0.2f * r(i, 1)) + r(i, 2)), x = (2 * r(i, 3) - 1) * w, y = -h + 2 * h * p, s = 4 + 7 * r(i, 4), k = Math.min(1, Math.min(p, 1 - p) * 7) * (Math.abs(x) < 120 && Math.abs(y) < 44 ? 0.35f : 1);
			turn(g, x, y, s * 4, s * 4, 0, 0, 1, f(a, k * 0.45f));
			gem(q, x, y, s, t * (1.5 + 2 * r(i, 5)) + i, k);
		}
		g.draw();
		q.draw();
		float pop = back(in), beat = 1 + 0.03f * sin(t * 4);
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(Math.max(0.02f, pop), Math.max(0.02f, pop));
		glow(0, -50, 90, 90, Ui.alpha(a, 0xC0));
		Quads big = new Quads(c, Ui.CIRCLE);
		gem(big, 0, -50, 17 * beat, t * 1.6, 1);
		big.draw();
		loud(al0.name(), 0, -8, 3.1f, 260);
		mid(al0.kind() == SubAlarm.BITS ? Lang.t("%s Bits").formatted(dots(up(0.3f, 1.3f))) : T(), 0, 22, 2.1f, 240, Ui.lerp(a, 0xFFFFFFFF, 0.25f));
		mid(al0.kind() == SubAlarm.BITS ? T() : D(), 0, 44, 1.1f, 240, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
	}

	private static void crystal() {
		tex(Ui.RAYS, 0, -18, 250, 250, t * 0.22f, Ui.alpha(a, 0x90));
		tex(Ui.RAYS, 0, -18, 200, 200, -t * 0.16f, Ui.alpha(b, 0x60));
		glow(0, -18, 190, 190, Ui.alpha(a, 0xC0));
		float y = -16 + 2.5f * sin(t * 1.8);
		Quads q = new Quads(c, Ui.CIRCLE);
		for (int i = 0; i < 8; i++) {
			double w = t * 0.9 + i * 0.7854;
			if (sin(w) < 0) gem(q, 84 * (float) Math.cos(w), y + 16 * sin(w), 7, t * 2 + i, 0.75f);
		}
		gem(q, 0, y, 48, t * 0.9, 1);
		for (int i = 0; i < 8; i++) {
			double w = t * 0.9 + i * 0.7854;
			if (sin(w) >= 0) gem(q, 84 * (float) Math.cos(w), y + 16 * sin(w), 9, t * 2 + i, 1);
		}
		q.draw();
		box(-15, y - 19, 30, 30, 5, Ui.alpha(dark, 0x90), Ui.alpha(dark, 0x90));
		head(0, y - 4, 26);
		box(-122, 40, 244, 36, 12, Ui.alpha(dark, 0xEC), Ui.alpha(dark, 0xEC));
		box(-122, 40, 244, 1.6f, 0.8f, a, a);
		mid(al0.name(), 0, 53, 2.1f, 232, 0xFFFFFFFF);
		mid(T() + "  " + D(), 0, 68, 1f, 232, b);
	}

	private static void counter() {
		glow(0, 0, 350, 170, Ui.alpha(a, 0x80));
		box(-140, -60, 280, 120, 12, Ui.lerp(a, 0xFFFFFFFF, 0.2f), Ui.lerp(a, 0xFF000000, 0.5f));
		box(-138, -58, 276, 116, 10, Ui.lerp(dark, a, 0.18f), dark);
		head(-112, -36, 30);
		left(al0.name(), -90, -42, 1.9f, 216, 0xFFFFFFFF);
		left(T(), -90, -26, 1f, 216, b);
		String s = String.valueOf(al0.count());
		int n = s.length(), now = up(0.3f, 1.8f);
		String v = String.format("%0" + n + "d", now);
		float w = Math.min(34, 250f / n), x = -w * n / 2;
		for (int i = 0; i < n; i++) {
			box(x + i * w + 1.5f, -14, w - 3, 46, 4, 0xFF08080C, 0xFF1C1C26);
			box(x + i * w + 2.5f, -13, w - 5, 21, 3, Ui.lerp(a, 0xFF000000, 0.55f), Ui.lerp(a, 0xFF000000, 0.35f));
			box(x + i * w + 2.5f, 9, w - 5, 22, 3, Ui.lerp(a, 0xFF000000, 0.45f), Ui.lerp(a, 0xFF000000, 0.7f));
			boolean run = now < al0.count() && i == n - 1;
			text(v.substring(i, i + 1), x + (i + 0.5f) * w + 0.5f, 9.5f + (run ? 3 * sin(t * 40) : 0), 4f, w - 9, 0xFFFFFFFF, 0, true);
			fill(x + i * w + 2, 8, w - 4, 1.2f, 0xC0000000, 0xC0000000);
		}
		if (t > 2.1f && t < 2.7f) glow(0, 9, 330, 110, Ui.alpha(0xFFFFFF, Math.round(0xA0 * (2.7f - t) / 0.6f)));
		mid(D(), 0, 45, 1.1f, 250, b);
	}

	// ------------------------------------------------------------ Follower
	/** Ausschlag vom Herzschlag an der Stelle u (0 bis 1 in einem Schlag). */
	private static float beat(float u) {
		u = frac(u) * 10;
		return u < 4 ? 0 : u < 4.4f ? (u - 4) * 12 : u < 4.8f ? 4.8f - 52 * (u - 4.4f) : u < 5.3f ? -16 + 92 * (u - 4.8f) : u < 5.8f ? 30 - 80 * (u - 5.3f) : u < 6.1f ? -10 + 33 * (u - 5.8f) : u < 7.4f ? -5 * sin((u - 6.1f) / 1.3f * Math.PI) : 0;
	}

	private static void pulse(float k) {
		float h = 78 * k, w = Math.min(hw, 250), p = frac(t * 1.1f), b0 = p < 0.15f ? p / 0.15f : Math.max(0, 1 - (p - 0.15f) / 0.4f);
		glow(0, 0, w * 2.2f, 150, Ui.alpha(a, 0x70));
		side(-w, -h / 2, w, h, Ui.alpha(dark, 0), Ui.alpha(dark, 0xF2));
		side(0, -h / 2, w, h, Ui.alpha(dark, 0xF2), Ui.alpha(dark, 0));
		if (k < 0.4f) return;
		float front = frac(t * 0.42f), yl = 24;
		Quads q = new Quads(c, Ui.CIRCLE), g = new Quads(c, Ui.GLOW);
		for (int i = 0; i < 150; i++) {
			float u0 = i / 150f, u1 = (i + 1) / 150f, x0 = -w + 2 * w * u0, x1 = -w + 2 * w * u1, y0 = yl - 0.62f * beat(u0 * 4), y1 = yl - 0.62f * beat(u1 * 4), age = frac(front - u0), e = Math.min(1, (w - Math.abs(x0)) / 60) * Math.max(0.10f, 1 - age * 1.15f);
			quad(q, f(a, e), x0, y0 - 1, x0, y0 + 1, x1, y1 + 1, x1, y1 - 1);
			turn(g, x0, y0, 12, 12, 0, 0, 1, f(a, e * 0.35f));
		}
		g.draw();
		q.draw();
		float fx = -w + 2 * w * front, fy = yl - 0.62f * beat(front * 4);
		if (Math.abs(fx) < w - 30) glow(fx, fy, 22, 22, 0xFFFFFFFF);
		float nw = Math.min(190, tr.getWidth(al0.name()) * 2.5f), hx = -nw / 2 - 30, z = 36 * (1 + 0.16f * b0);
		glow(hx, -9, 70 + 26 * b0, 70 + 26 * b0, Ui.alpha(a, 0xB0));
		tex(Ui.HEART, hx, -9, z, z, 0, a);
		head(hx, -11, 14);
		mid(T(), 0, -28, 1.2f, 220, b);
		mid(al0.name(), 0, -8, 2.5f, 190, 0xFFFFFFFF);
		if (k > 0.9f) mid(D(), 0, 46, 1f, 220, 0xFFFFFFFF);
	}

	private static void door() {
		float in = Math.min(1, t / 0.4f), o = Math.min(1, Math.max(0, (t - 0.45f) / 0.9f));
		o = 1 - (1 - o) * (1 - o) * (1 - o);
		glow(0, 0, 330, 190, Ui.alpha(dark, 0xD8));
		glow(0, -16, 230 * o + 40, 190, Ui.alpha(a, Math.round(0xC0 * o)));
		if (o > 0) tex(Ui.RAYS, 0, -18, 250 * o, 250 * o, t * 0.12f, Ui.alpha(b, 0x70));
		float w = 34, top = -72, bot = 26, y = (1 - in) * 20;
		box(-w - 6, top - 6 + y, w * 2 + 12, bot - top + 6, 4, 0xFF7A5430, 0xFF4A2E18);
		fill(-w, top + y, w * 2, bot - top, Ui.lerp(a, 0xFFFFFFFF, 0.85f), Ui.lerp(a, 0xFFFFFFFF, 0.25f));
		if (o > 0.3f) {
			glow(0, -18, 74, 80, 0xC0FFFFFF);
			head(0, -18 + 2 * sin(t * 2), 34);
		}
		// Licht fällt auf den Boden
		poly(-w, bot, Ui.alpha(b, Math.round(0xC0 * o)), -w - 70 * o, 46, Ui.alpha(a, 0), w + 70 * o, 46, Ui.alpha(a, 0), w, bot, Ui.alpha(b, Math.round(0xC0 * o)));
		for (int s = -1; s <= 1; s += 2) {
			// Flügel schwingt nach außen: wird schmal und am freien Rand größer
			float lx = s * w, fx = s * (w - w * (float) Math.cos(o * 1.9f)), e = 9 * sin(o * 1.9f);
			int c0 = 0xFF9A6A3A, c1 = Ui.lerp(0xFF6A4424, 0xFF000000, 0.35f * o);
			poly(lx, top + y, c1, lx, bot + y, c1, fx, bot + e + y, c0, fx, top - e * 0.6f + y, c0);
			for (int j = 0; j < 2; j++) {
				float ya = top + 9 + j * 46, yb = ya + 34, m0 = lx + (fx - lx) * 0.18f, m1 = lx + (fx - lx) * 0.82f;
				poly(m0, ya + y, 0x50000000, m0, yb + y, 0x50000000, m1, yb + e * 0.7f + y, 0x38000000, m1, ya + y, 0x38000000);
			}
		}
		mid(al0.name(), 0, 53, 2.4f, 250, 0xFFFFFFFF);
		mid(T() + "  " + D(), 0, 72, 1f, 260, b);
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
