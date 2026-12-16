package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Item-Auswahl mit Suchleiste. LOCK = Drop Protection, SCALE = Größe am Boden. */
public class ItemPickerScreen extends BaseScreen {
	public enum Mode { LOCK, SCALE, CLEAN, INVSEE }

	private static final int COLS = 19, ROWS = 8, CELL = 22;
	private static List<Item> ALL;

	private final Mode mode;
	private TextFieldWidget search;
	private List<Item> shown = new ArrayList<>();
	private int scroll;
	private Item selected;
	private String lastQuery = "";

	public ItemPickerScreen(Screen parent, Mode mode) {
		super(titleOf(mode), parent);
		this.mode = mode;
		pw = 460;
		ph = 304;
	}

	private static String titleOf(Mode m) {
		return switch (m) {
			case LOCK -> "Drop Protection";
			case CLEAN -> "Clean Hit";
			case INVSEE -> "INVSEE+ Anzeige";
			default -> "Dropped Item Scale";
		};
	}

	private static String idOf(Item it) {
		return Registries.ITEM.getId(it).toString();
	}

	private static List<Item> all() {
		if (ALL == null) {
			ALL = new ArrayList<>();
			for (Item it : Registries.ITEM) if (it != Items.AIR) ALL.add(it);
			ALL.sort((a, b) -> idOf(a).compareTo(idOf(b)));
		}
		return ALL;
	}

	@Override
	protected void setup() {
		search = makeField(px + 12, py + 36, pw - 24, 18, "Item suchen …");
		search.setText(lastQuery);
		search.setChangedListener(this::filter);
		filter(lastQuery);
	}

	private void filter(String q) {
		lastQuery = q == null ? "" : q;
		String lq = lastQuery.toLowerCase(Locale.ROOT).trim();
		shown = new ArrayList<>();
		for (Item it : all()) {
			if (lq.isEmpty()
				|| it.getName().getString().toLowerCase(Locale.ROOT).contains(lq)
				|| idOf(it).contains(lq)) shown.add(it);
		}
		scroll = 0;
	}

	@Override
	protected void onScroll(double v) {
		int maxS = Math.max(0, (shown.size() + COLS - 1) / COLS - ROWS);
		scroll = Math.max(0, Math.min(maxS, scroll - (int) Math.signum(v)));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, titleOf(mode));
		search.render(c, mx, my, delta);

		int gx = px + (pw - COLS * CELL) / 2;
		int gy = py + 62;
		Item hover = null;
		for (int r = 0; r < ROWS; r++) {
			for (int col = 0; col < COLS; col++) {
				int idx = (scroll + r) * COLS + col;
				if (idx >= shown.size()) break;
				Item it = shown.get(idx);
				int cx = gx + col * CELL, cy = gy + r * CELL;
				boolean hv = hit(cx, cy, CELL - 1, CELL - 1);
				String id = idOf(it);
				boolean locked = (mode == Mode.LOCK && cfg.lockedItems.contains(id)) || (mode == Mode.CLEAN && cfg.cleanHit.contains(id)) || (mode == Mode.INVSEE && cfg.ipItems.contains(id));
				boolean sel = it == selected;
				int bg = locked ? 0xAA2E7D32 : sel ? Ui.alpha(cfg.accent(), 0x99) : hv ? 0xCC2A2A3A : 0x88181824;
				Ui.rr(c, cx, cy, CELL - 1, CELL - 1, bg);
				c.drawItem(it.getDefaultStack(), cx + 3, cy + 3);
				if (locked && mode == Mode.LOCK) Ui.lock(c, cx + CELL - 11, cy - 1);
				else if (locked) c.fill(cx + CELL - 7, cy + 1, cx + CELL - 3, cy + 5, 0xFF4ADE80);
				if (mode == Mode.SCALE && cfg.lootScale.containsKey(id)) c.fill(cx + 1, cy + 1, cx + 4, cy + 4, cfg.accent());
				if (hv) hover = it;
				final Item f = it;
				add(cx, cy, CELL - 1, CELL - 1, () -> pick(f));
			}
		}

		int iy = gy + ROWS * CELL + 6;
		if (hover != null) {
			centered(c, hover.getName().getString(), px + pw / 2, iy, 0xFFFFFFFF);
		} else if (mode == Mode.INVSEE) {
			centered(c, "Diese Items werden im INVSEE+ Fenster aufgelistet · Aktiv: " + cfg.ipItems.size(), px + pw / 2, iy, 0xFF9999AA);
		} else if (mode == Mode.CLEAN) {
			centered(c, "Gewählte Items schlagen ohne Schwing-Animation nach vorne (wie Bedrock) · Aktiv: " + cfg.cleanHit.size(), px + pw / 2, iy, 0xFF9999AA);
		} else if (mode == Mode.LOCK) {
			centered(c, "Klick sperrt/entsperrt ein Item · Gesperrt: " + cfg.lockedItems.size(), px + pw / 2, iy, 0xFF9999AA);
		} else {
			centered(c, "Item anklicken, um seine Größe am Boden einzustellen", px + pw / 2, iy, 0xFF9999AA);
		}

		if (mode == Mode.CLEAN) {
			toggle(c, px + pw / 2 - 100, iy + 16, 200, 18, "Alle Items", cfg.cleanAll, () -> cfg.cleanAll = !cfg.cleanAll);
		}
		if (mode == Mode.SCALE) {
			int sy = iy + 16;
			slider(c, "all", px + 14, sy, 206, "Alle Items", 0.25f, 3.0f, cfg.lootScaleAll,
				v -> cfg.lootScaleAll = v, Screens::pctF);
			if (selected != null) {
				String id = idOf(selected);
				float cur = cfg.lootScaleFor(id);
				slider(c, "sel", px + 240, sy, 150, selected.getName().getString(), 0.25f, 3.0f, cur,
					v -> cfg.lootScale.put(id, v), Screens::pctF);
				btn(c, px + 396, sy + 8, 50, 16, "Reset", () -> cfg.lootScale.remove(id));
			} else {
				text(c, "Kein Item gewählt", px + 240, sy + 4, 0xFF777788);
			}
		}
	}

	private void pick(Item it) {
		if (mode == Mode.LOCK) {
			String id = idOf(it);
			if (!cfg.lockedItems.remove(id)) cfg.lockedItems.add(id);
		} else if (mode == Mode.INVSEE) {
			String id = idOf(it);
			if (!cfg.ipItems.remove(id)) cfg.ipItems.add(id);
		} else if (mode == Mode.CLEAN) {
			String id = idOf(it);
			if (!cfg.cleanHit.remove(id)) cfg.cleanHit.add(id);
		} else {
			selected = it;
		}
	}
}
