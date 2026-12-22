package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Fonts;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Modul "Schriftart": Minecraft-Schrift durch eine installierte Schrift ersetzen, mit Vorschau des Spielmenüs. */
public class GameFontScreen extends BaseScreen {
	private static final int PW = 300, PH = 200, K = 2; // Vorschaugröße (GUI-Einheiten) und Bildauflösung
	private TextFieldWidget search;
	private int scroll;
	private String status = "";
	private Identifier tex;
	private String texKey = "";
	private static int counter;

	public GameFontScreen(Screen parent) {
		super("Schriftart", parent);
		pw = 600;
		ph = 340;
	}

	@Override
	protected void setup() {
		search = makeField(px + 12, py + 36, 250, 18, "Schrift suchen ...");
	}

	@Override
	protected void onScroll(double v) {
		if (mx < px + 270) scroll = Math.max(0, scroll - (int) Math.signum(v) * 2);
	}

	private List<Fonts.F> filtered() {
		String q = search == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
		List<Fonts.F> out = new ArrayList<>();
		out.add(null); // Minecraft-Standard
		for (Fonts.F f : Fonts.list()) if (q.isEmpty() || f.name().toLowerCase(Locale.ROOT).contains(q)) out.add(f);
		return out;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Schriftart");
		search.render(c, mx, my, delta);
		List<Fonts.F> fs = filtered();
		Fonts.F chosen = Fonts.find(cfg.gameFont);
		int top = py + 60, rowH = 17, vis = (py + ph - 14 - top) / rowH;
		scroll = Math.max(0, Math.min(Math.max(0, fs.size() - vis), scroll));
		Fonts.F hovered = null;
		boolean hoverAny = false;
		for (int i = 0; i < vis && i + scroll < fs.size(); i++) {
			Fonts.F f = fs.get(i + scroll);
			int y = top + i * rowH;
			boolean sel = f == null ? chosen == null : chosen != null && f.file().equals(chosen.file());
			boolean hv = hit(px + 12, y, 250, rowH - 2);
			if (hv) {
				hovered = f;
				hoverAny = true;
			}
			Ui.rr(c, px + 12, y, 250, rowH - 2, sel ? Ui.alpha(cfg.accent(), 0xAA) : hv ? 0xEE262636 : 0xAA13131D);
			String n = f == null ? "Minecraft (Standard)" : f.name();
			if (textRenderer.getWidth(n) > 236) n = textRenderer.trimToWidth(n, 228) + "…";
			text(c, n, px + 18, y + 4, 0xFFFFFFFF);
			add(px + 12, y, 250, rowH - 2, () -> cfg.gameFont = f == null ? "" : f.file().toString());
		}
		if (Fonts.loading()) text(c, "Schriften werden gesucht ...", px + 18, top + rowH + 4, 0xFF9999AA);
		if (fs.size() > vis) {
			int trackH = vis * rowH, barH = Math.max(16, trackH * vis / fs.size());
			int barY = top + (trackH - barH) * scroll / Math.max(1, fs.size() - vis);
			c.fill(px + 264, barY, px + 266, barY + barH, Ui.alpha(cfg.accent(), 0xCC));
		}

		// Vorschau rechts: so sieht das Spielmenü mit der Schrift aus
		int rx = px + 286, ry = py + 36;
		Fonts.F pv = hoverAny ? hovered : chosen;
		text(c, "Vorschau" + (hoverAny ? " (Maus)" : ""), rx, ry, 0xFF8888A0);
		Ui.rrad(c, rx - 2, ry + 11, PW + 4, PH + 4, 6, Ui.alpha(cfg.accent(), 0x80));
		Identifier t = preview(pv, cfg.gameFontSize);
		if (t != null) c.drawTexture(RenderPipelines.GUI_TEXTURED, t, rx, ry + 13, 0f, 0f, PW, PH, PW * K, PH * K, PW * K, PH * K);
		c.drawTextWithShadow(textRenderer, nameLine(), rx + 7, ry + 13 + 168, 0xFFFFFFFF);
		slider(c, "gfs", rx, ry + PH + 18, 170, "Größe", 6f, 14f, cfg.gameFontSize,
			v -> cfg.gameFontSize = Math.round(v * 2f) / 2f, v -> String.format(Locale.ROOT, "%.1f", v));
		btn(c, rx + 180, ry + PH + 18, 120, 22, "Anwenden", () -> {
			Config.save();
			status = Fonts.apply(Fonts.find(cfg.gameFont), cfg.gameFontSize);
		});
		toggle(c, rx, ry + PH + 46, 300, 20, "Spielernamen in der Minecraft-Schrift lassen", cfg.fontNames, () -> cfg.fontNames = !cfg.fontNames);
		if (!status.isEmpty()) text(c, status, rx, ry + PH + 72, 0xFF9CFFB0);
		else text(c, (Fonts.list().size()) + " Schriften gefunden. Klick = auswählen, dann Anwenden.", rx, ry + PH + 72, 0xFF777788);
	}

	/** Name in der Minecraft-Schrift, so wie er im Chat bleibt. */
	private net.minecraft.text.Text nameLine() {
		return Fonts.name(net.minecraft.text.Text.literal("<" + client.getSession().getUsername() + "> "));
	}

	private int nameW() {
		return textRenderer.getWidth(nameLine());
	}

	/** Zeichnet das Spielmenü mit der Schrift als Bild (Minecraft-Knöpfe, Titel, Chatzeile). */
	private Identifier preview(Fonts.F f, float size) {
		String key = (f == null ? "mc" : f.file().toString()) + "|" + size;
		if (key.equals(texKey) && tex != null) return tex;
		try {
			BufferedImage im = new BufferedImage(PW * K, PH * K, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = im.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, f == null ? RenderingHints.VALUE_TEXT_ANTIALIAS_OFF : RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
			// abgedunkelter Hintergrund wie beim Pausemenü über der Welt
			g.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x3A4A5E), 0, PH * K, new Color(0x1A2418)));
			g.fillRect(0, 0, PW * K, PH * K);
			g.setColor(new Color(0, 0, 0, 110));
			g.fillRect(0, 0, PW * K, PH * K);
			Font font = f == null ? new Font(Font.MONOSPACED, Font.BOLD, Math.round(size * K)) : Fonts.awt(f).deriveFont(size * K);
			g.setFont(font);
			centered(g, "Spielmenü", PW * K / 2, 22 * K);
			int bw = 200, x0 = (PW - bw) / 2;
			button(g, "Zurück zum Spiel", x0, 40, bw);
			button(g, "Fortschritte", x0, 64, bw / 2 - 2);
			button(g, "Statistiken", x0 + bw / 2 + 2, 64, bw / 2 - 2);
			button(g, "Feedback geben", x0, 88, bw / 2 - 2);
			button(g, "Fehler melden", x0 + bw / 2 + 2, 88, bw / 2 - 2);
			button(g, "Optionen ...", x0, 112, bw / 2 - 2);
			button(g, "Im LAN öffnen", x0 + bw / 2 + 2, 112, bw / 2 - 2);
			button(g, "Speichern und zurück", x0, 136, bw);
			g.setColor(new Color(0, 0, 0, 120));
			g.fillRect(4 * K, 166 * K, 180 * K, 22 * K);
			// der Name wird darüber mit der echten Minecraft-Schrift gezeichnet
			shadowText(g, "GG! Golden Apples: 53", (7 + nameW()) * K, 175 * K, Color.WHITE);
			shadowText(g, "Herzlich willkommen auf dem Server", 7 * K, 185 * K, new Color(0xFFD84A));
			g.dispose();
			ByteArrayOutputStream bos = new ByteArrayOutputStream();
			ImageIO.write(im, "png", bos);
			NativeImage ni = NativeImage.read(new ByteArrayInputStream(bos.toByteArray()));
			if (tex != null) client.getTextureManager().destroyTexture(tex);
			tex = Identifier.of("henrysmod", "fontpreview/p" + (counter++));
			client.getTextureManager().registerTexture(tex, new NativeImageBackedTexture(() -> "henrysmod_fontpreview", ni));
			texKey = key;
			return tex;
		} catch (Throwable e) {
			return tex;
		}
	}

	private static void button(Graphics2D g, String label, int x, int y, int w) {
		int h = 20;
		g.setColor(Color.BLACK);
		g.fillRect(x * K, y * K, w * K, h * K);
		g.setColor(new Color(0x6F6F6F));
		g.fillRect(x * K + K, y * K + K, w * K - 2 * K, h * K - 2 * K);
		g.setColor(new Color(0xA8A8A8));
		g.fillRect(x * K + K, y * K + K, w * K - 2 * K, K);
		g.fillRect(x * K + K, y * K + K, K, h * K - 2 * K);
		g.setColor(new Color(0x4C4C4C));
		g.fillRect(x * K + K, y * K + h * K - 2 * K, w * K - 2 * K, K);
		centered(g, label, (x + w / 2) * K, (y + 14) * K);
	}

	private static void centered(Graphics2D g, String s, int cx, int baseline) {
		int w = g.getFontMetrics().stringWidth(s);
		shadowText(g, s, cx - w / 2, baseline, Color.WHITE);
	}

	private static void shadowText(Graphics2D g, String s, int x, int baseline, Color col) {
		g.setColor(new Color(col.getRed() / 4, col.getGreen() / 4, col.getBlue() / 4));
		g.drawString(s, x + K, baseline + K);
		g.setColor(col);
		g.drawString(s, x, baseline);
	}

	@Override
	public void removed() {
		if (tex != null) client.getTextureManager().destroyTexture(tex);
		tex = null;
		super.removed();
	}
}
