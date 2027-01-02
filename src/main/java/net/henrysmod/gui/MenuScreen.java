package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Hauptmenü: drei Module nebeneinander, zwei Reihen auf einmal, der Rest kommt beim Scrollen. Mit Suche und Ordnern zum Reinziehen. */
public class MenuScreen extends BaseScreen {
	record Mod(String id, String name, String info, Item icon, int kind, Supplier<Screen> open) {}

	static final List<Mod> MODS = List.of(new Mod[]{
		new Mod("textures", "Styles", "Neue Texturen für Crystals, Schwerter, Totems und mehr", Items.AMETHYST_CLUSTER, 0, () -> new StylesScreen(null)),
		new Mod("cosmetics", "Cosmetics", "Capes, Flügel, Hüte, Pets und Auren", Items.ELYTRA, 0, () -> new CosmeticsScreen(null)),
		new Mod("figures", "3D-Modelle", "Werde zur 3D-Figur: Helden, Tiere, Roboter und eigene", Items.ARMOR_STAND, 0, () -> new FiguresScreen(null)),
		new Mod("emotes", "Emotes", "70 Emotes, 20 davon zu zweit. B gedrückt halten öffnet das Rad", Items.MUSIC_DISC_CAT, 0, () -> new EmoteScreen(null)),
		new Mod("auction", "Auktion", "Spieler bieten mit /pay, die höchste Summe gewinnt", Items.GOLD_INGOT, 0, () -> new AuctionScreen(null)),
		new Mod("giveaway", "Giveaways", "Teilnehmer sammeln und den Gewinner auslosen", null, 1, () -> new GiveawayScreen(null)),
		new Mod("holo", "Holo-TV", "Twitch, YouTube und TikTok als Hologramm im Spiel", Items.ENDER_EYE, 0, () -> new HoloBrowserScreen(null)),
		new Mod("msg", "Nachrichten", "MSG-Nachrichten ploppen auf, mit Ton und kleinem Chat", Items.PAPER, 0, () -> new MessagesScreen(null)),
		new Mod("tel", "Telefon", "Eigene Nummer, andere Mod-Nutzer anrufen und reden", null, 4, () -> new TelScreen(null)),
		new Mod("cmds", "Commands", "Deine Befehle auf Knopfdruck", Items.COMMAND_BLOCK, 0, () -> new CommandsScreen(null)),
		new Mod("calc", "Geld-Rechner", "Preise von /ah ausrechnen und bezahlen", Items.GOLD_NUGGET, 0, () -> new CalcScreen(null)),
		new Mod("clean", "Clean Hit", "Sauberer Schlag nach vorne statt Schwung-Animation", Items.IRON_SWORD, 0, () -> new CleanHitScreen(null)),
		new Mod("effects", "Effects", "24 Effekte für Schlag, Mace, Kill und Totem-Pop", Items.NETHER_STAR, 0, () -> new EffectsScreen(null)),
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
		new Mod("board", "Soundboard", "Viele Sounds, jeder auf einer eigenen Taste", Items.NOTE_BLOCK, 0, () -> new BoardScreen(null)),
		new Mod("subalarm", "Sub-Alarm", "Großer Alarm im Spiel, wenn jemand deinen Twitch-Kanal abonniert", Items.BELL, 0, () -> new SubAlarmScreen(null)),
		new Mod("stream", "Stream", "Start-Bild und Pausen-Bild für deinen Stream aussuchen", Items.BLUE_ICE, 0, () -> new StreamScreen(null)),
		new Mod("keys", "Creamy Keys", "Tastatur-Sounds, für jede Taste einzeln einstellbar", null, 2, () -> new CreamyKeysScreen(null)),
		new Mod("crosshair", "Crosshair Studio", "Eigenes Crosshair und eigene Mauszeiger", null, 3, () -> new CrosshairScreen(null)),
		new Mod("tricks", "Waffen-Tricks", "Auf Tastendruck wirbelt die Waffe in deiner Hand", Items.NETHERITE_SWORD, 0, () -> new TricksScreen(null)),
		new Mod("elytra", "Elytra-Spuren", "Leuchtende Bänder an den Flügeln beim Gleiten", Items.PHANTOM_MEMBRANE, 0, () -> new ElytraScreen(null)),
		new Mod("glowarmor", "Leuchtende Rüstung", "Deine Rüstung leuchtet in deiner Farbe", Items.DIAMOND_CHESTPLATE, 0, () -> new GlowArmorScreen(null)),
		new Mod("hitbox", "Hitbox-Farbe", "Farbe und Form der Hitboxen von F3+B", Items.TARGET, 0, () -> new HitboxScreen(null)),
		new Mod("filter", "Farbfilter", "Farbstimmung fürs ganze Spiel, Stärke einstellbar", Items.PRISMARINE_CRYSTALS, 0, () -> new FilterScreen(null)),
		new Mod("weather", "Arena-Wetter", "Glut, Blüten oder Schnee schweben um dich herum", Items.CHERRY_LEAVES, 0, () -> new WeatherScreen(null)),
		new Mod("afterimage", "Sprint-Nachbild", "Beim Rennen bleiben farbige Schatten von dir zurück", Items.SUGAR, 0, () -> new AfterimageScreen(null)),
		new Mod("shield", "Schild-Designs", "Eigene Motive auf deinem Schild, viele bewegt", Items.SHIELD, 0, () -> new ShieldScreen(null)),
		new Mod("swap", "Wechsel-Animation", "Hotbar, Chat und Listen gleiten weich", Items.FEATHER, 0, () -> new SwapScreen(null)),
		new Mod("loading", "Ladebildschirm", "Eigenes Bild und Animation beim Laden", Items.CLOCK, 0, () -> new LoadingScreen(null)),
		new Mod("menubg", "Backgrounds", "Bewegte Hintergründe für das Hauptmenü", Items.ITEM_FRAME, 0, () -> new MenuBgScreen(null)),
		new Mod("sky", "Custom Sky", "Eigener Himmel im Spiel", Items.SUNFLOWER, 0, () -> new SkyScreen(null)),
		new Mod("rounded", "Rounded UI", "Runde Knöpfe und Slots in ganz Minecraft", Items.PAINTING, 0, () -> new RoundedScreen(null)),
		new Mod("font", "Schriftart", "Eigene Schrift im ganzen Spiel", Items.WRITABLE_BOOK, 0, () -> new GameFontScreen(null))
	});
	/** Module, die dieser Account sehen darf: Sub-Alarm und Stream hat nur der Besitzer. */
	private static final java.util.Set<String> OWNER = java.util.Set.of("subalarm", "stream");

	static List<Mod> mods() {
		return net.henrysmod.License.owner() ? MODS : MODS.stream().filter(m -> !OWNER.contains(m.id())).toList();
	}

	private final List<Mod> mods = mods();
	private static final int COLS = 3, VIS = 2, CW = 176, CH = 108, GAP = 10;
	/** Bleibt gemerkt, damit du nach „Zurück“ an derselben Stelle bist. */
	private static int row;
	private float anim = row;
	private final float[] on = new float[mods.size()];
	private long born;

	/** Hauptmenü, je nach Einstellung normal oder als Handy. */
	public static Screen root() {
		return Config.get().phone ? new PhoneScreen() : new MenuScreen();
	}

	public MenuScreen() {
		super("Henriizz Mod", null);
		pw = 590;
		ph = 340;
		headH = 56;
		for (int i = 0; i < on.length; i++) on[i] = Config.on(mods.get(i).id()) ? 1 : 0;
	}

	/** Eine Reihe: bis zu drei Module oder Ordner; owner = Ordner, der hier aufgeklappt ist. */
	private record Row(List<Object> cells, Config.Folder owner) {}

	private List<Row> rows = List.of();
	private String query = "";
	/** Ordner, dessen Name gerade bearbeitet wird; fresh = wird neu angelegt. */
	private Config.Folder edit;
	private boolean fresh;
	/** Angeklicktes Modul: Loslassen schaltet um, Ziehen legt es in einen Ordner. */
	private Mod press;
	private int pressX, pressY;
	private boolean drag;
	private long edgeMs;

	/** Ziel beim Loslassen: Fläche auf dem Bildschirm und der Ordner dazu. */
	private record Drop(int x, int y, int w, int h, Config.Folder f) {}

	private final List<Drop> drops = new ArrayList<>();

	@Override
	protected void setup() {
		if (edit != null) {
			TextFieldWidget f = makeField(px + pw / 2 - 100, py + ph / 2 - 16, 200, 20, "Ordnername");
			f.setMaxLength(18);
			f.setText(edit.name);
			return;
		}
		TextFieldWidget f = makeField(px + pw - 182, py + 13, 142, 18, net.henrysmod.Lang.t("Modul suchen ..."));
		f.setText(query);
		f.setChangedListener(t -> {
			if (t.equals(query)) return;
			query = t;
			row = 0;
		});
	}

	private Mod mod(String id) {
		for (Mod m : mods) if (m.id().equals(id)) return m;
		return null;
	}

	private Config.Folder folderOf(Mod m) {
		for (Config.Folder f : cfg.folders) if (f.mods.contains(m.id())) return f;
		return null;
	}

	private List<Mod> content(Config.Folder f) {
		List<Mod> l = new ArrayList<>();
		for (String id : f.mods) if (mod(id) != null) l.add(mod(id));
		return l;
	}

	/** Groß/klein, Leerzeichen, Striche und Umlaut-Punkte sind beim Suchen egal. */
	static String plain(String s) {
		return java.text.Normalizer.normalize(s.toLowerCase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD).replaceAll("[\\p{M}\\s-]", "");
	}

	private void layout() {
		List<Row> out = new ArrayList<>();
		String q = plain(query);
		if (!q.isEmpty()) {
			// Treffer im Namen zuerst, dann Beschreibung und Ordnername
			List<Object> name = new ArrayList<>(), rest = new ArrayList<>();
			for (Mod m : mods) {
				Config.Folder f = folderOf(m);
				if (plain(m.name() + "\n" + net.henrysmod.Lang.t(m.name())).contains(q)) name.add(m);
				else if (plain(m.info() + "\n" + net.henrysmod.Lang.t(m.info()) + "\n" + (f == null ? "" : f.name)).contains(q)) rest.add(m);
			}
			name.addAll(rest);
			fill(out, name, null);
		} else {
			List<Object> top = new ArrayList<>(cfg.folders);
			for (Mod m : mods) if (folderOf(m) == null) top.add(m);
			for (int i = 0; i < top.size(); i += COLS) {
				List<Object> line = top.subList(i, Math.min(top.size(), i + COLS));
				out.add(new Row(line, null));
				// aufgeklappte Ordner: ihre Module direkt darunter
				for (Object o : line) if (o instanceof Config.Folder f && f.open) {
					List<Mod> in = content(f);
					if (in.isEmpty()) out.add(new Row(List.of(), f));
					else fill(out, new ArrayList<>(in), f);
				}
			}
		}
		rows = out;
		row = Math.max(0, Math.min(maxRow(), row));
	}

	private static void fill(List<Row> out, List<Object> l, Config.Folder owner) {
		for (int i = 0; i < l.size(); i += COLS) out.add(new Row(l.subList(i, Math.min(l.size(), i + COLS)), owner));
	}

	private int maxRow() {
		return Math.max(0, rows.size() - VIS);
	}

	private float gearAngle;

	@Override
	protected void onScroll(double v) {
		if (edit == null) row = Math.max(0, Math.min(maxRow(), row - (int) Math.signum(v)));
	}

	// ------------------------------------------------------------ Ziehen
	@Override
	public boolean mouseReleased(Click click) {
		Mod m = press;
		press = null;
		if (m == null || click.button() != 0) return super.mouseReleased(click);
		if (!drag) {
			Ui.click();
			toggleMod(m);
			return true;
		}
		drag = false;
		Drop d = target();
		if (d == null) return true;
		Config.Folder old = folderOf(m);
		if (d.f() == old) return true;
		Ui.click();
		if (old != null) old.mods.remove(m.id());
		if (d.f() != null) d.f().mods.add(m.id());
		Config.save();
		return true;
	}

	/** Was gerade unter der Maus liegt; der letzte Eintrag liegt oben. */
	private Drop target() {
		for (int i = drops.size() - 1; i >= 0; i--) {
			Drop d = drops.get(i);
			if (hit(d.x(), d.y(), d.w(), d.h())) return d;
		}
		return null;
	}

	private void dragging(DrawContext c, int y0, int gh, long now) {
		if (press == null) return;
		if (!drag && Math.abs(mx - pressX) + Math.abs(my - pressY) > 6 && query.isEmpty()) drag = true;
		if (!drag) return;
		// am Rand weiterscrollen, damit man auch weit entfernte Ordner erreicht
		int dir = my < y0 + 14 ? -1 : my > y0 + gh - 14 ? 1 : 0;
		if (dir == 0) edgeMs = now;
		else if (now - edgeMs > 420) {
			edgeMs = now;
			row = Math.max(0, Math.min(maxRow(), row + dir));
		}
		int w = Math.min(150, textRenderer.getWidth(tx(press.name())) + 40), x = mx - w / 2, y = my - 14;
		Ui.shadow(c, x, y + 3, w, 28, 12, 0xA0000000);
		Ui.rgrad(c, x - 1, y - 1, w + 2, 30, 10, cfg.accent(), Ui.alpha(cfg.accent(), 0x90));
		Ui.rgrad(c, x, y, w, 28, 9, 0xF82A2636, 0xF8161420);
		icon(c, press, x + 16, y + 14, 1.05f, 0);
		textFit(c, press.name(), x + 30, y + 10, w - 36, 0xFFFFFFFF);
	}

	// ------------------------------------------------------------ Ordner anlegen und umbenennen
	private void openEdit(Config.Folder f, boolean isNew) {
		edit = f;
		fresh = isNew;
		clearAndInit();
	}

	private void closeEdit(boolean save) {
		String n = field.getText().strip();
		if (save) {
			edit.name = n.isEmpty() ? net.henrysmod.Lang.t("Neuer Ordner") : n;
			if (fresh) {
				cfg.folders.add(edit);
				row = 0;
			}
			Config.save();
		}
		edit = null;
		clearAndInit();
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (edit != null && (in.key() == 257 || in.key() == 335 || in.key() == 256)) {
			closeEdit(in.key() != 256);
			return true;
		}
		return super.keyPressed(in);
	}

	private void editBox(DrawContext c) {
		int w = 232, h = 104, x = px + (pw - w) / 2, y = py + (ph - h) / 2;
		// alles dahinter ist solange nicht anklickbar
		addQuiet(0, 0, vw, vh, () -> {
		});
		addR(0, 0, vw, vh, () -> {
		});
		Ui.rgrad(c, px, py, pw, ph, 14, 0xB0000000, 0xB0000000);
		Ui.shadow(c, x, y + 4, w, h, 20, 0xC0000000);
		Ui.rgrad(c, x - 1, y - 1, w + 2, h + 2, 13, cfg.accent(), Ui.alpha(cfg.accent(), 0x60));
		Ui.rgrad(c, x, y, w, h, 12, 0xFF262232, 0xFF14121C);
		centered(c, fresh ? "Neuer Ordner" : "Ordner bearbeiten", x + w / 2, y + 12, 0xFFFFFFFF);
		field.render(c, mx, my, 0);
		if (fresh) btn(c, x + 16, y + h - 32, 96, 20, "Abbrechen", () -> closeEdit(false));
		else btn(c, x + 16, y + h - 32, 96, 20, "Ordner löschen", () -> {
			cfg.folders.remove(edit);
			Config.save();
			edit = null;
			clearAndInit();
		});
		primary(c, x + w - 112, y + h - 32, 96, 20, "Fertig", () -> closeEdit(true));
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
		btn(c, px + 48, py + 13, 66, 18, "+ Ordner", () -> openEdit(new Config.Folder(""), true));
		if (edit == null) field.render(c, mx, my, delta);

		layout();
		Drop last = drag ? target() : null;
		aim = last == null ? null : last.f();
		drops.clear();
		int x0 = px + (pw - (COLS * CW + (COLS - 1) * GAP)) / 2 - 4, y0 = py + 68, gh = VIS * CH + (VIS - 1) * GAP, gw = COLS * CW + (COLS - 1) * GAP;
		anim = glide(anim, row);
		// neben den Karten loslassen: Modul kommt aus seinem Ordner heraus
		drops.add(new Drop(x0 - 8, y0 - 8, gw + 16, gh + 16, null));
		// Karten dürfen beim Scrollen nicht über Kopf und Fuß ragen
		c.enableScissor(px + 2, y0 - 8, px + pw - 2, y0 + gh + 8);
		for (int i = 0; i < rows.size(); i++) panel(c, i, x0, y0, gw, gh);
		for (int i = 0; i < rows.size(); i++) {
			float r = i - anim;
			if (r < -1.05f || r > VIS + 0.05f) continue;
			int y = y0 + Math.round(r * (CH + GAP));
			List<Object> cells = rows.get(i).cells();
			for (int k = 0; k < cells.size(); k++) {
				int x = x0 + k * (CW + GAP);
				// beim Öffnen ploppen die Karten nacheinander auf
				float p = Math.max(0f, Math.min(1f, (now - born - 60 - Math.max(0, (i - row) * COLS + k) * 45) / 260f));
				if (p <= 0) continue;
				float q = p - 1, back = 1 + 2.4f * q * q * q + 1.4f * q * q;
				// Reihen am Rand werden beim Wegscrollen etwas kleiner
				float edge = Math.max(0f, Math.max(-r, r - (VIS - 1))), size = back * (1 - 0.10f * Math.min(1f, edge));
				if (cells.get(k) instanceof Mod m) card(c, m, mods.indexOf(m), x, y, size, edge < 0.45f);
				else folder(c, (Config.Folder) cells.get(k), x, y, size, edge < 0.45f);
			}
		}
		c.disableScissor();
		if (rows.isEmpty()) centered(c, "Kein Modul gefunden", px + pw / 2, y0 + gh / 2 - 4, 0xFFB4B4C8);

		int total = Math.max(1, rows.size()), over = maxRow();
		if (over > 0) {
			// Scroll-Leiste: anklicken und ziehen geht auch
			int bx = px + pw - 16, bh = Math.max(26, gh * VIS / total);
			if ("menuscroll".equals(dragId)) {
				float f = Math.max(0f, Math.min(1f, (my - y0 - bh / 2f) / (gh - bh)));
				row = Math.round(f * over);
			}
			int by = y0 + Math.round((gh - bh) * Math.min(1, anim / over));
			Ui.rgrad(c, bx, y0, 5, gh, 2, 0x50000000, 0x50000000);
			Ui.shadow(c, bx, by, 5, bh, 5, Ui.alpha(th.accent(), 0x70));
			Ui.rgrad(c, bx, by, 5, bh, 2, th.accent(), th.accent2());
			addSelf(bx - 5, y0, 15, gh, () -> dragId = "menuscroll");
			// Punkte: auf welcher Seite bist du
			int pages = (total + VIS - 1) / VIS, cur = row >= over ? pages - 1 : Math.round(anim / VIS);
			for (int i = 0; i < pages; i++) {
				final int f = i;
				int dx = px + pw / 2 + Math.round((i - (pages - 1) / 2f) * 14), dy = y0 + gh + 14;
				if (i == cur) Ui.rgrad(c, dx - 5, dy - 2, 10, 5, 2, th.accent(), th.accent2());
				else Ui.dot(c, dx, dy, 5, 0x70FFFFFF);
				addSelf(dx - 7, dy - 6, 14, 12, () -> row = Math.min(over, f * VIS));
			}
		}
		int hits = 0;
		for (var r : rows) hits += r.cells().size();
		small(c, row < over ? "Scrollen für mehr Module" : field.getText().isBlank() ? mods.size() + " Module" : hits == 1 ? "1 Modul" : hits + " Module", px + pw / 2, py + ph - 14, 0.85f, 0xFF9090A6);
		dragging(c, y0, gh, now);
		if (edit != null) editBox(c);
	}

	/** Hinterlegte Fläche unter einem aufgeklappten Ordner, über alle seine Reihen. */
	private void panel(DrawContext c, int i, int x0, int y0, int gw, int gh) {
		Config.Folder f = rows.get(i).owner();
		if (f == null || i > 0 && rows.get(i - 1).owner() == f) return;
		int n = 1;
		while (i + n < rows.size() && rows.get(i + n).owner() == f) n++;
		int y = y0 + Math.round((i - anim) * (CH + GAP)) - 4, h = n * (CH + GAP) - 2, acc = cfg.accent();
		if (y > y0 + gh + 8 || y + h < y0 - 8) return;
		boolean aim = drag && target(f);
		Ui.rgrad(c, x0 - 7, y - 1, gw + 14, h + 2, 15, Ui.alpha(acc, aim ? 0xFF : 0x90), Ui.alpha(acc, aim ? 0xFF : 0x40));
		Ui.rgrad(c, x0 - 6, y, gw + 12, h, 14, Ui.lerp(0xFF14121C, acc, aim ? 0.34f : 0.20f), Ui.lerp(0xFF0E0C14, acc, aim ? 0.24f : 0.10f));
		int ty = Math.max(y0 - 8, y), by = Math.min(y0 + gh + 8, y + h);
		drops.add(new Drop(x0 - 7, ty, gw + 14, by - ty, f));
		if (rows.get(i).cells().isEmpty()) centered(c, "Zieh Module mit der Maus hier rein", x0 + gw / 2, y + h / 2 - 4, 0xFFC4C4D8);
	}

	/** Zeigt die Maus beim Ziehen auf diesen Ordner? (Flächen vom letzten Bild reichen dafür.) */
	private Config.Folder aim;

	private boolean target(Config.Folder f) {
		return aim == f;
	}

	/** Ordner-Karte: Rechtsklick (oder Linksklick) klappt ihn auf, der Schalter macht alle Module darin an oder aus. */
	private void folder(DrawContext c, Config.Folder f, int x, int y, float k, boolean active) {
		List<Mod> in = content(f);
		int cnt = 0, acc = cfg.accent();
		for (Mod m : in) if (Config.on(m.id())) cnt++;
		final boolean any = cnt > 0;
		float hv = active ? hover(x, y, CW, CH) : 0f;
		boolean to = drag && target(f);
		k *= 1 + 0.018f * hv + (to ? 0.03f : 0);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + CW / 2f, y + CH / 2f);
		c.getMatrices().scale(k, k);
		c.getMatrices().translate(-(x + CW / 2f), -(y + CH / 2f));
		// Lasche oben wie bei einem Aktenordner
		boolean glass = Ui.glass();
		// Glas: was hinter der Karte steckt, würde durchscheinen
		if (glass) c.enableScissor(x, y - 8, x + CW, y);
		Ui.rgrad(c, x + 10, y - 6, 62, 20, 7, Ui.lerp(acc, 0xFFFFFFFF, 0.25f), acc);
		if (glass) c.disableScissor();
		Ui.card(c, x, y, CW, CH, 13, Math.max(hv, to ? 1 : 0));
		Ui.rgrad(c, x + 1, y + 1, CW - 2, CH - 2, 12, Ui.alpha(acc, to ? 0x70 : 0x3C), Ui.alpha(acc, to ? 0x40 : 0x12));
		// Ordner-Symbol
		int ix = x + 11, iy = y + 13;
		Ui.shadow(c, ix + 2, iy + 5, 34, 26, 8, Ui.alpha(acc, 0x80));
		Ui.rgrad(c, ix, iy, 18, 12, 4, Ui.lerp(acc, 0xFF000000, 0.15f), Ui.lerp(acc, 0xFF000000, 0.3f));
		Ui.rgrad(c, ix, iy + 4, 38, 28, 6, Ui.lerp(acc, 0xFF000000, 0.2f), Ui.lerp(acc, 0xFF000000, 0.45f));
		int lid = f.open ? 5 : 0;
		Ui.rgrad(c, ix, iy + 9 + lid, 38, 23 - lid, 6, Ui.lerp(acc, 0xFFFFFFFF, 0.42f), acc);
		Ui.rgrad(c, ix + 3, iy + 10 + lid, 32, 6, 3, 0x50FFFFFF, 0x08FFFFFF);
		// Name, Anzahl, Stift
		int tx = x + 58, tw = CW - 86;
		net.minecraft.text.Text name = styled(f.name, cfg.font);
		float ns = Math.min(1.3f, tw / (float) Math.max(1, textRenderer.getWidth(name)));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(tx, y + 15);
		c.getMatrices().scale(ns, ns);
		c.drawTextWithShadow(textRenderer, name, 0, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		c.drawTextWithShadow(textRenderer, styled(in.size() + " " + net.henrysmod.Lang.t("Module") + "  ·  " + cnt + " " + net.henrysmod.Lang.t("an"), cfg.font), tx, y + 31, Ui.lerp(acc, 0xFFFFFFFF, 0.55f));
		// kleine Vorschau der Module
		for (int i = 0; i < Math.min(7, in.size()); i++) {
			int bx = x + 11 + i * 22;
			boolean on = Config.on(in.get(i).id());
			Ui.rgrad(c, bx, y + 53, 20, 20, 6, Ui.alpha(on ? Ui.lerp(0xFF14121C, acc, 0.5f) : 0xFF14121C, 0xE0), 0xE00C0A12);
			icon(c, in.get(i), bx + 10, y + 63, 0.95f, 0);
		}
		if (in.isEmpty()) textFit(c, "Zieh Module mit der Maus hier rein", x + 11, y + 59, CW - 22, 0xFFA6A6B8);
		Ui.sw(c, x + 12, y + CH - 26, 30, 15, any ? 1 : 0);
		Runnable flip = () -> {
			f.open = !f.open;
			Config.save();
		};
		if (active) {
			addSelf(x, y, CW, CH, flip);
			addR(x, y, CW, CH, flip);
			if (!in.isEmpty()) addSelf(x + 8, y + CH - 30, 38, 23, () -> {
				for (Mod m : in) cfg.modules.put(m.id(), !any);
				Config.save();
			});
			float ph2 = hover(x + CW - 25, y + 9, 17, 17);
			Ui.rgrad(c, x + CW - 25, y + 9, 17, 17, 6, Ui.alpha(0xFFFFFFFF, Math.round(0x28 + 0x40 * ph2)), 0x18FFFFFF);
			pencil(c, x + CW - 16.5f, y + 17.5f);
			addSelf(x + CW - 25, y + 9, 17, 17, () -> openEdit(f, false));
			int ty = Math.max(py + 60, y), by = Math.min(py + 68 + VIS * (CH + GAP), y + CH);
			drops.add(new Drop(x, ty, CW, by - ty, f));
		}
		c.getMatrices().popMatrix();
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + CW / 2f, y + CH / 2f);
		c.getMatrices().scale(k, k);
		c.getMatrices().translate(-(x + CW / 2f), -(y + CH / 2f));
		int bx = x + CW - 119, by = y + CH - 30;
		float bk = active ? hover(bx, by, 109, 22) : 0;
		Ui.rgrad(c, bx - 1, by - 1, 111, 24, 11, Ui.alpha(acc, Math.round(0x90 + 0x60 * bk)), Ui.alpha(acc, 0x50));
		Ui.rgrad(c, bx, by, 109, 22, 10, Ui.lerp(0xFF20202C, acc, 0.3f + 0.4f * bk), Ui.lerp(0xFF101018, acc, 0.2f + 0.3f * bk));
		centeredFit(c, f.open ? "Zuklappen" : "Aufklappen", bx + 48, by + 7, 74, 0xFFFFFFFF);
		// Pfeil nach unten oder oben
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(bx + 97, by + 11);
		c.getMatrices().rotate((float) Math.toRadians(f.open ? -90 : 90));
		c.drawTextWithShadow(textRenderer, "›", -2, -5, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		c.getMatrices().popMatrix();
	}

	private static void pencil(DrawContext c, float x, float y) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().rotate((float) Math.toRadians(45));
		c.fill(-1, -5, 1, 3, 0xFFFFFFFF);
		c.fill(-1, -6, 1, -5, 0xFFFF9AA8);
		c.getMatrices().translate(0, 3);
		c.getMatrices().scale(0.5f, 1);
		c.fill(-1, 0, 1, 2, 0xFFFFD88A);
		c.getMatrices().popMatrix();
	}

	/** Symbol eines Moduls um den Punkt (x, y); size 1 = 16 Pixel. */
	static void icon(DrawContext c, Mod m, float x, float y, float size, float turn) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().rotate(turn);
		if (m.icon() != null) {
			c.getMatrices().scale(size, size);
			c.drawItem(new ItemStack(m.icon()), -8, -8);
		} else {
			float s = size / 1.75f * (m.kind() == 1 ? 1.7f : m.kind() == 2 ? 1.5f : 2f);
			c.getMatrices().scale(s, s);
			if (m.kind() == 1) Ui.gift(c, -8, -8);
			else if (m.kind() == 2) CreamyKeysScreen.icon(c);
			else if (m.kind() == 3) CrosshairScreen.icon(c);
			else if (m.kind() == 4) TelScreen.icon(c);
			else Ui.lock(c, -4, -6);
		}
		c.getMatrices().popMatrix();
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
		icon(c, m, ix + is / 2f, iy + is / 2f + bob, 1.75f, hv * 0.10f);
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
			addQuiet(x, y, CW, CH, () -> {
				press = m;
				pressX = mx;
				pressY = my;
				drag = false;
			});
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
