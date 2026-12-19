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

	protected BaseScreen(String title, Screen parent) {
		super(Text.literal(title));
		this.parent = parent;
	}

	@Override
	protected void init() {
		s = Math.min(cfg.uiScale, Math.min(width / (pw + 16f), height / (ph + 16f)));
		vw = Math.round(width / s);
		vh = Math.round(height / s);
		px = (vw - pw) / 2;
		py = (vh - ph) / 2;
		field = null;
		setup();
	}

	protected void setup() {
	}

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
		rects.clear();
		runs.clear();
		rects2.clear();
		runs2.clear();
		Themes.Theme th = Themes.get(cfg.theme);
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		// Glas-Look: halb durchsichtig, Milchglas-Verlauf, heller Rand und Glanz oben
		int top = Ui.alpha(Ui.lerp(th.bg(), th.accent(), 0.10f), glass ? 0x14 : 0xC8);
		int bottom = Ui.alpha(Ui.lerp(th.bg(), 0xFF000000, 0.30f), glass ? 0x30 : 0xDC);
		// Design-Effekt über den ganzen Bildschirm (hinter dem Menü, scheint durchs Glas)
		if (cfg.themeFx) ThemeFx.draw(c, 0, 0, vw, vh, th, 1f, false, glass ? 0.8f : 1f);
		// weicher Schatten
		if (!glass) {
			Ui.rrad(c, px - 8, py - 4, pw + 16, ph + 16, 18, 0x14000000);
			Ui.rrad(c, px - 4, py - 2, pw + 8, ph + 9, 14, 0x22000000);
		}
		// Rand: Akzent außen, feiner heller Glasrand innen
		Ui.rrad(c, px - 1, py - 1, pw + 2, ph + 2, 12, Ui.alpha(th.accent(), glass ? 0x50 : 0x70));
		Ui.rrad(c, px, py, pw, ph, 11, Ui.alpha(0xFFFFFFFF, glass ? 0x10 : 0x26));
		Ui.rrad(c, px + 1, py + 1, pw - 2, ph - 2, 10, top);
		c.fillGradient(px + 4, py + 4, px + pw - 4, py + ph - 4, top, bottom);
		if (!glass) {
			// Milchglas-Glanz: heller Schimmer oben, sanft auslaufend
			c.fillGradient(px + 6, py + 2, px + pw - 6, py + Math.min(70, ph / 3), 0x1CFFFFFF, 0x00FFFFFF);
			// schräger Lichtstreifen
			for (int k = 0; k < 18; k++) {
				int x0 = px + pw / 5 + k * 3;
				c.fillGradient(x0, py + 3, x0 + 2, py + ph / 2, Ui.alpha(0xFFFFFF, 0x07), 0);
			}
		}
		// Glanzlinie oben und Trennlinie unter dem Titel
		c.fill(px + 12, py + 1, px + pw - 12, py + 2, 0x40FFFFFF);
		c.fill(px + 16, py + 31, px + pw - 16, py + 32, Ui.alpha(th.accent(), 0x40));
		if (!glass) Ui.decorate(c, px, py, pw, ph, th, false);
		draw(c, delta);
		// vordere Ebene: ein paar größere Teilchen fliegen über alles drüber
		if (cfg.themeFx) ThemeFx.draw(c, 0, 0, vw, vh, th, 1f, true, 0.9f);
		for (int i = rects.size() - 1; i >= 0; i--) {
			int[] r = rects.get(i);
			if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
				// Kacheln haben ihre eigene, mitgekippte Hervorhebung: keinen eckigen Rahmen darüber
				if (r.length < 5) Ui.glow(c, r[0], r[1], r[2], r[3], th.accent());
				break;
			}
		}
		c.getMatrices().popMatrix();
		afterDraw(c, mouseX, mouseY, delta);
		if (tooltipStack != null) {
			c.drawItemTooltip(textRenderer, tooltipStack, mouseX, mouseY);
			tooltipStack = null;
		}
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
					Ui.click();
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
		filesDropped(paths);
	}

	protected void filesDropped(List<Path> paths) {
	}

	protected void toggle(DrawContext c, int x, int y, int w, int h, String label, boolean val, Runnable r) {
		btn(c, x, y, w, h, Lang.t(label) + ": " + Lang.t(val ? "AN" : "AUS"), r);
	}

	@Override
	public void removed() {
		Config.save();
	}

	@Override
	public void close() {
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
		TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, h, Text.empty());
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

	protected void bigCentered(DrawContext c, String t, int cx, int y, float scale, int color) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, y);
		c.getMatrices().scale(scale, scale);
		c.drawCenteredTextWithShadow(textRenderer, tx(t), 0, 0, color);
		c.getMatrices().popMatrix();
	}

	protected void btn(DrawContext c, int x, int y, int w, int h, String label, Runnable r) {
		boolean hv = hit(x, y, w, h);
		int rad = Math.min(7, h / 2);
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, rad + 1, hv ? Ui.alpha(cfg.accent(), 0xDD) : 0x30FFFFFF);
		Ui.rrad(c, x, y, w, h, rad, hv ? 0xF02A2A3C : 0xE818181F);
		c.fillGradient(x + 2, y + 1, x + w - 2, y + h / 2, 0x16FFFFFF, 0x00FFFFFF);
		c.drawCenteredTextWithShadow(textRenderer, tx(label), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
		add(x, y, w, h, r);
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
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 9, hv ? Ui.alpha(cfg.accent(), 0xDD) : 0x26FFFFFF);
		Ui.rrad(c, x, y, w, h, 8, hv ? 0xF0262636 : 0xE616161E);
		c.fillGradient(x + 3, y + 2, x + w - 3, y + h / 2, hv ? 0x22FFFFFF : 0x12FFFFFF, 0x00FFFFFF);
		if (tileEnabled) c.fill(x + w / 2 - 12, y + h - 3, x + w / 2 + 12, y + h - 2, Ui.alpha(cfg.accent(), hv ? 0xFF : 0x99));
		if (icon != null) {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x + w / 2f - 16f, y + 6f);
			c.getMatrices().scale(2f, 2f);
			c.drawItem(icon, 0, 0);
			c.getMatrices().popMatrix();
		} else {
			c.getMatrices().pushMatrix();
			float sc = iconKind == 1 ? 1.75f : 2.4f;
			c.getMatrices().translate(x + w / 2f - (iconKind == 1 ? 16f : 9f) * sc / 2f, y + 6f);
			c.getMatrices().scale(sc, sc);
			if (iconKind == 1) Ui.gift(c, 0, 0);
			else Ui.lock(c, 0, 0);
			c.getMatrices().popMatrix();
		}
		c.drawCenteredTextWithShadow(textRenderer, tx(l1), x + w / 2, y + h - 24, 0xFFFFFFFF);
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
		Ui.rr(c, x, by, w, 6, 0xFF1B1B28);
		Ui.rr(c, x, by, Math.max(4, (int) (w * t)), 6, cfg.accent());
		int kx = x + (int) ((w - 6) * t);
		Ui.rr(c, kx - 1, by - 2, 8, 10, 0xFFFFFFFF);
		add(x, by - 5, w, 16, () -> dragId = id);
	}

	/** Titelzeile für Untermenüs: Zurück, Titel, Schließen. */
	protected void header(DrawContext c, String title) {
		bigCentered(c, title, px + pw / 2, py + 12, 1.4f, 0xFFFFFFFF);
		btn(c, px + 10, py + 8, 62, 18, "‹ Zurück", this::close);
		btn(c, px + pw - 28, py + 8, 18, 18, "×", () -> client.setScreen(null));
	}

	protected static String pct(float v) {
		return Math.round(v * 100f) + "%";
	}
}
