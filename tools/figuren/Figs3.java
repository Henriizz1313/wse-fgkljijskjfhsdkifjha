import net.henrysmod.FigMesh;

import java.util.Map;
import java.util.function.Supplier;

/** Lustige Figuren: Essen, Kostüme und Quatsch. */
final class Figs3 extends Figs2 {
	static void load3(Map<String, Supplier<Body>> l) {
		l.put("banane", Figs3::banane);
		l.put("ente", Figs3::ente);
		l.put("doener", Figs3::doener);
		l.put("hotdog", Figs3::hotdog);
		l.put("kaktus", Figs3::kaktus);
		l.put("klorolle", Figs3::klorolle);
		l.put("burger", Figs3::burger);
		l.put("dino", Figs3::dino);
		l.put("zwerg", Figs3::zwerg);
		l.put("huhn", Figs3::huhn);
		l.put("pommes", Figs3::pommes);
		l.put("donut", Figs3::donut);
		l.put("schneemann", Figs3::schneemann);
		l.put("gummibaer", Figs3::gummibaer);
		l.put("frosch", Figs3::frosch);
		l.put("ananas", Figs3::ananas);
		l.put("toast", Figs3::toast);
		l.put("avocado", Figs3::avocado);
		l.put("pinguin", Figs3::pinguin);
		l.put("einhorn", Figs3::einhorn);
	}

	private static final Mat WHITE = m(0xF8F8F4, PLASTIC), INK = m(0x0B0B10, CHROME), MOUTH = m(0x4A1218, SKIN), TONGUE = m(0xE8606C, SKIN), GLOVE = m(0xF4F4F0, CLOTH);

	// ------------------------------------------------------------ Bausteine
	static Part rumpf(Body b, double cell, double w, double y0, double y1, double z) {
		b.soft = false;
		return b.torso = b.part(FigMesh.BODY, FigMesh.RIGID, cell, -w, y0, -z, w, y1, z);
	}

	/** Dünne Arme und Beine mit Comic-Handschuhen und dicken Schuhen. */
	static void glieder(Body b, Mat arm, Mat hand, Mat leg, Mat shoe) {
		b.arm(arm, -.06, 1);
		b.hand(hand, .2);
		b.hand.add(.2, hand, torus('y', 5.95, 15.4, .45, .72, .28));
		b.leg(leg, -.12, .9);
		b.boot(shoe, WHITE, 3, .3);
	}

	/** Glubschaugen; der Blick geht leicht nach innen. */
	static void glotz(Part h, double w, double y, double z, double r) {
		h.add(.03, WHITE, mx(sph(w, y, z, r))).paint(INK, mx(sph(w - r * .18, y - r * .05, z + r, r * .58))).paint(WHITE, mx(sph(w - r * .02, y + r * .26, z + r * 1.05, r * .2)));
	}

	/** Offener, lachender Mund; z = Oberfläche an der Stelle. */
	static void lachen(Part h, double y, double z, double w, double k) {
		F maul = and(ell(0, y, z, w, k, .75), (a, c, d) -> c - y - .12 * a * a / w);
		h.cut(.08, MOUTH, maul).paint(TONGUE, and(grow(maul, .2), ell(0, y - k * .95, z - .4, w * .55, k * .55, 1.2)));
	}

	/** Sonnenbrille. */
	static void brille(Part h, double y, double z, double w, double side) {
		h.add(.05, INK, mx(rot(box(w, y, z, w * .82, .62, .22, .3), w, y, z, 0, 14, -4)), box(0, y + .25, z + .1, w * .5, .14, .14, .1)).add(.03, INK, mx(cap(w * 1.75, y + .2, z - .15, side, y + .15, -.2, .15, .13)));
	}

	static F zacken(double y, double amp, double n) {
		return (a, c, d) -> y + amp * Math.sin(Math.atan2(a, d) * n) - c;
	}

	// ------------------------------------------------------------ Essen
	static Body banane() {
		Body b = new Body();
		b.hat = .9;
		b.top = 36;
		Mat peel = m(0xF6CE2C, SKIN).tone((x, y, z) -> .93 + .12 * fbm(x * .8, y * .3, z * .8) - .45 * step(.66, .76, fbm(x * 1.2 + 4, y * .7, z * 1.2))), in = m(0xFFF2C4, SKIN), flesh = m(0xFFEFB8, SKIN), brown = m(0x5A3A1A, LEATHER);
		F kant = (x, y, z) -> .16 * Math.cos(Math.atan2(x, z) * 5);
		Part t = rumpf(b, .26, 5, 11, 28, 5);
		t.add(1.2, peel, tube(1.2, p(0, 15.4, .5, 3.1), p(0, 18, .1, 3.5), p(0, 22, -.3, 3.7), p(0, 28, -.3, 3.5))).bump(all(), 0, kant).cut(0, null, above(25.6));
		glieder(b, peel, GLOVE, peel, m(0xD8342C, PLASTIC));
		Part h = skull(b, .15, 4.2, 24.8, 41, -4.4, 6);
		h.add(1, peel, and(tube(1.6, p(0, 24, -.3, 3.55), p(0, 29.5, -.1, 3.15), p(0, 33.6, .8, 2.3), p(0, 36.8, 2.5, 1.2), p(0, 38.2, 3.6, .75)), above(25.5))).bump(all(), 0, (x, y, z) -> .6 * kant.d(x, y, z));
		h.add(.35, brown, cap(0, 38.2, 3.6, 0, 39.3, 4.4, .72, .6));
		glotz(h, 1.05, 31, 2.2, .98);
		lachen(h, 28.7, 2.95, 1.35, .9);
		h.add(.05, brown, mx(cap(.55, 32.55, 2.95, 1.6, 32.9, 2.2, .16, .1)));
		return b;
	}

	static Body doener() {
		Body b = new Body();
		b.hat = .95;
		b.top = 35;
		Mat brot = m(0xD9A45C, LEATHER).tone((x, y, z) -> .8 + .4 * fbm(x * .7, y * .7, z * .7)), foil = m(0xC8CCD4, CHROME), meat = m(0x8A4A26, LEATHER).tone((x, y, z) -> .6 + .8 * fbm(x * 1.6, y * 1.6, z * 1.6)), salat = m(0x6CB43A, SKIN).tone((x, y, z) -> .8 + .4 * fbm(x * 2, y * 2, z * 2)), tom = m(0xD8302A, CHROME), kraut = m(0x7A2C6A, SKIN), sauce = m(0xFBF6EA, PLASTIC), sesam = m(0xF6E6BC, BONE);
		Part t = rumpf(b, .26, 5, 11, 27.5, 4.6);
		t.add(.8, foil, ell(0, 15.6, 0, 3.7, 3.2, 3.0), ell(0, 20, 0, 3.9, 4.6, 3.1), ell(0, 24, 0, 4.1, 3, 3.0)).bump(all(), 0, (x, y, z) -> .55 * (Math.abs(fbm(x * .8, y * .8, z * .8) - .5) * 2 - .3)).paint(m(0xD02828, CLOTH), and(front(0), (x, y, z) -> Math.abs(y - 19.6) - 1.5)).paint(m(0xFFF4E0, CLOTH), and(front(0), (x, y, z) -> Math.abs(Math.abs(y - 19.6) - 1.05) - .15)).paint(m(0xFFF4E0, CLOTH), and(front(0), (x, y, z) -> Math.abs(y - 19.6) - .45, (x, y, z) -> .25 - Math.abs(Math.sin(x * 2.6))));
		glieder(b, brot, GLOVE, m(0x2A3A6A, CLOTH), m(0x26262C, PLASTIC));
		Part h = skull(b, .15, 5.4, 24, 37, -4, 4.4);
		// Fladenbrot-Tasche: zwei halbrunde Hälften, dazwischen die Füllung
		F rund = and((x, y, z) -> Math.hypot(x, (y - 31.4) * .82) - 4.5, below(32.2));
		h.add(.35, brot, grow(and(grow(rund, -.5), (x, y, z) -> Math.abs(z - 1.5 + .05 * x * x) - .45), .5), grow(and(grow(rund, -.5), (x, y, z) -> Math.abs(z + 1.5 - .04 * x * x) - .4), .5)).add(.2, brot, and(grow(rund, -.9), below(27.6), (x, y, z) -> Math.abs(z) - 1.6));
		for (int i = 0; i < 9; i++) {
			double x = -3.6 + i * .9;
			h.add(.15, i % 3 == 1 ? meat : i % 3 == 0 ? salat : meat, rot(ell(x, 32.3 + .5 * Math.sin(i * 2.1), .25 * Math.cos(i * 3), 1.0, 1.15, .95), x, 32, 0, i * 40, i * 23, i * 31));
		}
		h.add(.1, salat, and((x, y, z) -> Math.abs(z - 1.0 - .35 * Math.sin(x * 3.2)) - .2, (x, y, z) -> Math.hypot(x, (y - 31) * .9) - 4.2 - .25 * Math.sin(x * 5), above(31.6))).add(.08, tom, rot(cyl('z', -2.1, 33.1, .2, 1.05, .22, .15), -2.1, 33, 0, -20, 15, 0), rot(cyl('z', 2.2, 33.2, .1, 1.05, .22, .15), 2.2, 33, 0, -15, -18, 0)).add(.08, kraut, tube(.05, p(-.9, 33, .6, .2), p(-.3, 34.1, .7, .2), p(.5, 33.5, .9, .18)), tube(.05, p(.8, 33.2, -.6, .2), p(1.5, 34.2, -.5, .2), p(2.1, 33.6, -.8, .18)));
		h.add(.2, sauce, tube(.3, p(-3.1, 32.7, 1.5, .5), p(-1.2, 32.9, 2.1, .5), p(.6, 32.7, 2.2, .5), p(2.8, 32.8, 1.6, .45)), cap(-1.4, 32.5, 2.2, -1.5, 31.5, 2.35, .36, .3), cap(1.9, 32.6, 2.0, 2.0, 30.9, 2.2, .34, .32));
		for (int i = 0; i < 14; i++) h.add(.02, sesam, ell(-3.2 + i * 37 % 65 * .1, 27.9 + i * 53 % 40 * .09, 2.35 - .05 * Math.pow(-3.2 + i * 37 % 65 * .1, 2), .11, .19, .12));
		glotz(h, 1.15, 30.5, 2.1, .88);
		lachen(h, 28.6, 2.35, 1.3, .75);
		return b;
	}

	static Body hotdog() {
		Body b = new Body();
		b.hat = .95;
		b.top = 36.5;
		Mat wurst = m(0xC0502E, CHROME).tone((x, y, z) -> .85 + .25 * fbm(x * .6, y * .3, z * .6)), bun = m(0xE0A858, LEATHER).tone((x, y, z) -> .82 + .35 * fbm(x * .5, y * .4, z * .5)), krume = m(0xF8E6BE, LEATHER), senf = m(0xFAD02A, PLASTIC);
		F zick = (x, y, z) -> Math.hypot(x - 1.25 * Math.asin(Math.sin(y * 1.35)) * .8, z - 2.45) - .42;
		Part t = rumpf(b, .26, 6, 10.5, 26.5, 5);
		t.add(.3, bun, and(any(.8, mx(tube(1, p(2.3, 14, -.7, 1.9), p(2.5, 20, -.7, 2.2), p(2.5, 27, -.7, 2.2))), cap(0, 14, -1.6, 0, 27, -1.6, 2, 2.1)), below(26.2))).paint(krume, and(front(.2), mx((x, y, z) -> x - 2.5))).add(.05, wurst, cap(0, 13.2, .7, 0, 28, .7, 2.0, 2.05)).cut(0, null, above(26.2)).add(.1, senf, and(zick, between(16.6, 26))).add(.5, bun, and(ell(0, 13.9, .2, 3.7, 2.7, 3.2), below(16)));
		glieder(b, wurst, GLOVE, wurst, m(0xF2C22C, PLASTIC));
		Part h = skull(b, .15, 6, 24.5, 39, -4.6, 4);
		h.add(.3, bun, and(any(.8, mx(tube(1, p(2.5, 25, -.7, 2.2), p(2.45, 30, -.7, 2.15), p(2.2, 34, -.7, 1.7))), cap(0, 25, -1.6, 0, 34, -1.6, 2.1, 1.9)), above(25.2))).paint(krume, and(front(.2), mx((x, y, z) -> x - 2.5))).add(.05, wurst, cap(0, 24, .7, 0, 35.6, .7, 2.05, 2.0)).cut(0, null, below(25.1)).add(.1, senf, and(zick, between(33.3, 37)), and(zick, between(25, 27)));
		glotz(h, .85, 31.3, 2.0, .85);
		lachen(h, 29.2, 2.7, 1.1, .75);
		return b;
	}

	static Body burger() {
		Body b = new Body();
		b.hat = 1;
		b.top = 35.2;
		Mat bun = m(0xD8903E, LEATHER).tone((x, y, z) -> .82 + .3 * fbm(x * .5, y * .5, z * .5)), patty = m(0x5A2E1A, LEATHER).tone((x, y, z) -> .6 + .8 * fbm(x * 1.5, y * 1.5, z * 1.5)), cheese = m(0xFFB41E, PLASTIC), salat = m(0x74C03C, SKIN), tom = m(0xDA342C, CHROME), sesam = m(0xFBEFCB, BONE), red = m(0xC8242A, CLOTH), apron = m(0xF6F2E8, CLOTH), jeans = m(0x2C3E66, CLOTH);
		b.torso(red, .3, 1).bump(all(), 1, folds(.12, .5)).paint(jeans, below(17.2)).layer(.14, .05, apron, and(front(.3), (x, y, z) -> Math.abs(x) - 2.5, below(24.3))).layer(.14, .05, apron, mx(and((x, y, z) -> Math.abs(x - 1.9) - .35, above(24)))).add(.05, red, and(box(0, 20, 2.75, 1.2, .8, .3, .2)));
		b.skirt(apron, 17, 11.5, 3.5, .07, 0, .15, 6).cut(0, null, back(.4));
		b.arm(red, .26, 1).bump(all(), 0, folds(.12, .6)).cut(.1, null, below(19.6));
		b.arm.add(.1, bun, cap(5.5, 20, -.2, 5.95, 15, .5, .85, .7));
		b.hand(GLOVE, .18);
		b.leg(jeans, .25, 1).bump(all(), 0, folds(.13, .5));
		b.boot(m(0x2A2A30, LEATHER), WHITE, 3, .2);
		Part h = skull(b, .17, 5.6, 24.6, 36, -5.4, 5.6);
		h.add(.1, bun, cap(0, 24.8, -.2, 0, 27, -.2, 1.2, 1.2)).add(.1, bun, cyl('y', 0, 26.9, 0, 4.1, .85, .7)).add(.05, patty, cyl('y', 0, 28.2, 0, 4.35, .6, .4)).bump(between(27.7, 28.8), .1, (x, y, z) -> .25 * (noise(x * 1.7, y * 2, z * 1.7) - .5)).add(.03, cheese, and((x, y, z) -> Math.max(Math.abs(x + z), Math.abs(x - z)) - 5.9, (x, y, z) -> Math.abs(y - 28.95 + .09 * Math.pow(Math.max(0, Math.hypot(x, z) - 3.6), 2) * 2.2) - .17)).add(.03, tom, cyl('y', 0, 29.4, 0, 4.1, .24, .15)).add(.03, salat, and((x, y, z) -> Math.hypot(x, z) - 4.7 - .2 * Math.sin(Math.atan2(x, z) * 17), (x, y, z) -> Math.abs(y - 29.8 - .28 * Math.sin(Math.atan2(x, z) * 11) * step(2, 4.4, Math.hypot(x, z))) - .17));
		h.add(.05, bun, and(ell(0, 30.1, 0, 4.35, 4.3, 4.35), above(30.05)));
		for (int i = 0; i < 26; i++) {
			double a = i * 2.4, q = .35 + i * .035, x = Math.sin(q) * Math.sin(a), z = Math.sin(q) * Math.cos(a), y = Math.cos(q);
			if (z > .35 && y < .85) continue;
			h.add(.02, sesam, ell(x * 4.38, 30.1 + y * 4.33, z * 4.38, .16, .12, .24));
		}
		glotz(h, 1.35, 32.1, 3.2, 1.0);
		h.cut(.08, MOUTH, and(ell(0, 30.5, 4.2, 1.5, .3, .8)));
		return b;
	}

	static Body pommes() {
		Body b = new Body();
		b.hat = 1;
		b.top = 37;
		Mat red = m(0xD42228, PLASTIC), yel = m(0xFFD23A, PLASTIC), fry = m(0xF4C24A, LEATHER).tone((x, y, z) -> .88 + .22 * fbm(x, y, z));
		F box = (x, y, z) -> Math.max(Math.abs(x) - 2.5 - .11 * (y - 12), Math.abs(z) - 1.5 - .07 * (y - 12)) * .9;
		Part t = rumpf(b, .27, 5, 11, 26.2, 4);
		t.add(0, red, grow(and(grow(box, -.4), between(12.4, 30)), .4)).cut(0, null, above(25.2)).paint(yel, and(front(1), (x, y, z) -> Math.hypot(x, y - 18.4) - 1.7)).paint(red, and(front(1), (x, y, z) -> Math.abs(x) - 1.25, (x, y, z) -> Math.abs(Math.sin(x * 4.2)) - .5, between(17.3, 19.5)));
		t.paint(yel, mx(and(front(.8), (x, y, z) -> Math.abs(x - 1.95 - .11 * (y - 12)) - .22)));
		glieder(b, fry, GLOVE, fry, m(0xD42228, PLASTIC));
		Part h = skull(b, .17, 5.6, 24.4, 40, -4, 4.2);
		h.add(0, red, grow(and(grow(box, -.4), above(25.3), (x, y, z) -> y - (z > 0 ? 30.6 + .09 * x * x : 32.2 - .05 * x * x)), .4)).cut(.1, m(0x8A1418, PLASTIC), and(grow(box, -.75), above(29.5))).paint(yel, mx(and(front(.8), (x, y, z) -> Math.abs(x - 1.95 - .11 * (y - 12)) - .22)));
		for (int i = 0; i < 20; i++) {
			double x = -3.3 + i % 7 * 1.1, z = -1.5 + i / 7 * 1.35, hh = 34.2 + 3.2 * noise(i * 1.7, 3, 1) + (i / 7 == 0 ? .8 : 0) - .1 * x * x;
			h.add(.03, fry, rot(box(x, (hh + 28) / 2, z, .42, (hh - 28) / 2, .42, .1), x, 28, z, -6 + i * 31 % 13, i * 17 % 40, -x * 3.2));
		}
		glotz(h, 1.15, 29.2, 2.4, .85);
		lachen(h, 27, 2.75, 1.3, .8);
		return b;
	}

	static Body donut() {
		Body b = new Body();
		b.hat = 1;
		b.top = 35.5;
		Mat teig = m(0xD89A52, LEATHER).tone((x, y, z) -> .85 + .3 * fbm(x * .8, y * .8, z * .8)), glas = m(0xF47EB4, CHROME), blue = m(0x24386E, CLOTH).worn(.08, .6), dark = m(0x16182A, LEATHER), gold = m(0xE8B840, METAL);
		b.torso(blue, .32, 1).bump(all(), 1, folds(.1, .5)).paint(dark, and(front(.5), wide(.12))).add(.04, gold, cyl('z', 2.1, 23.4, 2.6, .62, .3, .1));
		b.torso.add(.1, dark, and(cap(0, 25.2, 2.1, 0, 20, 2.95, .25, .5)));
		b.belt(dark, gold, 17.2, .5);
		b.arm(blue, .28, 1).bump(all(), 0, folds(.12, .6)).paint(gold, and(between(22.2, 22.5), (x, y, z) -> 5.4 - x));
		b.hand(teig, .1);
		b.leg(blue, .28, 1).bump(all(), 0, folds(.13, .5)).paint(gold, (x, y, z) -> Math.max(3.25 - x, Math.abs(z) - .2));
		b.boot(dark, m(0x0A0A0E, RUBBER), 3.4, .18);
		Part h = skull(b, .16, 5, 24.6, 36.4, -2.8, 3.6);
		F ring = torus('z', 0, 30.7, 0, 2.95, 1.7);
		h.add(.4, teig, cap(0, 24.8, -.2, 0, 27, -.1, 1.1, 1.2)).add(.3, teig, ring).add(.06, glas, and(grow(ring, .17), (x, y, z) -> .15 + .28 * Math.sin(Math.atan2(x, y - 30.7) * 9) + .15 * Math.sin(Math.atan2(x, y - 30.7) * 5) - z));
		int[] col = {0xFFE04A, 0x52D0F0, 0xFFFFFF, 0x7CE06A, 0xA86CF0};
		for (int i = 0; i < 40; i++) {
			double a = i * 2.39996, q = 2.1 + i * 7 % 17 * .1, x = Math.sin(a) * q, y = 30.7 + Math.cos(a) * q, d = q - 2.95, z = Math.sqrt(Math.max(.1, 1.87 * 1.87 - d * d));
			if (Math.abs(Math.abs(x) - 1.5) < 1.2 && y > 31.5 && y < 34) continue;
			h.add(.02, m(col[i % 5], PLASTIC), cap(x - .2 * Math.cos(i), y - .2 * Math.sin(i), z, x + .2 * Math.cos(i), y + .2 * Math.sin(i), z, .11, .11));
		}
		glotz(h, 1.55, 32.9, 1.55, .9);
		// Polizeimütze
		h.add(.1, blue, and(ell(0, 35.2, -.1, 2.9, 1.1, 2.6), above(34.7))).add(.03, dark, cyl('y', 0, 34.6, -.1, 2.1, .4, .1), rot(ell(0, 34.4, 2.1, 1.6, .14, 1.1), 0, 34.4, 1.5, 14, 0, 0)).add(.03, gold, cyl('z', 0, 35.3, 2.35, .5, .3, .1));
		return b;
	}

	static Body toast() {
		Body b = new Body();
		b.hat = .95;
		b.top = 34.6;
		Mat rinde = m(0xA8642C, LEATHER), brot = m(0xF2D49A, LEATHER).tone((x, y, z) -> .86 + .25 * fbm(x * 1.6, y * 1.6, z * 1.6) - .12 * step(.62, .68, noise(x * 3, y * 3, z * 3))), butter = m(0xFFE670, PLASTIC), jam = m(0xC01C34, CHROME), shirt = m(0x3E9AC8, CLOTH), hose = m(0x3A3A44, CLOTH);
		b.torso(shirt, .3, .98).bump(all(), 1, folds(.13, .5)).paint(WHITE, (x, y, z) -> .3 - Math.abs(Math.sin(y * 1.3))).paint(hose, below(17));
		b.belt(m(0x6A3A1C, LEATHER), m(0xD8B050, METAL), 17.2, .45);
		b.arm(shirt, .25, 1).paint(WHITE, (x, y, z) -> .3 - Math.abs(Math.sin(y * 1.3))).cut(.1, null, below(20.4)).add(.1, brot, cap(5.5, 20.6, -.2, 5.95, 15, .5, .85, .7));
		b.hand(brot, .1);
		b.leg(hose, .25, 1).bump(all(), 0, folds(.13, .5));
		b.boot(m(0xE0503A, LEATHER), WHITE, 2.6, .25);
		Part h = skull(b, .15, 5, 24.6, 37, -2.6, 3.6);
		F form = any(.5, box(0, 29.3, 0, 3.0, 3.0, 9, .5), mx(ell(1.7, 32.4, 0, 2.1, 1.75, 9)));
		h.add(.2, rinde, cap(0, 24.8, -.1, 0, 27, -.1, 1.0, 1.0)).add(.1, rinde, grow(and(grow(form, -.1), (x, y, z) -> Math.abs(z) - .85), .25)).add(.04, brot, and(grow(form, -.32), (x, y, z) -> Math.abs(z) - 1.24));
		h.add(.08, jam, and(any(.5, ell(.1, 32.6, 1.3, 2.4, 1.1, .3), mx(cap(1.6, 32.2, 1.3, 1.8, 30.9, 1.3, .5, .42)), cap(-.3, 32, 1.3, -.4, 31.6, 1.3, .5, .4)), front(.9))).add(.06, butter, rot(box(.2, 33, 1.7, .8, .6, .3, .12), .2, 33, 1.7, 0, 0, 14));
		glotz(h, 1.1, 30.1, 1.15, .82);
		lachen(h, 28.2, 1.3, 1.25, .8);
		return b;
	}

	static Body avocado() {
		Body b = new Body();
		b.hat = .9;
		b.top = 34;
		Mat skin = m(0x2E4A20, LEATHER).tone((x, y, z) -> .75 + .6 * noise(x * 2.2, y * 2.2, z * 2.2)), rim = m(0x8CC04A, SKIN), flesh = m(0xE9EE96, SKIN), kern = m(0x7A4420, CHROME).tone((x, y, z) -> .8 + .4 * fbm(x * .8, y * .5, z * .8));
		F birne = tube(2.5, p(0, 16.6, 0, 4.5), p(0, 22, 0, 3.9), p(0, 28, 0, 2.7), p(0, 31.2, 0, 2.3));
		F halb = (x, y, z) -> birne.d(x, y, z * 1.15 + (z > 0 ? .4 : 0));
		for (int i = 0; i < 2; i++) {
			Part q = i == 0 ? rumpf(b, .25, 5.2, 11, 26.4, 5) : skull(b, .16, 4, 24.8, 34.6, -3.6, 3.6);
			F cut = i == 0 ? below(25.6) : above(25.5);
			q.add(0, skin, and(halb, cut)).cut(.1, rim, front(1.5)).paint(flesh, and(front(1.1), grow(halb, .55)));
			if (i == 0) q.cut(.1, m(0xC8D070, SKIN), sph(0, 17.6, 1.9, 2.25)).add(.03, kern, ell(0, 17.6, 1.5, 2.0, 2.1, 1.9));
			else {
				glotz(q, .95, 30.3, 1.3, .82);
				lachen(q, 28.3, 1.5, 1.1, .75);
				q.add(.1, m(0x6A4A24, LEATHER), cap(0, 33.2, 0, .3, 34.4, 0, .35, .28)).paint(m(0xF2A89A, SKIN), mx(ell(1.75, 29.1, 1.5, .4, .28, .5)));
			}
		}
		glieder(b, skin, GLOVE, skin, m(0xE8E4D4, PLASTIC));
		return b;
	}

	static Body ananas() {
		Body b = new Body();
		b.hat = .95;
		b.top = 34;
		Mat gelb = m(0xE8A82A, LEATHER).tone((x, y, z) -> .85 + .3 * fbm(x * .7, y * .7, z * .7)), braun = m(0x8A5A1C, LEATHER), blatt = m(0x3E9A3A, SKIN).tone((x, y, z) -> .7 + .5 * noise(x * 2, y * .6, z * 2)), blatt2 = m(0x2A7A34, SKIN), stroh = m(0xD8BC62, FUR);
		F raute = (x, y, z) -> {
			double a = Math.atan2(x, z) * 3.2, v = y * .85;
			return Math.min(Math.abs(Math.sin(a + v)), Math.abs(Math.sin(a - v)));
		};
		F oval = ell(0, 23.4, 0, 4.4, 10.6, 3.9);
		for (int i = 0; i < 2; i++) {
			Part q = i == 0 ? rumpf(b, .24, 6, 11.6, 26, 5.6) : skull(b, .15, 6, 24.6, 42.6, -5.6, 5.6);
			q.add(0, gelb, and(oval, i == 0 ? below(25.6) : above(25.5))).bump(all(), 0, (x, y, z) -> .34 * Math.min(.6, raute.d(x, y, z)) - .1).paint(braun, (x, y, z) -> raute.d(x, y, z) - .13).add(.03, braun, (x, y, z) -> {
				double a = Math.atan2(x, z) * 3.2, v = y * .85, s = Math.abs(Math.sin(a + v)), t = Math.abs(Math.sin(a - v));
				return Math.max(Math.abs(oval.d(x, y, z)) - .3, .985 - Math.min(s, t));
			});
		}
		Part h = b.head;
		h.paint(gelb, and(ell(0, 28.9, 3.4, 1.7, 1.3, 1.5)));
		for (int r = 0; r < 4; r++) for (int i = 0; i < 7 - r; i++) {
			double a = Math.PI * 2 * (i + r * .5) / (7 - r), out = 3.9 - r * 1.15, up = 36.4 + r * 1.55, sx = Math.sin(a), cz = Math.cos(a);
			h.add(.06, (i + r) % 2 == 0 ? blatt : blatt2, tube(.3, p(sx * .9, 32.6, cz * .9, .6), p(sx * (out * .55 + .5), 34.6 + r * .9, cz * (out * .55 + .5), .55), p(sx * (out + .6), up, cz * (out + .6), .06)));
		}
		brille(h, 30.9, 3.25, 1.25, 3.3);
		lachen(h, 28.6, 3.45, 1.3, .75);
		b.skirt(stroh, 16.6, 9.4, 4.0, .07, 0, .35, 11).bump(all(), 0, (x, y, z) -> .16 * Math.sin(Math.atan2(x, z) * 34)).cut(0, null, not(zacken(10.2, .5, 23)));
		// Blumenkette
		int[] c = {0xF05A8C, 0xFFFFFF, 0xFFD23A, 0xF0783A};
		for (int i = 0; i < 16; i++) {
			double a = Math.PI * 2 * i / 16, x = Math.sin(a) * 4.45, z = Math.cos(a) * 3.95, y = 23.8 - 1.6 * Math.max(0, Math.cos(a));
			b.torso.add(.05, m(c[i % 4], CLOTH), sph(x, y, z, .95));
		}
		glieder(b, gelb, GLOVE, gelb, m(0x3A9AD8, PLASTIC));
		return b;
	}

	// ------------------------------------------------------------ Tiere und Kostüme
	static Body ente() {
		Body b = new Body();
		b.hat = .95;
		b.top = 34;
		Mat gelb = m(0xFFD21E, CHROME), gel2 = m(0xFFD21E, PLASTIC), or = m(0xF57A18, PLASTIC), ring = m(0xE83A4A, CHROME);
		Part t = rumpf(b, .27, 7.4, 10.6, 27.4, 7.4);
		t.hi[2] = 6.6;
		t.add(1.6, gel2, ell(0, 18.2, .2, 4.5, 5.2, 4.3), ell(0, 23.4, .2, 3.6, 3.6, 3.1)).add(1.2, gel2, tube(1, p(0, 16.5, -3.2, 2.0), p(0, 17.8, -5.3, 1.2), p(0, 19.8, -6.5, .25)));
		// Schwimmreifen
		F reif = torus('y', 0, 15.6, .1, 4.7, 1.35);
		t.add(.05, ring, reif).paint(WHITE, and(grow(reif, .1), (x, y, z) -> -Math.sin(Math.atan2(x, z) * 4)));
		b.arm(gel2, .24, 1.02);
		Part f = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .19, 4, 10.6, -2, 8, 17, 3.2).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		f.add(.5, gel2, cap(5.95, 16, .4, 5.95, 14, .6, .9, .9)).add(.4, gel2, cap(5.95, 14, 0, 5.9, 12.2, -.2, .6, .45), cap(5.95, 14, .6, 5.9, 11.8, .7, .6, .45), cap(5.95, 14, 1.2, 5.9, 12.2, 1.6, .6, .45));
		b.leg(or, -.2, .85);
		flosse(b, or);
		Part h = skull(b, .15, 3.8, 24.6, 35, -3.8, 6.4);
		h.add(1, gel2, sph(0, 29.9, -.1, 3.3), cap(0, 25, 0, 0, 27, 0, 2.4, 2.5)).add(.4, gel2, tube(.3, p(0, 32.8, -.6, .5), p(0, 34, -1.3, .35), p(0, 34.3, -2.1, .08)));
		h.add(.25, or, and(ell(0, 28.9, 3.4, 1.75, .62, 2.4), above(28.8)), rot(ell(0, 28.4, 3.1, 1.45, .36, 2.0), 0, 28.4, 2, 9, 0, 0)).cut(.05, MOUTH, and((x, y, z) -> Math.abs(y - 28.65 + .1 * (z - 3)) - .1, front(3), wide(1.55)));
		brille(h, 31, 2.85, 1.3, 3.2);
		return b;
	}

	/** Platte Schwimmfüße. */
	static void flosse(Body b, Mat m) {
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .2, -.3, -.8, -2, 5, 3.6, 5.2).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.6, m, cap(2.2, 3.4, -.3, 2.2, .9, -.2, .75, .8)).add(.5, m, tube(.3, p(2.2, .6, 0, .7), p(.95, .3, 4, .4)), tube(.3, p(2.2, .6, 0, .7), p(2.3, .3, 4.5, .4)), tube(.3, p(2.2, .6, 0, .7), p(3.7, .3, 4, .4)), (x, y, z) -> Math.max(Math.abs(y - .25) - .2, Math.max(Math.abs(x - 2.3) - .25 - z * .33, Math.max(-z, z - 3.7)))).cut(0, null, below(0));
	}

	static Body huhn() {
		Body b = new Body();
		b.hat = .8;
		b.top = 34;
		Mat wh = m(0xF6F2EA, FUR), red = m(0xD8262C, SKIN), or = m(0xF0A020, PLASTIC), tail = m(0xE4DCCC, FUR);
		F fe = (x, y, z) -> {
			double v = y * .95, r = Math.floor(v), f = v - r;
			return .26 * (1 - f) * (.5 + .5 * Math.abs(Math.cos(Math.atan2(x, z) * 6 + (r % 2) * 1.57))) - .08;
		};
		Part t = rumpf(b, .27, 5.4, 10.6, 27.6, 8);
		t.hi[2] = 5.6;
		t.add(1.6, wh, ell(0, 18, .3, 4.5, 5.2, 4.3), ell(0, 23.5, .3, 3.3, 3.6, 2.9)).bump(all(), 0, fe);
		for (int i = -2; i <= 2; i++) t.add(.12, i % 2 == 0 ? wh : tail, rot(ell(0, 21.4, -4.6, 1.15, 4.2 - Math.abs(i) * .5, .55), 0, 17.4, -4, -24, 0, i * 27));
		b.arm(wh, .3, 1.02).bump(all(), 0, (x, y, z) -> .7 * fe.d(x, y, z));
		Part f = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .19, 4, 9.8, -2.4, 8, 17, 3.6).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		f.add(.4, wh, cap(5.95, 16.2, .4, 5.95, 14, .5, 1.05, 1)).add(.25, wh, cap(5.95, 14, -.1, 5.9, 11.6, -.8, .65, .3), cap(5.95, 14, .5, 5.9, 10.8, .5, .65, .3), cap(5.95, 14, 1.1, 5.9, 11.6, 1.9, .65, .3));
		b.leg(wh, .2, .95).bump(above(9), .5, fe).paint(or, below(8.6)).bump(below(8.6), .2, (x, y, z) -> -.55 + .06 * Math.sin(y * 6));
		Part q = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .2, -.3, -.8, -3.4, 5, 3.6, 5).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		q.add(.3, or, cap(2.2, 3.4, -.3, 2.2, .7, -.1, .55, .6), tube(.2, p(2.2, .6, 0, .55), p(.9, .35, 3.6, .25)), tube(.2, p(2.2, .6, 0, .55), p(2.3, .35, 4.2, .25)), tube(.2, p(2.2, .6, 0, .55), p(3.7, .35, 3.6, .25)), tube(.2, p(2.2, .6, 0, .5), p(2.2, .35, -2.6, .2))).cut(0, null, below(0));
		Part h = skull(b, .14, 3, 24.6, 36.4, -3.6, 5.6);
		h.add(1, wh, ell(0, 30.3, 0, 2.3, 2.6, 2.4), cap(0, 25, .1, 0, 28, 0, 2.5, 2.0)).bump(all(), 0, (x, y, z) -> .5 * fe.d(x, y, z));
		h.add(.25, red, and(wide(.42), any(.3, sph(0, 33.1, 1.4, .95), sph(0, 33.9, .1, 1.15), sph(0, 33.3, -1.4, 1.0)))).add(.2, red, mx(ell(.42, 27.6, 2.75, .45, 1.0, .42))).add(.15, or, tube(.2, p(0, 29.5, 1.9, .85), p(0, 29.3, 3.2, .6), p(0, 28.9, 4.5, .06))).cut(.03, MOUTH, and((x, y, z) -> Math.abs(y - 29.2 + .12 * (z - 2)) - .06, front(2.2), wide(1)));
		glotz(h, 1.15, 31, 1.5, .95);
		return b;
	}

	static Body dino() {
		Body b = new Body();
		b.hat = 1;
		b.top = 38.6;
		Mat haut = m(0xA8642E, RUBBER).tone((x, y, z) -> .86 + .22 * fbm(x * .5, y * .5, z * .5) - .22 * step(.1, .5, Math.sin(y * 1.1 + Math.sin(x)) * step(.5, -2, z))), bauch = m(0xE2BE8A, RUBBER), fenster = m(0x14202E, CHROME), zahn = m(0xFAF6E8, PLASTIC), kralle = m(0x2A2420, PLASTIC), naht = m(0x6A3A18, RUBBER);
		Part t = rumpf(b, .29, 5.6, 10.4, 28, 5.4);
		F bau = and(front(.6), (x, y, z) -> Math.abs(x) - 2.7);
		t.add(1.8, haut, ell(0, 17.6, 0, 4.9, 5.0, 4.5), ell(0, 23.6, 0, 3.9, 4.0, 3.5)).paint(bauch, bau).bump(bau, .2, (x, y, z) -> -.16 * Math.pow(Math.abs(Math.cos(y * 1.5)), 8)).bump(all(), 1, (x, y, z) -> .14 * (fbm(x * .9, y * .5, z * .9) - .5)).paint(naht, and(wide(.1), back(0)));
		schweif(b, haut, null, 0, false, p(0, 16, -2.4, 3.2), p(0, 11.4, -5.4, 2.5), p(0, 7.6, -8.4, 1.6), p(0, 6.4, -11.6, .5)).lo[0] = -3.6;
		b.parts.get(b.parts.size() - 1).hi[0] = 3.6;
		// winzige Ärmchen
		Part a = b.arm = b.part(FigMesh.ARM, FigMesh.BEND, .22, 2.4, 16, -2.4, 7.4, 27, 6).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> step(22.6, 21, y));
		a.add(.6, haut, cap(4.2, 24.2, .6, 5.1, 21.4, 1.2, 1.2, .85), cap(5.1, 21.4, 1.2, 5.1, 19.4, 2.2, .8, .55)).add(.1, kralle, cap(4.8, 19.4, 2.4, 4.6, 18, 2.9, .28, .05), cap(5.4, 19.4, 2.4, 5.5, 18, 2.9, .28, .05));
		b.leg(haut, .55, 1.1).bump(all(), 1, folds(.14, .5));
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .22, -.3, -.8, -3, 5, 4.6, 5.4).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.7, haut, cap(2.3, 4.2, -.2, 2.3, 1.5, .2, 1.5, 1.6), ell(2.3, .8, 1.5, 1.8, 1.0, 2.4)).cut(0, null, below(0));
		for (int i = -1; i <= 1; i++) f.add(.1, kralle, cap(2.3 + i * 1.05, .6, 3.3 - Math.abs(i) * .5, 2.3 + i * 1.1, .25, 4.7 - Math.abs(i) * .6, .42, .05));
		Part h = skull(b, .18, 4, 24.4, 40, -4.4, 8);
		h.add(1.4, haut, cap(0, 25, 0, 0, 33, -.2, 3.3, 2.7), ell(0, 36, .6, 2.9, 2.6, 3.2), cap(0, 35.6, 2, 0, 35.3, 5.4, 2.1, 1.7)).paint(bauch, and(below(34), front(.8), (x, y, z) -> Math.abs(x) - 2.2)).cut(.15, m(0x8A2A30, RUBBER), rot(box(0, 34.3, 5, 3, .5, 3.4, .3), 0, 34.3, 2, 8, 0, 0)).add(.5, haut, tube(.5, p(0, 33.0, 1.5, 1.5), p(0, 32.3, 5.2, 1.15)));
		for (int i = 0; i < 6; i++) h.add(.03, zahn, mx(cap(1.55 - (i == 5 ? .9 : 0), 34.9, 3 + i * .72 - (i == 5 ? .1 : 0), 1.5 - (i == 5 ? .9 : 0), 34.15, 3 + i * .72 - (i == 5 ? .1 : 0), .26, .04)));
		// Guckloch mit dem Menschen dahinter
		h.cut(.1, naht, ell(0, 29.2, 3.1, 1.9, 1.35, .7)).add(.03, fenster, ell(0, 29.2, 2.1, 1.7, 1.15, .8)).paint(WHITE, mx(ell(.62, 29.35, 2.9, .34, .26, .4))).paint(INK, mx(ell(.6, 29.35, 2.95, .14, .16, .4)));
		glotz(h, 1.9, 37.3, 1.9, .85);
		h.cut(.08, naht, mx(sph(.7, 36.4, 6.9, .25)));
		for (int i = 0; i < 5; i++) h.add(.15, naht, cap(0, 37.6 - i * 2.4, -2.1 - .15 * i, 0, 38.3 - i * 2.4, -3.4 - .1 * i, .6, .08));
		return b;
	}

	static Body frosch() {
		Body b = new Body();
		b.hat = .9;
		b.top = 34.6;
		Mat gr = m(0x58B83A, SKIN).tone((x, y, z) -> .88 + .25 * fbm(x * .5, y * .5, z * .5)), hell = m(0xE4F0A0, SKIN), gold = m(0xF2C038, METAL), red = m(0xB41C2C, CLOTH), wh = m(0xF6F2EA, FUR), gem = m(0x3A9AF0, CHROME);
		Part t = rumpf(b, .27, 5, 11, 27.2, 4.8);
		t.add(1.5, gr, ell(0, 18, .2, 4.2, 4.6, 3.8), ell(0, 23.4, 0, 3.8, 3.4, 2.9)).paint(hell, and(front(.6), (x, y, z) -> Math.abs(x) - 2.7)).add(.4, wh, and(torus('y', 0, 25.2, 0, 2.9, 1.0))).bump(above(24.1), .3, hair(1)).paint(INK, and(above(24), (x, y, z) -> .88 - Math.abs(Math.sin(Math.atan2(x, z) * 7)) * 1.0 + .2 * Math.abs(y - 25.2)));
		b.cape(red, m(0xE8C060, CLOTH), 25.4, 20, 3.2, -3.0);
		b.arm(gr, .05, 1);
		Part f = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .18, 4, 9.6, -2.4, 8, 16.6, 3.8).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		f.add(.4, gr, cap(5.95, 15.8, .4, 5.95, 14, .5, .8, .8));
		for (int i = -1; i <= 1; i++) f.add(.15, gr, cap(5.95, 14, .5 + i * .5, 5.9, 11.8, .5 + i * 1.5, .34, .26), sph(5.9, 11.6, .5 + i * 1.55, .48));
		b.leg(gr, .1, 1);
		flosse(b, gr);
		Part h = skull(b, .15, 4.8, 24.6, 37.6, -3.8, 4.6);
		h.add(1, gr, ell(0, 29, .2, 4.0, 2.9, 3.3), cap(0, 25, 0, 0, 27, 0, 2.3, 2.6)).add(.5, gr, mx(sph(2.0, 32, .8, 1.45))).paint(hell, and(below(28.2), front(.4))).cut(.06, MOUTH, and((x, y, z) -> Math.abs(y - 28.2 - .045 * x * x) - .1, front(.6), wide(3.3))).cut(.05, INK, mx(sph(.45, 29.9, 3.45, .15))).paint(m(0xF0907C, SKIN), mx(ell(2.9, 29, 2.2, .6, .4, 1)));
		h.add(.03, m(0xF8E060, EYE), mx(sph(2.1, 32.2, 1.45, 1.05))).paint(INK, mx(ell(2.1, 32.2, 2.5, .62, .36, .5)));
		krone(h, gold, gem, 33.1, .0, 1.75);
		return b;
	}

	static void krone(Part h, Mat gold, Mat gem, double y, double z0, double r) {
		F ring = (x, c, z) -> Math.abs(Math.hypot(x, z - z0) - r - .07 * (c - y)) - .2;
		h.add(.05, gold, and(ring, (x, c, z) -> Math.max(y - .6 - c, c - y - .55 - 1.25 * Math.pow(Math.abs(Math.cos(Math.atan2(x, z - z0) * 2.5)), 1.5))));
		for (int i = 0; i < 5; i++) {
			double a = Math.PI * 2 * i / 5;
			h.add(.05, gold, sph(Math.sin(a) * (r + .15), y + 1.95, z0 + Math.cos(a) * (r + .15), .3)).add(.03, gem, sph(Math.sin(a) * (r + .12), y + .2, z0 + Math.cos(a) * (r + .12), .3));
		}
	}

	static Body gummibaer() {
		Body b = new Body();
		b.hat = .95;
		b.top = 34;
		Mat g = m(0xEE1E3A, PLASTIC).tone((x, y, z) -> .9 + .2 * fbm(x * .3, y * .3, z * .3));
		Part t = rumpf(b, .27, 5, 11, 27.4, 5);
		t.add(1.8, g, ell(0, 18, .3, 4.3, 4.8, 3.9), ell(0, 23.3, 0, 3.7, 3.6, 3.1)).add(.5, g, ell(0, 18.2, 2.6, 2.7, 3.1, 2.1));
		b.soft = true;
		b.arm(g, .42, 1);
		Part f = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .2, 3.8, 11, -2, 8.2, 17.4, 3.4).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		f.add(.8, g, ell(5.95, 14, .6, 1.45, 1.8, 1.5));
		b.leg(g, .5, 1);
		Part q = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .22, -.2, -.8, -2.6, 4.8, 4.6, 4.4).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		q.add(.8, g, cap(2.2, 4, -.2, 2.2, 1.6, 0, 1.4, 1.5), ell(2.2, 1.1, 1.2, 1.65, 1.3, 2.1)).cut(.2, null, below(0));
		Part h = skull(b, .15, 4.6, 24.6, 35.4, -3.8, 4.8);
		h.add(1, g, ell(0, 29.7, 0, 3.3, 3.1, 3.0), cap(0, 25, 0, 0, 27, 0, 2.3, 2.5)).add(.5, g, mx(sph(2.5, 32.6, -.1, 1.25)), ell(0, 28.9, 2.5, 1.5, 1.1, 1.2)).cut(.3, null, mx(sph(2.55, 32.7, 1.15, .6))).add(.15, g, ell(0, 29.5, 3.7, .5, .36, .35)).cut(.1, m(0x7A0A1A, CHROME), mx(sph(1.25, 30.7, 2.85, .36)), and((x, y, z) -> Math.abs(y - 28.35 - .22 * x * x) - .09, front(2.4), wide(.95)));
		return b;
	}

	static Body pinguin() {
		Body b = new Body();
		b.hat = .9;
		b.top = 33;
		Mat bl = m(0x22262E, FUR), wh = m(0xF6F6F2, FUR), or = m(0xF59A1E, PLASTIC), red = m(0xD0222E, CLOTH), gold = m(0xF4C84A, FUR);
		Part t = rumpf(b, .27, 5, 10, 27.4, 5);
		t.add(1.6, bl, ell(0, 17.6, .1, 4.5, 5.4, 4.0), ell(0, 23.4, 0, 3.7, 3.6, 3.0)).paint(wh, and(front(.3), ell(0, 18, 3, 3.3, 6.8, 4))).add(.5, bl, cap(0, 13.4, -3, 0, 11.6, -4.6, 1.1, .3));
		t.add(.1, red, mx(rot(ell(1.15, 25.1, 3.0, 1.05, .75, .4), 1.1, 25, 3, 0, 0, 8)), sph(0, 25.1, 3.15, .45));
		Part a = b.arm = b.part(FigMesh.ARM, FigMesh.BEND, .24, 2, 10.6, -3, 8.6, 27, 3).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> step(20.4, 18.4, y));
		a.add(.8, bl, tube(.8, p(4.4, 24.4, 0, 1.5), p(5.4, 20, 0, 1.55), p(6, 15.5, .3, 1.35), p(6.1, 12, .4, .5))).cut(.3, null, (x, y, z) -> x - 3.9 - (25 - y) * .145).paint(wh, (x, y, z) -> x - 4.5 - (25 - y) * .145);
		b.leg(bl, .3, 1).bump(below(7), .5, (x, y, z) -> -.2);
		flosse(b, or);
		Part h = skull(b, .15, 3.6, 24.6, 34.6, -3.6, 5.6);
		h.add(1, bl, ell(0, 29.7, 0, 2.95, 3.0, 2.85), cap(0, 25, 0, 0, 27, 0, 2.4, 2.5)).paint(wh, mx(ell(1.15, 29.6, 2.4, 1.35, 1.9, 1.6))).add(.15, or, tube(.2, p(0, 29.1, 2.3, .8), p(0, 28.9, 3.6, .5), p(0, 28.6, 4.7, .06))).cut(.03, MOUTH, and((x, y, z) -> Math.abs(y - 28.85 + .1 * (z - 3)) - .06, front(2.6), wide(1))).add(.1, gold, mx(tube(.15, p(.7, 31.8, 2.2, .24), p(2, 32.5, 1.3, .22), p(3.0, 33.0, -.1, .05))), mx(tube(.15, p(.8, 31.6, 2.2, .24), p(2.3, 31.8, 1.2, .2), p(3.3, 31.8, -.2, .05))));
		glotz(h, 1.05, 30.3, 1.95, .82);
		return b;
	}

	static Body schneemann() {
		Body b = new Body();
		b.hat = .95;
		b.top = 37.5;
		Mat sn = m(0xF2F6FC, CLOTH).tone((x, y, z) -> .93 + .1 * fbm(x, y, z)), kohle = m(0x1A1A20, RUBBER), karotte = m(0xF07A1E, SKIN).tone((x, y, z) -> .88 + .2 * Math.abs(Math.sin(z * 4))), ast = m(0x5A3A20, LEATHER).tone((x, y, z) -> .7 + .6 * fbm(x * 2, y * .6, z * 2)), schal = m(0xC8242E, CLOTH), gruen = m(0x2E8A40, CLOTH), hut = m(0x1E1E26, CLOTH);
		F rau = (x, y, z) -> .22 * (fbm(x * 1.1, y * 1.1, z * 1.1) - .5);
		Part t = rumpf(b, .27, 5.6, 8.6, 27.6, 5.6);
		t.add(.5, sn, sph(0, 14, 0, 4.9), sph(0, 21.6, 0, 3.9)).bump(all(), 0, rau);
		for (int i = 0; i < 3; i++) t.add(.05, kohle, sph(0, 23.4 - i * 2.2 - (i == 2 ? 1 : 0), 3.45 + (i == 1 ? .4 : i == 2 ? .0 : 0), .5));
		t.add(.1, schal, torus('y', 0, 25.3, 0, 2.5, .8)).paint(gruen, and(above(24.4), (x, y, z) -> .55 - Math.abs(Math.sin(Math.atan2(x, z) * 5)))).add(.1, schal, tube(.2, p(1.5, 25, 2.6, .7), p(1.9, 22.5, 3.9, .7), p(2.0, 20.2, 4.1, .72))).paint(gruen, and(front(3), (x, y, z) -> 1.2 - x, (x, y, z) -> .55 - Math.abs(Math.sin(y * 1.9)), between(19, 24.2)));
		Part a = b.arm = b.part(FigMesh.ARM, FigMesh.BEND, .17, 2.4, 9.6, -2.4, 8.6, 26.4, 3.6).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> step(20.4, 18.4, y));
		a.add(.2, ast, tube(.2, p(3, 23.6, 0, .55), p(5.3, 20.4, 0, .5), p(5.9, 15, .4, .42)), tube(.2, p(5.9, 15, .4, .4), p(5.9, 12.6, 1.6, .3), p(5.7, 11.4, 1.9, .1)), tube(.2, p(5.9, 15, .4, .4), p(6.4, 12.2, .4, .3), p(6.5, 11, .3, .1)), tube(.2, p(5.9, 15, .4, .4), p(5.6, 12.8, -.7, .28), p(5.6, 11.8, -1.2, .1)), tube(.2, p(5.6, 18, .1, .35), p(7, 17, .5, .22), p(7.6, 17.4, .8, .06)));
		b.leg(sn, .5, 1).bump(all(), 0, rau);
		b.boot(kohle, kohle, 3.4, .35);
		Part h = skull(b, .15, 4.6, 25, 39, -4.4, 7);
		h.add(.5, sn, sph(0, 29.3, 0, 3.15)).bump(all(), 0, rau).add(.05, karotte, tube(.2, p(0, 29.2, 2.8, .65), p(.1, 29.1, 4.6, .42), p(0, 28.9, 6.3, .05))).add(.05, kohle, mx(sph(1.1, 30.3, 2.7, .48)));
		for (int i = -2; i <= 2; i++) h.add(.04, kohle, sph(i * .68, 27.6 + .14 * i * i, Math.sqrt(9.6 - i * i * .46 - 2.6 + .45 * Math.abs(i)), .27));
		h.add(.1, hut, cyl('y', 0, 31.9, 0, 4.1, .28, .2), cyl('y', 0, 34.4, 0, 2.6, 2.7, .3)).add(.04, schal, and(cyl('y', 0, 32.8, 0, 2.75, .65, .1))).add(.05, gruen, mx(rot(ell(.75, 33, 2.8, .85, .36, .2), .2, 33, 2.8, 0, 0, 24))).add(.03, m(0xE02830, CHROME), sph(0, 33, 2.95, .32));
		return b;
	}

	static Body zwerg() {
		Body b = new Body();
		b.hat = .8;
		b.top = 41;
		Mat blue = m(0x2C5CB0, CLOTH).worn(.08, .6), red = m(0xD4242A, CLOTH).worn(.07, .5), wh = m(0xF4F2EC, FUR), skin = m(0xF0B694, SKIN), lea = m(0x5A361C, LEATHER), gold = m(0xE8B83C, METAL), hose = m(0x7A5A34, CLOTH);
		b.torso(blue, .45, 1.06).add(1.2, blue, ell(0, 18.8, 1.2, 3.9, 3.6, 3.3)).bump(all(), 1, folds(.13, .5)).layer(.3, .08, lea, between(16.6, 18.1)).add(.05, gold, and(box(0, 17.35, 4.75, .95, .9, .35, .15))).cut(.03, lea, box(0, 17.35, 5.1, .5, .45, .3, .05));
		b.torso.hi[2] = 6.4;
		b.skirt(blue, 17, 12.6, 3.9, .08, .1, .2, 6);
		b.arm(blue, .42, 1.05).bump(all(), 0, folds(.15, .6)).add(.2, wh, torus('y', 5.9, 16, .35, .95, .42));
		b.hand(skin, .2);
		b.leg(hose, .4, 1).bump(all(), 0, folds(.16, .5));
		b.boot(lea, m(0x2A1A10, RUBBER), 5, .4).add(.3, lea, tube(.3, p(2.25, 1.0, 2.8, .7), p(2.25, 1.9, 3.9, .3))).add(.1, wh, torus('y', 2.18, 5, -.2, 1.25, .42));
		Part h = b.face(skin, 0x3A7AC0, wh);
		size(h, 4.6, 17.6, 42.4, -4.6, 6.4);
		h.add(.3, m(0xE88878, SKIN), sph(0, 29.0, 2.95, .72)).paint(m(0xE88A7C, SKIN), mx(ell(1.25, 28.9, 1.9, .55, .45, .8)));
		h.add(.4, wh, ell(0, 27.1, 1.6, 2.1, 1.3, 1.2), mx(cap(1.9, 29.4, .2, 1.6, 27.3, 1.2, .5, .8)), tube(.8, p(0, 26.6, 2.4, 1.9), p(0, 23, 4.0, 1.7), p(0, 19.4, 4.6, .2))).add(.2, wh, mx(tube(.25, p(.15, 28.45, 2.9, .38), p(1.2, 28.1, 2.9, .42), p(2.1, 27.6, 2.3, .12)))).bump(and(below(28.6), front(.2)), .3, (x, y, z) -> .12 * Math.sin(x * 5 + 2.5 * noise(x, y * .4, z)));
		h.add(.2, red, tube(.8, p(0, 31.4, -.2, 2.75), p(0, 34.4, -.3, 2.2), p(.2, 37.6, -.8, 1.35), p(.5, 41.2, -1.6, .25))).cut(0, null, and(below(30.9), front(-9), (x, y, z) -> Math.hypot(x, z + .2) - 1.2, above(40))).bump(above(32), .5, rings(.12, 1.7)).add(.15, red, and(torus('y', 0, 31.0, -.2, 2.55, .5)));
		return b;
	}

	static Body klorolle() {
		Body b = new Body();
		b.hat = 1;
		b.top = 35;
		Mat pap = m(0xF6F4F0, CLOTH), rille = m(0xDCD8D2, CLOTH), karton = m(0xB48A5C, LEATHER), blau = m(0x5AA8E0, CLOTH);
		b.torso(pap, .3, .98).bump(all(), 0, (x, y, z) -> .09 * Math.sin(y * 3.2 + .7 * Math.sin(Math.atan2(x, z)) * 2)).paint(rille, (x, y, z) -> Math.abs(Math.sin(y * 1.6 + .7 * Math.sin(Math.atan2(x, z)))) - .1);
		b.arm(pap, .12, 1).bump(all(), 0, (x, y, z) -> .08 * Math.sin(y * 4 + x)).paint(rille, (x, y, z) -> Math.abs(Math.sin(y * 2 + x * .5)) - .1);
		b.hand(pap, .2);
		b.leg(pap, .15, 1).bump(all(), 0, (x, y, z) -> .08 * Math.sin(y * 4 - x)).paint(rille, (x, y, z) -> Math.abs(Math.sin(y * 2 - x * .5)) - .1);
		b.boot(karton, WHITE, 2.8, .3);
		b.cape(pap, pap, 26.5, 23, 2.3, -3.2).paint(rille, (x, y, z) -> Math.abs(Math.sin(y * .7)) - .06);
		Part h = skull(b, .16, 4.4, 24.6, 36, -4.4, 5);
		h.add(.2, pap, cap(0, 24.8, -.1, 0, 27, -.1, 1.2, 1.2)).add(.1, pap, cyl('y', 0, 30.4, 0, 3.7, 3.9, .25)).bump(between(26.8, 34), .1, (x, y, z) -> .05 * Math.sin(y * 9) * Math.sin(Math.atan2(x, z) * 16)).cut(.08, karton, cyl('y', 0, 33, 0, 1.45, 3, .05)).paint(rille, and(above(34.1), (x, y, z) -> Math.abs(Math.sin(Math.hypot(x, z) * 6)) - .25, (x, y, z) -> 1.7 - Math.hypot(x, z))).paint(blau, and(between(27.0, 27.4), (x, y, z) -> .3 - Math.abs(Math.sin(Math.atan2(x, z) * 9))));
		glotz(h, 1.15, 31.6, 2.8, .95);
		lachen(h, 29.2, 3.65, 1.3, .85);
		return b;
	}

	static Body kaktus() {
		Body b = new Body();
		b.hat = 1;
		b.top = 34.4;
		Mat gr = m(0x3E9A44, SKIN).tone((x, y, z) -> .62 + .5 * Math.abs(Math.cos(Math.atan2(x, z) * 6))), gr2 = m(0x3E9A44, SKIN), st = m(0xF4EFD0, BONE), stroh = m(0xE2BC6A, LEATHER).tone((x, y, z) -> .85 + .2 * Math.abs(Math.sin(Math.hypot(x, z) * 5))), rot = m(0xC8282E, CLOTH), bart = m(0x1E1410, FUR), blume = m(0xF05A9C, SKIN), poncho = m(0xD8582A, CLOTH);
		F rip = (x, y, z) -> .34 * Math.abs(Math.cos(Math.atan2(x, z) * 6)) - .2;
		Part t = rumpf(b, .25, 7, 11, 27.2, 6);
		t.add(1, gr, cap(0, 15.2, 0, 0, 24, 0, 3.7, 3.4)).bump(all(), 0, rip);
		// Poncho
		F pon = (x, y, z) -> Math.max(Math.abs(Math.hypot(x * .86, z) - 1.9 - (26 - y) * .62) * .8 - .2, Math.max(y - 25.9, 20.2 + .1 * Math.abs(x) - y));
		t.add(.05, poncho, pon).paint(m(0xF6D24A, CLOTH), and(grow(pon, .2), between(21.4, 22.0))).paint(m(0x2E8AA0, CLOTH), and(grow(pon, .2), between(22.4, 23.0))).paint(WHITE, and(grow(pon, .2), (x, y, z) -> Math.abs(y - 23.7 - .3 * Math.asin(Math.sin(Math.atan2(x, z) * 9)) * .6) - .16));
		b.arm(gr2, .1, 1).bump(all(), 0, (x, y, z) -> .14 * Math.cos(Math.atan2(x - 5.5, z) * 6));
		b.hand(gr2, .22);
		b.leg(gr2, .2, 1).bump(all(), 0, (x, y, z) -> .15 * Math.cos(Math.atan2(x - 2.1, z) * 6));
		b.boot(m(0x7A4A26, LEATHER), m(0x2A1810, RUBBER), 4.4, .3);
		Part h = skull(b, .16, 6.8, 24.6, 39, -6.8, 6.8);
		h.add(1, gr, cap(0, 26, 0, 0, 30.6, 0, 3.0, 2.8)).bump(all(), 0, rip);
		for (int i = 0; i < 24; i++) {
			double a = (i % 6 + .5) * Math.PI / 3 + (i / 6 % 2) * Math.PI / 6, y = 26.6 + i / 6 * 1.4;
			if (Math.cos(a) > .5) continue;
			h.add(.02, st, cap(Math.sin(a) * 2.9, y, Math.cos(a) * 2.9, Math.sin(a) * 3.9, y + .15, Math.cos(a) * 3.9, .09, .02));
			t.add(.02, st, cap(Math.sin(a) * 3.6, y - 12.6, Math.cos(a) * 3.6, Math.sin(a) * 4.6, y - 12.4, Math.cos(a) * 4.6, .1, .03));
		}
		glotz(h, 1.05, 30.2, 2.2, .9);
		h.add(.15, bart, mx(tube(.3, p(.1, 28.6, 3.0, .42), p(1.3, 28.3, 2.9, .44), p(2.3, 28.7, 2.3, .28), p(2.7, 29.5, 2.1, .05)))).cut(.05, MOUTH, ell(0, 27.6, 3.1, .8, .32, .6));
		h.add(.15, stroh, (x, y, z) -> {
			double q = Math.hypot(x, z);
			return Math.max(Math.abs(y - 32.0 - .05 * Math.max(0, q - 3) * Math.max(0, q - 3) * 1.6) - .2, q - 6.2) * .8;
		}).add(.4, stroh, tube(.6, p(0, 32.6, 0, 2.7), p(0, 35.4, 0, 1.8), p(0, 37, 0, 1.3))).add(.05, rot, and(torus('y', 0, 32.9, 0, 2.75, .34))).paint(rot, (x, y, z) -> Math.max(Math.abs(Math.hypot(x, z) - 5.8) - .25, 31.5 - y));
		for (int i = 0; i < 5; i++) h.add(.1, blume, ell(2.5 + .55 * Math.sin(i * 1.257), 33.5 + .55 * Math.cos(i * 1.257), 1.7, .42, .42, .22));
		h.add(.05, m(0xFFD84A, SKIN), sph(2.5, 33.5, 1.85, .32));
		return b;
	}

	static Body einhorn() {
		Body b = new Body();
		b.hat = .95;
		b.top = 34.6;
		Mat wh = m(0xF8F4FA, FUR), pink = m(0xF58CC0, FUR), lila = m(0xA87CF0, FUR), blau = m(0x6CC8F4, FUR), gold = m(0xF8CC50, CHROME), huf = m(0xE070B0, PLASTIC), skin = m(0xEBB596, SKIN);
		Part t = b.torso(wh, .75, 1.02).add(1, wh, ell(0, 18, .7, 3.7, 3.6, 3.0)).bump(all(), 1, folds(.16, .45)).paint(pink, and(front(.5), ell(0, 20, 3.4, 2.3, 4.2, 2.4)));
		b.arm(wh, .6, 1).bump(all(), 0, folds(.17, .55));
		Part f = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .19, 4, 11, -1.8, 8, 17, 3.2).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		f.add(.15, huf, and(cap(5.95, 15.5, .45, 5.95, 13.2, .6, 1.05, 1.3), between(12.2, 15.6)));
		b.leg(wh, .65, 1).bump(all(), 0, folds(.18, .5));
		huf(b, wh, huf);
		Part h = b.face(skin, 0x4A86C0, m(0x6A4228, FUR));
		size(h, 4.2, 24.6, 41, -5.6, 5);
		// Kapuze: das Gesicht guckt vorne raus
		F kap = any(.8, ell(0, 30, -.5, 3.0, 3.2, 3.1), cap(0, 25.4, -.3, 0, 28, -.3, 2.5, 2.6));
		h.add(.05, wh, and(kap, (x, y, z) -> -kap.d(x, y, z) - .6, (x, y, z) -> z > .2 ? 1.75 - Math.hypot(x, (y - 29.2) * .86) : -1));
		h.add(.3, wh, cap(0, 32.2, 1.5, 0, 32.3, 2.6, 1.5, 1.15)).add(.03, INK, mx(ell(1.35, 32.9, 2.2, .3, .4, .35))).cut(.05, pink, mx(sph(.45, 32.2, 3.75, .2)));
		h.add(.1, gold, cap(0, 33.4, 1.3, 0, 38.6, 2.5, .72, .05)).bump(and(above(33.8), front(.4), wide(1)), .1, (x, y, z) -> .07 * Math.sin(y * 6 + Math.atan2(x, z - 1.6) * 1)).add(.2, wh, mx(rot(ell(1.75, 33.6, 0, .55, 1.15, .4), 1.7, 33, 0, 0, 0, -18))).paint(pink, mx(and(rot(ell(1.78, 33.6, .35, .3, .75, .3), 1.7, 33, 0, 0, 0, -18))));
		Mat[] r = {pink, lila, blau, m(0xF8E070, FUR)};
		for (int i = 0; i < 9; i++) {
			double y = 34.2 - i * 1.1, z = i < 3 ? .6 - i * 1.5 : -3.2 - .1 * i;
			h.add(.15, r[i % 4], ell(.25 * Math.sin(i * 2), y, z, .75, 1.05, .85));
		}
		for (int i = 0; i < 4; i++) {
			double s = i - 1.5;
			schweif(b, r[i], null, 0, false, p(s * .3, 16, -2.2, .5), p(s * .7, 13, -4.6, .75), p(s * .9, 8.6, -5.6, .7), p(s * .6, 5.4, -6.6, .1));
		}
		return b;
	}
}
