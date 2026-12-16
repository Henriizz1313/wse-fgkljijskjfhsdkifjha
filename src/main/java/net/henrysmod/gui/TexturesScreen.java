package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Textures;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Texturen: alle Packs (auch nicht aktivierte) pro Kategorie ansehen, mischen und als "Henriizz Mix" anwenden. */
public class TexturesScreen extends BaseScreen {
	private int catIdx;
	private int catScroll, varScroll;
	private String status = "";
	private final Map<String, List<Textures.Variant>> cache = new HashMap<>();
	private static final int ROWS = 14, CARD_W = 128, CARD_H = 122, COLS = 2, VIS = 2;

	public TexturesScreen(Screen parent) {
		super("Texturen", parent);
		pw = 600;
		ph = 352;
	}

	private List<Textures.Variant> vars(Textures.Cat c) {
		return cache.computeIfAbsent(c.name(), k -> Textures.variants(c));
	}

	@Override
	protected void onScroll(double v) {
		int d = -(int) Math.signum(v);
		if (mx < px + 160) {
			catScroll = Math.max(0, Math.min(Math.max(0, Textures.CATS.length - ROWS), catScroll + d));
		} else {
			int rows = (vars(Textures.CATS[catIdx]).size() + COLS - 1) / COLS;
			varScroll = Math.max(0, Math.min(Math.max(0, rows - VIS), varScroll + d));
		}
	}

	private static BufferedImage img(String pack, String path) {
		BufferedImage i = Textures.image(pack, path);
		return i != null ? i : Textures.effectiveCached(path);
	}

	private static Mini3D.Face[] blockFaces(Textures.Cat cat, String pack) {
		switch (cat.name()) {
			case "TNT" -> {
				Mini3D.Face side = Mini3D.Face.full(img(pack, "block/tnt_side"));
				return new Mini3D.Face[]{Mini3D.Face.full(img(pack, "block/tnt_top")), Mini3D.Face.full(img(pack, "block/tnt_bottom")), side, side, side, side};
			}
			case "Respawn Anchor" -> {
				Mini3D.Face side = Mini3D.Face.full(img(pack, "block/respawn_anchor_side4"));
				return new Mini3D.Face[]{Mini3D.Face.full(img(pack, "block/respawn_anchor_top")), Mini3D.Face.full(img(pack, "block/respawn_anchor_bottom")), side, side, side, side};
			}
			default -> {
				Mini3D.Face f = Mini3D.Face.full(img(pack, cat.paths()[0]));
				return new Mini3D.Face[]{f, f, f, f, f, f};
			}
		}
	}

	private static boolean isBlock(Textures.Cat cat) {
		return switch (cat.name()) {
			case "Obsidian", "Glowstone", "Respawn Anchor", "TNT" -> true;
			default -> false;
		};
	}

	/** Zeichnet die Vorschau einer Variante in ein Rechteck (Bühne mit Schatten, drehendes Objekt). */
	private void preview(DrawContext c, Textures.Cat cat, String pack, int x, int y, int w, int h, int maxN) {
		double t = Util.getMeasuringTimeMs() / 1000.0;
		float cx = x + w / 2f;
		float floor = y + h * 0.78f;
		Ui.rrad(c, (int) (cx - w * 0.3f), (int) floor - 3, (int) (w * 0.6f), 6, 3, 0x55000000);
		float unit = Math.min(w, h) * 0.30f;
		if (cat.name().equals("End Crystal")) {
			Mini3D.Face ob = Mini3D.Face.full(img(pack, "block/obsidian"));
			Mini3D.cube(c, cx, floor - unit * 0.45f, unit * 0.95f, Math.toRadians(45), Math.toRadians(28), new Mini3D.Face[]{ob, ob, ob, ob, ob, ob}, maxN, 1f);
			float bob = (float) Math.sin(t * 2.0) * unit * 0.12f;
			Mini3D.crystal(c, cx, floor - unit * 1.75f + bob, unit * 1.05f, t, img(pack, cat.paths()[0]), maxN);
		} else if (isBlock(cat)) {
			Mini3D.cube(c, cx, floor - unit * 0.9f, unit * 1.25f, t * 0.8, Math.toRadians(26), blockFaces(cat, pack), maxN, 1f);
		} else {
			BufferedImage im = img(pack, cat.paths()[0]);
			float bob = (float) Math.sin(t * 2.0) * unit * 0.1f;
			float spin = (float) Math.abs(Math.cos(t * 1.2));
			int s = (int) (unit * 1.7f);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, floor - s * 0.65f + bob);
			c.getMatrices().scale(Math.max(0.15f, spin), 1f);
			Textures.draw(c, im, -s / 2, -s / 2, s);
			c.getMatrices().popMatrix();
		}
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Texturen");
		btn(c, px + pw - 160, py + 8, 100, 18, "Selber pixeln", () ->
			client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.PIXEL)));

		// Kategorien links, mit Bild
		for (int r = 0; r < ROWS; r++) {
			int i = catScroll + r;
			if (i >= Textures.CATS.length) break;
			int y = py + 34 + r * 21;
			boolean sel = i == catIdx;
			boolean hv = hit(px + 10, y, 140, 19);
			Ui.rr(c, px + 10, y, 140, 19, sel ? Ui.alpha(cfg.accent(), 0xAA) : hv ? 0xEE262636 : 0xAA13131D);
			Textures.draw(c, Textures.effectiveCached(Textures.CATS[i].paths()[0]), px + 13, y + 2, 15);
			text(c, Textures.CATS[i].name(), px + 33, y + 6, 0xFFFFFFFF);
			String chosen = cfg.mix.get(Textures.CATS[i].name());
			if (chosen != null && !chosen.isEmpty()) c.fill(px + 142, y + 8, px + 146, y + 12, 0xFF4ADE80);
			final int idx = i;
			add(px + 10, y, 140, 19, () -> {
				catIdx = idx;
				varScroll = 0;
			});
		}

		Textures.Cat cat = Textures.CATS[catIdx];
		List<Textures.Variant> vs = vars(cat);
		text(c, cat.name() + " – " + vs.size() + " Pack(s)", px + 160, py + 34, cfg.accent());
		Textures.Variant hovered = null;
		String selected = cfg.mix.get(cat.name());
		if (vs.isEmpty()) text(c, "Keine Texturen gefunden.", px + 160, py + 54, 0xFF777788);
		for (int i = 0; i < vs.size(); i++) {
			int row = i / COLS - varScroll;
			if (row < 0 || row >= VIS) continue;
			int x = px + 160 + (i % COLS) * (CARD_W + 6), y = py + 48 + row * (CARD_H + 6);
			Textures.Variant v = vs.get(i);
			boolean sel = v.packId().equals(selected);
			boolean hv = hit(x, y, CARD_W, CARD_H);
			if (hv) hovered = v;
			Ui.rrad(c, x - 1, y - 1, CARD_W + 2, CARD_H + 2, 8, sel ? 0xFF5EE6B4 : hv ? Ui.alpha(cfg.accent(), 0xCC) : 0x55FFFFFF);
			Ui.rrad(c, x, y, CARD_W, CARD_H, 8, 0xFF1C1C22);
			c.fillGradient(x + 3, y + 3, x + CARD_W - 3, y + CARD_H - 34, 0xFF2E2E36, 0xFF201E22);
			preview(c, cat, v.packId(), x, y + 2, CARD_W, CARD_H - 36, 8);
			String lab = v.label();
			while (textRenderer.getWidth(lab) > CARD_W - 30 && lab.length() > 3) lab = lab.substring(0, lab.length() - 2);
			c.drawTextWithShadow(textRenderer, lab, x + 8, y + CARD_H - 28, 0xFFFFFFFF);
			c.drawTextWithShadow(textRenderer, cat.name(), x + 8, y + CARD_H - 16, 0xFF9999AA);
			if (sel) {
				Ui.rrad(c, x + CARD_W - 22, y + CARD_H - 24, 16, 16, 8, 0xFF5EE6B4);
				c.drawCenteredTextWithShadow(textRenderer, "✔", x + CARD_W - 14, y + CARD_H - 20, 0xFF103020);
			}
			add(x, y, CARD_W, CARD_H, () -> {
				cfg.mix.put(cat.name(), v.packId());
				Config.save();
			});
		}

		// große Vorschau rechts
		int rx = px + 430, ry = py + 34;
		Ui.rrad(c, rx, ry, 160, 256, 8, 0xFF1C1C22);
		c.fillGradient(rx + 3, ry + 3, rx + 157, ry + 200, 0xFF30303A, 0xFF1E1C22);
		text(c, "Vorschau", rx + 8, ry + 6, 0xFF8888A0);
		Textures.Variant pv = hovered != null ? hovered : vs.stream().filter(v -> v.packId().equals(selected)).findFirst().orElse(vs.isEmpty() ? null : vs.get(0));
		if (pv != null) {
			preview(c, cat, pv.packId(), rx, ry + 14, 160, 186, 16);
			String lab = pv.label();
			while (textRenderer.getWidth(lab) > 148 && lab.length() > 3) lab = lab.substring(0, lab.length() - 2);
			c.drawTextWithShadow(textRenderer, lab, rx + 8, ry + 208, 0xFFFFFFFF);
			c.drawTextWithShadow(textRenderer, cat.name(), rx + 8, ry + 220, 0xFF9999AA);
		}

		btn(c, px + 160, py + ph - 38, 150, 22, "Auswahl zurücksetzen", () -> {
			cfg.mix.remove(cat.name());
			Config.save();
		});
		btn(c, px + pw - 170, py + ph - 38, 160, 22, "Alles anwenden", () -> {
			Config.save();
			status = Textures.applyAndReload();
		});
		if (!status.isEmpty()) text(c, status, px + 10, py + ph - 14, 0xFF9CFFB0);
		else text(c, "Alle Packs aus deinem resourcepacks-Ordner, auch nicht aktivierte.", px + 160, py + ph - 14, 0xFF777788);
	}
}
