package net.henrysmod;

import net.henrysmod.gui.BaseScreen;
import net.henrysmod.gui.ShareScreen;
import net.henrysmod.gui.SmoothTexture;
import net.henrysmod.gui.TelLeaveScreen;
import net.henrysmod.gui.TelScreen;
import net.henrysmod.gui.TelViewScreen;
import net.henrysmod.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Bildschirm teilen im Anruf: eigenes Bild rausschicken, fremdes zeigen (Handy, kleines Fenster oder Hologramm). */
public final class TelShare {
	/** Wo die Übertragung außerhalb vom Handy zu sehen ist. */
	public enum View {NONE, PIP, HOLO}

	private static final Identifier TEX = Identifier.of("henrysmod", "tel_bild");

	private TelShare() {
	}

	// ------------------------------------------------------------ Eigenes Bild

	private static volatile Shot.Source source;
	private static Thread worker;

	public static boolean sharing() {
		return source != null;
	}

	public static String title() {
		Shot.Source s = source;
		return s == null ? "" : s.title();
	}

	/** Teilen anfangen oder auf ein anderes Fenster wechseln. */
	public static void start(Shot.Source s) {
		if (Tel.state != Tel.State.TALK) return;
		// zu zweit dürfen beide gleichzeitig, in der Gruppe ist immer nur ein Bildschirm zu sehen
		if (live() && Tel.multi()) {
			Tel.say("Es teilt schon jemand seinen Bildschirm");
			return;
		}
		boolean run = source != null;
		source = s;
		if (run) return;
		Thread old = worker;
		worker = new Thread(() -> {
			try {
				if (old != null) old.join(5000);
				send();
			} catch (Exception e) {
				if (source != null) fail("Teilen geht gerade nicht");
			} finally {
				TelWeb.unshare();
			}
		}, "HenriizzMod-Bildschirm");
		worker.setDaemon(true);
		worker.start();
	}

	public static void stop() {
		if (source == null) return;
		source = null;
		TelWeb.unshare();
	}

	private static void fail(String why) {
		MinecraftClient.getInstance().execute(() -> {
			stop();
			Tel.say(why);
		});
	}

	/** Auflösung ändern, auch mitten im Teilen. */
	public static void quality(int q) {
		Config.get().telQuality = q;
		Config.save();
		if (source != null) TelWeb.share(q);
	}

	/** Ton vom eigenen Bildschirm mitschicken oder nicht. */
	public static void sound() {
		Config.get().telShareSound = !Config.get().telShareSound;
		Config.save();
	}

	private static void send() throws Exception {
		if (!TelWeb.share(Config.get().telQuality).get(15, TimeUnit.SECONDS).equals("1")) {
			fail("Teilen geht gerade nicht");
			return;
		}
		Thread snd = new Thread(TelShare::hear, "HenriizzMod-Bildschirmton");
		snd.setDaemon(true);
		snd.start();
		byte[] buf = null;
		int bw = 0, bh = 0;
		Shot.Source of = null;
		WinCom.Picture grab = null;
		long sentAt = 0, due = 0;
		try {
			for (Shot.Source s; (s = source) != null; ) {
				if (!Shot.alive(s)) {
					fail("Das geteilte Fenster ist zu");
					return;
				}
				if (s != of) {
					if (grab != null) grab.close();
					grab = grab(s);
					buf = null;
					of = s;
				}
				TelLink link = TelWeb.link();
				if (link == null) {
					Thread.sleep(50);
					continue;
				}
				// Der Browser meldet, wann er das nächste Bild haben will, so staut sich nie etwas an
				if (!link.ready(400) && System.nanoTime() - sentAt < 1_000_000_000L) continue;
				long rest = due - System.nanoTime();
				if (rest > 1_000_000) Thread.sleep(rest / 1_000_000);
				int q = Config.get().telQuality, maxW = q * 16 / 9;
				boolean fresh = false;
				for (long end = System.nanoTime() + 90_000_000L; !fresh; ) {
					if (grab != null) {
						WinCom.Raw r = grab.next();
						if (r != null) {
							int[] z = TelFrame.fit(r.w(), r.h(), maxW, q);
							buf = room(buf, z);
							bw = z[0];
							bh = z[1];
							TelFrame.i420(com.sun.jna.Pointer.nativeValue(r.bgra()), r.pitch(), r.w(), r.h(), buf, 8, bw, bh);
							fresh = true;
						}
					} else {
						Shot.Img i = Shot.take(s, maxW, q);
						if (i != null) {
							int[] z = {i.w() / 2 * 2, i.h() / 2 * 2};
							buf = room(buf, z);
							bw = z[0];
							bh = z[1];
							TelFrame.i420(i.rgb(), i.w(), i.h(), buf, 8, bw, bh);
						}
						fresh = true;
					}
					// nichts bewegt sich: ab und zu das letzte Bild nochmal, damit es beim anderen stehen bleibt
					if (!fresh) {
						if (System.nanoTime() > end) break;
						Thread.sleep(2);
					}
				}
				sentAt = System.nanoTime();
				due = Math.max(due, sentAt - 20_000_000L) + 1_000_000_000L / link.fps;
				if (buf == null) {
					// noch gar kein Bild (minimiert): gleich nochmal
					Thread.sleep(60);
					sentAt = 0;
					continue;
				}
				TelLink.head(buf, 1, bw, bh);
				if (source == s) link.send(buf, 8 + bw * bh * 3 / 2);
			}
		} finally {
			if (grab != null) grab.close();
		}
	}

	private static byte[] room(byte[] b, int[] z) {
		int n = 8 + z[0] * z[1] * 3 / 2;
		return b != null && b.length == n ? b : new byte[n];
	}

	/** Schnelle Aufnahme über die Grafikkarte; null, wenn Windows das nicht kann (dann geht es langsamer). */
	private static WinCom.Picture grab(Shot.Source s) {
		try {
			return Shot.fast(s) ? new WinCom.Picture(s.hwnd(), s.hwnd() == 0 ? Shot.monitor(s) : 0) : null;
		} catch (Throwable e) {
			org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Bildschirm: schnelle Aufnahme geht nicht: {}", e.toString());
			return null;
		}
	}

	/** Ton vom geteilten Fenster; beim ganzen Monitor alles außer den Stimmen aus dem Anruf. */
	private static void hear() {
		Shot.Source of = null;
		WinCom.Sound s = null;
		boolean on = false;
		try {
			for (Shot.Source q; (q = source) != null; Thread.sleep(15)) {
				boolean want = Config.get().telShareSound && Shot.fast(q);
				if (s != null && (!want || q != of)) {
					s.close();
					s = null;
				}
				if (want && q != of) {
					long call = TelWeb.pid();
					try {
						if (q.hwnd() != 0) s = new WinCom.Sound(q.pid(), false);
						else if (call > 0) s = new WinCom.Sound((int) call, true);
					} catch (RuntimeException | LinkageError e) {
						org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Bildschirm: Ton geht nicht: {}", e.toString());
						MinecraftClient.getInstance().execute(() -> Tel.say("Der Ton vom Bildschirm geht hier nicht"));
					}
				}
				of = want ? q : null;
				if (on != (s != null)) TelWeb.sound(on = s != null);
				if (s == null) continue;
				byte[] b = s.read();
				TelLink link = TelWeb.link();
				if (b.length == 0 || link == null) continue;
				byte[] d = new byte[8 + b.length];
				d[0] = 2;
				System.arraycopy(b, 0, d, 8, b.length);
				link.send(d, d.length);
			}
		} catch (InterruptedException ignored) {
			// fertig
		} finally {
			if (s != null) s.close();
		}
	}

	// ------------------------------------------------------------ Fremdes Bild

	private record Pic(ByteBuffer px, int w, int h) {}

	private static final AtomicReference<Pic> READY = new AtomicReference<>();
	private static SmoothTexture tex;
	private static boolean live, has;
	private static int need;
	/** Bestellt und noch nicht da. */
	private static volatile long askMs;
	private static volatile int epoch;
	public static View view = View.NONE;
	/** Übertragung wurde bewusst geschlossen: nicht nochmal fragen. */
	public static boolean closed;
	public static String who = "", from = "";
	/** Was gerade ankommt, zum Beispiel „1080p · 60“. */
	public static String sharp = "";

	public static boolean live() {
		return live;
	}

	/** Bekommt jede Sekunde vom Anruf gesagt, ob gerade jemand teilt. */
	static void live(boolean on, String name, String number) {
		if (on) {
			who = name;
			from = number;
		}
		if (on == live) return;
		live = on;
		closed = false;
		if (on) return;
		has = false;
		epoch++;
		askMs = 0;
		show(View.NONE);
	}

	public static void show(View v) {
		view = v;
		Holo.tel(v == View.HOLO);
	}

	public static void close() {
		show(View.NONE);
		closed = true;
	}

	/** Beim Rausgehen aus dem Handy fragen, ob die Übertragung sichtbar bleiben soll. */
	public static boolean ask() {
		if (!live || view != View.NONE || closed) return false;
		MinecraftClient.getInstance().setScreen(new TelLeaveScreen());
		return true;
	}

	/** Der Browser hat ein Bild geschickt (eigener Thread). */
	static void got(byte[] d, int fmt, int w, int h) {
		int e = epoch;
		ByteBuffer px = TelFrame.rgba(d, 8, fmt, w, h);
		Pic old = READY.getAndSet(e == epoch && live ? new Pic(px, w, h) : null);
		if (e != epoch || !live) MemoryUtil.memFree(px);
		if (old != null) MemoryUtil.memFree(old.px);
		askMs = 0;
	}

	/** Aktuelles Bild oder null, so breit wie es zu sehen ist (in echten Bildpunkten). Nur aufrufen, wenn es zu sehen ist, denn das holt auch das nächste. */
	public static Identifier texture(int wide) {
		if (!live) return null;
		long now = Util.getMeasuringTimeMs();
		need = Math.max(320, Math.min(3840, (wide + 159) / 160 * 160));
		TelLink link = TelWeb.link();
		if (link != null && (askMs == 0 || now - askMs > 1500)) {
			askMs = now;
			link.want(need);
		}
		Pic p = READY.getAndSet(null);
		if (p != null) {
			if (tex == null || tex.getImage() == null || tex.getImage().getWidth() != p.w || tex.getImage().getHeight() != p.h) {
				tex = new SmoothTexture("henrysmod tel", new NativeImage(p.w, p.h, false));
				MinecraftClient.getInstance().getTextureManager().registerTexture(TEX, tex);
			}
			MemoryUtil.memCopy(MemoryUtil.memAddress(p.px), tex.getImage().imageId(), (long) p.w * p.h * 4);
			tex.upload();
			MemoryUtil.memFree(p.px);
			has = true;
		}
		return has ? TEX : null;
	}

	public static float ratio() {
		return has && tex != null && tex.getImage() != null ? tex.getImage().getWidth() / (float) tex.getImage().getHeight() : 16 / 9f;
	}

	/** Bild eingepasst in einen Kasten, der Rest ist schwarz. */
	public static void draw(DrawContext c, int x, int y, int w, int h) {
		c.fill(x, y, x + w, y + h, 0xFF08080C);
		Identifier id = texture((int) (w * c.getMatrices().m00() * MinecraftClient.getInstance().getWindow().getScaleFactor()));
		if (id == null) {
			var tr = MinecraftClient.getInstance().textRenderer;
			c.drawCenteredTextWithShadow(tr, BaseScreen.styled(Lang.t("Bild kommt"), Config.get().font), x + w / 2, y + h / 2 - 4, 0xFFB8B8CC);
			return;
		}
		float r = ratio();
		int iw = Math.min(w, Math.round(h * r)), ih = Math.min(h, Math.round(iw / r));
		c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, x + (w - iw) / 2, y + (h - ih) / 2, 0f, 0f, iw, ih, iw, ih);
	}

	// ------------------------------------------------------------ Kleines Fenster

	private static int x, y, w, h;
	private static int drag;
	private static double gx, gy;
	private static final String[] KNOBS = {"Groß", "Hologramm", "×"};

	private static boolean pip() {
		var s = MinecraftClient.getInstance().currentScreen;
		return live && view == View.PIP && !(s instanceof TelScreen) && !(s instanceof TelViewScreen) && !(s instanceof TelLeaveScreen) && !(s instanceof ShareScreen);
	}

	public static void render(DrawContext c) {
		if (!pip()) {
			drag = 0;
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
		double mx = mc.mouse.getScaledX(mc.getWindow()), my = mc.mouse.getScaledY(mc.getWindow());
		float r = ratio();
		if (mc.currentScreen == null) drag = 0;
		if (drag == 2) cfg.telPipW = (float) Math.max(0.12, Math.min(0.8, Math.max(mx - x, (my - y) * r) / sw));
		w = Math.round(Math.max(70, Math.min(sw - 4, sw * cfg.telPipW)));
		h = Math.round(w / r);
		if (h > sh - 4) {
			h = sh - 4;
			w = Math.round(h * r);
		}
		if (drag == 1) {
			cfg.telPipX = (float) Math.max(0, Math.min(1, (mx - gx) / Math.max(1, sw - w)));
			cfg.telPipY = (float) Math.max(0, Math.min(1, (my - gy) / Math.max(1, sh - h)));
		}
		if (drag == 2) {
			// die linke obere Ecke bleibt beim Ziehen stehen
			cfg.telPipX = Math.max(0, Math.min(1, x / (float) Math.max(1, sw - w)));
			cfg.telPipY = Math.max(0, Math.min(1, y / (float) Math.max(1, sh - h)));
		}
		x = Math.round((sw - w) * cfg.telPipX);
		y = Math.round((sh - h) * cfg.telPipY);
		c.createNewRootLayer();
		Ui.shadow(c, x, y, w, h, 8, 0x90000000);
		Ui.outline(c, x - 1, y - 1, w + 2, h + 2, 0xC034C759);
		draw(c, x, y, w, h);
		if (mc.currentScreen == null || drag == 0 && !(mx >= x && mx < x + w && my >= y && my < y + h)) return;
		var tr = mc.textRenderer;
		c.fill(x, y, x + w, y + 13, 0xB0000000);
		for (int i = 0; i < 3; i++) {
			int[] k = knob(i);
			boolean hv = mx >= k[0] && mx < k[0] + k[1] && my >= y && my < y + 13;
			if (hv) c.fill(k[0], y, k[0] + k[1], y + 13, i == 2 ? 0xFFFF3B30 : 0x60FFFFFF);
			c.drawCenteredTextWithShadow(tr, tr.trimToWidth(Lang.t(KNOBS[i]), k[1] - 2), k[0] + k[1] / 2, y + 3, 0xFFFFFFFF);
		}
		for (int i = 0; i < 3; i++) c.fill(x + w - 2 - i * 3, y + h - 8 + i * 3, x + w - 1 - i * 3 + i, y + h - 1, 0xC0FFFFFF);
	}

	/** Lage der Knöpfe oben: {x, Breite}. */
	private static int[] knob(int i) {
		int a = (w - 15) * 2 / 5;
		return i == 0 ? new int[]{x, a} : i == 1 ? new int[]{x + a, w - 15 - a} : new int[]{x + w - 15, 15};
	}

	public static boolean click(double mx, double my) {
		if (!pip() || mx < x || mx >= x + w || my < y || my >= y + h) return false;
		if (my < y + 13) for (int i = 0; i < 3; i++) {
			int[] k = knob(i);
			if (mx < k[0] || mx >= k[0] + k[1]) continue;
			Ui.click();
			if (i == 0) MinecraftClient.getInstance().setScreen(new TelViewScreen(null));
			else if (i == 1) show(View.HOLO);
			else close();
			return true;
		}
		drag = mx > x + w - 10 && my > y + h - 10 ? 2 : 1;
		gx = mx - x;
		gy = my - y;
		return true;
	}

	/** Maus losgelassen; true, wenn gerade gezogen wurde. */
	public static boolean release() {
		if (drag == 0) return false;
		drag = 0;
		Config.save();
		return true;
	}

	static void end() {
		stop();
		live(false, "", "");
	}
}
