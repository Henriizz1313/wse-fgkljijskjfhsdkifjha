package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Textures;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Texturen: alle Packs pro Kategorie ansehen, Varianten mischen und als Pack "Henriizz Mix" anwenden. */
public class TexturesScreen extends BaseScreen {
	private int catIdx;
	private int catScroll, varScroll;
	private String status = "";
	private final Map<String, List<Textures.Variant>> cache = new HashMap<>();
	private static final int ROWS = 15, CARD_W = 84, CARD_H = 88;

	public TexturesScreen(Screen parent) {
		super("Texturen", parent);
		pw = 560;
		ph = 346;
	}

	private List<Textures.Variant> vars(Textures.Cat c) {
		return cache.computeIfAbsent(c.name(), k -> Textures.variants(c));
	}

	@Override
	protected void onScroll(double v) {
		int d = -(int) Math.signum(v);
		if (mx < px + 150) {
			catScroll = Math.max(0, Math.min(Math.max(0, Textures.CATS.length - ROWS), catScroll + d));
		} else {
			int rows = (vars(Textures.CATS[catIdx]).size() + 2) / 3;
			varScroll = Math.max(0, Math.min(Math.max(0, rows - 3), varScroll + d));
		}
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Texturen");
		btn(c, px + pw - 160, py + 8, 100, 18, "Selber pixeln", () ->
			client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.PIXEL)));

		// Kategorien links
		for (int r = 0; r < ROWS; r++) {
			int i = catScroll + r;
			if (i >= Textures.CATS.length) break;
			int y = py + 34 + r * 20;
			boolean sel = i == catIdx;
			boolean hv = hit(px + 10, y, 130, 18);
			Ui.rr(c, px + 10, y, 130, 18, sel ? Ui.alpha(cfg.accent(), 0xAA) : hv ? 0xEE262636 : 0xAA13131D);
			String chosen = cfg.mix.get(Textures.CATS[i].name());
			text(c, Textures.CATS[i].name(), px + 16, y + 5, 0xFFFFFFFF);
			if (chosen != null && !chosen.isEmpty()) c.fill(px + 132, y + 7, px + 136, y + 11, 0xFF4ADE80);
			final int idx = i;
			add(px + 10, y, 130, 18, () -> {
				catIdx = idx;
				varScroll = 0;
			});
		}

		// Varianten in der Mitte
		Textures.Cat cat = Textures.CATS[catIdx];
		List<Textures.Variant> vs = vars(cat);
		text(c, cat.name() + " – " + vs.size() + " Variante(n)", px + 150, py + 34, cfg.accent());
		Textures.Variant hovered = null;
		String selected = cfg.mix.get(cat.name());
		if (vs.isEmpty()) text(c, "Keine Texturen gefunden.", px + 150, py + 54, 0xFF777788);
		for (int i = 0; i < vs.size(); i++) {
			int row = i / 3 - varScroll;
			if (row < 0 || row >= 3) continue;
			int x = px + 150 + (i % 3) * (CARD_W + 4), y = py + 50 + row * (CARD_H + 4);
			Textures.Variant v = vs.get(i);
			boolean sel = v.packId().equals(selected);
			boolean hv = hit(x, y, CARD_W, CARD_H);
			if (hv) hovered = v;
			if (sel) Ui.rr(c, x - 1, y - 1, CARD_W + 2, CARD_H + 2, 0xFF4ADE80);
			Ui.rr(c, x, y, CARD_W, CARD_H, hv ? 0xEE262636 : 0xEE13131D);
			Textures.draw(c, Textures.image(v.packId(), cat.paths()[0]), x + 18, y + 6, 48);
			String lab = v.label();
			while (textRenderer.getWidth(lab) > CARD_W - 6 && lab.length() > 3) lab = lab.substring(0, lab.length() - 2);
			c.drawCenteredTextWithShadow(textRenderer, lab, x + CARD_W / 2, y + 62, 0xFFFFFFFF);
			if (sel) c.drawCenteredTextWithShadow(textRenderer, "✔", x + CARD_W / 2, y + 74, 0xFF4ADE80);
			add(x, y, CARD_W, CARD_H, () -> {
				cfg.mix.put(cat.name(), v.packId());
				Config.save();
			});
		}

		// Vorschau rechts
		int rx = px + 420, ry = py + 34;
		Ui.rr(c, rx, ry, 130, 250, 0xCC10101A);
		text(c, "Vorschau", rx + 6, ry + 5, 0xFF8888A0);
		Textures.Variant pv = hovered != null ? hovered : vs.stream().filter(v -> v.packId().equals(selected)).findFirst().orElse(vs.isEmpty() ? null : vs.get(0));
		if (pv != null) {
			Textures.draw(c, Textures.image(pv.packId(), cat.paths()[0]), rx + 17, ry + 20, 96);
			String lab = pv.label();
			while (textRenderer.getWidth(lab) > 120 && lab.length() > 3) lab = lab.substring(0, lab.length() - 2);
			c.drawCenteredTextWithShadow(textRenderer, lab, rx + 65, ry + 120, cfg.accent());
			int shown = 0;
			for (int k = 1; k < cat.paths().length && shown < 8; k++) {
				var img = Textures.image(pv.packId(), cat.paths()[k]);
				if (img == null) continue;
				int tx = rx + 8 + (shown % 4) * 30, ty = ry + 140 + (shown / 4) * 34;
				Textures.draw(c, img, tx, ty, 26);
				shown++;
			}
		}

		btn(c, px + 150, py + ph - 38, 150, 22, "Auswahl zurücksetzen", () -> {
			cfg.mix.remove(cat.name());
			Config.save();
		});
		btn(c, px + pw - 170, py + ph - 38, 160, 22, "Alles anwenden", () -> {
			Config.save();
			status = Textures.applyAndReload();
		});
		if (!status.isEmpty()) text(c, status, px + 10, py + ph - 14, 0xFF9CFFB0);
		text(c, "Das Pack \"" + Textures.MIX_NAME + "\" wird automatisch erstellt und aktiviert.", px + 150, py + ph - 14, 0xFF777788);
	}
}
