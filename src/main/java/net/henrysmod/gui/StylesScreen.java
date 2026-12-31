package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.StyleArt;
import net.henrysmod.StyleData;
import net.henrysmod.Textures;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Styles: oben eine Leiste mit allen Bereichen als kleine Symbole, darunter die Themen und die Looks als Karten, rechts die
 * große Vorschau mit Vergleich zum Original. Ein Look passt in jeden Bereich und lässt sich mit einem Klick für alles nehmen.
 */
public class StylesScreen extends BaseScreen {
	private static final int GAP = 7, INFO = 140, GREEN = 0xFF5EE6B4, HEAD = 18, RED = 0xFFFF5C7A;
	private static final int MIN_ROW = 3, MIN_CARD = 34;
	private static final String FAV = "fav", PACKS = "packs";
	private static final String[] KINDS = {"Alle", "Mütze", "Augen"};
	private static int catIdx, kind;
	/** Gewähltes Thema, leer = alle. */
	private static String theme = "";

	private int cw = 60, ch = 72, bgScroll;
	private float scroll, scrollAnim;
	/** Gleitende Markierungen (Mitte und Breite) in der Bereichs- und Themen-Leiste, -1 = noch nicht gesetzt. */
	private float barX = -1, themeX = -1, zoom;
	private int slideDir = 1;
	private long openAt, lastFrame, resetAt, statusAt;
	private boolean bgOpen, dbl, covered;
	private String status = "", query = "", tip = "";
	private int tipX, tipY;
	private TextFieldWidget search;
	private Textures.Variant hovered;
	private final Map<String, List<Textures.Variant>> cache = new HashMap<>();
	private final Map<String, ItemStack> icons = new HashMap<>();
	private String listKey = "";
	private List<Section> list = List.of();

	private record Section(String name, int color, List<Textures.Variant> looks) {}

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
		fill();
		openAt = Util.getMeasuringTimeMs();
		search = makeField(px + pw - 172, py + 68, 156, 16, "Suchen ... (z.B. Winter)");
		search.setText(query);
		search.setChangedListener(t -> {
			query = t;
			scroll = 0;
		});
		search.setFocused(false);
		setFocused(null);
	}

	/** Verdeckt gerade der Hintergrund des Styles-Menüs die ganze Welt? */
	public static boolean hidesWorld() {
		return net.minecraft.client.MinecraftClient.getInstance().currentScreen instanceof StylesScreen s && s.covered;
	}

	private static Textures.Cat cat() {
		return Textures.CATS[catIdx];
	}

	private List<Textures.Variant> vars(Textures.Cat c) {
		return cache.computeIfAbsent(c.name(), k -> Textures.variants(c));
	}

	/** Alle Looks des Bereichs nach Themen, passend zu Suche, Thema und Totem-Schalter. */
	private List<Section> sections() {
		Textures.Cat cat = cat();
		String key = cat.name() + "|" + theme + "|" + query + "|" + kind + "|" + cfg.stylesFav.hashCode();
		if (key.equals(listKey)) return list;
		listKey = key;
		Map<String, List<Textures.Variant>> by = new HashMap<>();
		boolean totem = cat.name().equals("Totem");
		for (Textures.Variant v : vars(cat)) {
			if (!v.matches(query)) continue;
			StyleData.Look l = StyleArt.look(v.packId());
			if (totem && l != null && kind > 0 && StyleArt.eyesOnly(v.packId()) != (kind == 2)) continue;
			if (l != null && cfg.stylesFav.contains(l.id())) by.computeIfAbsent(FAV, k -> new ArrayList<>()).add(v);
			by.computeIfAbsent(l == null ? PACKS : l.theme(), k -> new ArrayList<>()).add(v);
		}
		List<Section> out = new ArrayList<>();
		if (by.containsKey(FAV) && (theme.isEmpty() || theme.equals(FAV))) out.add(new Section("Favoriten", RED, by.get(FAV)));
		if (by.containsKey(PACKS) && (theme.isEmpty() || theme.equals(PACKS))) out.add(new Section("Original und andere Packs", 0xFFB0B0C4, by.get(PACKS)));
		for (StyleData.Theme t : StyleData.THEMES) if (by.containsKey(t.id()) && (theme.isEmpty() || theme.equals(t.id()))) out.add(new Section(t.name(), t.color(), by.get(t.id())));
		return list = out;
	}

	private int mainX() {
		return px + 12;
	}

	private int mainR() {
		return px + pw - 10 - INFO - 14;
	}

	private int gridY() {
		return py + 120;
	}

	private int gridH() {
		return py + ph - 36 - gridY();
	}

	private int maxCols() {
		return (mainR() - mainX() + GAP) / (MIN_CARD + GAP);
	}

	private int cols() {
		return Math.max(MIN_ROW, Math.min(maxCols(), cfg.stylesPerRow > 0 ? cfg.stylesPerRow : 7));
	}

	private void cardSize() {
		int n = cols();
		cw = (mainR() - mainX() - (n - 1) * GAP) / n;
		ch = cw + 11;
	}

	@Override
	protected void onScroll(double v) {
		if (bgOpen) bgScroll = Math.max(0, bgScroll - (int) Math.signum(v));
		else scroll -= (float) v * (ch + GAP) * .8f;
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

	private void open(int idx) {
		slideDir = idx > catIdx ? 1 : -1;
		catIdx = idx;
		scroll = scrollAnim = 0;
		openAt = Util.getMeasuringTimeMs();
	}

	private void apply() {
		Config.save();
		Previews.clear();
		GlintPreview.clear();
		say(Textures.applyAndReload());
	}

	private void pick(String pack) {
		cfg.mix.put(cat().name(), pack);
		Config.save();
	}

	/** Den Look in jedem Bereich auswählen. */
	private void pickAll(String pack) {
		String base = pack.replace(StyleArt.EYES, "");
		for (Textures.Cat ct : Textures.CATS) cfg.mix.put(ct.name(), ct.name().equals("Totem") ? pack : base);
		Config.save();
		say("Überall ausgewählt. Jetzt auf Anwenden klicken.");
	}

	private void random() {
		List<Textures.Variant> all = new ArrayList<>();
		for (Section s : sections()) for (Textures.Variant v : s.looks) if (StyleArt.is(v.packId())) all.add(v);
		if (!all.isEmpty()) pick(all.get((int) (Math.random() * all.size())).packId());
	}

	/** Bilder, die für die Vorschau einer Kategorie gebraucht werden. */
	private static String[] needed(Textures.Cat cat) {
		return switch (cat.name()) {
			case "TNT" -> new String[]{"block/tnt_side", "block/tnt_top", "block/tnt_bottom"};
			case "Respawn Anchor" -> new String[]{"block/respawn_anchor_side4", "block/respawn_anchor_top", "block/respawn_anchor_bottom"};
			default -> new String[]{cat.paths()[0]};
		};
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
		} else if (cat.name().equals("Inventory")) {
			BufferedImage inv = img(pack, cat.paths()[0]);
			if (inv != null) {
				int k = Math.max(1, inv.getWidth() / 256);
				Previews.draw(c, null, Previews.ITEM, new Mini3D.Face[]{new Mini3D.Face(inv, 0, 0, 176 * k, 166 * k)}, null, null, x, y, w, h);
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
		if (ct.name().equals("End Crystal")) return "item/end_crystal";
		// der verzauberte Apfel hat erst nach dem Anwenden eine eigene Datei
		return ct.name().equals("Ench. Golden Apple") && !Textures.exists(ct.paths()[0]) ? "item/golden_apple" : ct.paths()[0];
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

	private void tip(String s, int x, int y) {
		tip = s;
		tipX = x;
		tipY = y;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		cardSize();
		Previews.uploads = 6;
		if (cfg.mix == null) cfg.mix = new HashMap<>();
		int acc = cfg.accent();
		long now = Util.getMeasuringTimeMs();
		float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1000f);
		lastFrame = now;
		tip = "";
		hovered = null;

		btn(c, px + 10, py + 8, 62, 18, "‹ Zurück", this::close);
		title(c, "Styles", px + 84, py + 11, 1.5f, 0xFFFFFFFF);
		String bgName = Backgrounds.label(cfg.stylesBg);
		btn(c, px + pw - 214, py + 8, 178, 18, "Hintergrund: " + (bgName.length() > 17 ? bgName.substring(0, 16) + "…" : bgName), () -> {
			bgOpen = !bgOpen;
			bgScroll = 0;
		});
		btn(c, px + pw - 28, py + 8, 18, 18, "×", () -> client.setScreen(null));

		head(c, acc, delta);
		themes(c, acc);
		grid(c, acc, now, 1 - (float) Math.exp(-dt * 12));
		info(c, acc, now);
		footer(c, acc, now);
		bar(c, acc);
		if (bgOpen) backgroundPicker(c);
		else if (!tip.isEmpty()) {
			int w = textRenderer.getWidth(tx(tip)) + 10, x = Math.min(tipX, px + pw - w - 4);
			Ui.rrad(c, x, tipY, w, 14, 5, 0xF0101018);
			text(c, tip, x + 5, tipY + 3, 0xFFFFFFFF);
		}
	}

	// ------------------------------------------------------------ Leiste oben mit allen Bereichen
	/** Wie ein Dock: kleine Symbole, die unter der Maus weich größer werden. */
	private void bar(DrawContext c, int acc) {
		int x = px + 8, y = py + 34, w = pw - 16, h = 26, gap = 7, n = Textures.CATS.length;
		Ui.shadow(c, x, y, w, h, 8, 0x50000000);
		Ui.rgrad(c, x, y, w, h, 13, 0xD01E1E2C, 0xD0121219);
		float cell = (w - 12 - gap * (Textures.GROUPS.length - 1)) / (float) n;
		boolean in = !bgOpen && hit(x, y, w, h);
		zoom = glide(zoom, in ? 1 : 0);
		float cx = x + 6 + cell / 2;
		List<Runnable> last = new ArrayList<>();
		for (int g = 0; g < Textures.GROUPS.length; g++) {
			String[] group = Textures.GROUPS[g];
			for (int k = 1; k < group.length; k++, cx += cell) {
				Textures.Cat ct = Textures.cat(group[k]);
				int idx = java.util.Arrays.asList(Textures.CATS).indexOf(ct);
				float mid = cx, near = Math.max(0, 1 - Math.abs(mx - mid) / (cell * 2.6f));
				near = near * near * (3 - 2 * near) * zoom;
				int size = Math.round(12 + near * 9), ix = Math.round(mid - size / 2f), iy = y + 13 - size / 2 + Math.round(near * 3);
				if (idx == catIdx) {
					barX = barX < 0 ? mid : glide(barX, mid);
					Ui.rrad(c, Math.round(barX - cell / 2), y + 3, Math.round(cell), h - 6, 7, Ui.alpha(acc, 0xB0));
					Ui.rrad(c, Math.round(barX - 4), y + h - 5, 8, 2, 1, 0xFFFFFFFF);
				}
				String sel = cfg.mix.get(ct.name());
				boolean chosen = sel != null && !sel.isEmpty();
				// erst nach der Markierung zeichnen, damit sie unter den Symbolen gleitet
				last.add(() -> {
					icon(c, iconOf(ct), ix, iy, size);
					if (chosen) Ui.dot(c, Math.round(mid + cell / 2) - 3, y + 5, 4, GREEN);
				});
				int bx = Math.round(mid - cell / 2), bw = Math.round(cell);
				if (in && mx >= bx && mx < bx + bw) tip(ct.name(), Math.max(x, Math.round(mid) - textRenderer.getWidth(tx(ct.name())) / 2 - 5), y + h + 3);
				if (!bgOpen && idx != catIdx) addSelf(bx, y, bw, h, () -> open(idx));
			}
			if (g < Textures.GROUPS.length - 1) c.fill(Math.round(cx - cell / 2 + gap / 2f), y + 8, Math.round(cx - cell / 2 + gap / 2f) + 1, y + h - 8, 0x30FFFFFF);
			cx += gap;
		}
		last.forEach(Runnable::run);
	}

	private ItemStack item(String id) {
		return icons.computeIfAbsent(id, k -> net.minecraft.registry.Registries.ITEM.get(net.minecraft.util.Identifier.of(k)).getDefaultStack());
	}

	private void head(DrawContext c, int acc, float delta) {
		int x = mainX(), y = py + 67;
		icon(c, iconOf(cat()), x, y, 18);
		title(c, cat().name(), x + 25, y + 3, 1.5f, 0xFFFFFFFF);
		int n = 0;
		for (Section s : sections()) if (!s.name.equals("Favoriten")) n += s.looks.size();
		c.drawTextWithShadow(textRenderer, n + " Styles", x + 34 + (int) (textRenderer.getWidth(cat().name()) * 1.5f), y + 7, Ui.lerp(acc, 0xFFFFFFFF, .35f));
		search.render(c, mx, my, delta);
	}

	private void themes(DrawContext c, int acc) {
		int x = px + 8, y = py + 92, w = pw - 16, h = 22, count = StyleData.THEMES.length + 3;
		float step = w / (float) count;
		Ui.rrad(c, x, y, w, h, 11, 0x70101018);
		for (int pass = 0; pass < 2; pass++) for (int i = 0; i < count; i++) {
			StyleData.Theme t = i >= 3 ? StyleData.THEMES[i - 3] : null;
			String id = i == 0 ? "" : i == 1 ? FAV : i == 2 ? PACKS : t.id(), name = i == 0 ? "Alle Themen" : i == 1 ? "Favoriten" : i == 2 ? "Original und andere Packs" : t.name();
			int col = i == 0 ? acc : i == 1 ? RED : i == 2 ? 0xFFB0B0C4 : t.color(), bx = Math.round(x + i * step), bw = Math.round(step), mid = bx + bw / 2;
			if (pass == 0) {
				if (!theme.equals(id)) continue;
				themeX = themeX < 0 ? bx : glide(themeX, bx);
				Ui.rrad(c, Math.round(themeX) + 1, y + 1, bw - 2, h - 2, 10, Ui.alpha(Ui.lerp(col, 0xFF000000, .2f), 0xD0));
				continue;
			}
			float hk = bgOpen ? 0 : hover(bx, y, bw, h);
			if (hk > .01f && !theme.equals(id)) Ui.rrad(c, bx + 1, y + 1, bw - 2, h - 2, 10, Ui.alpha(col, (int) (hk * 0x60)));
			if (i == 0) small(c, "Alle", mid, y + 8, bw - 2, 0xFFFFFFFF);
			else if (i == 1) c.drawCenteredTextWithShadow(textRenderer, "♥", mid, y + 7, RED);
			else {
				float k = 1 + hk * .15f;
				c.getMatrices().pushMatrix();
				c.getMatrices().translate(mid, y + 11 - hk);
				c.getMatrices().scale(k, k);
				c.drawItem(item(i == 2 ? "minecraft:painting" : t.icon()), -8, -8);
				c.getMatrices().popMatrix();
			}
			if (!bgOpen && hit(bx, y, bw, h)) tip(name, bx, y + h + 3);
			if (!bgOpen) addSelf(bx, y, bw, h, () -> {
				theme = id;
				scroll = scrollAnim = 0;
				openAt = Util.getMeasuringTimeMs();
			});
		}
	}

	// ------------------------------------------------------------ Karten nach Themen
	private void grid(DrawContext c, int acc, long now, float ease) {
		List<Section> secs = sections();
		int gx = mainX(), gy = gridY(), gh = gridH(), right = mainR(), cols = cols(), total = 0;
		for (Section s : secs) total += HEAD + (s.looks.size() + cols - 1) / cols * (ch + GAP) + 4;
		float max = Math.max(0, total - gh);
		scroll = Math.max(0, Math.min(max, scroll));
		scrollAnim += (scroll - scrollAnim) * ease;
		if (Math.abs(scroll - scrollAnim) < .3f) scrollAnim = scroll;
		String selected = cfg.mix.get(cat().name()), applied = cfg.mixApplied.get(cat().name());
		float fade = 1 - Math.min(1f, (now - openAt) / 420f);
		fade = fade * fade * fade;
		double time = now / 1000.0;
		c.enableScissor(gx - 3, gy, right + 3, gy + gh);
		if (secs.isEmpty()) text(c, theme.equals(FAV) ? "Noch keine Favoriten: Look wählen und rechts aufs Herz." : "Nichts gefunden.", gx, gy + 6, 0xFFDDDDEE);
		int y = gy - Math.round(scrollAnim), nr = 0;
		for (Section s : secs) {
			if (y > gy - HEAD && y < gy + gh) {
				Ui.dot(c, gx + 4, y + 8, 5, s.color);
				text(c, s.name, gx + 12, y + 4, 0xFFFFFFFF);
				int lw = textRenderer.getWidth(tx(s.name)) + 20;
				Ui.rrad(c, gx + lw, y + 8, Math.max(2, right - gx - lw - 24), 1, 0, Ui.alpha(s.color, 0x40));
				String n = String.valueOf(s.looks.size());
				c.drawTextWithShadow(textRenderer, n, right - 6 - textRenderer.getWidth(n), y + 4, 0xFF9999AA);
			}
			y += HEAD;
			for (int i = 0; i < s.looks.size(); i++, nr++) {
				int x = gx + i % cols * (cw + GAP), cy = y + i / cols * (ch + GAP);
				if (cy + ch <= gy || cy >= gy + gh) continue;
				// neuer Bereich: Karten gleiten nacheinander herein
				card(c, s.looks.get(i), x + Math.round(fade * slideDir * (26 + i % cols * 9)), cy, gy, gy + gh, s.color, selected, applied, time, nr);
			}
			y += (s.looks.size() + cols - 1) / cols * (ch + GAP) + 4;
		}
		c.disableScissor();
		if (max > 0) {
			int kh = Math.max(18, (int) (gh * (long) gh / total)), ky = gy + Math.round((gh - kh) * scrollAnim / max);
			Ui.rrad(c, right + 6, gy, 4, gh, 2, 0x33FFFFFF);
			Ui.rrad(c, right + 6, ky, 4, kh, 2, acc);
			if ("bar".equals(dragId)) scroll = max * Math.max(0, Math.min(1, (my - gy - kh / 2f) / Math.max(1, gh - kh)));
			if (!bgOpen) addSelf(right + 4, gy, 8, gh, () -> dragId = "bar");
		}
	}

	private void card(DrawContext c, Textures.Variant v, int x, int y, int top, int bottom, int col, String selected, String applied, double time, int nr) {
		boolean sel = v.packId().equals(selected), on = v.packId().equals(applied);
		int y0 = Math.max(y, top), y1 = Math.min(y + ch, bottom);
		boolean hv = !bgOpen && my >= y0 && my < y1 && hit(x, y, cw, ch);
		if (hv) hovered = v;
		float hk = hover(x, y, cw, ch) * (hv ? 1 : 0);
		int up = Math.round(hk * 2);
		y -= up;
		if (sel) Ui.shadow(c, x, y, cw, ch, 8, Ui.alpha(GREEN, 0x60));
		else if (hk > 0) Ui.shadow(c, x, y, cw, ch, 8, Ui.alpha(col, (int) (hk * 0x70)));
		if (sel) Ui.rrad(c, x - 1, y - 1, cw + 2, ch + 2, 11, GREEN);
		Ui.rgrad(c, x, y, cw, ch, 10, Ui.lerp(0xFF2A2A3A, col, .10f + hk * .25f), Ui.lerp(0xFF15151E, col, .05f + hk * .10f));
		Previews.spin = time * (hv ? 1.8 : 1) + nr * .37;
		preview(c, cat(), v.packId(), x + 5 - up, y + 5 - up, cw - 10 + up * 2, cw - 10 + up * 2);
		Previews.spin = -1;
		small(c, v.label().replace(" (nur Augen)", ""), x + cw / 2, y + cw + 1, cw - 4, sel ? GREEN : 0xFFFFFFFF);
		StyleData.Look l = StyleArt.look(v.packId());
		if (l != null && cfg.stylesFav.contains(l.id())) small(c, "♥", x + 7, y + 4, 12, RED);
		if (on) {
			Ui.dot(c, x + cw - 7, y + 7, 9, GREEN);
			small(c, "✓", x + cw - 7, y + 4, 12, 0xFF0A1A14);
		}
		if (!bgOpen && y1 > y0) addSelf(x, y0, cw, y1 - y0, () -> {
			pick(v.packId());
			if (dbl) apply();
		});
	}

	// ------------------------------------------------------------ Vorschau rechts
	private void info(DrawContext c, int acc, long now) {
		int x = px + pw - 8 - INFO, y = gridY(), h = gridH(), mid = x + INFO / 2;
		Ui.rgrad(c, x, y, INFO, h, 14, 0xC01E1E2C, 0xC0121219);
		String sel = cfg.mix.get(cat().name()), pack = hovered != null ? hovered.packId() : sel != null && !sel.isEmpty() ? sel : "vanilla";
		StyleData.Look l = StyleArt.look(pack);
		StyleData.Theme t = l == null ? null : StyleData.theme(l.theme());
		int col = t == null ? 0xFFB0B0C4 : t.color();
		Ui.rrad(c, x + 6, y + 6, INFO - 12, 86, 10, Ui.lerp(0xFF1C1C28, col, .22f));
		Previews.spin = now / 1000.0;
		preview(c, cat(), pack, x + 30, y + 9, 80, 80);
		// klein daneben das Original zum Vergleichen
		Ui.rrad(c, x + 9, y + 59, 30, 30, 8, 0xD0101018);
		preview(c, cat(), "vanilla", x + 11, y + 61, 26, 26);
		Previews.spin = -1;
		if (!bgOpen && hit(x + 9, y + 59, 30, 30)) tip("Original zum Vergleichen", x + 9, y + 91);
		centeredFit(c, Textures.label(pack), mid, y + 97, INFO - 12, 0xFFFFFFFF);
		small(c, t == null ? "" : t.name(), mid, y + 108, INFO - 12, col);

		int by = y + 119, bw = (INFO - 16) / 2;
		StyleData.Look mine = StyleArt.look(sel);
		if (mine != null) {
			boolean fav = cfg.stylesFav.contains(mine.id());
			btn(c, x + 6, by, bw, 18, fav ? "♥ Gemerkt" : "♥ Merken", () -> {
				if (!cfg.stylesFav.remove(mine.id())) cfg.stylesFav.add(mine.id());
				Config.save();
			});
			btn(c, x + 10 + bw, by, bw, 18, "Original", () -> {
				cfg.mix.remove(cat().name());
				Config.save();
			});
			btn(c, x + 6, by + 21, INFO - 12, 18, "Für alle Bereiche", () -> pickAll(sel));
		} else {
			small(c, "Look anklicken = auswählen", mid, by + 4, INFO - 12, 0xFFC8C8D8);
			small(c, "Doppelklick = gleich ins Spiel", mid, by + 14, INFO - 12, 0xFFC8C8D8);
			if (sel != null && !sel.isEmpty()) btn(c, x + 6, by + 22, INFO - 12, 18, "Original", () -> {
				cfg.mix.remove(cat().name());
				Config.save();
			});
		}
		btn(c, x + 6, by + 42, INFO - 12, 18, "Zufall", this::random);
		if (cat().name().equals("Totem")) {
			int kw = (INFO - 12) / 3;
			for (int i = 0; i < 3; i++) {
				final int k = i;
				int kx = x + 6 + i * kw;
				Ui.rrad(c, kx, by + 64, kw - 2, 16, 8, kind == i ? Ui.lerp(acc, 0xFF000000, .15f) : 0x60000000);
				small(c, KINDS[i], kx + kw / 2 - 1, by + 69, kw - 4, 0xFFFFFFFF);
				if (!bgOpen) addSelf(kx, by + 64, kw - 2, 16, () -> {
					kind = k;
					scroll = 0;
				});
			}
		} else if (cat().name().equals("End Crystal")) glowSlider(c, x + 7, by + 68, INFO - 12, acc);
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
				cfg.stylesPerRow = n = v;
				cardSize();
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
		int lw = textRenderer.getWidth(tx("Glow")) + 8, bw = w - lw - 40;
		text(c, "Glow", x, y + 1, 0xFFDDDDEE);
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
	private void footer(DrawContext c, int acc, long now) {
		int y = py + ph - 29, x = px + pw - 8;
		int open = 0;
		for (Textures.Cat ct : Textures.CATS) if (!java.util.Objects.equals(cfg.mix.get(ct.name()), cfg.mixApplied.get(ct.name()))) open++;
		strong(c, x - INFO, y, INFO, 20, open > 0 ? "Anwenden (" + open + ")" : "Anwenden", open > 0 ? GREEN : acc, this::apply);
		boolean arm = now - resetAt < 3000;
		btn(c, x - INFO - 118, y, 110, 20, arm ? "Wirklich alles?" : "Alles zurücksetzen", () -> {
			if (Util.getMeasuringTimeMs() - resetAt < 3000) {
				resetAt = 0;
				cfg.mix.clear();
				apply();
			} else resetAt = Util.getMeasuringTimeMs();
		});
		btn(c, mainX() - 4, y, 90, 20, "Selber pixeln", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.PIXEL)));
		sizeSlider(c, mainX() + 100, y + 6, 170, acc);
		if (!status.isEmpty() && now - statusAt < 5000) {
			int w = textRenderer.getWidth(tx(status)) + 16, sx = mainX() + (mainR() - mainX() - w) / 2;
			Ui.rrad(c, sx, y - 22, w, 16, 7, 0xF0101018);
			text(c, status, sx + 8, y - 18, GREEN);
		}
	}

	/** Eigene Bilder/GIFs: einfach ins Fenster ziehen. */
	@Override
	protected void filesDropped(List<Path> paths) {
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
		btn(c, ox + ow - 150, oy + 5, 118, 18, "Format: " + new String[]{"Automatisch", "Füllen", "Ganzes Bild"}[Math.floorMod(cfg.bgMode, 3)], () -> {
			cfg.bgMode = Math.floorMod(cfg.bgMode + 1, 3);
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
