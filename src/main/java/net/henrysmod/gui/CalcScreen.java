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
	private static final int CW = 96, CH = 38, GAP = 5, COLS = 3, LW = COLS * (CW + GAP) - GAP, RH = 38;
	private static String query = "", sum = "";
	private static boolean ownSum;

	private TextFieldWidget search, name, amount, edit;
	private int editRow = -1;
	private boolean editPrice, filling;
	private List<String> shown = new ArrayList<>();
	private String word = "", status = "";
	private int many = 1;
	private float scroll, anim, cscroll, canim;

	public CalcScreen(Screen parent) {
		super("Geld-Rechner", parent);
		pw = 650;
		ph = 374;
	}

	@Override
	protected void setup() {
		int rx = px + 14 + LW + 16, rw = px + pw - 14 - rx, by = py + ph - 62;
		search = makeField(px + 14, py + 41, LW - 86, 18, Lang.t("Item suchen, z. B. 3x End Crystal"));
		search.setText(query);
		search.setChangedListener(t -> {
			query = t;
			filter();
		});
		name = makeField(rx + 10, by + 3, 118, 18, Lang.t("Spielername"));
		name.setText(cfg.gcName);
		name.setChangedListener(t -> cfg.gcName = t.strip());
		amount = makeField(rx + 134, by + 3, rw - 144, 18, Lang.t("Summe"));
		amount.setChangedListener(t -> {
			if (filling) return;
			sum = t;
			ownSum = !t.isBlank();
		});
		edit = makeField(-200, -200, 52, 15, "");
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
		return py + 66;
	}

	private int listH() {
		return py + ph - 12 - listY();
	}

	private int cartY() {
		return py + 64;
	}

	private int cartH() {
		return ph - 64 - 114;
	}

	private float max() {
		return Math.max(0, (shown.size() + COLS - 1) / COLS * (CH + GAP) - GAP - listH());
	}

	private float cmax() {
		return Math.max(0, cfg.gcCart.size() * (RH + 4) - 4 - cartH());
	}

	@Override
	protected void onScroll(double v) {
		if (mx < px + 14 + LW + 8) scroll = Math.max(0, Math.min(max(), scroll - (float) v * 43));
		else {
			stopEdit();
			cscroll = Math.max(0, Math.min(cmax(), cscroll - (float) v * 42));
		}
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Geld-Rechner");
		int x = px + 14, rx = x + LW + 16, rw = px + pw - 14 - rx;
		search.render(c, mx, my, delta);
		boolean srch = cfg.gcCmd.equals("ah search %s");
		btn(c, x + LW - 80, py + 41, 80, 18, srch ? "/ah search …" : "/ah …", () -> cfg.gcCmd = srch ? "ah %s" : "ah search %s");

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

	private void card(DrawContext c, String key, int x, int y, boolean in) {
		boolean free = key.startsWith("q:");
		Ui.card(c, x, y, CW, CH, 8, in ? hover(x, y, CW, CH) : 0);
		c.drawItem(new ItemStack(Prices.item(key)), x + 6, y + 11);
		String n = free ? "Suche " + Prices.name(key) : Prices.name(key);
		int cut = n.indexOf(' ');
		boolean two = cut > 0 && textRenderer.getWidth(tx(n)) > (CW - 32) * 1.25f;
		if (two) {
			// lange Namen in zwei Zeilen statt winzig
			for (int i = cut; i > 0; i = n.indexOf(' ', i + 1)) if (textRenderer.getWidth(tx(n.substring(0, i))) <= (CW - 32) * 1.2f) cut = i;
			textFit(c, n.substring(0, cut), x + 27, y + 4, CW - 32, 0xFFFFFFFF);
			textFit(c, n.substring(cut + 1), x + 27, y + 14, CW - 32, 0xFFFFFFFF);
		} else textFit(c, n, x + 27, y + 9, CW - 32, 0xFFFFFFFF);
		String p = many > 1 && Prices.unit(key) > 0 && !Prices.loading(key) ? many + "x = " + money(Prices.unit(key) * many) : price(key);
		textFit(c, p, x + 27, two ? y + 26 : y + 22, CW - 32, Prices.unit(key) > 0 ? 0xFF7CF29A : 0xFF9C9CB0);
		if (in) addSelf(x, y, CW, CH, () -> put(key, many));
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
			Ui.softOutline(c, x, y, w, h, 0x40FFFFFF);
			centeredFit(c, "Klick links auf ein Item", x + w / 2, y + h / 2 - 14, w - 20, 0xFFFFFFFF);
			centeredFit(c, "Der Preis kommt dann von /ah auf deinem Server", x + w / 2, y + h / 2 + 2, w - 20, 0xFF9C9CB0);
			return;
		}
		cscroll = Math.min(cscroll, cmax());
		canim = glide(canim, cscroll);
		boolean in = hit(x - 2, y, w + 4, h);
		c.enableScissor(x - 3, y - 2, x + w + 3, y + h + 2);
		for (int i = 0; i < l.size(); i++) {
			int by = y + i * (RH + 4) - Math.round(canim);
			if (by + RH >= y && by <= y + h) row(c, i, x, by, w - (cmax() > 0 ? 7 : 0), in);
		}
		c.disableScissor();
		scrollbar(c, x + w - 4, y, h, canim, cmax());
	}

	private void row(DrawContext c, int i, int x, int y, int w, boolean in) {
		Prices.Line l = cfg.gcCart.get(i);
		String key = l.key;
		int r = x + w;
		Ui.card(c, x, y, w, RH, 8, 0);
		c.drawItem(new ItemStack(Prices.item(key)), x + 6, y + 11);
		textFit(c, Prices.name(key), x + 28, y + 7, w - 164, 0xFFFFFFFF);
		// Preis je Stück, anklicken zum Selbst-Eintragen
		boolean ep = editRow == i && editPrice, ec = editRow == i && !editPrice;
		Prices.Entry e = cfg.gcPrices.get(key);
		double u = Prices.unit(key);
		String note = Prices.note(key), t;
		int col = 0xFF9C9CB0;
		if (Prices.loading(key)) t = price(key);
		else if (!note.isEmpty()) {
			t = (u > 0 ? money(u) + " · " : "") + Lang.t(note);
			col = 0xFFFFC04A;
		} else if (u <= 0) t = "Preis selbst eintragen";
		else {
			t = money(u) + " " + Lang.t("je Stück") + (e.own > 0 ? " · " + Lang.t("eigener Preis") : " · " + e.offers + " " + Lang.t(e.offers == 1 ? "Angebot" : "Angebote") + " · " + age(e.time));
			col = 0xFF7CF29A;
		}
		if (ep) place(c, x + 26, y + 19, 92);
		else {
			int pw2 = w - 136;
			float k = in ? hover(x + 26, y + 18, pw2, 16) : 0;
			if (k > 0) Ui.rrad(c, x + 25, y + 18, pw2, 16, 4, Ui.alpha(0xFFFFFF, Math.round(0x22 * k)));
			textFit(c, t, x + 28, y + 22, pw2 - 6, col);
			if (in) addSelf(x + 26, y + 18, pw2, 16, () -> startEdit(i, true));
		}
		double sum = u * l.count;
		String total = u > 0 ? money(sum) : "–";
		int tw = Math.min(100, textRenderer.getWidth(tx(total)));
		textFit(c, total, r - 8 - tw, y + 24, 100, 0xFFFFFFFF);
		if (ec) place(c, r - 111, y + 4, 44);
		else {
			float k = in ? hover(r - 111, y + 4, 44, 15) : 0;
			Ui.rrad(c, r - 111, y + 4, 44, 15, 5, Ui.lerp(0xFF14141E, 0xFF34344A, k));
			centeredFit(c, String.valueOf(l.count), r - 89, y + 8, 40, 0xFFFFFFFF);
		}
		small(c, r - 128, y + 4, 15, "−", in, () -> count(l, -1));
		small(c, r - 65, y + 4, 15, "+", in, () -> count(l, 1));
		small(c, r - 47, y + 4, 25, "+64", in, () -> count(l, 64));
		small(c, r - 19, y + 4, 14, "×", in, () -> {
			stopEdit();
			cfg.gcCart.remove(l);
			Config.save();
		});
		if (in && !ec) addSelf(r - 111, y + 4, 44, 15, () -> startEdit(i, false));
	}

	private void small(DrawContext c, int x, int y, int w, String t, boolean in, Runnable run) {
		Ui.card(c, x, y, w, 15, 5, in ? hover(x, y, w, 15) : 0);
		centeredFit(c, t, x + w / 2, y + 4, w - 4, 0xFFFFFFFF);
		if (in) addSelf(x, y, w, 15, run);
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
		int y = py + ph - 106, by = py + ph - 62;
		tabs(c, x + 2, y + 6, 16, new String[]{"Günstigster", "Mittlerer", "Schnitt"}, cfg.gcMode, i -> cfg.gcMode = i);
		double total = Prices.total();
		boolean open = cfg.gcCart.stream().anyMatch(l -> Prices.unit(l.key) <= 0);
		String t = money(total);
		text(c, open && total > 0 ? "Summe (Preise fehlen)" : "Summe", x + w - 2 - textRenderer.getWidth(tx(open && total > 0 ? "Summe (Preise fehlen)" : "Summe")), y, open && total > 0 ? 0xFFFFC04A : 0xFF9C9CB0);
		float k = Math.min(1.7f, 124f / Math.max(1, textRenderer.getWidth(tx(t))));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + w - 2 - textRenderer.getWidth(tx(t)) * k, y + 19 - 4 * k + 1);
		c.getMatrices().scale(k, k);
		text(c, t, 0, 0, 0xFF7CF29A);
		c.getMatrices().popMatrix();

		panel(c, x, by - 5, w, 57, null);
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
		if (ok && Prices.payReady()) primary(c, x + 10, by + 27, w - 20, 20, lab, 0xFF2FA85A, () -> {
			stopEdit();
			if (Prices.pay(who, pay)) status = Lang.t("Gesendet:") + " /pay " + who + " " + pay;
			Config.save();
		});
		else {
			Ui.rrad(c, x + 10, by + 27, w - 20, 20, 8, Prices.payReady() ? 0x60202030 : 0x802FA85A);
			centeredFit(c, lab, x + w / 2, by + 33, w - 30, Prices.payReady() ? 0xFF9C9CB0 : 0xFFFFFFFF);
		}
		if (name.isFocused()) names(c, x + 10, by + 2);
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
