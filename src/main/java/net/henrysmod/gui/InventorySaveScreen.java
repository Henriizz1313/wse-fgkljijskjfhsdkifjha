package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Snap;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;

public class InventorySaveScreen extends BaseScreen {
	private TextFieldWidget name;
	private int scroll;
	private static final int ROWS = 6;

	public InventorySaveScreen(Screen parent) {
		super("Inventory Save", parent);
		ph = 330;
	}

	@Override
	protected void setup() {
		String old = name != null ? name.getText() : "";
		name = makeField(px + 14, py + 56, 246, 18, "Name des Inventars");
		name.setText(old);
	}

	@Override
	protected void onScroll(double v) {
		int max = Math.max(0, cfg.snaps.size() - ROWS);
		scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(v)));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Inventory Save");
		text(c, "Dein Inventar wird gespeichert", px + 14, py + 38, 0xFFAAAAB8);
		name.render(c, mx, my, delta);
		btn(c, px + 266, py + 56, 86, 18, "Speichern", () -> {
			if (client.player == null) return;
			String n = name.getText().trim();
			if (n.isEmpty()) n = "Inventar " + (cfg.snaps.size() + 1);
			cfg.snaps.add(Snap.fromPlayer(client.player.getInventory(), n));
			cfg.activeSnap = cfg.snaps.size() - 1;
			name.setText("");
			Config.save();
		});
		btn(c, px + 358, py + 56, 88, 18, "Umbenennen", () -> {
			String n = name.getText().trim();
			if (n.isEmpty() || cfg.activeSnap < 0 || cfg.activeSnap >= cfg.snaps.size()) return;
			cfg.snaps.get(cfg.activeSnap).name = n;
			Config.save();
		});

		int ly = py + 84;
		if (cfg.snaps.isEmpty()) text(c, "Noch nichts gespeichert.", px + 14, ly + 6, 0xFF777788);
		for (int r = 0; r < ROWS; r++) {
			int idx = scroll + r;
			if (idx >= cfg.snaps.size()) break;
			Snap sn = cfg.snaps.get(idx);
			int y = ly + r * 24;
			boolean sel = idx == cfg.activeSnap;
			boolean hv = hit(px + 14, y, pw - 62, 20);
			if (sel) Ui.rr(c, px + 13, y - 1, pw - 60, 22, cfg.accent());
			Ui.rr(c, px + 14, y, pw - 62, 20, hv ? 0xEE262636 : 0xEE13131D);
			String label = sn.name + (sn.layout.equals("grid") ? "  (InvSee)" : "");
			text(c, label, px + 22, y + 6, 0xFFFFFFFF);
			final int i = idx;
			add(px + 14, y, pw - 62, 20, () -> {
				cfg.activeSnap = i;
				name.setText(cfg.snaps.get(i).name);
			});
			btn(c, px + pw - 42, y, 28, 20, "×", () -> {
				cfg.snaps.remove(i);
				if (cfg.activeSnap == i) cfg.activeSnap = -1;
				else if (cfg.activeSnap > i) cfg.activeSnap--;
				Config.save();
			});
		}

		int by = py + ph - 60;
		toggle(c, px + 14, by + 12, 200, 20, "Vorschau anzeigen", cfg.showPreview, () -> cfg.showPreview = !cfg.showPreview);
		slider(c, "pv", px + 240, by + 6, 200, "Vorschau-Größe", 0.4f, 2.5f, cfg.previewScale, v -> cfg.previewScale = v, Screens::pctF);
		text(c, "Klick auf ein Inventar zeigt es neben deinem Inventar · Mausrad = Größe", px + 14, py + ph - 18, 0xFF777788);
	}
}
