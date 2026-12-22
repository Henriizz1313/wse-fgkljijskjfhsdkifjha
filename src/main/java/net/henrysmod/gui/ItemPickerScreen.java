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
	public enum Mode { LOCK, SCALE, CLEAN, INVSEE, PIXEL }

	private static final int COLS = 19, ROWS = 8, CELL = 22;
	private static List<Item> ALL;

	private final Mode mode;
	private TextFieldWidget search;
	private List<Item> shown = new ArrayList<>();
	private int scroll;
	private float anim;
	private Item selected;
	private boolean popup;
	private String note = "";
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
			case PIXEL -> "Selber pixeln";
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
		anim = glide(anim, scroll);
		boolean still = anim == scroll;
		int first = (int) anim;
		c.enableScissor(gx - 2, gy - 2, gx + COLS * CELL + 2, gy + ROWS * CELL + 1);
		for (int r = 0; r <= ROWS; r++) {
			for (int col = 0; col < COLS; col++) {
				int idx = (first + r) * COLS + col;
				if (idx >= shown.size()) break;
				Item it = shown.get(idx);
				int cx = gx + col * CELL, cy = gy + Math.round((first + r - anim) * CELL);
				boolean hv = still && r < ROWS && hit(cx, cy, CELL - 1, CELL - 1);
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
				if (!popup && still && r < ROWS) add(cx, cy, CELL - 1, CELL - 1, () -> pick(f));
			}
		}

		c.disableScissor();
		int rowsAll = (shown.size() + COLS - 1) / COLS;
		if (rowsAll > ROWS) {
			int gh = ROWS * CELL - 2, bh = Math.max(14, gh * ROWS / rowsAll);
			Ui.rrad(c, px + pw - 9, gy, 4, gh, 2, 0x33FFFFFF);
			Ui.rrad(c, px + pw - 9, gy + Math.round((gh - bh) * anim / (rowsAll - ROWS)), 4, bh, 2, cfg.accent());
		}
		if (shown.isEmpty()) centered(c, "Kein Item gefunden", px + pw / 2, gy + 60, 0xFF9999AA);
		int iy = gy + ROWS * CELL + 6;
		if (mode == Mode.PIXEL && !note.isEmpty()) {
			centered(c, note, px + pw / 2, iy, 0xFFFF7070);
		} else if (hover != null) {
			centered(c, hover.getName().getString(), px + pw / 2, iy, 0xFFFFFFFF);
		} else if (mode == Mode.PIXEL) {
			centered(c, note.isEmpty() ? "Wähle ein Item, dessen Textur du selbst pixeln willst" : note, px + pw / 2, iy, 0xFF9999AA);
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
			slider(c, "all", px + pw / 2 - 103, iy + 16, 206, "Alle Items", 0.25f, 3.0f, cfg.lootScaleAll,
				v -> cfg.lootScaleAll = v, Screens::pctF);
		}
		if (mode == Mode.INVSEE) {
			text(c, "Neu laden: ↻ im Fenster anklicken.", px + 20, iy + 22, 0xFF9999AA);
		}
		if (popup && selected != null) drawPopup(c);
	}

	/** Kleines Fenster: Größe eines Items am Boden mit Vorschau. */
	private void drawPopup(DrawContext c) {
		int w = 300, h = 170, x = px + (pw - w) / 2, y = py + 70;
		Ui.rr(c, x - 2, y - 2, w + 4, h + 4, cfg.accent());
		Ui.rr(c, x, y, w, h, 0xF6101018);
		add(x, y, w, h, () -> {
		});
		String id = idOf(selected);
		text(c, selected.getName().getString(), x + 12, y + 10, 0xFFFFFFFF);
		float cur = cfg.lootScaleFor(id);
		slider(c, "sel", x + 12, y + 34, 150, "Größe am Boden", 0.25f, 3.0f, cur, v -> cfg.lootScale.put(id, v), Screens::pctF);
		btn(c, x + 12, y + 70, 150, 18, "Zurücksetzen", () -> cfg.lootScale.remove(id));
		btn(c, x + 12, y + h - 30, 150, 20, "Fertig", () -> popup = false);
		// Vorschau: Item auf dem Boden
		int bx = x + 176, by = y + 12, bw = 112, bh = h - 24;
		Ui.rr(c, bx, by, bw, bh, 0xCC1A1A24);
		int ground = by + bh - 24;
		c.fill(bx + 8, ground, bx + bw - 8, ground + 4, 0xFF3A2E22);
		float sc = 2.2f * cur;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(bx + bw / 2f, ground - 8f * sc);
		c.getMatrices().scale(sc, sc);
		c.drawItem(selected.getDefaultStack(), -8, -8);
		c.getMatrices().popMatrix();
	}

	/** Sucht die passende Textur zu einem Item: zuerst als Item, dann als Block (auch Seiten-/Oberflächen-Varianten). */
	static String pixelPath(String p) {
		String[] cands = {
			"item/" + p, "block/" + p, "item/" + p + "_standby", "item/" + p + "_00", "item/" + p + "_0",
			"block/" + p + "_side", "block/" + p + "_front", "block/" + p + "_top", "block/" + p + "_side0",
			"block/" + p + "_still", "block/" + p.replace("_block", ""), "item/" + p.replace("_spawn_egg", ""),
			"block/" + p + "s", "block/" + p.replace("waxed_", ""), "entity/" + p + "/" + p, "entity/" + p,
		};
		for (String c : cands) if (net.henrysmod.Textures.exists(c)) return c;
		return null;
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
		} else if (mode == Mode.PIXEL) {
			String id = idOf(it);
			String p = id.substring(id.indexOf(':') + 1);
			String path = pixelPath(p);
			if (path == null) note = "Für \"" + it.getName().getString() + "\" wurde keine Textur gefunden.";
			else {
				note = "";
				client.setScreen(new PixelEditorScreen(this, path));
			}
		} else {
			selected = it;
			popup = true;
		}
	}
}
