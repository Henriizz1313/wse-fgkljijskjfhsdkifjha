package net.henrysmod;

import net.henrysmod.EmotePose.At;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Partner-Emotes: a hat angefangen, b macht mit. Beide stehen sich mit dist Pixeln Abstand gegenüber, jeder schaut nach vorne zum anderen;
 * root-z ist also immer „auf den anderen zu“. Gleiche Seiten liegen über Kreuz: a’s rechte Hand ist gegenüber von b’s linker.
 */
final class Duos {
	/** So lange laufen beide aufeinander zu, bevor es losgeht; überbrückt auch die Leitung. */
	static final float LEAD = 0.8f;

	interface Move {
		/** seed entscheidet bei Spielen, wer gewinnt; bei allen gleich. */
		void at(EmotePose a, EmotePose b, float t, int seed);
	}

	/** Ton oder Teilchen zu festen Zeiten; every > 0 = wiederholt sich. */
	record Hit(float at, float every, SoundEvent sound, float pitch, boolean spark) {}

	record Duo(float dist, Move move, Hit... hits) {}

	private static final Map<String, Duo> ALL = new HashMap<>();
	private static final float PI = (float) Math.PI;

	private Duos() {
	}

	static Duo of(String id) {
		return ALL.get(id);
	}

	private static float s(double a) {
		return Emotes.s(a);
	}

	private static float c(double a) {
		return Emotes.c(a);
	}

	private static float k(double t, double a, double b) {
		return Emotes.k(t, a, b);
	}

	private static float hold(double t, double a, double b, double f) {
		return Emotes.hold(t, a, b, f);
	}

	/** Kurzer Treffer: schnell hin, langsamer zurück. */
	private static float hit(double t, double at, double in, double out) {
		return k(t, at - in, at) * (1 - k(t, at + 0.05, at + out));
	}

	private static float mod(double a, double b) {
		return (float) (a - Math.floor(a / b) * b);
	}

	private static void both(EmotePose a, EmotePose b, Consumer<EmotePose> m) {
		m.accept(a);
		m.accept(b);
	}

	private static Hit clap(double at, double every) {
		return new Hit((float) at, (float) every, SoundEvents.ENTITY_PLAYER_ATTACK_WEAK, 1.7f, false);
	}

	private static Hit thud(double at, boolean spark) {
		return new Hit((float) at, 0, SoundEvents.ENTITY_PLAYER_ATTACK_STRONG, 1.1f, spark);
	}

	/** Einladende Haltung, solange noch keiner mitmacht. */
	private static final Emotes.Move HIGH = (p, t) -> p.r(-2.75 + 0.08 * s(t * 3), 0.1, 0.12 + 0.05 * s(t * 2.3)).l(0, 0, 0.12).torso(0.02 * s(t * 1.7), -0.1, 0).head(-0.05, 0.1 * s(t * 0.9), 0.05);
	private static final Emotes.Move HAND = (p, t) -> p.r(-1.15 + 0.06 * s(t * 2), 0.05, 0.05).l(0.05, 0, 0.12).torso(0.06 + 0.02 * s(t * 1.7), -0.12, 0).head(-0.02, 0.15 * s(t * 0.9), 0.06);
	private static final Emotes.Move CALL = (p, t) -> {
		float w = hold(mod(t, 3), 0.2, 2.2, 0.35), q = s(t * 9);
		p.r(-1.55 * w - 0.25 * w * q, 0.15 * w, 0.08).l(0, 0, 0.12).torso(0.03, -0.1 * w, 0.02 * s(t * 1.7)).head(0.06 * w * q, 0.2 * s(t * 0.9), 0);
	};

	private static void d(String id, String name, double len, int view, Emotes.Move wait, double dist, Move m, Hit... hits) {
		ALL.put(id, new Duo((float) dist, m, hits));
		Emotes.e(id, name, 5, len, 0, 0, view, wait);
	}

	static void load() {
		greetings();
		dances();
		games();
		fun();
	}

	// ------------------------------------------------------------ Begrüßungen

	private static void greetings() {
		d("highfive", "High Five", 2.2, 62, HIGH, 22, (a, b, t, n) -> both(a, b, p -> {
			float w = k(t, 0, 0.42) * (1 - k(t, 1.3, 1.9)), h = hit(t, 0.66, 0.15, 0.5), back = hold(t, 0.1, 0.62, 0.25);
			p.root(-2.5 * h, 1.2 * h, 3.6 * h - 0.8 * back).r((-2.95 + 0.62 * h) * w, 0.34 * h, 0.2 * w * (1 - h)).l(0.35 * back - 0.3 * h, 0, 0.15 + 0.2 * h);
			p.torso(0.10 * h - 0.08 * back, -0.28 * h + 0.25 * back, 0).head(-0.16 * w, 0, 0).rleg(0.25 * h, 0, 0).lleg(-0.25 * h, 0, 0);
		}), clap(0.66, 0), new Hit(0.66f, 0, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 1.5f, true));
		d("fistbump", "Faust-Check", 2.6, 62, HAND, 25, (a, b, t, n) -> both(a, b, p -> {
			float w = k(t, 0, 0.4) * (1 - k(t, 1.9, 2.4)), h = hit(t, 0.7, 0.14, 0.35), boom = hold(t, 0.95, 2.1, 0.3);
			p.root(-2.4 * w * (1 - boom), 0, 2.6 * h - 1.2 * boom).r((-1.15 - 0.42 * h - 1.0 * boom) * w, 0.28 * w * (1 - boom), 0.25 * boom + 0.05 * s(t * 34) * boom).l(0.2 * h, 0, 0.15);
			p.torso(0.06 * h - 0.10 * boom, -0.22 * h + 0.15 * boom, 0).head(-0.14 * boom, 0, 0.08 * boom);
		}), thud(0.7, true));
		d("handshake", "Handschlag", 3, 62, HAND, 22, (a, b, t, n) -> both(a, b, p -> {
			float w = hold(t, 0, 2.9, 0.45), q = s((t - 0.5) * 11) * hold(t, 0.5, 2.4, 0.3);
			p.root(-2.4 * w, 0, 2.2 * w).r((-1.16 + 0.17 * q) * w, 0.27 * w, 0).l(0.05, 0, 0.1).torso((0.10 + 0.02 * q) * w, -0.12 * w, 0).head((0.10 + 0.09 * q) * w, 0, 0);
		}), clap(0.45, 0));
		d("bro", "Bro-Handschlag", 4.8, 62, HAND, 24, (a, b, t, n) -> both(a, b, p -> {
			// Klatscher von innen, von außen, Faust, Brust an Brust, zeigen
			float i = hit(t, 0.5, 0.2, 0.3), o = hit(t, 1.05, 0.22, 0.3), f = hit(t, 1.7, 0.2, 0.35), ch = hit(t, 2.6, 0.28, 0.5), zeig = hold(t, 3.2, 4.7, 0.3), on = k(t, 0, 0.25) * (1 - k(t, 4.4, 4.8));
			p.root(-2.4 * (i + o + f) + 1.2 * ch, 1.5 * ch, 2.4 * (i + o + f) + 8.6 * ch - zeig);
			p.r(-0.75 * on - 0.5 * i - 0.5 * o - 0.8 * f + 0.1 * ch - 0.85 * zeig, 0.55 * on * (1 - ch - zeig) - 0.28 * o - 0.25 * i, 0.35 * ch).l(0.1 - 1.35 * ch - 1.55 * zeig, 0.5 * ch, 0.12);
			p.torso(0.06 + 0.08 * ch - 0.16 * zeig, -0.35 * i + 0.25 * o - 0.25 * f, 0).head(-0.06 * zeig + 0.1 * s(t * 9) * zeig, 0, 0.12 * zeig).lleg(-0.3 * ch, 0, 0).rleg(0.3 * ch, 0, 0);
		}), clap(0.5, 0), clap(1.05, 0), thud(1.7, true), thud(2.6, false));
		d("hug", "Umarmung", 4.2, 62, CALL, 24, (a, b, t, n) -> both(a, b, p -> {
			float o = k(t, 0, 0.5), h = hold(t, 0.35, 3.9, 0.5), q = s(t * 2.2);
			p.root(-2.3 * h, 0, 8.6 * h).turn(0, 0, 0.05 * q * h).r((-1.62 - 0.1 * s(t * 7) * h) * o * (1 - k(t, 3.6, 4.1)), 0.05 + 0.42 * h, 0.55 * o * (1 - h)).l(-1.12 * o * (1 - k(t, 3.6, 4.1)), 0.05 + 0.48 * h, 0.55 * o * (1 - h));
			p.torso(0.05 * h, 0, 0).head(0.12 * h, 0.15 * h, -0.30 * h).rleg(0.05 * h, 0, 0.03);
		}));
		d("toast", "Anstoßen", 4.6, 62, HAND, 25, (a, b, t, n) -> both(a, b, p -> {
			float on = k(t, 0, 0.35), h = hit(t, 0.9, 0.2, 0.35), sip = hold(t, 1.5, 3.4, 0.4), ah = hold(t, 3.4, 4.6, 0.3);
			p.root(-2.2 * h, 0, 2.2 * h).r((-1.05 - 0.55 * h - 1.05 * sip) * on, 0.10 + 0.20 * h + 0.42 * sip, 0).l(0.05, 0, 0.12).torso(0.05 * h - 0.12 * sip, -0.15 * h, 0).head(-0.34 * sip - 0.12 * ah, 0, 0.1 * s(t * 8) * ah);
			p.prop(EmoteProps.MUG, At.RIGHT, 0, 10.6, -1.2, 1.05 + 0.45 * h + 0.30 * sip, 0, 0, on);
		}), new Hit(0.9f, 0, SoundEvents.BLOCK_GLASS_PLACE, 1.5f, true));
	}

	// ------------------------------------------------------------ Tänze

	/** Das ganze Paar dreht sich um seine Mitte; z = zusätzlich aufeinander zu. */
	private static void orbit(EmotePose p, float dist, double w, double y, double z, double kipp) {
		float h = dist / 2, r = (float) (h - z);
		p.root(-Math.sin(w) * r, y, h - Math.cos(w) * r).turn(0, w, kipp);
	}

	private static void dances() {
		d("waltz", "Walzer", 0, 40, HAND, 14, (a, b, t, n) -> {
			double w = t * 1.15, q = t * 3.6;
			float up = Math.abs(s(q / 2)), in = k(t, 0, 0.5);
			both(a, b, p -> {
				boolean f = p == a;
				orbit(p, 14, w * in, 0.8 * up, 0, 0.05 * s(q / 2));
				p.rleg((f ? 0.32 : -0.32) * s(q), 0, 0.03).lleg((f ? -0.32 : 0.32) * s(q), 0, 0.03);
				p.torso(-0.03, 0, 0.03 * s(q / 2)).head(-0.06, f ? -0.3 : 0.35, 0.08);
			});
			// eine Hand am Rücken, die anderen beiden zur Seite gestreckt
			a.r(-1.12 * in, 0.42 * in, 0).l(-1.45 * in, -0.80 * in, 0.03);
			b.l(-1.50 * in, 0.25 * in, 0).r(-1.45 * in, -0.80 * in, 0.03);
		});
		d("disco2", "Discofox", 0, 40, HAND, 22, (a, b, t, n) -> {
			double m = mod(t, 4.4);
			float q = s(t * 2 * PI / 0.55), spin = hold(m, 2.0, 4.0, 0.35), turn = 4 * PI * k(m, 2.15, 3.85), in = 1 - spin;
			a.root(0, 0.5 * Math.abs(q), 1.4 * in + 2 * spin).torso(0.04, 0.10 * q * in, 0.05 * q).head(-0.1 * spin, 0, 0.06 * q);
			a.l(-1.25 - 0.1 * q * in + 1.1 * spin, 0.05, 0.25 * spin).r(-1.25 + 0.1 * q * in - 1.25 * spin, 0.05 + 0.3 * spin, 0);
			b.root(0, 0.5 * Math.abs(q), 1.4 * in + 5.5 * spin).turn(0, turn, 0).torso(0.02, 0.10 * q * in, -0.05 * q).head(-0.06, 0, -0.06 * q);
			b.r(-1.25 + 0.1 * q * in - 1.75 * spin, 0.05 + 0.25 * spin, 0).l(-1.25 - 0.1 * q * in + 0.9 * spin, 0.05, 0.6 * spin);
			a.rleg(0.3 * q, 0, 0.05).lleg(-0.3 * q, 0, 0.05);
			b.rleg(0.3 * q * in, 0, 0.05).lleg(-0.3 * q * in, 0, 0.05);
		});
		d("sync", "Doppel-Tanz", 0, 72, CALL, 24, (a, b, t, n) -> {
			double q = t * 2.1;
			float side = Emotes.snap(q * PI / 2), beat = Math.abs(s(q * PI)), in = k(t, 0, 0.5);
			int part = (int) (q / 8) % 2;
			both(a, b, p -> {
				// b tanzt spiegelverkehrt neben a
				float e = p == a ? 1 : -1, x = side * e;
				p.root(0, 1.3 * beat, 2.2 * side * e).turn(0, e * PI / 2 * in, 0).torso(0.08 * beat, 0.16 * x, 0.10 * x).head(0.12 * beat, -0.1 * x, -0.08 * x);
				float r = Math.max(0, x), l = Math.max(0, -x);
				if (part == 0) p.r(-0.5 - 2.2 * r, 0.25 * l, 0.15 + 0.2 * r).l(-0.5 - 2.2 * l, 0.25 * r, 0.15 + 0.2 * l);
				else p.r(-1.3 - 0.35 * s(q * 2 * PI), 0.55, 0.05).l(-1.3 + 0.35 * s(q * 2 * PI), 0.55, 0.05);
				p.rleg(-0.7 * l * beat, 0, 0.06 + 0.15 * r).lleg(-0.7 * r * beat, 0, 0.06 + 0.15 * l);
				p.rlu = 1.6f * l * beat;
				p.llu = 1.6f * r * beat;
			});
		});
		d("patty", "Klatschspiel", 0, 62, HIGH, 22, (a, b, t, n) -> both(a, b, p -> {
			double q = t * 3.1;
			// eigene Hände, rechts über Kreuz, eigene Hände, links über Kreuz, eigene Hände, beide
			float[] own = {-1.25f, 0.5f, 0}, go = {-1.62f, 0.27f, 0}, off = {-0.85f, 0.25f, 0.05f}, flat = {-1.66f, 0, 0};
			float[] r = Emotes.steps(new float[][]{own, go, own, off, own, flat}, q, 0.55), l = Emotes.steps(new float[][]{own, off, own, go, own, flat}, q, 0.55);
			float f = mod(q, 1), push = hit(f, 0.5, 0.35, 0.45) * (((int) q & 1) == 1 ? 1 : 0), side = (int) q % 6 == 1 ? -1 : (int) q % 6 == 3 ? 1 : 0;
			p.r(r[0], r[1], r[2]).l(l[0], l[1], l[2]).root(2.3 * side * push, 0.5 * push, 1.3 * push).torso(0.06, 0.16 * side * push, 0).head(0.05, 0, 0.07 * s(q * PI / 3));
		}), clap(0.18, 1 / 3.1));
	}

	// ------------------------------------------------------------ Spiele

	private static void games() {
		d("rps", "Schere, Stein, Papier", 5.4, 62, HAND, 40, (a, b, t, n) -> {
			int x = Math.floorMod(n, 3), y = Math.floorMod(n / 3, 3), win = Math.floorMod(x - y, 3);
			both(a, b, p -> {
				boolean me = p == a;
				int pick = me ? x : y;
				// 0 Stein, 1 Papier, 2 Schere: wer eins weiter ist, gewinnt
				boolean won = win == (me ? 1 : 2), tie = win == 0;
				float pump = t < 2.1f ? Math.abs(s(t * PI / 0.7)) * k(t, 0, 0.1) : 0, show = hold(t, 2.0, 3.6, 0.2), end = hold(t, 3.5, 5.4, 0.3), on = 1 - end;
				p.r(-0.95 * on - 0.65 * pump - 0.35 * show, 0.28 * on, 0).l(-1.0 * on, 0.55 * on, 0).torso(0.08 * on, 0, 0).head(0.14 * on, 0, 0);
				if (t > 2.0) p.prop(EmoteProps.RPS[pick], At.RIGHT, 0, 14.5, -0.5, 1.3, 0, 0, 1.15 * k(t, 2.05, 2.3) * (1 - k(t, 3.5, 3.7)));
				if (tie) p.r(-0.95 * on - 0.65 * pump - 0.35 * show - 0.5 * end, 0.28 * on, 0.9 * end).l(-1.0 * on - 0.5 * end, 0.55 * on, 0.9 * end).head(0.14 * on, 0, 0.22 * end);
				else if (won) {
					float j = Math.abs(s(t * 7)) * end;
					p.root(0, 5 * j, 0).r(-0.95 * on - 0.65 * pump - 0.35 * show - 2.8 * end, 0.28 * on, 0.3 * end).l(-1.0 * on - 2.8 * end, 0.55 * on, 0.3 * end).head(0.14 * on - 0.25 * end, 0, 0);
				} else p.torso(0.08 * on + 0.38 * end, 0, 0).head(0.14 * on + 0.5 * end, 0.25 * s(t * 5) * end, 0);
			});
		}, clap(0.7, 0), clap(1.4, 0), clap(2.1, 0), new Hit(3.6f, 0, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.4f, false));
		d("tug", "Tauziehen", 7, 70, CALL, 50, (a, b, t, n) -> {
			boolean first = (n & 1) == 0;
			float on = k(t, 0, 0.4), pull = (3.2f * s(t * 2.3) + 1.6f * s(t * 5.1)) * hold(t, 0.5, 5, 0.5), end = k(t, 4.9, 5.4), go = pull + (first ? 1 : -1) * 6 * k(t, 4.6, 5.2);
			both(a, b, p -> {
				float back = p == a ? go : -go, q = s(t * 9) * (1 - end);
				boolean won = (p == a) == first;
				p.root(0, -1.2 * on, -back).turn(-0.30 * on * (1 - end), 0, 0).r(-1.28 * on, 0.36, 0).l(-1.12 * on, 0.36, 0).head(0.2 * on, 0, 0.05 * q).rleg(0.5 * on + 0.06 * q, 0, 0.1).lleg(-0.35 * on - 0.06 * q, 0, 0.1);
				if (end > 0) {
					if (won) {
						float f = k(t, 5.0, 5.35), u = k(t, 5.7, 6.2);
						// der Gewinner plumpst auf den Po und jubelt
						p.root(0, -10 * f, -back - 3 * f).turn(-0.15 * (1 - u) * f, 0, 0).legs(-1.45 * f, 0, 0.2).r(-1.28 - 1.5 * u, 0.36 * (1 - u), 0.25 * u).l(-1.12 - 1.66 * u, 0.36 * (1 - u), 0.25 * u).head(-0.15 * u, 0, 0.1 * s(t * 9) * u);
					} else {
						float f = k(t, 4.95, 5.45);
						p.root(0, -9.6 * f, -back + 4 * f).turn(1.45 * f, 0, 0).arms(-1.28 - 1.6 * f, 0.36 * (1 - f), 0.15 * f).legs(0.05, 0, 0.12).head(-0.5 * f, 0, 0);
					}
				}
			});
			float drop = k(t, 5.0, 5.4);
			a.prop(EmoteProps.ROPE, At.GROUND, 0, -18.4 * (1 - drop) - 0.5, -25 + go, 0.02 * s(t * 6), 0, 0, on);
		}, new Hit(5.05f, 0, SoundEvents.ENTITY_PLAYER_BIG_FALL, 1, false), new Hit(5.7f, 0, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.4f, false));
		d("box", "Boxkampf", 7.4, 62, CALL, 24, (a, b, t, n) -> {
			// wer schlägt wann: {Zeit, Arm (1 rechts, -1 links)}; der letzte Schlag entscheidet
			float[][] pa = {{0.9f, 1}, {2.4f, -1}, {3.1f, 1}}, pb = {{1.6f, 1}, {3.8f, -1}};
			boolean first = (n & 1) == 0;
			both(a, b, p -> {
				boolean me = p == a, won = me == first;
				float r = 0, l = 0, ow = 0;
				for (float[] h : me ? pa : pb) {
					float v = hit(t, h[0], 0.12, 0.28);
					if (h[1] > 0) r += v;
					else l += v;
				}
				for (float[] h : me ? pb : pa) ow += hit(t, h[0] + 0.05, 0.08, 0.4);
				float up = won ? hit(t, 4.9, 0.16, 0.5) : 0, wind = won ? hold(t, 4.3, 4.85, 0.2) : 0, ko = won ? 0 : k(t, 4.9, 5.45), yes = won ? k(t, 5.5, 5.9) : 0, g = k(t, 0, 0.3) * (1 - ko) * (1 - yes);
				float hop = Math.abs(s(t * 7 + (me ? 0 : 1))) * g;
				p.root(1.2 * s(t * 2.1) * g, 0.9 * hop + 7 * s(Math.min(1, ko) * PI) - 9.8 * ko * k(t, 5.1, 5.45), 2.2 * (r + l + up) - 1.6 * ow - 9 * ko);
				p.turn(-1.5 * ko, 0, 0).torso((0.14 - 0.2 * ow + 0.3 * wind) * (1 - ko), (-0.45 * r + 0.45 * l + 0.4 * wind - 0.35 * up) * (1 - ko), 0);
				p.r((-1.95 + 0.38 * r + 1.35 * wind - 0.75 * up) * g - 2.7 * yes - 2.6 * ko, (0.55 - 0.3 * r) * g, 0.25 * yes + 0.4 * ko).l((-1.95 + 0.38 * l) * g - 2.7 * yes - 2.6 * ko, (0.55 - 0.3 * l) * g, 0.25 * yes + 0.4 * ko);
				p.head(0.10 * g - 0.45 * ow, 0.3 * ow * s(t * 20), 0.1 * s(t * 8) * yes).rleg(0.25 * g - 0.1 * ko, 0, 0.08).lleg(-0.25 * g, 0, 0.08);
				p.prop(EmoteProps.GLOVE, At.RIGHT, 0, 9.5, 0, 0, 0, 0, k(t, 0, 0.3)).prop(EmoteProps.GLOVE, At.LEFT, 0, 9.5, 0, 0, 0, 0, k(t, 0, 0.3));
				if (ko >= 1) for (int i = 0; i < 4; i++) p.prop(EmoteProps.STAR, At.HEAD, 5.5 * c(t * 4 + i * PI / 2), -4 + 5.5 * s(t * 4 + i * PI / 2), -7, 0, 0, t * 3, 0.8);
			});
		}, thud(0.95, false), thud(1.65, false), thud(2.45, false), thud(3.15, false), thud(3.85, false), new Hit(4.9f, 0, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, 0.8f, true), new Hit(5.5f, 0, SoundEvents.ENTITY_PLAYER_BIG_FALL, 1, false));
		d("swords", "Schwertkampf", 7, 62, CALL, 34, (a, b, t, n) -> both(a, b, p -> {
			float on = k(t, 0, 0.3), fin = k(t, 5.7, 6.1);
			double q = Math.max(0, Math.min(8, (t - 0.5) / 0.62));
			// oben, Mitte, unten, Seite: beide gleich, darum kreuzen sich die Klingen
			float[][] st = {{-1.9f, 0.10f, 0}, {-1.25f, 0.34f, 0}, {-0.75f, 0.30f, 0.15f}, {-1.55f, 0.38f, 0}, {-2.15f, 0.20f, 0}, {-1.0f, 0.36f, 0}, {-1.7f, 0.25f, 0}, {-1.25f, 0.34f, 0}};
			float[] h = Emotes.steps(st, q, 0.42);
			float f = mod(q, 1), lunge = t > 0.5 && t < 5.4 ? hit(f, 0.42, 0.34, 0.5) : 0, wind = t > 0.5 && t < 5.4 ? hold(f, 0.5, 1.0, 0.25) : 0;
			p.root(-1.5 * lunge, 0, 3.4 * lunge - 1.5 * wind).torso(0.10 * lunge, -0.3 * lunge + 0.25 * wind, 0).head(0.02, 0.1 * lunge, 0);
			p.r((h[0] - 0.45 * wind) * on * (1 - fin) - 2.9 * fin, h[1] * on * (1 - fin), h[2]).l(0.35 * on * (1 - fin), 0, 0.45 * on * (1 - fin) + 0.1).rleg(-0.45 * lunge, 0, 0.06).lleg(0.45 * lunge, 0, 0.06);
			p.prop(EmoteProps.SWORD, At.RIGHT, 0, 10, 0, 0.85 + 0.48 * fin, 0, 0, on);
		}), new Hit(0.76f, 0.62f, SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.6f, true));
		d("armwrestle", "Armdrücken", 7, 62, HAND, 28, (a, b, t, n) -> {
			boolean first = (n & 1) == 0;
			float o = (0.16f * s(t * 2.7) + 0.10f * s(t * 6.3)) * hold(t, 0.7, 4.8, 0.4) + (first ? 1 : -1) * 0.48f * k(t, 4.6, 5.1), on = k(t, 0, 0.4), end = k(t, 5.5, 5.9);
			both(a, b, p -> {
				float e = p == a ? o : -o, q = s(t * 23) * hold(t, 0.7, 5, 0.3);
				boolean won = (p == a) == first;
				p.root(-2.6 * on, -1, 0.5 * on).torso(0.40 * on * (1 - end), 0.08 * e, -0.10 * e).r(-1.72 * on * (1 - end) + 0.35 * Math.abs(e), (0.27 + e) * on * (1 - end), 0.01 * q).l(-1.05 * on * (1 - end), 0.1, 0.25 * on).head(-0.10 * on, 0.02 * q, 0.03 * q).legs(0.05, 0, 0.15 * on);
				if (won) p.r(-1.72 * on * (1 - end) + 0.35 * Math.abs(e) - 2.9 * end, (0.27 + e) * on * (1 - end), 0.1 * end).head(-0.10 * on - 0.15 * end, 0, 0.12 * s(t * 8) * end);
				else if (end > 0) p.torso(0.40 + 0.35 * end, 0, 0).arms(-0.6 * end, 0.3 * end, 0.1).head(0.55 * end, 0.1 * s(t * 4) * end, 0);
			});
			a.prop(EmoteProps.TABLE, At.GROUND, 0, 0, -14, 0, 0, 0, on);
		}, thud(5.05, true));
		d("catch", "Ball zuwerfen", 0, 70, CALL, 56, (a, b, t, n) -> {
			double q = mod(t, 2.8);
			boolean there = q < 1.4;
			double f = there ? q : q - 1.4;
			// 0 bis 0.35 ausholen, dann fliegt er, dann fangen
			float fly = (float) Math.max(0, Math.min(1, (f - 0.35) / 0.75)), wind = hold(f, 0, 0.42, 0.18), go = hit(f, 0.45, 0.12, 0.5), got = hit(f, 1.12, 0.15, 0.3);
			both(a, b, p -> {
				boolean wirft = (p == a) == there;
				float w = wirft ? wind : 0, g = wirft ? go : 0, c = wirft ? 0 : got, ready = k(t, 0, 0.3);
				p.root(0, 1.2 * g - 0.8 * c, 0.8 * g - 0.6 * c).arms((-1.2 - 0.55 * g + 0.25 * w + 0.15 * c) * ready, 0.34 * ready, 0).torso(-0.10 * w + 0.16 * g, 0, 0).head(-0.10 * (wirft ? 0 : fly * (1 - fly) * 4) - 0.1 * g, 0, 0).rleg(0.2, 0, 0.06).lleg(-0.2, 0, 0.06);
			});
			double z = 11.5 + (56 - 23) * (there ? fly : 1 - fly), y = 17.5 + 15 * 4 * fly * (1 - fly) + 1.5 * (fly == 0 ? go : 0);
			a.prop(EmoteProps.BASKETBALL, At.GROUND, 0, -y, -z, (there ? -1 : 1) * fly * 9, 0, 0, k(t, 0, 0.3));
		}, new Hit(0.45f, 1.4f, SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE, 1.3f, false));
	}

	// ------------------------------------------------------------ Quatsch

	private static void fun() {
		d("chestbump", "Brust-Check", 2.4, 62, CALL, 34, (a, b, t, n) -> both(a, b, p -> {
			float crouch = hold(t, 0.1, 0.6, 0.22), air = (float) Math.max(0, Math.sin(Math.max(0, Math.min(1, (t - 0.5) / 0.9)) * PI)), in = k(t, 0.45, 0.95), back = k(t, 0.97, 1.5), h = hit(t, 0.95, 0.2, 0.5);
			p.root(0, 9.5 * air - 1.5 * crouch, 15 * in * (1 - back) - 2 * crouch).turn(-0.12 * h, 0, 0).torso(0.25 * crouch - 0.22 * h, 0, 0).arms(0.5 * crouch + 0.2 * h, 0, 0.15 + 1.0 * h).head(-0.1 * h, 0, 0).legs(0.45 * air - 0.35 * crouch, 0, 0.08);
			p.rlu = p.llu = 1.5f * crouch;
		}), thud(0.95, true), new Hit(1.45f, 0, SoundEvents.ENTITY_PLAYER_SMALL_FALL, 1, false));
		d("seesaw", "Wippe", 0, 62, CALL, 48, (a, b, t, n) -> {
			float on = k(t, 0, 0.5), w = s(t * 2.4) * on, air = Math.max(0, Math.abs(w) - 0.8f) * 5;
			both(a, b, p -> {
				float h = p == a ? w : -w, pop = Math.max(0, h - 0.8f) * 9;
				p.root(0, (-1.4 + 5.6 * h + pop) * on, 0).turn(0.12 * h * on, 0, 0).legs((-1.05 - 0.35 * h) * on, 0, 0.32 * on).arms((-0.72 + 0.12 * h) * on, 0.12, 0).torso(-0.10 * h * on, 0, 0).head(-0.12 * h, 0, 0.1 * s(t * 2.4 + 1) * on);
			});
			a.prop(EmoteProps.PLANK, At.GROUND, 0, -9.2, -24, 0.232 * w, 0, 0, on).prop(EmoteProps.STAND, At.GROUND, 0, 0, -24, 0, 0, 0, on);
		});
		d("piggy", "Huckepack", 0, 30, CALL, 22, (a, b, t, n) -> {
			float go = k(t, 0, 0.55), on = k(t, 0.35, 0.8), q = s(t * 8.5) * on, hop = Math.abs(s(t * 8.5)) * on;
			a.root(0, 1.5 * hop, 0).torso(0.30 * on, 0, 0.04 * q).arms(0.55 * on, -0.1 * on, 0.20 * on).head(-0.2 * on, 0, 0).rleg(0.45 * q, 0, 0.04).lleg(-0.45 * q, 0, 0.04);
			// b läuft außen herum und springt auf den Rücken
			b.root(13 * s(go * PI), 5.2 * on + 1.5 * hop + 4 * s(on * PI), go * 29.5 - 3.4 * on + 0.1).turn(0.30 * on, PI * go, 0).arms(-1.62 * on, 0.20 * on, 0).legs(-1.28 * on, -0.42 * on, 0.1 * on).head(-0.28 * on, 0.3 * s(t * 1.3) * on, 0).torso(0.05 * on, 0, 0);
			if (on < 0.05) b.rleg(0.6 * s(t * 14) * (1 - on), 0, 0).lleg(-0.6 * s(t * 14) * (1 - on), 0, 0);
		});
		d("toss", "In die Luft werfen", 5.6, 30, CALL, 15, (a, b, t, n) -> {
			// drei Würfe, jeder höher
			float[][] w = {{1.0f, 0.7f, 12}, {2.1f, 0.8f, 18}, {3.3f, 1.1f, 32}};
			float y = 0, catcha = 0, lie = k(t, 0.2, 0.8) * (1 - k(t, 4.7, 5.2)), spin = 0;
			for (int i = 0; i < 3; i++) {
				float f = (t - w[i][0]) / w[i][1];
				if (f > 0 && f < 1) {
					y = w[i][2] * 4 * f * (1 - f);
					if (i == 2) spin = 2 * PI * k(f, 0.1, 0.9);
				}
				catcha += hit(t, w[i][0] - 0.08, 0.2, 0.2) + hit(t, w[i][0] + w[i][1] + 0.05, 0.1, 0.25);
			}
			float in = Math.min(1, y / 6);
			a.root(0, -1.6 * catcha, 0).arms((-1.42 - 0.75 * in + 0.20 * catcha) * lie, 0.05, 0).torso(-0.04 * lie + 0.1 * catcha, 0, 0).head(-0.45 * in, 0, 0).legs(0, 0, 0.14 * lie);
			a.rlu = a.llu = 1.6f * catcha;
			b.root(0, (11.5 + y - 2.2 * catcha) * lie, 6 * lie).turn(-1.5 * lie + spin, PI / 2 * lie, 0).arms(-0.3 * lie - 1.9 * in, 0, 0.25 * lie + 0.5 * in).legs(-0.15 * lie - 0.3 * in, 0, 0.15 * in).head(0.1 * lie, 0, 0);
		}, new Hit(1.0f, 0, SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE, 1, false), new Hit(2.1f, 0, SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE, 1.15f, false), new Hit(3.3f, 0, SoundEvents.ENTITY_PLAYER_ATTACK_NODAMAGE, 1.3f, true));
	}
}
