package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.InvSeePlus;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;

/** INVSEE+: links die Items wählen, rechts sofort sehen, wie das Fenster aussieht. */
public class InvSeePlusScreen extends GridScreen {
	public InvSeePlusScreen(Screen parent) {
		super("INVSEE+", parent, 14, 44, 13, 10, "Im Fenster");
		pw = 14 + 13 * CELL + 22 + 10 + 260 + 14;
		ph = 44 + 10 * CELL + 60 + 14;
	}

	@Override
	protected boolean marked(String id) {
		return cfg.ipItems.contains(id);
	}

	@Override
	protected void pick(Item it, String id) {
		if (!cfg.ipItems.remove(id)) cfg.ipItems.add(id);
		InvSeePlus.itemsChanged();
		Config.save();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "INVSEE+");
		grid(c, delta);
		int w = 260, x = px + pw - 14 - w, y = py + 44, h = gridH() - 84;
		Ui.card(c, x, y, w, h, 12, 0f);
		Ui.glowDot(c, x + w / 2, y + h / 2, 300, Ui.alpha(cfg.accent(), 0x30));
		InvSeePlus.View v = InvSeePlus.sample();
		int vh = InvSeePlus.height(v);
		float k = Math.min((w - 24f) / InvSeePlus.W0, (h - 24f) / vh);
		k = Math.min(k, 1.25f);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + (w - InvSeePlus.W0 * k) / 2f, y + (h - vh * k) / 2f);
		c.getMatrices().scale(k, k);
		InvSeePlus.paint(c, v, -1, -1);
		c.getMatrices().popMatrix();
		int by = y + h + 8;
		panel(c, x, by, w, 76, null);
		slider(c, "ips", x + 12, by + 9, w - 24, "Größe des Fensters", 0.5f, 2f, cfg.ipScale, f -> cfg.ipScale = f, Screens::pctF);
		int hw = (w - 30) / 2;
		toggle(c, x + 12, by + 33, hw, 18, "Fenster zeigen", cfg.ipOpen, () -> cfg.ipOpen = !cfg.ipOpen);
		btn(c, x + 18 + hw, by + 33, hw, 18, "Position zurück", () -> {
			cfg.ipX = 6;
			cfg.ipY = 40;
		});
		centeredFit(c, "/invsee Name im Chat füllt das Fenster · oben ziehen = verschieben", x + w / 2, by + 60, w - 16, 0xFF8080A0);
	}
}
