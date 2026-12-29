package net.henrysmod.gui;

import net.henrysmod.Lang;
import net.henrysmod.PhoneCam;
import net.henrysmod.PhoneSound;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Handy-Kamera: das Display ist der Sucher, dahinter läuft das Spiel. Selfies, viele Blickwinkel, Zoom, Selbstauslöser und Serienbild. */
public class PhoneCameraScreen extends BaseScreen {
	private static final int[] TIMES = {0, 3, 10};
	private static int timer;
	private static boolean grid;
	private static Path last;
	private long countMs, flashMs = -9999;
	private int beep, burst;
	private long burstMs;
	private boolean turn, shoot;
	private int tx0, ty0;
	private float strip;

	public PhoneCameraScreen(Screen parent) {
		super("Kamera", parent);
		pw = 560;
		ph = 300;
		bare = true;
	}

	@Override
	protected void init() {
		pw = 560;
		ph = 300;
		hole = client.world != null;
		super.init();
		fill();
		if (hole) PhoneCam.start();
		if (last == null) {
			var l = PhotosScreen.files();
			if (!l.isEmpty()) last = l.get(0);
		}
	}

	@Override
	public void removed() {
		PhoneCam.stop();
		super.removed();
	}

	private void snap() {
		if (!hole || countMs != 0) return;
		if (TIMES[timer] == 0) shoot = true;
		else {
			countMs = Util.getMeasuringTimeMs();
			beep = 0;
		}
	}

	/** Das Bild vom Spiel ist schon fertig, Handy und Menü kommen erst danach darüber: das Foto zeigt also nur die Welt. */
	private void take() {
		flashMs = Util.getMeasuringTimeMs();
		PhoneSound.shutter();
		Path dir = PhotosScreen.dir();
		String n = (PhoneCam.shot == 0 ? "selfie_" : "handy_") + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss_SSS")) + ".png";
		ScreenshotRecorder.takeScreenshot(client.getFramebuffer(), img -> Util.getIoWorkerExecutor().execute(() -> {
			try (img) {
				Files.createDirectories(dir);
				Path f = dir.resolve(n);
				img.writeTo(f);
				client.execute(() -> last = f);
			} catch (Exception e) {
				org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Foto", e);
			}
		}));
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		long now = Util.getMeasuringTimeMs();
		if (countMs != 0) {
			int gone = (int) ((now - countMs) / 1000);
			if (gone >= TIMES[timer]) {
				countMs = 0;
				shoot = true;
			} else if (gone >= beep) {
				beep = gone + 1;
				PhoneSound.tap();
			}
		}
		if (burst > 0 && now - burstMs > 230) {
			burst--;
			burstMs = now;
			shoot = true;
		}
		if (shoot && hole) {
			shoot = false;
			take();
		}
		super.render(c, mouseX, mouseY, delta);
	}

	private void round(DrawContext c, int x, int y, String t, boolean on, Runnable r) {
		float h = hover(x - 11, y - 11, 22, 22);
		Ui.dot(c, x, y, 22, on ? 0xE0FFCC00 : Ui.lerpA(0x80101016, 0xB0404050, h));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y - 3.5f);
		float z = Math.min(1, 18f / Math.max(1, textRenderer.getWidth(t)));
		c.getMatrices().scale(z, z);
		c.drawText(textRenderer, t, -textRenderer.getWidth(t) / 2, 0, on ? 0xFF201800 : 0xFFFFFFFF, !on);
		c.getMatrices().popMatrix();
		addSelf(x - 11, y - 11, 22, 22, r);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		long now = Util.getMeasuringTimeMs();
		if (!hole) {
			header(c, "Kamera");
			centered(c, "Die Kamera geht nur im Spiel.", px + pw / 2, py + ph / 2 - 4, 0xFFFFFFFF);
			return;
		}
		int x = px, y = py - Phone.TOP, h = ph + Phone.TOP + Phone.BOTTOM, rx = x + pw - 54;
		if (turn) {
			PhoneCam.addYaw += (mx - tx0) * 0.55f;
			PhoneCam.addPitch = Math.max(-170, Math.min(170, PhoneCam.addPitch + (my - ty0) * 0.45f));
			tx0 = mx;
			ty0 = my;
		}
		if (grid) for (int i = 1; i < 3; i++) {
			c.fill(x + pw * i / 3, y, x + pw * i / 3 + 1, y + h, 0x50FFFFFF);
			c.fill(x, y + h * i / 3, x + pw, y + h * i / 3 + 1, 0x50FFFFFF);
		}
		// Bedienleisten: rechts Auslöser, unten die Blickwinkel
		c.fillGradient(x, y, x + pw, y + 40, 0x80000000, 0x00000000);
		c.fill(rx, y, x + pw, y + h, 0x90000000);
		c.fillGradient(x, y + h - 58, rx, y + h, 0x00000000, 0xA0000000);
		round(c, x + 20, y + 31, "‹", false, this::close);
		round(c, x + 48, y + 31, TIMES[timer] + "s", timer > 0, () -> timer = (timer + 1) % TIMES.length);
		round(c, x + 76, y + 31, "#", grid, () -> grid = !grid);
		if (PhoneCam.addYaw != 0 || PhoneCam.addPitch != 0 || PhoneCam.mulDist != 1 || PhoneCam.zoom != 1) round(c, x + 104, y + 31, "×", false, () -> PhoneCam.set(PhoneCam.shot));
		int cx = rx + 27, cy = y + h / 2;
		// Auslöser: links Klick = Foto, rechts Klick = Serie
		float p = Math.max(0, 1 - (now - flashMs) / 200f), hv = hover(cx - 19, cy - 19, 38, 38);
		Ui.dot(c, cx, cy, 40, 0xFFFFFFFF);
		Ui.dot(c, cx, cy, 35, 0xFF101016);
		Ui.dot(c, cx, cy, Math.round(31 - 6 * p + hv), countMs != 0 ? 0xFFFF5E57 : 0xFFFFFFFF);
		addSelf(cx - 20, cy - 20, 40, 40, this::snap);
		addR(cx - 20, cy - 20, 40, 40, () -> burst = 5);
		// Kamera drehen: Selfie oder das, was du siehst
		round(c, cx, cy + 62, "F5", false, () -> PhoneCam.set(PhoneCam.shot == 0 ? 1 : 0));
		// letztes Foto
		Identifier t = last == null ? null : PhotosScreen.thumb(last);
		Ui.rrad(c, cx - 19, cy - 80, 38, 28, 5, 0xFFFFFFFF);
		Ui.rrad(c, cx - 18, cy - 79, 36, 26, 4, 0xFF202028);
		if (t != null) PhotosScreen.cover(c, t, last, cx - 17, cy - 78, 34, 24);
		addSelf(cx - 19, cy - 80, 38, 28, () -> client.setScreen(new PhotosScreen(this)));
		// Zoom
		float[] zs = {0.6f, 1, 2, 4};
		String[] zn = {"0.6", "1x", "2", "4"};
		int zx = (x + rx) / 2 - 39;
		Ui.rrad(c, zx - 13, y + h - 66, 104, 24, 12, 0x60000000);
		for (int i = 0; i < 4; i++) {
			float z = zs[i];
			round(c, zx + i * 26, y + h - 54, zn[i], Math.abs(PhoneCam.zoom - z) < 0.05f, () -> PhoneCam.zoom = z);
		}
		// Blickwinkel als Streifen, der aktive steht in der Mitte
		strip = glide(strip, PhoneCam.shot);
		int mid = (x + rx) / 2, step = 66;
		c.enableScissor(x + 4, y + h - 34, rx - 2, y + h - 8);
		for (int i = 0; i < PhoneCam.SHOTS.length; i++) {
			int k = i, sx = mid + Math.round((i - strip) * step);
			if (sx < x - 30 || sx > rx + 30) continue;
			boolean on = i == PhoneCam.shot;
			if (on) Ui.rrad(c, sx - 31, y + h - 31, 62, 17, 8, 0xE0FFCC00);
			if (on) {
				net.minecraft.text.Text n = tx(PhoneCam.SHOTS[i].name());
				float z = Math.min(1, 56f / Math.max(1, textRenderer.getWidth(n)));
				c.getMatrices().pushMatrix();
				c.getMatrices().translate(sx - textRenderer.getWidth(n) * z / 2, y + h - 26 + 4 * (1 - z));
				c.getMatrices().scale(z, z);
				c.drawText(textRenderer, n, 0, 0, 0xFF201800, false);
				c.getMatrices().popMatrix();
			} else centeredFit(c, PhoneCam.SHOTS[i].name(), sx, y + h - 26, 56, 0xFFFFFFFF);
			int ax = Math.max(sx - 32, x + 4), aw = Math.min(sx + 32, rx - 2) - ax;
			if (aw > 0) addQuiet(ax, y + h - 33, aw, 21, () -> {
				PhoneCam.set(k);
				PhoneSound.tap();
			});
		}
		c.disableScissor();
		if (countMs != 0) bigCentered(c, String.valueOf(TIMES[timer] - (int) ((now - countMs) / 1000)), (x + rx) / 2, y + h / 2 - 28, 6, 0xFFFFFFFF);
		else if (!PhoneCam.ego()) {
			String s = Lang.t("Ziehen = um dich drehen  ·  Mausrad = Abstand");
			c.getMatrices().pushMatrix();
			c.getMatrices().translate((x + rx) / 2f, y + 24);
			c.getMatrices().scale(0.8f, 0.8f);
			c.drawCenteredTextWithShadow(textRenderer, tx(s), 0, 0, 0xD0FFFFFF);
			c.getMatrices().popMatrix();
		}
		float f = 1 - (now - flashMs) / 260f;
		if (f > 0) c.fill(x, y, x + pw, y + h, Math.round(230 * f) << 24 | 0xFFFFFF);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (hole && click.button() == 0 && hit(px, py + 28, pw - 54, ph - 90)) {
			turn = true;
			tx0 = mx;
			ty0 = my;
			return true;
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseReleased(Click click) {
		turn = false;
		return super.mouseReleased(click);
	}

	@Override
	protected void onScroll(double v) {
		if (my > py + ph - 28 || PhoneCam.ego()) {
			if (my > py + ph - 28) PhoneCam.set(PhoneCam.shot - (int) Math.signum(v));
			else PhoneCam.zoom = Math.max(0.6f, Math.min(8, PhoneCam.zoom * (v > 0 ? 1.15f : 0.87f)));
		} else PhoneCam.mulDist = Math.max(0.35f, Math.min(5, PhoneCam.mulDist * (v > 0 ? 0.88f : 1.14f)));
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (in.key() == 32 || in.key() == 257) {
			snap();
			return true;
		}
		if (in.key() == 262 || in.key() == 263) {
			PhoneCam.set(PhoneCam.shot + (in.key() == 262 ? 1 : -1));
			return true;
		}
		return super.keyPressed(in);
	}
}
