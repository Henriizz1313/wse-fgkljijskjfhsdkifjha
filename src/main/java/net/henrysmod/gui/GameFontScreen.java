package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Fonts;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Modul "Schriftart": links alle Schriften, jede in ihrem eigenen Aussehen, rechts eine Bühne mit Menü, Chat und Buchstaben.
 * Gewählt wird erst einmal nur zum Ansehen; geändert wird das Spiel erst mit "Anwenden".
 */
public class GameFontScreen extends BaseScreen {
	private static final int LW = 262, ROW = 28, STEP = 31, SW = 316, SH = 190, K = 3;
	private static final Pattern VARIANT = Pattern.compile("(?i)\\b(bold|italic|oblique|light|semilight|semibold|demibold|demi|extrabold|extralight|thin|medium|heavy|black|condensed|narrow|fett|kursiv|halbfett|schmal|mager|leicht)\\b");
	private static int counter, tab, stage;

	/** Fertige Textur mit Größe in Menü-Einheiten. */
	private record Pic(Identifier id, float w, float h) {}

	/** Eine Zeile auf der Bühne: x/y = Grundlinie, mid = um x zentriert, k = Größe. */
	private record Line(String s, float x, float y, int color, float k, boolean mid) {}

	private TextFieldWidget search;
	private float scroll, anim;
	private String status = "", pick, listKey = "";
	private float size;
	private List<Fonts.F> shown = List.of();
	private final Map<String, Pic> pics = new HashMap<>();
	private final Map<String, NativeImage> ready = new ConcurrentHashMap<>();
	private Pic big;
	private String bigKey = "";
	private volatile String bigWant = "";
	private volatile boolean closed;

	public GameFontScreen(Screen parent) {
		super("Schriftart", parent);
		pw = 14 + LW + 18 + SW + 14;
		ph = 376;
		pick = cfg.gameFont;
		size = cfg.gameFontSize;
	}

	@Override
	protected void setup() {
		closed = false;
		search = makeField(px + 14, py + 44, LW, 18, "Schrift suchen ...");
	}

	// ------------------------------------------------------------ Liste

	/** null = Minecraft-Standard, steht außer bei der Suche immer oben. */
	private List<Fonts.F> filtered() {
		String q = search == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
		String key = q + "|" + tab + "|" + Fonts.list().size() + "|" + cfg.fontFavs.size();
		if (key.equals(listKey)) return shown;
		if (!listKey.startsWith(q + "|" + tab + "|")) scroll = 0;
		listKey = key;
		List<Fonts.F> out = new ArrayList<>();
		if (q.isEmpty() && tab != 2) out.add(null);
		for (Fonts.F f : Fonts.list()) {
			if (!q.isEmpty() && !f.name().toLowerCase(Locale.ROOT).contains(q)) continue;
			if (tab == 0 && q.isEmpty() && VARIANT.matcher(f.name()).find() && !f.file().toString().equals(cfg.gameFont)) continue;
			if (tab == 2 && !cfg.fontFavs.contains(f.file().toString())) continue;
			out.add(f);
		}
		return shown = out;
	}

	private int listH() {
		return ph - 92 - 14;
	}

	private float maxScroll() {
		return Math.max(0, shown.size() * STEP - (STEP - ROW) - listH());
	}

	@Override
	protected void onScroll(double v) {
		if (mx < px + 14 + LW + 10) scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) v * STEP * 1.5f));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Schriftart");
		search.render(c, mx, my, delta);
		int x0 = px + 14, y0 = py + 92, h = listH();
		tabs(c, x0 + 2, py + 69, 16, new String[]{"Normal", "Alle", "Favoriten"}, tab, t -> tab = t);
		List<Fonts.F> fs = filtered();
		String n = Fonts.loading() ? "…" : String.valueOf(fs.size());
		text(c, n, x0 + LW - textRenderer.getWidth(n) - 2, py + 73, 0xFF8888A0);
		scroll = Math.min(scroll, maxScroll());
		anim = glide(anim, scroll);
		boolean inside = hit(x0, y0, LW, h);
		int budget = 3;
		c.enableScissor(x0 - 3, y0 - 2, x0 + LW + 3, y0 + h + 2);
		for (int i = Math.max(0, (int) (anim / STEP)); i < fs.size(); i++) {
			int y = y0 + i * STEP - Math.round(anim);
			if (y > y0 + h) break;
			Fonts.F f = fs.get(i);
			String file = f == null ? "" : f.file().toString();
			boolean sel = file.equals(pick), used = file.equals(cfg.gameFont);
			float k = inside ? hover(x0, y, LW, ROW) : 0;
			if (sel) Ui.shadow(c, x0 + 2, y + 1, LW - 4, ROW - 2, 6, Ui.alpha(cfg.accent(), 0x70));
			Ui.card(c, x0, y, LW, ROW, 8, sel ? 1f : k);
			if (used) Ui.rgrad(c, x0 + 5, y + 7, 3, ROW - 14, 1, 0xFF8CFFB0, 0xFF2FBF6A);
			int col = sel ? 0xFFFFFFFF : Ui.lerp(0xFFCFCFDC, 0xFFFFFFFF, k), maxW = LW - 46;
			if (f == null) c.drawTextWithShadow(textRenderer, Fonts.keep("Minecraft (Standard)", col), x0 + 14, y + 10, col);
			else {
				Pic p = pics.get(file);
				if (p == null && budget > 0 && ready.containsKey(file)) {
					budget--;
					pics.put(file, p = upload(ready.remove(file)));
				}
				if (p == null) {
					Previews.later("font|" + file, () -> name(f));
					textFit(c, f.name(), x0 + 14, y + 10, maxW, Ui.alpha(col, 0x60));
				} else {
					float s = Math.min(1f, maxW / p.w);
					pic(c, p, x0 + 14, y + ROW / 2f - p.h * s / 2, s, col);
				}
			}
			if (inside) addSelf(x0, Math.max(y, y0), LW, ROW, () -> pick = file);
			if (f != null) {
				boolean fav = cfg.fontFavs.contains(file);
				float sk = inside ? hover(x0 + LW - 26, y + 3, 22, 22) : 0;
				if (fav || k > 0) star(c, x0 + LW - 15, y + ROW / 2f, 5.5f + sk, fav ? 0xFFFFCB45 : Ui.alpha(0xFFFFFF, Math.round(0x50 + 0x70 * sk)));
				if (inside) addSelf(x0 + LW - 26, y + 3, 22, 22, () -> {
					if (!cfg.fontFavs.remove(file)) cfg.fontFavs.add(file);
					listKey = q();
				});
			}
		}
		c.disableScissor();
		scrollbar(c, x0 + LW + 6, y0, h, anim, maxScroll());
		if (Fonts.loading()) centered(c, "Schriften werden gesucht ...", x0 + LW / 2, y0 + 60, 0xFF9999AA);
		else if (fs.isEmpty()) {
			centered(c, tab == 2 ? "Noch keine Favoriten" : "Keine Schrift gefunden", x0 + LW / 2, y0 + 60, 0xFFB8B8C8);
			if (tab == 2) centeredFit(c, "Klicke bei einer Schrift auf den Stern", x0 + LW / 2, y0 + 74, LW - 20, 0xFF8888A0);
		}
		right(c, x0 + LW + 18, py + 44);
	}

	/** Liste neu bauen, aber nicht nach oben springen. */
	private String q() {
		return (search == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT)) + "|" + tab + "|neu";
	}

	private static void star(DrawContext c, float cx, float cy, float r, int col) {
		Quads q = new Quads(c, Ui.CIRCLE);
		for (int i = 0; i < 5; i++) {
			double a = -Math.PI / 2 + i * Math.PI * 2 / 5, l = a - Math.PI / 5, e = a + Math.PI / 5;
			q.free(cx, cy, .5f, .5f, col, cx + (float) Math.cos(l) * r * .45f, cy + (float) Math.sin(l) * r * .45f, .5f, .5f, col,
				cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, .5f, .5f, col, cx + (float) Math.cos(e) * r * .45f, cy + (float) Math.sin(e) * r * .45f, .5f, .5f, col);
		}
		q.draw();
	}

	// ------------------------------------------------------------ Bühne

	private void right(DrawContext c, int x, int y) {
		Fonts.F f = Fonts.find(pick);
		tabs(c, x + 2, y + 1, 16, new String[]{"Menü", "Chat", "Buchstaben"}, stage, t -> stage = t);
		y += 24;
		Ui.shadow(c, x, y, SW, SH, 8, Ui.alpha(cfg.accent(), 0x50));
		Ui.rgrad(c, x - 1, y - 1, SW + 2, SH + 2, 10, Ui.alpha(cfg.accent(), 0xC0), Ui.alpha(cfg.accent(), 0x50));
		Ui.rgrad(c, x, y, SW, SH, 9, stage == 2 ? 0xFF1A1A26 : 0xFF2C3E55, stage == 2 ? 0xFF0E0E16 : 0xFF182416);
		List<Line> ls = new ArrayList<>();
		if (stage == 0) {
			ls.add(new Line("Spielmenü", SW / 2f, 24, 0xFFFFFF, 1, true));
			String[] b = {"Zurück zum Spiel", "Fortschritte", "Statistiken", "Feedback geben", "Fehler melden", "Optionen ...", "Im LAN öffnen", "Speichern und zurück"};
			int bw = 208, bx = (SW - bw) / 2;
			for (int i = 0; i < 8; i++) {
				boolean full = i == 0 || i == 7;
				int by = 38 + (i == 0 ? 0 : i == 7 ? 4 : (i + 1) / 2) * 26, w = full ? bw : bw / 2 - 2, xx = full || i % 2 == 1 ? bx : bx + bw / 2 + 2;
				boolean hv = hit(x + xx, y + by, w, 20);
				c.drawGuiTexture(RenderPipelines.GUI_TEXTURED, Identifier.ofVanilla(hv ? "widget/button_highlighted" : "widget/button"), x + xx, y + by, w, 20);
				ls.add(new Line(b[i], xx + w / 2f, by + 14, 0xFFFFFF, 1, true));
			}
		} else if (stage == 1) {
			String me = client.getSession().getUsername();
			String[][] m = {{me, "Hat jemand noch Golden Apples?"}, {"Alex", "Ja, komm zum Spawn!"}, {me, "Perfekt, bin gleich da :)"}, {null, "Alex hat den Fortschritt [Diamanten!] erzielt"}, {"Steve", "GG! Das war ein guter Kampf"}, {null, "Herzlich willkommen auf dem Server!"}};
			Ui.rrad(c, x + 8, y + 20, SW - 16, m.length * 17 + 12, 5, 0x80000000);
			for (int i = 0; i < m.length; i++) {
				float ly = 37 + i * 17, lx = 16;
				String s = m[i][1];
				if (m[i][0] != null && f != null && cfg.fontNames) {
					String nm = "<" + m[i][0] + "> ";
					c.drawTextWithShadow(textRenderer, Fonts.keep(nm, 0xFFFFFF), x + 16, y + Math.round(ly) - 8, 0xFFFFFFFF);
					lx += textRenderer.getWidth(Fonts.keep(nm, 0xFFFFFF));
				} else if (m[i][0] != null) s = "<" + m[i][0] + "> " + s;
				ls.add(new Line(s, lx, ly, i == 5 ? 0xFFD84A : i == 3 ? 0x9CFFB0 : 0xFFFFFF, 1, false));
			}
			Ui.rrad(c, x + 8, y + SH - 28, SW - 16, 18, 4, 0xA0000000);
			ls.add(new Line("Nachricht schreiben_", 16, SH - 15, 0xDDDDDD, 1, false));
		} else {
			ls.add(new Line("AaBbCc 123", SW / 2f, 44, 0xFFFFFF, 3, true));
			ls.add(new Line("ABCDEFGHIJKLMNOPQRSTUVWXYZ", SW / 2f, 74, 0xE4E4F0, 1.4f, true));
			ls.add(new Line("abcdefghijklmnopqrstuvwxyz", SW / 2f, 94, 0xE4E4F0, 1.4f, true));
			ls.add(new Line("ÄÖÜ äöü ß  0123456789  !?&%€()", SW / 2f, 114, 0xE4E4F0, 1.4f, true));
			ls.add(new Line("Zwölf Boxkämpfer jagen Viktor quer über den Sylter Deich", SW / 2f, 142, 0xB8B8CC, 1, true));
			ls.add(new Line("Hitbox · Fullbright · Drop Protection · 60 FPS", SW / 2f, 162, cfg.accent() & 0xFFFFFF, 1, true));
		}
		if (f == null) for (Line l : ls) {
			// echte Minecraft-Schrift
			var t = Fonts.keep(l.s, l.color);
			float w = textRenderer.getWidth(t), k = Math.min(l.k, (SW - 16) / w);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x + (l.mid ? Math.round(l.x - w * k / 2) : l.x), y + l.y - 8 * k);
			c.getMatrices().scale(k, k);
			c.drawTextWithShadow(textRenderer, t, 0, 0, 0xFF000000 | l.color);
			c.getMatrices().popMatrix();
		} else {
			String key = pick + "|" + size + "|" + stage + "|" + cfg.fontNames + "|" + cfg.accent();
			bigWant = key;
			NativeImage ni = ready.remove("*" + key);
			if (ni != null) {
				if (big != null) client.getTextureManager().destroyTexture(big.id);
				big = upload(ni);
				bigKey = key;
			}
			float sz = size;
			if (!key.equals(bigKey)) Previews.later("fontstage", () -> stageImage(f, sz, ls, key));
			if (big != null && bigKey.endsWith("|" + stage + "|" + cfg.fontNames + "|" + cfg.accent())) pic(c, big, x, y, 1f, -1);
			else centered(c, "…", x + SW / 2, y + SH - 14, 0xFF8888A0);
		}
		y += SH + 10;
		// Name der gezeigten Schrift und ob sie schon im Spiel ist
		boolean same = pick.equals(cfg.gameFont) && (pick.isEmpty() || size == cfg.gameFontSize);
		textFit(c, f == null ? "Minecraft (Standard)" : f.name(), x, y, SW - 90, 0xFFFFFFFF);
		String st = same ? "Im Spiel aktiv" : "Nur Vorschau";
		text(c, st, x + SW - textRenderer.getWidth(tx(st)), y, same ? 0xFF8CFFB0 : 0xFFFFCB45);
		slider(c, "gfs", x, y + 16, SW, "Größe", 6f, 14f, size, v -> size = Math.round(v * 2f) / 2f, v -> String.format(Locale.ROOT, "%.1f", v));
		toggle(c, x, y + 40, SW, 20, "Spielernamen in der Minecraft-Schrift lassen", cfg.fontNames, () -> cfg.fontNames = !cfg.fontNames);
		primary(c, x, y + 66, SW - 128, 22, same ? "Erneut anwenden" : "Anwenden", () -> use(pick));
		btn(c, x + SW - 120, y + 66, 120, 22, "Minecraft-Schrift", () -> use(""));
		if (!status.isEmpty()) textFit(c, status, x + 2, y + 92, SW - 4, status.startsWith("Fehler") ? 0xFFFF8080 : 0xFF9CFFB0);
	}

	private void use(String file) {
		Fonts.F f = Fonts.find(file);
		if (f == null && !file.isEmpty()) return;
		pick = cfg.gameFont = file;
		cfg.gameFontSize = size;
		Config.save();
		status = Fonts.apply(f, size);
	}

	// ------------------------------------------------------------ Bilder (im Hintergrund gemalt)

	private Pic upload(NativeImage ni) {
		Identifier id = Identifier.of("henrysmod", "fontpreview/p" + counter++);
		Pic p = new Pic(id, ni.getWidth() / (float) K, ni.getHeight() / (float) K);
		client.getTextureManager().registerTexture(id, Previews.smooth(ni));
		return p;
	}

	private static void pic(DrawContext c, Pic p, float x, float y, float s, int col) {
		new Quads(c, p.id).rect(x, y, p.w * s, p.h * s, 0, 0, 1, 1, col, col).draw();
	}

	private static Graphics2D pen(BufferedImage im) {
		Graphics2D g = im.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		return g;
	}

	private void put(String key, BufferedImage im) {
		NativeImage ni = Previews.toNative(im);
		if (closed) ni.close();
		else {
			NativeImage old = ready.put(key, ni);
			if (old != null) old.close();
		}
	}

	/** Name einer Schrift in ihrem eigenen Aussehen. */
	private void name(Fonts.F f) {
		String file = f.file().toString();
		if (closed || ready.containsKey(file)) return;
		Font font = Fonts.awt(f).deriveFont(13f * K);
		FontMetrics m = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics().getFontMetrics(font);
		// sehr hohe oder flache Schriften auf die Zeile bringen
		float k = Math.min(1f, 24f * K / Math.max(1, m.getAscent() + m.getDescent()));
		if (k < 1) m = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics().getFontMetrics(font = font.deriveFont(13f * K * Math.max(0.6f, k)));
		BufferedImage im = new BufferedImage(Math.max(1, Math.min(2000, m.stringWidth(f.name()) + 4 * K)), 26 * K, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = pen(im);
		g.setFont(font);
		g.setColor(Color.WHITE);
		g.drawString(f.name(), K, (26 * K - m.getAscent() - m.getDescent()) / 2 + m.getAscent());
		g.dispose();
		put(file, im);
	}

	private void stageImage(Fonts.F f, float size, List<Line> ls, String key) {
		if (closed || !key.equals(bigWant)) return;
		BufferedImage im = new BufferedImage(SW * K, SH * K, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = pen(im);
		Font base = Fonts.awt(f);
		for (Line l : ls) {
			Font fo = base.deriveFont(size * l.k * K);
			int w = g.getFontMetrics(fo).stringWidth(l.s), max = (int) ((SW - 12 - (l.mid ? 0 : l.x)) * K);
			if (l.k > 1 && w > max) w = g.getFontMetrics(fo = base.deriveFont(size * l.k * K * max / w)).stringWidth(l.s);
			g.setFont(fo);
			int x = Math.round(l.x * K) - (l.mid ? w / 2 : 0), y = Math.round(l.y * K);
			g.setColor(new Color(l.color >> 2 & 0x3F3F3F));
			g.drawString(l.s, x + K, y + K);
			g.setColor(new Color(l.color));
			g.drawString(l.s, x, y);
		}
		g.dispose();
		put("*" + key, im);
	}

	@Override
	public void removed() {
		closed = true;
		var tm = client.getTextureManager();
		for (Pic p : pics.values()) tm.destroyTexture(p.id);
		pics.clear();
		if (big != null) tm.destroyTexture(big.id);
		big = null;
		bigKey = "";
		for (String k : List.copyOf(ready.keySet())) {
			NativeImage n = ready.remove(k);
			if (n != null) n.close();
		}
		super.removed();
	}
}
