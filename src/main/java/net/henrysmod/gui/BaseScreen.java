package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Themes;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Gemeinsame Basis: skalierbares Panel, Buttons, Slider, Klick-Sound. */
public abstract class BaseScreen extends Screen {
	protected Screen parent;
	protected final Config cfg = Config.get();
	protected float s = 1f;
	protected int vw, vh, mx, my;
	protected int px, py, pw = 460, ph = 250;
	protected String dragId;
	protected int iconKind;
	protected net.minecraft.item.ItemStack tooltipStack;
	protected TextFieldWidget field;
	private int fx, fy, fw, fh;
	private final List<int[]> rects = new ArrayList<>();
	private final List<Runnable> runs = new ArrayList<>();
	private final List<int[]> rects2 = new ArrayList<>();
	private final List<Runnable> runs2 = new ArrayList<>();
	protected boolean tileEnabled = true;
	/** Halbdurchsichtiges Panel (Hintergrund scheint durch). */
	protected boolean glass;
	/** Höhe der Kopfzeile. */
	protected int headH = 32;
	private long openMs;
	private boolean opening;

	protected BaseScreen(String title, Screen parent) {
		super(Text.literal(title));
		this.parent = parent;
	}

	@Override
	protected void init() {
		if (cfg.phone) s = Math.min(cfg.uiScale, Math.min(width / (float) (pw + Phone.SIDE), height / (ph + 58f)));
		else s = Math.min(cfg.uiScale, Math.min(width / (pw + 16f), height / (ph + 16f)));
		vw = Math.round(width / s);
		vh = Math.round(height / s);
		px = (vw - pw) / 2;
		py = (vh - ph) / 2 + (cfg.phone ? 2 : 0);
		field = null;
		setup();
	}

	protected void setup() {
	}

	/** Panel so groß wie der Bildschirm, im Handy-Modus so groß wie ein Handy im Querformat. */
	protected void fill() {
		boolean p = cfg.phone;
		px = p ? Phone.SIDE / 2 : 6;
		py = p ? 27 : 6;
		pw = vw - 2 * px;
		ph = vh - (p ? 52 : 12);
	}

	/** Handy: eigene Kopfzeile, Inhalt füllt das ganze Display. */
	protected boolean bare;
	/** Handy: das Display ist ein Loch, dahinter läuft das Spiel (Kamera). */
	protected boolean hole;
	/** Handy: Vorschau, die wie ein Live-Bild von der Handykamera aussieht {x, y, w, h}. */
	protected int[] lens;
	private float[] from;
	protected float openP = 1;

	public void setParent(Screen p) {
		this.parent = p;
	}

	protected abstract void draw(DrawContext c, float delta);

	protected void onScroll(double amount) {
	}

	/** Wird nach dem skalierten Zeichnen aufgerufen (echte Bildschirm-Koordinaten). */
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
	}

	protected void addR(int x, int y, int w, int h, Runnable r) {
		rects2.add(new int[]{x, y, w, h});
		runs2.add(r);
	}

	protected int real(int v) {
		return Math.round(v * s);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		mx = Math.round(mouseX / s);
		my = Math.round(mouseY / s);
		long ms = net.minecraft.util.Util.getMeasuringTimeMs();
		frameDt = frameMs == 0 ? 0f : Math.min(0.1f, (ms - frameMs) / 1000f);
		frameMs = ms;
		rects.clear();
		runs.clear();
		rects2.clear();
		runs2.clear();
		Themes.Theme th = Themes.get(cfg.theme);
		boolean gm = Ui.glass();
		if (gm && cfg.glassBlur) try {
			c.applyBlur();
		} catch (IllegalStateException ignored) {
			// geht nur einmal pro Bild
		}
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		// Design-Effekt über den ganzen Bildschirm (hinter dem Menü)
		if (cfg.themeFx && !(cfg.phone && hole)) ThemeFx.draw(c, 0, 0, vw, vh, th, cfg.themeAmount, false, glass ? 0.8f : 1f);
		if (cfg.phone) {
			phone(c, th, ms, delta);
			c.getMatrices().popMatrix();
			if (!opening) afterDraw(c, mouseX, mouseY, delta);
			if (tooltipStack != null) c.drawItemTooltip(textRenderer, tooltipStack, mouseX, mouseY);
			tooltipStack = null;
			return;
		}
		// Menü ploppt beim Öffnen weich auf
		if (openMs == 0) openMs = ms;
		float op = Math.min(1f, (ms - openMs) / 190f);
		opening = op < 1f;
		if (opening) {
			float e = 1f - (float) Math.pow(1 - op, 3), sc = 0.93f + 0.07f * e;
			c.getMatrices().translate(px + pw / 2f, py + ph / 2f + (1 - e) * 8);
			c.getMatrices().scale(sc, sc);
			c.getMatrices().translate(-(px + pw / 2f), -(py + ph / 2f));
		}
		int body0 = Ui.alpha(Ui.lerp(Ui.lerp(th.bg(), 0xFF20202E, 0.45f), th.accent(), 0.07f), glass ? 0x20 : 0xE4);
		int body1 = Ui.alpha(Ui.lerp(th.bg(), 0xFF08080E, 0.5f), glass ? 0x38 : 0xF0);
		if (gm) {
			Ui.shadow(c, px, py + 4, pw, ph, 18, 0x70000000);
			Ui.shadow(c, px, py, pw, ph, 10, Ui.alpha(th.accent(), 0x38));
		} else if (!glass) {
			Ui.shadow(c, px, py + 5, pw, ph, 26, 0xB0000000);
			Ui.shadow(c, px, py, pw, ph, 12, Ui.alpha(th.accent(), 0x40));
		}
		// feiner Rand mit Verlauf zwischen den beiden Designfarben
		if (gm) glassBody(c, th);
		else {
			Ui.rgrad(c, px - 1, py - 1, pw + 2, ph + 2, 15, Ui.alpha(th.accent(), glass ? 0x60 : 0xB0), Ui.alpha(th.accent2(), glass ? 0x30 : 0x48));
			Ui.rgrad(c, px, py, pw, ph, 14, body0, body1);
		}
		if (!glass && !gm) {
			// zwei große, langsam wandernde Lichter im Panel
			c.enableScissor(px + 3, py + 3, px + pw - 3, py + ph - 3);
			double lt = ms / 5200.0;
			Ui.glowDot(c, px + (int) (pw * (0.18 + 0.10 * Math.sin(lt))), py + (int) (ph * 0.10), pw * 9 / 10, Ui.alpha(th.accent(), 0x2C));
			Ui.glowDot(c, px + (int) (pw * (0.86 + 0.08 * Math.cos(lt * 0.8))), py + (int) (ph * 0.92), pw * 8 / 10, Ui.alpha(th.accent2(), 0x20));
			c.disableScissor();
		}
		// Kopfzeile: etwas dunkler, darunter eine auslaufende Farblinie
		Ui.rgrad(c, px + 3, py + 3, pw - 6, headH - 5, 11, glass ? 0x18FFFFFF : 0x20FFFFFF, 0x05FFFFFF);
		Ui.hline(c, px + 10, py + headH, pw - 20, th.accent(), th.accent2(), 0xD0);
		if (!glass) Ui.decorate(c, px, py, pw, ph, th, false);
		draw(c, delta);
		// vordere Ebene: ein paar größere Teilchen fliegen über alles drüber
		if (cfg.themeFx) ThemeFx.draw(c, 0, 0, vw, vh, th, cfg.themeAmount, true, 0.6f);
		for (int i = rects.size() - 1; i >= 0; i--) {
			int[] r = rects.get(i);
			if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
				// Kacheln haben ihre eigene, mitgekippte Hervorhebung: keinen eckigen Rahmen darüber
				if (r.length < 5) Ui.glow(c, r[0], r[1], r[2], r[3], th.accent());
				break;
			}
		}
		c.getMatrices().popMatrix();
		if (!opening) afterDraw(c, mouseX, mouseY, delta);
		if (tooltipStack != null) {
			c.drawItemTooltip(textRenderer, tooltipStack, mouseX, mouseY);
			tooltipStack = null;
		}
	}

	/** Handy-Modus: Display wächst vom letzten Menü zum neuen, der Inhalt wächst mit. */
	private void phone(DrawContext c, Themes.Theme th, long ms, float delta) {
		float[] to = {px, py - Phone.TOP, pw, ph + Phone.TOP + Phone.BOTTOM};
		if (openMs == 0) {
			openMs = ms;
			from = Phone.from();
			if (from != null) for (int i = 0; i < 4; i++) from[i] /= s;
		}
		openP = Math.min(1f, (ms - openMs) / 300f);
		opening = openP < 1f;
		float e = 1f - (float) Math.pow(1 - openP, 3), k = from == null ? e : 1;
		float[] r = new float[4];
		for (int i = 0; i < 4; i++) r[i] = from == null ? to[i] : from[i] + (to[i] - from[i]) * e;
		// aus der Tasche: Handy kommt von unten hoch
		if (from == null) r[1] += (1 - e) * (vh * 0.8f);
		Phone.last = new float[]{r[0] * s, r[1] * s, r[2] * s, r[3] * s};
		Phone.lastMs = ms;
		if (!hole) c.fill(0, 0, vw, vh, Math.round(0x70 * k) << 24);
		Phone.body(c, r, th, hole, k, to, s * client.getWindow().getScaleFactor(), this instanceof PhoneScreen);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(r[0], r[1]);
		c.getMatrices().scale(r[2] / to[2], r[3] / to[3]);
		c.getMatrices().translate(-to[0], -to[1]);
		if (!bare) {
			c.fill(px + 8, py + headH, px + pw - 8, py + headH + 1, 0x24FFFFFF);
			// Strich unten: zurück zum Startbildschirm
			addQuiet(px + pw / 3, py + ph - 1, pw / 3, 11, () -> {
				net.henrysmod.PhoneSound.back();
				client.setScreen(new PhoneScreen());
			});
		}
		lens = null;
		draw(c, delta);
		if (lens != null) {
			int lx = lens[0], ly = lens[1], lw = lens[2], lh = lens[3];
			Phone.ring(c, lx, ly, lw, lh, 4, 10, 0xFFF2F2F8);
			Phone.ring(c, lx, ly, lw, lh, 1, 10, 0xFF101016);
			Ui.rrad(c, lx + lw - 38, ly + lh - 19, 31, 12, 6, 0xB0000000);
			Ui.dot(c, lx + lw - 31, ly + lh - 13, 5, ms % 1200 < 800 ? 0xFFFF3B30 : 0x60FF3B30);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(lx + lw - 26, ly + lh - 15.5f);
			c.getMatrices().scale(0.7f, 0.7f);
			c.drawText(textRenderer, "LIVE", 0, 0, 0xFFFFFFFF, false);
			c.getMatrices().popMatrix();
		}
		for (int i = rects.size() - 1; i >= 0; i--) {
			int[] q = rects.get(i);
			if (mx >= q[0] && mx < q[0] + q[2] && my >= q[1] && my < q[1] + q[3]) {
				if (q.length < 5) Ui.glow(c, q[0], q[1], q[2], q[3], th.accent());
				break;
			}
		}
		c.getMatrices().popMatrix();
		if (hole) Phone.frame(c, r);
		if (from != null) Phone.splash(c, r, openP);
		Phone.status(c, r);
	}

	/** Glas-Modus: getönte Scheibe mit Lichtkante und zwei schrägen Spiegelungen. */
	private void glassBody(DrawContext c, Themes.Theme th) {
		int tint = Ui.lerp(Ui.lerp(th.bg(), 0xFF141420, 0.4f), th.accent(), 0.10f);
		Ui.pane(c, px, py, pw, ph, 14, tint, Ui.lerp(th.accent(), th.accent2(), 0.3f), glass ? Ui.glassA(0x60, 0x18) : Ui.glassA(0xC8, 0x38));
		c.enableScissor(px + 2, py + 2, px + pw - 2, py + ph - 2);
		Quads q = new Quads(c, Ui.CIRCLE);
		float[][] st = {{0.10f, 0.13f}, {0.26f, 0.035f}, {0.74f, 0.08f}};
		for (float[] f : st) {
			float a = px + pw * f[0], w = pw * f[1], sl = ph * 0.42f;
			q.free(a + sl, py, .5f, .5f, 0x1CFFFFFF, a + sl + w, py, .5f, .5f, 0x1CFFFFFF, a + w, py + ph, .5f, .5f, 0x04FFFFFF, a, py + ph, .5f, .5f, 0x04FFFFFF);
		}
		q.draw();
		c.disableScissor();
	}

	/** Kein Vanilla-Hintergrund (kein Blur, keine Abdunklung). */
	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() == 1) {
			for (int i = rects2.size() - 1; i >= 0; i--) {
				int[] r = rects2.get(i);
				if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
					Ui.click();
					runs2.get(i).run();
					return true;
				}
			}
		}
		if (click.button() == 0) {
			for (int i = rects.size() - 1; i >= 0; i--) {
				int[] r = rects.get(i);
				if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
					if (r.length < 6) Ui.click();
					runs.get(i).run();
					return true;
				}
			}
			if (field != null) {
				boolean in = hit(fx, fy, fw, fh);
				field.setFocused(in);
				setFocused(in ? field : null);
			}
		}
		return true;
	}

	@Override
	public boolean mouseReleased(Click click) {
		if (dragId != null) {
			dragId = null;
			Config.save();
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		onScroll(v);
		return true;
	}

	@Override
	public void onFilesDropped(List<Path> paths) {
		net.henrysmod.ImgConvert.prepare(paths, l -> {
			if (client != null && client.currentScreen == this) filesDropped(l);
		});
	}

	protected void filesDropped(List<Path> paths) {
	}

	protected void toggle(DrawContext c, int x, int y, int w, int h, String label, boolean val, Runnable r) {
		float hk = hover(x, y, w, h);
		int sh = Math.min(12, h - 6), sw = sh * 2 - 1;
		Ui.card(c, x, y, w, h, Math.min(8, h / 2f), hk);
		// Text links, Schalter rechts (Knopf gleitet)
		String t = Lang.t(label);
		// lange Texte etwas kleiner statt abgeschnitten
		float ts = Math.min(1f, (w - sw - 17) / (float) Math.max(1, textRenderer.getWidth(styled(t, cfg.font))));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + 7, y + h / 2f - 4 * ts);
		c.getMatrices().scale(ts, ts);
		c.drawTextWithShadow(textRenderer, styled(t, cfg.font), 0, 0, val ? 0xFFFFFFFF : 0xFFB4B4C2);
		c.getMatrices().popMatrix();
		float k = switchAnim.getOrDefault(label, val ? 1f : 0f);
		k += ((val ? 1f : 0f) - k) * (1f - (float) Math.exp(-frameDt * 16));
		switchAnim.put(label, k);
		int sx = x + w - sw - 6, sy = y + (h - sh) / 2;
		Ui.sw(c, sx, sy, sw, sh, k);
		addSelf(x, y, w, h, r);
	}

	private final java.util.Map<String, Float> switchAnim = new java.util.HashMap<>();
	private long frameMs;
	/** Sekunden seit dem letzten Bild (für weiche Bewegungen). */
	protected float frameDt;

	/** Wert weich ans Ziel gleiten lassen (Scrollen). */
	protected float glide(float cur, float target) {
		cur += (target - cur) * (1f - (float) Math.exp(-frameDt * 16));
		return Math.abs(target - cur) < 0.002f ? target : cur;
	}

	/** Klickfläche, die ihre Hervorhebung selbst zeichnet. */
	protected void addSelf(int x, int y, int w, int h, Runnable r) {
		rects.add(new int[]{x, y, w, h, 1});
		runs.add(r);
	}

	/** Wie addSelf, aber ohne Klick-Ton (die Fläche macht ihren eigenen). */
	protected void addQuiet(int x, int y, int w, int h, Runnable r) {
		rects.add(new int[]{x, y, w, h, 1, 1});
		runs.add(r);
	}

	@Override
	public void removed() {
		Config.save();
		if (cfg.phone) openMs = 0;
	}

	@Override
	public void close() {
		if (cfg.phone && parent != null) net.henrysmod.PhoneSound.back();
		client.setScreen(parent);
	}

	// ---------- Helfer ----------

	protected boolean hit(int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	protected void add(int x, int y, int w, int h, Runnable r) {
		rects.add(new int[]{x, y, w, h});
		runs.add(r);
	}

	protected TextFieldWidget makeField(int x, int y, int w, int h, String hint) {
		fx = x;
		fy = y;
		fw = w;
		fh = h;
		TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, h, Text.empty()) {
			@Override
			public void renderWidget(DrawContext c, int mouseX, int mouseY, float delta) {
				// rundes Feld statt des eckigen Minecraft-Kastens
				int a = cfg.accent();
				boolean on = isFocused();
				if (Ui.glass()) Ui.pane(c, getX(), getY(), getWidth(), getHeight(), 6, 0xFF101018, on ? a : 0xFFB8B8D0, 0xA0);
				else {
					Ui.rrad(c, getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, 7, on ? Ui.alpha(a, 0xDD) : 0x40FFFFFF);
					Ui.rrad(c, getX(), getY(), getWidth(), getHeight(), 6, 0xF0101018);
				}
				plain = true;
				super.renderWidget(c, mouseX, mouseY, delta);
				plain = false;
				// Hinweis auch dann zeigen, wenn das Feld schon ausgewählt ist
				if (on && getText().isEmpty()) c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(hint, getWidth() - 16), getX() + 10, getY() + (getHeight() - 8) / 2, 0xFF9C9CB0);
			}

			private boolean plain;

			/** Nur beim Zeichnen ohne Kasten, damit Text und Cursor am richtigen Platz bleiben. */
			@Override
			public boolean drawsBackground() {
				return !plain && super.drawsBackground();
			}
		};
		f.setPlaceholder(Text.literal(hint));
		f.setMaxLength(48);
		addSelectableChild(f);
		setFocused(f);
		f.setFocused(true);
		field = f;
		return f;
	}

	public static final String[] FONTS = {"Standard", "Glatt (Unifont)", "Fett", "Kursiv", "Glatt + Fett"};

	/** Text in der gewählten Schriftart. */
	public static net.minecraft.text.Text styled(String s, int font) {
		net.minecraft.text.Style st = net.minecraft.text.Style.EMPTY;
		if (font == 1 || font == 4)
			st = st.withFont(new net.minecraft.text.StyleSpriteSource.Font(net.minecraft.util.Identifier.ofVanilla("uniform")));
		if (font == 2 || font == 4) st = st.withBold(true);
		if (font == 3) st = st.withItalic(true);
		return net.minecraft.text.Text.literal(s).setStyle(st);
	}

	protected net.minecraft.text.Text tx(String s) {
		return styled(Lang.t(s), cfg.font);
	}

	protected void text(DrawContext c, String t, int x, int y, int color) {
		c.drawTextWithShadow(textRenderer, tx(t), x, y, color);
	}

	protected void centered(DrawContext c, String t, int cx, int y, int color) {
		c.drawCenteredTextWithShadow(textRenderer, tx(t), cx, y, color);
	}

	/** Text, der bei Platzmangel kleiner wird statt überzulaufen. */
	protected void textFit(DrawContext c, String t, int x, int y, int maxW, int color) {
		float k = Math.min(1f, maxW / (float) Math.max(1, textRenderer.getWidth(tx(t))));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y + 4 - 4 * k);
		c.getMatrices().scale(k, k);
		c.drawTextWithShadow(textRenderer, tx(t), 0, 0, color);
		c.getMatrices().popMatrix();
	}

	protected void centeredFit(DrawContext c, String t, int cx, int y, int maxW, int color) {
		int w = Math.min(maxW, textRenderer.getWidth(tx(t)));
		textFit(c, t, cx - w / 2, y, maxW, color);
	}

	protected void bigCentered(DrawContext c, String t, int cx, int y, float scale, int color) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, y);
		c.getMatrices().scale(scale, scale);
		c.drawCenteredTextWithShadow(textRenderer, tx(t), 0, 0, color);
		c.getMatrices().popMatrix();
	}

	private final java.util.Map<Long, Float> hoverAnim = new java.util.HashMap<>();

	/** Weiche Hervorhebung (0 bis 1) für ein Rechteck unter der Maus. */
	protected float hover(int x, int y, int w, int h) {
		long key = ((long) x << 40) ^ ((long) y << 20) ^ ((long) w << 8) ^ h;
		float k = hoverAnim.getOrDefault(key, 0f);
		boolean hv = hit(x, y, w, h);
		if (!hv && k == 0f) return 0f;
		k += ((hv ? 1f : 0f) - k) * (1f - (float) Math.exp(-frameDt * 18));
		if (!hv && k < 0.01f) k = 0f;
		hoverAnim.put(key, k);
		return k;
	}

	protected void btn(DrawContext c, int x, int y, int w, int h, String label, Runnable r) {
		float k = hover(x, y, w, h);
		Ui.card(c, x, y, w, h, Math.min(8, h / 2f), k);
		centeredFit(c, label, x + w / 2, y + (h - 8) / 2, w - 6, 0xFFFFFFFF);
		addSelf(x, y, w, h, r);
	}

	/** Auffälliger Knopf, gefüllt mit einer Farbe (Hauptaktion). */
	protected void primary(DrawContext c, int x, int y, int w, int h, String label, int col, Runnable r) {
		float k = hover(x, y, w, h), rad = Math.min(9, h / 2f);
		Ui.shadow(c, x, y + 1, w, h, 9, Ui.alpha(col, Math.round(0x60 + 0x70 * k)));
		Ui.rgrad(c, x - 1, y - 1, w + 2, h + 2, rad + 1, Ui.alpha(Ui.lerp(col, 0xFFFFFFFF, 0.55f), 0xE0), Ui.alpha(col, 0xA0));
		Ui.rgrad(c, x, y, w, h, rad, Ui.lerp(col, 0xFFFFFFFF, 0.14f + 0.16f * k), Ui.lerp(col, 0xFF000000, 0.38f - 0.2f * k));
		Ui.rgrad(c, x + 2, y + 1, w - 4, h / 2, rad - 1, 0x2CFFFFFF, 0x04FFFFFF);
		centeredFit(c, label, x + w / 2, y + (h - 8) / 2, w - 8, 0xFFFFFFFF);
		addSelf(x, y, w, h, r);
	}

	protected void primary(DrawContext c, int x, int y, int w, int h, String label, Runnable r) {
		primary(c, x, y, w, h, label, Ui.lerp(cfg.accent(), 0xFF000000, 0.12f), r);
	}

	/** Flache Info-Karte ohne Hervorhebung, optional mit kleiner Überschrift. */
	protected void panel(DrawContext c, int x, int y, int w, int h, String title) {
		Ui.card(c, x, y, w, h, 10, 0f);
		if (title == null) return;
		Ui.rgrad(c, x + 9, y + 9, 3, 9, 1, cfg.accent(), Ui.lerp(cfg.accent(), 0xFFFFFFFF, 0.4f));
		textFit(c, title, x + 17, y + 10, w - 24, 0xFFFFFFFF);
	}

	/** Reiter nebeneinander, der gewählte ist gefüllt. */
	/** Luft links und rechts im Reiter zusammen. */
	protected int tabPad = 20;

	protected void tabs(DrawContext c, int x, int y, int h, String[] names, int sel, java.util.function.IntConsumer pick) {
		int total = 0;
		int[] ws = new int[names.length];
		for (int i = 0; i < names.length; i++) total += ws[i] = textRenderer.getWidth(tx(names[i])) + tabPad;
		Ui.rgrad(c, x - 2, y - 2, total + 4, h + 4, h / 2f + 2, 0x60000000, 0x38000000);
		for (int i = 0; i < names.length; i++) {
			final int t = i;
			float k = hover(x, y, ws[i], h);
			if (i == sel) {
				Ui.shadow(c, x + 2, y + 1, ws[i] - 4, h - 1, 6, Ui.alpha(cfg.accent(), 0x80));
				Ui.rgrad(c, x, y, ws[i], h, h / 2f, Ui.lerp(cfg.accent(), 0xFFFFFFFF, 0.12f), Ui.lerp(cfg.accent(), 0xFF000000, 0.3f));
			} else if (k > 0) Ui.rrad(c, x, y, ws[i], h, h / 2f, Ui.alpha(0xFFFFFF, Math.round(0x26 * k)));
			centered(c, names[i], x + ws[i] / 2, y + (h - 8) / 2, i == sel ? 0xFFFFFFFF : Ui.lerp(0xFF9A9AAE, 0xFFFFFFFF, k));
			addSelf(x, y, ws[i], h, () -> pick.accept(t));
			x += ws[i];
		}
	}

	/** Große Kachel mit Item-Icon und zwei Textzeilen. */
	/** Hover-Animation je Kachel (0 = normal, 1 = ganz gekippt). */
	private final java.util.Map<Long, Float> tiltAnim = new java.util.HashMap<>();
	private long tiltLastMs;
	private float tiltDt;

	protected void tile(DrawContext c, int x, int y, int w, int h, ItemStack icon, String l1, String l2, Runnable r) {
		boolean hv = hit(x, y, w, h);
		// Beim Drüberfahren kippt die Kachel leicht schräg zur Maus und wird etwas größer (weich animiert)
		long now = net.minecraft.util.Util.getMeasuringTimeMs();
		if (now != tiltLastMs) {
			tiltDt = tiltLastMs == 0 ? 0f : Math.min(0.1f, (now - tiltLastMs) / 1000f);
			tiltLastMs = now;
		}
		long key = ((long) x << 32) ^ (y & 0xFFFFFFFFL);
		float k = tiltAnim.getOrDefault(key, 0f);
		k += ((hv ? 1f : 0f) - k) * (1f - (float) Math.exp(-tiltDt * 14));
		tiltAnim.put(key, k);
		float rel = Math.max(-1f, Math.min(1f, (mx - (x + w / 2f)) / (w / 2f)));
		float ang = (float) Math.toRadians(-4.5f + rel * 2.5f) * k, tiltSc = 1f + 0.06f * k;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + w / 2f, y + h / 2f);
		c.getMatrices().rotate(ang);
		c.getMatrices().scale(tiltSc, tiltSc);
		c.getMatrices().translate(-(x + w / 2f), -(y + h / 2f));
		Ui.card(c, x, y, w, h, 10, k);
		Ui.glowDot(c, x + w / 2, y + 18, 52, Ui.alpha(cfg.accent(), Math.round(0x30 + 0x50 * k)));
		if (tileEnabled) c.fill(x + w / 2 - 12, y + h - 3, x + w / 2 + 12, y + h - 2, Ui.alpha(cfg.accent(), hv ? 0xFF : 0x99));
		if (icon != null) {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x + w / 2f - 12.8f, y + 5f);
			c.getMatrices().scale(1.6f, 1.6f);
			c.drawItem(icon, 0, 0);
			c.getMatrices().popMatrix();
		} else {
			c.getMatrices().pushMatrix();
			float sc = iconKind == 1 ? 1.55f : 2f;
			c.getMatrices().translate(x + w / 2f - (iconKind == 1 ? 16f : 9f) * sc / 2f, y + 6f);
			c.getMatrices().scale(sc, sc);
			if (iconKind == 1) Ui.gift(c, 0, 0);
			else Ui.lock(c, 0, 0);
			c.getMatrices().popMatrix();
		}
		c.drawCenteredTextWithShadow(textRenderer, tx(l1), x + w / 2, y + h - (l2 == null ? 19 : 24), 0xFFFFFFFF);
		if (l2 != null) c.drawCenteredTextWithShadow(textRenderer, tx(l2), x + w / 2, y + h - 13, 0xFFFFFFFF);
		if (!tileEnabled) {
			Ui.rrad(c, x, y, w, h, 8, 0xC81A1A20);
			c.drawCenteredTextWithShadow(textRenderer, tx("AUS"), x + w / 2, y + h / 2 - 4, 0xFF999999);
		}
		c.getMatrices().popMatrix();
		rects.add(new int[]{x, y, w, h, 1});
		runs.add(r);
	}

	protected void slider(DrawContext c, String id, int x, int y, int w, String label, float min, float max,
						  float val, Consumer<Float> set, Function<Float, String> fmt) {
		if (id.equals(dragId)) {
			float t = Math.max(0f, Math.min(1f, (mx - x) / (float) w));
			val = Math.round((min + t * (max - min)) * 100f) / 100f;
			set.accept(val);
		}
		float t = (val - min) / (max - min);
		t = Math.max(0f, Math.min(1f, t));
		text(c, label, x, y, 0xFFDDDDEE);
		String v = fmt.apply(val);
		text(c, v, x + w - textRenderer.getWidth(v), y, cfg.accent());
		int by = y + 12;
		boolean on = id.equals(dragId) || dragId == null && hit(x, by - 5, w, 16);
		int kx = x + 5 + Math.round((w - 10) * t);
		Ui.rgrad(c, x - 1, by - 1, w + 2, 8, 4, 0x18FFFFFF, 0x38FFFFFF);
		Ui.rgrad(c, x, by, w, 6, 3, 0xFF0E0E16, 0xFF1C1C28);
		if (kx - x > 6) {
			Ui.shadow(c, x + 1, by + 1, kx - x - 2, 4, 4, Ui.alpha(cfg.accent(), 0x60));
			Ui.rgrad(c, x, by, kx - x, 6, 3, Ui.lerp(cfg.accent(), 0xFFFFFFFF, 0.25f), Ui.lerp(cfg.accent(), 0xFF000000, 0.2f));
		}
		Ui.glowDot(c, kx, by + 3, on ? 30 : 20, Ui.alpha(cfg.accent(), on ? 0xC0 : 0x60));
		Ui.dot(c, kx, by + 3, on ? 14 : 12, 0xFFFFFFFF);
		Ui.dot(c, kx, by + 3, on ? 7 : 6, cfg.accent());
		addSelf(x, by - 5, w, 16, () -> dragId = id);
	}

	/** Schmaler Scrollbalken; max = größter Scroll-Wert (0 = kein Balken). */
	protected void scrollbar(DrawContext c, int x, int y, int h, float pos, float max) {
		if (max <= 0) return;
		int bh = Math.max(18, Math.round(h * h / (h + max * (max < 200 ? 12 : 1))));
		Ui.rrad(c, x, y, 4, h, 2, 0x28FFFFFF);
		Ui.rrad(c, x, y + Math.round((h - bh) * Math.min(1f, pos / max)), 4, bh, 2, cfg.accent());
	}

	private float pickHue;
	private static final int[] PICKS = {0xFF3B4E, 0xFF8A1A, 0xFFC83D, 0x5CE65A, 0x2EE6C8, 0x3DB7FF, 0x5A6BFF, 0x9B5CFF, 0xFF5CC0, 0xFFFFFF};

	/** Farbwahl: fertige Farben, Farbton- und Helligkeits-Leiste (braucht 46 Höhe). */
	protected void colorPick(DrawContext c, int x, int y, int w, int cur, java.util.function.IntConsumer set) {
		cur &= 0xFFFFFF;
		int n = PICKS.length, step = w / n, d = Math.min(15, step - 2);
		for (int i = 0; i < n; i++) {
			final int col = PICKS[i];
			int cx = x + step * i + step / 2, cy = y + 8;
			float k = hover(cx - d / 2, y, d, 16);
			if (cur == col) Ui.dot(c, cx, cy, d + 4, 0xFFFFFFFF);
			else if (k > 0) Ui.dot(c, cx, cy, d + 3, Ui.alpha(0xFFFFFF, Math.round(0x90 * k)));
			Ui.dot(c, cx, cy, d + (cur == col ? 1 : 0), 0xFF000000 | col);
			addSelf(cx - step / 2, y, step, 16, () -> set.accept(col));
		}
		float[] hsb = java.awt.Color.RGBtoHSB(cur >> 16 & 255, cur >> 8 & 255, cur & 255, null);
		if (hsb[1] > 0.03f && !"hue".equals(dragId)) pickHue = hsb[0];
		float shade = hsb[2] < 0.995f && hsb[1] > 0.97f ? 0.5f + (1 - hsb[2]) / 0.8f * 0.5f : hsb[1] * 0.5f;
		int by = y + 21, by2 = y + 35;
		boolean ch = false;
		if ("hue".equals(dragId)) {
			pickHue = Math.max(0, Math.min(0.999f, (mx - x) / (float) w));
			if (shade < 0.1f) shade = 0.5f;
			ch = true;
		} else if ("shade".equals(dragId)) {
			shade = Math.max(0, Math.min(1f, (mx - x) / (float) w));
			ch = true;
		}
		int pure = java.awt.Color.HSBtoRGB(pickHue, 1f, 1f);
		if (ch) set.accept(java.awt.Color.HSBtoRGB(pickHue, Math.min(1f, shade * 2), 1 - Math.max(0, shade - 0.5f) * 1.6f) & 0xFFFFFF);
		Quads q = new Quads(c, Ui.CIRCLE);
		for (int i = 0; i < 24; i++) {
			int a = java.awt.Color.HSBtoRGB(i / 24f, 1, 1), b = java.awt.Color.HSBtoRGB((i + 1) / 24f, 1, 1);
			q.rect(x + 3 + (w - 6) * i / 24f, by, (w - 6) / 24f, 7, .5f, .5f, .5f, .5f, a, b, b, a);
		}
		q.rect(x, by, 3.5f, 7, 0, 0, .5f, 1, 0xFFFF0000, 0xFFFF0000).rect(x + w - 3.5f, by, 3.5f, 7, .5f, 0, 1, 1, 0xFFFF0000, 0xFFFF0000);
		int dark = 0xFF000000 | Ui.lerp(pure, 0xFF000000, 0.8f);
		q.rect(x + 3, by2, w / 2f - 3, 7, .5f, .5f, .5f, .5f, 0xFFFFFFFF, pure, pure, 0xFFFFFFFF).rect(x + w / 2f, by2, w / 2f - 3, 7, .5f, .5f, .5f, .5f, pure, dark, dark, pure);
		q.rect(x, by2, 3.5f, 7, 0, 0, .5f, 1, 0xFFFFFFFF, 0xFFFFFFFF).rect(x + w - 3.5f, by2, 3.5f, 7, .5f, 0, 1, 1, dark, dark);
		q.draw();
		knob(c, x + Math.round(w * pickHue), by + 3, pure);
		knob(c, x + Math.round(w * shade), by2 + 3, 0xFF000000 | cur);
		addSelf(x - 3, by - 3, w + 6, 13, () -> dragId = "hue");
		addSelf(x - 3, by2 - 3, w + 6, 13, () -> dragId = "shade");
	}

	private void knob(DrawContext c, int cx, int cy, int col) {
		cx = Math.max(cx, 0);
		Ui.dot(c, cx, cy, 13, 0x70000000);
		Ui.dot(c, cx, cy, 11, 0xFFFFFFFF);
		Ui.dot(c, cx, cy, 8, col);
	}

	/** Titelzeile für Untermenüs: Zurück, Titel, Schließen. */
	protected void header(DrawContext c, String title) {
		bigCentered(c, title, px + pw / 2, py + 11, 1.4f, 0xFFFFFFFF);
		navButtons(c);
	}

	/** Server-Auswahl für Auktion und Giveaway: eine Karte je Server, danach läuft done. */
	protected void serverCards(DrawContext c, Runnable done) {
		int grey = 0xFFAAAAB8, cnt = net.henrysmod.Pay.SERVERS.length;
		bigCentered(c, "Auf welchem Server bist du?", px + pw / 2, py + 40, 1.5f, 0xFFFFFFFF);
		centeredFit(c, "Danach weiß die Mod, wie dort die Geld-Nachrichten aussehen.", px + pw / 2, py + 60, pw - 40, grey);
		int w = (pw - 28 - 10 * (cnt - 1)) / cnt, h = 196, y = py + 80;
		net.minecraft.item.Item[] icon = {net.minecraft.item.Items.SUNFLOWER, net.minecraft.item.Items.EMERALD, net.minecraft.item.Items.DIAMOND};
		int[] col = {0xFFFFC83A, 0xFF4BE38A, 0xFF5AC8FF};
		String[] info = {"Liest auch deinen Kontostand", "Beträge wie $1.000.000", "Beträge wie 10K, 1M oder 1B"};
		for (int i = 0; i < cnt; i++) {
			final int n = i;
			int x = px + 14 + i * (w + 10), cx = x + w / 2;
			boolean last = net.henrysmod.Pay.IDS[i].equals(cfg.auServer);
			float hk = hover(x, y, w, h);
			if (last) Ui.shadow(c, x, y, w, h, 12, Ui.alpha(col[i], 0x90));
			Ui.card(c, x, y, w, h, 14, last ? 1f : hk);
			Ui.glowDot(c, cx, y + 52, 110, Ui.alpha(col[i], Math.round(0x40 + 0x50 * hk)));
			float sc = 3.2f + 0.3f * hk;
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, y + 52);
			c.getMatrices().scale(sc, sc);
			c.drawItem(new net.minecraft.item.ItemStack(icon[i]), -8, -8);
			c.getMatrices().popMatrix();
			bigCentered(c, net.henrysmod.Pay.SERVERS[i], cx, y + 94, 1.8f, 0xFFFFFFFF);
			Ui.hline(c, x + 20, y + 118, w - 40, col[i], col[i], 0x70);
			centeredFit(c, "Nachricht im Chat:", cx, y + 128, w - 16, grey);
			centeredFit(c, net.henrysmod.Pay.example(i), cx, y + 141, w - 16, 0xFF6CF08C);
			centeredFit(c, info[i], cx, y + 156, w - 16, grey);
			centeredFit(c, last ? "Zuletzt gewählt" : "Klicken zum Auswählen", cx, y + 176, w - 16, last ? col[i] : 0xFFFFFFFF);
			addSelf(x, y, w, h, () -> {
				net.henrysmod.Pay.server(n);
				done.run();
			});
		}
		centered(c, "Gilt für Auktionen und Giveaways. Wechseln geht jederzeit oben rechts.", px + pw / 2, py + ph - 24, 0xFF77778C);
	}

	/** Werbung in den Chat schicken, daneben der Stift zum Ändern der Nachricht. */
	protected void advert(DrawContext c, int x, int y, int w, int h, boolean auction) {
		boolean sent = net.henrysmod.Advert.waiting();
		primary(c, x, y, w - 26, h, sent ? "Gesendet!" : "Werbung", sent ? 0xFF2FA85A : 0xFF2F6AC8, () -> net.henrysmod.Advert.send(auction));
		btn(c, x + w - 22, y, 22, h, "✎", () -> client.setScreen(new AdvertScreen(this, auction)));
	}

	/** Zurück links, Schließen rechts. */
	protected void navButtons(DrawContext c) {
		btn(c, px + 10, py + 8, pw < 260 ? 20 : 62, 17, pw < 260 ? "‹" : "‹ Zurück", this::close);
		btn(c, px + pw - 28, py + 8, 18, 17, "×", this::leave);
	}

	/** Ganz raus aus dem Menü. */
	protected void leave() {
		client.setScreen(null);
	}

	protected static String pct(float v) {
		return Math.round(v * 100f) + "%";
	}
}
