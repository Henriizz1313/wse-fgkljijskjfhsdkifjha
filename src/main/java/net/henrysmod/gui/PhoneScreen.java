package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.PhoneSound;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/** Handy-Modus: Startbildschirm. Jedes Modul ist eine App, Ordner zeigen neun kleine Symbole und haben Seiten. */
public class PhoneScreen extends BaseScreen {
	private static final int COLS = 4, ROWS = 5, CW = 52, CH = 53, IC = 34, FC = 58;
	private static final int[] COLORS = {0xFF5E57, 0xFF9F0A, 0xFFCC00, 0x34C759, 0x00C7BE, 0x32ADE6, 0x3478F6, 0x7D7AFF, 0xBF5AF2, 0xFF2D78, 0xA2845E, 0x5AC8FA};

	/** Was nur auf dem Handy eine App ist. */
	private static final MenuScreen.Mod CAMERA = app("@camera", "Kamera", Items.SPYGLASS, () -> new PhoneCameraScreen(null)), PHOTOS = app("@photos", "Fotos", Items.PAINTING, () -> new PhotosScreen(null)),
		WALL = app("@wall", "Hintergrund", Items.GLOW_ITEM_FRAME, () -> new WallpaperScreen(null)),
		SETTINGS = app("@settings", "Einstellungen", Items.COMPARATOR, () -> new SettingsScreen(null));

	private static MenuScreen.Mod app(String id, String name, Item icon, Supplier<Screen> open) {
		return new MenuScreen.Mod(id, name, "", icon, 0, open);
	}

	private static final List<MenuScreen.Mod> DOCK = new ArrayList<>(List.of(CAMERA));

	static {
		for (MenuScreen.Mod m : MenuScreen.MODS) if (m.id().equals("msg") || m.id().equals("cmds")) DOCK.add(m);
		DOCK.add(SETTINGS);
	}

	/** Bleibt gemerkt, damit man nach einer App an derselben Stelle ist. */
	private static int page, fpage;
	private static Config.Folder open;
	/** App, aus der man gerade zurückkommt, und wo ihr Symbol liegt. */
	private static MenuScreen.Mod back;
	private static float backX, backY;

	private float slide = page, fslide = fpage, folderK = open == null ? 0 : 1, fx0, fy0;
	private long backMs, launchMs, edgeMs, toastMs;
	private Object press;
	private Config.Folder pressFolder;
	private int pressX, pressY;
	private boolean down, drag, swipe, renaming, search;
	private MenuScreen.Mod launch;
	private float launchX, launchY;
	private String toast = "", query = "";
	private final java.util.Map<Object, Float> squeeze = new java.util.HashMap<>();

	private record Spot(int x, int y, int w, int h, Object what, int index) {}

	private final List<Spot> spots = new ArrayList<>();

	public PhoneScreen() {
		super("Henriizz Mod", null);
		pw = 224;
		ph = 404;
		bare = true;
	}

	static int color(MenuScreen.Mod m) {
		if (m == CAMERA) return 0xFF5C5C68;
		if (m == SETTINGS) return 0xFF7A7A86;
		if (m == PHOTOS) return 0xFFFF7AA8;
		if (m == WALL) return 0xFF32ADE6;
		if (m.id().equals("msg") || m.id().equals("tel")) return 0xFF34C759;
		if (m.id().equals("cmds")) return 0xFF2C2C3A;
		return 0xFF000000 | COLORS[Math.floorMod(MenuScreen.MODS.indexOf(m) * 5 + 3, COLORS.length)];
	}

	@Override
	protected void setup() {
		launch = null;
		press = null;
		drag = down = false;
		if (back != null) backMs = Util.getMeasuringTimeMs();
		if (renaming && open != null) {
			field = makeField(px + pw / 2 - 80, py + 78, 160, 18, Lang.t("Ordnername"));
			field.setMaxLength(18);
			field.setText(open.name);
		} else if (search) {
			field = makeField(px + 20, py + ph - 88, pw - 40, 18, Lang.t("App suchen ..."));
			field.setText(query);
			field.setChangedListener(t -> {
				query = t;
				page = 0;
			});
		}
	}

	// ------------------------------------------------------------ Inhalt

	private static MenuScreen.Mod mod(String id) {
		if (id.equals(PHOTOS.id())) return PHOTOS;
		if (id.equals(WALL.id())) return WALL;
		for (MenuScreen.Mod m : MenuScreen.mods()) if (m.id().equals(id)) return m;
		return null;
	}

	private static List<Object> inside(Config.Folder f) {
		List<Object> l = new ArrayList<>();
		for (String id : f.mods) if (mod(id) != null) l.add(mod(id));
		return l;
	}

	/** Freie Apps in deiner Reihenfolge, neue hinten. */
	private List<MenuScreen.Mod> loose() {
		List<MenuScreen.Mod> l = new ArrayList<>(MenuScreen.mods());
		l.add(PHOTOS);
		l.add(WALL);
		l.removeIf(m -> DOCK.contains(m) || cfg.folders.stream().anyMatch(f -> f.mods.contains(m.id())));
		l.sort(java.util.Comparator.comparingInt(m -> {
			int i = cfg.phOrder.indexOf(m.id());
			return i < 0 ? 9999 : i;
		}));
		return l;
	}

	private List<Object> cells() {
		if (!query.isBlank()) {
			String q = MenuScreen.plain(query);
			List<Object> l = new ArrayList<>();
			for (MenuScreen.Mod m : List.of(PHOTOS, WALL)) if (MenuScreen.plain(m.name()).contains(q)) l.add(m);
			for (MenuScreen.Mod m : MenuScreen.mods()) if (MenuScreen.plain(m.name() + "\n" + Lang.t(m.name())).contains(q)) l.add(m);
			for (MenuScreen.Mod m : MenuScreen.mods()) if (!l.contains(m) && MenuScreen.plain(m.info() + "\n" + Lang.t(m.info())).contains(q)) l.add(m);
			return l;
		}
		List<Object> l = new ArrayList<>(cfg.folders);
		l.addAll(loose());
		return l;
	}

	private static int pages(int n, int per) {
		return Math.max(1, (n + per - 1) / per);
	}

	private static boolean enabled(MenuScreen.Mod m) {
		return m.id().startsWith("@") || Config.on(m.id());
	}

	private void say(String t) {
		toast = t;
		toastMs = Util.getMeasuringTimeMs();
	}

	// ------------------------------------------------------------ Zeichnen

	private void label(DrawContext c, String t, float cx, float y, int maxW, float k, int col) {
		net.minecraft.text.Text x = tx(t);
		float z = Math.min(k, maxW / (float) Math.max(1, textRenderer.getWidth(x)));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, y + 4 * (k - z));
		c.getMatrices().scale(z, z);
		c.drawCenteredTextWithShadow(textRenderer, x, 0, 0, col);
		c.getMatrices().popMatrix();
	}

	/** App-Symbol: runde Kachel in der Farbe der App. */
	static void tile(DrawContext c, MenuScreen.Mod m, float cx, float cy, float size, float dark) {
		boolean on = enabled(m);
		int col = on ? color(m) : Ui.lerp(color(m), 0xFF3A3A44, 0.78f);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy);
		c.getMatrices().scale(size / 36f, size / 36f);
		if (size > 20) Ui.shadow(c, -17, -15, 34, 34, 7, 0x70000000);
		Ui.rgrad(c, -18, -18, 36, 36, 10, Ui.lerp(col, 0xFFFFFFFF, 0.30f), Ui.lerp(col, 0xFF000000, 0.22f));
		Ui.rgrad(c, -16, -17, 32, 15, 8, 0x38FFFFFF, 0x06FFFFFF);
		MenuScreen.icon(c, m, 0, 0, 1.45f, 0);
		if (!on) Ui.rrad(c, -18, -18, 36, 36, 10, 0x90181820);
		if (dark > 0.01f) Ui.rrad(c, -18, -18, 36, 36, 10, Math.round(0x78 * dark) << 24);
		c.getMatrices().popMatrix();
	}

	/** Beim Drücken wird das Symbol kleiner und federt zurück. */
	private float squeeze(Object o) {
		boolean p = down && !drag && press == o || launch == o;
		float k = squeeze.getOrDefault(o, 0f);
		k = glide(k, p ? 1 : 0);
		if (k == 0 && !p) squeeze.remove(o);
		else squeeze.put(o, k);
		return k;
	}

	private void app(DrawContext c, MenuScreen.Mod m, int x, int y, int w, int index, boolean live, boolean name) {
		float cx = x + w / 2f, cy = y + IC / 2f + 2, q = squeeze(m);
		boolean lifted = drag && press == m;
		if (!lifted) {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, cy);
			// während man eine App zieht, wackeln die anderen
			if (drag) c.getMatrices().rotate((float) Math.sin(Util.getMeasuringTimeMs() / 60.0 + index * 1.7) * 0.045f);
			float hv = live && !drag ? hover(x + 6, y, w - 12, IC + 4) : 0;
			tile(c, m, 0, 0, IC * (1 - 0.15f * q + 0.05f * hv), q);
			c.getMatrices().popMatrix();
			if (name) label(c, m.name(), cx, y + IC + 6, w - 2, 0.76f, enabled(m) ? 0xFFFFFFFF : 0xFFA0A0AE);
		}
		if (live) spots.add(new Spot(x, y, w, CH, m, index));
	}

	private void folder(DrawContext c, Config.Folder f, int x, int y, int index, boolean live) {
		float cx = x + CW / 2f, cy = y + IC / 2f + 2, q = squeeze(f);
		boolean aim = drag && hit(x, y, CW, CH) && press instanceof MenuScreen.Mod;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, cy);
		float k = 1 - 0.12f * q + (aim ? 0.16f : 0.04f * (live && !drag ? hover(x + 6, y, CW - 12, IC + 4) : 0));
		c.getMatrices().scale(k, k);
		int h = IC / 2;
		Ui.rgrad(c, -h, -h, IC, IC, 10, aim ? 0xA0FFFFFF : 0x66FFFFFF, aim ? 0x80FFFFFF : 0x3CFFFFFF);
		List<Object> in = inside(f);
		for (int i = 0; i < Math.min(9, in.size()); i++) tile(c, (MenuScreen.Mod) in.get(i), (i % 3 - 1) * 10.2f, (i / 3 - 1) * 10.2f, 9.2f, 0);
		c.getMatrices().popMatrix();
		label(c, f.name, cx, y + IC + 6, CW - 2, 0.76f, 0xFFFFFFFF);
		if (live) spots.add(new Spot(x, y, CW, CH, f, index));
	}

	private void dots(DrawContext c, int n, float cur, int y) {
		if (n < 2) return;
		for (int i = 0; i < n; i++) Ui.dot(c, px + pw / 2 + Math.round((i - (n - 1) / 2f) * 9), y, 5, Ui.lerpA(0x60FFFFFF, 0xFFFFFFFF, Math.max(0, 1 - Math.abs(i - cur))));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		long now = Util.getMeasuringTimeMs();
		spots.clear();
		if (open != null && !cfg.folders.contains(open)) open = null;
		track(now);
		boolean top = open == null && launch == null;
		widget(c, now);
		// Seiten mit Apps
		List<Object> cells = cells();
		int per = COLS * ROWS, n = pages(cells.size(), per);
		page = Math.max(0, Math.min(n - 1, page));
		slide = glide(slide, page);
		int gx = px + (pw - COLS * CW) / 2, gy = py + 52;
		c.enableScissor(px + 1, gy - 6, px + pw - 1, gy + ROWS * CH + 2);
		for (int i = 0; i < cells.size(); i++) {
			float off = (i / per - slide) * pw;
			if (Math.abs(off) >= pw) continue;
			int x = gx + i % COLS * CW + Math.round(off), y = gy + i % per / COLS * CH;
			boolean live = top && Math.abs(off) < 2;
			if (cells.get(i) instanceof Config.Folder f) folder(c, f, x, y, i, live);
			else app(c, (MenuScreen.Mod) cells.get(i), x, y, CW, i, live, true);
		}
		c.disableScissor();
		if (cells.isEmpty()) centered(c, "Keine App gefunden", px + pw / 2, gy + 90, 0xFFD0D0DC);
		int sy = py + ph - 86;
		if (search) field.render(c, mx, my, delta);
		else {
			dots(c, n, slide, sy + 2);
			Ui.rrad(c, px + pw / 2 - 30, sy + 8, 60, 14, 7, 0x38FFFFFF);
			label(c, "Suchen", px + pw / 2f, sy + 12, 50, 0.75f, 0xFFE6E6F0);
			if (top) addSelf(px + pw / 2 - 30, sy + 8, 60, 14, () -> {
				search = true;
				clearAndInit();
			});
		}
		// Dock
		int dy = py + ph - 56;
		Ui.rrad(c, px + 8, dy - 6, pw - 16, 50, 17, 0x40FFFFFF);
		for (int i = 0; i < DOCK.size(); i++) app(c, DOCK.get(i), gx + i * CW, dy, CW, 1000 + i, top, false);
		folderK = glide(folderK, open == null ? 0 : 1);
		if (open != null) openFolder(c, delta);
		carry(c, now);
		launching(c, now);
		if (now - toastMs < 1700) {
			float a = Math.min(1, Math.min((now - toastMs) / 140f, (1700 - now + toastMs) / 250f));
			int tw = Math.min(pw - 20, textRenderer.getWidth(tx(toast)) + 18), ty = py + ph - 112;
			Ui.rrad(c, px + (pw - tw) / 2, ty, tw, 17, 8, Ui.alpha(0xFF15151D, Math.round(0xEE * a)));
			centeredFit(c, toast, px + pw / 2, ty + 5, tw - 10, Ui.alpha(0xFFFFFFFF, Math.max(8, Math.round(255 * a))));
		}
	}

	private void widget(DrawContext c, long now) {
		LocalDate d = LocalDate.now();
		Locale l = Locale.forLanguageTag(cfg.lang);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + 16, py + 6);
		c.getMatrices().scale(2.6f, 2.6f);
		c.drawTextWithShadow(textRenderer, Phone.clock(), 0, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		c.drawTextWithShadow(textRenderer, styled(d.getDayOfWeek().getDisplayName(TextStyle.FULL, l) + ", " + d.getDayOfMonth() + ". " + d.getMonth().getDisplayName(TextStyle.SHORT, l), cfg.font), px + 16, py + 30, 0xFFD8D8E6);
		// dein Kopf rechts, nickt ganz leicht
		int hx = px + pw - 48, hy = py + 7 + (int) Math.round(Math.sin(now / 700.0) * 1.4);
		Ui.glowDot(c, hx + 15, hy + 15, 58, Ui.alpha(cfg.accent(), 0x80));
		net.minecraft.client.gui.PlayerSkinDrawer.draw(c, Phone.skin(), hx, hy, 30);
	}

	/** Offener Ordner: wächst aus seinem Symbol, neun Apps pro Seite. */
	private void openFolder(DrawContext c, float delta) {
		float k = folderK;
		Ui.rrad(c, px, py - Phone.TOP, pw, ph + Phone.TOP + Phone.BOTTOM, 13, Math.round(0xA8 * k) << 24);
		addQuiet(px, py, pw, ph, () -> {
		});
		int w = 3 * FC + 16, h = 3 * FC + 26, x = px + (pw - w) / 2, y = py + 104;
		if (renaming) {
			field.render(c, mx, my, delta);
		} else {
			label(c, open.name, px + pw / 2f, py + 80, pw - 40, 1.5f * k, 0xFFFFFFFF);
			addSelf(px + 40, py + 74, pw - 80, 20, () -> {
				renaming = true;
				clearAndInit();
			});
		}
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(fx0 + (px + pw / 2f - fx0) * k, fy0 + (y + h / 2f - fy0) * k);
		float z = 0.18f + 0.82f * k;
		c.getMatrices().scale(z, z);
		c.getMatrices().translate(-(x + w / 2f), -(y + h / 2f));
		Ui.rgrad(c, x, y, w, h, 20, 0xE6505060, 0xE6383846);
		List<Object> in = inside(open);
		int n = pages(in.size(), 9);
		fpage = Math.max(0, Math.min(n - 1, fpage));
		fslide = glide(fslide, fpage);
		boolean still = k > 0.97f && launch == null;
		if (still) {
			c.enableScissor(x + 2, y, x + w - 2, y + h);
		}
		for (int i = 0; i < in.size(); i++) {
			float off = (i / 9 - fslide) * w;
			if (Math.abs(off) >= w || !still && i / 9 != fpage) continue;
			app(c, (MenuScreen.Mod) in.get(i), x + 8 + i % 3 * FC + (still ? Math.round(off) : 0), y + 9 + i % 9 / 3 * FC, FC, i, still && Math.abs(off) < 2, true);
		}
		if (still) c.disableScissor();
		if (in.isEmpty()) centeredFit(c, "Zieh Apps hier rein", x + w / 2, y + h / 2 - 4, w - 20, 0xFFD0D0DC);
		dots(c, n, fslide, y + h - 9);
		c.getMatrices().popMatrix();
		if (!still) return;
		btn(c, px + pw / 2 - 45, y + h + 10, 90, 18, "Ordner auflösen", () -> {
			cfg.folders.remove(open);
			open = null;
			Config.save();
		});
	}

	/** App, die gerade am Finger hängt. */
	private void carry(DrawContext c, long now) {
		if (!drag || !(press instanceof MenuScreen.Mod m)) return;
		tile(c, m, mx, my - 4, IC * 1.18f, 0);
		int dir = mx < px + 12 ? -1 : mx > px + pw - 12 ? 1 : 0;
		if (dir == 0) edgeMs = now;
		else if (now - edgeMs > 480) {
			edgeMs = now;
			if (open != null) fpage += dir;
			else page += dir;
		}
	}

	/** Karte wächst aus dem Symbol übers ganze Display, danach öffnet sich das Menü; zurück läuft es andersherum. */
	private void launching(DrawContext c, long now) {
		float p = -1;
		MenuScreen.Mod m = launch;
		float sx = launchX, sy = launchY;
		if (m != null) p = Math.min(1, (now - launchMs) / 210f);
		else if (back != null) {
			m = back;
			sx = backX;
			sy = backY;
			p = 1 - Math.min(1, (now - backMs) / 330f);
			if (p <= 0) back = null;
		}
		if (m == null || p <= 0) return;
		float e = p * p * (3 - 2 * p), x = sx - IC / 2f, y = sy - IC / 2f, w = IC, h = IC;
		x += (px - x) * e;
		y += (py - Phone.TOP - y) * e;
		w += (pw - w) * e;
		h += (ph + Phone.TOP + Phone.BOTTOM - h) * e;
		int col = color(m), a = launch != null ? 255 : Math.round(255 * Math.min(1, p * 2.2f));
		Ui.rgrad(c, Math.round(x), Math.round(y), Math.round(w), Math.round(h), 10 + 3 * e, Ui.alpha(Ui.lerp(col, 0xFFFFFFFF, 0.12f + 0.18f * (1 - e)), a), Ui.alpha(Ui.lerp(col, 0xFF000000, 0.22f + 0.23f * e), a));
		if (a > 90) MenuScreen.icon(c, m, x + w / 2, y + h / 2, 1.37f + 1.83f * e, 0);
		if (launch != null && p >= 1) {
			Screen s = m.open().get();
			if (s instanceof BaseScreen b) b.setParent(this);
			back = m;
			backX = launchX;
			backY = launchY;
			Phone.splash = col;
			MenuScreen.Mod fm = m;
			Phone.splashIcon = (d, q) -> MenuScreen.icon(d, fm, q[0], q[1], q[2], 0);
			client.setScreen(s);
		}
	}

	private void start(MenuScreen.Mod m, float x, float y) {
		launch = m;
		launchX = x;
		launchY = y;
		launchMs = Util.getMeasuringTimeMs();
		PhoneSound.open();
	}

	// ------------------------------------------------------------ Finger

	private Spot spot() {
		for (int i = spots.size() - 1; i >= 0; i--) {
			Spot s = spots.get(i);
			if (hit(s.x(), s.y(), s.w(), s.h())) return s;
		}
		return null;
	}

	/** Ziehen erkennen: App mitnehmen oder zur nächsten Seite wischen. */
	private void track(long now) {
		if (!down || drag || swipe || launch != null) return;
		int dx = mx - pressX, dy = my - pressY;
		if (Math.abs(dx) + Math.abs(dy) < 7) return;
		if (press instanceof MenuScreen.Mod m && !DOCK.contains(m) && query.isBlank()) {
			drag = true;
			edgeMs = now;
		} else if (Math.abs(dx) > 26) {
			swipe = true;
			if (open != null) fpage -= Integer.signum(dx);
			else page -= Integer.signum(dx);
		}
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (launch != null) return true;
		mx = Math.round((float) click.x() / s);
		my = Math.round((float) click.y() / s);
		Spot sp = spot();
		if (click.button() == 1 && sp != null) {
			if (sp.what() instanceof MenuScreen.Mod m && !m.id().startsWith("@")) {
				cfg.modules.put(m.id(), !Config.on(m.id()));
				Config.save();
				PhoneSound.tap();
				say(Lang.t(m.name()) + ": " + Lang.t(Config.on(m.id()) ? "AN" : "AUS"));
			}
			return true;
		}
		// Rechtsklick auf eine freie Stelle: Hintergrund aussuchen
		if (click.button() == 1 && open == null && hit(px, py, pw, ph)) start(WALL, mx, my);
		if (click.button() != 0) return true;
		if (sp != null) {
			if (renaming) name();
			down = true;
			swipe = drag = false;
			press = sp.what();
			pressFolder = open;
			pressX = mx;
			pressY = my;
			PhoneSound.tap();
			return true;
		}
		if (open != null) {
			boolean title = hit(px + 40, py + 74, pw - 80, 20), panel = hit(px + (pw - 3 * FC - 16) / 2, py + 104, 3 * FC + 16, 3 * FC + 26), btn = hit(px + pw / 2 - 45, py + 104 + 3 * FC + 36, 90, 18);
			if (!title && !panel && !btn) {
				if (renaming) name();
				open = null;
				PhoneSound.back();
				return true;
			}
		} else if (search && !hit(px + 20, py + ph - 88, pw - 40, 18)) {
			endSearch();
			return true;
		}
		boolean r = super.mouseClicked(click, doubled);
		down = true;
		swipe = drag = false;
		press = null;
		pressX = mx;
		pressY = my;
		return r;
	}

	private void endSearch() {
		search = false;
		query = "";
		clearAndInit();
	}

	@Override
	public boolean mouseReleased(Click click) {
		if (click.button() != 0 || !down) return true;
		down = false;
		mx = Math.round((float) click.x() / s);
		my = Math.round((float) click.y() / s);
		Object o = press;
		if (drag) {
			drag = false;
			press = null;
			drop((MenuScreen.Mod) o);
			return true;
		}
		press = null;
		if (swipe || o == null) return true;
		Spot sp = spot();
		if (sp == null || sp.what() != o) return true;
		float cx = sp.x() + sp.w() / 2f, cy = sp.y() + IC / 2f + 2;
		if (o instanceof Config.Folder f) {
			open = f;
			fpage = 0;
			fslide = 0;
			folderK = 0;
			fx0 = cx;
			fy0 = cy;
			PhoneSound.open();
		} else start((MenuScreen.Mod) o, cx, cy);
		return true;
	}

	/** Loslassen: in einen Ordner, auf eine andere App (neuer Ordner), dazwischen (Reihenfolge) oder aus dem Ordner heraus. */
	private void drop(MenuScreen.Mod m) {
		Spot sp = spot();
		PhoneSound.tap();
		if (open != null) {
			int x = px + (pw - 3 * FC - 16) / 2;
			if (!hit(x, py + 104, 3 * FC + 16, 3 * FC + 26)) {
				// neben den Ordner gelegt: kommt heraus
				open.mods.remove(m.id());
				if (open.mods.isEmpty()) cfg.folders.remove(open);
				open = null;
				place(m, null, false);
			} else if (sp != null && sp.what() instanceof MenuScreen.Mod t && t != m) {
				boolean after = mx > sp.x() + sp.w() / 2;
				open.mods.remove(m.id());
				open.mods.add(open.mods.indexOf(t.id()) + (after ? 1 : 0), m.id());
			}
			Config.save();
			return;
		}
		if (sp == null || sp.index() >= 1000) {
			place(m, null, false);
			Config.save();
			return;
		}
		if (sp.what() == m) return;
		if (sp.what() instanceof Config.Folder f) {
			f.mods.add(m.id());
			say(Lang.t(m.name()) + " → " + f.name);
		} else if (sp.what() instanceof MenuScreen.Mod t) {
			int d = mx - (sp.x() + sp.w() / 2);
			if (Math.abs(d) < 13) {
				Config.Folder f = new Config.Folder(Lang.t("Neuer Ordner"), t.id(), m.id());
				cfg.folders.add(f);
				say("Neuer Ordner");
			} else place(m, t, d > 0);
		}
		Config.save();
	}

	private void place(MenuScreen.Mod m, MenuScreen.Mod next, boolean after) {
		List<String> o = new ArrayList<>();
		for (MenuScreen.Mod x : loose()) if (x != m) o.add(x.id());
		int i = next == null ? o.size() : o.indexOf(next.id()) + (after ? 1 : 0);
		o.add(Math.max(0, Math.min(o.size(), i)), m.id());
		cfg.phOrder = o;
	}

	@Override
	protected void filesDropped(List<java.nio.file.Path> paths) {
		say(PhoneWall.drop(paths));
	}

	@Override
	protected void onScroll(double v) {
		if (open != null) fpage -= (int) Math.signum(v);
		else page -= (int) Math.signum(v);
	}

	private void name() {
		String n = field.getText().strip();
		if (open != null && !n.isEmpty()) open.name = n;
		renaming = false;
		Config.save();
		clearAndInit();
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (renaming && (in.key() == 257 || in.key() == 335 || in.key() == 256)) {
			name();
			return true;
		}
		if (in.key() == 256 && search) {
			endSearch();
			return true;
		}
		if (in.key() == 256 && open != null) {
			open = null;
			PhoneSound.back();
			return true;
		}
		return super.keyPressed(in);
	}
}
