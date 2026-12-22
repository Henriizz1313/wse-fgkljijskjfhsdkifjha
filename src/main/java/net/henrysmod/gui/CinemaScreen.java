package net.henrysmod.gui;

import net.henrysmod.Cinema;
import net.henrysmod.HenrysMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Kino-Kamera: Vorschau der Fahrt an deiner Figur, acht Fahrten, Tempo, Abstand und Taste. */
public class CinemaScreen extends StudioScreen {
	private static final int SW = 390, SH = 176, COLS = 4;
	private boolean listen;

	public CinemaScreen(Screen parent) {
		super("Kino-Kamera", parent);
		pw = 620;
		ph = 346;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Kino-Kamera");
		int x = px + 14, y = py + 44;
		double t = time() * cfg.kiSpeed;
		stage(c, x, y, SW, SH, "Grünes Tal", 0x20000000);
		c.disableScissor();

		int tw = (SW - (COLS - 1) * 6) / COLS, th = 50, ty = y + SH + 8;
		for (int i = 0; i < Cinema.MOVES.length; i++) {
			final int f = i;
			int bx = x + i % COLS * (tw + 6), by = ty + i / COLS * (th + 6);
			tile(c, bx, by, tw, th, Cinema.MOVES[i].name(), cfg.kiStyle == i, () -> cfg.kiStyle = f);
			float cx = bx + tw / 2f, cy = by + 21, u = 12;
			if (i == Cinema.RANDOM) {
				c.getMatrices().pushMatrix();
				c.getMatrices().translate(cx, cy - 1);
				c.getMatrices().scale(2.4f, 2.4f);
				c.drawTextWithShadow(textRenderer, "?", -textRenderer.getWidth("?") / 2, -4, 0xFFFFFFFF);
				c.getMatrices().popMatrix();
				continue;
			}
			// Weg der Kamera von schräg oben, in der Mitte du
			for (int k = 0; k < 30; k++) {
				float[] p = path(i, t - k * 0.35);
				Ui.dot(c, Math.round(cx + p[0] * u * 1.7f), Math.round(cy + p[1] * u), 2, Ui.alpha(cfg.accent(), 200 - k * 6));
			}
			c.fill(Math.round(cx) - 2, Math.round(cy) - 8, Math.round(cx) + 2, Math.round(cy) - 4, 0xFFFFFFFF);
			c.fill(Math.round(cx) - 1, Math.round(cy) - 3, Math.round(cx) + 1, Math.round(cy) + 4, 0xFFFFFFFF);
			float[] p = path(i, t);
			int qx = Math.round(cx + p[0] * u * 1.7f), qy = Math.round(cy + p[1] * u);
			Ui.dot(c, qx, qy, 8, 0xFFFFFFFF);
			Ui.dot(c, qx, qy, 6, cfg.accent());
		}

		int rx = x + SW + 14, rw = pw - 28 - SW - 14;
		panel(c, rx, y, rw, 50, "Taste");
		String key = listen ? "Drück eine Taste …" : HenrysMod.cinemaKey.isUnbound() ? "Keine Taste" : HenrysMod.cinemaKey.getBoundKeyLocalizedText().getString();
		if (listen) primary(c, rx + 12, y + 22, rw - 24, 20, key, () -> listen = false);
		else btn(c, rx + 12, y + 22, rw - 24, 20, key, () -> listen = true);
		slider(c, "kis", rx, y + 60, rw, "Tempo", 0.2f, 3f, cfg.kiSpeed, v -> cfg.kiSpeed = v, BaseScreen::pct);
		slider(c, "kid", rx, y + 87, rw, "Abstand", 2f, 8f, cfg.kiDist, v -> cfg.kiDist = v, v -> String.format(java.util.Locale.GERMANY, "%.1f Blöcke", v));
		slider(c, "kib", rx, y + 114, rw, "Schwarze Balken", 0f, 0.2f, cfg.kiBars, v -> cfg.kiBars = v, BaseScreen::pct);
		slider(c, "kit", rx, y + 141, rw, "Dauer", 0f, 60f, cfg.kiTime, v -> cfg.kiTime = Math.round(v), v -> v < 1 ? "bis zum Tastendruck" : Math.round(v) + " s");
		toggle(c, rx, y + 168, rw, 19, "Hotbar und Chat ausblenden", cfg.kiHud, () -> cfg.kiHud = !cfg.kiHud);
		toggle(c, rx, y + 190, rw, 19, "REC-Anzeige", cfg.kiRec, () -> cfg.kiRec = !cfg.kiRec);
		toggle(c, rx, y + 212, rw, 19, "Stopp, wenn dich jemand trifft", cfg.kiStop, () -> cfg.kiStop = !cfg.kiStop);
		int ly = y + 238;
		for (String s : new String[]{Cinema.MOVES[cfg.kiStyle].info() + ".", "Taste drücken zum Starten, noch einmal zum Beenden. Du kannst dabei weiterlaufen."})
			for (var line : textRenderer.wrapLines(tx(net.henrysmod.Lang.t(s)), rw - 4)) {
				if (ly > py + ph - 12) break;
				c.drawTextWithShadow(textRenderer, line, rx + 2, ly, 0xFF9C9CB0);
				ly += 10;
			}
	}

	private static float[] path(int move, double t) {
		float[] s = Cinema.shot(move, t);
		double r = s[1] * Math.cos(s[2]);
		return new float[]{(float) (Math.sin(s[0]) * r), (float) (Math.cos(s[0]) * r * 0.55 - Math.sin(s[2]) * s[1] * 0.9)};
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (!listen) return super.keyPressed(in);
		listen = false;
		if (in.key() == GLFW.GLFW_KEY_ESCAPE) return true;
		HenrysMod.cinemaKey.setBoundKey(InputUtil.fromKeyCode(in));
		KeyBinding.updateKeysByCode();
		client.options.write();
		return true;
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		int x = px + 14, y = py + 44;
		double t = time();
		float[] p = Cinema.shot(cfg.kiStyle, t * cfg.kiSpeed);
		c.enableScissor(real(x), real(y), real(x + SW), real(y + SH));
		figure(c, real(x), real(y), real(x + SW), real(y + SH), 58 * s * 4.5f / Math.max(1.4f, Math.min(8, cfg.kiDist * p[1])), (float) -Math.toDegrees(p[0]), (float) Math.toDegrees(p[2]), 1.1f, st -> st.shadowPieces.clear());
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		c.createNewRootLayer();
		Cinema.bars(c, x, y, SW, SH, 1, t % 600);
		c.getMatrices().popMatrix();
		c.disableScissor();
	}
}
