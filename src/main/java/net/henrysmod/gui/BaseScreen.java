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
		Ui.rr(c, px - 1, py - 1, pw + 2, ph + 2, Ui.alpha(th.accent(), 0x88));
		Ui.rr(c, px, py, pw, ph, th.bg());
		Ui.decorate(c, px, py, pw, ph, th, false);
		draw(c, delta);
		for (int i = rects.size() - 1; i >= 0; i--) {
			int[] r = rects.get(i);
			if (mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3]) {
				Ui.glow(c, r[0], r[1], r[2], r[3], th.accent());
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

	protected void text(DrawContext c, String t, int x, int y, int color) {
		c.drawTextWithShadow(textRenderer, Lang.t(t), x, y, color);
	}

	protected void centered(DrawContext c, String t, int cx, int y, int color) {
		c.drawCenteredTextWithShadow(textRenderer, Lang.t(t), cx, y, color);
	}

	protected void bigCentered(DrawContext c, String t, int cx, int y, float scale, int color) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, y);
		c.getMatrices().scale(scale, scale);
		c.drawCenteredTextWithShadow(textRenderer, Lang.t(t), 0, 0, color);
		c.getMatrices().popMatrix();
	}

	protected void btn(DrawContext c, int x, int y, int w, int h, String label, Runnable r) {
		boolean hv = hit(x, y, w, h);
		if (hv) Ui.rr(c, x - 1, y - 1, w + 2, h + 2, Ui.alpha(cfg.accent(), 0xAA));
		Ui.rr(c, x, y, w, h, hv ? 0xEE262636 : 0xCC15151F);
		c.drawCenteredTextWithShadow(textRenderer, Lang.t(label), x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
		add(x, y, w, h, r);
	}

	/** Große Kachel mit Item-Icon und zwei Textzeilen. */
	protected void tile(DrawContext c, int x, int y, int w, int h, ItemStack icon, String l1, String l2, Runnable r) {
		boolean hv = hit(x, y, w, h);
		if (hv) Ui.rr(c, x - 1, y - 1, w + 2, h + 2, Ui.alpha(cfg.accent(), 0xAA));
		Ui.rr(c, x, y, w, h, hv ? 0xEE222232 : 0xCC13131D);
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
		c.drawCenteredTextWithShadow(textRenderer, Lang.t(l1), x + w / 2, y + h - 24, 0xFFFFFFFF);
		if (l2 != null) c.drawCenteredTextWithShadow(textRenderer, Lang.t(l2), x + w / 2, y + h - 13, 0xFFFFFFFF);
		if (!tileEnabled) {
			Ui.rr(c, x, y, w, h, 0xC0202024);
			c.drawCenteredTextWithShadow(textRenderer, "AUS", x + w / 2, y + h / 2 - 4, 0xFF999999);
		}
		add(x, y, w, h, r);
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
