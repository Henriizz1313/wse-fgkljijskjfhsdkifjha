package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Textures;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Util;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HENRIIZZ Styles: alle Texturen (Packs aus dem Ordner, eingebaute Farb-Styles und Ersatz-Designs) pro Kategorie,
 * im Vollbild mit Suche und animiertem Hintergrund zur Auswahl.
 */
public class TexturesScreen extends BaseScreen {
	private int catIdx;
	private int catScroll, varScroll, bgScroll;
	/** weiches Scrollen (Zeilen) und Wisch-Übergang beim Kategorie-Wechsel */
	private float varAnim, catAnim;
	private long wipeAt, lastFrame;
	private int wipeDir = 1;
	private boolean bgOpen;
	private String status = "";
	private String query = "";
	private TextFieldWidget search;
	private final Map<String, List<Textures.Variant>> cache = new HashMap<>();
	private static final int CW = 62, CH = 74, GAP = 6, SIDE = 156, ROW = 18;

	public TexturesScreen(Screen parent) {
		super("Styles", parent);
		pw = 600;
		ph = 352;
		glass = true;
	}

	@Override
	protected void init() {
		pw = 600;
		ph = 352;
		super.init();
		px = 6;
		py = 6;
		pw = vw - 12;
		ph = vh - 12;
		wipeAt = Util.getMeasuringTimeMs();
		search = makeField(px + pw - 190, py + 9, 150, 16, "Suchen ... (z.B. Winter)");
		search.setText(query);
		search.setChangedListener(t -> {
			query = t;
			varScroll = 0;
		});
	}

	private List<Textures.Variant> vars(Textures.Cat c) {
		return cache.computeIfAbsent(c.name(), k -> Textures.variants(c));
	}

	private List<Textures.Variant> filtered(Textures.Cat c) {
		List<Textures.Variant> out = new ArrayList<>();
		for (Textures.Variant v : vars(c)) if (v.matches(query)) out.add(v);
		return out;
	}

	private int mainX() {
		return px + SIDE + 14;
	}

	private int cols() {
		return Math.max(1, (px + pw - 18 - mainX() + GAP) / (CW + GAP));
	}

	private int visRows() {
		return Math.max(1, (py + ph - 40 - (py + 56)) / (CH + GAP));
	}

	@Override
	protected void onScroll(double v) {
		int d = -(int) Math.signum(v);
		if (bgOpen) {
			bgScroll = Math.max(0, bgScroll + d);
		} else if (mx < mainX()) {
			catScroll = Math.max(0, catScroll + d);
		} else {
			int rows = (filtered(Textures.CATS[catIdx]).size() + cols() - 1) / cols();
			varScroll = Math.max(0, Math.min(Math.max(0, rows - visRows()), varScroll + d));
		}
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		Backgrounds.drawBg(c, cfg.stylesBg, 0, 0, width, height, Util.getMeasuringTimeMs() / 1000.0);
		super.render(c, mouseX, mouseY, delta);
	}

	/** Kategorie-Bild als echte Textur (scharf). */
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
			case "Obsidian", "Glowstone", "Respawn Anchor", "TNT", "Cobblestone" -> true;
			default -> false;
		};
	}

	/** Stille, scharfe Vorschau einer Variante. */
	private void preview(DrawContext c, Textures.Cat cat, String pack, int x, int y, int w, int h) {
		if (cat.name().equals("Effects")) {
			GlintPreview.draw(c, pack, cat.paths()[0], x, y, w, h);
		} else if (cat.name().equals("End Crystal")) {
			Previews.draw(c, null, Previews.CRYSTAL, null, null, img(pack, cat.paths()[0]), x, y, w, h);
		} else if (cat.name().equals("Shield")) {
			BufferedImage sh = img(pack, cat.paths()[0]);
			if (sh != null) {
				int k = Math.max(1, sh.getWidth() / 64);
				Previews.draw(c, null, Previews.ITEM, new Mini3D.Face[]{new Mini3D.Face(sh, k, k, 12 * k, 22 * k)}, null, null, x, y, w, h);
			}
		} else if (isBlock(cat)) {
			Previews.draw(c, null, Previews.BLOCK, blockFaces(cat, pack), null, null, x, y, w, h);
		} else {
			Previews.draw(c, null, Previews.ITEM, new Mini3D.Face[]{Mini3D.Face.full(img(pack, cat.paths()[0]))}, null, null, x, y, w, h);
		}
	}

	private void small(DrawContext c, String t, int cx, int y, int maxW, int color) {
		float sc = 0.75f;
		String s = t;
		while (textRenderer.getWidth(s) * sc > maxW && s.length() > 3) s = s.substring(0, s.length() - 2);
		if (!s.equals(t)) s = s + "…";
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, y);
		c.getMatrices().scale(sc, sc);
		c.drawCenteredTextWithShadow(textRenderer, s, 0, 0, color);
		c.getMatrices().popMatrix();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		if (cfg.mix == null) cfg.mix = new HashMap<>();
		int acc = cfg.accent();
		// ---- Kopfzeile ----
		btn(c, px + 10, py + 8, 54, 18, "‹ Zurück", this::close);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + 74, py + 10);
		c.getMatrices().scale(1.5f, 1.5f);
		c.drawTextWithShadow(textRenderer, "Styles", 0, 0, acc);
		c.getMatrices().popMatrix();
		String bgName = Backgrounds.label(cfg.stylesBg);
		btn(c, px + pw - 330, py + 8, 132, 18, "Hintergrund: " + (bgName.length() > 12 ? bgName.substring(0, 11) + "…" : bgName), () -> {
			bgOpen = !bgOpen;
			bgScroll = 0;
		});
		Ui.rrad(c, px + pw - 194, py + 7, 158, 20, 6, 0x900C0C12);
		search.render(c, mx, my, delta);
		btn(c, px + pw - 28, py + 8, 18, 18, "×", () -> client.setScreen(null));
		c.fill(px + 10, py + 31, px + pw - 10, py + 32, Ui.alpha(acc, 0x50));

		// ---- Kategorien links ----
		int sx = px + 8, sy = py + 38, sh = ph - 38 - 36;
		Ui.rrad(c, sx, sy, SIDE, sh, 8, 0x660C0C12);
		List<Object> rows = new ArrayList<>();
		for (String[] g : Textures.GROUPS) {
			rows.add(g[0]);
			for (int k = 1; k < g.length; k++) rows.add(Textures.cat(g[k]));
		}
		int vis = (sh - 8) / ROW;
		catScroll = Math.max(0, Math.min(Math.max(0, rows.size() - vis), catScroll));
		long nowMs = Util.getMeasuringTimeMs();
		float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (nowMs - lastFrame) / 1000f);
		lastFrame = nowMs;
		float ease = 1 - (float) Math.exp(-dt * 16);
		catAnim += (catScroll - catAnim) * ease;
		if (Math.abs(catScroll - catAnim) < 0.002f) catAnim = catScroll;
		varAnim += (varScroll - varAnim) * ease;
		if (Math.abs(varScroll - varAnim) < 0.002f) varAnim = varScroll;
		c.enableScissor(sx, sy + 2, sx + SIDE, sy + sh - 2);
		int firstRow = (int) Math.floor(catAnim);
		for (int r = -1; r <= vis; r++) {
			int i = firstRow + r;
			if (i < 0 || i >= rows.size()) continue;
			int y = sy + 4 + Math.round((i - catAnim) * ROW);
			boolean inside = y >= sy && y + ROW - 2 <= sy + sh;
			Object o = rows.get(i);
			if (o instanceof String head) {
				small(c, head.toUpperCase(), sx + SIDE / 2, y + 7, SIDE - 10, Ui.alpha(acc, 0xEE));
				continue;
			}
			Textures.Cat ct = (Textures.Cat) o;
			int idx = java.util.Arrays.asList(Textures.CATS).indexOf(ct);
			boolean sel = idx == catIdx;
			boolean hv = !bgOpen && inside && hit(sx + 4, y, SIDE - 8, ROW - 2);
			if (sel || hv) Ui.rrad(c, sx + 4, y, SIDE - 8, ROW - 2, 5, sel ? Ui.alpha(acc, 0x88) : 0x55FFFFFF);
			if (sel) c.fill(sx + 4, y + 3, sx + 6, y + ROW - 5, 0xFFFFFFFF);
			icon(c, ct.paths()[0], sx + 9, y + 1, 14);
			c.drawTextWithShadow(textRenderer, ct.name(), sx + 27, y + 4, 0xFFFFFFFF);
			int n = query.isBlank() ? vars(ct).size() : filtered(ct).size();
			String cnt = String.valueOf(n);
			c.drawTextWithShadow(textRenderer, cnt, sx + SIDE - 10 - textRenderer.getWidth(cnt), y + 4, n == 0 ? 0xFF555566 : 0xFF9999AA);
			String chosen = cfg.mix.get(ct.name());
			if (chosen != null && !chosen.isEmpty()) c.fill(sx + SIDE - 34, y + 7, sx + SIDE - 31, y + 10, 0xFF4ADE80);
			if (!bgOpen && inside) add(sx + 4, y, SIDE - 8, ROW - 2, () -> {
				if (idx == catIdx) return;
				wipeDir = idx > catIdx ? 1 : -1;
				catIdx = idx;
				varScroll = 0;
				varAnim = 0;
				wipeAt = Util.getMeasuringTimeMs();
			});
		}

		c.disableScissor();

		// ---- Styles rechts ----
		Textures.Cat cat = Textures.CATS[catIdx];
		List<Textures.Variant> vs = filtered(cat);
		int gx = mainX(), gy = py + 56;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(gx, py + 38);
		c.getMatrices().scale(1.3f, 1.3f);
		c.drawTextWithShadow(textRenderer, cat.name(), 0, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		String badge = vs.size() + " Styles";
		int bx = gx + (int) (textRenderer.getWidth(cat.name()) * 1.3f) + 8;
		Ui.rrad(c, bx, py + 37, textRenderer.getWidth(badge) + 10, 13, 6, Ui.alpha(acc, 0x66));
		c.drawTextWithShadow(textRenderer, badge, bx + 5, py + 40, 0xFFFFFFFF);
		String hint = "Klick = auswählen  ·  Alles anwenden = ins Spiel";
		c.drawTextWithShadow(textRenderer, hint, px + pw - 14 - textRenderer.getWidth(hint), py + 40, 0xFF9999AA);
		String selected = cfg.mix.get(cat.name());
		int cols = cols(), vrows = visRows();
		int rowsTotal = (vs.size() + cols - 1) / cols;
		varScroll = Math.max(0, Math.min(Math.max(0, rowsTotal - vrows), varScroll));
		// Wisch-Übergang: neue Kategorie wird von der Seite hereingewischt (mit leuchtender Kante)
		float wt = Math.min(1f, (nowMs - wipeAt) / 380f);
		float we = 1 - (float) Math.pow(1 - wt, 3);
		int areaR = px + pw - 14, areaB = gy + vrows * (CH + GAP);
		int areaW = areaR - (gx - 2);
		int slide = Math.round((1 - we) * 26 * wipeDir);
		int edge = wipeDir > 0 ? gx - 2 + Math.round(areaW * we) : areaR - Math.round(areaW * we);
		if (wt < 1) {
			if (wipeDir > 0) c.enableScissor(gx - 2, gy - 2, Math.max(gx - 1, edge), areaB);
			else c.enableScissor(Math.min(areaR - 1, edge), gy - 2, areaR, areaB);
		} else c.enableScissor(gx - 2, gy - 2, areaR, areaB);
		if (vs.isEmpty()) text(c, query.isBlank() ? "Keine Texturen gefunden." : "Nichts gefunden für \"" + query + "\".", gx, gy + 6, 0xFFAAAABB);
		double time = nowMs / 1000.0;
		for (int i = 0; i < vs.size(); i++) {
			float rowF = i / cols - varAnim;
			if (rowF <= -1 || rowF >= vrows) continue;
			int x = gx + (i % cols) * (CW + GAP) + slide, y = gy + Math.round(rowF * (CH + GAP));
			boolean inside = y >= gy - 2 && y + CH <= areaB + 2;
			Textures.Variant v = vs.get(i);
			boolean sel = v.packId().equals(selected);
			boolean hv = !bgOpen && inside && wt >= 1 && hit(x, y, CW, CH);
			Ui.rrad(c, x - 1, y - 1, CW + 2, CH + 2, 7, sel ? 0xFF5EE6B4 : hv ? Ui.alpha(acc, 0xEE) : 0x30FFFFFF);
			Ui.rrad(c, x, y, CW, CH, 6, hv ? 0xB0222230 : 0x80101016);
			c.fillGradient(x + 3, y + 3, x + CW - 3, y + CH - 16, 0x1AFFFFFF, 0x03FFFFFF);
			Previews.spin = time + i * 0.37;
			preview(c, cat, v.packId(), x + 3, y + 3, CW - 6, CH - 19);
			Previews.spin = -1;
			small(c, v.label(), x + CW / 2, y + CH - 11, CW - 6, sel ? 0xFF5EE6B4 : 0xFFFFFFFF);
			if (sel) {
				Ui.rrad(c, x + CW - 13, y + 3, 10, 10, 5, 0xFF5EE6B4);
				small(c, "✔", x + CW - 8, y + 5, 10, 0xFF103020);
			}
			if (!bgOpen && inside) add(x, y, CW, CH, () -> {
				cfg.mix.put(cat.name(), v.packId());
				Config.save();
			});
		}
		c.disableScissor();
		if (wt < 1) {
			// leuchtende Wisch-Kante
			for (int k = 0; k < 10; k++) {
				int a = (int) ((1 - we) * 0xC0 * (1 - k / 10f));
				int ex = edge - wipeDir * k;
				c.fill(ex, gy - 2, ex + 1, areaB, Ui.alpha(acc, a));
			}
		}
		// Scrollbalken
		if (rowsTotal > vrows) {
			int th = ph - 40 - 56, tx = px + pw - 10;
			c.fill(tx, gy, tx + 3, gy + th, 0x33FFFFFF);
			int kh = Math.max(16, th * vrows / rowsTotal), ky = gy + Math.round((th - kh) * varAnim / Math.max(1, rowsTotal - vrows));
			c.fill(tx, ky, tx + 3, ky + kh, Ui.alpha(acc, 0xDD));
		}

		// ---- Fußzeile ----
		int fy = py + ph - 28;
		c.fill(px + 10, fy - 4, px + pw - 10, fy - 3, 0x30FFFFFF);
		long active = cfg.mix.values().stream().filter(s -> s != null && !s.isEmpty()).count();
		text(c, active + " aktiv", px + 14, fy + 6, 0xFF9CFFB0);
		if (!status.isEmpty()) text(c, status, px + 70, fy + 6, 0xFF9CFFB0);
		btn(c, px + pw - 400, fy, 100, 20, "Selber pixeln", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.PIXEL)));
		btn(c, px + pw - 294, fy, 130, 20, "Auswahl zurücksetzen", () -> {
			cfg.mix.remove(cat.name());
			Config.save();
		});
		btn(c, px + pw - 158, fy, 146, 20, "✔ Alles anwenden", () -> {
			Config.save();
			Previews.clear();
			GlintPreview.clear();
			status = Textures.applyAndReload();
		});

		if (bgOpen) backgroundPicker(c);
	}

	/** Eigene Bilder/GIFs: einfach ins Fenster ziehen. */
	@Override
	public void onFilesDropped(List<Path> paths) {
		String last = null;
		int bad = 0;
		for (Path f : paths) {
			try {
				String n = Backgrounds.importFile(f);
				if (n == null) bad++;
				else last = n;
			} catch (Exception e) {
				bad++;
			}
		}
		if (last != null) {
			cfg.stylesBg = last;
			Config.save();
			status = "Hintergrund " + Backgrounds.label(last) + " hinzugefügt!";
			bgOpen = true;
		} else if (bad > 0) status = "Nur PNG, JPG, BMP, GIF oder MP4-Video gehen als Hintergrund.";
	}

	/** Auswahl der Hintergründe: 50 Szenen, eigene Dateien und ein Feld zum Reinziehen. */
	private void backgroundPicker(DrawContext c) {
		int ow = Math.min(pw - 60, 640), oh = ph - 70, ox = px + (pw - ow) / 2, oy = py + 40;
		Ui.rrad(c, ox - 1, oy - 1, ow + 2, oh + 2, 10, Ui.alpha(cfg.accent(), 0xCC));
		Ui.rrad(c, ox, oy, ow, oh, 10, 0xD80C0C12);
		List<String> names = new ArrayList<>();
		for (SceneList.Scene sc : Backgrounds.ALL) names.add(sc.name());
		names.addAll(Backgrounds.customs());
		text(c, "Hintergrund wählen (" + names.size() + ")  ·  Bild/GIF reinziehen", ox + 12, oy + 9, 0xFFFFFFFF);
		btn(c, ox + ow - 26, oy + 5, 18, 18, "×", () -> bgOpen = false);
		btn(c, ox + ow - 150, oy + 5, 118, 18, cfg.bgFit ? "Eigene: ganzes Bild" : "Eigene: füllen", () -> {
			cfg.bgFit = !cfg.bgFit;
			net.henrysmod.Config.save();
		});
		int tw = 100, th = 56, gap = 8;
		int cols = Math.max(1, (ow - 20 + gap) / (tw + gap));
		int rows = Math.max(1, (oh - 40) / (th + 14 + gap));
		int count = names.size() + 1;
		int total = (count + cols - 1) / cols;
		bgScroll = Math.max(0, Math.min(Math.max(0, total - rows), bgScroll));
		int x0 = ox + (ow - (cols * (tw + gap) - gap)) / 2;
		double t = Util.getMeasuringTimeMs() / 1000.0;
		for (int i = 0; i < count; i++) {
			int row = i / cols - bgScroll;
			if (row < 0 || row >= rows) continue;
			int x = x0 + (i % cols) * (tw + gap), y = oy + 30 + row * (th + 14 + gap);
			boolean hv = hit(x, y, tw, th + 12);
			if (i == names.size()) {
				// Feld zum Reinziehen
				int col = hv ? cfg.accent() : 0x80FFFFFF;
				for (int k = 0; k < tw; k += 6) {
					c.fill(x + k, y, x + Math.min(tw, k + 3), y + 1, col);
					c.fill(x + k, y + th - 1, x + Math.min(tw, k + 3), y + th, col);
				}
				for (int k = 0; k < th; k += 6) {
					c.fill(x, y + k, x + 1, y + Math.min(th, k + 3), col);
					c.fill(x + tw - 1, y + k, x + tw, y + Math.min(th, k + 3), col);
				}
				small(c, "+", x + tw / 2, y + 14, tw, col);
				small(c, "Bild / GIF", x + tw / 2, y + 26, tw, 0xFFFFFFFF);
				small(c, "hier reinziehen", x + tw / 2, y + 36, tw, 0xFFAAAABB);
				small(c, "Ordner öffnen", x + tw / 2, y + th + 3, tw, hv ? cfg.accent() : 0xFF9999AA);
				add(x, y, tw, th + 12, () -> {
					try {
						java.nio.file.Files.createDirectories(Backgrounds.customDir());
						Util.getOperatingSystem().open(Backgrounds.customDir().toUri());
					} catch (Exception ignored) {
					}
				});
				continue;
			}
			String name = names.get(i);
			boolean sel = name.equals(cfg.stylesBg) || (i < Backgrounds.ALL.length && !cfg.stylesBg.startsWith(Backgrounds.CUSTOM) && i == Backgrounds.index(cfg.stylesBg));
			c.fill(x - 1, y - 1, x + tw + 1, y + th + 1, sel ? 0xFF5EE6B4 : hv ? cfg.accent() : 0x40FFFFFF);
			Backgrounds.drawBg(c, name, x, y, tw, th, t);
			String lb = name.startsWith(Backgrounds.CUSTOM) ? Backgrounds.label(name) : name;
			small(c, lb, x + tw / 2, y + th + 3, tw, sel ? 0xFF5EE6B4 : 0xFFFFFFFF);
			add(x, y, tw, th + 12, () -> {
				cfg.stylesBg = name;
				Config.save();
			});
			if (name.startsWith(Backgrounds.CUSTOM) && hv) {
				btn(c, x + tw - 13, y + 2, 11, 11, "×", () -> {
					Backgrounds.delete(name);
					if (cfg.stylesBg.equals(name)) cfg.stylesBg = Backgrounds.ALL[0].name();
					Config.save();
				});
			}
		}
		if (total > rows) text(c, "Mausrad: mehr Hintergründe", ox + 12, oy + oh - 14, 0xFF8888A0);
	}
}
