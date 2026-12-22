package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Basis für Menüs mit durchsuchbarer Item-Liste: Suchfeld, Reiter "Alle / Ausgewählt", weiches Scrollen. */
public abstract class GridScreen extends BaseScreen {
	protected static final int CELL = 23;
	private final int dx, dy, cols, rows;
	private final String marked;
	private int gx, gy;
	private TextFieldWidget search;
	private String query = "";
	private List<Item> shown = new ArrayList<>();
	private int scroll;
	private float anim;
	private boolean only;

	/** dx/dy = Lage der Karte im Menü, marked = Name des zweiten Reiters. */
	protected GridScreen(String title, Screen parent, int dx, int dy, int cols, int rows, String marked) {
		super(title, parent);
		this.dx = dx;
		this.dy = dy;
		this.cols = cols;
		this.rows = rows;
		this.marked = marked;
	}

	protected int gridW() {
		return cols * CELL + 22;
	}

	protected int gridH() {
		return rows * CELL + 60;
	}

	/** Ist das Item ausgewählt (gesperrt, angepasst, angezeigt ...)? */
	protected abstract boolean marked(String id);

	protected abstract void pick(Item it, String id);

	protected boolean current(Item it) {
		return false;
	}

	/** Kleines Zeichen auf ausgewählten Items. */
	protected void badge(DrawContext c, String id, int x, int y) {
		Ui.dot(c, x + CELL - 6, y + 5, 7, 0xFF101018);
		Ui.dot(c, x + CELL - 6, y + 5, 5, 0xFF4ADE80);
	}

	@Override
	protected void setup() {
		gx = px + dx + 8;
		gy = py + dy + 54;
		search = makeField(gx, py + dy + 8, cols * CELL + 6, 17, "Item suchen …");
		search.setText(query);
		search.setChangedListener(q -> {
			query = q;
			filter();
		});
		filter();
	}

	protected void filter() {
		String q = query.toLowerCase(Locale.ROOT).trim();
		shown = new ArrayList<>();
		for (Item it : ItemPickerScreen.all()) {
			String id = ItemPickerScreen.idOf(it);
			if (only && !marked(id)) continue;
			if (q.isEmpty() || id.contains(q) || it.getName().getString().toLowerCase(Locale.ROOT).contains(q)) shown.add(it);
		}
		scroll = Math.max(0, Math.min(maxScroll(), scroll));
	}

	private int maxScroll() {
		return Math.max(0, (shown.size() + cols - 1) / cols - rows);
	}

	@Override
	protected void onScroll(double v) {
		if (hit(px + dx, py + dy, gridW(), gridH())) scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(v)));
	}

	protected void grid(DrawContext c, float delta) {
		Ui.card(c, px + dx, py + dy, gridW(), gridH(), 12, 0f);
		search.render(c, mx, my, delta);
		tabs(c, gx + 2, py + dy + 31, 16, new String[]{"Alle", marked}, only ? 1 : 0, i -> {
			only = i == 1;
			scroll = 0;
			filter();
		});
		anim = glide(anim, scroll);
		int first = (int) anim;
		boolean inside = hit(gx, gy, cols * CELL, rows * CELL);
		Item over = null;
		c.enableScissor(gx - 2, gy - 1, gx + cols * CELL + 1, gy + rows * CELL);
		for (int r = 0; r <= rows; r++) {
			for (int col = 0; col < cols; col++) {
				int i = (first + r) * cols + col;
				if (i >= shown.size()) break;
				Item it = shown.get(i);
				String id = ItemPickerScreen.idOf(it);
				int x = gx + col * CELL, y = gy + Math.round((first + r - anim) * CELL), q = CELL - 2;
				boolean hv = inside && hit(x, y, q, q), mk = marked(id), cur = current(it);
				cell(c, x, y, q, mk || cur, hv);
				ItemStack st = it.getDefaultStack();
				c.drawItem(st, x + 2, y + 2);
				if (mk) badge(c, id, x, y);
				if (hv) {
					over = it;
					addSelf(x, y, q, q, () -> {
						pick(it, id);
						if (only) filter();
					});
				}
			}
		}
		c.disableScissor();
		scrollbar(c, gx + cols * CELL + 3, gy, rows * CELL - 2, anim, maxScroll());
		if (shown.isEmpty()) centered(c, only && query.isBlank() ? "Noch nichts ausgewählt" : "Kein Item gefunden", gx + cols * CELL / 2, gy + 50, 0xFF9999AA);
		String info = over != null ? over.getName().getString() : shown.size() + " Items";
		int tw = Math.min(110, textRenderer.getWidth(tx(info)));
		textFit(c, info, gx + cols * CELL + 4 - tw, py + dy + 35, 110, over != null ? 0xFFFFFFFF : 0xFF8080A0);
	}

	/** Item-Feld im neuen Stil. */
	protected void cell(DrawContext c, int x, int y, int q, boolean on, boolean hv) {
		int a = cfg.accent();
		if (on) Ui.rrad(c, x - 1, y - 1, q + 2, q + 2, 6, Ui.alpha(a, 0xD0));
		Ui.rgrad(c, x, y, q, q, 5, on ? Ui.lerp(0xFF20202E, a, 0.38f) : hv ? 0xFF3A3A50 : 0xFF232332, on ? Ui.lerp(0xFF12121A, a, 0.18f) : hv ? 0xFF262638 : 0xFF15151F);
	}
}
