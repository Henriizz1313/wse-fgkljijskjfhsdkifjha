package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Pay;
import net.henrysmod.Prices;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Geld-Rechner, ein Weg von oben nach unten: Item eintippen oder anklicken, Liste prüfen, bezahlen. */
public class CalcScreen extends BaseScreen {
	/** Schnellwahl, zwei Reihen. */
	private static final Item[] QUICK = {Items.END_CRYSTAL, Items.OBSIDIAN, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.TOTEM_OF_UNDYING, Items.COBWEB, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE, Items.RESPAWN_ANCHOR, Items.GLOWSTONE, Items.WIND_CHARGE, Items.FIREWORK_ROCKET,
		Items.NETHERITE_INGOT, Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.IRON_INGOT, Items.SHULKER_BOX, Items.ELYTRA, Items.MACE, Items.SHIELD, Items.TNT, Items.GUNPOWDER, Items.SPAWNER};
	private static final Map<Item, String> ALIAS = Map.of(Items.GOLDEN_APPLE, "gapple goldapfel", Items.ENCHANTED_GOLDEN_APPLE, "egapple notch op apfel", Items.EXPERIENCE_BOTTLE, "xp flasche bottle", Items.COBWEB, "web netz spinnennetz", Items.END_CRYSTAL, "kristall ender crystal", Items.RESPAWN_ANCHOR, "anker");
	/** "64 obsidian", "64x obsidian", "3 mal crystal" */
	private static final Pattern COUNT = Pattern.compile("^(\\d{1,6})(?:\\s*-?\\s*(?:mal|x|×)(?=\\s|$)|(?=\\s|$))\\s*(.*)$");
	private static final int W = 420, COLS = 12, SLOT = 32, STEP = 35, ROW = 34, RSTEP = 37, HIT = 28, HSTEP = 30, FOOT = 72;
	private static final int WHITE = 0xFFFFFFFF, GREEN = 0xFF7CF29A, GREY = 0xFF9C9CB0, WARN = 0xFFFFC04A, PAY = 0xFF2FA85A;
	private static final int MAX = 999_999;

	private TextFieldWidget search, name, amount, edit;
	private final List<String> hits = new ArrayList<>();
	private int many = 1, pick;
	private boolean options, ownSum, filling;
	/** Zeile, deren Anzahl oder Preis gerade getippt wird. */
	private Prices.Line editing;
	private boolean editPrice;
	private List<Prices.Line> cleared = List.of();
	private String info = "", sent = "";
	private float scroll, anim;

	public CalcScreen(Screen parent) {
		super("Geld-Rechner", parent);
		pw = W + 28;
		ph = 409;
	}

	// ------------------------------------------------------------ Aufbau

	private int left() {
		return px + 14;
	}

	private int footY() {
		return py + ph - 12 - FOOT;
	}

	private int listY() {
		return py + 172;
	}

	private int listH() {
		return footY() - 8 - listY();
	}

	private int hitsY() {
		return py + 86;
	}

	private int hitsH() {
		return footY() - 8 - hitsY();
	}

	private boolean searching() {
		return !search.getText().isBlank();
	}

	private float maxScroll() {
		return Math.max(0, searching() ? hits.size() * HSTEP - 2 - hitsH() : cfg.gcCart.size() * RSTEP - 3 - listH());
	}

	@Override
	protected void setup() {
		String q = search == null ? "" : search.getText(), sum = ownSum ? amount.getText() : "";
		int x = left(), fy = footY() + 44;
		search = makeField(x, py + 41, W, 22, Lang.t("Item eintippen, z. B. 64 Obsidian"));
		search.setText(q);
		search.setChangedListener(t -> find());
		name = makeField(x + 10, fy, 126, 20, Lang.t("Spielername"));
		name.setText(cfg.gcName);
		name.setChangedListener(t -> cfg.gcName = t.strip());
		amount = makeField(x + 142, fy, 104, 20, Lang.t("Betrag"));
		amount.setText(sum);
		amount.setChangedListener(t -> {
			if (!filling) ownSum = !t.isBlank();
		});
		edit = makeField(-300, -300, 60, 16, "");
		field = null;
		editing = null;
		find();
		focus(search);
	}

	private void focus(TextFieldWidget f) {
		for (TextFieldWidget x : new TextFieldWidget[]{search, name, amount, edit}) x.setFocused(x == f);
		setFocused(f);
	}

	// ------------------------------------------------------------ Suche

	private void find() {
		hits.clear();
		scroll = anim = 0;
		pick = 0;
		many = 1;
		String q = search.getText().strip().toLowerCase(Locale.ROOT);
		Matcher m = COUNT.matcher(q);
		if (m.matches()) {
			many = Math.max(1, Integer.parseInt(m.group(1)));
			q = m.group(2).strip();
		}
		if (search.getText().isBlank()) return;
		List<Item> quick = List.of(QUICK), found = new ArrayList<>();
		if (q.isEmpty()) found.addAll(quick);
		else {
			String[] words = q.split("[\\s_-]+");
			for (Item it : ItemPickerScreen.all()) {
				String all = it.getName().getString().toLowerCase(Locale.ROOT) + " " + ItemPickerScreen.idOf(it).replace("minecraft:", "").replace('_', ' ') + " " + ALIAS.getOrDefault(it, "");
				boolean ok = true;
				// "crystals" findet auch "crystal"
				for (String w : words) ok &= all.contains(w.length() > 3 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w);
				if (ok) found.add(it);
			}
			found.sort(Comparator.comparingInt((Item i) -> quick.contains(i) ? quick.indexOf(i) : 100 + ItemPickerScreen.idOf(i).length()));
		}
		for (Item i : found) hits.add(ItemPickerScreen.idOf(i));
		// freie Suche für alles, was kein eigenes Item ist (Tränke, Bücher, Server-Items)
		String free = q.replaceAll("[^\\p{L}\\p{N} _+-]", "").strip();
		if (free.length() >= 2 && free.length() <= 32) hits.add(Math.min(4, hits.size()), "q:" + free);
	}

	private Prices.Line line(String key) {
		for (Prices.Line l : cfg.gcCart) if (l.key.equals(key)) return l;
		return null;
	}

	private void put(String key, int n) {
		stopEdit();
		options = false;
		cleared = List.of();
		Prices.Line l = line(key);
		if (l == null) cfg.gcCart.add(new Prices.Line(key, n));
		else l.count = Math.min(MAX, l.count + n);
		search.setText("");
		focus(search);
		// Zeile zeigen, die sich geändert hat
		int at = cfg.gcCart.indexOf(line(key));
		scroll = Math.max(0, Math.min(maxScroll(), at * RSTEP - listH() / 2f + ROW / 2f));
		Prices.fetch(key, false);
		Config.save();
	}

	// ------------------------------------------------------------ Zeichnen

	@Override
	protected void onScroll(double v) {
		if (options && !searching()) return;
		stopEdit();
		scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) v * (searching() ? HSTEP : RSTEP)));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Geld-Rechner");
		search.render(c, mx, my, delta);
		scroll = Math.min(scroll, maxScroll());
		anim = glide(anim, scroll);
		if (searching()) results(c);
		else {
			quick(c);
			listHead(c);
			if (options) options(c);
			else if (cfg.gcCart.isEmpty()) empty(c);
			else list(c);
		}
		footer(c, delta);
	}

	private static String money(double v) {
		// kleine Beträge mit Nachkommastellen, weil einzelne Items oft nur ein paar Cent kosten
		return v < 100 && Math.abs(v - Math.round(v)) > 0.004 ? "$" + String.format(Locale.GERMANY, "%.2f", v) : Pay.full(v);
	}

	private static String num(long v) {
		return String.format(Locale.GERMANY, "%,d", v);
	}

	private static String dots() {
		return ".".repeat(1 + (int) (Util.getMeasuringTimeMs() / 300 % 3));
	}

	private void right(DrawContext c, String t, int r, int y, int max, int col) {
		textFit(c, t, r - Math.min(max, textRenderer.getWidth(tx(t))), y, max, col);
	}

	private void big(DrawContext c, String t, float x, float y, float k, int col) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(k, k);
		text(c, t, 0, 0, col);
		c.getMatrices().popMatrix();
	}

	private void icon(DrawContext c, String key, float cx, float cy, float k) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx - 8 * k, cy - 8 * k);
		c.getMatrices().scale(k, k);
		c.drawItem(new ItemStack(Prices.item(key)), 0, 0);
		c.getMatrices().popMatrix();
	}

	/** Treffer der Suche als einfache Liste; ein Klick legt das Item in die Liste. */
	private void results(DrawContext c) {
		int x = left(), y = hitsY(), h = hitsH(), w = W - (maxScroll() > 0 ? 9 : 0);
		if (hits.isEmpty()) {
			centeredFit(c, "Nichts gefunden", x + W / 2, y + 40, W, GREY);
			return;
		}
		text(c, many > 1 ? num(many) + "x " + Lang.t("hinzufügen:") : "Was soll in die Liste?", x + 2, y - 15, GREY);
		right(c, "Enter = markiertes Item", x + W - 2, y - 15, 200, 0xFF6E6E84);
		boolean in = hit(x, y, W, h);
		c.enableScissor(x - 3, y - 2, x + W + 3, y + h + 2);
		for (int i = 0; i < hits.size(); i++) {
			int by = y + i * HSTEP - Math.round(anim);
			if (by + HIT < y || by > y + h) continue;
			String key = hits.get(i);
			boolean free = key.startsWith("q:");
			float k = in ? hover(x, by, w, HIT) : 0;
			Ui.card(c, x, by, w, HIT, 8, Math.max(k, i == pick ? 0.8f : 0));
			icon(c, key, x + 18, by + HIT / 2f, 1.15f);
			textFit(c, free ? Lang.t("Auf /ah suchen nach") + " " + Prices.name(key) : Prices.name(key), x + 36, by + 10, w - 170, free ? 0xFFC9C9DA : WHITE);
			Prices.Line has = line(key);
			double u = Prices.unit(key);
			if (has != null) right(c, num(has.count) + "x " + Lang.t("in der Liste"), x + w - 90, by + 10, 80, cfg.accent());
			if (u > 0) right(c, money(u * many), x + w - 10, by + 10, 72, GREEN);
			if (in) {
				addSelf(x, Math.max(y, by), w, HIT, () -> put(key, many));
				addR(x, Math.max(y, by), w, HIT, () -> put(key, 64));
			}
		}
		c.disableScissor();
		scrollbar(c, x + W - 4, y, h, anim, maxScroll());
	}

	/** Die häufigsten Items nur als Bild; was es ist und kostet, steht in der Zeile darunter. */
	private void quick(DrawContext c) {
		int x = left(), y = py + 70;
		info = "";
		for (int i = 0; i < QUICK.length; i++) {
			int bx = x + i % COLS * STEP + (W - (COLS - 1) * STEP - SLOT) / 2, by = y + i / COLS * STEP;
			String key = ItemPickerScreen.idOf(QUICK[i]);
			Prices.Line has = line(key);
			float k = hover(bx, by, SLOT, SLOT);
			Ui.card(c, bx, by, SLOT, SLOT, 8, has != null ? Math.max(0.7f, k) : k);
			icon(c, key, bx + SLOT / 2f, by + SLOT / 2f, 1.25f + 0.2f * k);
			addSelf(bx, by, SLOT, SLOT, () -> put(key, 1));
			addR(bx, by, SLOT, SLOT, () -> put(key, 64));
			if (hit(bx, by, SLOT, SLOT)) {
				double u = Prices.unit(key);
				info = Prices.name(key) + (u > 0 ? "  " + money(u) : "") + "  ·  " + Lang.t("Klick +1, Rechtsklick +64");
			}
		}
	}

	private void listHead(DrawContext c) {
		int x = left(), y = listY() - 21, n = cfg.gcCart.size();
		if (!cfg.gcCart.isEmpty() && !options) btn(c, x + W - 126, y, 56, 16, "Leeren", () -> {
			stopEdit();
			cleared = List.copyOf(cfg.gcCart);
			cfg.gcCart.clear();
			ownSum = false;
			Config.save();
		});
		btn(c, x + W - 66, y, 66, 16, options ? "Fertig" : "Optionen", () -> {
			stopEdit();
			options = !options;
		});
		// beim Zeigen auf ein Item oder eine Zeile steht hier, was es damit auf sich hat
		if (!options) for (int i = 0; i < n && info.isEmpty(); i++) {
			int by = listY() + i * RSTEP - Math.round(anim);
			if (hit(left(), listY(), W, listH()) && hit(left(), by, W, ROW)) info = about(cfg.gcCart.get(i).key);
		}
		if (!info.isEmpty()) textFit(c, info, x + 2, y + 4, W - 136, 0xFFD6D6E2);
		else text(c, options ? "Optionen" : "Deine Liste", x + 2, y + 4, WHITE);
	}

	private static String about(String key) {
		if (Prices.loading(key)) return Lang.t("Preis wird auf /ah gesucht");
		String note = Prices.note(key);
		if (!note.isEmpty()) return Lang.t(note);
		Prices.Entry e = cfgPrice(key);
		if (e == null || Prices.unit(key) <= 0) return Lang.t("Noch kein Preis");
		if (e.own > 0) return Lang.t("Dein eigener Preis");
		long min = Math.max(0, System.currentTimeMillis() - e.time) / 60_000;
		String age = min < 1 ? Lang.t("gerade eben") : Lang.t("vor") + " " + (min < 60 ? min + " min" : min < 1440 ? min / 60 + " h" : min / 1440 + " " + Lang.t("Tagen"));
		return e.offers + " " + Lang.t(e.offers == 1 ? "Angebot auf /ah" : "Angebote auf /ah") + ", " + age;
	}

	private static Prices.Entry cfgPrice(String key) {
		return Config.get().gcPrices.get(key);
	}

	private void empty(DrawContext c) {
		int x = left(), y = listY(), h = listH(), cx = x + W / 2;
		Ui.softOutline(c, x, y, W, h, 0x38FFFFFF);
		centeredFit(c, "Noch leer", cx, y + h / 2 - 22, W - 20, WHITE);
		centeredFit(c, "Oben ein Item anklicken oder eintippen, der Preis kommt von /ah", cx, y + h / 2 - 8, W - 30, GREY);
		if (!cleared.isEmpty()) btn(c, cx - 60, y + h / 2 + 10, 120, 18, "Liste zurückholen", () -> {
			cfg.gcCart.addAll(cleared);
			cleared = List.of();
			Config.save();
		});
	}

	private void list(DrawContext c) {
		int x = left(), y = listY(), h = listH(), w = W - (maxScroll() > 0 ? 9 : 0);
		boolean in = hit(x, y, W, h);
		c.enableScissor(x - 3, y - 2, x + W + 3, y + h + 2);
		for (int i = 0; i < cfg.gcCart.size(); i++) {
			int by = y + i * RSTEP - Math.round(anim);
			if (by + ROW >= y && by <= y + h) row(c, cfg.gcCart.get(i), x, by, w, in);
		}
		c.disableScissor();
		scrollbar(c, x + W - 4, y, h, anim, maxScroll());
	}

	/** Bild, Name und Stückpreis | Anzahl | Gesamt | entfernen. */
	private void row(DrawContext c, Prices.Line l, int x, int y, int w, boolean in) {
		int r = x + w, nw = 142;
		double u = Prices.unit(l.key);
		boolean load = Prices.loading(l.key), bad = !Prices.note(l.key).isEmpty();
		Ui.card(c, x, y, w, ROW, 9, 0);
		icon(c, l.key, x + 19, y + ROW / 2f, 1.35f);
		textFit(c, Prices.name(l.key), x + 38, y + 6, nw, WHITE);
		if (editing == l && editPrice) place(c, x + 37, y + 16, 90);
		else {
			String t = load ? Lang.t("Preis wird gesucht") + dots() : u > 0 ? money(u) + " " + Lang.t("pro Stück") : Lang.t("Preis eintragen");
			int tw = Math.min(nw, textRenderer.getWidth(tx(t))) + 8;
			float k = in ? hover(x + 34, y + 17, tw, 14) : 0;
			if (!load && (u <= 0 || k > 0)) Ui.rrad(c, x + 34, y + 17, tw, 14, 5, u <= 0 ? Ui.alpha(WARN, 0x30 + Math.round(0x30 * k)) : Ui.alpha(0xFFFFFF, Math.round(0x28 * k)));
			textFit(c, t, x + 38, y + 20, nw, load ? GREY : u <= 0 || bad ? WARN : GREY);
			if (in) addSelf(x + 34, y + 17, tw, 14, () -> startEdit(l, true));
		}
		// Anzahl: − 64 + und daneben ein ganzer Stack
		int sx = r - 222, sy = y + 8;
		Ui.rrad(c, sx, sy, 84, 18, 7, 0x58000000);
		step(c, sx, sy, 18, "−", in, () -> count(l, l.count - 1));
		step(c, sx + 66, sy, 18, "+", in, () -> count(l, l.count + 1));
		// von 1 auf genau einen Stack, nicht auf 65
		step(c, sx + 88, sy, 28, "+64", in, () -> count(l, l.count == 1 ? 64 : l.count + 64));
		if (editing == l && !editPrice) place(c, sx + 19, sy + 1, 46);
		else {
			float k = in ? hover(sx + 19, sy, 46, 18) : 0;
			if (k > 0) Ui.rrad(c, sx + 19, sy, 46, 18, 5, Ui.alpha(0xFFFFFF, Math.round(0x28 * k)));
			centeredFit(c, num(l.count), sx + 42, sy + 5, 42, WHITE);
			if (in) addSelf(sx + 19, sy, 46, 18, () -> startEdit(l, false));
		}
		right(c, u > 0 ? money(u * l.count) : "–", r - 24, y + 13, 78, u > 0 ? GREEN : GREY);
		float k = in ? hover(r - 20, sy, 16, 18) : 0;
		centered(c, "×", r - 12, y + 13, Ui.lerp(0xFF77778C, 0xFFFF6B6B, k));
		if (in) addSelf(r - 20, sy, 16, 18, () -> {
			stopEdit();
			cfg.gcCart.remove(l);
			Config.save();
		});
	}

	private void step(DrawContext c, int x, int y, int w, String t, boolean in, Runnable run) {
		Ui.card(c, x, y, w, 18, 7, in ? hover(x, y, w, 18) : 0);
		centeredFit(c, t, x + w / 2, y + 5, w - 4, WHITE);
		if (in) addSelf(x, y, w, 18, run);
	}

	/** Alles, was man selten braucht. */
	private void options(DrawContext c) {
		int x = left(), y = listY(), l = x + 14, r = x + W - 14;
		panel(c, x, y, W, listH(), null);
		text(c, "Welcher Preis zählt?", l, y + 16, WHITE);
		choice(c, r, y + 12, new String[]{"Günstigster", "Mittlerer", "Schnitt"}, cfg.gcMode, i -> cfg.gcMode = i);
		text(c, "Befehl für die Suche", l, y + 46, WHITE);
		choice(c, r, y + 42, new String[]{"/ah", "/ah search"}, cfg.gcCmd.equals("ah search %s") ? 1 : 0, i -> cfg.gcCmd = i == 1 ? "ah search %s" : "ah %s");
		text(c, "Preise in der Liste", l, y + 76, WHITE);
		btn(c, r - 130, y + 71, 130, 18, "Alle neu von /ah holen", () -> {
			for (Prices.Line e : cfg.gcCart) Prices.fetch(e.key, true);
			options = false;
		});
		textFit(c, "Eigene Preise werden dabei ersetzt.", l, y + 98, W - 28, GREY);
	}

	private void choice(DrawContext c, int r, int y, String[] names, int sel, java.util.function.IntConsumer set) {
		int w = 0;
		for (String n : names) w += textRenderer.getWidth(tx(n)) + tabPad;
		tabs(c, r - w, y, 17, names, sel, set);
	}

	// ------------------------------------------------------------ Anzahl und Preis tippen

	private void count(Prices.Line l, int n) {
		stopEdit();
		l.count = Math.max(1, Math.min(MAX, n));
	}

	private void place(DrawContext c, int x, int y, int w) {
		edit.setX(x);
		edit.setY(y);
		edit.setWidth(w);
		edit.render(c, mx, my, 0);
	}

	private void startEdit(Prices.Line l, boolean price) {
		stopEdit();
		double u = Prices.unit(l.key);
		editing = l;
		editPrice = price;
		edit.setText(!price ? String.valueOf(l.count) : u > 0 ? String.format(Locale.GERMANY, u == Math.rint(u) ? "%.0f" : "%.2f", u) : "");
		edit.setCursorToEnd(false);
		edit.setSelectionEnd(0);
		focus(edit);
	}

	/** Eingabe übernehmen; leerer oder ungültiger Text ändert nichts. */
	private void stopEdit() {
		if (editing == null) return;
		Prices.Line l = editing;
		editing = null;
		double v = Prices.typed(edit.getText());
		if (v > 0) {
			if (!editPrice) l.count = (int) Math.max(1, Math.min(MAX, v));
			else if (Math.abs(v - Prices.unit(l.key)) > 0.006) Prices.own(l.key, v);
		}
		edit.setPosition(-300, -300);
		focus(search);
	}

	// ------------------------------------------------------------ Summe und Bezahlen

	private void footer(DrawContext c, float delta) {
		int x = left(), y = footY(), fy = y + 44;
		panel(c, x, y, W, FOOT, null);
		double total = Prices.total();
		long open = cfg.gcCart.stream().filter(l -> Prices.unit(l.key) <= 0).count();
		text(c, "Gesamt", x + 12, y + 11, WHITE);
		String sub = open > 0 ? open + " " + Lang.t(open == 1 ? "Preis fehlt noch" : "Preise fehlen noch") : num(cfg.gcCart.stream().mapToLong(l -> l.count).sum()) + " " + Lang.t("Stück");
		textFit(c, sub, x + 12, y + 24, 130, open > 0 ? WARN : GREY);
		String t = money(total);
		int tw = Math.max(1, textRenderer.getWidth(tx(t)));
		float k = Math.min(2.6f, 250f / tw);
		big(c, t, x + W - 12 - tw * k, y + 22 - 4 * k, k, total > 0 ? GREEN : GREY);

		// Betrag folgt der Liste, solange man nichts Eigenes eintippt
		if (!ownSum) {
			long auto = (long) Math.ceil(total - 1e-6);
			String want = auto > 0 ? String.valueOf(auto) : "";
			if (!amount.getText().equals(want)) {
				filling = true;
				amount.setText(want);
				filling = false;
			}
		}
		name.render(c, mx, my, delta);
		amount.render(c, mx, my, delta);
		payButton(c, x + 252, fy, W - 262);
		if (name.isFocused()) names(c, x + 10, fy - 2);
	}

	private void payButton(DrawContext c, int x, int y, int w) {
		String who = cfg.gcName;
		long sum = (long) Math.ceil(Prices.typed(amount.getText()) - 1e-6);
		String stop = client.player == null ? "Geht nur auf einem Server" : sum <= 0 ? "Betrag fehlt" : !Prices.nameOk(who) ? "Spielername fehlt" : who.equalsIgnoreCase(client.player.getName().getString()) ? "Das bist du selbst" : "";
		boolean ready = Prices.payReady();
		if (ready && stop.isEmpty()) {
			primary(c, x, y, w, 20, Pay.full(sum) + " " + Lang.t("bezahlen"), PAY, () -> {
				stopEdit();
				if (Prices.pay(who, sum)) sent = Lang.t("Gesendet an") + " " + who;
				Config.save();
			});
			return;
		}
		Ui.rrad(c, x, y, w, 20, 8, ready ? 0x60202030 : Ui.alpha(PAY, 0x80));
		centeredFit(c, ready ? stop : sent, x + w / 2, y + 6, w - 10, ready ? GREY : WHITE);
	}

	/** Spieler vom Server, die zum Getippten passen. */
	private void names(DrawContext c, int x, int bottom) {
		if (client.getNetworkHandler() == null) return;
		String q = cfg.gcName.toLowerCase(Locale.ROOT), me = client.player == null ? "" : client.player.getName().getString();
		List<String> l = client.getNetworkHandler().getListedPlayerListEntries().stream().map(e -> e.getProfile().name())
			.filter(n -> Prices.nameOk(n) && !n.equalsIgnoreCase(me) && !n.equalsIgnoreCase(q) && n.toLowerCase(Locale.ROOT).contains(q))
			.sorted(Comparator.comparing((String n) -> !n.toLowerCase(Locale.ROOT).startsWith(q)).thenComparing(String::compareToIgnoreCase)).limit(6).toList();
		if (l.isEmpty()) return;
		int w = 126, h = l.size() * 16 + 6, y = bottom - h;
		Ui.shadow(c, x, y, w, h, 8, 0xC0000000);
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 8, Ui.alpha(cfg.accent(), 0xB0));
		Ui.rrad(c, x, y, w, h, 7, 0xFF14141E);
		for (int i = 0; i < l.size(); i++) {
			String n = l.get(i);
			int ey = y + 3 + i * 16;
			float k = hover(x + 3, ey, w - 6, 16);
			if (k > 0) Ui.rrad(c, x + 3, ey, w - 6, 16, 5, Ui.alpha(cfg.accent(), Math.round(0x80 * k)));
			c.drawTextWithShadow(textRenderer, n, x + 9, ey + 4, WHITE);
			addSelf(x + 3, ey, w - 6, 16, () -> {
				name.setText(n);
				focus(null);
			});
		}
	}

	// ------------------------------------------------------------ Maus und Tasten

	private boolean over(TextFieldWidget f) {
		return hit(f.getX(), f.getY(), f.getWidth(), f.getHeight());
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0) return super.mouseClicked(click, doubled);
		if (editing != null && over(edit)) return true;
		for (TextFieldWidget f : new TextFieldWidget[]{search, name, amount}) {
			if (!over(f)) continue;
			stopEdit();
			focus(f);
			return true;
		}
		// Namensvorschläge schließen sich erst nach dem Klick, sonst träfe er ins Leere
		TextFieldWidget had = search.isFocused() ? search : name.isFocused() ? name : amount.isFocused() ? amount : null;
		Prices.Line was = editing;
		super.mouseClicked(click, doubled);
		if (editing != null && editing == was) stopEdit();
		else if (editing == null && had != null && had != search && had.isFocused()) focus(null);
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		int key = in.key();
		if (key == 257 || key == 335) {
			if (editing != null) stopEdit();
			else if (search.isFocused() && pick < hits.size()) put(hits.get(pick), many);
			else focus(null);
			return true;
		}
		if (key == 256 && editing != null) {
			edit.setText("");
			stopEdit();
			return true;
		}
		if (key == 256 && searching()) {
			search.setText("");
			return true;
		}
		if ((key == 264 || key == 265) && searching() && !hits.isEmpty()) {
			pick = Math.max(0, Math.min(hits.size() - 1, pick + (key == 264 ? 1 : -1)));
			scroll = Math.max(pick * HSTEP + HIT - hitsH(), Math.min(scroll, pick * HSTEP));
			scroll = Math.max(0, Math.min(maxScroll(), scroll));
			return true;
		}
		return super.keyPressed(in);
	}

	@Override
	public void removed() {
		stopEdit();
		Prices.cancel();
		super.removed();
	}
}
