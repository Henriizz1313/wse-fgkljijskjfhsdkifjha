import net.henrysmod.FigMesh;

import java.util.Map;
import java.util.function.Supplier;

/** Zweite Hälfte der Figuren. */
class Figs2 extends Body {
	static void load(Map<String, Supplier<Body>> l) {
		l.put("wikinger", Figs2::wikinger);
		l.put("spartaner", Figs2::spartaner);
		l.put("pirat", Figs2::pirat);
		l.put("gladiator", Figs2::gladiator);
		l.put("waldlaeufer", Figs2::waldlaeufer);
		l.put("revolverheld", Figs2::revolverheld);
		l.put("cyborg", Figs2::cyborg);
		l.put("raumkommando", Figs2::raumkommando);
		l.put("plasma", Figs2::plasma);
		l.put("cybersamurai", Figs2::cybersamurai);
		l.put("kristall", Figs2::kristall);
		l.put("zombie", Figs2::zombie);
		l.put("vampir", Figs2::vampir);
		l.put("mumie", Figs2::mumie);
		l.put("kuerbis", Figs2::kuerbis);
		l.put("golem", Figs2::golem);
		l.put("pestdoktor", Figs2::pestdoktor);
		l.put("silbon", Figs2::silbon);
		l.put("engel", Figs2::engel);
		l.put("phoenix", Figs2::phoenix);
		l.put("zauberer", Figs2::zauberer);
		l.put("baum", Figs2::baum);
		l.put("minotaurus", Figs2::minotaurus);
		l.put("tiger", Figs2::tiger);
		l.put("hai", Figs2::hai);
		l.put("falke", Figs2::falke);
		l.put("kobra", Figs2::kobra);
		l.put("fuchs", Figs2::fuchs);
		l.put("feuerwehr", Figs2::feuerwehr);
		l.put("boxer", Figs2::boxer);
		l.put("spezialeinheit", Figs2::spezialeinheit);
	}

	private static final Mat BLACK = Figs.BLACK;

	// ------------------------------------------------------------ Bausteine
	static F wide(double w) {
		return (x, y, z) -> Math.abs(x) - w;
	}

	static F back(double z0) {
		return (x, y, z) -> z - z0;
	}

	static void size(Part h, double w, double y0, double y1, double z0, double z1) {
		h.lo = new double[]{-w, y0, z0};
		h.hi = new double[]{w, y1, z1};
	}

	static Part skull(Body b, double cell, double w, double y0, double y1, double z0, double z1) {
		return b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, cell, -w, y0, z0, w, y1, z1);
	}

	static void haar(Part h, Mat m) {
		h.add(.10, m, and(ell(0, 30.35, -.4, 2.04, 2.14, 2.44), (x, y, z) -> 30.95 - y - 1.76 * step(1.6, -.6, z), back(1.75))).add(.15, m, rot(ell(.2, 31.75, 1.1, 1.6, .55, .8), .2, 31.7, 1, -18, 8, -5)).bump(and(above(30.2), back(2)), .5, (x, y, z) -> .09 * Math.sin(x * 9 + z * 1.5 + 2 * noise(x, y, z)));
	}

	static void bart(Part h, Mat m, double len) {
		h.add(.35, m, ell(0, 27.05, 1.35, 1.35, .85, .95), mx(cap(1.72, 29.3, .35, 1.25, 27.5, 1.1, .34, .5)), cap(0, 27, 1.9, 0, 27 - len, 2.35, .85, .18)).add(.12, m, mx(tube(.15, p(.12, 28.5, 2.42, .19), p(.85, 28.3, 2.2, .2), p(1.25, 27.5, 1.8, .14)))).bump(and(below(28.5), front(.6)), .3, (x, y, z) -> .07 * Math.sin(x * 8 + 3 * noise(x, y * .5, z)));
	}

	static void krallen(Body b, Mat m, double k) {
		for (int i = 0; i < 4; i++) b.hand.add(.05, m, tube(.05, p(5.95, 11.4, .08 + i * .49, .17), p(5.75, 11.4 - .7 * k, .2 + i * .49, .12), p(5.45, 11.4 - 1.15 * k, .25 + i * .49, .03)));
	}

	static void pfote(Body b, Mat m, Mat claw, boolean fur) {
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .21, .1, -1, -2.6, 4.5, 4.2, 4.8).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.7, m, cap(2.2, 4, -.3, 2.2, 1.3, -.5, 1.0, .9), ell(2.25, .9, 1.0, 1.15, .9, 1.9)).add(.3, m, sph(1.45, .6, 2.6, .55), sph(2.25, .65, 2.95, .58), sph(3.05, .6, 2.6, .55));
		if (fur) f.bump(above(.6), .4, hair(1));
		for (int i = -1; i <= 1; i++) f.add(.04, claw, cap(2.25 + i * .8, .55, 3.0 - Math.abs(i) * .35, 2.25 + i * .85, .15, 3.95 - Math.abs(i) * .4, .2, .03));
		f.cut(0, null, below(0));
	}

	static void huf(Body b, Mat m, Mat horn) {
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .22, .3, -1, -2.4, 4.3, 4.4, 3.6).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.5, m, cap(2.2, 3.8, -.3, 2.2, 1.9, -.2, 1.15, 1.35)).bump(all(), 0, hair(1)).add(.1, horn, and(any(.1, ell(1.72, .7, .8, .64, 1.3, 1.6), ell(2.78, .7, .8, .64, 1.3, 1.6)), (x, y, z) -> y - 2 + .35 * z)).cut(0, null, below(0));
	}

	/** Augen für Tierköpfe. */
	static void augen(Part h, Mat m, double w, double y0, double z0, double r, boolean slit) {
		h.cut(.15, null, mx(ell(w + .06, y0, z0 + r * .9, r * 1.15, r * .8, r * 1.1))).add(.02, m, mx(sph(w, y0, z0, r))).paint(BLACK, mx(slit ? ell(w + .04, y0, z0 + r, r * .22, r * .85, r * .5) : ell(w + .04, y0, z0 + r, r * .42, r * .42, r * .4)));
	}

	static F flach(double ax, double ay, double bx, double by, double zc, double r0, double r1, double d) {
		double ux = bx - ax, uy = by - ay, l = ux * ux + uy * uy;
		return (x, y, z) -> {
			double h = Math.max(0, Math.min(1, ((x - ax) * ux + (y - ay) * uy) / l));
			return Math.max(Math.hypot(x - ax - ux * h, y - ay - uy * h) - (r0 + (r1 - r0) * h), Math.abs(z - zc + .12 * h) - d) * .85;
		};
	}

	/** Federflügel: lange Schwungfedern, darüber zwei Reihen kurze. */
	static void federn(Body b, Mat low, Mat mid, Mat top, double size) {
		Part q = b.part(FigMesh.BODY, FigMesh.WING, .27, .5, 24 - 17 * size, -5.2, 2 + 15 * size, 24 + 12 * size, -1.2).mirror().thin().pivot(1.3, 24, -2.3).weight((x, y, z) -> 1);
		double[][] a = {{1.3, 24}, {1.3 + 3.6 * size, 24 + 6.2 * size}, {1.3 + 6.4 * size, 24 + 8.6 * size}};
		for (int row = 0; row < 3; row++) {
			int n = row == 0 ? 13 : row == 1 ? 12 : 11;
			for (int i = 0; i < n; i++) {
				double t = i / (n - 1.0), s = t * 2, u = Math.min(1, s), v = Math.max(0, s - 1);
				double rx = a[0][0] + (a[1][0] - a[0][0]) * u + (a[2][0] - a[1][0]) * v, ry = a[0][1] + (a[1][1] - a[0][1]) * u + (a[2][1] - a[1][1]) * v;
				double w = Math.toRadians(-97 + 82 * Math.pow(t, 1.5)), len = (row == 0 ? 8.5 + 3.6 * Math.sin(t * 2.4) : row == 1 ? 5.4 + 1.2 * t : 2.9 + .6 * t) * size, zc = -3.0 - .9 * t + row * .30 + (i % 2) * .10;
				q.add(.03, row == 0 ? low : row == 1 ? mid : top, flach(rx, ry, rx + Math.cos(w) * len, ry + Math.sin(w) * len, zc, .62 * size, (row == 0 ? .55 : .62) * size, .34 + row * .16));
			}
		}
		q.add(.3, top, tube(.4, p(a[0][0], a[0][1], -2.6, .75), p(a[1][0], a[1][1], -3.3, .7), p(a[2][0], a[2][1], -3.7, .55)));
	}

	static Part schweif(Body b, Mat m, Mat tip, double r, boolean fur, double[]... pts) {
		Part s = b.part(FigMesh.BODY, FigMesh.TAIL, .30, -3, 0, -14, 3, 18, -.6).pivot(0, 16, -1.6).weight((x, y, z) -> Math.pow(step(-1.6, -12, z), .8));
		s.add(.5, m, tube(.7, pts));
		if (fur) s.bump(all(), 0, hair(1.1));
		if (tip != null) s.paint(tip, back(pts[pts.length - 1][2] + r));
		return s;
	}

	static void nackt(Body b, Mat skin, double mus) {
		b.torso(skin, .04, 1.06);
		b.abs(mus);
		b.arm(skin, .04, 1.04);
		b.biceps(skin, mus * .8);
		b.hand(skin, .02);
	}

	static Mat fleck(int rgb, int type, double lo, double k, double f) {
		return m(rgb, type).tone((x, y, z) -> lo + k * fbm(x * f, y * f, z * f));
	}

	// ------------------------------------------------------------ Krieger
	static Body wikinger() {
		Body b = new Body();
		b.hat = .76;
		b.top = 32.9;
		Mat mail = m(0x737A86, SCALE).worn(.1, .8), lea = m(0x5A3A22, LEATHER).worn(.15, .7), fur = fleck(0x6B5440, FUR, .6, .8, 1), skin = m(0xD0987A, SKIN), hr = m(0xB5702C, FUR), steel = m(0xA3A9B4, METAL).worn(.14, 1), gold = m(0xC99A3C, METAL), cloth = m(0x3A4A52, CLOTH);
		b.torso(mail, .28, 1.08);
		b.torso.layer(.22, .06, lea, and((x, y, z) -> Math.abs(x * .7 + (y - 22) * .7) - .55, between(17, 26.5))).add(.05, gold, and(cyl('z', 0, 22, 2.75, .85, .3, .1))).cut(.04, lea, and(skin(cyl('z', 0, 22, 3, .5, .4, 0), .07), front(2.85)));
		b.torso.add(.5, fur, mx(ell(3.0, 25.6, -.3, 2.6, 1.15, 2.5)), ell(0, 25.4, -1.9, 3.2, 1.6, 1.3)).bump(above(23.9), .4, hair(1.5));
		b.belt(lea, gold, 17.4, .55);
		b.skirt(mail, 16.9, 11.6, 3.4, .09, 0, .14, 8).paint(lea, below(12.3));
		b.arm(mail, .22, 1.08).cut(0, null, below(0)).add(.1, lea, and(cap(5.6, 18.8, 0, 6, 15, .5, 1.3, 1.0), between(14.9, 18.6))).bump(between(14.9, 18.6), .1, (x, y, z) -> .06 * Math.sin(y * 6)).add(.05, gold, torus('y', 5.62, 18.5, 0, 1.3, .17), torus('y', 5.98, 15.1, .5, 1.05, .17));
		b.hand(skin, .04);
		b.leg(cloth, .3, 1.02).bump(all(), 0, folds(.13, .5)).layer(.2, .1, lea, and(below(8.4), (x, y, z) -> Math.abs(Math.sin(y * 1.5 + (x - 2.2) * .9)) - .45));
		b.boot(lea, m(0x1A120C, RUBBER), 3.6, .14).add(.3, fur, torus('y', 2.2, 3.6, -.2, 1.0, .5)).bump(above(3), .3, hair(1.2));
		Part h = b.face(skin, 0x3E7FB0, hr);
		size(h, 3.4, 22.6, 34.2, -4, 4.4);
		bart(h, hr, 2.2);
		h.add(.1, gold, torus('y', 0, 24.9, 2.35, .32, .13)).add(.3, hr, ell(0, 28.3, -1.3, 2.0, 2.4, 1.5), cap(0, 27, -1.6, 0, 25, -2, 1.5, .8)).bump(back(0), .4, (x, y, z) -> .09 * Math.sin(x * 7));
		h.add(.05, steel, and(ell(0, 30.3, -.15, 2.35, 2.6, 2.7), above(30.35))).add(.04, gold, and(skin(ell(0, 30.3, -.15, 2.42, 2.66, 2.76), .1), between(30.3, 30.85)), and(ell(0, 30.3, -.15, 2.46, 2.72, 2.82), above(30.4), any(0, wide(.24), (x, y, z) -> Math.abs(z + .15) - .24))).add(.08, steel, cap(0, 32.6, -.15, 0, 33.5, -.15, .35, .08)).add(.05, steel, box(0, 29.7, 2.78, .2, .85, .12, .08)).add(.04, gold, box(0, 30.55, 2.75, .34, .3, .14, .08));
		return b;
	}

	static Body spartaner() {
		Body b = new Body();
		b.hat = .8;
		b.top = 33.2;
		Mat skin = m(0xC08A64, SKIN), bronze = m(0xC08A3E, METAL).worn(.14, .9), dark = m(0x7E5526, METAL), red = m(0xA0161C, CLOTH).worn(.1, .3), lea = m(0x4A2A1A, LEATHER);
		nackt(b, skin, 1);
		b.torso.add(.15, bronze, and(any(.9, ell(0, 23.1, .05, 4.25, 3.4, 2.75), ell(0, 19.4, .1, 3.3, 2.6, 2.35)), between(17.6, 25.6))).add(.4, bronze, mx(ell(1.65, 23.5, 1.9, 1.7, 1.2, .95))).bump(and(front(.4), between(17.6, 22)), .3, (x, y, z) -> -.13 * Math.exp(-x * x * 9) - .1 * Math.pow(Math.abs(Math.cos((y - 17.6) * 2)), 10) * step(2, 1.2, Math.abs(x)));
		b.torso.layer(.1, .04, dark, any(0, skin((x, y, z) -> y - 17.8, .2), skin((x, y, z) -> y - 25.4, .2))).add(.05, m(0xE5B04C, METAL), cyl('z', 0, 24.6, 2.55, .5, .3, .1));
		b.skirt(red, 17.6, 11.2, 3.3, .10, 0, .2, 8);
		b.skirt(lea, 17.5, 12.6, 3.65, .09, 0, .02, 3).cut(.05, null, (x, y, z) -> Math.max(Math.abs(Math.sin(Math.atan2(x, z) * 7)) - .16, y - 16.8)).paint(bronze, and((x, y, z) -> Math.abs(Math.cos(Math.atan2(x, z) * 7)) - .99 + .9 - .5, between(12.7, 13.3)));
		b.arm.add(.08, bronze, and(cap(5.6, 18.8, 0, 6, 15, .5, 1.28, .98), between(14.9, 18.5))).add(.04, dark, torus('y', 5.62, 18.4, 0, 1.26, .14), torus('y', 5.98, 15, .5, 1.0, .14)).layer(.12, .05, lea, between(21.3, 21.8));
		b.leg(skin, .03, 1.06).add(.08, bronze, and(any(.4, cap(2.15, 9.4, .4, 2.2, 2.4, -.2, 1.38, 1.05), ell(2.15, 9.4, .6, 1.2, 1.3, 1.1)), between(2.2, 10.3), front(-.5))).bump(and(front(.9), between(2.4, 9)), .4, (x, y, z) -> .16 * Math.exp(-(x - 2.15) * (x - 2.15) * 6));
		b.boot(skin, m(0x3A2416, LEATHER), 2.4, -.06).layer(.13, .04, lea, and((x, y, z) -> Math.abs(Math.sin(z * 2.6 + y * 1.2)) - .3, above(.4)));
		Part h = b.face(skin, 0x4A3018, null);
		size(h, 3.4, 25, 37, -6.4, 4.4);
		h.add(.05, bronze, and(any(.4, ell(0, 30, -.15, 2.5, 2.75, 2.85), cap(0, 28.5, -.1, 0, 26.6, -.3, 2.35, 2.3)), above(26), any(0, back(.9), above(30.35), (x, y, z) -> Math.max(1.05 - Math.abs(x), 26.3 - y)))).cut(.08, null, mx(rot(ell(.85, 29.72, 2.6, .72, .42, 1.6), .8, 29.7, 2, 0, 0, 8))).add(.1, bronze, box(0, 29.5, 2.72, .24, 1.15, .16, .1)).paint(dark, skin((x, y, z) -> y - 30.9, .14));
		h.add(.05, dark, and(box(0, 32.8, -.6, .22, 1.2, 2.9, .1)));
		Part f = b.part(FigMesh.HEAD, FigMesh.RIGID, .2, -1.2, 26, -6.6, 1.2, 37, 3.6);
		f.add(.3, red, and((x, y, z) -> Math.max(Math.abs(x) - .5, Math.abs(Math.hypot(y - 30.1, z + .5) - 4.5) - 1.35), (x, y, z) -> z > -.5 ? Math.max((z - 1.9) * .9, 32 - y) : 27.6 - y)).bump(all(), 0, (x, y, z) -> .1 * Math.sin(Math.atan2(z + .5, y - 30.1) * 34));
		b.cape(red, m(0x5E0C12, CLOTH), 25.3, 21, 3.8, -3.3);
		return b;
	}

	static Body pirat() {
		Body b = new Body();
		b.hat = .9;
		b.top = 32.6;
		Mat coat = m(0x5A1420, CLOTH).worn(.1, .4), gold = m(0xD0A040, METAL), shirt = m(0xE6DCC6, CLOTH), lea = m(0x3A2416, LEATHER).worn(.15, .8), skin = m(0xB97F5A, SKIN), hr = m(0x17110E, FUR), sash = m(0x1F4A5A, CLOTH), pants = m(0x23232B, CLOTH);
		b.torso(shirt, .16, 1).bump(all(), 0, folds(.14, .7));
		F open = (x, y, z) -> z < 0 ? 9 : Math.abs(x) - 1.0 - Math.max(0, (y - 20) * .14);
		b.torso.layer(.36, .08, coat, and(not(open), below(26.6))).layer(.12, .04, gold, and(front(.2), (x, y, z) -> Math.abs(Math.abs(x) - 1.25 - Math.max(0, (y - 20) * .14)) - .17, below(26.3)));
		for (int i = 0; i < 4; i++) b.torso.add(.03, gold, mx(cyl('z', 1.95 + i * .1, 19 + i * 1.5, 2.45 + i * .1, .26, .25, .08)));
		b.torso.layer(.44, .1, sash, between(16.8, 18.2)).add(.2, lea, and(ell(0, 18, 0, 4.2, 1, 3.1), between(17.5, 18.2))).add(.04, gold, box(0, 17.8, 3.05, .8, .65, .2, .12)).cut(.03, lea, box(0, 17.8, 3.2, .45, .32, .2, .05));
		b.torso.add(.3, coat, and(skin(ell(0, 26.2, -.5, 2.6, 1.4, 2.2), .25), back(1))).layer(.15, .06, lea, and((x, y, z) -> Math.abs(x * .7 - (y - 22) * .7) - .45, between(18, 26.4), front(0)));
		b.skirt(coat, 17.5, 6.5, 3.5, .13, 2.2, .3, 6).paint(gold, below(6.95));
		b.arm(coat, .34, 1.02).bump(all(), 0, folds(.13, .55)).add(.1, coat, and(cap(5.75, 17.6, .2, 6, 15, .5, 1.5, 1.75), between(15, 17.4))).add(.03, gold, torus('y', 5.77, 17.3, .2, 1.55, .13)).add(.05, shirt, and(cap(5.95, 15.5, .5, 6.05, 13.9, .6, .95, 1.25), between(14.1, 15.3)));
		b.hand(skin, 0);
		b.leg(pants, .3, 1).bump(all(), 0, folds(.14, .5));
		b.boot(lea, m(0x0E0A08, RUBBER), 7.4, .22).add(.08, lea, and(cap(2.18, 7.9, .1, 2.18, 6.5, .1, 1.95, 1.5), between(6.6, 7.9))).cut(.05, null, cap(2.18, 8.3, .1, 2.18, 7.2, .1, 1.5, 1.2)).add(.04, gold, box(2.25, 1.6, 2.1, .4, .35, .25, .08));
		Part h = b.face(skin, 0x4A6A3A, hr);
		size(h, 5.4, 23, 35.4, -4.6, 4.8);
		bart(h, hr, 2.6);
		h.add(.3, hr, ell(0, 28.2, -1.2, 2.1, 2.6, 1.5), mx(tube(.3, p(1.7, 29, -.5, .6), p(2.0, 27, -.4, .55), p(1.9, 25, .1, .25)))).bump(and(back(.2), below(30)), .4, (x, y, z) -> .1 * Math.sin(x * 7 + y));
		h.add(.03, BLACK, and(rot(ell(.8, 29.72, 1.85, .62, .5, .62), .8, 29.7, 2, 0, 0, 0), front(1.6)), and(skin(ell(0, 30, -.1, 2.02, 2.3, 2.5), .07), (x, y, z) -> Math.abs(y - 30 - x * .35) - .12)).add(.03, gold, torus('z', -2.05, 28.7, 0, .28, .08));
		// Dreispitz
		Mat felt = m(0x1C1A20, LEATHER).worn(.12, .8);
		h.add(.15, felt, and(ell(0, 31.2, -.2, 2.35, 2.3, 2.65), above(30.9))).add(.1, felt, (x, y, z) -> {
			double a = Math.atan2(x, z), r = Math.hypot(x, z + .2), R = 3.9 + .8 * Math.cos(a * 3), up = 31.0 + Math.max(0, r - 2.4) * (1.35 - .75 * Math.cos(a * 3)) * .9;
			return Math.max(Math.abs(y - up) * .6 - .16, r - R) * .8;
		}).paint(gold, (x, y, z) -> {
			double a = Math.atan2(x, z), r = Math.hypot(x, z + .2);
			return 3.62 + .8 * Math.cos(a * 3) - r;
		});
		return b;
	}

	static Body gladiator() {
		Body b = new Body();
		b.hat = .84;
		b.top = 33;
		Mat skin = m(0xA8734E, SKIN), steel = m(0x8E939C, METAL).worn(.16, 1), gold = m(0xBE8E38, METAL).worn(.12, 1), lea = m(0x5A3520, LEATHER).worn(.15, .8), red = m(0x8A1C1E, CLOTH), wrap = m(0xB9A98A, CLOTH);
		nackt(b, skin, 1.25);
		b.torso.layer(.2, .06, lea, and((x, y, z) -> Math.abs(x * .68 + (y - 22.3) * .73) - .5, between(17.4, 26.6))).add(.04, gold, cyl('z', 0, 22.3, 2.5, .62, .25, .1)).layer(.34, .1, lea, between(16.4, 18.5)).add(.05, gold, and(ell(0, 17.5, 0, 3.9, 1.6, 2.95), between(16.9, 18.1), (x, y, z) -> Math.abs(Math.sin(Math.atan2(x, z) * 6)) - .75)).add(.04, gold, cyl('z', 0, 17.5, 2.9, 1.0, .25, .12));
		b.skirt(red, 16.8, 10.4, 3.35, .10, 0, .22, 7);
		b.skirt(lea, 16.8, 12, 3.7, .08, 0, .02, 3).cut(.05, null, (x, y, z) -> Math.max(Math.abs(Math.sin(Math.atan2(x, z) * 6)) - .18, y - 16)).paint(gold, and(between(12.2, 13), (x, y, z) -> .55 - Math.abs(Math.sin(Math.atan2(x, z) * 6))));
		for (int i = 0; i < 6; i++) b.arm.add(.02, i % 2 == 0 ? steel : gold, and(ell(5.1 + i * .07, 24.4 - i * .95, 0, 1.95 - i * .08, 1.5, 1.95 - i * .08), between(23.9 - i * .95, 25.9 - i * .95 - (i == 0 ? -1 : .5))));
		b.arm.layer(.16, .05, wrap, between(14.7, 18.2)).bump(between(14.7, 18.2), .1, (x, y, z) -> .06 * Math.sin(y * 7 + x));
		b.leg(skin, .03, 1.08).layer(.2, .06, wrap, between(1.5, 8.2)).bump(between(1.5, 8.2), .1, (x, y, z) -> .06 * Math.sin(y * 6.5 + x)).add(.08, steel, and(cap(2.15, 9.6, .5, 2.2, 3, 0, 1.42, 1.15), between(3.2, 9.9), front(.25)));
		b.boot(lea, m(0x24160E, LEATHER), 2.3, 0);
		Part h = skull(b, .14, 5.2, 25.2, 37, -5, 5);
		h.add(.4, skin, cap(0, 25.6, -.35, 0, 27.6, -.2, 1.2, 1.1)).add(.3, steel, ell(0, 29.8, -.1, 2.5, 2.8, 2.8), cyl('y', 0, 28.1, 0, 2.4, 1.5, .4)).cut(.1, null, below(26.5)).cut(.08, BLACK, mx(ell(1.0, 29.55, 2.5, .72, .5, 1.3)));
		for (int i = 0; i < 4; i++) h.add(.02, steel, mx(cap(.52 + i * .32, 30.15, 2.62 - i * .17, .52 + i * .32, 28.95, 2.62 - i * .17, .07, .07)));
		h.add(.04, steel, box(0, 28.9, 2.72, .2, 1.1, .14, .1)).add(.06, steel, and(skin(ell(0, 30.6, 0, 4.4, 1.5, 4.5), .16), between(30.0, 30.75))).add(.04, gold, and(skin(ell(0, 30.6, 0, 4.45, 1.5, 4.55), .2), between(29.95, 30.2)));
		h.add(.1, gold, and(box(0, 33.3, -.2, .28, 2.2, 2.6, .15), (x, y, z) -> Math.hypot(y - 31.5, z + .2) - 3.3)).add(.2, red, and((x, y, z) -> Math.max(Math.abs(x) - .5, Math.abs(Math.hypot(y - 31.5, z + .2) - 3.9) - .9), above(32))).bump((x, y, z) -> 3.35 - Math.hypot(y - 31.5, z + .2), .1, (x, y, z) -> .1 * Math.sin(Math.atan2(z + .2, y - 31.5) * 30));
		return b;
	}

	static void kapuze(Part h, Mat m, Mat in) {
		F hd = any(.8, ell(0, 29.9, -.4, 2.75, 3.0, 3.2), cap(0, 32, -.8, 0, 31.4, -3.2, 1.4, .4), ell(0, 26.6, -.2, 2.9, 1.7, 2.6));
		h.add(0, m, and(skin(hd, .24), (x, y, z) -> z - 1.75 + .10 * Math.abs(x) + (y < 28 ? -(28 - y) * .35 : 0), above(25))).add(.2, m, and(skin((x, y, z) -> (Math.hypot(x / 2.35, (y - 29.7) / 2.9) - 1) * 2.4, .26), (x, y, z) -> Math.abs(z - 1.75 - .45 * step(30, 32.6, y)) - .4, above(26.6))).paint(in, and(grow(hd, -.1), (x, y, z) -> 1.35 - Math.hypot(x / 1.7, (y - 29.3) / 2.1), back(1.6)));
	}

	static Body waldlaeufer() {
		Body b = new Body();
		b.hat = .9;
		b.top = 33;
		Mat green = m(0x2F4A30, CLOTH).worn(.14, .5), dark = m(0x1E2E20, CLOTH), lea = m(0x6A4526, LEATHER).worn(.16, .8), skin = m(0xCB9672, SKIN), pants = m(0x4A4030, CLOTH), gold = m(0xB8923E, METAL), wood = m(0x6E4A28, BONE), fl = m(0xE8E2D2, CLOTH);
		b.torso(green, .26, 1).bump(below(25), 1, folds(.16, .5)).add(.15, lea, and(ell(0, 21.8, 0, 4.1, 4.2, 2.72), between(18, 24.9))).cut(.05, dark, and(front(1), wide(.14), between(18, 25))).paint(fl, and(front(1.5), (x, y, z) -> Math.abs(Math.abs(x) * .8 - Math.abs(Math.sin(y * 2)) * .5) - .09, between(18.4, 24.6)));
		b.torso.layer(.16, .05, m(0x3E2614, LEATHER), and((x, y, z) -> Math.abs(x * .7 - (y - 22) * .7) - .4, between(17, 26.6)));
		b.belt(m(0x3E2614, LEATHER), gold, 17.3, .45);
		b.torso.add(.1, lea, box(-3.3, 16.4, 1.6, .7, .9, .8, .3), box(3.3, 16.5, 1.4, .7, .8, .8, .3));
		// Köcher mit Pfeilen
		Part s = b.part(FigMesh.BODY, FigMesh.RIGID, .18, -5.6, 15, -5.2, 5.6, 33.5, -1.8).thin();
		s.add(.05, lea, rot(cyl('y', 0, 22, -3.5, 1.15, 5.2, .3), 0, 22, -3.5, 0, 0, -24)).add(.05, gold, rot(torus('y', 0, 27, -3.5, 1.12, .2), 0, 22, -3.5, 0, 0, -24), rot(torus('y', 0, 18, -3.5, 1.12, .2), 0, 22, -3.5, 0, 0, -24));
		for (int i = 0; i < 5; i++) s.add(.02, wood, rot(cyl('y', Math.sin(i * 2.4) * .6, 28.4, -3.5 + Math.cos(i * 2.4) * .6, .13, 2.2, .05), 0, 22, -3.5, 0, 0, -24)).add(.02, i % 2 == 0 ? fl : m(0xA02A22, CLOTH), rot(box(Math.sin(i * 2.4) * .6, 30, -3.5 + Math.cos(i * 2.4) * .6, .38, .85, .13, .08), 0, 22, -3.5, 0, 0, -24));
		b.skirt(green, 17, 11.4, 3.35, .10, .7, .26, 7);
		b.arm(green, .26, 1).bump(all(), 0, folds(.14, .6)).add(.08, lea, and(cap(5.6, 18.8, 0, 6, 15, .5, 1.28, 1.0), between(14.8, 18.7))).bump(between(14.8, 18.7), .1, (x, y, z) -> .05 * Math.sin(y * 5));
		b.hand(m(0x3E2A1A, LEATHER), .07).paint(skin, below(12.3));
		b.leg(pants, .22, 1).bump(all(), 0, folds(.12, .5));
		b.boot(lea, m(0x17100A, RUBBER), 7.6, .12).bump(between(2, 7.6), .2, (x, y, z) -> .07 * Math.sin(y * 3.4 + z)).layer(.12, .05, dark, any(0, between(6.9, 7.4), between(3.3, 3.8)));
		Part h = b.face(skin, 0x3E7A4A, m(0x4A2E18, FUR));
		size(h, 4, 24.6, 34.6, -5, 4.4);
		haar(h, m(0x4A2E18, FUR));
		h.add(.05, dark, and(ell(0, 27.9, .4, 1.72, 1.35, 2.05), below(28.8))).bump(below(28.6), .2, folds(.08, 1));
		kapuze(h, green, dark);
		b.torso.add(.3, green, and(ell(0, 25.2, -.1, 4.7, 1.7, 2.9), above(23.9))).bump(above(23.8), .3, drape(.2, .9)).add(.04, gold, cyl('z', 0, 24.9, 2.75, .5, .2, .08));
		b.cape(green, dark, 25.2, 19, 3.6, -2.8);
		return b;
	}

	static Body revolverheld() {
		Body b = new Body();
		b.hat = .95;
		b.top = 32.4;
		Mat coat = m(0x5E4630, LEATHER).worn(.18, .6), shirt = m(0xC9BBA0, CLOTH), vest = m(0x2A2420, LEATHER), lea = m(0x3A2212, LEATHER).worn(.15, .9), skin = m(0xC58B66, SKIN), jean = m(0x2F3D55, CLOTH).worn(.14, .8), red = m(0xA02A20, CLOTH), silver = m(0xC9CDD4, METAL), hr = m(0x3A281A, FUR);
		b.torso(shirt, .14, 1).bump(all(), 0, folds(.1, .6)).layer(.2, .06, vest, and(below(25.6), (x, y, z) -> z < 0 ? -1 : .16 + Math.max(0, y - 22) * .3 - Math.abs(x)));
		b.torso.layer(.40, .08, coat, and(below(26.7), (x, y, z) -> z < 0 ? -1 : 2.0 + (26 - y) * .04 - Math.abs(x))).add(.04, silver, and(any(0, rot(box(2.7, 22.9, 2.45, .5, .5, .14, .05), 2.7, 22.9, 2.4, 0, 20, 0), rot(box(2.7, 22.9, 2.45, .5, .5, .14, .05), 2.7, 22.9, 2.4, 0, 20, 45))));
		b.torso.add(.15, red, and(skin(ell(0, 26.2, .2, 2.0, 1.1, 2.0), .3), all()), rot(and(ell(0, 25.1, 2.0, 1.3, 1.5, .4)), 0, 25, 2, -12, 0, 0)).bump(above(24.5), .4, folds(.13, 1));
		b.belt(lea, silver, 17.3, .5);
		b.torso.layer(.3, .08, lea, (x, y, z) -> Math.abs(y - 16.3 - x * .18) - .42);
		b.leg(jean, .2, 1).bump(all(), 0, folds(.13, .5)).add(.15, lea, box(3.75, 13.6, .2, .5, 2.0, .85, .3)).add(.05, silver, box(3.85, 15.9, -.2, .22, .6, .3, .08)).add(.05, m(0x6A4020, BONE), rot(box(3.9, 16.9, -.7, .26, .8, .36, .15), 3.9, 16.6, -.5, -25, 0, 0));
		b.skirt(coat, 17.4, 4.2, 3.55, .10, 2.8, .3, 6);
		b.arm(coat, .32, 1).bump(all(), 0, folds(.14, .55)).layer(.1, .04, lea, between(14.7, 15.5));
		b.hand(lea, .07);
		b.boot(lea, m(0x140C08, RUBBER), 6.2, .1).add(.05, lea, box(2.2, .35, -1.0, .75, .5, .55, .1)).add(.03, silver, torus('z', 2.2, 1.5, -1.9, .4, .11), cap(2.2, 1.5, -1.2, 2.2, 1.5, -1.9, .13, .13));
		Part h = b.face(skin, 0x5A7A8A, hr);
		size(h, 5.2, 25.4, 35.8, -5.2, 5.6);
		haar(h, hr);
		h.add(.08, hr, mx(tube(.1, p(.1, 28.5, 2.45, .18), p(.8, 28.35, 2.25, .17), p(1.05, 27.5, 1.9, .12)))).paint(m(0x8E6248, SKIN), and(below(28.9), front(0), above(26.9)));
		Mat hat = m(0x4A3320, LEATHER).worn(.14, .7);
		h.add(.1, hat, and(any(.5, ell(0, 31.6, -.2, 2.2, 2.9, 2.5)), above(30.9))).cut(.5, null, ell(0, 35, -.2, .75, 1.3, 2.6)).add(.12, hat, (x, y, z) -> {
			double r = Math.hypot(x, (z + .2) * .88), up = 31.0 + .075 * x * x * step(1, 4, Math.abs(x)) - .035 * z * Math.abs(z) * .7;
			return Math.max(Math.abs(y - up) * .75 - .15, r - 4.5) * .85;
		}).layer(.1, .03, vest, between(31.25, 31.95)).add(.03, silver, box(0, 31.6, 2.45, .3, .3, .2, .06));
		return b;
	}

	// ------------------------------------------------------------ Zukunft
	static Body cyborg() {
		Body b = new Body();
		b.fine = .9;
		Mat skin = m(0xC08A6A, SKIN), steel = m(0x8A919C, METAL), dark = m(0x23262D, CARBON), red = m(0x2EE0C8, GLOW), jacket = m(0x4A2A1C, LEATHER).worn(.1, .8), pants = m(0x2C2E36, CLOTH), chrome = m(0xC6CCD6, CHROME), hr = m(0x1A1614, FUR);
		b.torso(dark, .12, 1.02).layer(.34, .08, jacket, and(below(26.4), (x, y, z) -> z < 0 ? -1 : .7 + Math.max(0, y - 20) * .2 - Math.abs(x))).bump(and(below(25)), .6, folds(.08, .6));
		b.torso.add(.05, steel, cyl('z', 0, 22.9, 2.25, .85, .35, .12)).add(.02, red, cyl('z', 0, 22.9, 2.5, .5, .2, .08)).add(.03, steel, mx(box(2.0, 25, 2.1, .35, .2, .3, .06)), mx(box(2.5, 19.5, 2.25, .5, .12, .2, .05)));
		b.belt(dark, steel, 17.3, .45);
		// rechts und links: Metallarm mit Kolben
		b.arm(dark, -.28, .98).add(.08, steel, sph(4.9, 24.3, 0, 1.55), and(cap(5, 23, 0, 5.4, 20.4, -.1, 1.28, 1.08), (x, y, z) -> 5.0 - x)).cut(.06, BLACK, and(skin(sph(4.9, 24.3, 0, 1.55), .09), skin(sph(6.2, 24.5, 0, .8), .08))).add(.05, chrome, cap(5.0, 22.8, 1.0, 5.4, 18.6, .8, .22, .22), cap(5.0, 22.8, -1.0, 5.4, 18.6, -1.0, .22, .22)).add(.08, steel, cyl('x', 5.55, 19.5, -.15, .9, 1.05, .2), and(cap(5.6, 18.6, 0, 6, 15, .5, 1.22, .92), between(14.9, 18.2))).cut(.05, BLACK, and(cap(5.6, 18.6, 0, 6, 15, .5, 1.6, 1.3), skin((x, y, z) -> z - .3, .1), between(15.4, 17.8))).add(.02, red, cyl('x', 6.6, 19.5, -.15, .35, .12, .04));
		b.hand(steel, .02).bump(below(13.3), .1, (x, y, z) -> .05 * Math.sin(y * 8)).paint(dark, skin((x, y, z) -> y - 13.15, .1));
		b.leg(pants, .22, 1).bump(all(), 0, folds(.12, .5)).add(.08, steel, sph(2.15, 9.2, .5, 1.25)).add(.02, red, cyl('z', 2.15, 9.2, 1.7, .3, .12, .04));
		b.boot(m(0x15161A, LEATHER), m(0x3A3D46, RUBBER), 5.6, .18).add(.05, steel, and(ell(2.25, 1, 1.2, 1.15, 1.05, 2.1), front(1.6))).layer(.1, .04, steel, between(4.7, 5.1));
		Part h = b.face(skin, 0x4A5A6A, hr);
		size(h, 3.4, 25.4, 34, -4, 4);
		haar(h, hr);
		F half = (x, y, z) -> .12 * Math.sin(y * 3) + .15 - x;
		h.layer(.05, .03, steel, and(half, front(-.6), between(27, 31.3))).cut(.05, BLACK, and((x, y, z) -> x < .2 ? 9 : Math.abs(y - 30.75 + .2 * x) - .05, front(0)), and(half, (x, y, z) -> Math.abs(y - 28.7 - .1 * x) - .05, front(0))).add(.03, dark, and(cyl('z', .78, 29.7, 1.95, .58, .35, .1))).add(.02, red, sph(.78, 29.7, 2.15, .27)).add(.03, chrome, cap(1.5, 27.6, 1.2, 1.9, 29, .3, .12, .12), cyl('x', 1.95, 29.6, 0, .55, .2, .08));
		h.add(.05, dark, tube(.05, p(1.0, 26.6, -1, .2), p(1.5, 25.6, -1.2, .2)), tube(.05, p(-1.0, 26.6, -1, .2), p(-1.5, 25.6, -1.2, .2)));
		return b;
	}

	static Body raumkommando() {
		Body b = new Body();
		b.soft = false;
		b.hat = .9;
		b.top = 33;
		Mat arm = m(0xC9CBD0, PLASTIC).worn(.1, .9), dark = m(0x1A1C26, CARBON), steel = m(0x5C6270, METAL), glow = m(0x9A5CFF, GLOW), edge = m(0x4A2A86, PLASTIC);
		b.torso(dark, .3, 1.06);
		b.torso.add(.15, arm, and(box(0, 23.1, .1, 4.3, 2.6, 2.9, 1.0), all()), mx(box(1.9, 23.4, 2.3, 1.7, 1.6, .9, .5))).cut(.06, BLACK, and(wide(.12), front(2), above(21)), mx(box(2.0, 21.6, 3.2, 1.0, .12, .4, .04)), mx(box(2.0, 21.2, 3.2, 1.0, .12, .4, .04))).add(.03, glow, box(0, 24.5, 3.05, .35, .35, .2, .08));
		for (int i = 0; i < 3; i++) b.torso.add(.06, i == 1 ? steel : arm, box(0, 19.9 - i * 1.15, .2, 2.9 - i * .05, .48, 2.3, .35));
		b.torso.add(.1, arm, and(ell(0, 15.9, 0, 3.6, 1.9, 2.6), all())).add(.1, steel, box(0, 17.1, 0, 3.5, .45, 2.5, .3)).add(.1, arm, box(0, 22.8, -3.5, 2.9, 3.2, 1.3, .6)).cut(.05, dark, mx(cyl('z', 1.5, 21.6, -4.8, .85, .5, .1))).add(.02, glow, mx(cyl('z', 1.5, 21.6, -4.5, .55, .1, .05))).add(.1, dark, torus('y', 0, 25.9, 0, 2.0, .5));
		b.arm(dark, .1, 1.05).add(.1, arm, ell(5.3, 24.5, 0, 2.3, 1.9, 2.45)).cut(.1, null, and(ell(5, 22.4, 0, 2.1, 1.1, 2.6), below(22.9))).add(.04, edge, and(skin(ell(5.3, 24.5, 0, 2.34, 1.94, 2.49), .1), skin((x, y, z) -> y - 24.2, .18))).add(.1, arm, and(cap(5.1, 22, 0, 5.4, 20.4, -.1, 1.45, 1.3)), and(cap(5.6, 18.6, 0, 6, 15.2, .5, 1.75, 1.45), between(14.9, 18.7))).cut(.05, BLACK, and(box(7.0, 17, .3, .5, 1.1, .16, .04))).add(.02, glow, box(7.0, 17, .3, .2, .9, .08, .03)).add(.08, steel, cyl('x', 5.55, 19.5, -.2, .9, 1.25, .2));
		b.hand(dark, .16).layer(.12, .05, arm, and((x, y, z) -> 6.1 - x, above(12.9)));
		b.leg(dark, .15, 1).add(.1, arm, and(any(.4, cap(2.15, 15.4, .2, 2.15, 11, .3, 2.0, 1.65)), between(10.8, 15.4)), and(any(.4, cap(2.15, 8, .2, 2.2, 2.6, -.2, 1.75, 1.6)), between(2.4, 8))).add(.1, steel, ell(2.15, 9.4, .9, 1.15, 1.15, 1.1)).cut(.05, BLACK, and(front(1), skin((x, y, z) -> y - 5.6, .1))).add(.02, glow, box(2.15, 13.4, 1.95, .5, .12, .2, .04));
		b.boot(arm, dark, 3, .36).add(.05, steel, and(ell(2.25, .9, 1.4, 1.5, 1.2, 2.2), front(2)));
		Part h = skull(b, .14, 3.8, 25, 34.2, -4.2, 4.6);
		h.add(.2, arm, any(.9, ell(0, 30.3, -.5, 2.35, 2.5, 3.1), ell(0, 28.2, .4, 1.95, 1.9, 2.2))).cut(.05, null, below(26.3)).add(.25, dark, and(any(.4, ell(0, 28.9, 1.2, 1.75, 2.3, 1.75)), front(.6)));
		// drei runde Linsen statt Visier
		for (double[] q : new double[][]{{.85, 29.9, 2.25, .58}, {-.85, 29.9, 2.25, .58}, {0, 28.5, 2.65, .46}}) h.add(.05, steel, cyl('z', q[0], q[1], q[2] + .15, q[3] + .16, .45, .1)).add(.02, glow, ell(q[0], q[1], q[2] + .6, q[3] * .8, q[3] * .8, .16));
		h.add(.08, edge, and(wide(.35), ell(0, 30.5, -.6, 2, 2.75, 3.35), above(30.6))).add(.08, steel, mx(cap(2.2, 29.2, -.4, 2.5, 32.9, -2.0, .3, .12)), mx(cyl('x', 2.2, 29.2, -.4, .8, .35, .15))).add(.05, dark, mx(tube(.1, p(.7, 27.4, 2.2, .28), p(1.7, 26.5, 1.2, .28), p(1.6, 25.7, -.6, .28))));
		return b;
	}

	static Body plasma() {
		Body b = new Body();
		b.hat = .72;
		Mat core = m(0x0E1030, SKIN), bolt = m(0x7A5CFF, GLOW), hot = m(0x8FE8FF, GLOW), ring = m(0xC9CDE0, CHROME);
		F lines = (x, y, z) -> cells(x * .8, y * .55, z * .8) - .10, fine = (x, y, z) -> cells(x * .8, y * .55, z * .8) - .045;
		b.torso(core, .05, 1.04);
		b.abs(.9);
		b.torso.paint(bolt, lines).paint(hot, fine).add(.25, hot, sph(0, 23, 1.75, .85)).add(.03, ring, torus('z', 0, 23, 2.3, 1.15, .18));
		b.arm(core, .05, 1.04).paint(bolt, lines).paint(hot, fine).add(.04, ring, torus('y', 5.1, 22, 0, 1.55, .16), torus('y', 5.9, 15.6, .4, 1.15, .16));
		b.biceps(core, .7);
		b.arm.paint(bolt, lines).paint(hot, fine);
		b.hand(bolt, .04).paint(hot, below(12.6));
		b.leg(core, .05, 1.03).paint(bolt, lines).paint(hot, fine).add(.04, ring, torus('y', 2.15, 11.4, .3, 1.7, .16));
		b.boot(core, hot, 2.4, .02).paint(bolt, lines);
		Part h = b.face(core, 0xFFFFFF, null);
		size(h, 3.4, 25.4, 38, -5, 4);
		h.paint(bolt, and((x, y, z) -> cells(x * 1.1, y * .8, z * 1.1) - .09, any(0, back(.5), above(30.6)))).paint(hot, mx(sph(.76, 29.68, 1.52, .56)));
		for (int i = 0; i < 9; i++) {
			double a = i * 2.4, r = .35 + .13 * i, l = 4.6 - i * .28;
			h.add(.35, i % 3 == 0 ? hot : bolt, tube(.3, p(Math.sin(a) * r, 31.2, -.4 + Math.cos(a) * r, .62), p(Math.sin(a) * r * 1.5, 31.4 + l * .5, -.7 + Math.cos(a) * r * 1.4, .42), p(Math.sin(a + .5) * r * 1.3, 31.4 + l, -1.5 + Math.cos(a) * r, .05)));
		}
		return b;
	}

	static Body cybersamurai() {
		Body b = new Body();
		b.hat = .84;
		b.top = 32.8;
		Mat lack = m(0x14161E, PLASTIC), carb = m(0x22252E, CARBON), neon = m(0xFF2E7E, GLOW), cy = m(0x2EE6FF, GLOW), steel = m(0x8C94A2, CHROME), cloth = m(0x1B1A28, CLOTH);
		b.torso(carb, .2, 1.04).add(.25, lack, and(ell(0, 22.3, 0, 4.6, 4.8, 3.0), between(18.4, 25.4))).bump(between(18.4, 23), .1, (x, y, z) -> .15 * Math.abs(Math.sin(y * 2.6)) - .07).paint(neon, and(between(18.6, 23), (x, y, z) -> Math.abs(Math.sin(y * 2.6)) - .09)).add(.03, steel, cyl('z', 0, 24.1, 2.55, .9, .4, .12)).add(.02, cy, and(skin(cyl('z', 0, 24.1, 2.9, .6, .15, 0), .09), front(2.9)));
		b.belt(cloth, steel, 17.5, .6);
		b.skirt(lack, 17.2, 10.6, 3.6, .11, 0, .02, 3).cut(.06, null, (x, y, z) -> Math.max(Math.abs(Math.sin(Math.atan2(x, z) * 3.5 + Math.PI / 2)) - .13, y - 16.5)).bump(all(), 0, (x, y, z) -> .12 * Math.abs(Math.sin(y * 2.4)) - .06).paint(neon, below(11.0));
		b.arm(carb, .14, 1.02);
		for (int i = 0; i < 4; i++) b.arm.add(.02, i == 3 ? steel : lack, rot(box(5.95 + i * .15, 25.1 - i * 1.15, 0, .3, .68, 2.25 + i * .08, .2), 5.9, 25, 0, 0, 0, 6));
		b.arm.paint(cy, and((x, y, z) -> 6.1 - x, between(20.9, 21.25))).add(.1, lack, and(cap(5.6, 18.6, 0, 5.95, 15, .5, 1.45, 1.15), between(14.8, 18.5))).paint(neon, and((x, y, z) -> Math.abs(z - .2) - .12, (x, y, z) -> 6 - x, between(15.2, 18)));
		b.hand(carb, .1);
		b.leg(cloth, .45, 1.05).bump(between(8, 17), 1, folds(.18, .5)).add(.1, lack, and(any(.4, cap(2.15, 8.8, .35, 2.2, 2.2, -.2, 1.75, 1.4)), between(2.3, 9))).paint(cy, and((x, y, z) -> Math.abs(x - 2.15) - .12, front(.8), between(3, 8.2)));
		b.boot(lack, neon, 2.8, .14);
		Part s = b.part(FigMesh.BODY, FigMesh.RIGID, .17, -6.5, 14, -4.6, 6.5, 34, -1.7).thin();
		s.add(.02, lack, rot(box(0, 20.9, -3.1, .5, 6.6, .28, .2), 0, 22, -3, 0, 0, 35)).add(.02, neon, rot(box(.52, 20.9, -3.1, .1, 6.2, .12, .04), 0, 22, -3, 0, 0, 35)).add(.02, steel, rot(cyl('y', 0, 27.7, -3.1, .9, .14, .05), 0, 22, -3, 0, 0, 35)).add(.02, cloth, rot(cap(0, 28, -3.1, 0, 32, -3.1, .36, .36), 0, 22, -3, 0, 0, 35)).paint(neon, rot((x, y, z) -> y < 28 ? 9 : Math.abs(Math.sin(y * 4)) - .2, 0, 22, -3, 0, 0, 35));
		Part h = skull(b, .14, 5.4, 25, 37.4, -4.9, 4.4);
		h.add(.4, lack, ell(0, 29.7, -.1, 2.3, 2.7, 2.65), cap(0, 25.8, -.3, 0, 28, -.2, 1.3, 1.2)).add(.3, lack, cap(0, 27.6, 1.4, 0, 27.2, 2.2, 1.2, .7)).cut(.05, BLACK, and(ell(0, 29.6, 1.6, 2.2, .75, 1.6), front(.8))).add(.02, neon, and(ell(0, 29.65, .6, 2.05, .24, 2.1), front(.9))).cut(.04, BLACK, mx(rot(box(.55, 27.4, 2.8, .09, .5, .4, .03), .5, 27.4, 2.8, 0, 0, 18)));
		for (int i = 0; i < 3; i++) h.add(.02, i == 1 ? steel : lack, and(skin(ell(0, 30.9 - i * .85, -.2, 3.25 + i * .45, 1.9, 3.4 + i * .45), .16), between(29.3 - i * .85, 30.2 - i * .85), (x, y, z) -> z - .9 + Math.abs(x) * .1));
		h.add(.1, lack, and(ell(0, 30.3, -.15, 2.85, 2.9, 3.05), above(30.45))).paint(neon, and(above(30.5), wide(.11))).add(.06, steel, mx(tube(.1, p(.3, 31.2, 2.9, .34), p(1.7, 32.6, 3.0, .28), p(2.5, 34.6, 2.3, .18), p(2.6, 36.6, 1.4, .04)))).paint(cy, mx(and(above(33.4), (x, y, z) -> 1.4 - x)));
		return b;
	}

	static Body kristall() {
		Body b = new Body();
		b.soft = false;
		b.hat = .74;
		b.top = 32.6;
		Mat am = m(0x8A3FD0, CHROME).tone((x, y, z) -> .6 + .9 * noise(x * .7, y * .7, z * .7)), deep = m(0x3A1466, PLASTIC), glow = m(0xF0A6FF, GLOW), rock = fleck(0x3A3644, BONE, .6, .8, 1);
		F cut = (x, y, z) -> -.42 * step(.35, 0, cells(x * .42, y * .34, z * .42)), vein = (x, y, z) -> cells(x * .42, y * .34, z * .42) - .05;
		b.torso(am, .2, 1.1).bump(all(), 0, cut).paint(glow, vein).add(.05, glow, ell(0, 22.9, 2.1, .7, 1.15, .6));
		b.arm(am, .16, 1.1).bump(all(), 0, cut).paint(glow, vein);
		b.leg(am, .16, 1.06).bump(all(), 0, cut).paint(glow, vein);
		b.hand(deep, .12).paint(glow, below(11.6));
		b.boot(rock, deep, 3, .2).bump(all(), 0, (x, y, z) -> .25 * (noise(x * 1.3, y * 1.3, z * 1.3) - .5));
		double[][] sp = {{4.6, 25.4, -.2, 6.9, 29.2, -.9, .85}, {5.6, 24.8, .6, 8.6, 27, .8, .6}, {4.2, 25.6, -1, 4.9, 30.2, -2.4, .7}};
		b.arm.hi = new double[]{10, 31, 3.6};
		for (double[] q : sp) b.arm.add(.05, am, kante(q));
		b.torso.lo[2] = -7.5;
		b.torso.add(.05, am, kante(0, 23.5, -1.5, 0, 27, -6.5, 1.0), mx(kante(1.4, 21.5, -1.5, 3.0, 23, -6, .8)), kante(0, 19, -1.5, 0, 20.4, -5.4, .7));
		b.torso.bump(back(-2.6), .3, (x, y, z) -> 0);
		Part h = skull(b, .13, 3.8, 25, 38, -4.6, 4);
		h.add(.3, am, ell(0, 29.8, -.1, 2.05, 2.3, 2.3), ell(0, 28.1, .7, 1.45, 1.3, 1.5)).add(.3, am, cap(0, 25.5, -.3, 0, 27.8, -.2, 1.3, 1.1)).bump(all(), 0, (x, y, z) -> -.25 * step(.3, 0, cells(x * .7 + 2, y * .6, z * .7))).cut(.1, deep, mx(rot(ell(.82, 29.7, 2.3, .62, .26, .6), .8, 29.7, 2.2, 0, 0, 16))).add(.02, glow, mx(rot(ell(.8, 29.7, 1.95, .5, .18, .3), .8, 29.7, 2.2, 0, 0, 16))).cut(.05, glow, ell(0, 27.9, 2.2, .7, .07, .3));
		h.add(.05, am, kante(0, 31, .6, 0, 37.2, -.2, .8), mx(kante(1, 31, .2, 2.2, 35.6, -.4, .7)), mx(kante(1.6, 30.6, -.4, 3.4, 33.4, -1, .5)), kante(0, 31, -1.2, 0, 34.6, -3.2, .7));
		return b;
	}

	/** Sechseckiger Kristall von a nach b. */
	static F kante(double... q) {
		double ux = q[3] - q[0], uy = q[4] - q[1], uz = q[5] - q[2], l = Math.sqrt(ux * ux + uy * uy + uz * uz), dx = ux / l, dy = uy / l, dz = uz / l, n = Math.hypot(dy, dz), ay = dz / n, az = -dy / n, bx = dy * az - dz * ay, by = dz * 0 - dx * az, bz = dx * ay - dy * 0, r = q[6];
		return (x, y, z) -> {
			double px = x - q[0], py = y - q[1], pz = z - q[2], t = px * dx + py * dy + pz * dz, u = py * ay + pz * az, v = px * bx + py * by + pz * bz;
			double hex = Math.max(Math.abs(u), Math.max(Math.abs(u * .5 + v * .866), Math.abs(u * .5 - v * .866)));
			return Math.max(Math.max(hex - r, hex + (t - l) * .75), -t) * .85;
		};
	}

	// ------------------------------------------------------------ Monster
	static Body zombie() {
		Body b = new Body();
		Mat skin = m(0x7C8A62, SKIN).tone((x, y, z) -> .66 + .6 * fbm(x * .9, y * .9, z * .9)), rot = m(0x6A1A16, SKIN), shirt = m(0x8C8F94, CLOTH).tone((x, y, z) -> .5 + .8 * fbm(x * .5, y * .5, z * .5)), blood = m(0x4A0E0C, CLOTH), jean = m(0x2C3A4E, CLOTH).worn(.3, .6), bone = m(0xD8CCAC, BONE), hr = m(0x2A241C, FUR);
		b.torso(skin, -.05, .97).add(.1, rot, ell(-1.9, 20.2, 1.2, 1.3, 1.7, 1.1));
		F holes = (x, y, z) -> .30 - fbm(x * .55 + 11, y * .5, z * .55 + 3);
		b.torso.layer(.30, .05, shirt, and(below(26), above(15.8), holes, (x, y, z) -> 1.5 - Math.hypot((x + 1.9) * .9, y - 20.2))).bump(all(), 0, folds(.13, .55)).paint(blood, and((x, y, z) -> Math.hypot(x + 1.7, y - 20) - 2.2 - .9 * noise(x * 1.6, y * 1.6, z), front(0), (x, y, z) -> 1.5 - Math.hypot((x + 1.9) * .9, y - 20.2)));
		for (int i = 0; i < 3; i++) b.torso.add(.05, bone, tube(.1, p(-3.2, 21 - i * .85, 1.0, .16), p(-2.1, 20.9 - i * .85, 2.0, .2), p(-1.0, 20.6 - i * .85, 2.15, .15)));
		b.arm(skin, -.1, .96).layer(.28, .05, shirt, (x, y, z) -> 20.9 + .9 * noise(x * 2, 0, z * 2) - y).bump(above(21), .3, folds(.12, .6)).add(.05, rot, ell(6.1, 17.6, .3, .6, 1.3, .7)).add(.03, bone, cap(6.35, 18.4, .2, 6.5, 16.8, .4, .2, .17));
		b.hand(skin, -.02);
		krallen(b, m(0x3A3424, BONE), .5);
		b.leg(jean, .22, .98).bump(all(), 0, folds(.14, .5)).cut(.1, skin, ell(2.2, 9.3, 1.9, .9, .8, .9)).cut(.1, null, below(0));
		b.boot(m(0x2A211A, LEATHER).worn(.25, 1), m(0x0C0A08, RUBBER), 2.6, 0);
		Part h = b.face(skin, 0xE8E6C8, null);
		h.paint(m(0xE9E4C0, EYE), mx(sph(.76, 29.68, 1.52, .54))).paint(m(0xA02A1A, EYE), mx(sph(.74, 29.68, 2.05, .11))).add(.1, hr, and(ell(0, 30.5, -.5, 1.98, 2.05, 2.35), (x, y, z) -> 31.3 - y - 1.5 * step(1.4, -.6, z), (x, y, z) -> .38 - fbm(x * 1.1, y * .9, z * 1.1 + 4))).bump(above(30), .3, (x, y, z) -> .06 * Math.sin(x * 9 + z * 2));
		h.cut(.12, rot, ell(-1.25, 28.35, 1.6, .55, .7, .7)).cut(.08, m(0x1A0706, SKIN), ell(0, 27.95, 2.15, .72, .26, .6)).add(.1, rot, ell(1.1, 30.9, 1.2, .5, .35, .5));
		for (int i = 0; i < 6; i++) h.add(.02, bone, cap(-.55 + i * .22, 28.15, 2.02, -.55 + i * .22, 27.92 - .05 * (i % 2), 2.04, .1, .07), cap(-1.3 + i * .18, 28.15 - .03 * i, 1.55 + .06 * i, -1.3 + i * .18, 27.9, 1.55 + .06 * i, .09, .07));
		h.bump(below(31), .5, (x, y, z) -> -.07 * step(.12, 0, cells(x * .9, y * .9, z * .9)));
		return b;
	}

	static Body vampir() {
		Body b = new Body();
		b.hat = .68;
		Mat skin = m(0xDCD3CE, SKIN), black = m(0x121117, CLOTH), red = m(0x8C0F1C, CLOTH).worn(.1, .4), vest = m(0x6A0E1A, CLOTH).tone((x, y, z) -> .8 + .35 * Math.abs(Math.sin(x * 2.4 + Math.sin(y * 2)) * Math.sin(y * 2.4))), white = m(0xF1EEE8, CLOTH), gold = m(0xD2A646, METAL), hr = m(0x0C0B0E, PLASTIC);
		b.torso(white, .1, .98).layer(.2, .06, vest, and(below(24.6), (x, y, z) -> z < 0 ? -1 : Math.max(0, y - 21.5) * .35 - Math.abs(x))).layer(.38, .08, black, and(below(26.6), (x, y, z) -> z < 0 ? -1 : 1.5 + Math.max(0, y - 19) * .12 - Math.abs(x)));
		for (int i = 0; i < 3; i++) b.torso.add(.02, gold, sph(0, 18.6 + i * 1.2, 2.45 + i * .1, .18));
		b.torso.add(.15, white, ell(0, 25.1, 1.95, .75, .85, .45), ell(0, 24, 2.3, .6, .9, .35)).bump(and(above(23), front(1.6), wide(1)), .2, (x, y, z) -> .1 * Math.sin(y * 7)).add(.03, gold, ell(0, 25.4, 2.5, .36, .36, .2)).add(.02, m(0xE01C2C, CHROME), ell(0, 25.4, 2.65, .22, .22, .15));
		b.skirt(black, 17.6, 7.5, 3.3, .07, 2.4, .2, 6);
		b.arm(black, .22, 1).bump(all(), 0, folds(.1, .6)).add(.08, white, and(cap(5.9, 15.6, .45, 6.05, 14, .6, .9, 1.15), between(14.2, 15.2)));
		b.hand(skin, -.03);
		krallen(b, m(0x2A2226, PLASTIC), .55);
		b.leg(black, .18, .95).bump(all(), 0, folds(.08, .5));
		b.boot(m(0x0B0A0D, PLASTIC), m(0x050507, RUBBER), 4.6, .02);
		Part h = b.face(skin, 0xD01818, m(0x0C0B0E, FUR));
		size(h, 4.6, 24.8, 33.6, -4.6, 4);
		h.add(.1, hr, and(ell(0, 30.35, -.4, 2.03, 2.1, 2.5), (x, y, z) -> 31.15 - y - 1.9 * step(1.5, -.6, z) - .75 * Math.exp(-x * x * 4), back(1.9))).bump(and(above(30), back(1.8)), .3, (x, y, z) -> .05 * Math.sin(x * 11)).add(.2, skin, mx(rot(cap(1.9, 29.6, -.1, 2.35, 30.7, -.5, .32, .06), 1.9, 29.6, 0, 0, 0, 0)));
		h.add(.03, m(0xFAF7EE, BONE), mx(cap(.33, 28.12, 2.22, .34, 27.62, 2.28, .10, .02))).paint(m(0xFF2A1E, GLOW), mx(sph(.74, 29.68, 2.02, .22))).paint(m(0x8A6A72, SKIN), mx(and(skin(ell(.76, 29.6, 2.1, .6, .42, .6), .1))));
		// hoher Kragen
		Part k = b.part(FigMesh.BODY, FigMesh.RIGID, .2, -5.4, 23.4, -4.4, 5.4, 31, 3.4).thin();
		F coll = (x, y, z) -> {
			double r = 2.5 + (y - 24) * .30, a = Math.hypot(x, z * 1.05 + .3);
			return Math.max(Math.abs(a - r) - .17, Math.max(z - 1.1 - Math.abs(x) * .15 - (26 - y) * .25, Math.max(23.9 - y, y - 29.6 + .25 * Math.abs(x) * 0 - .5 * Math.min(1.6, Math.abs(x) * .6)))) * .85;
		};
		k.add(0, black, coll).paint(red, (x, y, z) -> Math.hypot(x, z * 1.05 + .3) - 2.5 - (y - 24) * .30);
		b.cape(black, red, 25.4, 23, 4.2, -2.9);
		return b;
	}

	static Body mumie() {
		Body b = new Body();
		b.hat = .74;
		Mat band = m(0xCBB88E, CLOTH).tone((x, y, z) -> .78 + .3 * fbm(x * .4, y * .4, z * .4)), dark = m(0x3A2E20, SKIN), glow = m(0x6EFFB0, GLOW), gold = m(0xD0A040, METAL), blue = m(0x1F8AA8, PLASTIC);
		F w1 = (x, y, z) -> .26 * Math.pow(Math.abs(Math.sin((y + .34 * x + .25 * Math.sin(z * .9)) * 2.1)), .45) - .18, w2 = (x, y, z) -> .22 * Math.pow(Math.abs(Math.sin((y - .22 * x + .3 * Math.sin(z * 1.1)) * 2.3)), .45) - .16;
		Mat fuge = m(0x6A5836, CLOTH);
		b.torso(band, .14, 1.02).bump(all(), 0, w1).cut(.1, dark, ell(1.7, 20.8, 2.4, .8, .6, .8)).add(.1, gold, and(ell(0, 25, 0, 4.0, 1.5, 2.75), above(24.5), (x, y, z) -> 1.55 - Math.hypot(x, z * 1.1 + .1))).paint(blue, and(above(24.3), (x, y, z) -> Math.abs(Math.sin(Math.atan2(x, z) * 9)) - .4, between(24.5, 25.3))).add(.03, gold, ell(0, 23.3, 2.45, .75, .85, .3)).add(.02, blue, ell(0, 23.3, 2.7, .42, .55, .2));
		b.arm(band, .1, 1).bump(all(), 0, w2).cut(.1, dark, ell(6.5, 20.6, .4, .6, .6, .8)).add(.05, gold, torus('y', 5.85, 16.2, .35, 1.02, .22));
		b.hand(band, .06).bump(all(), 0, (x, y, z) -> .06 * Math.sin(y * 7 + z)).paint(dark, below(11.9));
		b.leg(band, .12, 1).bump(all(), 0, w1).cut(.1, dark, ell(2.9, 12.6, 1.5, .7, .7, .8));
		b.boot(band, m(0x8A7850, CLOTH), 2.6, .06).bump(all(), 0, (x, y, z) -> .07 * Math.sin(z * 5 + y * 3 + x));
		Part s = b.part(FigMesh.BODY, FigMesh.SKIRT, .22, -4.4, 6, -3.4, 4.4, 18, 4).thin().pivot(0, 17.5, 0).weight((x, y, z) -> step(17.5, 12, y));
		s.add(.05, band, tube(.1, p(-2.2, 17.6, 2.2, .3), p(-2.7, 14, 3.0, .36), p(-2.4, 10, 3.0, .3)), tube(.1, p(2.9, 17.4, -1.6, .3), p(3.4, 13, -2.4, .34), p(3.1, 8, -2.4, .28)));
		Part h = b.face(band, 0xFFFFFF, null);
		size(h, 3.4, 25.4, 34, -5.4, 4);
		h.layer(.14, .05, band, any(0, above(30.25), below(29.1), back(1.2), (x, y, z) -> 1.3 - x)).bump(any(0, above(30.25), below(29.1), back(1.2)), .1, (x, y, z) -> .15 * Math.pow(Math.abs(Math.sin((y - .35 * x + .3 * Math.sin(z * 1.4)) * 2.9)), .5) - .1).paint(fuge, and(any(0, above(30.25), below(29.1), back(1.2)), (x, y, z) -> Math.abs(Math.sin((y - .35 * x + .3 * Math.sin(z * 1.4)) * 2.9)) - .1)).paint(dark, and(between(29.15, 30.2), front(1.2), (x, y, z) -> x - 1.3)).add(.02, glow, mx(sph(.74, 29.68, 1.78, .33))).paint(BLACK, and(ell(0, 28.1, 2.3, .6, .1, .5)));
		h.add(.08, band, tube(.1, p(.8, 30.5, -2.5, .26), p(1.2, 29, -3.6, .3), p(.9, 26.8, -4.4, .22)));
		return b;
	}

	static Body kuerbis() {
		Body b = new Body();
		b.hat = 1;
		b.top = 33.4;
		Mat coat = m(0x2A2228, CLOTH).worn(.25, .6), patch = m(0x5A3A5E, CLOTH), straw = m(0xC9A04A, FUR), rope = m(0xA88A58, CLOTH), pants = m(0x3E3426, CLOTH).worn(.25, .6), pump = m(0xE0701A, SKIN).tone((x, y, z) -> .78 + .3 * Math.abs(Math.cos(Math.atan2(x, z + .1) * 5)) + .1 * noise(x, y, z)), fire = m(0xFFD040, GLOW), stem = m(0x4E5A24, LEATHER);
		b.torso(coat, .34, .98).bump(all(), 0, folds(.2, .5)).paint(patch, and(box(1.9, 20.6, 2.5, .9, .9, 1.2, .1), all())).paint(rope, and(skin(box(1.9, 20.6, 2.5, .9, .9, 1.4, .1), .07), (x, y, z) -> Math.abs(Math.sin(x * 9 + y * 9)) - .6)).layer(.32, .1, rope, between(16.9, 17.7)).bump(between(16.9, 17.7), .1, (x, y, z) -> .07 * Math.sin(Math.atan2(x, z) * 20 + y * 6)).add(.1, straw, tube(.1, p(.6, 17.2, 2.9, .3), p(.9, 15, 3.2, .2)));
		b.torso.add(.3, straw, torus('y', 0, 25.9, -.1, 2.0, .75)).bump(above(25), .3, (x, y, z) -> .28 * Math.sin(Math.atan2(x, z) * 17 + y * 3));
		b.skirt(coat, 17.2, 7.6, 3.4, .13, .9, .35, 7).cut(.1, null, (x, y, z) -> y - 8.2 - 2.4 * noise(x * .9, 1, z * .9));
		b.arm(coat, .30, .96).bump(all(), 0, folds(.17, .55)).cut(.1, null, (x, y, z) -> y - 15.4 - .9 * noise(x * 2, 1, z * 2)).add(.25, straw, cap(5.9, 16, .4, 6.05, 14.3, .6, .75, 1.15)).bump(below(15.6), .2, (x, y, z) -> .2 * Math.sin(Math.atan2(x - 6, z - .5) * 12));
		b.hand(m(0x5E4A2E, LEATHER), .03);
		krallen(b, m(0x3A2C1A, BONE), .8);
		b.leg(pants, .28, .94).bump(all(), 0, folds(.17, .5)).paint(patch, box(2.2, 11.5, 1.6, .8, .9, 1, .1)).add(.2, straw, torus('y', 2.18, 3.0, -.3, 1.0, .5)).bump(below(3.7), .2, (x, y, z) -> .2 * Math.sin(Math.atan2(x - 2.2, z + .3) * 13));
		b.boot(m(0x2E2016, LEATHER).worn(.2, 1), m(0x100A06, RUBBER), 2.6, .08);
		Part h = skull(b, .15, 4.4, 25.2, 37, -4.4, 4.6);
		h.add(.3, rope, cap(0, 25.6, -.2, 0, 27.4, 0, 1.0, .9)).add(0, pump, (x, y, z) -> {
			double a = Math.atan2(x, z + .1), rib = .30 * Math.pow(Math.abs(Math.sin(a * 5)), .6);
			return ell(0, 30, 0, 3.3, 2.75, 3.2).d(x, y, z) + .28 - rib + .55 * Math.exp(-(x * x + z * z) * .9) * (y > 30 ? 1 : .3);
		});
		h.cut(.05, fire, mx(and((x, y, z) -> Math.max(Math.abs(x - 1.15) * .8 + (y - 31.3) * .55, 30.3 + .25 * (x - 1.1) - y), front(1.4), (x, y, z) -> 2.35 - Math.hypot(x, z)))).cut(.05, fire, and((x, y, z) -> Math.abs(x) * .9 + (y - 29.9) * .8, above(29.45), front(1.4), (x, y, z) -> 2.5 - Math.hypot(x, z)));
		h.cut(.05, fire, and((x, y, z) -> {
			double c = 28.3 + .16 * x * x, s = .28 * Math.signum(Math.sin(x * 4.2));
			return Math.abs(y - c - s * .55) - .36;
		}, wide(2.1), front(1), (x, y, z) -> 2.2 - Math.hypot(x, z)));
		h.add(.25, stem, tube(.3, p(0, 32.0, 0, .75), p(.1, 33.4, -.1, .45), p(.7, 34.8, -.5, .4))).bump(above(32.5), .2, (x, y, z) -> .07 * Math.sin(Math.atan2(x, z) * 6));
		return b;
	}

	static Body golem() {
		Body b = new Body();
		b.soft = false;
		b.hat = .86;
		b.top = 32.4;
		Mat rock = fleck(0x77756E, BONE, .5, .95, .8), moss = fleck(0x4E6A2C, FUR, .6, .8, 1.2), rune = m(0x46D8FF, GLOW), dark = m(0x3E3C3A, BONE);
		F st = (x, y, z) -> .32 * (fbm(x * .8, y * .8, z * .8) - .5) - .28 * step(.2, 0, cells(x * .36 + 4, y * .36, z * .36));
		F gr = (x, y, z) -> .52 - fbm(x * .45 + 8, y * .45 - y * .012, z * .45);
		b.torso(rock, .55, 1.16).add(.5, rock, ell(0, 24, -.6, 5.2, 3, 3.1)).bump(all(), 0, st).paint(moss, and(above(22.5), gr)).cut(.08, rune, and(front(1.5), any(0, skin(cyl('z', 0, 22.6, 3, 1.25, 3, 0), .13), and(wide(.13), between(20, 25)), and((x, y, z) -> Math.abs(y - 22.6 - Math.abs(x) * .8) - .13, wide(1.3)))));
		b.torso.lo = new double[]{-9.4, 12.6, -6};
		b.torso.hi = new double[]{9.4, 28.6, 6};
		b.arm(rock, .5, 1.1).add(.5, rock, ell(5.5, 24.5, 0, 2.4, 2.3, 2.5), ell(5.95, 16.6, .3, 1.75, 2.4, 1.8)).bump(all(), 0, st).paint(moss, and(above(23.5), gr)).cut(.06, rune, and(skin((x, y, z) -> y - 17.4, .13), (x, y, z) -> 6 - x));
		b.hand(rock, .4).bump(all(), 0, (x, y, z) -> .2 * (noise(x * 1.5, y * 1.5, z * 1.5) - .5));
		b.leg(rock, .5, 1.05).add(.5, rock, ell(2.2, 5.4, 0, 1.75, 3.2, 1.85)).bump(all(), 0, st).paint(moss, and(below(7), gr));
		b.boot(dark, dark, 3, .55).bump(all(), 0, st);
		Part h = skull(b, .15, 4, 24.8, 34, -4, 4.4);
		h.add(.4, rock, box(0, 29.5, -.1, 2.2, 2.35, 2.2, .8), cap(0, 25, -.3, 0, 27.5, -.2, 1.9, 1.7)).add(.25, rock, box(0, 30.7, 2.0, 2.1, .5, .65, .3), box(0, 27.7, 1.7, 1.6, .7, .8, .4), cap(0, 30.2, 2.2, 0, 28.9, 2.6, .35, .5)).bump(all(), 0, (x, y, z) -> .3 * (fbm(x * 1.1, y * 1.1, z * 1.1) - .5) - .16 * step(.2, 0, cells(x * .5, y * .5 + 3, z * .5))).cut(.1, BLACK, mx(ell(1.0, 29.7, 2.4, .62, .4, .7))).add(.02, rune, mx(ell(1.0, 29.7, 1.85, .42, .25, .3))).cut(.06, BLACK, ell(0, 28.25, 2.6, 1.1, .1, .5)).paint(moss, and(above(30.9), gr));
		return b;
	}

	/** El Silbón, der Pfeifer aus der Sage: lang und dürr, Strohhut, Poncho und ein Sack voller Knochen. */
	static Body silbon() {
		Body b = new Body();
		b.fine = .85;
		b.hat = .95;
		b.top = 33.4;
		Mat haut = m(0x94A39A, SKIN).tone((x, y, z) -> .78 + .5 * fbm(x * .9, y * .9, z * .9)), hemd = m(0xC2AE86, CLOTH).worn(.22, .5), hose = m(0x33485A, CLOTH).worn(.2, .6), poncho = m(0x2F6B62, CLOTH).worn(.16, .8), gelb = m(0xD9A640, CLOTH), rot = m(0xB8482E, CLOTH), seil = m(0x8A6A3C, CLOTH).tone((x, y, z) -> .8 + .25 * Math.sin((x + y + z) * 9)), sack = m(0x8C7A58, CLOTH).tone((x, y, z) -> .72 + .5 * fbm(x * .7, y * .7, z * .7) + .05 * Math.sin(x * 11) * Math.sin(y * 11)), kno = m(0xE4DCC2, BONE).tone((x, y, z) -> .78 + .35 * fbm(x, y, z)), nagel = m(0x2A2A26, BONE), glut = m(0xFFB43C, GLOW);
		b.torso(hemd, -.22, .92).bump(below(23), 1, folds(.22, .6));
		b.torso.paint(haut, above(26.3)).paint(m(0x5A4A32, CLOTH), and(front(1), wide(.10), between(17.5, 22)));
		// Poncho: läuft vorne und hinten spitz zu
		F spitz = (x, y, z) -> 19.6 + .95 * Math.abs(x) + .35 * noise(x * 2.2, 3, z) - y;
		b.torso.layer(.52, .12, poncho, and(spitz, below(26.4))).bump(above(20), .6, drape(.20, .9));
		b.torso.paint(gelb, skin((x, y, z) -> 20.9 + .95 * Math.abs(x) - y, .22)).paint(rot, skin((x, y, z) -> 21.9 + .95 * Math.abs(x) - y, .22));
		b.torso.add(.15, poncho, torus('y', 0, 26.1, -.1, 1.45, .42));
		b.torso.paint(hose, below(16.9));
		b.torso.layer(.25, .08, seil, between(16.7, 17.3)).add(.08, seil, sph(1.2, 17, 2.3, .42), tube(.05, p(1.2, 17, 2.4, .2), p(1.5, 16, 2.75, .2), p(1.6, 15.1, 2.75, .24)), tube(.05, p(1.2, 17, 2.4, .2), p(.9, 16.1, 2.75, .2), p(.8, 15.5, 2.75, .24)));
		// Sack voller Knochen auf dem Rücken
		Part s = b.part(FigMesh.BODY, FigMesh.RIGID, .27, -5.2, 12, -9.6, 5.4, 30.6, 3.6);
		s.add(1.2, sack, ell(.2, 17.4, -4.9, 3.5, 3.5, 2.9), ell(-.1, 20.6, -4.5, 2.9, 3.0, 2.4)).add(.8, sack, mx(ell(2.2, 16.2, -5, 1.6, 1.8, 1.7)), ell(1.0, 18.8, -6.4, 1.6, 1.5, 1.4), ell(-1.4, 17.2, -6.6, 1.3, 1.6, 1.2)).bump(below(23), 1, folds(.30, .6));
		s.add(.25, sack, and(skin(any(0, cap(0, 22.5, -4.2, 0, 26, -4.1, 1.7, 2.5)), .22), between(22.4, 25.2))).add(.05, seil, torus('y', 0, 22.9, -4.2, 1.95, .26));
		s.paint(poncho, and(box(1.9, 17.2, -7.6, 1.1, 1.0, 1.6, .1))).cut(.03, m(0x3A3020, CLOTH), and(skin(box(1.9, 17.2, -7.6, .95, .85, 3, .1), .05), (x, y, z) -> -Math.sin((x + y) * 9)));
		double[][] k = {{-.9, 22, -4.4, -1.7, 28.6, -4.8, .34}, {.7, 22, -4.9, 1.9, 27.4, -6, .32}, {.3, 22, -3.4, .5, 27.0, -3.1, .26}, {-1, 22, -3.6, -2.4, 26.6, -3.0, .24}};
		for (double[] q : k) s.add(.12, kno, cap(q[0], q[1], q[2], q[3], q[4], q[5], q[6], q[6]), sph(q[3] - q[6] * .9, q[4] + .1, q[5], q[6] * 1.45), sph(q[3] + q[6] * .9, q[4] + .1, q[5], q[6] * 1.45));
		s.add(.1, seil, tube(.1, p(1.6, 22.8, -3.2, .27), p(2.6, 26.6, -1.4, .27), p(2.4, 26.3, 1.7, .27), p(1.3, 23.6, 3.25, .27), p(-.4, 21.3, 2.95, .27), p(-2.2, 19, 2.6, .26), p(-3.5, 17.6, -.3, .26), p(-2.6, 17.2, -3.2, .26)));
		// dürre Arme, das Hemd reicht nur bis zum Unterarm
		b.arm(haut, -.36, .92).layer(.34, .08, hemd, (x, y, z) -> 17.2 + .9 * noise(x * 2.4, 1, z * 2.4) - y).bump(above(17), .8, folds(.18, .6));
		b.arm.layer(.44, .1, poncho, above(23.4)).paint(gelb, between(23.5, 23.9)).paint(rot, between(24.5, 24.9));
		Part n = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .15, 4.6, 8.6, -1.4, 7.4, 16.6, 3).mirror().thin().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		n.add(.35, haut, ell(6.0, 14.1, .6, .40, .95, .80), cap(5.9, 16.2, .4, 6, 14.6, .55, .46, .42));
		for (int i = 0; i < 4; i++) {
			double z = -.05 + i * .46, l = i == 0 || i == 3 ? .85 : 1;
			n.add(.12, haut, tube(.12, p(6.05, 13.4, z, .22), p(6.25, 13.4 - 1.5 * l, z - .02, .19), p(6.15, 13.4 - 2.8 * l, z, .18), p(5.85, 13.4 - 3.8 * l, z + .02, .12))).add(.03, nagel, cap(5.87, 13.4 - 3.7 * l, z, 5.68, 13.4 - 4.3 * l, z + .02, .13, .03));
		}
		n.add(.14, haut, tube(.12, p(5.85, 14.3, 1.3, .24), p(5.6, 13.2, 2.05, .19), p(5.55, 12.1, 2.2, .13)));
		// zerrissene Hose, nackte Füße
		b.leg(haut, -.42, .84).layer(.27, .08, hose, (x, y, z) -> 5.0 + 2.6 * noise(x * 1.9, 2, z * 1.9) - y).bump(above(5), .8, folds(.2, .55));
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .18, .4, -.8, -2.4, 4.2, 4.4, 4.4).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.7, haut, cap(2.18, 4.6, -.1, 2.2, 1.3, -.45, .44, .5), ell(2.2, .65, -.8, .62, .66, .72), cap(2.2, 1.1, -.2, 2.3, .45, 1.9, .52, .55));
		for (int i = 0; i < 5; i++) f.add(.12, haut, ell(1.62 + i * .33, .36, 2.75 - i * i * .05, i == 0 ? .26 : .19, .26, .5)).paint(nagel, and(sph(1.62 + i * .33, .5, 3.2 - i * i * .05, .17)));
		f.cut(.1, null, below(.03));
		// hageres Gesicht, glühende Augen, gespitzte Lippen
		Part h = b.face(haut, 0xFFB43C, null);
		size(h, 6.2, 25.4, 36.6, -6.2, 6.4);
		h.cut(.5, null, mx(ell(1.66, 28.3, 1.5, .62, 1.0, .9))).cut(.3, m(0x202A26, SKIN), mx(ell(.78, 29.72, 2.30, .56, .46, .42))).add(.03, glut, mx(sph(.76, 29.70, 1.84, .17)));
		h.add(.25, haut, ell(0, 28.1, 2.15, .55, .42, .45)).add(.10, m(0x6E6A62, SKIN), torus('z', 0, 28.1, 2.62, .26, .14)).cut(.04, m(0x120C0C, SKIN), cyl('z', 0, 28.1, 2.7, .17, .5, .05));
		Mat hr = m(0x1C1C1A, FUR);
		h.add(.2, hr, and(skin(ell(0, 29.9, -.5, 2.0, 2.3, 2.2), .22), (x, y, z) -> z - .35, (x, y, z) -> 27.0 + 1.0 * noise(x * 3, 1, z * 3) - y)).bump(and(below(30.8), back(.3)), .2, (x, y, z) -> .07 * Math.sin(x * 9 + z * 7));
		// zerfranster Strohhut
		Mat stroh = m(0xC9A050, CLOTH).tone((x, y, z) -> .74 + .16 * Math.sin(Math.hypot(x, z) * 13 + y * 9) + .38 * fbm(Math.atan2(z, x) * 7, y * 1.2, Math.hypot(x, z) * .8));
		h.add(.1, stroh, and(any(.5, ell(0, 31.8, -.2, 2.25, 2.7, 2.4)), above(30.9))).cut(.5, null, ell(.3, 35.0, 0, .9, 1.0, 1.7)).add(.12, stroh, (x, y, z) -> {
			double r = Math.hypot(x, z + .2), q = Math.atan2(z, x), up = 31.05 - .030 * r * r + .22 * Math.sin(q * 3 + 1) * step(2, 5, r), rand = 5.0 + .55 * noise(Math.cos(q) * 9, Math.sin(q) * 9, 1) - .25 * Math.max(0, Math.sin(q * 19 + 3 * Math.sin(q * 5)));
			return Math.max(Math.abs(y - up) * .8 - .14, r - rand) * .7;
		}).layer(.12, .03, poncho, and(between(31.4, 32.1), (x, y, z) -> Math.hypot(x, z + .2) - 3));
		// die gepfiffene Melodie
		Mat ton = m(0x9CF0D0, GLOW);
		double[][] v = {{3.4, 27.4, 3.9, .8}, {4.9, 28.9, 3.4, 1}, {-4.4, 28.2, 3.6, .85}};
		for (double[] q : v) h.add(.02, ton, rot(ell(q[0], q[1], q[2], .36 * q[3], .26 * q[3], .2), q[0], q[1], q[2], 0, 0, 20), cap(q[0] + .3 * q[3], q[1], q[2], q[0] + .3 * q[3], q[1] + 1.35 * q[3], q[2], .075, .075), cap(q[0] + .3 * q[3], q[1] + 1.35 * q[3], q[2], q[0] + .85 * q[3], q[1] + .95 * q[3], q[2], .1, .06));
		return b;
	}

	static Body pestdoktor() {
		Body b = new Body();
		b.hat = 1;
		b.top = 32;
		Mat coat = m(0x17161A, LEATHER).worn(.2, .6), lea = m(0x4A3220, LEATHER).worn(.2, .8), brass = m(0xB98A3E, METAL).worn(.1, 1), mask = m(0xCBBB98, LEATHER).worn(.22, .9), lens = m(0x9E1E14, CHROME), green = m(0x6EE04A, GLOW), dark = m(0x0C0B0E, CLOTH);
		b.torso(coat, .36, 1).bump(below(25.5), 1, folds(.16, .5)).cut(.04, dark, and(wide(.06), front(1), below(25))).add(.2, coat, and(ell(0, 25.1, 0, 4.9, 2.0, 3.0), above(23.4))).bump(above(23.2), .3, drape(.16, .9));
		for (int i = 0; i < 4; i++) b.torso.add(.02, brass, cyl('z', .45, 18.6 + i * 1.3, 2.6 + i * .08, .2, .2, .06));
		b.torso.layer(.18, .05, lea, and((x, y, z) -> Math.abs(x * .7 + (y - 21.5) * .7) - .36, below(25), above(16.5)));
		b.belt(lea, brass, 17.4, .45);
		for (int i = 0; i < 3; i++) b.torso.add(.05, i == 1 ? m(0xC03AD8, GLOW) : green, cyl('y', -2.9 + i * .85, 16.0, 2.35 - Math.abs(i - 2) * .22, .3, .75, .15)).add(.04, brass, cyl('y', -2.9 + i * .85, 16.95, 2.35 - Math.abs(i - 2) * .22, .2, .22, .05));
		b.torso.add(.1, lea, box(3.3, 15.8, 1.2, .7, 1.2, 1.1, .3));
		b.skirt(coat, 17.4, 2.2, 3.45, .12, .25, .4, 8);
		b.arm(coat, .34, 1).bump(all(), 0, folds(.15, .55)).add(.08, lea, and(cap(5.75, 17.8, .2, 6.05, 14.3, .6, 1.45, 1.35), between(14.3, 17.6)));
		b.hand(lea, .1);
		b.leg(dark, .2, .96);
		b.boot(coat, m(0x08070A, RUBBER), 5, .14);
		Part h = skull(b, .14, 5.4, 24.8, 37.4, -5.4, 8.6);
		h.add(.4, mask, ell(0, 29.6, -.1, 2.15, 2.5, 2.5), cap(0, 25.5, -.3, 0, 28, -.2, 1.55, 1.3)).add(.7, mask, tube(.6, p(0, 29.0, 1.6, 1.15), p(0, 28.8, 3.6, .78), p(0, 28.0, 5.8, .42), p(0, 26.9, 7.8, .08))).cut(.03, dark, and((x, y, z) -> Math.abs(y - 28.35 + Math.max(0, z - 2) * .22) - .04, front(2.4))).cut(.03, dark, mx(ell(.5, 29.0, 4.2, .2, .09, .3)));
		h.paint(lea, and(front(1.8), any(0, (x, y, z) -> Math.abs(z - 2.9) - .13, (x, y, z) -> Math.abs(z - 4.9) - .1))).add(.05, brass, mx(rot(cyl('z', 1.0, 29.95, 2.1, .78, .4, .12), 1, 29.9, 2, 0, 20, 0))).add(.02, lens, mx(rot(ell(1.0, 29.95, 2.4, .56, .56, .28), 1, 29.9, 2, 0, 20, 0))).layer(.1, .04, lea, and(any(0, (x, y, z) -> Math.abs(y - 30.2) - .2, (x, y, z) -> Math.abs(y - 27.9) - .2), back(1)));
		h.add(.15, coat, and(skin(any(.5, ell(0, 29.3, -.6, 2.75, 3.0, 2.9), ell(0, 26.2, -.3, 2.7, 1.5, 2.4)), .2), (x, y, z) -> z - .7 + .1 * Math.abs(x), below(31.3)));
		h.add(.1, coat, and(cyl('y', 0, 33.4, -.3, 2.25, 2.3, .25), all())).add(.1, coat, (x, y, z) -> Math.max(Math.abs(y - 31.3 - .03 * x * x + .012 * z * z) - .16, Math.hypot(x, z + .3) - 4.7) * .9).layer(.1, .03, lea, between(31.6, 32.4)).add(.03, brass, box(0, 32, 2.1, .42, .36, .15, .06));
		return b;
	}

	// ------------------------------------------------------------ Mythen
	static Body engel() {
		Body b = new Body();
		b.hat = .72;
		Mat plate = m(0xEDEFF4, CHROME), gold = m(0xE8B84A, METAL), cloth = m(0xF4F1EA, CLOTH), blue = m(0x3A6AC8, CLOTH), skin = m(0xDBA888, SKIN), hr = m(0xE2C27A, FUR), light = m(0xFFF2B0, GLOW), w = m(0xFFFFFF, CLOTH), w2 = m(0xE4E8F2, CLOTH), w3 = m(0xC9D2E6, CLOTH);
		b.torso(cloth, .18, 1.04).add(.2, plate, and(any(.6, ell(0, 23, .05, 4.2, 3.2, 2.7), ell(0, 19.8, .1, 3.2, 2.4, 2.2)), between(18.4, 25.5))).bump(and(front(.8), between(18.4, 25.4)), .4, (x, y, z) -> .25 * Math.exp(-x * x * 3)).layer(.1, .04, gold, any(0, skin((x, y, z) -> y - 18.6, .18), skin((x, y, z) -> y - 25.3, .18), and(front(1), skin((x, y, z) -> y - 21.4 - Math.abs(x) * .7, .16), below(25)))).add(.03, light, ell(0, 23.5, 2.85, .5, .7, .3));
		b.belt(blue, gold, 17.6, .55);
		b.skirt(cloth, 17.2, 4.2, 3.35, .10, 1.2, .35, 8).paint(gold, below(4.7));
		b.arm(cloth, .14, 1.02).bump(all(), 0, folds(.08, .6));
		for (int i = 0; i < 3; i++) b.arm.add(.02, i == 1 ? gold : plate, and(ell(5.1 + i * .08, 24.6 - i * .85, 0, 2.05 - i * .1, 1.75, 2.05 - i * .08), above(24.3 - i * .95)));
		b.arm.add(.08, plate, and(cap(5.6, 18.8, 0, 6, 15, .5, 1.3, 1.0), between(14.9, 18.5))).add(.04, gold, torus('y', 5.62, 18.5, 0, 1.28, .15), torus('y', 5.98, 15, .5, 1.02, .15));
		b.hand(skin, 0);
		b.leg(cloth, .14, 1).add(.1, plate, and(cap(2.15, 9.4, .3, 2.2, 2.2, -.3, 1.5, 1.1), between(2.1, 9.8))).add(.04, gold, torus('y', 2.15, 9.6, .3, 1.45, .17));
		b.boot(plate, gold, 2.6, .12);
		Part h = b.face(skin, 0x3E8AD8, hr);
		size(h, 3.9, 24.4, 36.6, -5, 4);
		haar(h, hr);
		h.add(.3, hr, ell(0, 28.3, -1.4, 2.1, 2.6, 1.4), tube(.4, p(0, 28, -2, 1.5), p(0, 25.2, -2.6, .9))).bump(and(back(.2), below(30.5)), .4, (x, y, z) -> .1 * Math.sin(x * 7 + y * .8)).add(.03, gold, and(skin(ell(0, 30.5, -.2, 2.14, 2.2, 2.52), .1), (x, y, z) -> Math.abs(y - 30.85) - .16));
		h.add(0, light, torus('y', 0, 35.2, -.3, 2.4, .2));
		federn(b, w3, w2, w, 1);
		return b;
	}

	static Body phoenix() {
		Body b = new Body();
		b.hat = .74;
		Mat red = fleck(0xB8281A, SCALE, .7, .6, .8), or = m(0xF07A1E, SCALE), fire = m(0xFFB52E, GLOW), hot = m(0xFFF0A0, GLOW), gold = m(0xE0A63C, METAL), claw = m(0x2A1810, PLASTIC);
		F fe = (x, y, z) -> {
			double v = y * 1.25, r = Math.floor(v), f = v - r, a = Math.atan2(x, z) * 7 + (r % 2) * 1.57;
			return .14 * (1 - f) * (.55 + .45 * Math.abs(Math.cos(a))) - .05;
		};
		b.torso(red, .16, 1.06).bump(all(), 0, fe).paint(or, and(front(.4), (x, y, z) -> Math.abs(x) - 2 + Math.max(0, 20 - y) * .2)).add(.05, gold, and(ell(0, 24.6, 0, 4.1, 1.7, 2.75), above(24), (x, y, z) -> 1.5 - Math.hypot(x, z))).add(.03, fire, ell(0, 23.5, 2.5, .6, .9, .35));
		b.belt(gold, hot, 17.3, .5);
		b.skirt(or, 17, 9.4, 3.35, .11, 0, .1, 5).cut(.06, null, (x, y, z) -> y - 9.8 - 2.2 * Math.abs(Math.sin(Math.atan2(x, z) * 6))).paint(fire, (x, y, z) -> y - 11 - 2.2 * Math.abs(Math.sin(Math.atan2(x, z) * 6)));
		b.arm(red, .12, 1.04).bump(all(), 0, fe).add(.05, gold, and(cap(5.6, 18.6, 0, 6, 15, .5, 1.24, .98), between(14.9, 18))).paint(fire, skin((x, y, z) -> y - 16.5, .15));
		b.hand(or, .05);
		krallen(b, claw, .9);
		b.leg(red, .1, 1.03).bump(above(8.6), .4, fe).paint(gold, below(8.2));
		pfote(b, m(0xD09A38, SCALE), claw, false);
		Part h = skull(b, .13, 3.4, 25, 38.5, -6.6, 5);
		h.add(.7, red, ell(0, 29.8, -.2, 1.95, 2.1, 2.25), cap(0, 25.6, -.4, 0, 28.4, -.2, 1.5, 1.35)).bump(all(), 0, (x, y, z) -> .6 * fe.d(x, y * 1.4, z)).add(.3, gold, tube(.3, p(0, 29.5, 1.7, .78), p(0, 29.4, 3.1, .55), p(0, 28.5, 4.3, .1))).add(.15, gold, cap(0, 28.5, 1.5, 0, 28.4, 3.1, .5, .16)).cut(.03, BLACK, and((x, y, z) -> Math.abs(y - 28.85) - .035, front(1.8), wide(.7)));
		augen(h, hot, .95, 30.1, 1.2, .42, false);
		h.add(.2, red, mx(rot(cap(.5, 30.75, 2.0, 1.5, 31.05, 1.0, .25, .3), .9, 30.8, 1.5, 0, 0, 6)));
		for (int i = 0; i < 6; i++) h.add(.25, i % 2 == 0 ? fire : or, tube(.3, p(0, 31.3 - i * .35, .4 - i * .5, .6), p((i % 2 - .5) * .8, 34 - i * .55, -.9 - i * .7, .42), p((i % 2 - .5) * 1.2, 37 - i * 1.0, -2.6 - i * .7, .05)));
		for (int i = -1; i <= 1; i++) b.part(FigMesh.BODY, FigMesh.TAIL, .26, -5, .6, -13, 5, 18, -.8).thin().pivot(0, 16, -1.6).weight((x, y, z) -> Math.pow(step(-1.6, -11, z), .8)).add(.3, i == 0 ? fire : or, tube(.5, p(i * .5, 16, -1.8, .8), p(i * 1.4, 10.5, -4.6, .75), p(i * 2.4, 5.2, -7.6, .6), p(i * 3.1, 3.4, -11, .12))).add(.1, hot, ell(i * 2.7, 4.3, -9.2, .75, .5, .9));
		federn(b, fire, or, red, 1);
		return b;
	}

	static Body zauberer() {
		Body b = new Body();
		b.hat = 1;
		b.top = 32;
		Mat robe = m(0x1C2A5C, CLOTH).worn(.14, .4), in = m(0x6E3AA0, CLOTH), gold = m(0xDDB24A, METAL), skin = m(0xD2A284, SKIN), hr = m(0xE6E6EA, FUR), star = m(0xFFE07A, GLOW), lea = m(0x4A2E1C, LEATHER), orb = m(0x6AD8FF, GLOW);
		b.torso(robe, .38, 1).bump(below(25.5), 1, drape(.22, .9)).layer(.14, .05, gold, and(front(.4), (x, y, z) -> Math.abs(Math.abs(x) - .75) - .16)).paint(in, and(front(.4), wide(.6))).add(.25, in, and(ell(0, 25.1, 0, 4.8, 1.8, 3.0), above(23.9))).paint(gold, and(above(23.7), below(24.25))).add(.04, gold, cyl('z', 0, 23.3, 2.95, .65, .2, .1)).add(.02, orb, sph(0, 23.3, 3.1, .42));
		b.belt(lea, gold, 17.5, .45);
		b.torso.add(.1, lea, box(-3.2, 15.9, 1.7, .7, 1.0, .7, .25)).add(.05, m(0x7A1E24, LEATHER), box(3.3, 15.6, 1.3, .45, 1.3, 1.0, .1)).add(.03, gold, box(3.78, 15.6, 1.3, .08, .4, .3, .05));
		b.skirt(robe, 17.4, .8, 3.4, .15, 0, .5, 9).paint(gold, below(1.5)).paint(gold, and(between(2.2, 4.6), (x, y, z) -> Math.abs(y - 3.4 - .8 * Math.sin(Math.atan2(x, z) * 12)) - .2));
		Part a = b.arm = b.part(FigMesh.ARM, FigMesh.BEND, .28, 1.8, 11.6, -4, 9.6, 28, 4.6).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> step(20.4, 18.4, y));
		a.add(.9, robe, ell(4.75, 24.3, 0, 1.7, 2.0, 1.8), cap(4.8, 24, 0, 5.5, 19.4, -.2, 1.5, 1.45), cap(5.5, 19.4, -.2, 6.0, 14.2, .2, 1.45, 2.2)).bump(all(), 0, drape(.28, .9)).cut(.1, null, below(13.9)).paint(gold, below(14.6)).cut(.15, in, cap(6.0, 12.8, .25, 5.8, 16.5, .1, 1.9, 1.0));
		b.hand(skin, 0);
		b.boot(lea, m(0x1A100A, RUBBER), 3, .06);
		Part h = b.face(skin, 0x4A8AD0, hr);
		size(h, 5.4, 18.4, 42, -6.6, 4.8);
		bart(h, hr, 4);
		h.add(.5, hr, tube(.5, p(0, 27, 1.9, .95), p(.1, 24, 2.9, .95), p(-.1, 21.4, 3.1, .6), p(.1, 19, 3.0, .08)), ell(0, 28, -1.3, 2.1, 2.7, 1.5), mx(tube(.3, p(1.8, 29, -.4, .55), p(2.1, 26.6, .2, .5), p(2.0, 24.6, .9, .15)))).bump(any(0, back(.2), below(27.5)), .4, (x, y, z) -> .1 * Math.sin(x * 6 + 2 * noise(x, y * .4, z)));
		// spitzer Hut, leicht geknickt
		h.add(.25, robe, tube(.9, p(0, 31.0, -.2, 2.35), p(0, 34, -.5, 1.7), p(.3, 37, -1.4, 1.05), p(1.0, 39.6, -3.0, .55), p(1.7, 40.4, -4.9, .08))).bump(above(32), .5, rings(.09, 2.2)).add(.1, robe, (x, y, z) -> Math.max(Math.abs(y - 31 - .018 * x * x * Math.signum(x) - .2 * Math.sin(Math.atan2(x, z) * 2)) - .16, Math.hypot(x, z + .2) - 4.7) * .85).layer(.12, .04, gold, between(31.3, 32.1)).add(.03, star, cyl('z', 0, 31.75, 2.5, .36, .15, .05));
		return b;
	}

	static Body baum() {
		Body b = new Body();
		b.hat = .9;
		b.top = 33;
		Mat bark = m(0x5A4028, LEATHER).tone((x, y, z) -> .55 + .9 * fbm(x * 1.2, y * .28, z * 1.2)), leaf = fleck(0x4E8A2A, FUR, .55, .9, 1.3), moss = fleck(0x6A8A34, FUR, .6, .7, 1.2), sap = m(0xFFC84A, GLOW), dark = m(0x2A1C12, LEATHER);
		F rind = (x, y, z) -> .42 * (Math.abs(fbm(x * 1.5 + 2, y * .25, z * 1.5) - .5) * -2.2 + .35);
		b.torso(bark, .28, 1.08).bump(all(), 0, rind).cut(.2, sap, ell(.1, 22.5, 2.6, .55, 1.4, .75)).add(.3, leaf, mx(ell(3.6, 26, -.4, 2.5, 1.2, 2.3)), ell(0, 25.6, -1.6, 3.4, 1.5, 1.4)).bump(above(24.4), .3, (x, y, z) -> .55 * (noise(x * 2.1, y * 2.1, z * 2.1) - .4)).paint(moss, and(below(20), (x, y, z) -> .5 - fbm(x * .6, y * .5, z * .6 + 5)));
		b.torso.add(.2, bark, tube(.3, p(-3, 17, 2, .35), p(-.5, 19, 2.7, .4), p(2.4, 21.6, 2.3, .3), p(3.7, 24, .8, .25)));
		b.arm(bark, .2, 1.05).bump(all(), 0, rind).add(.2, bark, tube(.2, p(5.9, 21, .4, .5), p(7.4, 22.4, .7, .28), p(8.1, 23.8, .5, .08)), tube(.2, p(6.2, 17, -.3, .4), p(7.5, 18, -.8, .22), p(7.9, 19.4, -1, .06))).add(.15, leaf, ell(8.0, 23.6, .5, .8, .6, .7), ell(7.8, 19.2, -1, .6, .5, .6));
		b.hand(bark, .05).bump(all(), 0, (x, y, z) -> .1 * Math.sin(x * 6 + z * 5 + noise(x, y, z) * 4));
		krallen(b, bark, 1.1);
		b.leg(bark, .26, 1.04).bump(all(), 0, rind).paint(moss, and(below(9), (x, y, z) -> .5 - fbm(x * .6, y * .5, z * .6 + 1)));
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .22, -.6, -1, -4, 5.4, 4.6, 5).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.6, bark, cap(2.2, 4.2, -.2, 2.2, 1.2, 0, 1.25, 1.45));
		double[][] w = {{.5, 3.6}, {2.3, 4.3}, {4.2, 3.2}, {4.7, .3}, {2.4, -3.2}};
		for (double[] q : w) f.add(.5, bark, tube(.3, p(2.2, 1.6, .2, .8), p((2.2 + q[0]) / 2, .9, q[1] * .6, .55), p(q[0], .1, q[1], .15)));
		f.bump(all(), 0, (x, y, z) -> .6 * rind.d(x, y, z)).cut(0, null, below(0));
		Part h = skull(b, .15, 6.2, 22.8, 40, -5, 4.6);
		h.add(.5, bark, ell(0, 29.6, -.1, 2.1, 2.7, 2.25), cap(0, 25, -.3, 0, 28, -.2, 1.75, 1.4)).add(.3, bark, mx(cap(.3, 30.55, 2.0, 1.6, 30.9, 1.4, .4, .4)), cap(0, 30.2, 2.1, 0, 28.8, 2.8, .3, .42)).bump(all(), 0, rind).cut(.15, dark, mx(ell(.85, 29.75, 2.3, .55, .36, .6))).add(.02, sap, mx(sph(.82, 29.75, 1.85, .27))).cut(.1, dark, ell(0, 27.95, 2.3, .85, .16, .6));
		h.add(.4, moss, ell(0, 27.0, 1.5, 1.3, .8, .9), mx(cap(.6, 26.9, 1.9, .8, 25.2, 2.3, .55, .1)), cap(0, 26.9, 2.0, 0, 24.5, 2.5, .6, .1)).bump(below(27.3), .3, (x, y, z) -> .15 * Math.sin(x * 6 + y));
		h.add(.25, bark, mx(tube(.3, p(1, 31.4, -.2, .6), p(2.6, 33.6, -.5, .45), p(3.2, 36.4, -.2, .3), p(4.6, 38.6, -.4, .08))), mx(tube(.3, p(2.5, 33.5, -.5, .38), p(4.3, 34.4, .2, .25), p(5.4, 36.2, .4, .06))), tube(.3, p(0, 31.8, -.8, .6), p(.3, 34.8, -1.6, .38), p(-.3, 37.2, -2, .07)));
		h.add(.2, leaf, ell(0, 32.1, -.9, 2.1, 1.1, 2.0), mx(ell(3.3, 36.3, -.2, 1.0, .7, .9)), mx(ell(5.0, 35.9, .4, .8, .6, .8)), mx(ell(4.3, 38.3, -.4, .9, .65, .8))).bump(above(31.6), .3, (x, y, z) -> .45 * (noise(x * 2.3, y * 2.3, z * 2.3) - .45));
		return b;
	}

	static Body minotaurus() {
		Body b = new Body();
		b.hat = .9;
		b.top = 32.4;
		Mat fur = fleck(0x5A3420, FUR, .55, .85, 1), dark = fleck(0x2E1A10, FUR, .6, .7, 1), skin = fleck(0x8A5A3C, SKIN, .75, .45, .9), horn = m(0xE0D2AE, BONE).tone((x, y, z) -> .7 + .07 * Math.abs(x)), gold = m(0xC89A3C, METAL), iron = m(0x565A62, METAL).worn(.2, 1), lea = m(0x3E2415, LEATHER), red = m(0x7A1A18, CLOTH);
		b.torso(skin, .2, 1.2).add(.6, skin, ell(0, 24.4, -.4, 5.0, 2.6, 2.8));
		b.abs(1.3);
		b.torso.paint(fur, any(0, back(-.9), above(25.2), (x, y, z) -> 3.9 - Math.abs(x))).bump(any(0, back(-.8), above(25)), .4, hair(1.2)).layer(.2, .06, lea, mx((x, y, z) -> Math.abs(x * .75 - (y - 20) * .52) - .42)).add(.04, iron, cyl('z', 0, 20, 2.55, .85, .3, .12));
		b.torso.layer(.36, .1, lea, between(16.3, 18)).add(.05, gold, cyl('z', 0, 17.1, 2.95, 1.2, .3, .15)).cut(.04, lea, and(skin(cyl('z', 0, 17.1, 3.2, .75, .4, 0), .1), front(3.1)));
		b.skirt(red, 16.6, 9.2, 3.5, .11, 1.4, .25, 6);
		b.arm(skin, .2, 1.14);
		b.biceps(skin, 1.5);
		b.arm.paint(fur, any(0, above(24.6), and(back(-.5), above(19)))).bump(above(24.4), .4, hair(1.1)).layer(.24, .07, iron, between(15, 18)).add(.05, horn, cap(6.7, 17.2, .2, 8.0, 17.8, .1, .34, .03), cap(6.9, 15.8, .4, 8.0, 16.1, .4, .3, .03));
		b.hand(skin, .14);
		b.leg(fur, .28, 1.14).bump(all(), 0, hair(1.1));
		huf(b, dark, m(0x1A1310, PLASTIC));
		Part h = skull(b, .15, 7.8, 24.2, 36.6, -4.6, 6);
		h.add(.8, fur, ell(0, 29.6, -.2, 2.2, 2.15, 2.4), ell(0, 26.7, -.9, 2.9, 2.3, 2.2)).add(.7, fur, cap(0, 29.3, 1.3, 0, 28.3, 3.7, 1.35, 1.0)).bump(all(), 0, hair(1)).add(.4, m(0x3A2620, SKIN), ell(0, 28.1, 4.25, 1.15, .9, .65)).cut(.1, BLACK, mx(ell(.5, 28.25, 4.85, .24, .2, .35))).cut(.06, BLACK, rot(ell(0, 27.5, 3.9, .95, .08, 1.0), 0, 27.5, 3.9, 6, 0, 0)).add(.03, gold, and(torus('z', 0, 27.55, 4.95, .55, .12), all()));
		augen(h, m(0xFF8A1E, GLOW), 1.25, 30.0, 1.5, .36, false);
		h.add(.25, dark, mx(cap(.6, 30.75, 2.1, 1.8, 30.8, 1.2, .35, .35)), ell(0, 31.6, .6, 1.4, .8, 1.4)).bump(above(31.2), .3, hair(2)).add(.2, fur, mx(rot(ell(2.9, 29.7, -.4, 1.25, .5, .3), 2, 29.7, 0, 0, 20, -14)));
		h.add(.2, horn, mx(tube(.4, p(1.5, 31.2, .1, .85), p(3.7, 31.9, .2, .75), p(5.8, 32.8, .9, .52), p(6.9, 34.6, 1.9, .28), p(6.9, 36, 2.6, .04)))).add(.04, gold, mx(rot(torus('x', 2.9, 31.65, .15, .8, .15), 2.9, 31.6, .1, 0, 0, 18)));
		schweif(b, fur, null, 0, false, p(0, 16, -1.8, .55), p(0, 12, -3.4, .4), p(.2, 7.5, -4.2, .32), p(0, 5.4, -4.8, .3)).add(.4, dark, ell(0, 4.4, -5, .7, 1.4, .7)).bump(below(5.8), .3, hair(1.4));
		return b;
	}

	// ------------------------------------------------------------ Tiere
	static Body tiger() {
		Body b = new Body();
		b.hat = .84;
		b.top = 32.3;
		F str = (x, y, z) -> Math.abs(Math.sin(y * 1.75 + 1.1 * Math.sin(Math.abs(x) * .9) + 2.2 * noise(x * .6, y * .6, z * .6))) - .30;
		Mat or = fleck(0xD8761E, FUR, .7, .6, 1), wh = m(0xEFE8DA, FUR), bl = m(0x1A1412, FUR), claw = m(0x2A2220, PLASTIC), gold = m(0xD8A840, METAL), red = m(0x8A1420, CLOTH), pink = m(0xC06A62, SKIN);
		b.torso(or, .24, 1.1).paint(bl, and(str, any(0, back(.3), (x, y, z) -> 2.1 - Math.abs(x)))).paint(wh, and(front(.6), (x, y, z) -> Math.abs(x) - 1.6 - .5 * noise(x, y, z))).bump(all(), 0, hair(.8));
		b.torso.layer(.34, .1, red, between(16.2, 18)).add(.04, gold, and(ell(0, 17.1, 0, 4.0, 1.6, 2.95), skin((x, y, z) -> Math.abs(y - 17.1) - .8, .12))).add(.04, gold, cyl('z', 0, 17.1, 2.9, .9, .3, .12)).add(.02, m(0x2AC07A, CHROME), sph(0, 17.1, 3.15, .45));
		b.skirt(red, 16.6, 9.8, 3.4, .11, 1.5, .24, 6).paint(gold, below(10.25));
		b.arm(or, .2, 1.08);
		b.biceps(or, .9);
		b.arm.paint(bl, and(str, (x, y, z) -> 5 - x + Math.abs(z) * .3)).bump(all(), 0, hair(.8)).layer(.2, .06, gold, between(20.6, 21.3)).layer(.2, .06, gold, between(15, 16.4));
		b.hand(wh, .14);
		krallen(b, claw, .8);
		b.leg(or, .2, 1.08).paint(bl, and(str, (x, y, z) -> 1.9 - x)).bump(all(), 0, hair(.8));
		pfote(b, wh, claw, true);
		Part h = skull(b, .13, 3.9, 24.6, 34.6, -4.2, 5);
		h.add(.8, or, ell(0, 29.7, -.2, 2.25, 2.1, 2.3), ell(0, 26.9, -.7, 2.3, 2.1, 2.0)).add(.5, wh, mx(ell(1.7, 28.3, .6, .95, 1.2, .9))).add(.5, or, cap(0, 29.9, 1.6, 0, 29.3, 3.0, .85, .6)).add(.4, wh, mx(ell(.55, 28.55, 2.9, .72, .58, .75)), ell(0, 27.65, 2.1, .8, .5, .9)).paint(wh, mx(ell(1.0, 30.75, 1.9, .55, .3, .9))).paint(bl, and(any(0, above(30.9), (x, y, z) -> 1.5 - Math.abs(x)), (x, y, z) -> Math.abs(Math.sin(y * 3.1 + Math.abs(x) * (y > 30.6 ? 1.6 : -.5) + .6 * noise(x, y, z))) - .33)).bump(all(), 0, hair(.6));
		h.add(.1, pink, and(ell(0, 29.35, 3.5, .45, .3, .3))).cut(.05, BLACK, and(wide(.05), between(28.3, 29.1), front(2.9)), ell(0, 28.15, 3.1, .75, .07, .7)).add(.03, m(0xF6F0E0, BONE), mx(cap(.5, 28.2, 3.25, .5, 27.55, 3.3, .13, .02)));
		augen(h, m(0xE8C030, EYE), .98, 30.05, 1.55, .40, false);
		h.add(.2, or, mx(rot(ell(1.75, 31.8, -.1, .85, .95, .35), 1.7, 31.5, 0, 0, 15, -28))).cut(.1, pink, mx(rot(ell(1.8, 31.85, .3, .5, .6, .28), 1.7, 31.5, 0, 0, 15, -28)));
		for (int i = 0; i < 3; i++) h.add(.01, m(0xF4F0E6, BONE), mx(cap(.95, 28.75 - i * .22, 3.15, 3.0, 29 - i * .5, 2.9, .05, .03)));
		schweif(b, or, bl, .8, true, p(0, 16, -1.8, .75), p(0, 10, -3.8, .68), p(0, 5, -6.4, .62), p(0, 3.6, -9.4, .58), p(0, 5.6, -11.8, .5)).paint(bl, (x, y, z) -> Math.abs(Math.sin(y * 1.1 - z * 1.1)) - .35);
		return b;
	}

	static Body hai() {
		Body b = new Body();
		b.hat = .8;
		b.top = 32.4;
		Mat grey = m(0x5A6E7E, SKIN).tone((x, y, z) -> .75 + .4 * fbm(x * .6, y * .6, z * .6)), belly = m(0xE2E6E4, SKIN), dark = m(0x33424E, SKIN), tooth = m(0xF7F3E6, BONE), gum = m(0x8A2A30, SKIN), strap = m(0x3A2A1E, LEATHER), coral = m(0x22303E, CLOTH), gold = m(0xC89A3C, METAL);
		F bel = and(front(.7), (x, y, z) -> Math.abs(x) - 2.3);
		b.torso(grey, .18, 1.14);
		b.abs(1);
		b.torso.paint(belly, bel).cut(.06, dark, mx(and((x, y, z) -> Math.abs(Math.sin((z + y * .25) * 3.2)) - .12, (x, y, z) -> 3.1 - Math.abs(x), between(23.2, 25.2), front(-.4)))).lo[2] = -8;
		b.torso.add(.5, grey, and((x, y, z) -> Math.max(Math.abs(x) - .32 - .05 * (z + 7), Math.hypot(y - 19.6, (z + 1) * .9) - 6), (x, y, z) -> y - 20.5 + (z + 2) * -.95 - 4.5, (x, y, z) -> 19.6 - y + (z + 2) * -.35, back(-1.4)));
		b.torso.layer(.26, .08, strap, between(16.4, 17.6)).add(.04, tooth, and(ell(0, 16.9, 0, 3.8, 1.2, 2.75), (x, y, z) -> Math.abs(Math.sin(Math.atan2(x, z) * 9)) - .35 + (17.4 - y) * .35, between(16.1, 17.5)));
		b.leg(coral, .34, 1.06).bump(above(9), 1, folds(.16, .5)).cut(.1, null, below(0)).paint(grey, below(9.3)).bump(below(9.1), .1, (x, y, z) -> -.3);
		b.skirt(coral, 16.9, 13, 3.4, .06, 0, .12, 6);
		b.arm(grey, .14, 1.1);
		b.biceps(grey, 1.1);
		b.arm.hi[0] = 11;
		b.arm.paint(belly, (x, y, z) -> x - 4.7).add(.3, grey, and(rot(ell(6.6, 17.6, -1.4, .28, 1.7, 1.9), 6.2, 17.6, -.6, 20, 0, 0), all())).layer(.16, .05, strap, between(20.9, 21.4));
		b.hand(grey, .1).add(.1, dark, and(box(6.05, 12.9, .75, .12, .9, .95, .1)));
		pfote(b, grey, dark, false);
		Part h = skull(b, .14, 4, 24.6, 35.4, -5, 6.6);
		h.add(.9, grey, ell(0, 29.9, -.3, 2.35, 2.2, 2.7), ell(0, 26.8, -.7, 2.9, 2.2, 2.2), cap(0, 30.1, 1.2, 0, 30.0, 4.9, 1.75, .5)).paint(belly, and((x, y, z) -> y - 29.3 - .1 * z, front(-.6), wide(3.4))).cut(.15, gum, rot(ell(0, 28.1, 2.6, 1.55, .72, 2.2), 0, 28.2, 1, 8, 0, 0)).add(.3, belly, rot(ell(0, 27.0, 1.3, 1.6, .5, 2.1), 0, 27, 1, 8, 0, 0));
		for (int i = 0; i < 11; i++) {
			double a = (i - 5) * .27, q = Math.sin(a) * 1.45, r = 1.5 + Math.cos(a) * 1.85;
			h.add(.02, tooth, cap(q, 28.95, r + .25, q * .97, 28.3, r + .15, .19, .02), cap(q * .96, 27.3, r - .1, q * .96, 27.9, r - .05, .17, .02));
		}
		h.add(.03, m(0x08080A, CHROME), mx(sph(1.72, 30.35, 1.6, .36))).cut(.05, dark, mx(ell(.55, 30.0, 5.0, .12, .1, .25))).add(.4, grey, and((x, y, z) -> Math.abs(x) - .25, (x, y, z) -> Math.max(y - 32.2 - (-z) * .7, Math.max(30.5 - y, Math.max(z + .1 * 0 - .6, -3.4 - z + (y - 31) * .15)))));
		schweif(b, grey, null, 0, false, p(0, 16, -1.6, 1.5), p(0, 11.5, -3.8, 1.15), p(0, 7.4, -6.4, .75), p(0, 5.6, -9, .45)).add(.3, grey, and(wide(.3), any(.2, rot(ell(0, 8.4, -10.4, 1, 3.6, .95), 0, 6, -9.4, -24, 0, 0), rot(ell(0, 4.0, -9.9, 1, 2.1, .8), 0, 5, -9.4, 32, 0, 0))));
		return b;
	}

	static Body falke() {
		Body b = new Body();
		b.hat = .76;
		Mat br = fleck(0x6A4526, SCALE, .65, .7, .9), lt = m(0xE8D6B0, SCALE).tone((x, y, z) -> Math.abs(Math.sin(y * 2.4)) < .25 && Math.abs(Math.sin(x * 3)) < .8 ? .45 : 1), dk = m(0x33221A, SCALE), yel = m(0xE8B020, SCALE), claw = m(0x17120E, PLASTIC), steel = m(0xA8B0BC, METAL), blue = m(0x1E4A78, CLOTH), gold = m(0xD0A040, METAL);
		F fe = (x, y, z) -> {
			double v = y * 1.3, r = Math.floor(v), f = v - r;
			return .14 * (1 - f) * (.55 + .45 * Math.abs(Math.cos(Math.atan2(x, z) * 7 + (r % 2) * 1.57))) - .05;
		};
		b.torso(br, .18, 1.06).paint(lt, and(front(.3), (x, y, z) -> Math.abs(x) - 2.4)).bump(all(), 0, fe).add(.1, steel, and(ell(0, 23.6, .05, 4.3, 2.6, 2.85), between(21.9, 25.3), (x, y, z) -> 21.9 + Math.abs(x) * .35 - y)).layer(.1, .04, gold, and(skin((x, y, z) -> y - 22.15 - Math.abs(x) * .35, .16), front(-9))).add(.03, gold, and(ell(0, 23.8, 2.9, .8, .5, .25)));
		b.belt(m(0x3A2616, LEATHER), gold, 17.3, .5);
		b.skirt(blue, 16.9, 9.6, 3.35, .10, 1.3, .22, 6).paint(gold, below(10.05));
		b.arm(br, .14, 1.03).bump(all(), 0, fe).add(.08, steel, and(ell(5.1, 24.6, 0, 2.05, 1.7, 2.05), above(24.2)), and(cap(5.6, 18.6, 0, 6, 15, .5, 1.25, 1.0), between(15, 18.3))).add(.03, gold, torus('y', 5.62, 18.2, 0, 1.24, .13));
		b.hand(yel, .03);
		krallen(b, claw, 1);
		b.leg(dk, .2, 1.05).bump(above(7.5), .5, fe).cut(0, null, below(0)).paint(yel, below(7)).bump(below(7), .3, (x, y, z) -> -.22 + .05 * Math.sin(y * 7));
		pfote(b, yel, claw, false);
		Part h = skull(b, .13, 3.4, 25, 34, -4.4, 5);
		h.add(.7, br, ell(0, 29.8, -.2, 2.0, 2.1, 2.3), cap(0, 25.6, -.4, 0, 28.4, -.2, 1.55, 1.4)).paint(lt, and(below(29.3), front(.2))).paint(dk, mx(and(ell(1.2, 28.9, 1.4, .42, 1.1, .8), below(29.9)))).bump(all(), 0, (x, y, z) -> .6 * fe.d(x, y * 1.4, z)).add(.3, yel, ell(0, 29.55, 2.05, .62, .5, .6)).add(.2, m(0x2E3038, PLASTIC), tube(.3, p(0, 29.5, 2.4, .58), p(0, 29.3, 3.5, .45), p(0, 28.3, 4.05, .07))).add(.12, m(0x3A3C44, PLASTIC), cap(0, 28.75, 1.8, 0, 28.7, 3.0, .4, .14)).cut(.03, BLACK, mx(sph(.35, 29.75, 2.65, .1)));
		augen(h, m(0xF2B418, EYE), .98, 30.05, 1.3, .44, false);
		h.add(.2, br, mx(rot(cap(.45, 30.65, 2.15, 1.55, 30.95, 1.0, .24, .3), .9, 30.8, 1.5, 0, 0, 6)));
		federn(b, dk, br, m(0x8A6238, CLOTH), .92);
		return b;
	}

	static Body kobra() {
		Body b = new Body();
		b.hat = .8;
		b.top = 32.2;
		Mat sc = m(0x3E5A2A, SCALE).tone((x, y, z) -> .6 + .75 * fbm(x * .7, y * .7, z * .7)), belly = m(0xD6C888, SCALE).tone((x, y, z) -> .78 + .25 * Math.sin(y * 4)), bl = m(0x1B1E14, SCALE), gold = m(0xE0AC3C, METAL), pur = m(0x4A1E5A, CLOTH), fang = m(0xF4EFDC, BONE), claw = m(0x14120E, PLASTIC), gem = m(0x38FF7A, GLOW);
		b.torso(sc, .1, 1.02);
		b.abs(.7);
		b.torso.paint(belly, and(front(.5), (x, y, z) -> Math.abs(x) - 1.6)).add(.08, gold, and(ell(0, 24.8, 0, 4.2, 1.9, 2.8), above(24), (x, y, z) -> 1.4 - Math.hypot(x, z))).bump(above(24), .2, (x, y, z) -> .06 * Math.sin(Math.hypot(x, z * 1.3) * 8)).add(.03, gem, ell(0, 24.1, 2.6, .45, .6, .3));
		b.belt(gold, gem, 17.3, .6);
		b.skirt(pur, 16.9, 5.2, 3.35, .11, 1.5, .32, 7).paint(gold, below(5.75));
		b.arm(sc, .06, 1).paint(belly, and((x, y, z) -> x - 4.9 + .1 * (20 - y))).add(.05, gold, tube(.1, p(6.5, 22.6, .2, .2), p(5.4, 22, 1.5, .22), p(4.3, 21.3, 0, .22), p(5.4, 20.8, -1.4, .22), p(6.6, 20.3, .1, .2))).layer(.16, .05, gold, between(15, 16.6));
		b.hand(sc, .03);
		krallen(b, claw, 1);
		b.leg(sc, .06, 1.02).paint(belly, and(front(.9), (x, y, z) -> Math.abs(x - 2.1) - .7, below(9)));
		pfote(b, sc, claw, false);
		Part h = skull(b, .14, 6, 22.6, 34, -4.4, 5);
		// Haube
		h.add(.8, sc, and(ell(0, 27.2, -1.5, 5.3, 4.5, 1.0), above(22.9))).add(.9, sc, ell(0, 30, .1, 1.95, 1.75, 2.3), cap(0, 29.7, 1.2, 0, 29.2, 3.3, 1.35, .85), cap(0, 24.6, -.5, 0, 28.5, -.4, 1.6, 1.5)).paint(belly, and(front(-1.3), (x, y, z) -> Math.abs(x) - 2.0 + .05 * (29 - y), below(28.5))).paint(bl, and(below(30.5), (x, y, z) -> 3.0 - .09 * (y - 27) * (y - 27) - Math.abs(x))).paint(gold, mx(and(ell(3.4, 28.6, -.6, .6, .85, 1.6), front(-1.4)))).paint(bl, mx(and(ell(3.4, 28.6, -.6, .26, .45, 1.8), front(-1.4)))).bump(and(front(-1), below(28)), .3, (x, y, z) -> .08 * Math.sin(y * 4));
		h.cut(.1, m(0x7A2430, SKIN), rot(ell(0, 28.55, 2.9, 1.0, .3, 1.5), 0, 28.5, 1.5, 8, 0, 0)).add(.03, fang, mx(tube(.03, p(.5, 28.95, 3.4, .16), p(.5, 28.3, 3.5, .11), p(.5, 27.8, 3.3, .02)))).cut(.05, BLACK, mx(sph(.35, 29.75, 4.0, .1))).add(.02, m(0xC02038, SKIN), tube(.03, p(0, 28.35, 3.0, .12), p(0, 28.2, 4.1, .09)), mx(cap(0, 28.2, 4.1, .28, 28.1, 4.7, .07, .03)));
		augen(h, m(0xF0E030, GLOW), 1.2, 30.4, 1.5, .40, true);
		h.add(.25, sc, mx(cap(.7, 31.0, 2.3, 1.7, 31.1, .9, .28, .32)));
		schweif(b, sc, null, 0, false, p(0, 16, -1.6, 1.5), p(0, 11, -3.8, 1.25), p(.2, 5.6, -6, 1.0), p(0, 2.2, -9, .7), p(0, 1.2, -12.6, .15)).paint(bl, (x, y, z) -> Math.abs(Math.sin(y * .7 - z * .9)) - .3);
		return b;
	}

	static Body fuchs() {
		Body b = new Body();
		b.hat = .8;
		b.top = 32.2;
		Mat wh = m(0xF1EEF0, FUR), red = m(0xC22A2A, FUR), dk = m(0x2A2026, FUR), kim = m(0x1E2238, CLOTH).worn(.1, .4), obi = m(0xB01E2A, CLOTH), gold = m(0xDDB048, METAL), fire = m(0x5AC8FF, GLOW), claw = m(0x2A2024, PLASTIC);
		b.torso(wh, .1, 1).bump(all(), 0, hair(.7)).layer(.3, .08, kim, (x, y, z) -> Math.max(y - 26.3, z < 0 ? -1 : (y - 22.6) * .36 - Math.abs(x))).layer(.12, .05, gold, and(front(.2), (x, y, z) -> Math.abs(Math.abs(x) - (y - 22.6) * .36 - .2) - .16, above(22.4), below(26.3))).layer(.42, .1, obi, between(16.9, 19.3)).add(.05, gold, and(ell(0, 18.1, 0, 4.0, 1.5, 2.95), skin((x, y, z) -> y - 18.1, .16)));
		b.skirt(kim, 17.2, 5.6, 3.4, .11, 1.1, .28, 7).paint(obi, below(6.2));
		Part a = b.arm = b.part(FigMesh.ARM, FigMesh.BEND, .28, 1.8, 13, -4, 9.2, 28, 4.2).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> step(20.4, 18.4, y));
		a.add(.9, kim, ell(4.75, 24.3, 0, 1.6, 1.95, 1.7), cap(4.8, 24, 0, 5.5, 19.4, -.2, 1.4, 1.4), cap(5.5, 19.4, -.2, 5.9, 16.4, .1, 1.4, 1.9)).bump(all(), 0, drape(.2, .9)).cut(.1, null, below(16.2)).paint(obi, below(16.8)).add(.1, wh, cap(5.7, 18, 0, 5.95, 14.8, .5, .95, .8));
		b.hand(wh, .06).paint(dk, below(12.4));
		krallen(b, claw, .7);
		b.leg(wh, .12, 1).bump(all(), 0, hair(.8)).paint(dk, below(6));
		pfote(b, dk, claw, true);
		Part h = skull(b, .13, 3.8, 24.8, 36.6, -4.2, 5.8);
		h.add(.8, wh, ell(0, 29.8, -.2, 2.05, 1.95, 2.15), ell(0, 27, -.7, 2.0, 2.0, 1.8), mx(ell(1.6, 28.7, .2, .9, 1.1, 1.0))).add(.5, wh, cap(0, 29.3, 1.3, 0, 28.75, 4.3, .95, .32)).bump(all(), 0, hair(.5)).add(.1, BLACK, sph(0, 28.95, 4.6, .24)).cut(.04, BLACK, and((x, y, z) -> Math.abs(y - 28.45 - Math.max(0, 2.6 - z) * .12) - .035, front(1.9), wide(1)));
		h.paint(red, mx(and(rot(ell(1.35, 30.15, 1.6, 1.0, .16, 1.2), 1.3, 30.1, 1.6, 0, 0, 24)))).paint(red, and(ell(0, 31.2, 1.4, .24, .7, .9))).paint(red, mx(and((x, y, z) -> Math.abs(y - 28.9 - (Math.abs(x) - 1.4) * .3) - .09, (x, y, z) -> 1.25 - Math.abs(x), front(.4))));
		augen(h, m(0x49C8FF, GLOW), .92, 29.95, 1.45, .36, true);
		h.add(.25, wh, mx(tube(.3, p(1.25, 31.1, -.2, .75), p(1.7, 33.2, -.3, .55), p(2.0, 35.6, -.5, .05)))).cut(.08, red, mx(tube(.2, p(1.35, 31.7, .4, .36), p(1.7, 33.1, .25, .3), p(1.9, 34.3, 0, .05)))).paint(dk, mx(above(34.3)));
		// fünf Schweife
		for (int i = -2; i <= 2; i++) {
			double s = i, up = 1 - Math.abs(i) * .24;
			Part q = b.part(FigMesh.BODY, FigMesh.TAIL, .32, -11, 4, -12, 11, 31, -.8).pivot(0, 16, -1.6).weight((x, y, z) -> Math.pow(step(-1.6, -9, z), .8));
			q.add(.6, wh, tube(.9, p(s * .3, 16, -1.8, .6), p(s * 1.5, 14.5, -5.2, 1.0), p(s * 3.0, 17 + 2.4 * up, -7.8, 1.45), p(s * 4.0, 21 + 4.5 * up, -8.2, 1.15), p(s * 4.3, 23.5 + 6.4 * up, -7.4, .1))).bump(all(), 0, hair(1.1)).paint(i % 2 == 0 ? red : dk, (x, y, z) -> 20.6 + 4 * up + .5 * Math.sin(x * 4 + z * 3) - y);
		}
		return b;
	}

	// ------------------------------------------------------------ Echte Welt
	static Body feuerwehr() {
		Body b = new Body();
		b.hat = .96;
		b.top = 32.6;
		Mat coat = m(0x2A2C32, CLOTH).worn(.16, .6), yel = m(0xD8F02A, PLASTIC), sil = m(0xD0D4DA, CHROME), helm = m(0xC2201C, PLASTIC), dark = m(0x15161A, RUBBER), tank = m(0xE0B820, PLASTIC), glass = m(0x1A2A3A, CHROME), lamp = m(0xFFF6D0, GLOW), steel = m(0x9AA0AA, METAL);
		b.torso(coat, .5, 1.03).bump(below(25.5), 1, folds(.2, .5)).layer(.07, .03, yel, any(0, skin((x, y, z) -> y - 22.3, .62), skin((x, y, z) -> y - 18.4, .55))).layer(.11, .03, sil, any(0, skin((x, y, z) -> y - 22.3, .28), skin((x, y, z) -> y - 18.4, .25))).add(.1, coat, and(skin(ell(0, 26.2, 0, 2.5, 1.6, 2.5), .35), all())).layer(.2, .06, dark, mx((x, y, z) -> Math.max(Math.abs(x - 2.5) - .4, 18 - y))).add(.03, steel, box(0, 20.3, 2.85, .5, .35, .2, .08));
		b.torso.lo[2] = -6.6;
		b.torso.add(.1, dark, box(0, 21.6, -3.0, 2.0, 4.0, .4, .2)).add(.06, tank, and(cap(0, 24.2, -4.5, 0, 19.2, -4.5, 1.5, 1.5))).add(.05, steel, cyl('y', 0, 17.4, -4.5, .5, .5, .1)).add(.05, dark, tube(.1, p(.6, 17.3, -4.4, .2), p(3.6, 19, -2.6, .22), p(3.9, 22.6, 1.4, .22), p(2.2, 25, 2.9, .22)));
		b.torso.add(.05, steel, box(-2.4, 23.9, 2.75, .32, .75, .3, .1)).add(.02, lamp, cyl('z', -2.4, 24.3, 3.05, .2, .1, .04));
		b.skirt(coat, 17, 12.6, 3.65, .08, .12, .16, 6).paint(yel, between(13, 14.3)).paint(sil, between(13.4, 13.9));
		b.arm(coat, .46, 1.02).bump(all(), 0, folds(.17, .55)).layer(.08, .03, yel, between(16.2, 17.5)).layer(.11, .03, sil, between(16.6, 17.1)).layer(.08, .03, yel, between(21.2, 22.1));
		b.hand(m(0x6A4A26, LEATHER), .22);
		b.leg(coat, .44, 1.02).bump(all(), 0, folds(.18, .5)).layer(.08, .03, yel, between(4.9, 6.3)).layer(.11, .03, sil, between(5.3, 5.9)).layer(.14, .05, dark, and(front(.5), between(8, 10.6)));
		b.boot(dark, m(0xC8A020, RUBBER), 4.2, .3);
		Part h = b.face(m(0xC99272, SKIN), 0x4A3A2A, m(0x2A1C14, FUR));
		size(h, 4.4, 25, 35.2, -5, 5);
		h.add(.1, coat, and(skin(any(.4, ell(0, 29.6, -.2, 2.15, 2.4, 2.55), cap(0, 25.4, -.3, 0, 27.6, -.1, 1.7, 1.7)), .2), any(0, back(.9), below(27.2)))).add(.1, dark, and(ell(0, 28.2, 1.7, 1.35, 1.25, 1.35), below(29.0))).add(.05, steel, mx(cyl('x', 1.35, 27.8, 2.1, .45, .25, .08))).add(.04, dark, cyl('z', 0, 27.9, 3.0, .6, .3, .1)).cut(.03, steel, and(cyl('z', 0, 27.9, 3.3, .42, .15, .02), (x, y, z) -> Math.abs(Math.sin(y * 9)) - .5));
		h.add(.05, helm, and(ell(0, 30.5, -.15, 2.75, 2.7, 3.05), above(30.35))).add(.1, helm, and(ell(0, 30.6, -.7, 3.5, .5, 4.1), all())).add(.1, helm, and(wide(.28), ell(0, 31, -.15, 2.6, 2.8, 3.25), above(30.8))).add(.04, glass, and(skin(ell(0, 30.1, .1, 2.6, 2.2, 3.0), .1), between(30.0, 31.3), front(1.3))).add(.04, m(0xE0B040, METAL), and(ell(0, 32, 2.35, .8, .95, .35))).paint(yel, and(above(31), back(-.2), skin((x, y, z) -> y - 31.6, .2)));
		return b;
	}

	static Body boxer() {
		Body b = new Body();
		b.hat = .68;
		Mat skin = m(0x8A5A3E, SKIN), red = m(0xC01C20, LEATHER), white = m(0xF0EEE8, CLOTH), gold = m(0xE0AE3E, METAL), black = m(0x17171B, CLOTH), lace = m(0xF4F2EC, CLOTH);
		nackt(b, skin, 1.45);
		b.torso.layer(.3, .08, gold, between(16.5, 18.3)).paint(black, and(between(16.5, 18.3), (x, y, z) -> Math.abs(Math.abs(y - 17.4) - .62) - .1)).add(.05, gold, and(cyl('z', 0, 17.5, 2.75, 1.5, .35, .15))).add(.03, red, cyl('z', 0, 17.5, 3.05, .75, .15, .08)).add(.03, gold, mx(ell(2.5, 17.5, 2.1, .7, .75, .6)));
		b.skirt(black, 16.9, 9.4, 3.45, .12, 0, .2, 6).paint(gold, and((x, y, z) -> 3.3 - Math.abs(x), (x, y, z) -> Math.abs(z) - .6)).paint(gold, below(9.9));
		b.leg(skin, .05, 1.06);
		b.boot(black, white, 6, .05).layer(.08, .03, gold, between(5.2, 5.7)).paint(lace, and(front(.2), (x, y, z) -> Math.abs(x - 2.2) - .4, (x, y, z) -> Math.abs(Math.sin(y * 4)) - .35, between(1.8, 5.2)));
		// Boxhandschuhe
		Part g = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .2, 3.6, 9.4, -2.2, 8.5, 17.6, 4).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		g.add(.5, red, ell(6.05, 12.4, .75, 1.5, 1.8, 1.75), ell(5.95, 14, .6, 1.3, 1.3, 1.4)).add(.25, red, tube(.3, p(5.4, 14.2, 1.7, .6), p(4.9, 12.9, 2.2, .62), p(5.0, 12.0, 2.1, .5))).add(.1, white, and(cap(5.9, 16.9, .35, 5.98, 14.6, .55, 1.1, 1.15), between(14.9, 16.7))).paint(gold, skin((x, y, z) -> y - 15.8, .17)).cut(.05, m(0x7A0E12, LEATHER), and((x, y, z) -> Math.abs(y - 12.9 - .1 * z) - .04, (x, y, z) -> 5.9 - x));
		Part h = b.face(skin, 0x2A1A10, m(0x120D0A, FUR));
		h.add(.05, m(0x14100E, FUR), and(ell(0, 30.35, -.4, 1.93, 2.03, 2.32), (x, y, z) -> 31.0 - y - 1.6 * step(1.4, -.5, z), back(1.6))).bump(and(above(30), back(1.5)), .3, (x, y, z) -> .04 * (noise(x * 9, y * 9, z * 9) - .5)).paint(m(0x5A3626, SKIN), and(ell(0, 27.3, 1.6, 1.3, .7, 1.2)));
		b.torso.add(.3, white, and(skin(ell(0, 25.6, -.3, 3.1, 1.3, 2.1), .32), any(0, back(.4), all()), above(25))).bump(above(25), .2, folds(.12, 1));
		Part t = b.part(FigMesh.BODY, FigMesh.RIGID, .26, -4, 18, .6, 4, 26.6, 4.2).thin();
		t.add(.1, white, mx(tube(.3, p(2.4, 25.9, 1.0, .55), p(2.45, 24, 2.5, .6), p(2.3, 20.4, 2.9, .6)))).paint(red, skin((x, y, z) -> y - 20.8, .18));
		return b;
	}

	static Body spezialeinheit() {
		Body b = new Body();
		b.hat = .84;
		b.top = 32.6;
		Mat uni = m(0x1D2330, CLOTH).worn(.12, .6), vest = m(0x14171D, CLOTH).worn(.1, .8), pl = m(0x0E1014, PLASTIC), glass = m(0x2A6AA8, CHROME), skin = m(0xC89272, SKIN), strap = m(0x272C36, CLOTH), white = m(0xE8EAEE, CLOTH), blue = m(0x3A8AFF, GLOW), steel = m(0x8A919C, METAL);
		b.torso(uni, .24, 1).bump(below(25), 1, folds(.15, .5)).add(.15, vest, and(box(0, 21.9, .05, 3.75, 3.6, 2.85, .9), all())).add(.06, strap, mx(box(2.2, 25.2, 0, .7, .9, 2.4, .3)));
		for (int i = 0; i < 3; i++) b.torso.add(.06, vest, box(-2 + i * 2, 19.6, 3.0, .8, 1.15, .5, .2)).cut(.03, pl, box(-2 + i * 2, 20.15, 3.5, .8, .05, .2, 0)).add(.03, steel, cyl('z', -2 + i * 2, 19.9, 3.5, .14, .08, .03));
		b.torso.paint(white, and(front(2.6), box(0, 23.4, 2.9, 1.9, .42, 1, .05), (x, y, z) -> .25 - Math.abs(Math.sin(x * 4.6)) * .9)).add(.05, pl, box(-2.7, 23.7, 2.75, .4, .8, .4, .12), cap(-2.95, 24.4, 2.75, -2.95, 26.4, 2.6, .1, .06)).add(.02, blue, box(-2.7, 23.9, 3.15, .2, .12, .06, .02)).add(.1, vest, box(0, 22, -3.0, 2.6, 3.0, .7, .4)).paint(white, and(back(-3), box(0, 23, -3.6, 2.1, .5, 1, .05), (x, y, z) -> .25 - Math.abs(Math.sin(x * 4.2)) * .9));
		b.belt(pl, steel, 17, .5);
		b.torso.add(.06, pl, box(-3.2, 16.2, 1.3, .5, .8, .6, .2), box(3.1, 16.3, 1.5, .5, .7, .6, .2));
		b.arm(uni, .24, 1).bump(all(), 0, folds(.14, .6)).add(.08, pl, ell(5.55, 19.4, -.35, 1.15, 1.25, 1.2)).add(.05, pl, and(ell(5.3, 24, 0, 1.75, 1.6, 1.75), (x, y, z) -> 5.3 - x)).paint(white, and(box(6.7, 22.4, .1, .6, .5, .7, .05), (x, y, z) -> .3 - Math.abs(Math.sin(z * 5))));
		b.hand(pl, .12).layer(.1, .04, strap, and((x, y, z) -> 6.1 - x, above(13)));
		b.leg(uni, .3, 1.02).bump(all(), 0, folds(.16, .5)).add(.1, pl, ell(2.15, 9.3, .8, 1.25, 1.35, 1.0)).add(.08, strap, box(3.75, 13, .2, .4, 1.5, 1.0, .2)).add(.08, pl, box(4.0, 13.4, .2, .35, 1.3, .55, .15)).layer(.14, .05, strap, between(12.2, 12.8));
		b.boot(pl, m(0x08090B, RUBBER), 5, .16).paint(strap, and(front(.3), (x, y, z) -> Math.abs(Math.sin(y * 4)) - .3, between(1.8, 4.8), (x, y, z) -> Math.abs(x - 2.2) - .45));
		Part h = b.face(skin, 0x3A5A6A, null);
		size(h, 3.7, 25, 34.2, -4.2, 4.6);
		h.layer(.1, .04, m(0x101216, CLOTH), any(0, below(29.25), above(30.35), back(1))).bump(below(29), .3, folds(.05, 1.2));
		h.add(.06, pl, and(any(.3, ell(0, 30.4, -.2, 2.65, 2.55, 2.95)), any(0, above(30.65), and(back(.5), above(28.6))))).add(.05, strap, mx(tube(.1, p(2.1, 29, .1, .17), p(1.6, 27.4, .9, .17), p(0, 26.8, 1.6, .17)))).add(.04, glass, and(skin(ell(0, 29.7, .2, 2.3, 2.1, 2.95), .11), between(28.7, 30.75), front(1.0))).add(.05, pl, and(skin(ell(0, 30.7, -.1, 2.6, 2.3, 3.1), .2), between(30.6, 31.15), front(.4))).add(.05, pl, box(0, 32.1, 2.3, .55, .4, .35, .1), mx(cyl('x', 2.55, 29.6, -.2, .8, .3, .12))).add(.02, blue, mx(cyl('x', 2.85, 29.6, -.2, .22, .05, .02)));
		return b;
	}
}
