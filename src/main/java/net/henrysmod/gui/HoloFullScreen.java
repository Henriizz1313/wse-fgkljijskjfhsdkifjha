package net.henrysmod.gui;

import net.henrysmod.Holo;
import net.henrysmod.HoloWeb;
import net.henrysmod.Lang;
import net.henrysmod.Together;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** Holo-TV im Vollbild: die Seite füllt den ganzen Monitor. Leiste kommt, wenn die Maus oben ist, Esc geht zurück. */
public class HoloFullScreen extends HoloScreen {
	private final Screen parent;
	private boolean ours, begun;
	private long since;

	public HoloFullScreen(Screen parent) {
		this.parent = parent;
	}

	@Override
	protected void init() {
		var win = client.getWindow();
		if (!begun) {
			begun = true;
			since = Util.getMeasuringTimeMs();
			// läuft Minecraft im Fenster, wird es so lange auch zum Vollbild (nicht in stummen Testläufen)
			if (!win.isFullscreen() && !Boolean.getBoolean("henrysmod.stumm")) {
				ours = true;
				win.toggleFullscreen();
			}
		}
		// kommt auch nach jeder neuen Fenstergröße, dann passt sich die Seite an
		HoloWeb.full(true);
	}

	@Override
	protected float[] pick(double x, double y) {
		return x < 0 || y < 0 || x >= width || y >= height ? null : new float[]{(float) (x / width), (float) (y / height)};
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		mx = client.mouse.getScaledX(client.getWindow());
		my = client.mouse.getScaledY(client.getWindow());
		c.fill(0, 0, width, height, 0xFF000000);
		Identifier id = HoloWeb.texture();
		if (id != null) c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, 0, 0, 0f, 0f, width, height, width, height);
		else {
			boolean dead = HoloWeb.state == HoloWeb.State.FAILED || HoloWeb.state == HoloWeb.State.OFF;
			c.drawCenteredTextWithShadow(textRenderer, BaseScreen.styled(Lang.t(dead ? HoloWeb.note.isEmpty() ? "Der Browser ist aus" : HoloWeb.note : "Seite lädt"), cfg.font), width / 2, height / 2 - 4, 0xFFB8B8CC);
		}
		knobs.clear();
		volX = -999;
		boolean bar = Util.getMeasuringTimeMs() - since < 3500 || my < 36;
		hoverPage(bar && my < 36 ? null : pick(mx, my));
		if (bar) {
			int w = 512, h = 26;
			k = Math.min(1, (width - 8f) / w);
			int x = Math.round((width / k - w) / 2), y = 5;
			c.getMatrices().pushMatrix();
			c.getMatrices().scale(k, k);
			shell(c, x, y, w, h);
			int bx = x + 4, by = y + 4;
			boolean own = !Together.guest();
			if (own) knob(c, bx, by, 18, "‹", HoloWeb::back);
			if (own) knob(c, bx + 21, by, 74, "Play / Pause", HoloWeb::pause);
			if (own) knob(c, bx + 98, by, 60, "Nur Video", HoloWeb::onlyVideo);
			if (own) knob(c, bx + 161, by, 50, "♥ Like", HoloWeb::like);
			if (own) knob(c, bx + 214, by, 100, cfg.hoAuto ? "Autoscroller: an" : "Autoscroller: aus", Holo::auto);
			volume(c, bx + 326, by);
			knob(c, bx + 408, by, 96, "Vollbild aus", this::close);
			c.drawCenteredTextWithShadow(textRenderer, BaseScreen.styled(Lang.t("Maus nach oben = Leiste  ·  Esc = Vollbild aus"), cfg.font), x + w / 2, y + h + 5, 0xFFD6D6E2);
			c.getMatrices().popMatrix();
		}
		// ohne Welt gibt es keine Spiel-Anzeige, dort zeigt sonst niemand die Meldungen
		Holo.message(c);
	}

	@Override
	public void close() {
		client.setScreen(parent);
	}

	@Override
	public void removed() {
		super.removed();
		HoloWeb.full(false);
		if (ours && client.getWindow().isFullscreen()) client.getWindow().toggleFullscreen();
		ours = begun = false;
	}
}
