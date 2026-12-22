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

/** Item-Auswahl mit Suchleiste. CLEAN = Clean Hit, PIXEL = Textur selbst malen, CHOOSE = ein Item wählen und zurück. */
public class ItemPickerScreen extends BaseScreen {
	public enum Mode { CLEAN, PIXEL, CHOOSE }

	private static final int COLS = 19, ROWS = 8, CELL = 22;
	private static List<Item> ALL;

	private final Mode mode;
	private java.util.function.Consumer<Item> choose;
	private TextFieldWidget search;
	private List<Item> shown = new ArrayList<>();
	private int scroll;
	private float anim;
	private String note = "";
	private String lastQuery = "";

	public ItemPickerScreen(Screen parent, Mode mode) {
		super(titleOf(mode), parent);
		this.mode = mode;
		pw = 460;
		ph = 304;
	}

	/** Ein Item wählen: ruft choose auf und geht zurück. */
	public ItemPickerScreen(Screen parent, java.util.function.Consumer<Item> choose) {
		this(parent, Mode.CHOOSE);
		this.choose = choose;
	}

	private static String titleOf(Mode m) {
		return m == Mode.CLEAN ? "Clean Hit" : m == Mode.CHOOSE ? "Item wählen" : "Selber pixeln";
	}

	static String idOf(Item it) {
		return Registries.ITEM.getId(it).toString();
	}

	static List<Item> all() {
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
				boolean locked = mode == Mode.CLEAN && cfg.cleanHit.contains(id);
				int bg = locked ? 0xAA2E7D32 : hv ? 0xCC2A2A3A : 0x88181824;
				Ui.rr(c, cx, cy, CELL - 1, CELL - 1, bg);
				c.drawItem(it.getDefaultStack(), cx + 3, cy + 3);
				if (locked) c.fill(cx + CELL - 7, cy + 1, cx + CELL - 3, cy + 5, 0xFF4ADE80);
				if (hv) hover = it;
				final Item f = it;
				if (still && r < ROWS) add(cx, cy, CELL - 1, CELL - 1, () -> pick(f));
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
		} else if (mode == Mode.CHOOSE) {
			centered(c, "Klick auf das Item, mit dem geschlagen werden soll", px + pw / 2, iy, 0xFF9999AA);
		} else if (mode == Mode.CLEAN) {
			centered(c, "Gewählte Items schlagen ohne Schwing-Animation nach vorne (wie Bedrock) · Aktiv: " + cfg.cleanHit.size(), px + pw / 2, iy, 0xFF9999AA);
		}

		if (mode == Mode.CLEAN) {
			toggle(c, px + pw / 2 - 100, iy + 16, 200, 18, "Alle Items", cfg.cleanAll, () -> cfg.cleanAll = !cfg.cleanAll);
		}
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
		if (mode == Mode.CHOOSE) {
			choose.accept(it);
			close();
			return;
		}
		if (mode == Mode.CLEAN) {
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
		}
	}
}
