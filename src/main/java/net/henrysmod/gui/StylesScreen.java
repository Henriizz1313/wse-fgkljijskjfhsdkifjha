package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Textures;
import net.minecraft.client.gui.Click;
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
 * Styles: links die Kategorien (Items / Extras), rechts die Texturen als große Karten.
 * Klick = auswählen, Doppelklick = sofort ins Spiel übernehmen.
 */
public class StylesScreen extends BaseScreen {
	/** Ab dieser Gruppe in Textures.GROUPS gehört alles zu den Extras. */
	private static final int EXTRAS = 6;
	private static final int GAP = 8, SIDE = 164, ROW = 20, GREEN = 0xFF5EE6B4;
	/** Regler „Pro Reihe“: kleinste und größte Anzahl Karten nebeneinander. */
	private static final int MIN_ROW = 3, MIN_CARD = 42;
	/** Größe einer Karte, ergibt sich aus dem Regler. */
	private int cw = 84, ch = 92;
	private static int tab, catIdx;
	private int catScroll, varScroll, bgScroll;
	private float varAnim, catAnim, tabAnim = -1;
	private long wipeAt, lastFrame, resetAt;
	private int wipeDir = 1;
	private boolean bgOpen, dbl;
	private String status = "", query = "";
	private long statusAt;
	private TextFieldWidget search;
	private final Map<String, List<Textures.Variant>> cache = new java.util.concurrent.ConcurrentHashMap<>();

	public StylesScreen(Screen parent) {
		super("Styles", parent);
		pw = 640;
		ph = 370;
		glass = true;
	}

	@Override
	protected void init() {
		pw = 640;
		ph = 370;
		super.init();
		px = 6;
		py = 6;
		pw = vw - 12;
		ph = vh - 12;
		wipeAt = Util.getMeasuringTimeMs();
		search = makeField(px + pw - 180, py + 47, 160, 16, "Suchen ... (z.B. Winter)");
		search.setText(query);
		search.setChangedListener(t -> {
			query = t;
			varScroll = 0;
		});
		search.setFocused(false);
		setFocused(null);
	}

	private List<Textures.Variant> vars(Textures.Cat c) {
		return cache.computeIfAbsent(c.name(), k -> Textures.variants(c));
	}

	/** Verdeckt gerade der Hintergrund des Styles-Menüs die ganze Welt? */
	public static boolean hidesWorld() {
		return net.minecraft.client.MinecraftClient.getInstance().currentScreen instanceof StylesScreen s && s.covered;
	}

	private boolean covered;

	/** Bilder, die für die Vorschau einer Kategorie gebraucht werden. */
	private static String[] needed(Textures.Cat cat) {
		return switch (cat.name()) {
			case "TNT" -> new String[]{"block/tnt_side", "block/tnt_top", "block/tnt_bottom"};
			case "Respawn Anchor" -> new String[]{"block/respawn_anchor_side4", "block/respawn_anchor_top", "block/respawn_anchor_bottom"};
			default -> new String[]{cat.paths()[0]};
		};
	}

	private List<Textures.Variant> filtered(Textures.Cat c) {
		if (query.isBlank()) return vars(c);
		List<Textures.Variant> out = new ArrayList<>();
		for (Textures.Variant v : vars(c)) if (v.matches(query)) out.add(v);
		return out;
	}

	private int mainX() {
		return px + 8 + SIDE + 12;
	}

	private int areaW() {
		return px + pw - 18 - mainX();
	}

	private int maxCols() {
		return Math.max(MIN_ROW, (areaW() + GAP) / (MIN_CARD + GAP));
	}

	private int cols() {
		int n = cfg.stylesPerRow > 0 ? cfg.stylesPerRow : (areaW() + GAP) / (84 + GAP);
		return Math.max(MIN_ROW, Math.min(maxCols(), n));
	}

	private void cardSize() {
		int n = cols();
		cw = (areaW() - (n - 1) * GAP) / n;
		ch = cw < 60 ? cw + 12 : cw < 84 ? cw + 16 : Math.min(gridH() - 6, Math.round(cw * 0.86f) + 22);
	}

	private int gridY() {
		return py + 94;
	}

	private int gridH() {
		return py + ph - 38 - gridY();
	}

	private int maxScroll(int count) {
		int rows = (count + cols() - 1) / cols(), h = rows * (ch + GAP) - GAP;
		return Math.max(0, (int) Math.ceil((h - gridH()) / (double) (ch + GAP)));
	}

	@Override
	protected void onScroll(double v) {
		int d = -(int) Math.signum(v);
		if (bgOpen) bgScroll = Math.max(0, bgScroll + d);
		else if (mx < mainX()) catScroll = Math.max(0, catScroll + d);
		else varScroll = Math.max(0, Math.min(maxScroll(filtered(Textures.CATS[catIdx]).size()), varScroll + d));
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		dbl = doubled;
		return super.mouseClicked(click, doubled);
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		Backgrounds.drawBg(c, cfg.stylesBg, 0, 0, width, height, Util.getMeasuringTimeMs() / 1000.0);
		covered = true;
		super.render(c, mouseX, mouseY, delta);
	}

	private void say(String s) {
		status = s;
		statusAt = Util.getMeasuringTimeMs();
	}

	private void open(Textures.Cat ct, int dir) {
		catIdx = java.util.Arrays.asList(Textures.CATS).indexOf(ct);
		wipeDir = dir;
		varScroll = 0;
		varAnim = 0;
		wipeAt = Util.getMeasuringTimeMs();
	}

	private void apply() {
		Config.save();
		Previews.clear();
		GlintPreview.clear();
		say(Textures.applyAndReload());
	}

	/** Kategorie-Bild als echte Textur (scharf). */
	private static void icon(DrawContext c, String path, int x, int y, int size) {
		if (!Textures.readyEffective(path)) {
			Previews.later("eff|" + path, () -> Textures.effectiveCached(path));
			return;
		}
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
		String[] need = needed(cat);
		boolean ok = true;
		for (String p : need) ok &= Textures.ready(pack, p);
		if (!ok) {
			// neue Texturen rechnet der Hintergrund aus, solange laufen drei Punkte
			Previews.later(pack + "|" + need[0], () -> {
				for (String p : need) img(pack, p);
			});
			double a = Util.getMeasuringTimeMs() / 160.0;
			for (int i = 0; i < 3; i++) Ui.dot(c, x + w / 2 - 8 + i * 8, y + h / 2, 5, Ui.alpha(cfg.accent(), (int) (90 + 80 * Math.sin(a - i))));
			return;
		}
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

	/** Bild für die Liste: beim End Crystal das Item statt der aufgeklappten Textur. */
	private static String iconOf(Textures.Cat ct) {
		return ct.name().equals("End Crystal") ? "item/end_crystal" : ct.paths()[0];
	}

	private void title(DrawContext c, String t, int x, int y, float sc, int col) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(sc, sc);
		c.drawTextWithShadow(textRenderer, t, 0, 0, col);
		c.getMatrices().popMatrix();
	}

	/** Gefüllter Knopf in Akzentfarbe. */
	private void strong(DrawContext c, int x, int y, int w, int h, String label, int col, Runnable r) {
		primary(c, x, y, w, h, label, col, () -> {
			if (!bgOpen) r.run();
		});
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		cardSize();
		Previews.uploads = 6;
		if (cfg.mix == null) cfg.mix = new HashMap<>();
		int acc = cfg.accent();
		long now = Util.getMeasuringTimeMs();
		float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1000f), ease = 1 - (float) Math.exp(-dt * 16);
		lastFrame = now;

		// ---- Kopfzeile ----
		btn(c, px + 10, py + 8, 62, 18, "‹ Zurück", this::close);
		title(c, "Styles", px + 84, py + 11, 1.5f, 0xFFFFFFFF);
		String bgName = Backgrounds.label(cfg.stylesBg);
		btn(c, px + pw - 214, py + 8, 178, 18, "Hintergrund: " + (bgName.length() > 17 ? bgName.substring(0, 16) + "…" : bgName), () -> {
			bgOpen = !bgOpen;
			bgScroll = 0;
		});
		btn(c, px + pw - 28, py + 8, 18, 18, "×", () -> client.setScreen(null));

		side(c, acc, ease);
		Textures.Cat cat = Textures.CATS[catIdx];
		grid(c, cat, acc, now, ease, delta);
		footer(c, cat, acc, now);
		if (bgOpen) backgroundPicker(c);
	}

	/** Anzahl der Styles einer Kategorie; wird beim ersten Mal im Hintergrund gezählt. */
	private String counted(Textures.Cat ct) {
		if (!cache.containsKey(ct.name())) {
			Previews.later("vars|" + ct.name(), () -> vars(ct));
			return "…";
		}
		return String.valueOf(query.isBlank() ? vars(ct).size() : filtered(ct).size());
	}

	// ------------------------------------------------------------ Kategorien links
	private void side(DrawContext c, int acc, float ease) {
		int x = px + 8, y = py + 38, h = ph - 46;
		glassPanel(c, x, y, SIDE, h);
		// Umschalter Items / Extras mit gleitender Markierung
		if (tabAnim < 0) tabAnim = tab;
		tabAnim += (tab - tabAnim) * ease;
		int tw = (SIDE - 12) / 2;
		Ui.rrad(c, x + 6, y + 6, SIDE - 12, 20, 7, 0x90000000);
		Ui.rrad(c, x + 7 + Math.round(tabAnim * tw), y + 7, tw - 2, 18, 6, Ui.lerp(acc, 0xFF000000, 0.2f));
		String[] names = {"ITEMS", "EXTRAS"};
		for (int i = 0; i < 2; i++) {
			final int t = i;
			centered(c, names[i], x + 6 + i * tw + tw / 2, y + 12, tab == i ? 0xFFFFFFFF : 0xFF9999AA);
			if (!bgOpen) add(x + 6 + i * tw, y + 6, tw, 20, () -> {
				if (tab == t) return;
				tab = t;
				catScroll = 0;
				catAnim = 0;
				open(Textures.cat(Textures.GROUPS[t == 0 ? 0 : EXTRAS][1]), t == 0 ? -1 : 1);
			});
		}
		List<Object> rows = new ArrayList<>();
		for (int g = tab == 0 ? 0 : EXTRAS; g < (tab == 0 ? EXTRAS : Textures.GROUPS.length); g++) {
			rows.add(Textures.GROUPS[g][0]);
			for (int k = 1; k < Textures.GROUPS[g].length; k++) rows.add(Textures.cat(Textures.GROUPS[g][k]));
		}
		int top = y + 32, lh = h - 38, vis = lh / ROW;
		catScroll = Math.max(0, Math.min(Math.max(0, rows.size() - vis), catScroll));
		catAnim += (catScroll - catAnim) * ease;
		if (Math.abs(catScroll - catAnim) < 0.002f) catAnim = catScroll;
		c.enableScissor(x, top, x + SIDE, top + lh);
		for (int i = 0; i < rows.size(); i++) {
			int ry = top + Math.round((i - catAnim) * ROW);
			if (ry <= top - ROW || ry >= top + lh) continue;
			if (rows.get(i) instanceof String head) {
				c.drawTextWithShadow(textRenderer, tx(head), x + 10, ry + 8, Ui.alpha(acc, 0xFF));
				c.fill(x + 14 + textRenderer.getWidth(tx(head)), ry + 12, x + SIDE - 10, ry + 13, Ui.alpha(acc, 0x40));
				continue;
			}
			Textures.Cat ct = (Textures.Cat) rows.get(i);
			boolean sel = ct == Textures.CATS[catIdx], inside = ry >= top - 2 && ry + ROW <= top + lh + 2, hv = !bgOpen && inside && hit(x + 5, ry, SIDE - 10, ROW - 2);
			if (sel || hv) Ui.rrad(c, x + 5, ry, SIDE - 10, ROW - 2, 6, sel ? Ui.alpha(Ui.lerp(acc, 0xFF000000, 0.25f), 0xD0) : 0x30FFFFFF);
			if (sel) Ui.rrad(c, x + 5, ry + 3, 3, ROW - 8, 1, 0xFFFFFFFF);
			icon(c, iconOf(ct), x + 12, ry + 1, 16);
			c.drawTextWithShadow(textRenderer, tx(ct.name()), x + 33, ry + 5, sel || hv ? 0xFFFFFFFF : 0xFFD0D0DC);
			String cnt = counted(ct);
			int cw = textRenderer.getWidth(cnt) + 8;
			boolean chosen = cfg.mix.get(ct.name()) != null && !cfg.mix.get(ct.name()).isEmpty();
			Ui.rrad(c, x + SIDE - 10 - cw, ry + 3, cw, 12, 5, chosen ? Ui.alpha(GREEN, 0x50) : 0x50000000);
			c.drawTextWithShadow(textRenderer, cnt, x + SIDE - 6 - cw, ry + 5, chosen ? GREEN : 0xFF9999AA);
			int dir = java.util.Arrays.asList(Textures.CATS).indexOf(ct) > catIdx ? 1 : -1;
			if (!bgOpen && inside && !sel) add(x + 5, ry, SIDE - 10, ROW - 2, () -> open(ct, dir));
		}
		c.disableScissor();
	}

	// ------------------------------------------------------------ Karten rechts
	private void grid(DrawContext c, Textures.Cat cat, int acc, long now, float ease, float delta) {
		List<Textures.Variant> vs = filtered(cat);
		int gx = mainX(), gy = gridY(), right = px + pw - 14, bottom = gy + gridH();
		// Kopf: Icon, Name, Anzahl, Suche, darunter Regler oder Hinweis
		glassPanel(c, gx - 4, py + 38, right - gx + 8, 48);
		Ui.glowDot(c, gx + 20, py + 61, 58, Ui.alpha(acc, 0x60));
		icon(c, iconOf(cat), gx + 4, py + 45, 32);
		title(c, cat.name(), gx + 44, py + 45, 1.5f, 0xFFFFFFFF);
		String badge = vs.size() + " Styles";
		int bx = gx + 52 + (int) (textRenderer.getWidth(cat.name()) * 1.5f);
		Ui.rrad(c, bx, py + 45, textRenderer.getWidth(badge) + 12, 13, 6, Ui.alpha(acc, 0x90));
		c.drawTextWithShadow(textRenderer, badge, bx + 6, py + 48, 0xFFFFFFFF);
		search.render(c, mx, my, delta);
		sizeSlider(c, px + pw - 180, py + 69, 160, acc);
		int free = px + pw - 192 - gx - 44;
		if (cat.name().equals("End Crystal")) glowSlider(c, gx + 44, py + 69, Math.min(260, free), acc);
		else textFit(c, "Klick = auswählen  ·  Doppelklick = anwenden", gx + 44, py + 70, free, 0xFFAAAABB);

		String selected = cfg.mix.get(cat.name()), applied = cfg.mixApplied.get(cat.name());
		int cols = cols(), max = maxScroll(vs.size());
		varScroll = Math.max(0, Math.min(max, varScroll));
		varAnim += (varScroll - varAnim) * ease;
		if (Math.abs(varScroll - varAnim) < 0.002f) varAnim = varScroll;
		// Wisch-Übergang: neue Kategorie wird von der Seite hereingewischt
		float wt = Math.min(1f, (now - wipeAt) / 380f), we = 1 - (float) Math.pow(1 - wt, 3);
		int l = gx - 4, r = right + 4, areaW = r - l, slide = Math.round((1 - we) * 30 * wipeDir);
		int edge = wipeDir > 0 ? l + Math.round(areaW * we) : r - Math.round(areaW * we);
		if (wt >= 1) c.enableScissor(l, gy - 3, r, bottom);
		else if (wipeDir > 0) c.enableScissor(l, gy - 3, Math.max(l + 1, edge), bottom);
		else c.enableScissor(Math.min(r - 1, edge), gy - 3, r, bottom);
		if (vs.isEmpty()) text(c, query.isBlank() ? "Keine Texturen gefunden." : "Nichts gefunden für \"" + query + "\".", gx, gy + 6, 0xFFAAAABB);
		int x0 = gx + (right - gx - (cols * (cw + GAP) - GAP)) / 2;
		double time = now / 1000.0;
		for (int i = 0; i < vs.size(); i++) {
			int x = x0 + i % cols * (cw + GAP) + slide, y = gy + Math.round((i / cols - varAnim) * (ch + GAP));
			if (y + ch <= gy - 3 || y >= bottom) continue;
			Textures.Variant v = vs.get(i);
			boolean sel = v.packId().equals(selected), on = v.packId().equals(applied);
			boolean hv = !bgOpen && wt >= 1 && my >= gy - 3 && my < bottom && hit(x, y, cw, ch);
			float hk = hover(x, y, cw, ch) * (hv ? 1 : 0);
			y -= Math.round(hk * 2);
			boolean mini = cw < 60, mid = cw < 84;
			int foot = mini ? 11 : mid ? 14 : 25;
			if (sel) Ui.shadow(c, x, y, cw, ch, 9, Ui.alpha(GREEN, 0x70 + (int) (Math.sin(time * 3) * 24)));
			else if (hk > 0) Ui.shadow(c, x, y, cw, ch, 8, Ui.alpha(acc, (int) (hk * 0x90)));
			Ui.rgrad(c, x - 1, y - 1, cw + 2, ch + 2, 9, sel ? GREEN : Ui.lerpA(0x4CFFFFFF, acc, hk), sel ? Ui.lerp(GREEN, 0xFF000000, 0.35f) : Ui.lerpA(0x18FFFFFF, Ui.alpha(acc, 0x90), hk));
			Ui.rgrad(c, x, y, cw, ch, 8, Ui.lerpA(0xE61B1B29, 0xF62A2A3E, hk), Ui.lerpA(0xE60C0C13, 0xF6151520, hk));
			Ui.glowDot(c, x + cw / 2, y + (ch - foot) / 2 + 2, Math.round(cw * 0.95f), Ui.alpha(acc, hv ? 0x70 : 0x30));
			Previews.spin = time * (hv ? 1.8 : 1) + i * 0.37;
			int in = Math.max(3, cw / 11);
			preview(c, cat, v.packId(), x + in, y + in - 1, cw - in * 2, ch - foot - in * 2 + 3);
			Previews.spin = -1;
			if (mini) small(c, v.label(), x + cw / 2, y + ch - 9, cw - 4, sel ? GREEN : 0xFFFFFFFF);
			else if (mid) small(c, v.label(), x + cw / 2, y + ch - 11, cw - 6, sel ? GREEN : 0xFFFFFFFF);
			else {
				Ui.hline(c, x + 8, y + ch - 25, cw - 16, acc, 0xFFFFFFFF, hv ? 0x90 : 0x38);
				small(c, v.label(), x + cw / 2, y + ch - 20, cw - 8, 0xFFFFFFFF);
				small(c, sel && on ? "Angewendet ✓" : sel ? "Ausgewählt" : on ? "Noch im Spiel" : hv ? "Klick = auswählen" : "", x + cw / 2, y + ch - 10, cw - 6,
					sel ? GREEN : 0xFF9999AA);
			}
			if (mid && sel) {
				Ui.dot(c, x + cw - 8, y + 8, 11, GREEN);
				small(c, on ? "✓" : "•", x + cw - 8, y + 5, 12, 0xFF0A1A14);
			}
			int cy0 = Math.max(y, gy - 3), cy1 = Math.min(y + ch, bottom);
			if (!bgOpen && cy1 > cy0 && wt >= 1) add(x, cy0, cw, cy1 - cy0, () -> {
				cfg.mix.put(cat.name(), v.packId());
				if (dbl) apply();
				else Config.save();
			});
		}
		c.disableScissor();
		if (wt < 1) for (int k = 0; k < 10; k++) {
			int ex = edge - wipeDir * k;
			c.fill(ex, gy - 3, ex + 1, bottom, Ui.alpha(acc, (int) ((1 - we) * 0xC0 * (1 - k / 10f))));
		}
		if (max > 0) {
			int th = bottom - gy, kh = Math.max(18, th * th / (th + max * (ch + GAP))), ky = gy + Math.round((th - kh) * Math.min(1, varAnim / max));
			Ui.rrad(c, px + pw - 9, gy, 4, th, 2, 0x33FFFFFF);
			Ui.rrad(c, px + pw - 9, ky, 4, kh, 2, acc);
		}
	}

	/** Glas-Fläche mit Verlaufs-Rand (Seitenleiste, Kopf). */
	private void glassPanel(DrawContext c, int x, int y, int w, int h) {
		int acc = cfg.accent();
		Ui.shadow(c, x, y, w, h, 7, 0x60000000);
		Ui.rgrad(c, x - 1, y - 1, w + 2, h + 2, 10, Ui.alpha(acc, 0x80), 0x20FFFFFF);
		Ui.rgrad(c, x, y, w, h, 9, 0xD8181824, 0xD80A0A11);
	}

	/** Wie viele Karten nebeneinander: links große, rechts viele kleine. */
	private void sizeSlider(DrawContext c, int x, int y, int w, int acc) {
		int n = cols(), max = maxCols();
		String lab = "Pro Reihe";
		int lw = textRenderer.getWidth(tx(lab)) + 10, bw = w - lw - 18;
		text(c, lab, x, y + 1, 0xFFDDDDEE);
		if ("size".equals(dragId)) {
			int v = MIN_ROW + Math.round(Math.max(0, Math.min(1, (mx - x - lw) / (float) bw)) * (max - MIN_ROW));
			if (v != n) {
				int first = varScroll * n;
				cfg.stylesPerRow = n = v;
				cardSize();
				varScroll = first / n;
				varAnim = varScroll;
			}
		}
		int k = Math.round(bw * (n - MIN_ROW) / (float) Math.max(1, max - MIN_ROW));
		Ui.rrad(c, x + lw, y + 2, bw, 6, 3, 0xFF22222F);
		if (k > 5) Ui.rrad(c, x + lw, y + 2, k, 6, 3, acc);
		Ui.glowDot(c, x + lw + k, y + 5, 20, Ui.alpha(acc, 0xB0));
		Ui.dot(c, x + lw + k, y + 5, 10, 0xFFFFFFFF);
		text(c, String.valueOf(n), x + lw + bw + 9, y + 1, acc);
		if (!bgOpen) add(x + lw - 5, y - 4, bw + 10, 17, () -> dragId = "size");
	}

	private void glowSlider(DrawContext c, int x, int y, int w, int acc) {
		int lw = textRenderer.getWidth(tx("Crystal Glow")) + 8, bw = w - lw - 40;
		text(c, "Crystal Glow", x, y + 1, 0xFFDDDDEE);
		if ("glow".equals(dragId)) cfg.crystalGlow = Math.max(0, Math.min(100, Math.round((mx - x - lw) * 100f / bw)));
		int k = Math.round(bw * cfg.crystalGlow / 100f);
		Ui.rrad(c, x + lw, y + 2, bw, 6, 3, 0xFF22222F);
		if (k > 5) Ui.rrad(c, x + lw, y + 2, k, 6, 3, acc);
		Ui.glowDot(c, x + lw + k, y + 5, 8 + cfg.crystalGlow / 5, Ui.alpha(acc, 0xB0));
		Ui.dot(c, x + lw + k, y + 5, 10, 0xFFFFFFFF);
		text(c, cfg.crystalGlow == 0 ? "Aus" : cfg.crystalGlow + "%", x + lw + bw + 9, y + 1, acc);
		if (!bgOpen) add(x + lw - 4, y - 3, bw + 8, 16, () -> dragId = "glow");
		if (hit(x, y - 3, w, 16)) say("Crystal Glow lässt deine Crystals im Spiel leuchten.");
	}

	// ------------------------------------------------------------ Fußzeile
	private void footer(DrawContext c, Textures.Cat cat, int acc, long now) {
		int y = py + ph - 29, gx = mainX(), x = px + pw - 14;
		int open = 0;
		for (Textures.Cat ct : Textures.CATS) if (!java.util.Objects.equals(cfg.mix.get(ct.name()), cfg.mixApplied.get(ct.name()))) open++;
		strong(c, x - 124, y, 124, 20, open > 0 ? "Anwenden (" + open + ")" : "Anwenden", open > 0 ? GREEN : acc, this::apply);
		x -= 130;
		boolean arm = now - resetAt < 3000;
		btn(c, x - 108, y, 108, 20, arm ? "Wirklich alles?" : "Alles zurücksetzen", () -> {
			if (Util.getMeasuringTimeMs() - resetAt < 3000) {
				resetAt = 0;
				cfg.mix.clear();
				apply();
			} else resetAt = Util.getMeasuringTimeMs();
		});
		x -= 114;
		if (cfg.mix.get(cat.name()) != null) btn(c, x - 92, y, 92, 20, "Dieses zurück", () -> {
			cfg.mix.remove(cat.name());
			Config.save();
		});
		x -= 98;
		btn(c, gx - 4, y, 84, 20, "Selber pixeln", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.PIXEL)));
		if (!status.isEmpty() && now - statusAt < 5000) {
			int w = textRenderer.getWidth(tx(status)) + 16, sx = gx + (px + pw - 14 - gx - w) / 2;
			Ui.rrad(c, sx, y - 22, w, 16, 7, 0xE8101018);
			text(c, status, sx + 8, y - 18, GREEN);
		}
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
			say("Hintergrund " + Backgrounds.label(last) + " hinzugefügt!");
			bgOpen = true;
		} else if (bad > 0) say("Nur PNG, JPG, BMP, GIF oder MP4-Video gehen als Hintergrund.");
	}

	/** Auswahl der Hintergründe: Szenen, eigene Dateien und ein Feld zum Reinziehen. */
	private void backgroundPicker(DrawContext c) {
		c.fill(px, py, px + pw, py + ph, 0x90000000);
		int ow = Math.min(pw - 60, 640), oh = ph - 70, ox = px + (pw - ow) / 2, oy = py + 40;
		glassPanel(c, ox, oy, ow, oh);
		List<String> names = Backgrounds.all();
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
			boolean sel = name.equals(cfg.stylesBg);
			c.fill(x - 1, y - 1, x + tw + 1, y + th + 1, sel ? 0xFF5EE6B4 : hv ? cfg.accent() : 0x40FFFFFF);
			Backgrounds.drawBg(c, name, x, y, tw, th, t);
			String lb = Backgrounds.label(name);
			small(c, lb, x + tw / 2, y + th + 3, tw, sel ? 0xFF5EE6B4 : 0xFFFFFFFF);
			add(x, y, tw, th + 12, () -> {
				cfg.stylesBg = name;
				Config.save();
			});
			if (name.startsWith(Backgrounds.CUSTOM) && hv) {
				btn(c, x + tw - 13, y + 2, 11, 11, "×", () -> {
					Backgrounds.delete(name);
					if (cfg.stylesBg.equals(name)) cfg.stylesBg = Backgrounds.DEFAULT;
					if (cfg.menuBg.equals(name)) cfg.menuBg = "";
					Config.save();
				});
			}
		}
		if (total > rows) text(c, "Mausrad: mehr Hintergründe", ox + 12, oy + oh - 14, 0xFF8888A0);
	}
}
