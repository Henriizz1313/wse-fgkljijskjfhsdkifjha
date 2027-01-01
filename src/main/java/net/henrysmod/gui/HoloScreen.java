package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Holo;
import net.henrysmod.HoloWeb;
import net.henrysmod.Lang;
import net.henrysmod.Together;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** Hologramm bedienen: das Spiel bleibt zu sehen, die Maus klickt und scrollt auf der Seite, oben anfassen = verschieben. */
public class HoloScreen extends Screen {
	protected record Knob(int x, int y, int w, int h, Runnable run) {}

	protected final List<Knob> knobs = new ArrayList<>();
	protected final Config cfg = Config.get();
	private boolean moving, sizing, volume;
	private int held = -1;
	/** Auf der Seite ist ein Textfeld aktiv: dann schreibt die Inventar-Taste, statt zu schließen. */
	private volatile boolean typing;
	protected int volX = -999, volW;
	protected double mx, my;
	private double lx, ly;
	protected float k = 1;

	public HoloScreen() {
		super(Text.literal("Holo-TV"));
		HoloWeb.typing(b -> typing = b);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext c, int x, int y, float delta) {
	}

	protected void knob(DrawContext c, int x, int y, int w, String label, Runnable run) {
		boolean hv = mx / k >= x && mx / k < x + w && my / k >= y && my / k < y + 18;
		Ui.card(c, x, y, w, 18, 7, hv ? 1 : 0);
		c.drawCenteredTextWithShadow(textRenderer, BaseScreen.styled(Lang.t(label), cfg.font), x + w / 2, y + 5, 0xFFFFFFFF);
		knobs.add(new Knob(x, y, w, 18, run));
	}

	/** Stelle auf der Seite unter der Maus. */
	protected float[] pick(double x, double y) {
		return Holo.pick(x, y);
	}

	/** Mausbewegung an die Seite weitergeben. */
	protected void hoverPage(float[] p) {
		if (p != null && p[1] >= 0 && (mx != lx || my != ly)) HoloWeb.mouse("mouseMoved", p[0], p[1], 0, 0, 0);
		lx = mx;
		ly = my;
	}

	/** Lautstärke-Regler in der Leiste. */
	protected void volume(DrawContext c, int x, int by) {
		volX = x;
		volW = 70;
		if (volume) {
			cfg.hoVolume = (float) Math.max(0, Math.min(1, (mx / k - volX) / volW));
			HoloWeb.applyVolume();
		}
		Ui.rrad(c, volX, by + 6, volW, 6, 3, 0xFF2A2A3A);
		int f = Math.round(volW * cfg.hoVolume);
		if (f > 3) Ui.rrad(c, volX, by + 6, f, 6, 3, 0xFF000000 | cfg.hoColor);
		Ui.dot(c, volX + f, by + 9, 11, 0xFFFFFFFF);
	}

	protected void shell(DrawContext c, int x, int y, int w, int h) {
		Ui.shadow(c, x, y, w, h, 10, 0x90000000);
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 10, Ui.alpha(cfg.hoColor, 0x90));
		Ui.rrad(c, x, y, w, h, 9, 0xEE10121C);
	}

	private static final String[] SPOTS = {"Vor mir", "Über mir", "Links", "Rechts", "Ecke"};

	private void carry() {
		close();
		Holo.carry();
	}

	private void mode() {
		Holo.mode((cfg.hoMode + 1) % Holo.MODES.length);
		Config.save();
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		mx = client.mouse.getScaledX(client.getWindow());
		my = client.mouse.getScaledY(client.getWindow());
		if (moving) Holo.drag(mx, my);
		if (sizing) Holo.sizeTo(mx, my);
		float[] p = Holo.pick(mx, my);
		Holo.corner = sizing || !moving && p != null && p[1] < -1.5f;
		Holo.grip = moving || sizing || p != null && p[1] < 0 ? 1 : 0;
		hoverPage(moving || sizing || Holo.tel ? null : p);
		knobs.clear();
		if (Holo.tel) {
			volX = -999;
			tel(c);
			return;
		}
		if (Together.guest()) {
			if (Together.spot() != null) Holo.grip = -1;
			guest(c);
			return;
		}
		int w = 502, h = 89;
		k = Math.min(1, (width - 8f) / w);
		int x = Math.round((width / k - w) / 2), y = Math.round(height / k) - h - 6;
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(k, k);
		shell(c, x, y, w, h);
		int bx = x + 4, by = y + 25;
		// oben alles fürs Video, unten alles fürs Hologramm
		knob(c, bx, by, 18, "‹", HoloWeb::back);
		knob(c, bx + 21, by, 90, "Nur Video", HoloWeb::onlyVideo);
		knob(c, bx + 114, by, 70, "♥ Like", HoloWeb::like);
		knob(c, bx + 187, by, 127, cfg.hoAuto ? "Autoscroller: an" : "Autoscroller: aus", Holo::auto);
		volume(c, bx + 326, by);
		knob(c, bx + 408, by, 86, "Vollbild", () -> client.setScreen(new HoloFullScreen(this)));
		// ganz oben das Wichtigste; erst nach dem Lautstärke-Regler, der sich nach der ersten Taste richtet
		int ty = y + 4;
		knob(c, bx, ty, 100, "« Voriges", () -> HoloWeb.skip(-1));
		knob(c, bx + 103, ty, 70, "− 10 Sek.", () -> HoloWeb.seek(-10));
		knob(c, bx + 176, ty, 142, "Play / Pause", HoloWeb::pause);
		knob(c, bx + 321, ty, 70, "+ 10 Sek.", () -> HoloWeb.seek(10));
		knob(c, bx + 394, ty, 100, "Nächstes »", () -> HoloWeb.skip(1));
		by += 21;
		knob(c, bx, by, 18, "−", () -> Holo.grow(1 / 1.12f));
		knob(c, bx + 21, by, 18, "+", () -> Holo.grow(1.12f));
		knob(c, bx + 42, by, 96, Holo.MODES[Math.floorMod(cfg.hoMode, 4)], this::mode);
		knob(c, bx + 141, by, 109, Together.sharing() ? Lang.t("Zusammen:") + " " + Together.watching() : "Zusammen gucken", () -> client.setScreen(new TogetherScreen(this)));
		knob(c, bx + 253, by, 56, "Browser", () -> client.setScreen(new HoloBrowserScreen(null)));
		knob(c, bx + 312, by, 60, "Optionen", () -> client.setScreen(new HoloSettingsScreen(this)));
		knob(c, bx + 375, by, 48, "Tasten", () -> client.setScreen(new HoloKeysScreen(this)));
		knob(c, bx + 426, by, 68, "Weg", () -> {
			Holo.show(false);
			close();
		});
		by += 21;
		boolean fix = cfg.hoMode == Holo.FIXED;
		knob(c, bx, by, 92, "Hinstellen", this::carry);
		if (fix) knob(c, bx + 95, by, 92, "Zu mir drehen", () -> {
			Holo.turnToMe();
			Config.save();
		});
		int from = fix ? 190 : 95, pw = (494 - from - 12) / 5;
		for (int i = 0; i < SPOTS.length; i++) {
			int n = i;
			knob(c, bx + from + i * (pw + 3), by, pw, SPOTS[i], () -> {
				Holo.preset(n);
				Config.save();
			});
		}
		String hint = HoloWeb.state == HoloWeb.State.FAILED && !HoloWeb.note.isEmpty() ? HoloWeb.note : moving ? "Mausrad = näher oder weiter weg" : "Rechte Maustaste halten = verschieben  ·  Ecke ziehen = Größe  ·  Esc = weiterspielen";
		c.drawCenteredTextWithShadow(textRenderer, BaseScreen.styled(Lang.t(hint), cfg.font), x + w / 2, y - 13, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
	}

	/** Bildschirmübertragung aus dem Anruf: nur ansehen, verschieben und schließen. */
	private void tel(DrawContext c) {
		int w = 519, h = 26;
		k = Math.min(1, (width - 8f) / w);
		int x = Math.round((width / k - w) / 2), y = Math.round(height / k) - h - 6;
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(k, k);
		shell(c, x, y, w, h);
		knob(c, x + 4, y + 4, 18, "−", () -> Holo.grow(1 / 1.12f));
		knob(c, x + 25, y + 4, 18, "+", () -> Holo.grow(1.12f));
		knob(c, x + 46, y + 4, 100, Holo.MODES[Math.floorMod(cfg.hoMode, 4)], this::mode);
		knob(c, x + 149, y + 4, 50, "Groß", () -> client.setScreen(new TelViewScreen(null)));
		knob(c, x + 202, y + 4, 98, "Kleines Fenster", () -> {
			net.henrysmod.TelShare.show(net.henrysmod.TelShare.View.PIP);
			close();
		});
		knob(c, x + 303, y + 4, 117, "Schließen", () -> {
			net.henrysmod.TelShare.close();
			close();
		});
		knob(c, x + 423, y + 4, 92, "Hinstellen", this::carry);
		c.drawCenteredTextWithShadow(textRenderer, BaseScreen.styled(net.henrysmod.TelShare.who + "  ·  " + Lang.t("Bild ziehen = verschieben, Ecke ziehen = Größe"), cfg.font), x + w / 2, y - 13, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
	}

	/** Zuschauer: nur eigene Lautstärke, Vollbild und Aufhören. Steuern kann allein der Besitzer. */
	private void guest(DrawContext c) {
		int w = 380, h = 26;
		k = Math.min(1, (width - 8f) / w);
		int x = Math.round((width / k - w) / 2), y = Math.round(height / k) - h - 6;
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(k, k);
		shell(c, x, y, w, h);
		knob(c, x + 4, y + 4, 130, "Nicht mehr mitgucken", () -> {
			Together.leave();
			close();
		});
		knob(c, x + 138, y + 4, 86, "Vollbild", () -> client.setScreen(new HoloFullScreen(this)));
		c.drawTextWithShadow(textRenderer, BaseScreen.styled(Lang.t("Ton"), cfg.font), x + 236, y + 9, 0xFFFFFFFF);
		volume(c, x + 284, y + 4);
		c.drawCenteredTextWithShadow(textRenderer, BaseScreen.styled(Lang.t("Du guckst bei") + " " + Together.host() + "  ·  " + Lang.t(Together.info()), cfg.font), x + w / 2, y - 13, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double x = click.x() / k, y = click.y() / k;
		if (click.button() == 0) {
			if (x >= volX - 5 && x < volX + volW + 5 && knobs.stream().findFirst().filter(b -> y >= b.y && y < b.y + b.h).isPresent()) {
				volume = true;
				return true;
			}
			for (Knob b : knobs) if (x >= b.x && x < b.x + b.w && y >= b.y && y < b.y + b.h) {
				Ui.click();
				b.run.run();
				return true;
			}
		}
		float[] p = pick(click.x(), click.y());
		if (p == null || click.button() > 2) return true;
		if (p[1] < -1.5f) {
			sizing = true;
			Holo.sizeStart(click.x(), click.y());
			return true;
		}
		// mit der rechten Maustaste überall auf dem Bild, bei der Übertragung auch mit der linken
		if (p[1] < 0 || Holo.mine() && (click.button() == 1 || Holo.tel)) {
			moving = true;
			Holo.grab(click.x(), click.y());
			return true;
		}
		if (Holo.tel) return true;
		held = click.button();
		HoloWeb.mouse("mousePressed", p[0], p[1], held, doubled ? 2 : 1, click.modifiers());
		return true;
	}

	@Override
	public boolean mouseReleased(Click click) {
		if (moving || sizing || volume) Config.save();
		moving = sizing = volume = false;
		if (held == click.button()) {
			held = -1;
			float[] p = pick(click.x(), click.y());
			// außerhalb losgelassen: an den Rand, damit nichts gedrückt bleibt
			HoloWeb.mouse("mouseReleased", p == null ? 0 : p[0], p == null ? 0 : Math.max(0, p[1]), click.button(), 1, click.modifiers());
			HoloWeb.typing(b -> typing = b);
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		float[] p = pick(x, y);
		if (moving || p != null && p[1] < 0) {
			Holo.move(v > 0 ? 1.1f : 1 / 1.1f);
			if (moving) Holo.grab(x, y);
		} else if (p != null && !Holo.tel) HoloWeb.wheel(p[0], p[1], h, v);
		return true;
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (in.key() == 256) return super.keyPressed(in);
		if ((Holo.tel || !typing) && client.options.inventoryKey.matchesKey(in)) {
			close();
			return true;
		}
		if (Holo.tel) return super.keyPressed(in);
		HoloWeb.key(true, in.key(), in.scancode(), in.modifiers());
		return true;
	}

	@Override
	public boolean keyReleased(KeyInput in) {
		if (!Holo.tel) HoloWeb.key(false, in.key(), in.scancode(), in.modifiers());
		return true;
	}

	@Override
	public boolean charTyped(CharInput in) {
		if (!Holo.tel) HoloWeb.type(in.asString());
		return true;
	}

	@Override
	public void removed() {
		Holo.grip = -1;
		Holo.corner = false;
		Config.save();
	}
}
