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
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Geld-Rechner: links Items suchen und anklicken, rechts die Liste mit Summe und der Knopf für /pay. */
public class CalcScreen extends BaseScreen {
	private static final Item[] START = {Items.END_CRYSTAL, Items.GOLDEN_APPLE, Items.COBWEB, Items.TOTEM_OF_UNDYING, Items.OBSIDIAN, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE, Items.RESPAWN_ANCHOR, Items.GLOWSTONE, Items.ENCHANTED_GOLDEN_APPLE,
		Items.NETHERITE_INGOT, Items.DIAMOND, Items.EMERALD, Items.GOLD_INGOT, Items.IRON_INGOT, Items.SHULKER_BOX, Items.ELYTRA, Items.FIREWORK_ROCKET, Items.TNT, Items.GUNPOWDER, Items.WIND_CHARGE, Items.MACE, Items.SHIELD, Items.SPAWNER};
	private static final Map<Item, String> ALIAS = Map.of(Items.GOLDEN_APPLE, "gapple goldapfel", Items.ENCHANTED_GOLDEN_APPLE, "egapple notch op apfel", Items.EXPERIENCE_BOTTLE, "xp flasche bottle", Items.COBWEB, "web netz spinnennetz", Items.END_CRYSTAL, "kristall ender crystal", Items.RESPAWN_ANCHOR, "anker");
	private static final Pattern COUNT = Pattern.compile("^\\s*(\\d{1,6})\\s*(?:-?\\s*mal|x|×)?\\s+(.*)$|^\\s*(\\d{1,6})(?:-?mal|x|×)\\s*(.*)$");
	private static final int CW = 66, CH = 62, GAP = 5, COLS = 4, LW = COLS * (CW + GAP) - GAP, RH = 32, FH = 118;
	private static final int GREEN = 0xFF7CF29A, GREY = 0xFF9C9CB0, WARN = 0xFFFFC04A;
	private static String query = "", sum = "";
	private static boolean ownSum;

	private TextFieldWidget search, name, amount, edit;
	private int editRow = -1;
	private boolean editPrice, filling;
	private List<String> shown = new ArrayList<>();
	private String word = "", status = "", detail = "";
	private int many = 1;
	private float scroll, anim, cscroll, canim;

	public CalcScreen(Screen parent) {
		super("Geld-Rechner", parent);
		pw = 650;
		ph = 390;
	}

	@Override
	protected void setup() {
		int rx = px + 14 + LW + 16, rw = px + pw - 14 - rx, by = payY();
		search = makeField(px + 14, py + 41, LW - 90, 18, Lang.t("Suchen, z. B. 3x Crystal"));
		search.setText(query);
		search.setChangedListener(t -> {
			query = t;
			filter();
		});
		name = makeField(rx + 10, by, 146, 18, Lang.t("Spielername"));
		name.setText(cfg.gcName);
		name.setChangedListener(t -> cfg.gcName = t.strip());
		amount = makeField(rx + 162, by, rw - 172, 18, Lang.t("Summe"));
		amount.setChangedListener(t -> {
			if (filling) return;
			sum = t;
			ownSum = !t.isBlank();
		});
		edit = makeField(-200, -200, 52, 14, "");
		field = null;
		stopEdit();
		focus(null);
		filter();
	}

	private void focus(TextFieldWidget f) {
		for (TextFieldWidget x : new TextFieldWidget[]{search, name, amount, edit}) x.setFocused(x == f);
		setFocused(f);
	}

	private static String norm(String w) {
		return w.length() > 3 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w;
	}

	private void filter() {
		scroll = 0;
		shown = new ArrayList<>();
		String q = query.strip().toLowerCase(Locale.ROOT);
		many = 1;
		Matcher m = COUNT.matcher(q);
		if (m.matches()) {
			many = Math.max(1, Integer.parseInt(m.group(1) != null ? m.group(1) : m.group(3)));
			q = (m.group(1) != null ? m.group(2) : m.group(4)).strip();
		}
		word = q;
		List<Item> start = List.of(START);
		if (q.isEmpty()) {
			for (Item i : start) shown.add(ItemPickerScreen.idOf(i));
			return;
		}
		List<Item> hits = new ArrayList<>();
		String[] ws = q.split("[\\s_-]+");
		for (Item it : ItemPickerScreen.all()) {
			String hay = it.getName().getString().toLowerCase(Locale.ROOT) + " " + ItemPickerScreen.idOf(it).replace("minecraft:", "").replace('_', ' ') + " " + ALIAS.getOrDefault(it, "");
			boolean ok = true;
			for (String w : ws) ok &= hay.contains(norm(w));
			if (ok) hits.add(it);
		}
		// Häufiges zuerst, dann kurze Namen
		hits.sort(java.util.Comparator.comparingInt((Item i) -> start.contains(i) ? start.indexOf(i) : 100 + ItemPickerScreen.idOf(i).length()));
		for (Item i : hits) shown.add(ItemPickerScreen.idOf(i));
		if (q.length() >= 2 && q.length() <= 32) shown.add(Math.min(1, shown.size()), "q:" + q.replaceAll("[^\\p{L}\\p{N} _+-]", ""));
	}

	private void put(String key, int n) {
		stopEdit();
		Prices.Line line = null;
		for (Prices.Line l : cfg.gcCart) if (l.key.equals(key)) line = l;
		if (line == null) cfg.gcCart.add(new Prices.Line(key, n));
		else line.count = Math.min(999_999, line.count + n);
		cscroll = cmax();
		Prices.fetch(key, false);
		Config.save();
	}

	private int listY() {
		return py + 80;
	}

	private int listH() {
		return py + ph - 12 - listY();
	}

	private int cartY() {
		return py + 76;
	}

	private int footY() {
		return py + ph - 12 - FH;
	}

	private int cartH() {
		return footY() - 8 - cartY();
	}

	/** Zeile mit Spielername und Betrag. */
	private int payY() {
		return footY() + 70;
	}

	private float max() {
		return Math.max(0, (shown.size() + COLS - 1) / COLS * (CH + GAP) - GAP - listH());
	}

	private float cmax() {
		return Math.max(0, cfg.gcCart.size() * (RH + 4) - 4 - cartH());
	}

	@Override
	protected void onScroll(double v) {
		if (mx < px + 14 + LW + 8) scroll = Math.max(0, Math.min(max(), scroll - (float) v * (CH + GAP)));
		else {
			stopEdit();
			cscroll = Math.max(0, Math.min(cmax(), cscroll - (float) v * (RH + 4)));
		}
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Geld-Rechner");
		int x = px + 14, rx = x + LW + 16, rw = px + pw - 14 - rx;
		search.render(c, mx, my, delta);
		boolean srch = cfg.gcCmd.equals("ah search %s");
		btn(c, x + LW - 84, py + 41, 84, 18, Lang.t("Befehl:") + (srch ? " /ah search" : " /ah"), () -> cfg.gcCmd = srch ? "ah %s" : "ah search %s");

		String hint = shown.isEmpty() ? "Nichts gefunden" : many > 1 ? Lang.t("Klick fügt hinzu:") + " " + many + "x" : "Klick = 1 dazu, Rechtsklick = 64 dazu";
		textFit(c, hint, x + 2, py + 66, LW - 4, GREY);
		anim = glide(anim, Math.min(scroll, max()));
		int ly = listY(), lh = listH();
		boolean in = hit(x - 3, ly, LW + 6, lh);
		c.enableScissor(x - 4, ly - 3, x + LW + 4, ly + lh + 2);
		for (int i = 0; i < shown.size(); i++) {
			int bx = x + i % COLS * (CW + GAP), by = ly + i / COLS * (CH + GAP) - Math.round(anim);
			if (by + CH >= ly && by <= ly + lh) card(c, shown.get(i), bx, by, in);
		}
		c.disableScissor();
		scrollbar(c, x + LW + 4, ly, lh, anim, max());

		cart(c, rx, rw);
		footer(c, rx, rw, delta);
	}

	private String price(String key) {
		if (Prices.loading(key)) return Lang.t("suche") + ".".repeat(1 + (int) (Util.getMeasuringTimeMs() / 300 % 3));
		double u = Prices.unit(key);
		return u > 0 ? money(u) : "–";
	}

	/** Unter 100 mit Nachkommastellen, weil einzelne Items oft nur ein paar Cent kosten. */
	private static String money(double v) {
		return v < 100 && Math.abs(v - Math.round(v)) > 0.004 ? "$" + String.format(Locale.GERMANY, "%.2f", v) : Pay.full(v);
	}

	private Prices.Line line(String key) {
		for (Prices.Line l : cfg.gcCart) if (l.key.equals(key)) return l;
		return null;
	}

	private void right(DrawContext c, String t, int r, int y, int max, int col) {
		int w = Math.min(max, textRenderer.getWidth(tx(t)));
		textFit(c, t, r - w, y, max, col);
	}

	private void icon(DrawContext c, String key, float x, float y, float k) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(k, k);
		c.drawItem(new ItemStack(Prices.item(key)), 0, 0);
		c.getMatrices().popMatrix();
	}

	/** Ein sehr langes Wort trennen, am liebsten vor einem bekannten Wortteil. */
	private static String split(String n) {
		String low = n.toLowerCase(Locale.ROOT);
		for (String p : new String[]{"fläschchen", "kristall", "barren", "schablone", "rüstung", "schwert", "spitzhacke", "block", "ziegel", "treppe", "stufe", "platte", "kiste", "apfel"}) {
			int i = low.lastIndexOf(p);
			if (i > 2) return n.substring(0, i) + "- " + n.substring(i);
		}
		int i = n.length() / 2 + 1;
		return n.substring(0, i) + "- " + n.substring(i);
	}

	/** Kachel: Item groß, Name, Preis; was schon in der Liste ist, leuchtet und zeigt die Anzahl. */
	private void card(DrawContext c, String key, int x, int y, boolean in) {
		Prices.Line has = line(key);
		float hv = in ? hover(x, y, CW, CH) : 0;
		if (has != null) Ui.shadow(c, x, y, CW, CH, 5, Ui.alpha(cfg.accent(), 0x80));
		Ui.card(c, x, y, CW, CH, 9, has != null ? 1f : hv);
		float k = 1.35f + 0.12f * hv;
		icon(c, key, x + CW / 2f - 8 * k, y + 15 - 8 * k, k);
		String n = key.startsWith("q:") ? Lang.t("Suche") + " " + Prices.name(key) : Prices.name(key);
		int max = CW - 6;
		if (n.indexOf(' ') < 0 && textRenderer.getWidth(tx(n)) > max * 1.25f) n = split(n);
		int cut = n.indexOf(' ');
		if (cut > 0 && textRenderer.getWidth(tx(n)) > max * 1.15f) {
			// lange Namen in zwei Zeilen statt winzig
			for (int i = cut; i > 0; i = n.indexOf(' ', i + 1)) if (textRenderer.getWidth(tx(n.substring(0, i))) <= max * 1.15f) cut = i;
			centeredFit(c, n.substring(0, cut), x + CW / 2, y + 28, max, 0xFFFFFFFF);
			centeredFit(c, n.substring(cut + 1), x + CW / 2, y + 38, max, 0xFFFFFFFF);
		} else centeredFit(c, n, x + CW / 2, y + 33, max, 0xFFFFFFFF);
		double u = Prices.unit(key);
		centeredFit(c, many > 1 && u > 0 && !Prices.loading(key) ? money(u * many) : price(key), x + CW / 2, y + 50, max, u > 0 ? GREEN : GREY);
		if (has != null) {
			String b = has.count + "x";
			int bw = Math.min(40, textRenderer.getWidth(tx(b)) + 8);
			Ui.rrad(c, x + CW - bw - 2, y + 2, bw, 12, 6, Ui.lerp(cfg.accent(), 0xFF000000, 0.35f));
			centeredFit(c, b, x + CW - 2 - bw / 2, y + 4, bw - 5, 0xFFFFFFFF);
		}
		if (!in) return;
		addSelf(x, y, CW, CH, () -> put(key, many));
		addR(x, y, CW, CH, () -> put(key, 64));
	}

	private void cart(DrawContext c, int x, int w) {
		List<Prices.Line> l = cfg.gcCart;
		text(c, "Deine Liste", x + 2, py + 46, 0xFFFFFFFF);
		if (!l.isEmpty()) {
			btn(c, x + w - 58, py + 41, 58, 17, "Leeren", () -> {
				stopEdit();
				cfg.gcCart.clear();
				ownSum = false;
				Config.save();
			});
			btn(c, x + w - 156, py + 41, 94, 17, "Preise neu holen", () -> {
				for (Prices.Line r : cfg.gcCart) Prices.fetch(r.key, true);
			});
		}
		int y = cartY(), h = cartH();
		if (l.isEmpty()) {
			Ui.softOutline(c, x, y - 12, w, h + 12, 0x40FFFFFF);
			icon(c, "minecraft:gold_ingot", x + w / 2f - 16, y + h / 2f - 46, 2);
			centeredFit(c, "Klick links auf ein Item", x + w / 2, y + h / 2 - 2, w - 20, 0xFFFFFFFF);
			centeredFit(c, "Der Preis kommt dann von /ah auf deinem Server", x + w / 2, y + h / 2 + 12, w - 20, GREY);
			return;
		}
		cscroll = Math.min(cscroll, cmax());
		canim = glide(canim, cscroll);
		boolean in = hit(x - 2, y, w + 4, h);
		int rw = w - (cmax() > 0 ? 7 : 0);
		detail = "";
		c.enableScissor(x - 3, y - 2, x + w + 3, y + h + 2);
		for (int i = 0; i < l.size(); i++) {
			int by = y + i * (RH + 4) - Math.round(canim);
			if (by + RH >= y && by <= y + h) row(c, i, x, by, rw, in);
		}
		c.disableScissor();
		scrollbar(c, x + w - 4, y, h, canim, cmax());
		// Spaltennamen; über einer Zeile stehen dort die Einzelheiten zum Preis
		if (!detail.isEmpty()) textFit(c, detail, x + 4, py + 63, w - 8, 0xFFD6D6E2);
		else {
			text(c, "Preis je Stück", x + 30, py + 63, 0xFF7E7E94);
			centered(c, "Anzahl", x + rw - 152, py + 63, 0xFF7E7E94);
			right(c, "Gesamt", x + rw - 20, py + 63, 66, 0xFF7E7E94);
		}
	}

	private void row(DrawContext c, int i, int x, int y, int w, boolean in) {
		Prices.Line l = cfg.gcCart.get(i);
		String key = l.key, note = Prices.note(key);
		int r = x + w, nw = w - 224;
		boolean ep = editRow == i && editPrice, ec = editRow == i && !editPrice, load = Prices.loading(key);
		Prices.Entry e = cfg.gcPrices.get(key);
		double u = Prices.unit(key);
		Ui.card(c, x, y, w, RH, 8, 0);
		Ui.rrad(c, x + 4, y + 4, 24, 24, 6, 0x38000000);
		c.drawItem(new ItemStack(Prices.item(key)), x + 8, y + 8);
		textFit(c, Prices.name(key), x + 32, y + 6, nw, 0xFFFFFFFF);
		// Preis je Stück, anklicken zum Selbst-Eintragen
		if (ep) place(c, x + 31, y + 16, 84);
		else {
			float k = in ? hover(x + 30, y + 16, nw + 2, 14) : 0;
			if (k > 0) Ui.rrad(c, x + 30, y + 16, nw + 2, 14, 4, Ui.alpha(0xFFFFFF, Math.round(0x22 * k)));
			textFit(c, load ? price(key) : u > 0 ? money(u) + (e != null && e.own > 0 ? " · " + Lang.t("eigener") : "") : "Preis eintragen", x + 32, y + 19, nw - 2, load ? GREY : !note.isEmpty() || u <= 0 ? WARN : GREEN);
			if (in) addSelf(x + 30, y + 16, nw + 2, 14, () -> startEdit(i, true));
		}
		if (in && hit(x, y, w, RH)) detail = load ? price(key) : !note.isEmpty() ? Lang.t(note) : u <= 0 ? Lang.t("Noch kein Preis, klick zum Eintragen") : e.own > 0 ? Lang.t("Eigener Preis, klick zum Ändern")
			: e.offers + " " + Lang.t(e.offers == 1 ? "Angebot" : "Angebote") + " · " + age(e.time) + " · " + Lang.t("Klick auf den Preis zum Ändern");
		// Anzahl: ein Feld mit Minus und Plus
		Ui.rrad(c, r - 189, y + 8, 74, 16, 6, 0x50000000);
		small(c, r - 189, y + 8, 16, "−", in, () -> count(l, -1));
		small(c, r - 131, y + 8, 16, "+", in, () -> count(l, 1));
		small(c, r - 112, y + 8, 25, "+64", in, () -> count(l, 64));
		if (ec) place(c, r - 172, y + 9, 40);
		else {
			float k = in ? hover(r - 172, y + 8, 40, 16) : 0;
			if (k > 0) Ui.rrad(c, r - 172, y + 8, 40, 16, 4, Ui.alpha(0xFFFFFF, Math.round(0x22 * k)));
			centeredFit(c, String.valueOf(l.count), r - 152, y + 12, 38, 0xFFFFFFFF);
			if (in) addSelf(r - 172, y + 8, 40, 16, () -> startEdit(i, false));
		}
		right(c, u > 0 ? money(u * l.count) : "–", r - 20, y + 12, 64, u > 0 ? 0xFFFFFFFF : GREY);
		float k = in ? hover(r - 17, y + 8, 14, 16) : 0;
		centered(c, "×", r - 10, y + 12, Ui.lerp(0xFF77778C, 0xFFFF6B6B, k));
		if (in) addSelf(r - 17, y + 8, 14, 16, () -> {
			stopEdit();
			cfg.gcCart.remove(l);
			Config.save();
		});
	}

	private void small(DrawContext c, int x, int y, int w, String t, boolean in, Runnable run) {
		Ui.card(c, x, y, w, 16, 6, in ? hover(x, y, w, 16) : 0);
		centeredFit(c, t, x + w / 2, y + 4, w - 4, 0xFFFFFFFF);
		if (in) addSelf(x, y, w, 16, run);
	}

	private void count(Prices.Line l, int d) {
		stopEdit();
		// von 1 mit +64 auf genau einen Stack, nicht auf 65
		l.count = Math.max(1, Math.min(999_999, l.count == 1 && d == 64 ? 64 : l.count + d));
	}

	private static String age(long ms) {
		long min = Math.max(0, System.currentTimeMillis() - ms) / 60_000;
		return min < 1 ? Lang.t("gerade eben") : min < 60 ? Lang.t("vor") + " " + min + " min" : min < 1440 ? Lang.t("vor") + " " + min / 60 + " h" : Lang.t("vor") + " " + min / 1440 + " " + Lang.t("Tagen");
	}

	private void place(DrawContext c, int x, int y, int w) {
		edit.setX(x);
		edit.setY(y);
		edit.setWidth(w);
		edit.render(c, mx, my, 0);
	}

	private void startEdit(int row, boolean price) {
		stopEdit();
		Prices.Line l = cfg.gcCart.get(row);
		double u = Prices.unit(l.key);
		editRow = row;
		editPrice = price;
		edit.setText(price ? u > 0 ? String.format(Locale.GERMANY, u == Math.rint(u) ? "%.0f" : "%.2f", u) : "" : String.valueOf(l.count));
		edit.setCursorToEnd(false);
		edit.setSelectionEnd(0);
		focus(edit);
	}

	/** Eingabe übernehmen; leerer oder ungültiger Text ändert nichts. */
	private void stopEdit() {
		if (editRow >= 0 && editRow < cfg.gcCart.size()) {
			Prices.Line l = cfg.gcCart.get(editRow);
			double v = Prices.typed(edit.getText());
			if (v > 0) {
				if (!editPrice) l.count = (int) Math.max(1, Math.min(999_999, v));
				else if (Math.abs(v - Prices.unit(l.key)) > 0.006) Prices.own(l.key, v);
			}
			focus(null);
		}
		editRow = -1;
		if (edit != null) edit.setPosition(-200, -200);
	}

	private void footer(DrawContext c, int x, int w, float delta) {
		int y = footY(), by = payY();
		panel(c, x, y, w, FH, null);
		double total = Prices.total();
		int items = cfg.gcCart.size(), open = (int) cfg.gcCart.stream().filter(l -> Prices.unit(l.key) <= 0).count();
		long pieces = cfg.gcCart.stream().mapToLong(l -> l.count).sum();
		text(c, "Gesamt", x + 10, y + 10, 0xFFFFFFFF);
		textFit(c, open > 0 ? open + " " + Lang.t(open == 1 ? "Preis fehlt noch" : "Preise fehlen noch") : items == 0 ? Lang.t("Noch nichts in der Liste") : items + " " + Lang.t(items == 1 ? "Item" : "Items") + ", " + String.format(Locale.GERMANY, "%,d", pieces) + " " + Lang.t("Stück"), x + 10, y + 22, 130, open > 0 ? WARN : GREY);
		String t = money(total);
		float k = Math.min(2.2f, 165f / Math.max(1, textRenderer.getWidth(tx(t))));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + w - 11 - textRenderer.getWidth(tx(t)) * k, y + 20 - 4 * k);
		c.getMatrices().scale(k, k);
		text(c, t, 0, 0, total > 0 ? GREEN : GREY);
		c.getMatrices().popMatrix();
		text(c, "Preis nehmen", x + 10, y + 45, GREY);
		String[] modes = {"Günstigster", "Mittlerer", "Schnitt"};
		int mw = 0;
		for (String m : modes) mw += textRenderer.getWidth(tx(m)) + tabPad;
		tabs(c, x + w - 11 - mw, y + 41, 16, modes, cfg.gcMode, i -> cfg.gcMode = i);
		Ui.hline(c, x + 10, y + 63, w - 20, 0xFFFFFFFF, 0xFFFFFFFF, 0x28);

		// Summe folgt der Liste, solange man nichts Eigenes eintippt
		long auto = (long) Math.ceil(total - 1e-6);
		String want = ownSum ? sum : auto > 0 ? String.valueOf(auto) : "";
		if (!amount.getText().equals(want)) {
			filling = true;
			amount.setText(want);
			filling = false;
		}
		name.render(c, mx, my, delta);
		amount.render(c, mx, my, delta);
		String who = cfg.gcName;
		long pay = (long) Math.ceil(Prices.typed(amount.getText()) - 1e-6);
		boolean me = client.player != null && who.equalsIgnoreCase(client.player.getName().getString());
		boolean ok = client.player != null && Prices.nameOk(who) && pay > 0 && !me;
		String lab = !Prices.payReady() ? status : ok ? "/pay " + who + " " + Pay.full(pay) + " " + Lang.t("abschicken") : client.player == null ? "Geht nur auf einem Server" : me ? "Das bist du selbst" : !Prices.nameOk(who) ? "Spielername eintragen" : "Summe eintragen";
		if (ok && Prices.payReady()) primary(c, x + 10, by + 23, w - 20, 20, lab, 0xFF2FA85A, () -> {
			stopEdit();
			if (Prices.pay(who, pay)) status = Lang.t("Gesendet:") + " /pay " + who + " " + pay;
			Config.save();
		});
		else {
			Ui.rrad(c, x + 10, by + 23, w - 20, 20, 8, Prices.payReady() ? 0x60202030 : 0x802FA85A);
			centeredFit(c, lab, x + w / 2, by + 29, w - 30, Prices.payReady() ? 0xFF9C9CB0 : 0xFFFFFFFF);
		}
		if (name.isFocused()) names(c, x + 10, by - 1);
	}

	/** Spieler vom Server, die zum Getippten passen. */
	private void names(DrawContext c, int x, int bottom) {
		if (client.getNetworkHandler() == null) return;
		String q = cfg.gcName.toLowerCase(Locale.ROOT), me = client.player == null ? "" : client.player.getName().getString();
		List<String> l = client.getNetworkHandler().getListedPlayerListEntries().stream().map(e -> e.getProfile().name())
			.filter(n -> Prices.nameOk(n) && !n.equalsIgnoreCase(me) && !n.equalsIgnoreCase(q) && n.toLowerCase(Locale.ROOT).contains(q))
			.sorted(java.util.Comparator.comparing((String n) -> !n.toLowerCase(Locale.ROOT).startsWith(q)).thenComparing(String::compareToIgnoreCase)).limit(6).toList();
		if (l.isEmpty()) return;
		int h = l.size() * 15 + 6, y = bottom - h;
		Ui.shadow(c, x, y, 118, h, 8, 0xC0000000);
		Ui.rrad(c, x - 1, y - 1, 120, h + 2, 8, Ui.alpha(cfg.accent(), 0xB0));
		Ui.rrad(c, x, y, 118, h, 7, 0xFF14141E);
		for (int i = 0; i < l.size(); i++) {
			String n = l.get(i);
			int ey = y + 3 + i * 15;
			float k = hover(x + 3, ey, 112, 15);
			if (k > 0) Ui.rrad(c, x + 3, ey, 112, 15, 5, Ui.alpha(cfg.accent(), Math.round(0x80 * k)));
			c.drawTextWithShadow(textRenderer, n, x + 9, ey + 4, 0xFFFFFFFF);
			addSelf(x + 3, ey, 112, 15, () -> {
				name.setText(n);
				focus(null);
			});
		}
	}

	private boolean over(TextFieldWidget f) {
		return hit(f.getX(), f.getY(), f.getWidth(), f.getHeight());
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() == 0) {
			if (editRow >= 0 && over(edit)) return true;
			// Vorschläge liegen über der Liste und schließen sich erst nach dem Klick
			TextFieldWidget f = over(search) ? search : over(name) ? name : over(amount) ? amount : null;
			if (f != null) {
				stopEdit();
				focus(f);
				return true;
			}
			boolean typing = editRow >= 0;
			super.mouseClicked(click, doubled);
			if (typing && getFocused() == edit && editRow < 0) focus(null);
			else if (getFocused() != edit) focus(null);
			return true;
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (in.key() == 257 || in.key() == 335) {
			if (editRow >= 0) stopEdit();
			else if (search.isFocused() && !shown.isEmpty() && !word.isEmpty()) {
				put(shown.get(0), many);
				search.setText("");
			}
			return true;
		}
		if (in.key() == 256 && editRow >= 0) {
			edit.setText("");
			stopEdit();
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
