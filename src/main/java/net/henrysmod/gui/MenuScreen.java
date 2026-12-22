package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

import java.util.List;
import java.util.function.Supplier;

/** Hauptmenü: drei Module nebeneinander, zwei Reihen auf einmal, der Rest kommt beim Scrollen. */
public class MenuScreen extends BaseScreen {
	private record Mod(String id, String name, String info, Item icon, int kind, Supplier<Screen> open) {}

	private final List<Mod> mods = List.of(new Mod[]{
		new Mod("textures", "Styles", "Neue Texturen für Crystals, Schwerter, Totems und mehr", Items.AMETHYST_CLUSTER, 0, () -> new StylesScreen(null)),
		new Mod("cosmetics", "Cosmetics", "Capes, Flügel, Hüte, Pets und Auren", Items.ELYTRA, 0, () -> new CosmeticsScreen(null)),
		new Mod("auction", "Auktion", "Spieler bieten mit /pay, die höchste Summe gewinnt", Items.GOLD_INGOT, 0, () -> new AuctionScreen(null)),
		new Mod("giveaway", "Giveaways", "Teilnehmer sammeln und den Gewinner auslosen", null, 1, () -> new GiveawayScreen(null)),
		new Mod("clean", "Clean Hit", "Sauberer Schlag nach vorne statt Schwung-Animation", Items.IRON_SWORD, 0, () -> new CleanHitScreen(null)),
		new Mod("effects", "Effects", "24 Effekte für Schlag, Mace und Kill", Items.NETHER_STAR, 0, () -> new EffectsScreen(null)),
		new Mod("lock", "Drop Protection", "Sperrt wichtige Items gegen Wegwerfen", null, 0, () -> new DropProtectionScreen(null)),
		new Mod("loot", "Dropped Loot", "Items am Boden mit Glanz und Lichtstrahl", Items.DIAMOND, 0, () -> new DroppedLootScreen(null)),
		new Mod("pickup", "Pickup Animation", "Wie Items beim Aufheben zu dir fliegen", Items.HOPPER, 0, () -> new PickupScreen(null)),
		new Mod("blockbreak", "Block Break", "Eigene Animation beim Abbauen", Items.IRON_PICKAXE, 0, () -> new BlockBreakScreen(null)),
		new Mod("hand", "Handheld Size", "Größe der Items in deiner Hand", Items.DIAMOND_SWORD, 0, () -> new HandheldScreen(null)),
		new Mod("scale", "Dropped Item Scale", "Größe der Items am Boden", Items.EMERALD, 0, () -> new ItemScaleScreen(null)),
		new Mod("totem", "Totem Pop", "Animation, Größe und Leuchten beim Totem", Items.TOTEM_OF_UNDYING, 0, () -> new TotemScreen(null)),
		new Mod("invsave", "Inventory Save", "Inventar speichern und wieder ansehen", Items.CHEST, 0, () -> new InventorySaveScreen(null)),
		new Mod("invseeplus", "INVSEE+", "Info-Fenster über fremde Inventare", Items.SPYGLASS, 0, () -> new InvSeePlusScreen(null)),
		new Mod("sound", "Sound Mixer", "Neue Sounds für Treffer, Kills und Klicks", Items.JUKEBOX, 0, () -> new SoundMixerScreen(null)),
		new Mod("keys", "Creamy Keys", "Tastatur-Sounds, für jede Taste einzeln einstellbar", null, 2, () -> new CreamyKeysScreen(null)),
		new Mod("crosshair", "Crosshair Studio", "Eigenes Crosshair und eigene Mauszeiger", null, 3, () -> new CrosshairScreen(null)),
		new Mod("tricks", "Waffen-Tricks", "Auf Tastendruck wirbelt die Waffe in deiner Hand", Items.NETHERITE_SWORD, 0, () -> new TricksScreen(null)),
		new Mod("elytra", "Elytra-Spuren", "Leuchtende Bänder an den Flügeln beim Gleiten", Items.PHANTOM_MEMBRANE, 0, () -> new ElytraScreen(null)),
		new Mod("glowarmor", "Leuchtende Rüstung", "Deine Rüstung leuchtet in deiner Farbe", Items.DIAMOND_CHESTPLATE, 0, () -> new GlowArmorScreen(null)),
		new Mod("hitbox", "Hitbox-Farbe", "Farbe und Form der Hitboxen von F3+B", Items.TARGET, 0, () -> new HitboxScreen(null)),
		new Mod("filter", "Farbfilter", "Farbstimmung fürs ganze Spiel, Stärke einstellbar", Items.PRISMARINE_CRYSTALS, 0, () -> new FilterScreen(null)),
		new Mod("weather", "Arena-Wetter", "Glut, Blüten oder Schnee schweben um dich herum", Items.CHERRY_LEAVES, 0, () -> new WeatherScreen(null)),
		new Mod("afterimage", "Sprint-Nachbild", "Beim Rennen bleiben farbige Schatten von dir zurück", Items.SUGAR, 0, () -> new AfterimageScreen(null)),
		new Mod("cinema", "Kino-Kamera", "Auf Tastendruck fliegt die Kamera um dich herum", Items.ENDER_EYE, 0, () -> new CinemaScreen(null)),
		new Mod("loading", "Ladebildschirm", "Eigenes Bild und Animation beim Laden", Items.CLOCK, 0, () -> new LoadingScreen(null)),
		new Mod("menubg", "Backgrounds", "Bewegte Hintergründe für das Hauptmenü", Items.ITEM_FRAME, 0, () -> new MenuBgScreen(null)),
		new Mod("sky", "Custom Skies", "Eigener Himmel im Spiel", Items.SUNFLOWER, 0, () -> new SkyScreen(null)),
		new Mod("rounded", "Rounded UI", "Runde Knöpfe und Slots in ganz Minecraft", Items.PAINTING, 0, () -> new RoundedScreen(null)),
		new Mod("font", "Schriftart", "Eigene Schrift im ganzen Spiel", Items.WRITABLE_BOOK, 0, () -> new GameFontScreen(null))
	});
	private static final int COLS = 3, VIS = 2, CW = 176, CH = 108, GAP = 10;
	/** Bleibt gemerkt, damit du nach „Zurück“ an derselben Stelle bist. */
	private static int row;
	private float anim = row;
	private final float[] on = new float[mods.size()];
	private long born;

	public MenuScreen() {
		super("Henriizz Mod", null);
		pw = 590;
		ph = 340;
		headH = 56;
		for (int i = 0; i < on.length; i++) on[i] = Config.on(mods.get(i).id()) ? 1 : 0;
	}

	private int rows() {
		return (mods.size() + COLS - 1) / COLS;
	}

	private float gearAngle;

	@Override
	protected void onScroll(double v) {
		row = Math.max(0, Math.min(rows() - VIS, row - (int) Math.signum(v)));
	}

	private void toggleMod(Mod m) {
		Boolean cur = cfg.modules.get(m.id());
		cfg.modules.put(m.id(), cur != null && !cur);
		Config.save();
	}

	private void logo(DrawContext c, Themes.Theme th) {
		String a = "Henriizz", b = " Mod";
		float scale = 2.7f, t = (Util.getMeasuringTimeMs() % 4000L) / 4000f;
		float total = (textRenderer.getWidth(a) + textRenderer.getWidth(b)) * scale;
		Ui.glowDot(c, px + pw / 2, py + 24, 240, Ui.alpha(th.accent(), 0x38));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + pw / 2f - total / 2f, py + 10f);
		c.getMatrices().scale(scale, scale);
		int cx = 0;
		for (int i = 0; i < a.length(); i++) {
			String ch = String.valueOf(a.charAt(i));
			float k = (float) (Math.sin((t - i * 0.09f) * Math.PI * 2) * 0.5 + 0.5);
			c.drawTextWithShadow(textRenderer, ch, cx, 0, Ui.lerp(th.accent(), th.accent2(), k));
			cx += textRenderer.getWidth(ch);
		}
		c.drawTextWithShadow(textRenderer, b, cx, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		small(c, "v1.6.0  ·  Credits: Henriizz", px + pw / 2, py + 38, 0.85f, 0xFFA8A8BC);
	}

	private void small(DrawContext c, String s, int cx, int y, float k, int col) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, y);
		c.getMatrices().scale(k, k);
		c.drawCenteredTextWithShadow(textRenderer, tx(s), 0, 0, col);
		c.getMatrices().popMatrix();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		Themes.Theme th = Themes.get(cfg.theme);
		long now = Util.getMeasuringTimeMs();
		if (born == 0) born = now;
		logo(c, th);
		btn(c, px + pw - 32, py + 12, 20, 20, "×", () -> client.setScreen(null));
		settingsButton(c, px + 11, py + 9, th, now);

		int x0 = px + (pw - (COLS * CW + (COLS - 1) * GAP)) / 2 - 4, y0 = py + 68, gh = VIS * CH + (VIS - 1) * GAP;
		anim = glide(anim, row);
		// Karten dürfen beim Scrollen nicht über Kopf und Fuß ragen
		c.enableScissor(px + 2, y0 - 8, px + pw - 2, y0 + gh + 8);
		for (int i = 0; i < mods.size(); i++) {
			float r = i / COLS - anim;
			if (r < -1.05f || r > VIS + 0.05f) continue;
			int x = x0 + i % COLS * (CW + GAP), y = y0 + Math.round(r * (CH + GAP));
			// beim Öffnen ploppen die Karten nacheinander auf
			int slot = i - row * COLS;
			float p = Math.max(0f, Math.min(1f, (now - born - 60 - Math.max(0, slot) * 45) / 260f));
			if (p <= 0) continue;
			float q = p - 1, back = 1 + 2.4f * q * q * q + 1.4f * q * q;
			// Reihen am Rand werden beim Wegscrollen etwas kleiner
			float edge = Math.max(0f, Math.max(-r, r - (VIS - 1)));
			card(c, mods.get(i), i, x, y, back * (1 - 0.10f * Math.min(1f, edge)), edge < 0.45f);
		}
		c.disableScissor();

		// Scroll-Leiste: anklicken und ziehen geht auch
		int bx = px + pw - 16, total = rows(), bh = Math.max(26, gh * VIS / total);
		if ("menuscroll".equals(dragId)) {
			float f = Math.max(0f, Math.min(1f, (my - y0 - bh / 2f) / (gh - bh)));
			row = Math.round(f * (total - VIS));
		}
		int by = y0 + Math.round((gh - bh) * anim / (total - VIS));
		Ui.rgrad(c, bx, y0, 5, gh, 2, 0x50000000, 0x50000000);
		Ui.shadow(c, bx, by, 5, bh, 5, Ui.alpha(th.accent(), 0x70));
		Ui.rgrad(c, bx, by, 5, bh, 2, th.accent(), th.accent2());
		addSelf(bx - 5, y0, 15, gh, () -> dragId = "menuscroll");

		// Punkte: auf welcher Seite bist du
		int pages = (total + VIS - 1) / VIS, cur = row >= total - VIS ? pages - 1 : Math.round(anim / VIS);
		for (int i = 0; i < pages; i++) {
			final int f = i;
			int dx = px + pw / 2 + Math.round((i - (pages - 1) / 2f) * 14), dy = y0 + gh + 14;
			if (i == cur) Ui.rgrad(c, dx - 5, dy - 2, 10, 5, 2, th.accent(), th.accent2());
			else Ui.dot(c, dx, dy, 5, 0x70FFFFFF);
			addSelf(dx - 7, dy - 6, 14, 12, () -> row = Math.min(total - VIS, f * VIS));
		}
		small(c, row < total - VIS ? "Scrollen für mehr Module" : mods.size() + " Module", px + pw / 2, py + ph - 14, 0.85f, 0xFF9090A6);
	}

	/** Runder Einstellungs-Knopf oben links: leuchtender Farbring, Zahnrad dreht sich, beim Drüberfahren erscheint der Name. */
	private void settingsButton(DrawContext c, int x, int y, Themes.Theme th, long now) {
		int d = 28;
		float k = hover(x, y, d, d), pulse = 0.5f + 0.5f * (float) Math.sin(now / 700.0);
		gearAngle += frameDt * (0.35f + 4.2f * k);
		int a = th.accent(), b = th.accent2();
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + d / 2f, y + d / 2f);
		c.getMatrices().scale(1 + 0.08f * k, 1 + 0.08f * k);
		Ui.glowDot(c, 0, 0, 58, Ui.alpha(a, Math.round(0x48 + 0x20 * pulse + 0x60 * k)));
		Ui.glowDot(c, 0, 3, 38, 0x90000000);
		Ui.rgrad(c, -d / 2, -d / 2, d, d, d / 2f, Ui.lerp(a, 0xFFFFFFFF, 0.55f), b);
		int in = d - 3;
		Ui.rgrad(c, -d / 2 + 1, -d / 2 + 1, in + 1, in + 1, in / 2f, Ui.lerp(Ui.lerp(a, 0xFF1A1420, 0.42f), a, k * 0.8f), Ui.lerp(Ui.lerp(b, 0xFF0C0A12, 0.72f), b, k * 0.45f));
		Ui.rgrad(c, -8, -d / 2 + 2, 16, 9, 4.5f, 0x48FFFFFF, 0x04FFFFFF);
		gear(c, 0.6f, 1f, 17, gearAngle, 0x80000000);
		gear(c, 0, 0, 17, gearAngle, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		if (k > 0.03f) {
			int w = Math.round(textRenderer.getWidth(tx("Einstellungen")) * 0.85f) + 12, ly = y + d + 4 - Math.round((1 - k) * 4), al = Math.round(255 * k);
			Ui.rgrad(c, x - 1, ly - 1, w + 2, 16, 7, Ui.alpha(a, al), Ui.alpha(b, al * 2 / 3));
			Ui.rgrad(c, x, ly, w, 14, 6, Ui.alpha(0xFF24202E, al), Ui.alpha(0xFF14121C, al));
			small(c, "Einstellungen", x + w / 2, ly + 4, 0.85f, Ui.alpha(0xFFFFFFFF, Math.max(8, al)));
		}
		addSelf(x, y, d, d, () -> client.setScreen(new SettingsScreen(this)));
	}

	private void gear(DrawContext c, float x, float y, int size, float angle, int col) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().rotate(angle);
		Ui.tex(c, Ui.GEAR, -size / 2, -size / 2, size / 2 * 2, size / 2 * 2, 64, 64, col);
		c.getMatrices().popMatrix();
	}

	/** „Einstellungen“ auf einer Modulkarte: Farbverlauf, Zahnrad, das sich mitdreht, und ein Pfeil. */
	private void cardButton(DrawContext c, int x, int y, int w, int h, float lit, Runnable r) {
		float k = hover(x, y, w, h), base = 0.22f + 0.14f * lit;
		int a = cfg.accent(), f = Ui.lerp(0xFF20202C, a, base + (0.86f - base) * k);
		Ui.shadow(c, x, y + 1, w, h, 7, Ui.alpha(Ui.lerp(0xFF000000, a, 0.35f + 0.65f * k), Math.round(0x50 + 0x58 * k)));
		Ui.rgrad(c, x - 1, y - 1, w + 2, h + 2, 11, Ui.alpha(Ui.lerp(a, 0xFFFFFFFF, 0.35f), Math.round(0x90 + 0x6F * k)), Ui.alpha(a, Math.round(0x48 + 0x70 * k)));
		Ui.rgrad(c, x, y, w, h, 10, Ui.lerp(f, 0xFFFFFFFF, 0.08f), Ui.lerp(f, 0xFF000000, 0.34f));
		Ui.rgrad(c, x + 3, y + 1, w - 6, h / 2 - 1, 8, 0x24FFFFFF, 0x03FFFFFF);
		Ui.dot(c, x + 12, y + h / 2, 16, Ui.alpha(Ui.lerp(a, 0xFFFFFFFF, k), 0x48));
		gear(c, x + 12, y + h / 2f, 12, k * 2.1f, 0xFFFFFFFF);
		centeredFit(c, "Einstellungen", x + 21 + (w - 33) / 2, y + (h - 8) / 2, w - 34, 0xFFFFFFFF);
		c.drawTextWithShadow(textRenderer, "›", x + w - 10 + Math.round(2 * k), y + (h - 8) / 2 - 1, Ui.lerp(a, 0xFFFFFFFF, 0.4f + 0.6f * k));
		addSelf(x, y, w, h, r);
	}

	private void card(DrawContext c, Mod m, int i, int x, int y, float k, boolean active) {
		boolean en = Config.on(m.id());
		on[i] = glide(on[i], en ? 1 : 0);
		float hv = active ? hover(x, y, CW, CH) : 0f;
		int acc = cfg.accent();
		k *= 1 + 0.018f * hv;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + CW / 2f, y + CH / 2f);
		c.getMatrices().scale(k, k);
		c.getMatrices().translate(-(x + CW / 2f), -(y + CH / 2f));
		Ui.card(c, x, y, CW, CH, 13, hv);
		if (on[i] > 0.02f) Ui.rgrad(c, x + 1, y + 1, CW - 2, CH / 2, 12, Ui.alpha(acc, Math.round(0x26 * on[i])), Ui.alpha(acc, 0));
		// Icon-Feld
		int ix = x + 11, iy = y + 11, is = 38;
		int col = Ui.lerp(0xFF3A3A48, acc, on[i]);
		Ui.shadow(c, ix + 2, iy + 3, is - 4, is - 4, 9, Ui.alpha(col, Math.round(0x40 + 0x60 * on[i])));
		Ui.rgrad(c, ix - 1, iy - 1, is + 2, is + 2, 13, Ui.lerp(col, 0xFFFFFFFF, 0.4f), Ui.lerp(col, 0xFF000000, 0.2f));
		Ui.rgrad(c, ix, iy, is, is, 12, Ui.lerp(col, 0xFF14141E, 0.45f), Ui.lerp(col, 0xFF0C0C14, 0.78f));
		Ui.rgrad(c, ix + 3, iy + 2, is - 6, is / 2 - 4, 9, 0x2CFFFFFF, 0x04FFFFFF);
		float bob = hv * (float) Math.sin(Util.getMeasuringTimeMs() / 220.0) * 1.6f;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(ix + is / 2f, iy + is / 2f + bob);
		c.getMatrices().rotate(hv * 0.10f);
		if (m.icon() != null) {
			c.getMatrices().scale(1.75f, 1.75f);
			c.drawItem(new ItemStack(m.icon()), -8, -8);
		} else {
			float s = m.kind() == 1 ? 1.7f : m.kind() == 2 ? 1.5f : 2f;
			c.getMatrices().scale(s, s);
			if (m.kind() == 1) Ui.gift(c, -8, -8);
			else if (m.kind() == 2) CreamyKeysScreen.icon(c);
			else if (m.kind() == 3) CrosshairScreen.icon(c);
			else Ui.lock(c, -4, -6);
		}
		c.getMatrices().popMatrix();
		// Name und kurze Erklärung
		int tx = x + 58, tw = CW - 68;
		float ns = Math.min(1.3f, tw / (float) textRenderer.getWidth(tx(m.name())));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(tx, y + 15);
		c.getMatrices().scale(ns, ns);
		c.drawTextWithShadow(textRenderer, tx(m.name()), 0, 0, Ui.lerp(0xFFA0A0B0, 0xFFFFFFFF, on[i]));
		c.getMatrices().popMatrix();
		text(c, en ? "AN" : "AUS", tx, y + 31, Ui.lerp(0xFF7C7C8E, Ui.lerp(acc, 0xFFFFFFFF, 0.45f), on[i]));
		float is2 = 0.85f;
		int ly = y + 56;
		for (net.minecraft.text.OrderedText line : textRenderer.wrapLines(tx(m.info()), Math.round((CW - 22) / is2))) {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x + 11, ly);
			c.getMatrices().scale(is2, is2);
			c.drawTextWithShadow(textRenderer, line, 0, 0, 0xFFA6A6B8);
			c.getMatrices().popMatrix();
			ly += 9;
		}
		// unten: Schalter links, Einstellungen rechts
		Ui.sw(c, x + 12, y + CH - 26, 30, 15, on[i]);
		if (active) {
			addSelf(x, y, CW, CH, () -> toggleMod(m));
			cardButton(c, x + CW - 119, y + CH - 30, 109, 22, on[i], () -> client.setScreen(withParent(m.open().get())));
			addR(x, y, CW, CH, () -> client.setScreen(withParent(m.open().get())));
		} else cardButton(c, x + CW - 119, y + CH - 30, 109, 22, on[i], () -> {
		});
		c.getMatrices().popMatrix();
	}

	/** Untermenüs sollen mit „Zurück“ wieder hier landen. */
	private Screen withParent(Screen s) {
		if (s instanceof BaseScreen b) b.setParent(this);
		return s;
	}
}
