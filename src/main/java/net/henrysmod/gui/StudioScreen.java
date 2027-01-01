package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.Util;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.function.Consumer;

/** Gemeinsames für die Module mit Auswahl-Kacheln und großer Bühne. */
abstract class StudioScreen extends BaseScreen {
	protected StudioScreen(String title, Screen parent) {
		super(title, parent);
	}

	protected static double time() {
		return Util.getMeasuringTimeMs() % 36_000_000L / 1000.0;
	}

	/** Kachel mit Rahmen in der Designfarbe, wenn sie gewählt ist; Name unten. */
	protected void tile(DrawContext c, int x, int y, int w, int h, String name, boolean on, Runnable pick) {
		if (on) Ui.shadow(c, x, y, w, h, 7, Ui.alpha(cfg.accent(), 0xA0));
		Ui.card(c, x, y, w, h, 8, on ? 1f : hover(x, y, w, h));
		centeredFit(c, name, x + w / 2, y + h - 12, w - 6, on ? 0xFFFFFFFF : 0xFFB4B4C6);
		addSelf(x, y, w, h, () -> {
			pick.run();
			net.henrysmod.Config.save();
		});
	}

	/** Bühne mit Hintergrundbild und Rahmen; lässt den Ausschnitt an (danach c.disableScissor()). */
	protected void stage(DrawContext c, int x, int y, int w, int h, String bg, int shade) {
		lens = new int[]{x, y, w, h};
		Ui.shadow(c, x, y, w, h, 8, Ui.alpha(cfg.accent(), 0x50));
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 11, Ui.alpha(cfg.accent(), 0x90));
		c.enableScissor(x, y, x + w, y + h);
		Backgrounds.drawBg(c, bg, x, y, w, h, time());
		if (shade != 0) c.fill(x, y, x + w, y + h, shade);
	}

	/** Schalter „Eigene Farbe“ mit Farbwahl darunter; 0 = Originalfarben. Braucht 66 Höhe. */
	protected void ownColor(DrawContext c, int x, int y, int w, int cur, java.util.function.IntConsumer set) {
		toggle(c, x, y, w, 19, "Eigene Farbe", cur != 0, () -> {
			set.accept(cur != 0 ? 0 : cfg.accent() & 0xFFFFFF | 0x010000);
			net.henrysmod.Config.save();
		});
		if (cur != 0) colorPick(c, x, y + 24, w, cur, v -> set.accept(Math.max(1, v & 0xFFFFFF)));
		else textFit(c, "Originalfarben", x + 6, y + 27, w - 12, 0xFF9C9CB0);
	}

	/** Dein Spieler in echten Bildschirm-Koordinaten; tilt = Blick von oben in Grad, mod passt Rüstung und Haltung an. */
	protected void figure(DrawContext c, int x1, int y1, int x2, int y2, float size, float yaw, float tilt, float focus, Consumer<PlayerEntityRenderState> mod) {
		player(c, x1, y1, x2, y2, size, yaw, tilt, focus, mod);
	}

	static void player(DrawContext c, int x1, int y1, int x2, int y2, float size, float yaw, float tilt, float focus, Consumer<PlayerEntityRenderState> mod) {
		var client = net.minecraft.client.MinecraftClient.getInstance();
		var e = client.player;
		if (e == null || x2 <= x1 || y2 <= y1) return;
		float body = e.bodyYaw, lastBody = e.lastBodyYaw, y = e.getYaw(), pitch = e.getPitch(), lastHead = e.lastHeadYaw, head = e.headYaw, a = 180f + yaw;
		e.bodyYaw = e.lastBodyYaw = a;
		e.setYaw(a);
		e.setPitch(0f);
		e.headYaw = e.lastHeadYaw = a;
		Quaternionf cam = new Quaternionf().rotateX((float) Math.toRadians(-tilt)), q = new Quaternionf().rotateZ((float) Math.PI).mul(cam);
		var st = client.getEntityRenderDispatcher().getRenderer(e).getAndUpdateRenderState(e, 1f);
		st.light = 0xF000F0;
		st.displayName = null;
		if (st instanceof PlayerEntityRenderState ps) mod.accept(ps);
		c.addEntity(st, size / e.getScale(), new Vector3f(0, focus * e.getScale(), 0), q, cam, x1, y1, x2, y2);
		e.bodyYaw = body;
		e.lastBodyYaw = lastBody;
		e.setYaw(y);
		e.setPitch(pitch);
		e.headYaw = head;
		e.lastHeadYaw = lastHead;
	}
}
