package net.henrysmod;

import net.henrysmod.EmotePose.At;
import net.minecraft.block.ShapeContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Util;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Modul Emotes: 50 eigene Bewegungen und 20 zum Mitmachen für zwei (Duos). Alles ist nur gezeichnet, für den Server stehst oder läufst du ganz normal. Linksklick beendet ein Emote. */
public final class Emotes {
	public static final int MAX = 8, PAGES = 12;
	public static final String[] CATS = {"Tänze", "Gesten", "Chillen", "Sport", "Spezial", "Zu zweit"};
	/** Beine beim Laufen: laufen nur mit, wenn die Haltung im Stehen ist / immer die vom Emote / immer normal laufend. */
	private static final int STILL = 0, WALK = 1, FREE = 2;

	interface Move {
		void at(EmotePose p, float t);
	}

	/** len = Dauer in Sekunden (0 = bis zum Linksklick), high = höchste Stelle in Pixeln, view = Drehung in der Vorschau. */
	public record Emote(String id, String name, int cat, float len, int walk, float high, int view, Move move) {}

	private static final Map<String, Emote> ALL = new LinkedHashMap<>();

	static void e(String id, String name, int cat, double len, int walk, int high, int view, Move m) {
		ALL.put(id, new Emote(id, name, cat, (float) len, walk, high, view, m));
	}

	public static List<Emote> all() {
		return new ArrayList<>(ALL.values());
	}

	/** Verkleinerung in der Vorschau, damit Schirm, Ballons und Feuer mit ins Bild passen: {Größe, Mitte in Blöcken}. */
	public static float[] zoom(Emote e) {
		return switch (e.id) {
			case "balloons" -> new float[]{0.58f, 1.75f};
			case "sunbath" -> new float[]{0.72f, 1.1f};
			case "rocket", "flip", "heli", "cheer" -> new float[]{0.80f, 1.15f};
			case "campfire", "tornado", "lift", "sleep", "worm", "hero" -> new float[]{0.84f, 0.98f};
			default -> new float[]{1, 0.98f};
		};
	}

	/** Ein Emote für zwei? */
	public static boolean duo(Emote e) {
		return e != null && Duos.of(e.id) != null;
	}

	/** Abstand der beiden in der Vorschau, in Blöcken. */
	public static float gap(Emote e) {
		return Duos.of(e.id).dist() * 0.9375f / 16;
	}

	public static Emote find(String id) {
		return id == null ? null : ALL.get(id);
	}

	// ------------------------------------------------------------ Rechenhilfen

	private static final float PI = (float) Math.PI;

	static float s(double a) {
		return (float) Math.sin(a);
	}

	static float c(double a) {
		return (float) Math.cos(a);
	}

	/** Weich von 0 nach 1 zwischen a und b. */
	static float k(double t, double a, double b) {
		float x = (float) Math.max(0, Math.min(1, (t - a) / (b - a)));
		return x * x * (3 - 2 * x);
	}

	/** Weich rein ab a, weich raus bis b. */
	static float hold(double t, double a, double b, double fade) {
		return k(t, a, a + fade) * (1 - k(t, b - fade, b));
	}

	private static float up(double v) {
		return (float) Math.max(0, v);
	}

	/** Knackiges Hin und Her: bleibt an den Enden kurz stehen. */
	static float snap(double a) {
		return (float) Math.tanh(Math.sin(a) * 2.6) / 0.989f;
	}

	/** Folge von Haltungen {Neigung, innen, außen}, je Schlag eine, dazwischen schnell hinüber. */
	static float[] steps(float[][] l, double beat, double speed) {
		int n = (int) Math.floor(beat);
		float[] a = l[Math.floorMod(n - 1, l.length)], b = l[Math.floorMod(n, l.length)];
		float q = k(beat - n, 0, speed);
		return new float[]{a[0] + (b[0] - a[0]) * q, a[1] + (b[1] - a[1]) * q, a[2] + (b[2] - a[2]) * q};
	}

	static {
		dances();
		gestures();
		chill();
		sport();
		special();
		Duos.load();
	}

	// ------------------------------------------------------------ Tänze

	private static void dances() {
		e("griddy", "Griddy", 0, 0, WALK, 2, 25, (p, t) -> {
			double b = t * 2.5;
			float q = s(b * PI), eyes = k(b % 10, 6, 6.5) * (1 - k(b % 10, 9.5, 10)), bounce = Math.abs(c(b * PI));
			p.root(0, bounce * 1.6, 0).turn(0.05, 0, q * 0.07);
			p.torso(0.10 - 0.3 * eyes, q * 0.22 * (1 - eyes), 0);
			// Ferse nach vorne tippen, Knie hoch
			p.rleg(-0.85 * up(q), 0, 0.05).lleg(-0.85 * up(-q), 0, 0.05);
			p.rlu = up(q) * 2;
			p.llu = up(-q) * 2;
			// Arme schwingen zusammen vor und zurück, dann die „Brille“
			float sw = -0.35f + 0.95f * s(b * PI + 0.5);
			p.arms(sw + (-2.15f - sw) * eyes, 0.1 + 0.48 * eyes, 0.14 * (1 - eyes));
			p.head(-0.06 - 0.12 * eyes, 0, q * 0.10);
		});
		e("floss", "Floss", 0, 0, STILL, 0, 15, (p, t) -> {
			double b = t * 2.7;
			float q = snap(b * PI), f = snap(b * PI / 2 + 0.4);
			p.root(-q * 1.5, 0, 0).torso(0.04, 0, q * 0.13);
			p.r(-0.5 * f, 0, q * 0.75).l(-0.5 * f, 0, -q * 0.75);
			p.rleg(0, 0, 0.08 - q * 0.12).lleg(0, 0, 0.08 + q * 0.12);
			p.head(0, 0, -q * 0.10);
		});
		e("dab", "Dab", 0, 2.4, STILL, 0, 20, (p, t) -> {
			float d = k(t, 0.15, 0.42) * (1 - k(t, 1.9, 2.3)), pre = hold(t, 0, 0.35, 0.15);
			p.root(0, -0.8 * d - pre, 0).torso(0.22 * d, 0.35 * d, 0.20 * d);
			p.r(-2.15 * d, 0.95 * d, 0).l(-0.35 * d, 0, 2.15 * d);
			p.head(0.62 * d, 0.55 * d, 0.12 * d);
			p.rleg(-0.1 * d, 0, 0.18 * d).lleg(0.12 * d, 0, 0.25 * d);
		});
		e("robot", "Roboter", 0, 0, STILL, 0, 15, (p, t) -> {
			double b = t * 1.7;
			float[] r = steps(new float[][]{{-1.57f, 0, 0}, {-1.57f, 0.9f, 0}, {0, 0, 1.57f}, {-3.05f, 0, 0}, {-1.57f, 0, 0}, {0.5f, 0, 0}}, b, 0.16),
				l = steps(new float[][]{{0.5f, 0, 0}, {-1.57f, 0, 0}, {0, 0, 1.57f}, {-1.57f, 0.9f, 0}, {0, 0, 0.1f}, {-3.05f, 0, 0}}, b, 0.16),
				h = steps(new float[][]{{0, 0.7f, 0}, {0, -0.7f, 0}, {0, 0, 0.2f}, {-0.25f, 0, 0}, {0.3f, 0.4f, 0}, {0, 0, -0.2f}}, b + 0.5, 0.14),
				u = steps(new float[][]{{0, 0.35f, 0}, {0, -0.35f, 0}, {0.15f, 0, 0}, {0, 0, 0.08f}, {0, 0.3f, 0}, {0, -0.3f, -0.08f}}, b, 0.2);
			float jolt = (float) (Math.exp(-(b - Math.floor(b)) * 9) * Math.sin(t * 60) * 0.03);
			p.r(r[0] + jolt, r[1], r[2]).l(l[0] + jolt, l[1], l[2]).head(h[0], h[1], h[2]).torso(u[0] + jolt, u[1], u[2]);
			float st = steps(new float[][]{{0.25f, 0, 0}, {-0.25f, 0, 0}}, b / 2, 0.15)[0];
			p.rleg(st, 0, 0.03).lleg(-st, 0, 0.03);
		});
		e("moonwalk", "Moonwalk", 0, 0, STILL, 0, 70, (p, t) -> {
			double u = t / 3.2;
			int n = (int) Math.floor(u);
			float f = (float) (u - n), go = (float) Math.min(1, f / 0.86), turn = k(f, 0.86, 1), z = 11 - 22 * go;
			p.root(0, 0.3, n % 2 == 0 ? z : -z).turn(0.10, (n % 2 + turn) * PI, 0);
			float q = s(t * 5.2), still = 1 - turn;
			p.rleg(q * 0.42 * still, 0, 0).lleg(-q * 0.42 * still, 0, 0);
			p.rlu = up(c(t * 5.2)) * 1.1f * still;
			p.llu = up(-c(t * 5.2)) * 1.1f * still;
			p.torso(0.10, q * 0.06, 0).r(-2.25, 0.36, 0).l(0.25 - q * 0.3, 0, 0.1).head(0.28, 0, 0);
		});
		e("disco", "Disco", 0, 0, STILL, 0, 15, (p, t) -> {
			double b = t * 2.1;
			int side = (int) Math.floor(b / 4) % 2;
			float u = (float) (0.5 - 0.5 * Math.cos(b * PI)), q = s(b * PI), sg = side == 0 ? 1 : -1;
			// quer nach unten, schräg nach oben
			double ap = -0.75 * (1 - u), ai = 0.75 * (1 - u), ao = -0.1 + 2.65 * u;
			if (side == 0) p.r(ap, ai, ao).l(0.35, 0, 0.55);
			else p.l(ap, ai, ao).r(0.35, 0, 0.55);
			p.root(sg * (u - 0.5) * 1.6, -0.3, 0).torso(0.12 * (1 - u), sg * (0.35 - 0.6 * u), -sg * 0.12 * u).head(-0.15 * u, sg * (-0.3 + 0.7 * u), 0);
			p.rleg(-0.10 - 0.08 * q, 0, 0.16).lleg(-0.10 + 0.08 * q, 0, 0.16);
		});
		e("twist", "Twist", 0, 0, STILL, 0, 20, (p, t) -> {
			float q = s(t * 7.5), low = 0.5f - 0.5f * c(t * 1.3);
			p.root(0, -2.6 * low, 0).torso(0.05 + 0.18 * low, q * 0.55, 0);
			p.rleg(-0.5 * low, q * 0.5, 0.12 + 0.2 * low).lleg(0.35 * low, -q * 0.5, 0.12 + 0.2 * low);
			p.arms(-1.05 + 0.12 * s(t * 15), 0.15, 0.25).head(0, -q * 0.42, 0);
		});
		e("headbang", "Headbang", 0, 0, STILL, 0, 40, (p, t) -> {
			float q = (float) Math.pow(0.5 + 0.5 * Math.sin(t * 9.5), 1.4);
			p.root(0, -0.8 * q, 0).torso(0.15 + 0.38 * q, 0, 0).head(-0.15 + 0.95 * q, 0, 0.06 * s(t * 4.75));
			p.r(-2.5 + 0.3 * q, 0.1, 0).l(-0.9 + 0.2 * q, 0.35, 0.1);
			p.rleg(-0.22, 0, 0.16).lleg(0.26, 0, 0.16);
		});
		e("worm", "Wurm", 0, 0, STILL, 4, 75, (p, t) -> {
			double a = t * 6.5;
			p.root(0, -9.4 + 2.2 * up(s(a)) + 1.2 * up(-s(a)), 4 * s(t * 0.9)).turn(PI / 2 + 0.13 * s(a - 0.5), 0, 0);
			p.torso(-0.42 * s(a + 0.9), 0, 0).head(-0.5 - 0.25 * s(a + 1.4), 0, 0);
			p.legs(0.48 * s(a - 1.6), 0, 0.03).arms(-2.5 + 0.5 * s(a + 0.6), 0, 0.25);
		});
		e("breakdance", "Breakdance", 0, 0, STILL, 10, 10, (p, t) -> {
			float q = s(t * 4.2);
			p.root(0, 8.2, 0).turn(PI, t * 8.5, 0.05 * s(t * 3)).arms(-2.55, 0, -0.75).head(0, 0, 0);
			p.rleg(0.65 * q, 0, 0.75 + 0.2 * c(t * 4.2)).lleg(-0.65 * q, 0, 0.75 + 0.2 * c(t * 4.2));
		});
		e("kasatschok", "Kasatschok", 0, 0, STILL, 0, 25, (p, t) -> {
			double b = t * 2.3;
			float q = s(b * PI), r = up(q), l = up(-q), hop = Math.abs(q);
			p.root(0, -6.4 + 2 * hop, 0).torso(-0.06, 0, 0).arms(-1.35, 0.95, 0);
			p.raf = 1.2f;
			p.rau = 0.6f;
			p.rleg(1.05 - 2.45 * r, 0, 0.10).lleg(1.05 - 2.45 * l, 0, 0.10).head(-0.1, 0.12 * q, 0);
		});
		e("macarena", "Macarena", 0, 0, STILL, 2, 15, (p, t) -> {
			double b = t * 2.2 % 32;
			float[] vor = {-1.57f, 0, 0.05f}, quer = {-1.5f, 0.85f, 0}, kopf = {-2.45f, 0.45f, 0}, huft = {0.1f, 0.3f, 0.35f}, po = {0.55f, 0.35f, 0.1f};
			float[][] r = {vor, vor, vor, vor, quer, quer, kopf, kopf, huft, huft, po, po, po, po, po, po}, l = {huft, vor, vor, vor, vor, quer, quer, kopf, kopf, huft, huft, po, po, po, po, po};
			float[] a = steps(r, b % 16, 0.35), d = steps(l, b % 16, 0.35);
			float shake = k(b % 16, 11.5, 12) * (1 - k(b % 16, 15, 15.4)), j = k(b % 16, 15.2, 16), sway = s(b * PI / 2);
			p.r(a[0], a[1], a[2]).l(d[0], d[1], d[2]);
			p.root(sway * 0.8 * (1 - shake) + shake * 1.6 * s(b * PI), 3 * s(j * PI), 0).turn(0, (b < 16 ? 0 : PI / 2) * 0 + j * 2 * PI, 0);
			p.torso(0, 0, shake * 0.16 * s(b * PI)).rleg(0, 0, 0.10 - sway * 0.05).lleg(0, 0, 0.10 + sway * 0.05).head(0, sway * 0.2, -sway * 0.08);
		});
		e("shuffle", "Shuffle", 0, 0, WALK, 2, 65, (p, t) -> {
			double b = t * 2.7;
			float q = snap(b * PI), lift = Math.abs(c(b * PI));
			p.root(0, lift * 1.5, 0).torso(0.16, q * 0.16, 0).rleg(-0.5 * q, 0, 0.03).lleg(0.5 * q, 0, 0.03);
			p.rlu = up(-c(b * PI)) * 2.2f;
			p.llu = up(c(b * PI)) * 2.2f;
			p.r(-0.85 + 0.75 * q, 0.1, 0.12).l(-0.85 - 0.75 * q, 0.1, 0.12).head(-0.05 + 0.10 * lift, 0, 0);
		});
		e("ballet", "Ballett", 0, 0, STILL, 4, 25, (p, t) -> {
			double f = t % 5.2;
			float spin = k(f, 0.3, 2.5), pir = hold(f, 0.1, 2.9, 0.4), ara = hold(f, 2.9, 5.1, 0.5);
			p.root(0, 1.6 * pir + 0.4 * ara, 0).turn(0.42 * ara, spin * PI * 6, 0);
			p.r(-2.9 * pir - 1.75 * ara, 0, -0.22 * pir + 0.15 + 0.1 * ara).l(-2.9 * pir, 0, -0.22 * pir + 0.15 + 1.35 * ara);
			p.rleg(-0.25 * pir + 1.15 * ara, -0.7 * pir, 0.45 * pir).lleg(-0.42 * ara, 0, 0);
			p.rlu = 3.5f * pir;
			p.head(-0.15 * pir - 0.5 * ara, 0, 0);
		});
	}

	// ------------------------------------------------------------ Gesten

	private static void gestures() {
		e("wave", "Winken", 1, 3.2, FREE, 0, 15, (p, t) -> {
			float a = hold(t, 0, 3.1, 0.3);
			p.r(0, 0, a * (2.55 + 0.32 * s(t * 11))).l(0, 0, 0.06).torso(0, 0, -0.06 * a).head(-0.05 * a, 0, a * (0.10 + 0.05 * s(t * 5.5)));
		});
		e("clap", "Klatschen", 1, 0, FREE, 0, 25, (p, t) -> {
			float q = Math.abs(s(t * 9.5));
			p.arms(-1.25, 0.10 + 0.34 * (1 - q), 0.02 + 0.10 * q).torso(0.04, 0, 0.03 * s(t * 4.7)).head(0.04 * q, 0, 0.06 * s(t * 2.4));
		});
		e("bow", "Verbeugen", 1, 2.9, STILL, 0, 50, (p, t) -> {
			float a = k(t, 0.1, 0.75) * (1 - k(t, 1.9, 2.7));
			p.torso(1.0 * a, 0, 0).r(-0.75 * a, 0.75 * a, 0).l(0.55 * a, 0, 0.45 * a).head(0.25 * a, 0, 0).rleg(0.22 * a, 0, 0.02).lleg(-0.10 * a, 0, 0.02);
		});
		e("salute", "Salutieren", 1, 2.8, FREE, 0, 20, (p, t) -> {
			float a = k(t, 0.1, 0.38) * (1 - k(t, 2.1, 2.5));
			p.r(-2.05 * a, 0.35 * a, 0.62 * a).l(0, 0, 0).torso(-0.07 * a, 0, 0).head(-0.04 * a, 0, 0);
			p.rau = 0.6f * a;
		});
		e("facepalm", "Facepalm", 1, 3.0, STILL, 0, 15, (p, t) -> {
			float a = k(t, 0.1, 0.5) * (1 - k(t, 2.4, 2.9)), sh = hold(t, 0.7, 2.2, 0.2);
			p.r(-2.12 * a, 0.52 * a, 0).l(0.10 * a, 0, 0.05).torso(0.16 * a, 0, 0).head(0.42 * a, sh * 0.2 * s(t * 7), 0);
		});
		e("shrug", "Keine Ahnung", 1, 2.2, FREE, 0, 15, (p, t) -> {
			float a = k(t, 0.1, 0.4) * (1 - k(t, 1.5, 2));
			p.arms(-0.75 * a, -0.55 * a, 0.35 * a).head(-0.05 * a, 0, 0.26 * a);
			p.rau = p.lau = 1.5f * a;
		});
		e("heart", "Herz", 1, 0, FREE, 0, 15, (p, t) -> {
			double f = t % 1.1;
			float beat = (float) (1 + 0.2 * Math.exp(-f * 7) + 0.13 * Math.exp(-Math.abs(f - 0.28) * 12)), a = k(t, 0.2, 0.7);
			p.arms(-1.55, 0.36, 0).head(0.02, 0, 0.14 * s(t * 2)).torso(0, 0, 0.05 * s(t * 2));
			p.prop(EmoteProps.HEART, At.BODY, 0, 1.2, -12.5, 0, 0.25 * s(t * 1.6), 0, a * beat * 0.95);
			for (int i = 0; i < 3; i++) {
				double u = (t * 0.6 + i / 3.0) % 1;
				p.prop(EmoteProps.HEART, At.BODY, (i - 1) * 5 + 1.5 * s(u * 6 + i), -2 - u * 14, -11, 0, 0, 0, a * 0.34 * s(u * PI));
			}
		});
		e("cry", "Weinen", 1, 0, STILL, 0, 20, (p, t) -> {
			float q = s(t * 13) * (0.6f + 0.4f * s(t * 1.7));
			p.root(0, -0.4, 0).torso(0.30 + 0.05 * q, 0, 0).head(0.38 + 0.05 * q, 0.10 * s(t * 2), 0).arms(-1.95 + 0.07 * s(t * 8), 0.52, 0);
			p.rau = p.lau = 0.5f + 0.5f * q;
			p.legs(-0.05, 0.10, 0);
			for (int i = 0; i < 4; i++) {
				double u = (t * 1.3 + i / 4.0) % 1;
				p.prop(EmoteProps.TEAR, At.HEAD, (i % 2 == 0 ? -1 : 1) * (3.4 + 2.4 * u), -3 - 2.4 * s(u * PI) + u * u * 15, -4.6 - 1.5 * u, 0, 0, 0, 1.3 * (1 - u * 0.4));
			}
		});
		e("laugh", "Lachen", 1, 0, STILL, 0, 25, (p, t) -> {
			float q = s(t * 17), big = 0.5f + 0.5f * s(t * 1.9);
			p.root(0, -0.5 * big, 0).torso(-0.14 + 0.5 * big + 0.05 * q, 0, 0).head(-0.34 + 0.18 * big + 0.06 * q, 0, 0.07 * s(t * 3));
			p.r(-0.85 + 0.05 * q, 0.75, 0).l(-1.45 * big - 0.3, 0.05, 0.25 * (1 - big));
			p.rau = p.lau = 0.7f * Math.abs(q);
			p.rleg(-0.10 * big, 0, 0.08).lleg(-0.10 * big, 0, 0.08);
		});
		e("angry", "Wütend", 1, 0, STILL, 0, 20, (p, t) -> {
			double b = t * 2.6;
			float q = s(b * PI), r = up(q), l = up(-q);
			p.root(0, 0, 0).turn(0, 0, q * 0.05).torso(0.20, 0, 0).head(0.16, 0.08 * s(t * 22), 0).rleg(-0.5 * r, 0, 0.05).lleg(-0.5 * l, 0, 0.05);
			p.rlu = r * 3.2f;
			p.llu = l * 3.2f;
			p.arms(-0.12 + 0.10 * s(t * 20), 0, 0.42);
			p.rau = p.lau = 1.2f;
			for (int i = 0; i < 4; i++) {
				double u = (t * 1.5 + i / 4.0) % 1;
				p.prop(EmoteProps.STEAM, At.HEAD, (i % 2 == 0 ? -1 : 1) * (4.6 + 5 * u), -4.5 - 3.5 * u * u, 0, 0, u * 2, u * 2, (0.5 + 0.7 * u) * (1 - u));
			}
		});
		e("cheer", "Jubeln", 1, 0, STILL, 8, 15, (p, t) -> {
			double b = t * 2.1;
			float j = Math.abs(s(b * PI)), q = s(b * PI * 2);
			p.root(0, 7 * j, 0).torso(-0.08, 0, 0.05 * s(t * 3)).arms(0, 0, 2.6 + 0.24 * q).head(-0.28, 0, 0.10 * s(t * 3));
			p.rleg(0.30 * j, 0, 0.10 + 0.12 * j).lleg(0.45 * j, 0, 0.10 + 0.12 * j);
		});
	}

	// ------------------------------------------------------------ Chillen

	private static void chill() {
		e("sit", "Hinsetzen", 2, 0, STILL, 0, 40, (p, t) -> {
			float br = s(t * 1.7);
			p.root(0, -10, 0).torso(-0.20 + 0.015 * br, 0, 0).arms(0.62, 0, 0.22).rleg(-1.47, 0, 0.12).lleg(-1.47, 0, 0.12).head(0.12, 0, 0);
			p.llf = 0.3f;
			p.look = true;
		});
		e("crosslegged", "Schneidersitz", 2, 0, STILL, 0, 30, (p, t) -> {
			float br = s(t * 1.6);
			p.root(0, -9.9, 0).torso(0.05 + 0.02 * br, 0, 0).rleg(-1.5, 0.62, 0.55).lleg(-1.42, 0.62, 0.55).arms(-0.78, -0.10, 0.10).head(0, 0, 0);
			p.look = true;
		});
		e("lie", "Hinlegen", 2, 0, STILL, 0, 65, (p, t) -> {
			p.root(0, -9.9, 0).turn(-PI / 2, 0, 0).arms(-2.75, 0.5, -0.35).head(0.16, 0.10 * s(t * 0.6), 0);
			p.raf = p.laf = -1.6f;
			p.rleg(-0.28 + 0.05 * s(t * 3), 0.16, 0).lleg(0, 0, 0.05).torso(0.015 * s(t * 1.5), 0, 0);
		});
		e("sleep", "Schlafen", 2, 0, STILL, 0, 60, (p, t) -> {
			float br = s(t * 1.2);
			p.root(0, -8.4, 0).turn(-PI / 2, 0, 0).head(0.18, 0.35, 0).r(-0.5, 0.55, 0).l(-0.1, 0, 0.12).legs(0, 0, 0.03);
			p.prop(EmoteProps.PILLOW, At.GROUND, 0, 0, 16.5, 0, 0, 0, 1);
			p.prop(EmoteProps.BLANKET, At.GROUND, 0, 0.1 - 0.35 * br, -3.5, 0, 0, 0, 1);
			for (int i = 0; i < 3; i++) {
				double u = (t * 0.28 + i / 3.0) % 1;
				p.prop(EmoteProps.Z, At.GROUND, 2 + 7 * u + 1.2 * s(u * 9), -8 - 15 * u, 16, 0, 0, 0.25 * s(u * 7), (0.45 + 0.75 * u) * Math.min(1, 5 * (1 - u)) * Math.min(1, u * 8));
			}
		});
		e("sunbath", "Liegestuhl", 2, 0, STILL, 0, 55, (p, t) -> {
			p.root(0, -5.6, -1).torso(-0.80, 0, 0).legs(-1.53, 0, 0.06).r(-2.55, 0.45, -0.30).l(-0.55 - 0.9 * hold(t % 7, 2, 5, 0.6), 0.25 * hold(t % 7, 2, 5, 0.6), 0.12).head(0.42, 0.06 * s(t * 0.7), 0);
			p.raf = -1;
			p.rleg(-1.53 - 0.06 * up(s(t * 3)), 0.12, 0);
			p.rlu = 0.8f;
			p.prop(EmoteProps.CHAIR, At.GROUND, 0, 0, 0, 0, 0, 0, 1).prop(EmoteProps.PARASOL, At.GROUND, -10, 0, 9, 0, 0, 0.07, 1.05).prop(EmoteProps.GLASSES, At.HEAD, 0, 0, 0, 0, 0, 0, 1);
			p.prop(EmoteProps.CUP, At.LEFT, 0.6, 9.4, -2.6, -1.2, 0, 0, 0.9);
		});
		e("campfire", "Lagerfeuer", 2, 0, STILL, 0, 55, (p, t) -> {
			p.root(0, -10, 5).torso(0.06, 0, 0).rleg(-1.5, 0.55, 0.5).lleg(-1.42, 0.55, 0.5).r(-0.95 + 0.04 * s(t * 1.3), 0.12, 0).l(-0.7, 0, 0.08).head(0.16, 0, 0);
			p.look = true;
			p.prop(EmoteProps.STICK, At.RIGHT, 0, 9.5, -0.5, 1.15, 0, 0, 0.95 + 0.001 * s(t));
			p.prop(EmoteProps.LOGS, At.GROUND, 0, 0, -20, 0, 0, 0, 0.9);
			for (int i = 0; i < 4; i++) {
				double a = i * 1.9 + 0.3, f = 0.72 + 0.2 * s(t * (9 + i * 1.7) + i * 2);
				p.prop(EmoteProps.FLAME, At.GROUND, c(a) * (i == 0 ? 0 : 1.9), -0.6, -20 + s(a) * (i == 0 ? 0 : 1.9), 0, t * 0.7 + i, 0.09 * s(t * 7 + i * 2), (i == 0 ? 1.05 : 0.66) * f);
			}
		});
		e("meditate", "Meditieren", 2, 0, STILL, 4, 25, (p, t) -> {
			float a = k(t, 0.4, 2);
			p.root(0, -9.9 + a * (7 + 1.3 * s(t * 1.5)), 0).torso(0, 0, 0).rleg(-1.5, 0.62, 0.55).lleg(-1.42, 0.62, 0.55).arms(-0.62, -0.25, 0.32).head(0.10, 0, 0);
			for (int i = 0; i < 6; i++) {
				double g = t * 0.9 + i * PI / 3;
				p.prop(EmoteProps.STAR, At.FIGURE, c(g) * 15, 8 + 3 * s(t * 1.3 + i * 2), s(g) * 15, 0, -g, 0, 0.62 * a);
			}
		});
		e("tea", "Tee trinken", 2, 0, FREE, 0, 30, (p, t) -> {
			float sip = hold(t % 5, 1.2, 3.4, 0.7);
			p.r(-0.85 - 1.0 * sip, 0.30 + 0.16 * sip, 0).l(0.05, 0, 0.07).torso(0, 0, 0).head(0.06 - 0.22 * sip, 0, 0);
			p.prop(EmoteProps.CUP, At.RIGHT, 0.4, 9.9, -2.2, 0.85 + 0.72 * sip, 0, 0, 1);
			for (int i = 0; i < 2; i++) {
				double u = (t * 0.5 + i * 0.5) % 1;
				p.prop(EmoteProps.STEAM, At.RIGHT, 0.4 + 0.6 * s(u * 7 + i), 9.9 - u * 2, -5 - u * 5 * (1 - 0.3 * sip), 0, 0, 0, 0.34 * s(u * PI));
			}
		});
	}

	// ------------------------------------------------------------ Sport

	private static void sport() {
		e("pushup", "Liegestütze", 3, 0, STILL, 0, 75, (p, t) -> {
			float d = 0.5f - 0.5f * c(t * 4.4), lean = 1.13f + 0.27f * d;
			p.root(0, -6.3 - 2.9 * d, 3).turn(lean, 0, 0).arms(-lean - 0.02 + 0.35 * d, 0, 0.12 + 0.55 * d).head(-0.35 - 0.2 * d, 0, 0).legs(0, 0, 0.03);
			p.rau = p.lau = 1.0f * d;
		});
		e("situp", "Sit-ups", 3, 0, STILL, 0, 70, (p, t) -> {
			float d = 0.5f - 0.5f * c(t * 3.6);
			p.root(0, -9.9, 2).torso(-1.5 + 1.65 * d, 0, 0).legs(-1.52, 0, 0.06).arms(-2.5, 0.55, -0.45).head(0.15 + 0.15 * d, 0, 0);
			p.raf = p.laf = -1;
		});
		e("jacks", "Hampelmann", 3, 0, STILL, 5, 15, (p, t) -> {
			float d = 0.5f - 0.5f * c(t * 8.2);
			p.root(0, 3.6 * Math.abs(s(t * 8.2)), 0).arms(0, 0, 0.10 + 2.7 * d).legs(0, 0, 0.02 + 0.45 * d).head(-0.05, 0, 0);
		});
		e("lift", "Gewichte", 3, 0, STILL, 0, 20, (p, t) -> {
			double f = t % 3.4;
			float u = k(f, 0.4, 1.2) * (1 - k(f, 2.5, 3.1)), strain = u * 0.02f * s(t * 46);
			p.root(0, -1.2 * hold(f, 0, 0.9, 0.35), 0).torso(-0.10 * u, 0, strain).arms(-1.35 - 1.65 * u + strain, 0, 0.06).rleg(-0.12, 0, 0.18).lleg(0.12, 0, 0.18).head(-0.18 * u, strain * 2, 0);
			p.prop(EmoteProps.BARBELL, At.RIGHT, 6, 10.3, -0.4, 1.3, 0, 0, 1);
		});
		e("juggle", "Ball hochhalten", 3, 0, STILL, 0, 45, (p, t) -> {
			double b = t * 1.9;
			int n = (int) Math.floor(b);
			float f = (float) (b - n), fly = 4 * f * (1 - f), kick = (float) Math.exp(-Math.pow((f < 0.5 ? f : f - 1) * 6, 2));
			int r = n % 2 == 0 ? 1 : -1, next = f < 0.5 ? r : -r;
			float side = -3.2f * (r + (-2 * r) * f);
			if (next > 0) p.rleg(-0.95 * kick, 0, 0);
			else p.lleg(-0.95 * kick, 0, 0);
			p.root(0, 0, 0).torso(0.10, 0, next * 0.06 * kick).r(0.1, 0, 0.55 + 0.1 * s(t * 4)).l(0.1, 0, 0.55 - 0.1 * s(t * 4)).head(0.35 - 0.4 * fly, 0, 0);
			p.prop(EmoteProps.FOOTBALL, At.GROUND, side, -7.4 - 13 * fly, -11.5, t * 6, 0, 0, 1);
		});
		e("basketball", "Basketball", 3, 0, FREE, 0, 30, (p, t) -> {
			double f = t % 8, b = f * 2.4;
			float spin = hold(f, 5, 8, 0.35), y = Math.abs(c(b * PI));
			p.r(-0.75 - 0.28 * y * (1 - spin) - 1.95 * spin, 0.05, 0.12).l(0.1, 0, 0.32).torso(0.20 * (1 - spin), 0, 0).head(0.2 * (1 - spin) - 0.3 * spin, 0.2 * (1 - spin), 0);
			if (spin > 0.5) p.prop(EmoteProps.BASKETBALL, At.RIGHT, -1, 14.3, 0, 0, t * 14, 0, 1);
			else p.prop(EmoteProps.BASKETBALL, At.GROUND, -6.4, -3 - 11 * y, -9.5, t * 5, 0, 0, 1);
		});
		e("boxing", "Schattenboxen", 3, 0, STILL, 0, 35, (p, t) -> {
			double b = t * 2.4;
			int n = Math.floorMod((int) Math.floor(b), 6);
			float f = (float) (b - Math.floor(b)), hit = (float) Math.exp(-Math.pow((f - 0.35) * 6.5, 2));
			float r = n == 1 || n == 4 ? hit : 0, l = n == 0 || n == 2 || n == 3 ? hit : 0, duck = n == 5 ? s(f * PI) : 0;
			p.root(1.3 * s(t * 3.8), Math.abs(s(t * 7.6)) * 0.9 - 3 * duck, 0).torso(0.16 + 0.4 * duck, -0.30 - 0.45 * r + 0.55 * l, 0.15 * duck);
			p.r(-1.95 + 0.42 * r, 0.42 - 0.35 * r, 0).l(-1.95 + 0.42 * l, 0.42 - 0.35 * l, 0).head(0.05, 0.28, 0);
			p.raf = -1.6f + 6 * r;
			p.laf = -1.2f + 6 * l;
			p.rleg(0.32 - 0.3 * duck, 0, 0.12).lleg(-0.30 - 0.3 * duck, 0, 0.10);
		});
		e("flip", "Salto", 3, 1.9, STILL, 26, 75, (p, t) -> {
			float pre = hold(t, 0, 0.5, 0.2), f = (float) Math.max(0, Math.min(1, (t - 0.42) / 0.86)), land = hold(t, 1.25, 1.75, 0.18), air = 4 * f * (1 - f), tuck = hold(f, 0.1, 0.9, 0.25);
			p.root(0, 23 * air - 2.4 * pre - 2.2 * land, 0).turn(0, 0, 0).torso(0.35 * pre + 0.35 * tuck + 0.3 * land, 0, 0);
			p.rp = -2 * PI * k(f, 0.05, 0.95);
			p.arms(0.8 * pre - 2.6 * up(s(f * PI)) * (1 - tuck) - 1.2 * tuck, 0, 0.12 + 0.5 * land).legs(-1.5 * tuck, 0, 0.05);
			p.rl[0] -= 0.5f * (pre + land);
			p.ll[0] += 0.35f * (pre + land);
		});
		e("handstand", "Handstand", 3, 0, STILL, 10, 30, (p, t) -> {
			float q = s(t * 2.6), walk = s(t * 5);
			p.root(0, 8.4, 0).turn(PI, 0, 0.05 * q).r(-PI + 0.16 * walk, 0, 0).l(-PI - 0.16 * walk, 0, 0).head(-0.45, 0, 0).torso(-0.06, 0, 0);
			p.rleg(0.22 + 0.20 * q, 0, 0.08).lleg(-0.18 + 0.20 * q, 0, 0.08);
			p.rau = up(-c(t * 5)) * 1.1f;
			p.lau = up(c(t * 5)) * 1.1f;
		});
	}

	// ------------------------------------------------------------ Spezial

	private static final float ROCKET = 280;

	private static void special() {
		e("rocket", "Rakete", 4, 10, STILL, 280, 20, (p, t) -> {
			float count = 1 - k(t, 1.5, 1.7), low = k(t, 0, 0.5) * (1 - k(t, 1.35, 1.6)), fly = (float) Math.max(0, Math.min(1, (t - 1.5) / 3));
			float open = k(t, 4.7, 5.15), down = (float) Math.max(0, Math.min(1, (t - 4.75) / 4.25)), land = hold(t, 8.85, 9.7, 0.25), thrust = t > 1.35 && t < 4.5 ? 1 : 0;
			float h = t < 4.5 ? fly * fly * fly * (1.25f - 0.25f * fly) : 1 - down * (0.55f + 0.45f * down);
			float shake = (float) (Math.sin(t * 71) * 0.03 * k(t, 0.7, 1.4) * (1 - k(t, 3, 4.5)));
			p.root(shake * 12, ROCKET * up(h) - 2.6 * low - 2.4 * land, 0).turn(shake, t < 4.5 ? fly * fly * 22 : 22 + 0.5 * s(t * 1.2), shake + open * (1 - land) * 0.16 * s(t * 2.1));
			float air = 1 - open;
			p.arms(-3.05 * air - 2.6 * open * (1 - land), 0.14 * air, -0.35 * open * (1 - land) + 0.5 * land).rleg(-0.5 * (low + land) + 0.25 * open * s(t * 2.4), 0, 0.03).lleg(0.35 * (low + land) - 0.25 * open * s(t * 2.4), 0, 0.03).head(-0.12 * air + 0.3 * open, 0, 0).torso(0.3 * (low + land), 0, 0);
			p.prop(EmoteProps.CONE, At.HEAD, 0, 0, 0, 0, 0, 0, k(t, 0.1, 0.35) * (t < 4.5 ? 1 : 0));
			float j = thrust * (0.85f + 0.25f * s(t * 53));
			p.prop(EmoteProps.JET, At.FIGURE, -1.9, 24, 0, 0, t * 9, 0, j).prop(EmoteProps.JET, At.FIGURE, 1.9, 24, 0, 0, t * 9, 0, j * 0.96);
			p.prop(EmoteProps.CHUTE, At.BODY, 0, 0, 0, 0, 0, 0, open * (1 - k(t, 9, 9.35)));
		});
		e("guitar", "E-Gitarre", 4, 0, FREE, 0, 15, (p, t) -> {
			float q = snap(t * 17), bang = up(s(t * 6.2));
			p.torso(0.12 * bang - 0.06, 0.12 * s(t * 1.5), 0).r(-0.72 + 0.13 * q, 0.62, 0).l(-1.02, 0.18 + 0.12 * s(t * 2.3), 0.30).head(0.36 * bang - 0.05, -0.2, 0);
			p.raf = -0.6f;
			p.prop(EmoteProps.GUITAR, At.BODY, 1.2, 8.2, -4.2, 0, 0, -0.42, 0.98);
		});
		e("hero", "Superheld", 4, 0, STILL, 12, 65, (p, t) -> {
			float a = k(t, 0.2, 1.1), q = s(t * 1.5);
			p.root(2 * s(t * 0.8) * a, a * (5 + 2.2 * q), 0).turn(1.36 * a, 0, 0.22 * a * s(t * 0.8)).r(-3.05 * a, 0, 0.03).l(0.10, 0, 0.10 + 0.05 * q).head(-0.85 * a, 0, 0).rleg(0.06 + 0.05 * q, 0, 0.02).lleg(0.02 - 0.05 * q, 0, 0.02).torso(-0.08 * a, 0, 0);
		});
		e("heli", "Hubschrauber", 4, 0, STILL, 26, 15, (p, t) -> {
			float w = k(t, 0, 2.2), lift = k(t, 1.4, 3.4);
			double g = t < 2.2 ? 3.2 * t * t : 15.5 + (t - 2.2) * 14;
			p.root(1.5 * s(t * 1.9) * lift, lift * (18 + 3 * s(t * 1.4)), 0).turn(0.08 * lift * s(t * 2), g, 0).arms(0, 0, 0.1 + 1.47 * w).legs(0.06 * s(t * 4), 0, 0.05).head(-0.1, 0, 0);
		});
		e("balloons", "Luftballons", 4, 0, STILL, 34, 15, (p, t) -> {
			float a = k(t, 0.3, 2.6), q = s(t * 1.3);
			p.root(3 * q * a, a * (25 + 3 * s(t * 0.9)), 0).turn(0, 0.35 * s(t * 0.5) * a, 0.10 * c(t * 1.3) * a).r(-3.05 - 0.08 * q, 0, 0.05).l(-0.1, 0, 0.3 + 0.12 * q).rleg(0.22 * s(t * 2.2) * a, 0, 0.05).lleg(-0.22 * s(t * 2.2) * a, 0, 0.05).head(-0.25, 0, 0.1 * q);
			p.prop(EmoteProps.BALLOONS, At.RIGHT, -1, 10.5, 0, PI, 0.15 * q, 0.1 * q, 0.95 * k(t, 0, 0.3));
		});
		e("tornado", "Tornado", 4, 0, STILL, 4, 15, (p, t) -> {
			float a = k(t, 0.2, 1.2);
			p.root(0, 2.5 * a + s(t * 3), 0).turn(0.05, 3 * t * t / (0.35 + 0.19 * t), 0.06 * s(t * 2)).arms(0, 0, 0.3 + 1.1 * a).legs(0, 0.1, 0);
			for (int i = 0; i < 7; i++) p.prop(EmoteProps.WIND, At.GROUND, 1.6 * s(t * 3 + i * 0.8), -1.2 - i * 5, 1.6 * c(t * 3 + i * 0.8), 0.09 * s(t * 4 + i), -t * (13 - i), 0.09 * c(t * 4 + i), a * (0.55 + i * 0.16));
		});
		e("dj", "DJ", 4, 0, STILL, 0, 20, (p, t) -> {
			double b = t * 2.1;
			float beat = (float) Math.exp(-(b - Math.floor(b)) * 4), fist = hold(b % 16, 11, 16, 0.5);
			p.root(0, -0.5 * beat, 2).torso(0.12 + 0.05 * beat, 0.10 * s(t * 1.3), 0).r(-0.95 + 0.14 * s(t * 15) * (1 - fist) - (1.95 - 0.35 * beat) * fist, 0.10 * (1 - fist), 0.05).l(-0.95 + 0.10 * s(t * 6), 0.12, 0.05).head(0.10 + 0.26 * beat, 0.16 * s(t * 1.1), 0).legs(0, 0, 0.10);
			p.prop(EmoteProps.DESK, At.GROUND, 0, 0, -13.5, 0, 0, 0, 1).prop(EmoteProps.PHONES, At.HEAD, 0, 0, 0, 0, 0, 0, 1);
			p.prop(EmoteProps.RECORD, At.GROUND, -7.2, -13, -13.3, 0, t * 4 + 0.9 * s(t * 15) * (1 - fist), 0, 1).prop(EmoteProps.RECORD, At.GROUND, 7.2, -13, -13.3, 0, t * 4, 0, 1);
		});
		e("money", "Geldregen", 4, 0, FREE, 0, 20, (p, t) -> {
			double b = t * 5;
			float f = (float) (b % 1);
			p.l(-1.45, 0.38, 0).r(-1.65 + 0.35 * f, 0.55 - 0.75 * f, 0).torso(-0.06, -0.10, 0).head(-0.12, 0.1 * s(t * 2), 0.07 * s(t * 2.5));
			p.rau = 1.2f;
			p.prop(EmoteProps.STACK, At.LEFT, 0.6, 10.4, -1.2, PI / 2, 0, 0, 1);
			for (int i = 0; i < 14; i++) {
				double u = (t * 0.55 + i * 0.3719) % 1, a = i * 2.4, go = 4 + 14 * u;
				double x = -2 + Math.sin(a) * go * 0.9, z = -11 - Math.abs(Math.cos(a)) * go * 0.7, y = -20 - 22 * u + 44 * u * u;
				p.prop(EmoteProps.NOTE, At.GROUND, x + 1.5 * s(t * 4 + i), Math.min(-0.3, y), z, 0.7 * s(t * 5 + i), t * 2 + i, 0.7 * c(t * 4.3 + i), Math.min(1, u * 9) * Math.min(1, (1 - u) * 12));
			}
		});
	}

	// ------------------------------------------------------------ Ablauf

	/** Ein laufendes Emote. */
	public static final class Play {
		final Emote e;
		private long start;
		private long end;
		private float yaw, cap = 1;
		private double px, py, pz;
		private EmotePose from;
		private boolean menu, boom, launch;
		/** Partner-Emote: mit wem (Name) und ob ich mitmache (second) oder angefangen habe; null = wartet noch. */
		private String mate;
		private boolean second, sure;
		private int seed;
		private float yaw0, heard;
		/** Verschiebung in Blöcken, bis beide richtig zueinander stehen; nur gezeichnet. */
		private double sx, sy, sz;
		/** Wo der Mitmachende in der Welt gerade gezeichnet wird: immer beim Ersten. */
		private double tx, ty, tz;
		private boolean linked;
		/** Seit wann gelaufen wird (0 = noch gar nicht), zuletzt gedreht, Schritt und wie stark die Beine mitlaufen. */
		private long went, turned;
		private float amp, phase, step;

		private Play(Emote e, long start) {
			this.e = e;
			this.start = start;
		}

		private float time(long now) {
			return Math.max(0, (end > 0 ? Math.min(now, end) : now) - start) / 1000f;
		}

		private EmotePose pose(long now) {
			EmotePose p = new EmotePose();
			float t = time(now);
			if (mate != null) return duo(now, t);
			if (menu && e.len > 0) t %= e.len + 0.5f;
			e.move.at(p, length() > 0 ? Math.min(t, e.len) : t);
			if (e.walk == FREE) for (float[] l : new float[][]{p.rl, p.ll}) java.util.Arrays.fill(l, 0);
			if (menu) p.y = e.high > 20 && !e.id.equals("flip") && p.y > 2 ? 2 + 5 * (1 - (float) Math.exp(-(p.y - 2) / 60)) : p.y;
			else if (p.y > 0) p.y *= cap;
			if (end > 0) p.calm();
			if (from != null) p = EmotePose.mix(from, p, k((now - start) / 1000.0, 0, 0.3));
			return p;
		}

		/** Sekunden bis zum Ende, 0 = ohne Ende (auch beim Warten auf einen Partner). */
		private float length() {
			return Emotes.length(e, mate != null);
		}

		private EmotePose duo(long now, float t) {
			EmotePose a = new EmotePose(), b = new EmotePose(), p = second ? b : a;
			if (menu && e.len > 0) t = Duos.LEAD + (t - Duos.LEAD) % (e.len + 0.5f);
			float u = Math.max(0, t - Duos.LEAD);
			Duos.of(e.id).move().at(a, b, e.len > 0 ? Math.min(u, e.len) : u, seed);
			if (t < Duos.LEAD) {
				// erst aufeinander zu: der eine läuft her, der andere winkt ihn noch heran
				EmotePose w = new EmotePose();
				if (second) {
					float g = k(t, 0, 0.1) * (1 - k(t, 0.55, 0.75)) * (float) Math.min(1, Math.hypot(sx, sz)), q = s(t * 13);
					w.rleg(0.8 * q * g, 0, 0).lleg(-0.8 * q * g, 0, 0).r(-0.7 * q * g, 0, 0.05).l(0.7 * q * g, 0, 0.05).root(0, Math.abs(q) * g, 0);
				} else e.move.at(w, t + 10);
				p = EmotePose.mix(w, p, k(t, 0.45, Duos.LEAD));
			}
			if (end > 0) p.calm();
			if (from != null) p = EmotePose.mix(from, p, k((now - start) / 1000.0, 0, 0.3));
			return p;
		}

		private float yaw(long now) {
			return mate == null ? yaw : yaw0 + MathHelper.wrapDegrees(yaw - yaw0) * k((now - start) / 1000.0, 0, 0.45);
		}

		private double shift(long now) {
			// weit weg vom eigenen Platz nicht quer durch die Welt zurückrutschen
			if (end > 0 && far()) return 0;
			return k((now - start) / 1000.0, 0.05, 0.7) * (end > 0 ? 1 - k((now - end) / 1000.0, 0, 0.35) : 1);
		}

		private boolean far() {
			return Math.hypot(sx, sz) > 4;
		}

		/** Wie stark das Emote die normale Haltung ersetzt. */
		private float weight(long now) {
			if (menu) return 1;
			return (from != null ? 1 : k((now - start) / 1000.0, 0, 0.3)) * (end > 0 ? 1 - k((now - end) / 1000.0, 0, 0.3) : 1);
		}
	}

	private static final Map<Integer, Play> PLAYS = new HashMap<>();
	/** Zu jedem gezeichneten Spieler das Emote; in Menüs nur, wenn das Menü es selbst einträgt. */
	private static final Map<Object, Play> ON = Collections.synchronizedMap(new WeakHashMap<>());
	private static Perspective before, mineView;

	private Emotes() {
	}

	static long now() {
		return Util.getMeasuringTimeMs();
	}

	/** Figur in einem Menü dieses Emote vormachen lassen. */
	public static void preview(Object state, Emote e, double seconds) {
		preview(state, e, seconds, false);
	}

	/** Bei Partner-Emotes: second = der Spieler, der mitmacht. */
	public static void preview(Object state, Emote e, double seconds, boolean second) {
		if (e == null) return;
		boolean duo = duo(e);
		Play p = new Play(e, now() - (long) ((seconds + (duo ? Duos.LEAD : 0)) * 1000));
		if (duo) {
			p.mate = "";
			p.second = second;
			p.seed = 1;
		}
		p.menu = true;
		ON.put(state, p);
	}

	public static String mine() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Play p = mc.player == null ? null : PLAYS.get(mc.player.getId());
		return p == null || p.end > 0 ? "" : p.e.id;
	}

	static float length(Emote e, boolean joined) {
		return e.len <= 0 || Duos.of(e.id) != null && !joined ? 0 : e.len + (joined ? Duos.LEAD : 0);
	}

	private static Play my() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Play p = mc.player == null ? null : PLAYS.get(mc.player.getId());
		return p == null || p.end > 0 ? null : p;
	}

	/** Für die anderen: mit wem ich das Emote gerade mache ("" = mit keinem), ob ich mitmache, und der Zufall dazu. */
	public static String with() {
		Play p = my();
		return p == null || p.mate == null ? "" : p.mate;
	}

	public static boolean joined() {
		Play p = my();
		return p != null && p.second;
	}

	public static int seed() {
		Play p = my();
		return p == null ? 0 : p.seed;
	}

	/** Warte ich gerade darauf, dass jemand mitmacht? */
	public static Emote waiting() {
		Play p = my();
		return p != null && p.mate == null && duo(p.e) ? p.e : null;
	}

	static String name(AbstractClientPlayerEntity p) {
		return p.getGameProfile().name();
	}

	private static AbstractClientPlayerEntity player(MinecraftClient mc, String name) {
		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) if (name(p).equalsIgnoreCase(name)) return p;
		return null;
	}

	/** Wer in der Nähe gerade auf einen Partner wartet, am liebsten der, den ich anschaue. */
	public static AbstractClientPlayerEntity inviter() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Play my = my();
		if (mc.world == null || mc.player == null || !Config.on("emotes") || my != null && duo(my.e) || busy(mc.player)) return null;
		AbstractClientPlayerEntity best = null;
		double top = 0;
		Vec3d look = mc.player.getRotationVec(1);
		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			Online.Emo o = p == mc.player ? null : Online.emote(p);
			if (o == null || !o.with().isEmpty() || !duo(find(o.id())) || !near(mc.player, p) || !mc.player.canSee(p)) continue;
			Vec3d d = p.getEntityPos().subtract(mc.player.getEntityPos());
			double v = 2 + look.dotProduct(d.normalize()) - d.length() * 0.2;
			if (best == null || v > top) {
				best = p;
				top = v;
			}
		}
		return best;
	}

	/** Beim Laufen darf der Mitmachende ein Stück zurückbleiben, gezeichnet wird er trotzdem beim Ersten. */
	private static boolean together(Entity a, Entity b) {
		return a.squaredDistanceTo(b) < 32 * 32;
	}

	static boolean near(Entity a, Entity b) {
		return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ()) < 4.5 && Math.abs(a.getY() - b.getY()) < 1.3;
	}

	private static boolean busy(AbstractClientPlayerEntity p) {
		return p.isGliding() || p.isInSwimmingPose() || p.isSleeping() || p.hasVehicle() || !p.isAlive() || p.isSpectator();
	}

	/** Bei jemandem mitmachen. */
	public static void join(AbstractClientPlayerEntity other) {
		MinecraftClient mc = MinecraftClient.getInstance();
		Online.Emo o = other == null ? null : Online.emote(other);
		Emote e = o == null ? null : find(o.id());
		if (!duo(e) || mc.player == null) return;
		pair(mc.player, other, e, now(), true, (int) (Math.random() * 720));
		view(mc);
	}

	/** Zwei Spieler zusammenbringen: me bekommt das Emote, der Platz richtet sich nach dem, der angefangen hat. */
	private static Play pair(AbstractClientPlayerEntity me, AbstractClientPlayerEntity mate, Emote e, long start, boolean second, int seed) {
		Play old = PLAYS.get(me.getId()), p = begin(me, e, start);
		p.mate = name(mate);
		p.second = second;
		p.seed = seed;
		p.heard = 0;
		p.yaw0 = old != null && old.e.walk == STILL ? old.yaw(now()) : me.bodyYaw;
		double dx = mate.getX() - me.getX(), dz = mate.getZ() - me.getZ(), d = Math.hypot(dx, dz);
		if (d < 0.05) {
			// ineinander: der Erste schaut, wohin er eben geschaut hat
			double r = Math.toRadians(second ? mate.bodyYaw : me.bodyYaw);
			dx = (second ? 1 : -1) * Math.sin(r);
			dz = (second ? -1 : 1) * Math.cos(r);
			d = 1;
		}
		p.yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		if (second) {
			double g = Duos.of(e.id).dist() * 0.9375 / 16;
			p.sx = mate.getX() - dx / d * g - me.getX();
			p.sy = mate.getY() - me.getY();
			p.sz = mate.getZ() - dz / d * g - me.getZ();
		}
		return p;
	}

	/** Wie lange mein Emote schon läuft (ms). */
	public static long since() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Play p = mc.player == null ? null : PLAYS.get(mc.player.getId());
		return p == null ? 0 : now() - p.start;
	}

	public static void start(Emote e) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (e == null || mc.player == null || !Config.on("emotes")) return;
		if (mc.player.hasVehicle() || mc.player.isGliding() || mc.player.isSwimming() || mc.player.isSleeping() || mc.player.isSpectator()) return;
		begin(mc.player, e, now());
		view(mc);
		if (length(e, false) == 0) mc.player.sendMessage(net.minecraft.text.Text.literal(Lang.t("Linksklick beendet das Emote")), true);
		if (duo(e) && !Config.get().onlineCos) mc.player.sendMessage(net.minecraft.text.Text.literal(Lang.t("Damit jemand mitmachen kann, schalte bei den 3D-Modellen „Anderen zeigen“ ein")), true);
	}

	/** Kamera auf den Spieler drehen, solange das Emote läuft. */
	private static void view(MinecraftClient mc) {
		int cam = Config.get().emoCam;
		if (cam < 2 && before == null) {
			before = mc.options.getPerspective();
			mineView = cam == 0 ? Perspective.THIRD_PERSON_FRONT : Perspective.THIRD_PERSON_BACK;
			mc.options.setPerspective(mineView);
		}
	}

	public static void stop() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Play p = mc.player == null ? null : PLAYS.get(mc.player.getId());
		if (p != null && p.end == 0) p.end = now();
		if (before != null) {
			// hast du selbst F5 gedrückt, bleibt deine Ansicht
			if (mc.options.getPerspective() == mineView) mc.options.setPerspective(before);
			before = null;
		}
	}

	private static Play begin(AbstractClientPlayerEntity pl, Emote e, long start) {
		Play old = PLAYS.get(pl.getId()), p = new Play(e, start);
		long now = now();
		if (old != null) {
			EmotePose o = old.pose(now);
			float w = old.weight(now);
			p.from = (w < 1 ? EmotePose.mix(new EmotePose(), o, w) : o).calm();
			p.from.props.clear();
		}
		p.yaw = old != null && e.walk == STILL && old.e.walk == STILL ? old.yaw : pl.bodyYaw;
		p.px = pl.getX();
		p.py = pl.getY();
		p.pz = pl.getZ();
		if (e.high > 20) {
			// unter einer Decke nur so hoch fliegen, wie Platz ist
			Vec3d a = new Vec3d(pl.getX(), pl.getY() + 1.9, pl.getZ());
			var hit = pl.getEntityWorld().raycast(new RaycastContext(a, a.add(0, e.high / 16 + 1.5, 0), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, ShapeContext.absent()));
			if (hit.getType() != HitResult.Type.MISS) p.cap = (float) Math.max(0, Math.min(1, (hit.getPos().y - a.y - 0.2) * 16 / e.high));
		}
		PLAYS.put(pl.getId(), p);
		return p;
	}

	public static void tick(MinecraftClient mc) {
		if (mc.world == null || mc.player == null) {
			PLAYS.clear();
			before = null;
			return;
		}
		long now = now();
		boolean on = Config.on("emotes");
		Play my = PLAYS.get(mc.player.getId());
		if (my != null && my.end == 0 && (!on || ends(mc, my, now) || lonely(mc, my, now))) stop();
		if (my != null && my.end == 0 && my.mate == null && duo(my.e)) for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			// jemand macht bei mir mit
			Online.Emo o = p == mc.player ? null : Online.emote(p);
			if (o == null || !o.join() || !o.id().equals(my.e.id) || !o.with().equalsIgnoreCase(name(mc.player)) || Math.hypot(p.getX() - mc.player.getX(), p.getZ() - mc.player.getZ()) > 9 || now - o.at() > 4000) continue;
			pair(mc.player, p, my.e, o.at(), false, o.seed());
			break;
		}
		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			if (p == mc.player) continue;
			Play l = PLAYS.get(p.getId());
			Online.Emo o = on ? Online.emote(p) : null;
			Emote e = o == null ? null : find(o.id());
			if (e != null && duo(e) && duoTick(mc, p, l, e, o, now)) continue;
			float len = e == null ? 0 : length(e, false);
			if (len > 0 && now - o.at() > len * 1000) e = null;
			if (e == null || busy(p)) {
				if (l != null && l.end == 0) l.end = now;
			} else if (l == null || l.start != o.at()) begin(p, e, o.at()).from = l == null ? null : PLAYS.get(p.getId()).from;
		}
		PLAYS.entrySet().removeIf(x -> {
			Play p = x.getValue();
			Entity en = mc.world.getEntityById(x.getKey());
			return en == null || p.end > 0 && now - p.end > 320 && (x.getKey() == mc.player.getId() || !(en instanceof AbstractClientPlayerEntity q) || Online.emote(q) == null);
		});
		my = my();
		if (my != null) walked(mc, my, now);
		if (mc.isPaused()) return;
		for (var x : PLAYS.entrySet()) if (x.getValue().end == 0 && mc.world.getEntityById(x.getKey()) instanceof AbstractClientPlayerEntity p && !p.isInvisible()) effects(mc, p, x.getValue(), now);
	}

	/** Partner-Emote von anderen; false = er wartet noch, dann läuft es wie jedes andere. */
	private static boolean duoTick(MinecraftClient mc, AbstractClientPlayerEntity p, Play l, Emote e, Online.Emo o, long now) {
		Play my = my();
		boolean mine = my != null && my.mate != null && my.mate.equalsIgnoreCase(name(p)) && my.e == e;
		// ich mache bei ihm mit, seine Antwort ist nur noch unterwegs
		String with = o.with().isEmpty() && mine && my.second && !my.sure ? name(mc.player) : o.with();
		if (with.isEmpty()) return false;
		AbstractClientPlayerEntity q = player(mc, with);
		boolean second = q == mc.player && mine ? !my.second : o.join();
		// alle richten sich nach der Uhr von dem, der dazugekommen ist
		Online.Emo other = q == null || q == mc.player ? null : Online.emote(q);
		long at = q == mc.player && mine ? my.start : second || other == null || !other.join() || !other.id().equals(e.id) ? o.at() : other.at();
		// habe ich aufgehört, hört er bei mir sofort auf, auch wenn seine Nachricht noch unterwegs ist
		if (q == null || q == mc.player && !mine || busy(p) || !together(p, q) || now - at > 1000 * length(e, true) && e.len > 0) {
			if (l != null && l.end == 0) l.end = now;
			return true;
		}
		if (l != null && l.mate != null && l.e == e && l.second == second && l.mate.equalsIgnoreCase(with) && Math.abs(l.start - at) < 1500) return true;
		pair(p, q, e, at, second, second ? o.seed() : q == mc.player && mine ? my.seed : other != null ? other.seed() : o.seed());
		return true;
	}

	/** Ist mein Partner weg oder macht er etwas anderes? */
	private static boolean lonely(MinecraftClient mc, Play p, long now) {
		if (p.mate == null) return false;
		AbstractClientPlayerEntity q = player(mc, p.mate);
		if (q == null || q.isInvisible() || busy(q) || !together(mc.player, q)) return true;
		Online.Emo o = Online.emote(q);
		boolean with = o != null && o.id().equals(p.e.id) && o.with().equalsIgnoreCase(name(mc.player));
		if (with) p.sure = true;
		// am Ende hört jeder nach seiner eigenen Uhr auf
		if (p.sure) return !with && (p.length() == 0 || now - p.start < p.length() * 1000 - 1500);
		return now - p.start > 5000 || o != null && !o.with().isEmpty() && !with;
	}

	/** Mein Emote hört nur nach seiner Zeit, mit Linksklick oder dann auf, wenn die Haltung gar nicht mehr geht (Schwimmen, Reiten, Elytra, tot). */
	private static boolean ends(MinecraftClient mc, Play p, long now) {
		return p.length() > 0 && now - p.start > p.length() * 1000 || busy(mc.player) || mc.currentScreen == null && mc.options.attackKey.isPressed();
	}

	/** Linksklick im Spiel: Emote beenden. */
	public static void click() {
		if (my() != null) stop();
	}

	/** Ich laufe los: Ansicht von vorne nach hinten drehen; wer mitmacht und weit zurückbleibt, bekommt Bescheid. */
	private static void walked(MinecraftClient mc, Play p, long now) {
		var o = mc.options;
		if (p.went == 0 && mc.currentScreen == null && (o.forwardKey.isPressed() || o.backKey.isPressed() || o.leftKey.isPressed() || o.rightKey.isPressed())) p.went = now;
		if (p.went != 0 && before != null && mineView == Perspective.THIRD_PERSON_FRONT && o.getPerspective() == mineView) {
			mineView = Perspective.THIRD_PERSON_BACK;
			o.setPerspective(mineView);
			if (camFor == p) {
				camYaw += 180;
				camPitch = -camPitch;
			}
		}
		if (p.second && p.linked && Math.hypot(p.sx, p.sz) > 14) mc.player.sendMessage(net.minecraft.text.Text.literal(Lang.t("Lauf mit, sonst bleibst du zurück")), true);
	}

	/** Beim Laufen dreht sich der Körper weich in die Laufrichtung. */
	private static void steer(Play p, AbstractClientPlayerEntity pl, float td, long now) {
		float dt = Math.min(0.1f, (now - p.turned) / 1000f);
		p.turned = now;
		if (p.end > 0 || Math.hypot(pl.getX() - pl.lastX, pl.getZ() - pl.lastZ) < 0.02) return;
		if (p.went == 0 && Math.hypot(pl.getX() - p.px, pl.getZ() - p.pz) > 0.3) p.went = now;
		p.yaw += MathHelper.wrapDegrees(MathHelper.lerpAngleDegrees(td, pl.lastBodyYaw, pl.bodyYaw) - p.yaw) * (1 - (float) Math.exp(-dt * 9));
	}

	/** Ausrichten: wer angefangen hat, führt; wer mitmacht, hängt immer an ihm dran, auch beim Laufen und Springen. */
	private static void place(Play p, AbstractClientPlayerEntity e, float td) {
		long now = now();
		if (p.mate == null || !p.second) {
			steer(p, e, td, now);
			return;
		}
		AbstractClientPlayerEntity q = player(MinecraftClient.getInstance(), p.mate);
		Play l = q == null ? null : PLAYS.get(q.getId());
		if (p.end == 0 && l != null && l.mate != null && !l.second && l.e == p.e) {
			steer(l, q, td, now);
			Vec3d at = q.getLerpedPos(td);
			double a = Math.toRadians(l.yaw), g = Duos.of(p.e.id).dist() * 0.9375 / 16;
			p.tx = at.x - Math.sin(a) * g;
			p.ty = at.y;
			p.tz = at.z + Math.cos(a) * g;
			p.yaw = MathHelper.wrapDegrees(l.yaw + 180);
			p.amp = q.limbAnimator.getAmplitude(td);
			p.phase = q.limbAnimator.getAnimationProgress(td);
			p.linked = true;
			if (p.went == 0) p.went = l.went;
		}
		if (!p.linked) return;
		Vec3d me = e.getLerpedPos(td);
		p.sx = p.tx - me.x;
		p.sy = p.ty - me.y;
		p.sz = p.tz - me.z;
	}

	// ------------------------------------------------------------ Zeichnen

	/** Spieler in der Welt: Emote an den Zeichen-Zustand hängen; der Körper dreht sich nur beim Laufen, nicht beim Umschauen. */
	public static void world(Entity en, Object state, float td) {
		if (PLAYS.isEmpty() || !(state instanceof PlayerEntityRenderState ps) || en.isInvisible()) return;
		Play p = PLAYS.get(en.getId());
		if (p == null) return;
		ON.put(state, p);
		float w = p.weight(now());
		p.amp = ps.limbSwingAmplitude;
		p.phase = ps.limbSwingAnimationProgress;
		if (p.e.walk == STILL) {
			place(p, (AbstractClientPlayerEntity) en, td);
			float yaw = p.yaw(now()), head = MathHelper.wrapDegrees(ps.bodyYaw + ps.relativeHeadYaw - yaw);
			ps.bodyYaw = yaw + MathHelper.wrapDegrees(ps.bodyYaw - yaw) * (1 - w);
			ps.relativeHeadYaw += (Math.max(-65, Math.min(65, head)) - ps.relativeHeadYaw) * w;
			if (p.mate != null) {
				double g = p.shift(now());
				ps.x += p.sx * g;
				ps.y += p.sy * g;
				ps.z += p.sz * g;
			}
		}
		if (p.e.walk != FREE) ps.limbSwingAmplitude *= 1 - w;
	}

	public static boolean active(Object state) {
		return ON.containsKey(state);
	}

	/** Kennung vom laufenden Emote oder null. */
	static String current(Object state) {
		Play p = ON.get(state);
		return p == null ? null : p.e.id;
	}

	/** Wie stark die Beine beim Emote gerade normal laufen, und wie schnell (0 bis 1). */
	static float[] stride(Object state) {
		Play p = ON.get(state);
		return p == null || p.menu ? new float[2] : new float[]{p.step, Math.min(1, p.amp)};
	}

	/** Hoch oben fliegende Figuren dürfen nicht verschwinden, nur weil der echte Spieler nicht im Bild ist. */
	public static boolean visible(Entity en) {
		Play p = PLAYS.isEmpty() ? null : PLAYS.get(en.getId());
		return p != null && (p.e.high > 20 || p.mate != null);
	}

	/** Die ganze Figur verschieben und drehen; f = Größe der Figur. */
	public static void root(Object state, MatrixStack m) {
		Play p = ON.get(state);
		if (p == null) return;
		long now = now();
		EmotePose o = p.pose(now);
		root(m, o, p.weight(now));
	}

	private static void root(MatrixStack m, EmotePose o, float w) {
		float u = 0.9375f / 16;
		m.translate(o.x * u * w, o.y * u * w, -o.z * u * w);
		m.translate(0, 12 * u, 0);
		m.multiply(rot(o, w));
		m.translate(0, -12 * u, 0);
	}

	private static Quaternionf rot(EmotePose o, float w) {
		return new Quaternionf().rotationY(-o.ry * w).rotateX(-o.rp * w).rotateZ(-o.rr * w);
	}

	private static void limb(ModelPart m, Quaternionf q, float w) {
		Quaternionf a = new Quaternionf().rotationZYX(m.roll, m.yaw, m.pitch).slerp(q, w);
		Vector3f e = a.getEulerAnglesZYX(new Vector3f());
		m.pitch = e.x;
		m.yaw = e.y;
		m.roll = e.z;
	}

	private static Quaternionf local(float[] a, boolean right) {
		return new Quaternionf().rotationZYX(right ? a[2] : -a[2], right ? -a[1] : a[1], a[0]);
	}

	private static void origin(ModelPart m, Vector3f v, float w) {
		m.originX += (v.x - m.originX) * w;
		m.originY += (v.y - m.originY) * w;
		m.originZ += (v.z - m.originZ) * w;
	}

	/** Arme, Beine, Kopf und Oberkörper stellen; läuft nach der normalen Bewegung, auch für die Rüstung. */
	public static void pose(BipedEntityModel<?> m, Object state) {
		Play p = ON.get(state);
		if (p == null) return;
		long now = now();
		EmotePose o = p.pose(now);
		float w = p.weight(now);
		Quaternionf t = new Quaternionf().rotationZYX(-o.tr, o.ty, o.tp), none = new Quaternionf();
		Vector3f hip = new Vector3f(0, 12, 0);
		PlayerEntityRenderState ps = (PlayerEntityRenderState) state;
		float hy = o.hy, hp = o.hp;
		if (o.look && !p.menu) {
			hy += (float) Math.toRadians(ps.relativeHeadYaw);
			hp += (float) Math.toRadians(Math.max(-50, Math.min(50, ps.pitch)));
		}
		Vector3f neck = new Vector3f(0, -12, 0).rotate(t).add(hip);
		limb(m.head, new Quaternionf(t).rotateZ(-o.hr).rotateY(hy).rotateX(hp), w);
		origin(m.head, neck, w);
		limb(m.body, t, w);
		origin(m.body, neck, w);
		limb(m.rightArm, new Quaternionf(t).mul(local(o.ra, true)), w);
		origin(m.rightArm, new Vector3f(-5, -10 - o.rau, -o.raf).rotate(t).add(hip), w);
		limb(m.leftArm, new Quaternionf(t).mul(local(o.la, false)), w);
		origin(m.leftArm, new Vector3f(5, -10 - o.lau, -o.laf).rotate(t).add(hip), w);
		if (p.e.walk == FREE) return;
		// wer im Stehen tanzt oder winkt, läuft mit normalen Schritten; Sitzen, Liegen und Fliegen bleiben, wie sie sind
		float g = p.step = p.menu || p.e.walk != STILL ? 0 : Math.min(1, p.amp * 2.5f) * upright(o), step = c(p.phase * 0.6662) * 1.4f * p.amp;
		limb(m.rightLeg, none.set(local(o.rl, true)).slerp(new Quaternionf().rotationX(step), g), w);
		origin(m.rightLeg, new Vector3f(-1.9f, 12 - o.rlu * (1 - g), -o.rlf * (1 - g)), w);
		limb(m.leftLeg, local(o.ll, false).slerp(new Quaternionf().rotationX(-step), g), w);
		origin(m.leftLeg, new Vector3f(1.9f, 12 - o.llu * (1 - g), -o.llf * (1 - g)), w);
	}

	/** 1 = steht auf den Beinen, 0 = sitzt, liegt, kniet oder fliegt. */
	private static float upright(EmotePose o) {
		return (1 - k(Math.max(Math.abs(o.rl[0]), Math.abs(o.ll[0])), 0.9, 1.2)) * (1 - k(-o.y, 2, 4)) * (1 - k(o.y, 6, 10)) * (1 - k(Math.hypot(o.rp, o.rr), 0.4, 0.8));
	}

	/** Was der Zeichner für die Gegenstände braucht. */
	static EmotePose poseOf(Object state) {
		Play p = ON.get(state);
		if (p == null) return null;
		long now = now();
		EmotePose o = p.pose(now);
		float w = p.weight(now);
		return w >= 1 ? o : EmotePose.mix(new EmotePose(), o, w);
	}

	/** Vom Figuren-Raum zurück auf den Boden (die Drehung der ganzen Figur rückgängig machen). */
	static void ground(MatrixStack m, EmotePose o) {
		float u = 0.9375f / 16;
		m.translate(0, 1.501f, 0);
		m.scale(-1, -1, 1);
		// ab hier wie in root(), nur rückwärts und in der Größe der Figur
		float v = u / 0.9375f;
		m.translate(0, 12 * v, 0);
		m.multiply(rot(o, 1).conjugate());
		m.translate(0, -12 * v, 0);
		m.translate(-o.x * v, -o.y * v, o.z * v);
		m.scale(-1, -1, 1);
	}

	// ------------------------------------------------------------ Kamera

	private static float camYaw, camPitch;
	private static Play camFor;

	/** Zu zweit schaut die Kamera von der Seite auf beide, mit der Maus drehbar: {Drehung, Neigung, x, y, z} oder null. */
	private static double[] side(Entity e, Play p, Vec3d cam, float yaw, float pitch, float td) {
		long now = now();
		if (camFor != p) {
			camFor = p;
			camYaw = yaw;
			camPitch = pitch;
		}
		place(p, (AbstractClientPlayerEntity) e, td);
		if (p.end > 0 && p.far()) return null;
		float w = k((now - p.start) / 1000.0, 0, 0.7) * (p.end > 0 ? 1 - k((now - p.end) / 1000.0, 0, 0.3) : 1);
		if (w <= 0) return null;
		float turn = camYaw + MathHelper.wrapDegrees(p.yaw - 62 - camYaw) * w + MathHelper.wrapDegrees(yaw - camYaw), tilt = Math.max(-60, Math.min(80, camPitch + (14 - camPitch) * w + pitch - camPitch));
		// sobald gelaufen wird, geht die Kamera hinter euch, damit W auch nach vorne geht
		float back = p.went == 0 ? 0 : k((now - p.went) / 1000.0, 0, 0.8);
		turn += MathHelper.wrapDegrees(yaw - turn) * back;
		tilt += (pitch - tilt) * back;
		double g = Duos.of(p.e.id).dist() * 0.9375 / 16, a = Math.toRadians(p.yaw), far = 3.1 + g * 0.45;
		Vec3d mid = e.getLerpedPos(td).add(p.sx - Math.sin(a) * g / 2, p.sy + 1.15, p.sz + Math.cos(a) * g / 2), d = Vec3d.fromPolar(tilt, turn).multiply(-1);
		var hit = e.getEntityWorld().raycast(new RaycastContext(mid, mid.add(d.multiply(far + 0.2)), RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, e));
		if (hit.getType() != HitResult.Type.MISS) far = Math.max(0.6, hit.getPos().distanceTo(mid) - 0.2);
		Vec3d to = cam.lerp(mid.add(d.multiply(far)), w);
		return new double[]{turn, tilt, to.x, to.y, to.z};
	}

	/** Blick der Kamera nach oben zur fliegenden Figur: {Drehung, Neigung} oder null. */
	public static double[] camera(Entity e, Vec3d cam, float yaw, float pitch, float td) {
		Play p = PLAYS.isEmpty() || e == null ? null : PLAYS.get(e.getId());
		if (p != null && p.mate != null && Config.get().emoCam < 2) return side(e, p, cam, yaw, pitch, td);
		if (p == null || p.e.high < 60) return null;
		long now = now();
		float y = p.pose(now).y * p.weight(now) * 0.9375f / 16, w = k(y, 0.6, 4);
		if (w <= 0) return null;
		Vec3d d = e.getLerpedPos(td).add(0, y + 1, 0).subtract(cam);
		float ty = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), tp = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
		return new double[]{yaw + MathHelper.wrapDegrees(ty - yaw) * w, pitch + (tp - pitch) * w};
	}

	// ------------------------------------------------------------ Teilchen und Töne

	private static void puff(MinecraftClient mc, ParticleEffect e, double x, double y, double z, double vx, double vy, double vz) {
		mc.world.addParticleClient(e, true, true, x, y, z, vx, vy, vz);
	}

	private static double rnd(double r) {
		return (Math.random() * 2 - 1) * r;
	}

	private static void hits(MinecraftClient mc, Play p, float t, double x, double y, double z) {
		Duos.Duo d = Duos.of(p.e.id);
		float u = t - Duos.LEAD, old = p.heard;
		p.heard = u;
		if (u <= 0 || u - old > 0.5f) return;
		double a = Math.toRadians(p.yaw), g = d.dist() * 0.9375 / 32, hx = x - Math.sin(a) * g, hz = z + Math.cos(a) * g, hy = y + 1.45;
		for (Duos.Hit h : d.hits()) {
			boolean now = h.every() > 0 ? u >= h.at() && Math.floor((u - h.at()) / h.every()) > Math.floor((old - h.at()) / h.every()) : old < h.at() && u >= h.at();
			// beim Schwertkampf ist nach dem letzten Schlag Ruhe
			if (!now || p.e.id.equals("swords") && u > 5.3) continue;
			mc.world.playSoundClient(hx, hy, hz, h.sound(), SoundCategory.PLAYERS, 0.8f, h.pitch(), false);
			if (h.spark()) for (int i = 0; i < 7; i++) puff(mc, ParticleTypes.CRIT, hx, hy, hz, rnd(0.4), rnd(0.3) + 0.1, rnd(0.4));
		}
		if (p.e.id.equals("hug") && u > 0.9 && u < 3.6 && now() / 50 % 9 == 0) puff(mc, ParticleTypes.HEART, hx + rnd(0.4), y + 2.1, hz + rnd(0.4), 0, 0.05, 0);
		if ((p.e.id.equals("waltz") || p.e.id.equals("disco2") || p.e.id.equals("sync")) && now() / 50 % 8 == 0) puff(mc, ParticleTypes.NOTE, hx + rnd(0.8), y + 2.1 + rnd(0.2), hz + rnd(0.8), Math.random(), 0, 0);
	}

	private static void effects(MinecraftClient mc, AbstractClientPlayerEntity pl, Play p, long now) {
		if (!Config.get().emoFx || pl.squaredDistanceTo(mc.player) > 64 * 64) return;
		float t = p.time(now);
		double x = pl.getX(), y = pl.getY(), z = pl.getZ(), h = pl.getHeight();
		if (p.mate != null) {
			// Töne nur einmal je Paar, beim Ersten
			if (!p.second) hits(mc, p, t, x, y, z);
			return;
		}
		switch (p.e.id) {
			case "rocket" -> {
				double f = y + p.pose(now).y * 0.9375 / 16;
				if (t > 0.5 && t < 1.5) for (int i = 0; i < 3; i++) puff(mc, ParticleTypes.CAMPFIRE_COSY_SMOKE, x + rnd(0.3), y + 0.1, z + rnd(0.3), rnd(0.06), 0.01, rnd(0.06));
				if (t > 1.4 && !p.launch) {
					p.launch = true;
					mc.world.playSoundClient(x, y, z, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, SoundCategory.PLAYERS, 1f, 0.7f, false);
				}
				if (t > 1.4 && t < 4.5) for (int i = 0; i < 4; i++) {
					puff(mc, ParticleTypes.FLAME, x + rnd(0.18), f - 0.3, z + rnd(0.18), rnd(0.03), -0.25, rnd(0.03));
					puff(mc, i == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD, x + rnd(0.25), f - 0.8 - i * 0.3, z + rnd(0.25), rnd(0.05), -0.08, rnd(0.05));
				}
				if (t > 4.5 && !p.boom) {
					p.boom = true;
					for (int i = 0; i < 130; i++) {
						double a = Math.random() * Math.PI * 2, b = Math.acos(rnd(1)), v = 0.25 + Math.random() * 0.2;
						puff(mc, i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.FIREWORK, x, f + 1, z, Math.cos(a) * Math.sin(b) * v, Math.cos(b) * v, Math.sin(a) * Math.sin(b) * v);
					}
					mc.world.playSoundClient(x, y + 6, z, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, SoundCategory.PLAYERS, 1.2f, 1f, false);
				}
			}
			case "campfire" -> {
				if (now / 50 % 3 == 0) {
					double a = Math.toRadians(p.yaw), d = 1.2;
					puff(mc, ParticleTypes.SMOKE, x - Math.sin(a) * d + rnd(0.1), y + 0.6, z + Math.cos(a) * d + rnd(0.1), 0, 0.04, 0);
				}
			}
			case "tornado" -> {
				for (int i = 0; i < 2; i++) {
					double a = Math.random() * 6.28, r = 0.6 + Math.random() * 0.6;
					puff(mc, ParticleTypes.CLOUD, x + Math.cos(a) * r, y + Math.random() * h, z + Math.sin(a) * r, -Math.sin(a) * 0.15, 0.05, Math.cos(a) * 0.15);
				}
			}
			case "dj", "guitar", "disco", "griddy" -> {
				if (now / 50 % 7 == 0) puff(mc, ParticleTypes.NOTE, x + rnd(0.8), y + h + 0.2 + rnd(0.2), z + rnd(0.8), Math.random(), 0, 0);
			}
			case "meditate" -> {
				if (now / 50 % 3 == 0) puff(mc, ParticleTypes.ENCHANT, x + rnd(0.8), y + 1 + rnd(0.5), z + rnd(0.8), 0, 0.3, 0);
			}
			default -> {
			}
		}
	}
}
