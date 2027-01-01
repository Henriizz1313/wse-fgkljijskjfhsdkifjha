package net.henrysmod;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.henrysmod.gui.HoloBrowserScreen;
import net.henrysmod.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** Holo-TV, das Pop-out: als Hologramm in der Welt oder als Fenster auf dem Bildschirm. Nur für dich zu sehen, außer du lädst jemanden ein (Together). */
public final class Holo {
	/** Klebt am Blick, schwebt um den Spieler herum mit, steht fest in der Welt, flaches Fenster. */
	public static final String[] MODES = {"Vor der Nase", "Schwebt mit", "Fester Platz", "Fenster"};
	public static final int NOSE = 0, FOLLOW = 1, FIXED = 2, WINDOW = 3;
	private static final Identifier WHITE = Identifier.of("henrysmod", "holo_white");
	/** Höhe der Griffleiste im Verhältnis zur halben Höhe des Bilds. */
	private static final float BAR = 0.15f;

	public static boolean shown;
	/** Griffleiste zeigen (Bedien-Modus), 0 bis 1 = Maus darauf. */
	public static float grip = -1;

	private static boolean white;
	// letzte Lage, Mitte relativ zur Kamera
	private static final Vector3f mid = new Vector3f(), right = new Vector3f(), up = new Vector3f(), out = new Vector3f();
	private static float hw, hh;
	private static float yaw, pitch;
	private static long last;
	private static Vec3d pinned;
	private static Object pinWorld;
	/** Wohin das fest stehende Bild schaut (Winkel in der Waagerechten): es dreht sich nicht mit. */
	private static float turn;
	/** Das Hologramm hängt am Blick, bis man es mit einem Klick hinstellt. */
	public static boolean carry;
	private static float reach;
	private static int oldMode;
	private static Vec3d oldPin;
	private static float oldTurn;
	// Fenster in Bildschirm-Koordinaten
	private static float wx, wy, ww, wh;

	private Holo() {
	}

	/** Statt Holo-TV die Bildschirmübertragung aus dem Anruf zeigen. */
	public static boolean tel;
	private static boolean before;

	static void tel(boolean on) {
		if (on == tel) return;
		if (on) before = shown;
		tel = on;
		shown = on || before;
		last = 0;
	}

	private static Identifier texture() {
		return tel ? TelShare.texture(1920) : HoloWeb.texture();
	}

	private static float ratio() {
		return tel ? TelShare.ratio() : HoloWeb.ratio();
	}

	private static Vec3d spot() {
		return tel ? null : Together.spot();
	}

	private static boolean active() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return shown && mc.world != null && mc.player != null && Config.on(tel ? "tel" : "holo") && !(mc.currentScreen instanceof net.henrysmod.gui.TelViewScreen) && !(mc.currentScreen instanceof HoloBrowserScreen) && !(mc.currentScreen instanceof net.henrysmod.gui.HoloFullScreen);
	}

	// ------------------------------------------------------------ Scrollen beim Laufen

	private static boolean scroll;
	private static long scrollMs, sayMs;
	private static volatile String say = "";

	/** Mausrad geht gerade an die Seite statt an die Hotbar. */
	public static boolean scrolling() {
		return scroll && !tel && active() && MinecraftClient.getInstance().currentScreen == null;
	}

	/** Fadenkreuz ausblenden, aber nur, wenn das Bild gerade wirklich darüber liegt. */
	public static boolean noCross() {
		if (!shown || !Config.get().hoNoCross || !active()) return false;
		MinecraftClient mc = MinecraftClient.getInstance();
		double x = mc.getWindow().getScaledWidth() / 2.0, y = mc.getWindow().getScaledHeight() / 2.0;
		boolean over = false;
		for (int i = 0; i < 5 && !over; i++) {
			float[] p = pick(x + (i == 1 ? 6 : i == 2 ? -6 : 0), y + (i == 3 ? 6 : i == 4 ? -6 : 0));
			over = p != null && p[1] >= 0;
		}
		if (!over || mode() != FIXED) return over;
		// am festen Platz kann eine Wand davor stehen
		Vector3f d = plane(x, y);
		if (d == null) return true;
		d.add(mid);
		Vec3d from = mc.gameRenderer.getCamera().getCameraPos(), to = from.add(d.x, d.y, d.z);
		var hit = mc.world.raycast(new net.minecraft.world.RaycastContext(from, to, net.minecraft.world.RaycastContext.ShapeType.VISUAL, net.minecraft.world.RaycastContext.FluidHandling.NONE, mc.player));
		return hit.getType() == net.minecraft.util.hit.HitResult.Type.MISS;
	}

	/** Im offenen Chat: liegt die Maus auf dem Hologramm (nicht auf der Schreibzeile)? */
	public static boolean chatOver(double mx, double my) {
		return my < MinecraftClient.getInstance().getWindow().getScaledHeight() - 14 && pick(mx, my) != null;
	}

	/** Kurze Meldung über der Hotbar. */
	public static void say(String s) {
		say = s;
		sayMs = Util.getMeasuringTimeMs();
	}

	public static void auto() {
		Config c = Config.get();
		c.hoAuto = !c.hoAuto;
		Config.save();
		say(c.hoAuto ? "Autoscroller an" : "Autoscroller aus");
	}

	private static float[] aim() {
		MinecraftClient mc = MinecraftClient.getInstance();
		float[] p = pick(mc.getWindow().getScaledWidth() / 2.0, mc.getWindow().getScaledHeight() / 2.0);
		return p == null || p[1] < 0 ? new float[]{0.5f, 0.5f} : p;
	}

	public static void wheel(double amount) {
		float[] p = aim();
		HoloWeb.scroll(p[0], p[1], amount);
	}

	/** Vor Minecraft: liegt eine Holo-Taste auf einer Minecraft-Taste (z. B. Q), wirft sie bei offenem Hologramm nichts weg. */
	public static void claimKeys() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen != null || tel || !active()) return;
		// Inventar-Taste: Steuerung vom Hologramm statt Inventar
		if (Config.get().hoInv && mc.options.inventoryKey.wasPressed()) {
			while (mc.options.inventoryKey.wasPressed()) ;
			mc.setScreen(new net.henrysmod.gui.HoloScreen());
			return;
		}
		var mine = HenrysMod.holoKeys();
		for (var k : mc.options.allKeys) {
			if (mine.contains(k)) continue;
			for (var m : mine) if (!m.isUnbound() && m.equals(k)) while (k.wasPressed()) ;
		}
	}

	private static void keys() {
		MinecraftClient mc = MinecraftClient.getInstance();
		boolean on = active() && !tel && mc.currentScreen == null, was = scroll;
		if (Config.get().hoHold) {
			while (HenrysMod.holoScrollKey.wasPressed()) ;
			scroll = on && HenrysMod.holoScrollKey.isPressed();
		} else while (HenrysMod.holoScrollKey.wasPressed()) if (on) scroll = !scroll;
		if (!active()) scroll = false;
		if (scroll != was) scrollMs = Util.getMeasuringTimeMs();
		while (HenrysMod.holoLikeKey.wasPressed()) if (on) HoloWeb.like();
		while (HenrysMod.holoAutoKey.wasPressed()) if (on) auto();
	}

	/** Anzeige: Scrollen an, Like, Autoscroller. */
	public static void message(DrawContext c) {
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = Util.getMeasuringTimeMs();
		boolean fresh = now - sayMs < 1900 && !say.isEmpty();
		if (!fresh && !scrolling() && !carry) return;
		String t = carry ? "Linksklick = hinstellen  ·  Mausrad = Abstand  ·  Rechtsklick = zurück" : fresh ? say : now - scrollMs < 4500 ? HoloWeb.feed() ? "Mausrad = nächstes Video  ·  Mausrad drücken = Like" : "Mausrad = Seite scrollen  ·  Mausrad drücken = Like" : "Scrollen an";
		var txt = net.henrysmod.gui.BaseScreen.styled(Lang.t(t), Config.get().font);
		int tw = mc.textRenderer.getWidth(txt) + 18, x = (c.getScaledWindowWidth() - tw) / 2, y = c.getScaledWindowHeight() - 88;
		Ui.rrad(c, x - 1, y - 1, tw + 2, 18, 9, Ui.alpha(Config.get().hoColor, 0xB0));
		Ui.rrad(c, x, y, tw, 16, 8, 0xE610121C);
		c.drawCenteredTextWithShadow(mc.textRenderer, txt, x + tw / 2, y + 4, 0xFFFFFFFF);
	}

	public static void show(boolean on) {
		if (tel) {
			// Holo-TV übernimmt oder alles aus: die Übertragung bleibt als kleines Fenster
			before = on;
			TelShare.show(TelShare.View.PIP);
			if (!on) return;
		}
		shown = on;
		last = 0;
		if (on && !Together.guest() && HoloWeb.state == HoloWeb.State.OFF && !Config.get().hoUrl.isEmpty()) HoloWeb.open(Config.get().hoUrl);
	}

	/** Browser hat sich nach langer Pause selbst beendet: wieder anwerfen, sobald das Hologramm zu sehen ist. */
	public static void tick() {
		if (carry && (!active() || MinecraftClient.getInstance().currentScreen != null)) put(true);
		keys();
		if (active() && !tel && !Together.guest() && HoloWeb.state == HoloWeb.State.OFF && !Config.get().hoUrl.isEmpty()) HoloWeb.open(Config.get().hoUrl);
	}

	/** Beim Zuschauer steht das Hologramm fest beim Besitzer, sonst gilt die eigene Einstellung. */
	private static int mode() {
		return spot() != null ? FIXED : Config.get().hoMode;
	}

	/** Mitte vom fest stehenden Hologramm oder null. */
	static Vec3d pinned() {
		return pinWorld == MinecraftClient.getInstance().world ? pinned : null;
	}

	public static void mode(int m) {
		// beim Festsetzen bleibt es genau da, wo es gerade schwebt
		Config c = Config.get();
		if (m == FIXED && c.hoMode != WINDOW && last != 0) pin();
		else pinned = null;
		c.hoMode = m;
		last = 0;
	}

	private static void pin() {
		MinecraftClient mc = MinecraftClient.getInstance();
		pinned = mc.gameRenderer.getCamera().getCameraPos().add(mid.x, mid.y, mid.z);
		pinWorld = mc.world;
		turn = (float) Math.atan2(-mid.x, -mid.z);
	}

	/** Tragen: umsehen und laufen, das Bild bleibt vor dir, ein Klick stellt es hin. */
	public static void carry() {
		if (spot() != null || !shown) return;
		Config c = Config.get();
		oldMode = c.hoMode;
		oldPin = pinned();
		oldTurn = turn;
		reach = oldMode == WINDOW || last == 0 ? 2.5f : clamp(mid.length(), 1, 8);
		c.hoMode = FIXED;
		carry = true;
		last = 0;
	}

	/** Hinstellen, oder abbrechen und dahin zurück, wo es vorher war. */
	public static void put(boolean here) {
		if (!carry) return;
		carry = false;
		if (!here) {
			Config.get().hoMode = oldMode;
			pinned = oldPin;
			turn = oldTurn;
			last = 0;
		} else say("Steht! Taste H öffnet die Steuerung");
		Config.save();
	}

	public static void reach(double v) {
		reach = clamp(reach * Math.pow(1.1, v), 0.8, 20);
	}

	/** Am festen Platz zu dir drehen. */
	public static void turnToMe() {
		if (pinned() != null) turn = (float) Math.atan2(-mid.x, -mid.z);
	}

	/** Lage aus Mitte und Blickpunkt: das Bild schaut immer genau dorthin. */
	private static void face(Vector3f to, Vector3f upHint) {
		out.set(to).sub(mid);
		if (out.lengthSquared() < 1e-5f) out.set(0, 0, 1);
		out.normalize();
		upHint.cross(out, right);
		if (right.lengthSquared() < 1e-4f) right.set(1, 0, 0);
		right.normalize();
		out.cross(right, up);
	}

	private static void place() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		var cam = mc.gameRenderer.getCamera();
		Vec3d cp = cam.getCameraPos();
		long now = Util.getMeasuringTimeMs();
		float r = ratio();
		Vec3d spot = spot();
		hw = (spot != null ? Together.size() : cfg.hoSize) * (float) Math.sqrt(r / (16f / 9f)) / 2;
		hh = hw / r;
		// kurz hinterherziehen, das wirkt schwebend statt festgeklebt
		float k = last == 0 ? 1 : 1 - (float) Math.exp(-Math.min(200, now - last) / 1000f * 16);
		boolean follow = mode() == FOLLOW;
		float ty = follow ? mc.player.getYaw(cam.getLastTickProgress()) : cam.getYaw(), tp = follow ? 0 : cam.getPitch();
		yaw += net.minecraft.util.math.MathHelper.wrapDegrees(ty - yaw) * k;
		pitch += (tp - pitch) * k;
		last = now;
		if (spot != null) {
			mid.set((float) (spot.x - cp.x), (float) (spot.y - cp.y), (float) (spot.z - cp.z));
			face(new Vector3f(0, mid.y, 0), new Vector3f(0, 1, 0));
			return;
		}
		if (carry) {
			mid.set(forward(yaw, pitch)).mul(reach);
			face(new Vector3f(0, mid.y, 0), new Vector3f(0, 1, 0));
			pin();
			return;
		}
		if (mode() == FIXED && pinned != null && pinWorld == mc.world) {
			mid.set((float) (pinned.x - cp.x), (float) (pinned.y - cp.y), (float) (pinned.z - cp.z));
			// steht still wie ein Fernseher; von hinten ist das Bild auch zu sehen, und zwar richtig herum
			Vector3f d = new Vector3f((float) Math.sin(turn), 0, (float) Math.cos(turn));
			if (d.dot(mid) > 0) d.negate();
			face(d.add(mid), new Vector3f(0, 1, 0));
			return;
		}
		Vector3f f = forward(yaw, pitch), rt = f.cross(new Vector3f(0, 1, 0), new Vector3f());
		// gerade nach oben oder unten gibt es kein „rechts“ aus der Blickrichtung
		double a = Math.toRadians(yaw);
		rt.set(-(float) Math.cos(a), 0, -(float) Math.sin(a));
		Vector3f u = rt.cross(f, new Vector3f());
		mid.set(f).mul(cfg.hoDist).add(rt.x * cfg.hoSide + u.x * cfg.hoUp, u.y * cfg.hoUp, rt.z * cfg.hoSide + u.z * cfg.hoUp);
		Vector3f eye = new Vector3f();
		if (follow) {
			Vec3d e = mc.player.getCameraPosVec(cam.getLastTickProgress());
			eye.set((float) (e.x - cp.x), (float) (e.y - cp.y), (float) (e.z - cp.z));
			mid.add(eye);
		}
		face(eye, u);
		if (mode() == FIXED) pin();
	}

	private static Vector3f forward(float yaw, float pitch) {
		double a = Math.toRadians(yaw), b = Math.toRadians(pitch);
		return new Vector3f((float) (-Math.sin(a) * Math.cos(b)), (float) -Math.sin(b), (float) (Math.cos(a) * Math.cos(b)));
	}

	// ------------------------------------------------------------ Zeichnen

	private static Vector3f at(float x, float y, float z) {
		return new Vector3f(mid).add(right.x * x + up.x * y + out.x * z, right.y * x + up.y * y + out.y * z, right.z * x + up.z * y + out.z * z);
	}

	private static void quad(WorldRenderContext ctx, int order, RenderLayer layer, boolean glow, float x0, float y0, float x1, float y1, float z, int top, int bottom) {
		// oben links, unten links, unten rechts, oben rechts
		Vector3f[] p = {at(x0, y1, z), at(x0, y0, z), at(x1, y0, z), at(x1, y1, z)};
		ctx.commandQueue().getBatchingQueue(order).submitCustom(ctx.matrices(), layer, (e, vc) -> {
			for (int i = 0; i < 4; i++) {
				var v = vc.vertex(e, p[i].x, p[i].y, p[i].z).color(i == 0 || i == 3 ? top : bottom).texture(i < 2 ? 0 : 1, i == 0 || i == 3 ? 0 : 1);
				if (glow) v.overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(e, 0, 1, 0);
				else v.light(0xF000F0);
			}
		});
	}

	private static int rgb(int col, float a) {
		return Math.round(255 * Math.max(0, Math.min(1, a))) << 24 | col & 0xFFFFFF;
	}

	public static void render(WorldRenderContext ctx) {
		Config cfg = Config.get();
		if (!active() || mode() == WINDOW) return;
		place();
		if (!white) {
			NativeImage n = new NativeImage(2, 2, false);
			n.fillRect(0, 0, 2, 2, 0xFFFFFFFF);
			MinecraftClient.getInstance().getTextureManager().registerTexture(WHITE, new NativeImageBackedTexture(() -> "henrysmod holo", n));
			white = true;
		}
		Identifier id = texture();
		// vor der Nase soll keine Wand das Bild verdecken, am festen Platz schon
		boolean through = mode() != FIXED;
		RenderLayer flat = through ? RenderLayers.textSeeThrough(WHITE) : RenderLayers.text(WHITE);
		float t = Util.getMeasuringTimeMs() % 600_000 / 1000f, a = Math.min(1, Math.max(0.15f, cfg.hoAlpha));
		int col = cfg.hoColor;
		if (id != null) {
			// die durchsichtige Schicht allein verdeckt nichts, Wolken und Wasser lägen sonst davor: darum das Bild ein zweites Mal
			// normal, beide zusammen ergeben die eingestellte Deckkraft
			int full = rgb(0xFFFFFF, through ? 1 - (float) Math.sqrt(1 - a) : a);
			if (through) quad(ctx, 1, RenderLayers.textSeeThrough(id), false, -hw, -hh, hw, hh, 0, full, full);
			quad(ctx, 2, RenderLayers.text(id), false, -hw, -hh, hw, hh, 0.001f, full, full);
		}
		else {
			quad(ctx, 1, flat, false, -hw, -hh, hw, hh, 0, rgb(0x0A1420, 0.8f * a), rgb(0x10283A, 0.8f * a));
			float s = hw * 0.05f;
			for (int i = 0; i < 3; i++) quad(ctx, 2, flat, false, (i - 1) * s * 3 - s, -s, (i - 1) * s * 3 + s, s, 0.003f, rgb(col, 0.35f + 0.6f * (float) Math.max(0, Math.sin(t * 5 - i))), rgb(col, 0.35f + 0.6f * (float) Math.max(0, Math.sin(t * 5 - i))));
		}
		float b = hw * 0.008f;
		if (cfg.hoFx) {
			RenderLayer g = RenderLayers.eyes(WHITE);
			float fl = 0.85f + 0.1f * (float) Math.sin(t * 2.3) + 0.05f * (float) Math.sin(t * 17);
			int edge = rgb(col, 0.9f * fl * a);
			quad(ctx, 3, g, true, -hw - b, hh, hw + b, hh + b, 0.002f, edge, edge);
			quad(ctx, 3, g, true, -hw - b, -hh - b, hw + b, -hh, 0.002f, edge, edge);
			quad(ctx, 3, g, true, -hw - b, -hh, -hw, hh, 0.002f, edge, edge);
			quad(ctx, 3, g, true, hw, -hh, hw + b, hh, 0.002f, edge, edge);
			// weicher Schein nach oben und unten, dazu ein Lichtstreifen, der langsam durchs Bild läuft
			int soft = rgb(col, 0.30f * fl * a);
			quad(ctx, 3, g, true, -hw, hh + b, hw, hh + hh * 0.12f, 0, rgb(col, 0), soft);
			quad(ctx, 3, g, true, -hw, -hh - hh * 0.22f, hw, -hh - b, 0, soft, rgb(col, 0));
			float y = hh - (t * 0.22f % 1) * 2 * hh, tail = Math.min(hh * 0.16f, hh - y);
			if (tail > 0.001f) quad(ctx, 3, g, true, -hw, y, hw, y + tail, 0.004f, rgb(col, 0), rgb(col, 0.13f * a));
		}
		if (grip >= 0) {
			float y0 = hh + b * 2, y1 = y0 + hh * BAR;
			int bar = rgb(HitFx.mix(0x101826, col & 0xFFFFFF, 0.25f + 0.35f * grip), 0.92f);
			quad(ctx, 4, flat, false, -hw, y0, hw, y1, 0.002f, bar, bar);
			quad(ctx, 4, RenderLayers.text(WHITE), false, -hw, y0, hw, y1, 0.003f, bar, bar);
			float s = hh * BAR * 0.12f, cy = (y0 + y1) / 2;
			for (int i = -2; i <= 2; i++) quad(ctx, 5, flat, false, i * s * 5 - s, cy - s, i * s * 5 + s, cy + s, 0.006f, 0xFFFFFFFF, 0xFFFFFFFF);
			// Ränder zum Verschieben, Ecken zum Größerziehen
			float e = side();
			int rim = rgb(col, 0.25f + 0.35f * grip), dot = corner ? 0xFFFFFFFF : rgb(HitFx.mix(col & 0xFFFFFF, 0xFFFFFF, 0.5f), 0.95f);
			quad(ctx, 4, flat, false, -hw - e, -hh, -hw - b, hh, 0.002f, rim, rim);
			quad(ctx, 4, flat, false, hw + b, -hh, hw + e, hh, 0.002f, rim, rim);
			quad(ctx, 4, flat, false, -hw, -hh - e, hw, -hh - b, 0.002f, rim, rim);
			for (int i = 0; i < 4; i++) {
				float cx = (i & 1) == 0 ? -hw - e / 2 : hw + e / 2, y = i < 2 ? -hh - e / 2 : hh + e / 2;
				quad(ctx, 5, flat, false, cx - e / 2, y - e / 2, cx + e / 2, y + e / 2, 0.007f, dot, dot);
			}
		}
	}

	/** Breite der Ränder zum Anfassen. */
	private static float side() {
		return hh * BAR * 1.1f;
	}

	public static void hud(DrawContext c) {
		message(c);
		Config cfg = Config.get();
		if (!active() || mode() != WINDOW) return;
		int sw = c.getScaledWindowWidth(), sh = c.getScaledWindowHeight();
		float r = ratio();
		ww = Math.max(60, sw * cfg.hoWin * (float) Math.sqrt(r / (16f / 9f)));
		wh = ww / r;
		if (wh > sh - 12) {
			wh = sh - 12;
			ww = wh * r;
		}
		wx = Math.round((sw - ww) * Math.max(0, Math.min(1, cfg.hoX)));
		wy = Math.round((sh - wh) * Math.max(0, Math.min(1, cfg.hoY)));
		int x = (int) wx, y = (int) wy, w = Math.round(ww), h = Math.round(wh);
		if (cfg.hoFx) Ui.shadow(c, x, y, w, h, 8, Ui.alpha(cfg.hoColor, 0x90));
		Ui.outline(c, x - 1, y - 1, w + 2, h + 2, Ui.alpha(cfg.hoColor, 0xC0));
		Identifier id = texture();
		int a = Math.round(255 * Math.max(0.15f, cfg.hoAlpha));
		if (id == null) c.fill(x, y, x + w, y + h, a << 24 | 0x0E1826);
		else c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, w, h, a << 24 | 0xFFFFFF);
		if (grip >= 0) {
			int by = bar();
			Ui.rrad(c, x, by, w, 9, 4, Ui.alpha(Ui.lerp(0xFF101826, 0xFF000000 | cfg.hoColor, 0.25f + 0.35f * grip), 0xEC));
			for (int i = -2; i <= 2; i++) c.fill(x + w / 2 + i * 5 - 1, by + 4, x + w / 2 + i * 5 + 1, by + 6, 0xFFFFFFFF);
			int rim = Ui.alpha(cfg.hoColor, Math.round(0x50 + 0x60 * grip));
			c.fill(x - 5, y + 4, x - 1, y + h - 4, rim);
			c.fill(x + w + 1, y + 4, x + w + 5, y + h - 4, rim);
			c.fill(x + 4, y + h + 1, x + w - 4, y + h + 5, rim);
			for (int i = 0; i < 4; i++) Ui.dot(c, (i & 1) == 0 ? x : x + w, i < 2 ? y : y + h, 9, corner ? 0xFFFFFFFF : 0xFF000000 | Ui.lerp(0xFF000000 | cfg.hoColor, 0xFFFFFFFF, 0.5f));
		}
	}

	/** Griffleiste über dem Fenster, ganz oben am Rand darunter. */
	private static int bar() {
		return wy >= 12 ? (int) wy - 11 : (int) (wy + wh) + 2;
	}

	// ------------------------------------------------------------ Maus

	/** Blickstrahl durch die Maus, Anteil nach vorne = 1; Koordinaten in GUI-Punkten. */
	private static Vector3f ray(double mx, double my) {
		MinecraftClient mc = MinecraftClient.getInstance();
		var cam = mc.gameRenderer.getCamera();
		double tan = Math.tan(Math.toRadians(mc.gameRenderer.getFov(cam, cam.getLastTickProgress(), true)) / 2);
		int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
		double x = (mx / sw * 2 - 1) * tan * sw / sh, y = (1 - my / sh * 2) * tan;
		float[] ax = HitFx.camAxes();
		return new Vector3f((float) (ax[6] + ax[0] * x + ax[3] * y), (float) (ax[7] + ax[1] * x + ax[4] * y), (float) (ax[8] + ax[2] * x + ax[5] * y));
	}

	/** Darf ich es verschieben? Beim Zusammen-Gucken steht es beim Besitzer. */
	public static boolean mine() {
		return spot() == null;
	}

	/** Wie find; das Hologramm vom Besitzer kann ein Zuschauer nicht verschieben oder größer ziehen. */
	public static float[] pick(double mx, double my) {
		float[] p = find(mx, my);
		return p != null && p[1] < 0 && spot() != null ? null : p;
	}

	/** Stelle auf der Seite unter der Maus (0 bis 1), v = -1 auf Griffleiste oder Rand (verschieben), v = -2 auf einer Ecke (Größe), null = daneben. */
	private static float[] find(double mx, double my) {
		if (!active()) return null;
		if (mode() == WINDOW) {
			if (Math.min(Math.abs(mx - wx), Math.abs(mx - wx - ww)) < 9 && Math.min(Math.abs(my - wy), Math.abs(my - wy - wh)) < 9) return new float[]{0, -2};
			boolean in = mx >= wx && mx < wx + ww && my >= wy && my < wy + wh;
			if (!in && (mx >= wx && mx < wx + ww && my >= bar() && my < bar() + 9 || mx >= wx - 11 && mx < wx + ww + 11 && my >= wy - 2 && my < wy + wh + 11)) return new float[]{0, -1};
			return !in ? null : new float[]{(float) (mx - wx) / ww, (float) (my - wy) / wh};
		}
		Vector3f d = plane(mx, my);
		if (d == null) return null;
		float x = d.dot(right) / hw, y = d.dot(up) / hh, ey = side() / hh, ex = side() / hw;
		if (Math.abs(x) > 1 + ex || y < -1 - ey || y > 1.04f + BAR) return null;
		if (Math.abs(x) > 1 - ex * 0.3f && Math.abs(y) > 1 - ey * 0.3f && Math.abs(y) < 1 + ey) return new float[]{0, -2};
		if (Math.abs(x) > 1 || y < -1) return new float[]{0, -1};
		return new float[]{(x + 1) / 2, y > 1 ? -1 : (1 - y) / 2};
	}

	/** Punkt unter der Maus auf der Bildebene, von der Mitte aus. */
	private static Vector3f plane(double mx, double my) {
		if (last == 0) return null;
		Vector3f d = ray(mx, my);
		float dn = d.dot(out);
		return dn > -1e-4f ? null : d.mul(mid.dot(out) / dn).sub(mid);
	}

	/** Maus auf einer Ecke. */
	public static boolean corner;
	private static float size0, len0, ax, ay;

	/** Ecke angefasst: die gegenüberliegende Ecke (Fenster) oder die Mitte (Hologramm) bleibt stehen. */
	public static void sizeStart(double mx, double my) {
		if (mode() == WINDOW) {
			ax = mx > wx + ww / 2 ? wx : wx + ww;
			ay = my > wy + wh / 2 ? wy : wy + wh;
			return;
		}
		Vector3f d = plane(mx, my);
		len0 = d == null ? 0 : d.length();
		size0 = Config.get().hoSize;
	}

	public static void sizeTo(double mx, double my) {
		Config cfg = Config.get();
		if (mode() == WINDOW) {
			var win = MinecraftClient.getInstance().getWindow();
			int sw = win.getScaledWidth(), sh = win.getScaledHeight();
			float r = ratio(), f = sw * (float) Math.sqrt(r / (16f / 9f));
			boolean l = mx < ax, t = my < ay;
			double max = Math.min(l ? ax : sw - ax, (t ? ay : sh - ay) * r);
			double n = Math.max(60, Math.min(Math.min(max, (sh - 12) * r), Math.max(Math.abs(mx - ax), Math.abs(my - ay) * r)));
			cfg.hoWin = clamp(n / f, 0.12, 0.95);
			n = Math.max(60, cfg.hoWin * f);
			cfg.hoX = clamp((l ? ax - n : ax) / Math.max(1, sw - n), 0, 1);
			cfg.hoY = clamp((t ? ay - n / r : ay) / Math.max(1, sh - n / r), 0, 1);
			return;
		}
		Vector3f d = plane(mx, my);
		if (d != null && len0 > 0.01f) cfg.hoSize = clamp(size0 * d.length() / len0, 0.4, 8);
	}

	private static double gx, gy;
	/** Abstand beim Anfassen: bleibt beim Ziehen gleich, sonst rutscht das Bild immer näher. */
	private static float glen;
	private static final Vector3f gv = new Vector3f();

	private static double[] offsets(double mx, double my) {
		Config cfg = Config.get();
		Vector3f d = ray(mx, my);
		Vector3f f = forward(yaw, pitch), rt = new Vector3f(-(float) Math.cos(Math.toRadians(yaw)), 0, -(float) Math.sin(Math.toRadians(yaw))), u = rt.cross(f, new Vector3f());
		float n = Math.max(0.12f, d.dot(f));
		return new double[]{d.dot(rt) / n * cfg.hoDist, d.dot(u) / n * cfg.hoDist};
	}

	public static void grab(double mx, double my) {
		Config cfg = Config.get();
		if (mode() == WINDOW) {
			gx = mx - wx;
			gy = my - wy;
		} else if (mode() == FIXED) {
			glen = mid.length();
			gv.set(ray(mx, my)).normalize().mul(glen).sub(mid);
		} else {
			double[] o = offsets(mx, my);
			gx = o[0] - cfg.hoSide;
			gy = o[1] - cfg.hoUp;
		}
	}

	public static void drag(double mx, double my) {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		if (mode() == WINDOW) {
			int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
			cfg.hoX = clamp((mx - gx) / Math.max(1, sw - ww), 0, 1);
			cfg.hoY = clamp((my - gy) / Math.max(1, sh - wh), 0, 1);
		} else if (mode() == FIXED) {
			Vector3f v = ray(mx, my).normalize().mul(glen).sub(gv).normalize().mul(glen);
			if (v.distance(mid) < 1e-3f * glen) return;
			pinned = mc.gameRenderer.getCamera().getCameraPos().add(v.x, v.y, v.z);
			pinWorld = mc.world;
			turn = (float) Math.atan2(-v.x, -v.z);
		} else {
			double[] o = offsets(mx, my);
			cfg.hoSide = clamp(o[0] - gx, -8, 8);
			cfg.hoUp = clamp(o[1] - gy, -6, 8);
		}
	}

	private static float clamp(double v, double lo, double hi) {
		return (float) Math.max(lo, Math.min(hi, v));
	}

	/** Größer oder kleiner. */
	public static void grow(float f) {
		Config cfg = Config.get();
		if (mode() == WINDOW) cfg.hoWin = clamp(cfg.hoWin * f, 0.12, 0.95);
		else cfg.hoSize = clamp(cfg.hoSize * f, 0.4, 8);
	}

	/** Näher oder weiter weg. */
	public static void move(float f) {
		Config cfg = Config.get();
		if (mode() == WINDOW) grow(1 / f);
		else if (mode() == FIXED) {
			if (pinned == null) return;
			Vector3f v = new Vector3f(mid).mul(clamp(mid.length() * f, 0.6, 24) / Math.max(0.01f, mid.length()));
			pinned = MinecraftClient.getInstance().gameRenderer.getCamera().getCameraPos().add(v.x, v.y, v.z);
			mid.set(v);
		} else cfg.hoDist = clamp(cfg.hoDist * f, 0.5, 8);
	}

	/** Fertige Plätze: vor mir, über mir, links, rechts, kleines Fenster. */
	public static void preset(int i) {
		Config c = Config.get();
		pinned = null;
		last = 0;
		float[][] p = {{NOSE, 0, 0.05f, 1.5f, 1.7f}, {FOLLOW, 0, 1.9f, 2.0f, 2.4f}, {FOLLOW, -1.7f, 0.1f, 2.1f, 1.7f}, {FOLLOW, 1.7f, 0.1f, 2.1f, 1.7f}};
		if (i >= p.length) {
			c.hoMode = WINDOW;
			c.hoX = 0.98f;
			c.hoY = 0.06f;
			c.hoWin = 0.32f;
			return;
		}
		c.hoMode = (int) p[i][0];
		c.hoSide = p[i][1];
		c.hoUp = p[i][2];
		c.hoDist = p[i][3];
		c.hoSize = p[i][4];
	}
}
