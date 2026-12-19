package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Textures;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.henrysmod.HenrysMod;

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
			catScroll = Math.max(0, Math.min(Math.max(0, Textures.CATS.length + Textures.GROUPS.length - ROWS), catScroll + d));
		} else {
			int rows = (vars(Textures.CATS[catIdx]).size() + COLS - 1) / COLS;
			varScroll = Math.max(0, Math.min(Math.max(0, rows - VIS), varScroll + d));
		}
	}

	/** Kategorie-Bild als echte Textur (scharf, nicht aus Pixel-Kacheln). */
	private static void icon(DrawContext c, String path, int x, int y, int size) {
		BufferedImage im = Textures.effectiveCached(path);
		if (im == null) return;
		int tw = im.getWidth(), th = im.getHeight();
		c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, net.minecraft.util.Identifier.of("minecraft", "textures/" + path + ".png"),
			x, y, 0f, 0f, size, size, tw, Math.min(tw, th), tw, th);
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

	/** Zeichnet die Vorschau einer Variante (glatt vorgerendert, ein Zeichenaufruf pro Bild). */
	private void preview(DrawContext c, Textures.Cat cat, String pack, int x, int y, int w, int h, int maxN) {
		Ui.rrad(c, x + w / 2 - (int) (w * 0.3f), (int) (y + h * 0.80f) - 3, (int) (w * 0.6f), 6, 3, 0x55000000);
		String key = cat.name() + "|" + pack + "|" + w + "x" + h;
		if (cat.name().equals("Effects")) {
			GlintPreview.draw(c, pack, cat.paths()[0], x, y, w, h);
		} else if (cat.name().equals("End Crystal")) {
			Mini3D.Face ob = Mini3D.Face.full(img(pack, "block/obsidian"));
			Previews.draw(c, key, Previews.CRYSTAL, null, new Mini3D.Face[]{ob, ob, ob, ob, ob, ob}, img(pack, cat.paths()[0]), x, y, w, h);
		} else if (cat.name().equals("Shield")) {
			// Schild: Vorderseite aus der Entity-Textur ausschneiden (12 x 22 Pixel bei 64 x 64)
			BufferedImage sh = img(pack, cat.paths()[0]);
			if (sh != null) {
				int k = Math.max(1, sh.getWidth() / 64);
				Previews.draw(c, key, Previews.ITEM, new Mini3D.Face[]{new Mini3D.Face(sh, k, k, 12 * k, 22 * k)}, null, null, x, y, w, h);
			}
		} else if (isBlock(cat)) {
			Previews.draw(c, key, Previews.BLOCK, blockFaces(cat, pack), null, null, x, y, w, h);
		} else {
			Previews.draw(c, key, Previews.ITEM, new Mini3D.Face[]{Mini3D.Face.full(img(pack, cat.paths()[0]))}, null, null, x, y, w, h);
		}
	}

	// --- Glint-Vorschau: Spieler mit verzauberter Rüstung, mit der Maus drehbar
	private net.minecraft.client.network.OtherClientPlayerEntity dummy;
	private float rot;
	private int lastMx;
	private int gx, gy, gw, gh;

	private void ensureDummy() {
		if (dummy != null || client.world == null || client.player == null) return;
		dummy = new net.minecraft.client.network.OtherClientPlayerEntity(client.world, client.player.getGameProfile());
		net.minecraft.item.Item[] armor = {net.minecraft.item.Items.DIAMOND_HELMET, net.minecraft.item.Items.DIAMOND_CHESTPLATE,
			net.minecraft.item.Items.DIAMOND_LEGGINGS, net.minecraft.item.Items.DIAMOND_BOOTS};
		net.minecraft.entity.EquipmentSlot[] slots = {net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
			net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET};
		for (int i = 0; i < 4; i++) {
			net.minecraft.item.ItemStack st = new net.minecraft.item.ItemStack(armor[i]);
			st.set(net.minecraft.component.DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
			dummy.equipStack(slots[i], st);
		}
		net.minecraft.item.ItemStack sword = new net.minecraft.item.ItemStack(net.minecraft.item.Items.NETHERITE_SWORD);
		sword.set(net.minecraft.component.DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
		dummy.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, sword);
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (gw <= 0) return;
		ensureDummy();
		if (dummy == null) return;
		int cxr = real(gx + gw / 2);
		float fake = cxr + Math.max(-140f, Math.min(140f, rot));
		InventoryScreen.drawEntity(c, real(gx), real(gy), real(gx + gw), real(gy + gh), Math.round(62 * s), 0.0625f,
			fake, (float) real(gy + gh / 3), dummy);
		gw = 0;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Texturen");
		btn(c, px + pw - 160, py + 8, 100, 18, "Selber pixeln", () ->
			client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.PIXEL)));

		// Kategorien links, in Gruppen, mit Bild
		java.util.List<Object> rows = new java.util.ArrayList<>();
		for (String[] g : Textures.GROUPS) {
			rows.add(g[0]);
			for (int k = 1; k < g.length; k++) rows.add(Textures.cat(g[k]));
		}
		for (int r = 0; r < ROWS; r++) {
			int i = catScroll + r;
			if (i >= rows.size()) break;
			int y = py + 34 + r * 21;
			Object o = rows.get(i);
			if (o instanceof String head) {
				text(c, head, px + 12, y + 8, cfg.accent());
				c.fill(px + 12, y + 18, px + 150, y + 19, Ui.alpha(cfg.accent(), 0x55));
				continue;
			}
			Textures.Cat ct = (Textures.Cat) o;
			int idx = java.util.Arrays.asList(Textures.CATS).indexOf(ct);
			boolean sel = idx == catIdx;
			boolean hv = hit(px + 10, y, 140, 19);
			Ui.rr(c, px + 10, y, 140, 19, sel ? Ui.alpha(cfg.accent(), 0xAA) : hv ? 0xEE262636 : 0xAA13131D);
			icon(c, ct.paths()[0], px + 13, y + 2, 15);
			text(c, ct.name(), px + 33, y + 6, 0xFFFFFFFF);
			String chosen = cfg.mix.get(ct.name());
			if (chosen != null && !chosen.isEmpty()) c.fill(px + 142, y + 8, px + 146, y + 12, 0xFF4ADE80);
			add(px + 10, y, 140, 19, () -> {
				if (catIdx != idx) {
					Previews.clear();
					GlintPreview.clear();
				}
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
		if (cat.name().equals("Effects") && pv != null) {
			// Mini-Skin mit dem Glint genau des Packs, über dem die Maus gerade ist
			GlintPreview.draw(c, pv.packId(), cat.paths()[0], rx, ry + 18, 160, 180);
			String lab = pv.label();
			while (textRenderer.getWidth(lab) > 148 && lab.length() > 3) lab = lab.substring(0, lab.length() - 2);
			c.drawTextWithShadow(textRenderer, lab, rx + 8, ry + 208, 0xFFFFFFFF);
			c.drawTextWithShadow(textRenderer, "Enchanting Glint", rx + 8, ry + 220, 0xFF9999AA);
		} else if (pv != null) {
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
			Previews.clear();
			GlintPreview.clear();
			status = Textures.applyAndReload();
		});
		if (!status.isEmpty()) text(c, status, px + 10, py + ph - 14, 0xFF9CFFB0);
		else text(c, "Alle Packs aus deinem resourcepacks-Ordner, auch nicht aktivierte.", px + 160, py + ph - 14, 0xFF777788);
	}
}
