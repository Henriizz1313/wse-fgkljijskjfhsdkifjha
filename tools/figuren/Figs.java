import net.henrysmod.FigMesh;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Alle Figuren. */
final class Figs extends Body {
	static final Map<String, Supplier<Body>> ALL = new LinkedHashMap<>();

	static {
		ALL.put("astronaut", Figs::astronaut);
		ALL.put("ritter", Figs::ritter);
		ALL.put("agent", Figs::agent);
		ALL.put("samurai", Figs::samurai);
		ALL.put("ninja", Figs::ninja);
		ALL.put("pharao", Figs::pharao);
		ALL.put("android", Figs::android);
		ALL.put("mech", Figs::mech);
		ALL.put("hacker", Figs::hacker);
		ALL.put("werwolf", Figs::werwolf);
		ALL.put("daemon", Figs::daemon);
		ALL.put("drache", Figs::drache);
		ALL.put("skelett", Figs::skelett);
		ALL.put("sensenmann", Figs::sensenmann);
		ALL.put("alien", Figs::alien);
		ALL.put("soldat", Figs::soldat);
		ALL.put("biker", Figs::biker);
		ALL.put("taucher", Figs::taucher);
		ALL.put("gorilla", Figs::gorilla);
		ALL.put("eis", Figs::eis);
		Figs2.load(ALL);
		Figs3.load3(ALL);
	}

	// ------------------------------------------------------------ Astronaut
	static Body astronaut() {
		Body b = new Body();
		b.hat = .86;
		b.top = 33;
		Mat white = m(0xE9EAEC, CLOTH).worn(.05, .5), grey = m(0x8C929C, CLOTH), dark = m(0x2A2D34, RUBBER), steel = m(0xB9BEC8, METAL), blue = m(0x2A5FC4, CLOTH), red = m(0xC8322E, CLOTH), shell = m(0xF2F3F5, PLASTIC);
		b.torso(white, .55, 1.02).bump(between(13, 21.5), 1, folds(.20, .55)).bump(between(21, 26), 1, folds(.10, .5));
		b.torso.add(.15, steel, torus('y', 0, 26.1, 0, 2.25, .38)).add(.2, grey, torus('y', 0, 25.6, 0, 2.45, .35));
		// Rucksack mit Lebenserhaltung
		b.torso.add(.3, shell, box(0, 21.7, -3.7, 3.1, 4.4, 1.35, .7)).add(.1, shell, box(0, 26, -3.5, 2.5, .7, 1.1, .4));
		b.torso.cut(.08, dark, mx(box(1.55, 23.2, -5.1, .9, 1.5, .18, .1))).add(.05, steel, mx(cyl('z', 1.55, 20, -5.0, .55, .25, .1)));
		b.torso.layer(.25, .1, grey, mx(and((x, y, z) -> Math.abs(x - 2.35) - .42, above(18.5))));
		// Bedienfeld auf der Brust
		b.torso.add(.12, shell, box(0, 21.3, 2.95, 1.95, 1.35, .65, .25)).paint(m(0x15181E, PLASTIC), box(-.55, 21.6, 3.6, .95, .62, .2, .1)).paint(m(0x45D8FF, GLOW), and(box(-.55, 21.6, 3.6, .75, .42, .3, 0), (x, y, z) -> Math.abs(Math.sin(y * 9)) - .75));
		b.torso.add(.02, m(0xFF4A3A, GLOW), sph(.95, 21.9, 3.62, .2)).add(.02, m(0x4BE06A, GLOW), sph(1.45, 21.9, 3.62, .2)).add(.03, steel, cyl('z', 1.2, 20.85, 3.6, .36, .2, .06));
		b.torso.add(.05, dark, tube(.1, p(-1.7, 20.6, 3.2, .26), p(-3.3, 19.4, 2.7, .26), p(-4.2, 19.6, .6, .26), p(-3.4, 20.2, -2.6, .26))).add(.05, blue, tube(.1, p(1.7, 20.6, 3.2, .24), p(3.3, 19.2, 2.7, .24), p(4.2, 19.4, .6, .24), p(3.4, 20, -2.6, .24)));
		b.belt(grey, steel, 17.3, .5);
		b.arm(white, .55, 1.02).bump(between(14, 23.5), 1, rings(.14, 3.6)).bump(all(), 0, folds(.07, .6));
		b.arm.layer(.2, .1, blue, between(22.1, 22.7)).layer(.2, .1, red, between(21.2, 21.8)).layer(.28, .1, steel, between(14.4, 15.1));
		b.hand(grey, .22).layer(.12, .1, dark, below(12.2));
		b.leg(white, .55, 1).bump(between(3, 15), 1, rings(.15, 3.1)).bump(all(), 0, folds(.07, .6)).layer(.22, .1, grey, and(between(8.2, 10.4), front(.2)));
		b.boot(m(0xC9CDD4, CLOTH), dark, 4.6, .42).layer(.2, .1, grey, between(3.9, 4.6)).layer(.14, .1, dark, between(2.1, 2.5));
		// Helm mit goldenem Visier
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .15, -4.3, 25.2, -4.4, 4.3, 33.9, 4.6);
		F vis = ell(0, 29.45, 1.5, 2.55, 2.15, 2.35);
		h.add(0, shell, ell(0, 29.6, 0, 3.15, 3.2, 3.2)).add(.3, shell, cyl('y', 0, 26.7, 0, 2.35, .7, .2));
		h.cut(.06, m(0x3A3E46, RUBBER), grow(vis, .36)).add(.03, m(0xE8A52C, CHROME), and(ell(0, 29.6, 0, 3.02, 3.07, 3.1), grow(vis, .4)));
		h.add(.1, m(0xC7CBD3, PLASTIC), and(skin(grow(vis, .52), .24), ell(0, 29.6, 0, 3.42, 3.47, 3.49), front(.3)));
		h.add(.1, shell, mx(cyl('x', 3.1, 29.4, -.2, 1.0, .45, .2))).add(.05, m(0x3A3E46, PLASTIC), mx(box(2.75, 31.6, 1.3, .38, .32, .7, .14))).paint(m(0xFFF6D8, GLOW), mx(and(box(2.75, 31.6, 2.1, .28, .22, .3, .05), front(1.9))));
		h.paint(red, and((x, y, z) -> Math.abs(x) - .28, above(30.5), (x, y, z) -> z - .6));
		return b;
	}

	// ------------------------------------------------------------ Ritter
	static Body ritter() {
		Body b = new Body();
		b.soft = false;
		b.hat = .74;
		b.top = 33.2;
		Mat steel = m(0xAEB4BF, METAL).worn(.10, .8), dark = m(0x5A606C, METAL).worn(.12, 1), gold = m(0xD0A040, METAL), mail = m(0x7A808A, SCALE), strap = m(0x4A2E1C, LEATHER), red = m(0x9E1B22, CLOTH).worn(.10, .3);
		b.torso(mail, .2, 1.08);
		b.torso.add(.25, steel, and(ell(0, 22.2, .05, 4.1, 4.2, 2.95), above(18.9))).bump(and(front(1), between(18.5, 25.5)), 1, (x, y, z) -> .35 * Math.exp(-x * x * 2.2));
		for (int i = 0; i < 4; i++) {
			double y = 19 - i * 1.05, w = 3.35 + i * .33;
			b.torso.add(.02, i % 2 == 0 ? steel : dark, and(ell(0, y - .4, 0, w + .25, 1.6, 2.5 + i * .18), between(y - .95, y + .25)));
		}
		b.torso.layer(.10, .05, gold, and(between(18.75, 19.05), all())).add(.1, steel, torus('y', 0, 25.9, -.1, 1.75, .45), torus('y', 0, 26.6, -.1, 1.55, .35)).layer(.08, .05, gold, and(between(26.75, 27.1)));
		b.torso.paint(gold, and(front(1.2), any(0, and((x, y, z) -> Math.abs(x) - .30, between(20.2, 25)), and((x, y, z) -> Math.abs(y - 23.3) - .30, (x, y, z) -> Math.abs(x) - 1.7))));
		b.belt(strap, gold, 18, .36);
		b.skirt(mail, 16.2, 12.3, 3.35, .07, 0, .10, 9);
		b.arm(mail, .1, 1.08);
		// Schulterplatten in Lagen
		for (int i = 0; i < 4; i++) b.arm.add(.02, i == 0 ? steel : i % 2 == 0 ? steel : dark, and(ell(5.05 + i * .06, 24.5 - i * .75, 0, 2.15 - i * .1, 1.9, 2.15 - i * .08), above(24.2 - i * .85), i == 0 ? all() : below(24.6 - i * .8)));
		b.arm.add(.05, gold, and(skin(ell(5.05, 24.5, 0, 2.2, 1.95, 2.2), .09), between(24.15, 24.45)));
		b.arm.add(.1, steel, sph(5.55, 19.5, -.15, 1.4), cyl('x', 6.7, 19.5, -.15, .95, .22, .1)).add(.1, steel, and(cap(5.55, 18.8, -.1, 5.95, 15, .5, 1.32, 1.02), between(14.7, 18.6))).add(.05, dark, and(cap(5.95, 15.6, .5, 6.1, 14.3, .6, 1.25, 1.45), between(14.4, 15.5)));
		b.arm.add(.1, steel, and(cap(5, 23, 0, 5.45, 20.2, -.2, 1.42, 1.25), between(20.5, 22.6)));
		b.hand(dark, .12).layer(.12, .05, steel, and((x, y, z) -> 6 - x, above(12.9))).bump(below(13), .2, (x, y, z) -> .04 * Math.sin(y * 9));
		b.leg(mail, .1, 1).add(.1, steel, and(any(.5, cap(2.1, 16, .1, 2.15, 10, .3, 2.0, 1.45), ell(2.15, 13.6, .5, 1.75, 3, 1.7)), between(10.3, 15.6)), sph(2.15, 9.2, .4, 1.5)).add(.1, steel, and(any(.5, cap(2.15, 8.6, .2, 2.2, 2, -.3, 1.38, 1.05), ell(2.15, 6.6, -.5, 1.25, 2.2, 1.3)), between(2, 8.3)));
		b.leg.add(.05, gold, torus('y', 2.15, 10.2, .3, 1.42, .14), torus('y', 2.15, 8.4, .2, 1.38, .14)).add(.05, steel, cyl('x', 3.55, 9.2, .3, .8, .2, .1)).bump(and(front(.9), between(2, 15)), .5, (x, y, z) -> .18 * Math.exp(-(x - 2.15) * (x - 2.15) * 5));
		b.boot(steel, dark, 2.8, .18).bump(front(.4), .3, (x, y, z) -> .07 * Math.signum(Math.sin(z * 5.2)));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .14, -3.6, 25.4, -4.6, 3.6, 34.2, 4.6);
		h.add(.4, steel, ell(0, 29.9, -.15, 2.45, 2.75, 2.85), cyl('y', 0, 28, .05, 2.35, 1.5, .4)).add(.5, steel, cap(0, 29.1, 1.6, 0, 28.5, 2.9, 1.6, .55)).cut(.15, null, below(26.3));
		h.bump(all(), 0, (x, y, z) -> .22 * Math.exp(-x * x * 9) * (y > 29 || z > 1 ? 1 : 0));
		h.cut(.06, m(0x060608, RUBBER), mx(box(1.15, 30, 2.6, .88, .14, 1.4, .05)));
		for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) h.cut(.03, m(0x060608, RUBBER), mx(rot(cyl('z', .55 + i * .42, 28.6 - k * .42, 2.6, .11, 1.1, 0), 0, 0, 0, 0, 0, 0)));
		h.add(.03, gold, mx(cyl('x', 2.45, 29.6, .1, .5, .25, .1)), and(skin(ell(0, 29.9, -.15, 2.5, 2.8, 2.9), .09), (x, y, z) -> Math.abs(y - 30.45) - .11));
		h.add(.05, gold, cyl('y', 0, 32.7, -.3, .35, .45, .1));
		Part f = b.part(FigMesh.HEAD, FigMesh.TAIL, .24, -1.6, 24, -7.6, 1.6, 35.9, 1).pivot(0, 32.8, -.6).weight((x, y, z) -> step(-.6, -6, z) * .5);
		f.add(.4, m(0xB01E26, FUR), tube(.5, p(0, 32.9, -.4, .35), p(0, 34.4, -1.4, .85), p(0, 34.2, -3.4, 1.05), p(0, 32, -5.1, .95), p(0, 29, -5.7, .6), p(0, 27, -5.5, .15))).bump(all(), 0, (x, y, z) -> .16 * Math.sin(x * 7 + 3 * noise(x, y, z)));
		b.cape(red, m(0x5A0E14, CLOTH), 25.3, 21.5, 3.9, -2.75);
		return b;
	}

	// ------------------------------------------------------------ Agent
	static Body agent() {
		Body b = new Body();
		b.fine = .82;
		Mat suit = m(0x1C1F28, CLOTH), shirt = m(0xEDEFF2, CLOTH), skin = m(0xC98F6C, SKIN), tie = m(0x8E1420, CLOTH), shoe = m(0x0E0D0E, PLASTIC), hair = m(0x1E1612, FUR);
		b.torso(shirt, .12, .98);
		F open = (x, y, z) -> z < 0 ? 9 : Math.abs(x) - Math.max(0, (y - 19.6) * .33);
		b.torso.layer(.30, .08, suit, and(not(open), below(26.7), (x, y, z) -> y - 27.5 + .2 * Math.abs(x))).bump(and(not(open), below(25.5)), .4, folds(.10, .5));
		// Revers, Kragen, Krawatte
		b.torso.layer(.16, .05, m(0x14161D, CLOTH), and((x, y, z) -> z < 0 ? 9 : Math.abs(Math.abs(x) - Math.max(0, (y - 19.6) * .33) - .45) - .42, between(20.6, 25.9)));
		b.torso.add(.08, shirt, and(skin(cap(0, 25.8, -.25, 0, 27.2, 0, 1.5, 1.35), .13), between(26, 27.0), (x, y, z) -> .25 - Math.abs(x) - (z < 0 ? 9 : 0)));
		b.torso.add(.05, tie, any(.1, ell(0, 25.95, 1.5, .42, .42, .35), (x, y, z) -> Math.max(Math.abs(x) - .30 - (25.8 - y) * .035, Math.max(Math.abs(z - 2.1 - .78 * step(26, 23.6, y) + .22 * step(23, 19, y)) - .22, Math.max(y - 25.8, 19.2 - y))) * .8));
		b.torso.add(.02, m(0x0A0A0C, PLASTIC), cyl('z', 0, 19.7, 2.45, .2, .18, .05), cyl('z', 0, 18, 2.5, .2, .18, .05)).add(.03, shirt, rot(box(2.3, 23.6, 2.35, .6, .18, .2, .05), 2.3, 23.6, 2.3, 0, 20, 8));
		b.skirt(suit, 18, 13.3, 3.25, .03, .16, .04, 5);
		b.arm(suit, .20, 1).bump(all(), 0, folds(.11, .6)).add(.03, shirt, and(cap(5.9, 15.6, .45, 6, 14.3, .6, .86, .84), between(14.3, 15)));
		b.hand(skin, 0);
		b.leg(suit, .24, .95).bump(all(), 0, folds(.09, .5)).bump(front(.5), .5, (x, y, z) -> .12 * Math.exp(-(x - 2.15) * (x - 2.15) * 14));
		b.boot(shoe, m(0x070707, RUBBER), 2.4, -.02);
		b.face(skin, 0x3A2A1C, hair);
		b.head.add(.10, hair, and(ell(0, 30.35, -.4, 2.02, 2.12, 2.42), (x, y, z) -> 30.95 - y - .55 * step(1.6, -.6, z) * 3.2 + .25 * Math.abs(x) * 0, (x, y, z) -> z - 1.75)).bump(and(above(30.2), (x, y, z) -> z - 2), .5, (x, y, z) -> .09 * Math.sin(x * 9 + z * 1.5 + 2 * noise(x, y, z)));
		b.head.add(.15, hair, rot(ell(.25, 31.75, 1.25, 1.55, .55, .75), .2, 31.7, 1, -18, 10, -6));
		Mat glass = m(0x0B0C10, CHROME), rim = m(0x16161A, PLASTIC);
		b.head.add(.03, glass, mx(and(ell(.83, 29.72, 1.75, .74, .48, .62), front(1.7)))).add(.03, rim, mx(and(skin(ell(.83, 29.72, 1.75, .78, .52, .64), .06), front(1.9), above(29.7))), cap(-.3, 29.85, 2.35, .3, 29.85, 2.35, .07, .07), mx(cap(1.5, 29.85, 1.9, 2.0, 29.8, -.1, .07, .07)));
		b.head.add(.03, m(0x0C0C0E, RUBBER), sph(1.98, 29.35, .1, .22));
		return b;
	}

	static final Mat BLACK = m(0x050507, RUBBER);

	/** Zähne in einer Reihe: {x, y, z} der Mitte, Breite der Reihe. */
	static void teeth(Part h, Mat m, double y, double z, double wide, int n, double len, double bend) {
		for (int i = 0; i < n; i++) {
			double x = -wide + 2 * wide * (i + .5) / n, zz = z - x * x * bend;
			h.add(.02, m, cap(x, y, zz, x, y - len, zz + .03, wide / n * .85, .03));
		}
	}

	// ------------------------------------------------------------ Samurai
	static Body samurai() {
		Body b = new Body();
		b.hat = .78;
		b.top = 33;
		Mat lack = m(0x8E1118, PLASTIC).worn(.08, .8), black = m(0x17171C, PLASTIC), cloth = m(0x1D2233, CLOTH), gold = m(0xD9A441, METAL), cord = m(0xE7D9B8, CLOTH), fur = m(0xE9E4DA, FUR);
		b.torso(cloth, .2, 1.04);
		b.torso.add(.3, lack, and(ell(0, 22, 0, 4.75, 5.4, 3.15), between(18.2, 25.3))).bump(between(18.2, 23.4), .1, (x, y, z) -> .16 * Math.abs(Math.sin(y * 2.9)) - .08);
		b.torso.paint(cord, and(between(18.4, 23.2), (x, y, z) -> Math.abs(Math.sin(Math.atan2(x, z) * 9)) - .22, (x, y, z) -> Math.abs(Math.sin(y * 2.9)) - .8));
		b.torso.layer(.14, .05, gold, and(skin((x, y, z) -> y - 25.1, .16))).layer(.14, .05, gold, skin((x, y, z) -> y - 18.5, .18)).add(.05, gold, and(cyl('z', 0, 24.1, 2.6, .95, .55, .15)), cap(0, 24.1, 3.1, 0, 24.1, 3.2, .3, .3)).cut(.04, black, and(skin(cyl('z', 0, 24.1, 3.2, .62, .4, .05), .07), front(3)));
		b.torso.layer(.35, .1, m(0x2A2D3D, CLOTH), between(16.9, 18)).add(.15, cord, tube(.2, p(.3, 17.5, 2.9, .32), p(-.9, 16.9, 3.1, .25), p(-1.2, 15.3, 3.1, .18)), tube(.2, p(0, 17.5, 2.9, .32), p(.8, 16.8, 3.1, .25), p(.9, 15.1, 3.1, .18)));
		// geteilter Schurz aus Lamellen
		b.skirt(lack, 17.3, 10.9, 3.6, .11, 0, .02, 3).cut(.06, null, (x, y, z) -> Math.max(Math.abs(Math.sin(Math.atan2(x, z) * 3.5 + Math.PI / 2)) - .13, y - 16.6)).bump(all(), 0, (x, y, z) -> .13 * Math.abs(Math.sin(y * 2.6)) - .06).paint(cord, and((x, y, z) -> Math.abs(Math.sin(Math.atan2(x, z) * 14)) - .28, (x, y, z) -> Math.abs(Math.sin(y * 2.6)) - .55)).paint(gold, below(11.35));
		b.arm(cloth, .25, 1.02).bump(all(), 0, folds(.12, .6));
		for (int i = 0; i < 5; i++) b.arm.add(.02, i == 0 ? black : lack, rot(box(5.95 + i * .13, 25.1 - i * 1.0, 0, .3, .62, 2.25 + i * .06, .18), 5.9, 25, 0, 0, 0, 4));
		b.arm.paint(cord, and((x, y, z) -> 5.9 - x, between(20, 25), (x, y, z) -> Math.abs(Math.sin(z * 4.2)) - .2, (x, y, z) -> Math.abs(Math.sin(y * 3.14)) - .7)).add(.1, lack, and(cap(5.6, 18.6, 0, 5.95, 15, .5, 1.5, 1.2), (x, y, z) -> 5.3 - x + .2 * z, between(14.8, 18.5))).bump(and(between(14.8, 18.5), (x, y, z) -> 5.6 - x), .2, (x, y, z) -> .07 * Math.sin(z * 7));
		b.arm.add(.05, gold, torus('y', 5.95, 14.9, .5, 1.15, .18));
		b.hand(m(0x22242E, LEATHER), .08).add(.05, lack, and(box(6.5, 13.9, .75, .15, .9, .95, .1)));
		b.leg(cloth, .55, 1.08).bump(between(8, 17), 1, folds(.20, .5)).add(.1, lack, and(any(.4, cap(2.15, 8.6, .35, 2.2, 2.2, -.2, 1.78, 1.45), ell(2.15, 6.6, -.4, 1.6, 2.3, 1.6)), between(2.4, 8.8), front(-.9))).bump(and(between(2.4, 8.6), front(.2)), .2, (x, y, z) -> .10 * Math.abs(Math.sin(x * 4.5))).add(.05, gold, torus('y', 2.15, 8.8, .25, 1.72, .2));
		b.boot(m(0x1E1F27, CLOTH), m(0xC9A76A, BONE), 2.8, .05).layer(.14, .05, cord, and((x, y, z) -> Math.abs(z - 1.3 + Math.abs(x - 2.25)) - .18, above(.5)));
		// Kabuto mit Hörnern und Maske
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .14, -5.2, 24.6, -4.9, 5.2, 36.2, 4.4);
		h.add(.3, black, ell(0, 29.3, .1, 1.95, 2.6, 2.3), cap(0, 25.8, -.3, 0, 28, -.2, 1.3, 1.2));
		h.add(.1, lack, and(ell(0, 28.2, .55, 1.95, 2.0, 2.05), between(26.2, 29.15), front(-.4))).bump(and(between(26.4, 29), front(1.2)), .3, (x, y, z) -> .10 * Math.sin((y + Math.abs(x) * .7) * 5.5)).add(.25, lack, cap(0, 28.95, 2.3, 0, 28.6, 2.95, .32, .36)).cut(.08, BLACK, ell(0, 27.6, 2.5, .85, .24, .6));
		teeth(h, m(0xE9DFC4, BONE), 27.78, 2.55, .72, 6, .24, .25);
		h.add(.08, fur, mx(tube(.2, p(.35, 28.1, 2.65, .22), p(1.1, 28.0, 2.55, .24), p(1.75, 27.4, 2.3, .08))), tube(.2, p(0, 26.8, 2.3, .4), p(0, 25.8, 2.5, .28), p(0, 25, 2.5, .08)));
		h.paint(m(0xFFC23A, GLOW), mx(and(rot(ell(.82, 29.62, 2.2, .40, .15, .6), .8, 29.6, 2, 0, 0, 14), front(1.5))));
		h.add(.12, black, and(ell(0, 30.1, -.15, 2.85, 3.0, 3.1), (x, y, z) -> 30.15 - y + Math.max(0, z) * .0)).bump(above(30.3), .2, (x, y, z) -> .09 * Math.pow(Math.abs(Math.cos(Math.atan2(x, z + .15) * 8)), 12));
		for (int i = 0; i < 4; i++) {
			double r = 2.9 + i * .42, y = 29.9 - i * .8;
			h.add(.02, i % 2 == 0 ? lack : black, and(skin(ell(0, y + 1.1, -.2, r + .35, 1.9, r + .5), .17), between(y - .55, y + .25), (x, yy, z) -> z - 1.15 + Math.abs(x) * .10));
		}
		h.add(.08, lack, and(rot(box(0, 30.25, 2.95, 1.9, .16, .85, .12), 0, 30.2, 2.9, 18, 0, 0), all()));
		h.add(.12, gold, mx(tube(.2, p(.25, 31.2, 2.95, .36), p(1.5, 32.1, 3.1, .33), p(2.7, 33.7, 2.8, .25), p(3.3, 35.7, 2.2, .07)))).add(.05, gold, cyl('z', 0, 31.15, 2.95, .58, .25, .1), cyl('y', 0, 33.1, -.15, .5, .25, .1));
		return b;
	}

	// ------------------------------------------------------------ Ninja
	static Body ninja() {
		Body b = new Body();
		b.hat = .7;
		Mat cloth = m(0x15171E, CLOTH), wrap = m(0x2B2F3A, CLOTH), lea = m(0x1E1A1A, LEATHER), steel = m(0x8A919E, METAL), red = m(0xB3161E, CLOTH);
		b.torso(cloth, .16, .98).bump(below(25), 1, folds(.13, .55));
		b.torso.layer(.22, .08, wrap, and((x, y, z) -> Math.abs(x * .62 + (y - 22.2) * (z > 0 ? 1 : -1) * .78) - .75, between(18, 26.2))).layer(.2, .08, lea, and((x, y, z) -> Math.abs(-x * .66 + (y - 22.4) * .75) - .42, between(17.5, 26.6)));
		b.torso.layer(.34, .1, red, between(17.1, 18.5)).bump(between(17.1, 18.5), .1, (x, y, z) -> .05 * Math.sin(y * 11)).add(.1, red, ell(-2.3, 17.5, 2.0, .55, .45, .5), tube(.2, p(-2.3, 17.3, 2.3, .33), p(-2.9, 15.4, 2.6, .28), p(-2.7, 13.4, 2.5, .2)), tube(.2, p(-2.2, 17.3, 2.3, .33), p(-1.9, 15, 2.7, .28), p(-2, 13.2, 2.6, .2)));
		b.torso.add(.03, steel, cyl('z', 1.35, 23.6, 2.35, .33, .2, .05), cyl('z', .55, 22.9, 2.45, .33, .2, .05), cyl('z', -.25, 22.2, 2.45, .33, .2, .05));
		// zwei Schwerter auf dem Rücken
		Part s = b.part(FigMesh.BODY, FigMesh.RIGID, .17, -6.5, 15, -4.6, 6.5, 33.5, -1.7).thin();
		for (int i = -1; i <= 1; i += 2) {
			double a = 33 * i;
			s.add(.02, m(0x0E0E12, PLASTIC), rot(box(0, 20.9, -3.0 - i * .25, .52, 6.2, .28, .24), 0, 22, -3, 0, 0, a)).add(.02, m(0xC79B3B, METAL), rot(any(0, cyl('y', 0, 27.3, -3.0 - i * .25, .95, .15, .06), box(0, 24, -3.0 - i * .25, .58, .18, .34, .1)), 0, 22, -3, 0, 0, a)).add(.02, red, rot(and(cap(0, 27.4, -3.0 - i * .25, 0, 30.6, -3.0 - i * .25, .36, .36)), 0, 22, -3, 0, 0, a)).bump(rot(above(27.5), 0, 22, -3, 0, 0, a), .1, (x, y, z) -> .05 * Math.sin((y * 5 + x * 4)));
		}
		b.arm(cloth, .16, .97).bump(all(), 0, folds(.12, .6)).layer(.2, .08, wrap, between(14.6, 18.4)).bump(between(14.6, 18.4), .2, (x, y, z) -> .07 * Math.sin(y * 7 + x + z)).add(.05, steel, and(cap(5.75, 18, 0, 6.05, 15.3, .5, 1.28, 1.05), (x, y, z) -> 6.15 - x, between(15.2, 18)));
		b.hand(lea, .05);
		b.leg(cloth, .32, 1).bump(between(8, 17), 1, folds(.17, .5)).layer(.2, .08, wrap, between(1.8, 8)).bump(between(1.8, 8), .2, (x, y, z) -> .07 * Math.sin(y * 6.4 + x + z));
		b.boot(wrap, m(0x0C0C0E, RUBBER), 2.6, 0).cut(.1, null, box(1.9, .6, 3.1, .07, 1, .8, .03));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .12, -3.4, 24.6, -3.9, 3.4, 33, 3.6);
		h.add(.5, cloth, ell(0, 29.8, -.15, 2.1, 2.35, 2.5), ell(0, 28.3, .5, 1.72, 1.7, 1.75), cap(0, 25.6, -.3, 0, 27.8, -.2, 1.5, 1.35)).bump(all(), 0, folds(.07, 1));
		h.cut(.12, m(0xB98361, SKIN), and(ell(0, 29.72, 2.2, 1.55, .42, .75))).add(.1, m(0xB98361, SKIN), cap(0, 30, 1.95, 0, 29.3, 2.3, .22, .24)).add(.02, m(0xF2F2EC, EYE), mx(ell(.72, 29.7, 1.72, .42, .2, .22))).paint(m(0x1B120C, EYE), mx(sph(.70, 29.7, 1.95, .17)));
		h.add(.1, steel, and(ell(0, 30.9, -.1, 2.3, 1.9, 2.72), (x, y, z) -> Math.abs(y - 31) - .55, front(.9), (x, y, z) -> Math.abs(x) - 1.55)).layer(.16, .05, m(0x0D0E12, CLOTH), (x, y, z) -> Math.abs(y - 31) - .42).cut(.05, BLACK, and(front(1.5), skin(rot(torus('z', 0, 31, 2.5, .3, .0), 0, 31, 2.5, 0, 0, 0), .07)));
		h.add(.15, red, and(skin(ell(0, 26.6, .1, 2.35, 1.35, 2.25), .35), all())).bump(below(28), .4, folds(.16, 1));
		Part k = b.part(FigMesh.HEAD, FigMesh.CAPE, .2, -2.4, 22.6, -5.2, 2.4, 31.9, -1.6).thin().pivot(0, 31, -2.3).weight((x, y, z) -> step(31, 24, y));
		k.add(.1, m(0x1B1D26, CLOTH), ell(0, 31, -2.75, .6, .45, .4), tube(.2, p(.2, 30.9, -2.8, .3), p(1, 28.2, -3.6, .34), p(.8, 25, -3.9, .2)), tube(.2, p(-.2, 30.9, -2.8, .3), p(-.9, 28.8, -3.3, .34), p(-1.3, 26.2, -3.9, .2)));
		return b;
	}

	// ------------------------------------------------------------ Wächter mit Schakalkopf
	static Body pharao() {
		Body b = new Body();
		b.hat = .8;
		b.top = 33;
		Mat skin = m(0x1F1B20, SCALE).worn(.06, .8), gold = m(0xE0A93A, METAL), blue = m(0x1F4FB8, PLASTIC), linen = m(0xEFE7D2, CLOTH), red = m(0xA32A22, PLASTIC), black = m(0x131117, PLASTIC);
		b.torso(m(0x2A2429, SKIN), 0, 1.06);
		b.abs(1);
		// breiter Halskragen in Ringen
		F kragen = and(ell(0, 24.9, .1, 4.5, 2.1, 3.0), above(23.2));
		b.torso.add(.05, gold, kragen).paint(blue, and(kragen = grow(kragen, .2), (x, y, z) -> Math.sin(Math.hypot(x, z * 1.45) * 4.4) - .0)).paint(red, and(kragen, (x, y, z) -> .75 - Math.sin(Math.hypot(x, z * 1.45) * 2.2 + 1)));
		b.torso.add(.05, gold, and(ell(0, 22.1, 2.3, .95, .8, .55))).add(.05, blue, ell(0, 22.1, 2.75, .5, .42, .3));
		b.torso.add(.1, gold, torus('y', 0, 27, 0, 1.25, .2), torus('y', 0, 26.5, -.05, 1.4, .22));
		b.belt(gold, blue, 17.5, .6);
		b.skirt(linen, 17.2, 9.6, 3.2, .17, 0, .16, 13);
		b.torso.add(.05, gold, (x, y, z) -> Math.max(Math.abs(x) - .85 - (17.3 - y) * .05, Math.max(Math.abs(z - 3.3 - (17.3 - y) * .17) - .2, Math.max(y - 17.2, 9.2 - y))) * .85).paint(blue, and(front(2.6), below(16.8), (x, y, z) -> Math.abs(x) - .5, (x, y, z) -> Math.sin(y * 4.5) - .2));
		b.torso.lo[1] = 8.9;
		b.arm(m(0x2A2429, SKIN), 0, 1.02);
		b.biceps(m(0x2A2429, SKIN), .6);
		b.arm.layer(.24, .08, gold, between(21.9, 23)).paint(blue, between(22.25, 22.6)).layer(.24, .06, gold, between(14.6, 16.9)).paint(blue, and(between(14.9, 16.6), (x, y, z) -> Math.sin(y * 7.4) - .35));
		b.hand(m(0x2A2429, SKIN), 0);
		b.leg(m(0x2A2429, SKIN), 0, 1).layer(.24, .06, gold, and(between(2.2, 4.4))).paint(blue, and(between(2.5, 4.1), (x, y, z) -> Math.sin(y * 7.4) - .35));
		b.boot(m(0x2A2429, SKIN), m(0xB98A3A, LEATHER), 2.6, -.12).layer(.14, .05, gold, and((x, y, z) -> Math.abs(z - 1.5 + Math.abs(x - 2.25) * .8) - .2, above(.45)));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .125, -3.9, 23.4, -4, 3.9, 37, 5.4);
		h.add(.6, black, ell(0, 29.8, -.1, 1.75, 1.9, 2.1), cap(0, 25.6, -.3, 0, 28.8, 0, 1.25, 1.35)).add(.5, black, cap(0, 29.4, 1.4, 0, 28.75, 4.3, 1.02, .46), cap(0, 28.7, 1.2, 0, 28.35, 3.9, .75, .34));
		h.cut(.05, m(0x3A1416, SKIN), (x, y, z) -> Math.max(Math.abs(y - 28.66 + (z - 3) * .1) - .045, Math.max(2.0 - z, Math.abs(x) - 1.5))).add(.12, m(0x0A090C, PLASTIC), sph(0, 28.95, 4.62, .27));
		h.add(.2, black, mx(tube(.3, p(1.05, 31, -.3, .8), p(1.5, 33.4, -.5, .72), p(1.75, 35.9, -.5, .12)))).cut(.15, m(0x5A3230, SKIN), mx(tube(.3, p(1.15, 31.6, .5, .36), p(1.6, 33.4, .25, .36), p(1.78, 35, -.05, .08))));
		h.cut(.12, null, mx(ell(1.0, 30.1, 1.85, .42, .22, .5))).add(.02, m(0xFFC63A, GLOW), mx(ell(.92, 30.1, 1.45, .36, .17, .36))).paint(BLACK, mx(sph(.98, 30.1, 1.78, .09))).paint(gold, mx(and(skin(ell(1.0, 30.1, 1.85, .66, .40, .8), .09), front(.9))));
		// gestreiftes Kopftuch
		F nem = any(.4, and(ell(0, 30.3, -.7, 2.6, 2.6, 2.6), (x, y, z) -> z - .9 - (y - 30) * .25, above(28.4)), mx(tube(.5, p(1.95, 30, -.2, .95), p(2.35, 27.5, .2, .95), p(2.0, 24.8, 1.35, .8))));
		h.add(.05, gold, and(nem, above(24.2))).paint(blue, and(grow(nem, .15), (x, y, z) -> .15 - Math.sin((y - Math.abs(x) * .25) * 5.2), (x, y, z) -> z - .9));
		h.add(.08, gold, tube(.2, p(0, 31.9, 1.25, .28), p(0, 32.7, 1.9, .25), p(0, 33.4, 1.5, .35), p(0, 33.9, 2.1, .14))).add(.02, red, sph(0, 33.45, 1.86, .14));
		return b;
	}

	// ------------------------------------------------------------ Androide
	static Body android() {
		Body b = new Body();
		b.fine = .82;
		b.soft = false;
		b.hat = .66;
		Mat white = m(0xF0F2F6, PLASTIC), black = m(0x17191F, CARBON), joint = m(0x4A4F5A, METAL), blue = m(0x34C8FF, GLOW);
		b.torso(black, 0, .97);
		b.torso.add(.2, white, and(ell(0, 23.0, .1, 4.3, 3.5, 3.15), (x, y, z) -> 21.2 - y + .28 * Math.abs(x), below(25.8))).cut(.06, joint, skin((x, y, z) -> Math.abs(x) - .02 - (y > 23.2 || z < 0 ? 0 : 9), .06));
		b.torso.add(.1, white, and(ell(0, 16.3, -.1, 3.7, 2.4, 2.95), (x, y, z) -> y - 17.3 + .25 * Math.abs(x), (x, y, z) -> 14.6 - y)).bump(between(17.6, 21), .3, (x, y, z) -> .09 * Math.sin(y * 7.5)).add(.1, white, and(ell(0, 19.4, 1.1, 1.3, 1.5, 1.15), front(1)));
		b.torso.cut(.05, joint, cyl('z', 0, 23.3, 3.2, 1.0, .35, .05)).add(.02, m(0x1A2C3A, PLASTIC), cyl('z', 0, 23.3, 2.85, .78, .2, .08)).paint(blue, and(front(2), (x, y, z) -> Math.hypot(x, y - 23.3) - .60));
		b.torso.add(.05, joint, mx(cyl('y', .55, 26.3, -.3, .2, .9, .1)), torus('y', 0, 25.8, -.2, 1.35, .25)).add(.1, white, box(0, 22, -2.35, .55, 2.6, .35, .2)).paint(blue, and(box(0, 22, -2.7, .12, 1.9, .2, .05)));
		b.arm(black, -.06, .98).add(.1, joint, sph(4.7, 24.4, 0, 1.25)).add(.12, white, and(ell(5.0, 24.5, 0, 1.55, 1.75, 1.6), (x, y, z) -> 23.4 - y + (x - 5) * -.5), and(cap(4.95, 22.9, .05, 5.45, 20.6, -.15, 1.25, 1.08), between(20.7, 22.9)), and(cap(5.6, 18.5, -.05, 5.95, 15.2, .45, 1.28, .90), between(15, 18.5)));
		b.arm.add(.05, joint, cyl('x', 5.5, 19.5, -.2, .82, 1.0, .1)).paint(blue, and(skin(cyl('x', 5.5, 19.5, -.2, .5, 2, 0), .07), (x, y, z) -> 6.2 - x)).cut(.04, joint, and((x, y, z) -> Math.abs(z - .25) - .06, (x, y, z) -> 5.9 - x, between(15.4, 18.2))).paint(blue, and((x, y, z) -> Math.abs(z - .25) - .07, (x, y, z) -> 5.9 - x, between(16, 17.6)));
		b.hand(black, -.02).add(.05, white, box(6.42, 13.9, .75, .17, .85, .78, .12)).bump(below(13.2), .1, (x, y, z) -> .05 * Math.signum(Math.sin(y * 6.5)));
		b.leg(black, -.05, .95).add(.15, white, and(any(.4, cap(2.05, 16, 0, 2.15, 10.6, .25, 1.85, 1.28), ell(2.15, 13.6, .4, 1.6, 2.9, 1.6)), (x, y, z) -> 10.8 - y, (x, y, z) -> y - 15.6 - (x - 2) * .6), and(any(.4, cap(2.15, 7.8, .15, 2.2, 2.6, -.3, 1.28, .95), ell(2.15, 6.4, -.5, 1.2, 2.0, 1.2)), between(2.6, 7.7)));
		b.leg.add(.05, joint, cyl('x', 2.15, 9.2, .2, .95, 1.18, .12)).paint(blue, and(skin(cyl('x', 2.15, 9.2, .2, .58, 2, 0), .07), (x, y, z) -> 1.0 - Math.abs(x - 2.15))).cut(.04, joint, and((x, y, z) -> Math.abs(z - .2) - .06, (x, y, z) -> 3 - x, between(11, 15)));
		b.boot(white, black, 2.3, .03).cut(.04, joint, skin((x, y, z) -> z - 1.7 - (y - 1) * .4, .05));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .115, -3, 25.4, -3.4, 3, 32.9, 3.4);
		h.add(.3, black, cap(0, 25.7, -.3, 0, 28, -.1, .95, 1.05)).bump(below(27.3), .2, (x, y, z) -> .08 * Math.sin(y * 9));
		h.add(.5, white, ell(0, 30, -.2, 1.98, 2.15, 2.4), ell(0, 28.4, .6, 1.5, 1.5, 1.65), ell(0, 27.5, 1.2, .8, .55, .75));
		F face = and(ell(0, 29.35, 1.0, 1.52, 1.85, 1.75), front(.7));
		h.cut(.04, joint, grow(face, .3)).add(.02, m(0x0B0D14, CHROME), grow(face, .06)).paint(blue, mx(and(front(1), any(0, and(skin(sph(.68, 29.75, 2.3, .30), .06), all()), sph(.68, 29.75, 2.4, .13))))).paint(blue, and(front(1), (x, y, z) -> Math.abs(y - 28.35 - .0) - .04, (x, y, z) -> Math.abs(x) - .5));
		h.add(.05, joint, mx(cyl('x', 1.95, 29.5, -.2, .68, .2, .08))).paint(blue, mx(and(skin(cyl('x', 2, 29.5, -.2, .42, 1, 0), .06), (x, y, z) -> 1.9 - x))).cut(.04, joint, and(skin((x, y, z) -> Math.abs(x) - .75, .045), (x, y, z) -> z - .3, above(30)));
		return b;
	}

	// ------------------------------------------------------------ Kampfroboter
	static Body mech() {
		Body b = new Body();
		b.fine = .82;
		b.hat = .8;
		b.top = 31.6;
		Mat arm = m(0x4F5B49, METAL).worn(.18, .7), plate = m(0xD9782A, PLASTIC).worn(.14, .9), dark = m(0x25282E, METAL).worn(.15, 1), steel = m(0x9AA0AB, METAL), glow = m(0xFF5A2A, GLOW), paint = m(0x3E4A3C, PLASTIC).worn(.16, .8);
		Part t = b.torso = b.part(FigMesh.BODY, FigMesh.RIGID, .30, -8.6, 12.6, -5.8, 8.6, 29.4, 6);
		t.add(.3, dark, box(0, 16.3, 0, 2.7, 1.6, 1.9, .5), cyl('y', 0, 18.9, 0, 1.9, 2, .2)).bump(between(17.6, 20.4), .1, (x, y, z) -> .14 * Math.sin(y * 6));
		t.add(.1, paint, and(box(0, 23.3, .1, 4.1, 3.0, 2.9, .9), (x, y, z) -> (20 - y) + .25 * Math.abs(x) + Math.max(0, z) * .15)).add(.08, plate, mx(rot(box(2.75, 24.3, 2.75, 1.0, 1.5, .5, .25), 2.7, 24, 2.7, -6, 22, 0))).cut(.05, dark, and(box(0, 21.3, 3.1, 1.7, .55, .5, .1), (x, y, z) -> Math.abs(Math.sin(x * 4)) - .55));
		t.add(.06, steel, cyl('z', 0, 24.1, 2.9, 1.35, .45, .15)).cut(.05, dark, cyl('z', 0, 24.1, 3.5, 1.05, .35, .05)).add(.02, dark, cyl('z', 0, 24.1, 3.0, .95, .28, .08)).paint(glow, and(front(2.8), (x, y, z) -> Math.hypot(x, y - 24.1) - .78)).paint(steel, and(front(2.8), (x, y, z) -> Math.hypot(x, y - 24.1) - .3));
		t.add(.1, dark, mx(box(1.7, 23.6, -3.4, 1.25, 2.4, .95, .35))).add(.05, steel, mx(cyl('y', 1.7, 20.7, -3.5, .78, .8, .1))).paint(glow, mx(and(cyl('y', 1.7, 19.9, -3.5, .55, .3, 0)))).add(.05, steel, mx(cyl('y', 2.5, 27, -2.6, .36, 1.5, .05))).paint(BLACK, mx(and(cyl('y', 2.5, 28.4, -2.6, .24, .3, 0))));
		t.add(.1, paint, mx(box(1.9, 15.2, 1.5, 1.1, 1.6, .5, .25)), box(0, 15.4, 1.85, .7, 1.5, .5, .25)).paint(plate, and(front(1.5), between(15.9, 16.6))).add(.05, steel, mx(tube(.1, p(1.9, 20.5, 1.6, .24), p(2.6, 19, 1.9, .24), p(1.9, 17.4, 1.5, .24))));
		Part a = b.arm = b.part(FigMesh.ARM, FigMesh.BEND, .28, 2.2, 13.2, -3.8, 9.4, 28.4, 3.8).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> step(19.9, 19, y));
		a.add(.2, dark, sph(4.8, 24.5, 0, 1.5), cap(4.9, 23.5, 0, 5.5, 19.8, -.2, .95, .85)).add(.08, paint, rot(box(5.95, 25.1, 0, 1.85, 1.65, 2.4, .65), 5.9, 25, 0, 0, 0, -10)).layer(.14, .05, plate, and((x, y, z) -> 5.2 - x, between(24, 24.7))).paint(m(0xEDEDE6, PLASTIC), and((x, y, z) -> 7.3 - x, (x, y, z) -> Math.abs(z) - .28, between(24.9, 26.4)));
		a.add(.05, steel, cyl('x', 5.5, 19.4, -.2, 1.05, 1.2, .15), mx(cap(4.75, 22.4, -1, 5.1, 19.9, -1, .24, .24))).add(.1, paint, rot(box(5.85, 16.4, .25, 1.35, 2.15, 1.5, .45), 5.8, 16, 0, -6, 0, -4)).add(.05, plate, rot(box(7.1, 16.6, .25, .3, 1.6, 1.0, .2), 5.8, 16, 0, -6, 0, -4)).add(.05, dark, cyl('y', 6.0, 14.3, .6, .95, .5, .1)).cut(.05, glow, and((x, y, z) -> 7.1 - x, (x, y, z) -> Math.abs(z - .25) - .5, (x, y, z) -> Math.abs(Math.sin(y * 4)) - .25, between(15.5, 17.8)));
		b.hand(dark, .14).bump(below(13.2), .1, (x, y, z) -> .07 * Math.signum(Math.sin(y * 6)));
		Part l = b.leg = b.part(FigMesh.LEG, FigMesh.BEND, .28, -.6, .8, -3.4, 5.4, 18.4, 3.8).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> step(9.7, 8.7, y));
		l.add(.15, dark, sph(2.2, 16.3, 0, 1.5), cap(2.2, 15.5, 0, 2.2, 9.5, .2, 1.15, .9), cap(2.2, 9, .2, 2.2, 2, -.3, .95, .75)).add(.08, paint, rot(box(2.3, 13.2, .2, 1.65, 2.5, 1.75, .55), 2.2, 13, 0, -3, 0, 0), box(2.3, 5.2, .0, 1.5, 2.7, 1.65, .5)).add(.08, plate, rot(box(2.3, 9.6, 1.45, 1.1, 1.15, .6, .35), 2.3, 9.5, 1, -10, 0, 0)).add(.05, steel, cyl('x', 2.25, 9.2, .1, 1.05, 1.45, .15)).cut(.05, dark, box(2.3, 5.2, 1.7, .85, .1, .4, .04), box(2.3, 4.6, 1.7, .85, .1, .4, .04), box(2.3, 5.8, 1.7, .85, .1, .4, .04)).add(.05, steel, cap(2.3, 8.2, -1.5, 2.3, 3.4, -1.6, .28, .28)).layer(.1, .03, plate, and(between(14.6, 15.1)));
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .24, -.2, -1, -3, 4.9, 3.9, 4.6).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.3, dark, sph(2.25, 2.4, -.3, 1.05)).add(.1, paint, and(box(2.3, 1.05, .6, 1.5, 1.05, 2.6, .5), (x, y, z) -> y - 2.6 + Math.max(0, z) * .42)).add(.05, plate, box(2.3, .85, 3.1, 1.25, .6, .45, .25)).paint(dark, below(.35)).cut(0, null, below(0));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .15, -3.4, 25, -3.4, 3.4, 33.8, 3.8);
		h.add(.1, dark, cyl('y', 0, 26.4, -.1, 1.25, .9, .1)).add(.15, paint, and(box(0, 29, .1, 2.05, 1.9, 2.3, .8), (x, y, z) -> Math.abs(x) - 2.05 + Math.max(0, 28.5 - y) * .5)).add(.1, plate, rot(box(0, 30.5, 1.7, 1.3, .3, .9, .18), 0, 30, 1, 14, 0, 0)).cut(.06, BLACK, box(0, 29.4, 2.3, 1.65, .42, .5, .15)).add(.02, glow, box(0, 29.4, 2.02, 1.35, .17, .2, .08));
		h.add(.05, dark, box(0, 27.9, 2.1, .85, .7, .5, .2)).cut(.04, BLACK, and((x, y, z) -> Math.abs(Math.sin(x * 5.5)) - .3, box(0, 27.9, 2.6, .7, .5, .2, .05))).add(.05, steel, mx(cyl('x', 2.15, 29, -.1, .75, .3, .1)), cap(-2.3, 29.5, -1, -2.4, 33.3, -.7, .13, .07)).add(.05, dark, mx(box(1.0, 30.9, -.4, .22, .35, 1.3, .1)));
		return b;
	}

	// ------------------------------------------------------------ Hacker mit LED-Maske
	static Body hacker() {
		Body b = new Body();
		b.fine = .82;
		b.hat = .86;
		b.top = 33;
		Mat hood = m(0x24262E, CLOTH), pants = m(0x3A3D45, CLOTH), print = m(0xB54BFF, GLOW), white = m(0xF0F0F2, PLASTIC), neon = m(0x3CFFB4, GLOW), skin = m(0xD9A27E, SKIN);
		b.torso(hood, .50, .98).bump(below(25.5), 1, folds(.20, .5)).layer(.18, .1, m(0x1A1C22, CLOTH), between(14.6, 15.7)).bump(between(14.6, 15.7), .1, (x, y, z) -> .05 * Math.sin(Math.atan2(x, z) * 60));
		b.torso.layer(.17, .1, hood, and(front(1), (x, y, z) -> Math.abs(x) - 2.35 + Math.max(0, y - 17.4) * .55, between(15.9, 19.2)));
		b.torso.paint(print, and(front(1.5), any(0, and(skin((x, y, z) -> Math.hypot(x, y - 22.5) - 1.35, .2), (x, y, z) -> y - 23.2 - Math.abs(x) * 1.1), and((x, y, z) -> Math.abs(x) - .2, between(22.5, 24.3))))).add(.03, white, mx(tube(.05, p(.9, 25.9, 2.1, .19), p(1.9, 23.8, 3.05, .19), p(1.95, 21.9, 2.95, .2)))).add(.1, hood, and(skin(ell(0, 26.2, -.5, 2.9, 1.4, 2.7), .4), (x, y, z) -> y - 27 + (z > 0 ? (z - .5) * .7 : 0)));
		b.arm(hood, .45, .97).bump(all(), 0, folds(.20, .55)).layer(.14, .08, m(0x1A1C22, CLOTH), between(14.2, 15.2)).paint(neon, and((x, y, z) -> Math.abs(z) - .2, (x, y, z) -> 5 - x, between(15.8, 24.6)));
		b.hand(skin, 0);
		b.leg(pants, .40, 1).bump(all(), 0, folds(.17, .5)).add(.1, pants, box(3.85, 12.2, .2, .35, 1.35, 1.1, .2)).add(.03, pants, box(4.15, 13.3, .2, .2, .35, 1.15, .1)).layer(.1, .05, m(0x202228, CLOTH), between(2.3, 3));
		b.boot(white, m(0x3CFFB4, GLOW), 2.5, .22).layer(.1, .05, m(0x1B1D24, PLASTIC), and((x, y, z) -> Math.abs(z + .2 + y * .5) - .42, between(.6, 2.2))).layer(.1, .03, m(0x1B1D24, CLOTH), and((x, y, z) -> Math.abs(x - 2.25) - .42, between(1.2, 2.4), front(.6), (x, y, z) -> Math.abs(Math.sin(z * 4.5)) - .6));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .14, -3.8, 24.8, -4.3, 3.8, 34, 4);
		h.add(.4, m(0x101116, CLOTH), ell(0, 29.6, -.1, 1.9, 2.3, 2.3), cap(0, 25.5, -.3, 0, 28, 0, 1.3, 1.3));
		F hd = ell(0, 29.75, -.45, 2.95, 3.25, 3.2);
		h.add(.1, hood, and(skin(hd, .27), (x, y, z) -> z - 1.35 + .16 * Math.abs(y - 29.5), above(26))).bump(above(25), 1, folds(.13, .6)).add(.15, hood, and(skin((x, y, z) -> Math.hypot(x / 2.35, (y - 29.55) / 2.75) * 2.5 - 2.5, .24), (x, y, z) -> Math.abs(z - 1.3 + .05 * (y - 29.5) * (y - 29.5)) - .28));
		F mask = and(ell(0, 29.3, .9, 1.95, 2.35, 1.75), front(.9));
		h.add(.04, m(0x0D0E13, PLASTIC), mask).paint(neon, and(front(1.2), mx(any(0, rot(and((x, y, z) -> Math.abs(y - 29.9) - .13, (x, y, z) -> Math.abs(x - .85) - .5), .85, 29.9, 2, 0, 0, 40), rot(and((x, y, z) -> Math.abs(y - 29.9) - .13, (x, y, z) -> Math.abs(x - .85) - .5), .85, 29.9, 2, 0, 0, -40)))));
		h.paint(print, and(front(1.2), (x, y, z) -> Math.abs(x) - 1.15, (x, y, z) -> Math.abs(y - 28.45 - .22 * Math.abs(Math.sin(x * 4.1))) - .12)).paint(print, and(front(.6), skin(ell(0, 29.3, .9, 1.78, 2.15, 9), .05)));
		return b;
	}

	// ------------------------------------------------------------ Werwolf
	static Body werwolf() {
		Body b = new Body();
		b.hat = .8;
		Mat fur = m(0x4A3D34, FUR).tone((x, y, z) -> .62 + .75 * fbm(x * .8, y * .45, z * .8)), light = m(0x8A7460, FUR).tone((x, y, z) -> .7 + .6 * fbm(x, y * .5, z)), claw = m(0x1A1614, PLASTIC), jean = m(0x2C3E5C, CLOTH).worn(.2, .6);
		F hair = hair(1);
		b.torso(fur, .28, 1.16).add(1, fur, ell(0, 24.3, -1.6, 3.2, 2.2, 1.7)).paint(light, and(front(.8), (x, y, z) -> Math.hypot(x / 1.9, (y - 21.5) / 4.5) - 1)).bump(above(17), .8, hair);
		b.torso.layer(.22, .1, jean, (x, y, z) -> y - 17.2 - .25 * Math.sin(x * 3)).add(.05, m(0x2A1B12, LEATHER), and(ell(0, 17.0, 0, 3.75, 1.2, 2.6), between(16.7, 17.3))).add(.03, m(0xA9A49A, METAL), box(0, 17, 2.55, .5, .4, .2, .1));
		b.arm(fur, .30, 1.10);
		b.biceps(fur, 1);
		b.arm.bump(all(), 0, hair).add(.3, fur, cap(5.5, 19.2, -1, 5.8, 17.2, -1.5, .5, .08));
		b.hand(m(0x2E2622, LEATHER), .16);
		for (int i = 0; i < 4; i++) b.hand.add(.05, claw, tube(.05, p(5.95, 11.4, .08 + i * .49, .17), p(5.75, 10.7, .2 + i * .49, .13), p(5.45, 10.25, .25 + i * .49, .03)));
		b.hand.layer(.16, .2, fur, above(13.8)).bump(above(13.8), .3, hair);
		b.leg(fur, .22, 1.08).bump(below(9), 1, hair).layer(.22, .05, jean, (x, y, z) -> 8.6 + .7 * Math.sin(x * 4 + z * 3) + .4 * Math.sin(z * 7) - y).bump(above(9), 1, folds(.16, .5));
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .21, .1, -1, -2.6, 4.5, 4.2, 4.8).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.7, fur, cap(2.2, 4, -.3, 2.2, 1.3, -.5, 1.0, .9), ell(2.25, .9, 1.0, 1.15, .9, 1.9)).add(.3, fur, sph(1.45, .6, 2.6, .55), sph(2.25, .65, 2.95, .58), sph(3.05, .6, 2.6, .55)).bump(above(.6), .4, hair);
		for (int i = -1; i <= 1; i++) f.add(.04, claw, cap(2.25 + i * .8, .55, 3.0 - Math.abs(i) * .35, 2.25 + i * .85, .15, 3.95 - Math.abs(i) * .4, .2, .03));
		f.cut(0, null, below(0));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .125, -4, 24.4, -4.6, 4, 35, 5);
		h.add(.8, fur, ell(0, 29.7, -.3, 2.05, 2.0, 2.2), ell(0, 27, -.9, 2.3, 2.3, 2.0), mx(ell(1.5, 28.4, -.1, 1.0, 1.4, 1.2)));
		h.add(.6, light, cap(0, 29.2, 1.3, 0, 28.95, 3.55, 1.0, .58)).add(.45, light, cap(0, 27.9, 1.0, 0, 27.45, 3.05, .72, .42));
		h.cut(.15, m(0x4A1216, SKIN), rot(ell(0, 28.35, 2.95, .72, .28, 1.6), 0, 28.4, 1.2, 9, 0, 0)).add(.1, m(0xB04A50, SKIN), ell(0, 27.95, 2.35, .42, .13, 1.0)).add(.12, m(0x141012, PLASTIC), ell(0, 29.35, 4.0, .40, .30, .28)).cut(.05, BLACK, mx(ell(.2, 29.25, 4.25, .09, .07, .15)));
		Mat tooth = m(0xF0E8D2, BONE);
		h.add(.03, tooth, mx(cap(.42, 28.75, 3.55, .44, 27.95, 3.68, .15, .02)), mx(cap(.36, 27.75, 3.05, .38, 28.5, 3.25, .13, .02)));
		for (int i = 0; i < 4; i++) h.add(.02, tooth, mx(cap(.60 + i * .04, 28.62, 3.1 - i * .38, .60 + i * .04, 28.25, 3.12 - i * .38, .1, .03)));
		h.add(.3, fur, mx(cap(.35, 30.35, 1.6, 1.4, 30.65, 1.1, .36, .34))).cut(.15, null, mx(ell(.82, 29.95, 1.85, .40, .22, .45))).add(.02, m(0xFFC21E, GLOW), mx(ell(.78, 29.97, 1.52, .33, .18, .3))).paint(BLACK, mx(ell(.80, 29.97, 1.82, .10, .16, .14)));
		h.bump((x, y, z) -> z - 1.9, .8, hair).bump(front(1.9), .5, (x, y, z) -> .05 * Math.sin(x * 9 + y * 3)).add(.25, fur, mx(and(rot(ell(1.45, 32.0, -.5, .85, 1.9, .5), 1.4, 31, -.5, -8, 20, -16), above(30.4)))).cut(.12, m(0x6A4A44, SKIN), mx(rot(ell(1.5, 32.1, .05, .5, 1.35, .35), 1.4, 31, -.5, -8, 20, -16)));
		Part s = b.part(FigMesh.BODY, FigMesh.TAIL, .33, -2, 5.5, -7.5, 2, 17.5, -1).pivot(0, 16, -1.8).weight((x, y, z) -> step(-2, -6, z));
		s.add(.5, fur, tube(.6, p(0, 16, -1.9, .65), p(0, 14.2, -3.9, 1.1), p(0, 11, -5, 1.25), p(0, 7.4, -5.2, .25))).bump(all(), 0, hair);
		return b;
	}

	// ------------------------------------------------------------ Dämon
	static Body daemon() {
		Body b = new Body();
		b.fine = .78;
		b.hat = .74;
		Mat skin = m(0x741612, SKIN).tone((x, y, z) -> .72 + .5 * fbm(x * .9, y * .9, z * .9)), lava = m(0xFF8A1E, GLOW), horn = m(0x1C1716, BONE).tone((x, y, z) -> 1 + .4 * Math.sin(y * 8 + x * 3)), dark = m(0x1E1414, LEATHER), claw = m(0x120E0E, PLASTIC), iron = m(0x4A4546, METAL);
		F crack = (x, y, z) -> cells(x * .62, y * .62, z * .62) - .085;
		b.torso(skin, .10, 1.14);
		b.abs(1.3);
		b.torso.bump(above(17), .5, (x, y, z) -> .10 * (step(0, .25, cells(x * .62, y * .62, z * .62)) - 1)).paint(lava, and(crack, above(18), (x, y, z) -> .53 - fbm(x * .5 + 3, y * .5, z * .5)));
		b.torso.layer(.3, .1, dark, between(16.2, 18)).layer(.16, .05, iron, and(between(16.2, 18), (x, y, z) -> Math.abs(Math.sin(Math.atan2(x, z) * 7)) - .35, (x, y, z) -> Math.abs(y - 17.1) - .5)).add(.05, iron, cyl('z', 0, 17.1, 2.8, 1.05, .35, .12)).add(.03, m(0xE8DCC0, BONE), ell(0, 17.25, 3.15, .55, .6, .3)).cut(.04, BLACK, mx(sph(.22, 17.35, 3.4, .16)));
		b.torso.add(.2, horn, mx(tube(.1, p(2.6, 25.9, -.5, .55), p(3.3, 27.3, -.9, .3), p(3.5, 28.1, -1.3, .04))));
		b.skirt(dark, 16.4, 9.8, 3.4, .11, 1.3, .22, 6);
		b.arm(skin, .08, 1.10);
		b.biceps(skin, 1);
		b.arm.bump(all(), 0, (x, y, z) -> .09 * (step(0, .25, cells(x * .62, y * .62, z * .62)) - 1)).paint(lava, and(crack, (x, y, z) -> .53 - fbm(x * .5 + 3, y * .5, z * .5))).layer(.25, .08, iron, between(14.9, 17.3)).add(.05, horn, cap(6.7, 16.8, .2, 7.9, 17.3, .1, .33, .03), cap(6.8, 15.5, .4, 7.9, 15.7, .4, .3, .03));
		b.hand(m(0x3A1210, SKIN), .10);
		for (int i = 0; i < 4; i++) b.hand.add(.05, claw, tube(.05, p(5.95, 11.4, .08 + i * .49, .16), p(5.72, 10.6, .15 + i * .49, .03)));
		b.leg(skin, .06, 1.06).bump(all(), 0, (x, y, z) -> .09 * (step(0, .25, cells(x * .62, y * .62, z * .62)) - 1)).paint(lava, and(crack, (x, y, z) -> .53 - fbm(x * .5 + 3, y * .5, z * .5)));
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .22, .3, -1, -2.4, 4.3, 4, 3.6).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.5, skin, cap(2.2, 3.8, -.3, 2.2, 1.8, -.3, .9, 1.0)).add(.2, claw, and(any(.1, ell(1.75, .7, .8, .62, 1.3, 1.6), ell(2.75, .7, .8, .62, 1.3, 1.6)), (x, y, z) -> y - 2 + .35 * z)).cut(0, null, below(0));
		b.face(skin, 0xFFB020, null);
		Part h = b.head;
		h.lo = new double[]{-4.9, 25.4, -4.4};
		h.hi = new double[]{4.9, 37.4, 4};
		h.add(.35, skin, mx(rot(cap(.25, 30.35, 2.1, 1.35, 30.75, 1.5, .32, .26), .8, 30.5, 2, 0, 0, 8)), cap(0, 27.2, 1.5, 0, 26.6, 1.9, .5, .22)).paint(m(0xFFC02A, GLOW), mx(sph(.76, 29.68, 1.52, .55)));
		h.add(.2, horn, mx(tube(.3, p(1.15, 31.1, .7, .75), p(2.5, 32.2, .7, .66), p(3.5, 33.8, .2, .5), p(3.5, 35.4, -.4, .32), p(2.7, 36.8, -.5, .05)))).bump(and(above(31.8)), .3, (x, y, z) -> .07 * Math.sin(y * 7));
		h.add(.05, m(0xEFE6CF, BONE), mx(cap(.35, 28.15, 2.15, .36, 27.6, 2.3, .10, .02)));
		wings(b, m(0x4A1210, LEATHER).tone((x, y, z) -> .6 + .7 * fbm(x * .7, y * .7, 3)), m(0x2A1010, SKIN), 13.5, 1);
		return b;
	}

	/** Fledermaus- oder Drachenflügel mit Fingern und gespannter Haut. */
	static void wings(Body b, Mat web, Mat bone, double span, double size) {
		Part p = b.part(FigMesh.BODY, FigMesh.WING, .40, .6, 8, -6.2, span + 1.4, 36, -1.4).mirror().thin().pivot(1.3, 24, -2.3).weight((x, y, z) -> 1);
		double[] a = {1.3, 24, -2.4}, e = {span * .46, 31.2, -4.2}, w = {span * .66, 33.6, -4.4};
		double[][] tip = {{span, 25.5, -4.6}, {span * .9, 17, -4.9}, {span * .56, 11, -4.6}, {span * .24, 11.5, -3.6}};
		F f = (x, y, z) -> {
			// Umriss der Haut: zwischen den Fingern nach innen gewölbt
			double top = x < e[0] ? a[1] + (e[1] - a[1]) * (x - a[0]) / (e[0] - a[0]) : x < w[0] ? e[1] + (w[1] - e[1]) * (x - e[0]) / (w[0] - e[0]) : w[1] + (tip[0][1] - w[1]) * (x - w[0]) / (tip[0][0] - w[0]);
			double bot = 99;
			double[][] l = {{1.2, 17, 0}, tip[3], tip[2], tip[1], tip[0]};
			for (int i = 0; i < 4; i++) if (x >= l[i][0] && x <= l[i + 1][0]) {
				double t = (x - l[i][0]) / (l[i + 1][0] - l[i][0]);
				bot = l[i][1] + (l[i + 1][1] - l[i][1]) * t + Math.sin(t * Math.PI) * (i == 3 ? 1.6 : 2.3);
			}
			double zc = -2.4 - 2.1 * step(1, span * .6, x) + .22 * Math.sin(x * 1.3 + y * .25);
			return Math.max(Math.abs(z - zc) - .36, Math.max(Math.max(1.2 - x, x - tip[0][0]), Math.max((y - top) * .7, (bot - y) * .6))) * .8;
		};
		p.add(0, web, f).add(.15, bone, tube(.3, p(a[0], a[1], a[2], .62), p(e[0], e[1], e[2], .52), p(w[0], w[1], w[2], .46)));
		for (double[] t : tip) p.add(.15, bone, tube(.2, p(w[0], w[1], w[2], .42), p((w[0] + t[0]) / 2 + .5, (w[1] + t[1]) / 2 + .5, (w[2] + t[2]) / 2, .34), p(t[0], t[1], t[2], .18)));
		p.add(.05, m(0x15100E, BONE), cap(w[0], w[1], w[2], w[0] + .3, w[1] + 1.7, w[2] + .8, .4, .05));
	}

	// ------------------------------------------------------------ Drache
	static Body drache() {
		Body b = new Body();
		b.hat = .8;
		Mat sc = m(0x1F6B4A, SCALE).tone((x, y, z) -> .68 + .6 * fbm(x * .7, y * .7, z * .7)), belly = m(0xD8B56A, SCALE).tone((x, y, z) -> .8 + .25 * Math.sin(y * 4.2)), horn = m(0xE6D8B8, BONE).tone((x, y, z) -> .85 + .2 * Math.sin(y * 7 + z * 6)), claw = m(0x211A16, PLASTIC), gold = m(0xD9A441, METAL);
		b.torso(sc, .14, 1.12);
		b.torso.paint(belly, and(front(.6), (x, y, z) -> Math.abs(x) - 1.9 + Math.max(0, y - 23) * .25, below(27))).bump(and(front(.6), (x, y, z) -> Math.abs(x) - 1.9), .2, (x, y, z) -> .12 * Math.abs(Math.sin(y * 2.1)));
		for (int i = 0; i < 5; i++) b.torso.add(.2, horn, cap(0, 25.5 - i * 2.1, -2.35 + (i > 2 ? .3 : 0), 0, 26 - i * 2.1, -4.0 + i * .2, .5, .05));
		b.torso.layer(.28, .1, m(0x4A2F1C, LEATHER), between(16.6, 17.7)).add(.05, gold, cyl('z', 0, 17.15, 2.75, .85, .3, .1)).add(.03, m(0xE23A2A, CHROME), ell(0, 17.15, 3.05, .45, .45, .25));
		b.skirt(m(0x6A1E1A, CLOTH), 16.8, 10.6, 3.35, .10, 1.5, .22, 6);
		b.arm(sc, .12, 1.08);
		b.biceps(sc, .9);
		b.arm.add(.2, horn, cap(5.6, 19.4, -1, 5.7, 18.9, -2.5, .42, .04), cap(5.4, 25.6, -.3, 6.9, 26.9, -.8, .5, .05)).layer(.22, .08, gold, between(15, 16.2));
		b.hand(sc, .12);
		for (int i = 0; i < 4; i++) b.hand.add(.05, claw, tube(.05, p(5.95, 11.4, .08 + i * .49, .17), p(5.75, 10.7, .2 + i * .49, .12), p(5.5, 10.3, .2 + i * .49, .03)));
		b.leg(sc, .12, 1.08).paint(belly, and(front(.9), (x, y, z) -> Math.abs(x - 2.1) - .7, between(1, 8)));
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .21, .1, -1, -2.7, 4.5, 4.2, 4.8).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.6, sc, cap(2.2, 4, -.3, 2.2, 1.2, -.5, .95, .9), ell(2.25, .85, .9, 1.1, .85, 1.7)).add(.3, sc, cap(1.7, .7, 1.8, 1.25, .55, 2.9, .55, .48), cap(2.25, .7, 1.8, 2.25, .55, 3.2, .55, .5), cap(2.8, .7, 1.8, 3.25, .55, 2.9, .55, .48));
		for (int i = -1; i <= 1; i++) f.add(.04, claw, cap(2.25 + i * 1.0, .6, 3.3 - Math.abs(i) * .3, 2.25 + i * 1.15, .12, 4.3 - Math.abs(i) * .35, .24, .03));
		f.cut(0, null, below(0));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .125, -3.6, 25, -6.2, 3.6, 34.6, 5.6);
		h.add(.7, sc, ell(0, 29.7, -.2, 1.85, 1.75, 2.2), cap(0, 25.8, -.4, 0, 28.6, -.3, 1.5, 1.4)).add(.6, sc, cap(0, 29.35, 1.4, 0, 29.0, 4.1, 1.12, .72), ell(0, 29.55, 4.1, .8, .5, .7)).add(.5, belly, cap(0, 28.0, .9, 0, 27.55, 3.7, .85, .5));
		h.cut(.12, m(0x5A1418, SKIN), rot(ell(0, 28.42, 3.1, .95, .25, 2.1), 0, 28.4, 1.2, 8, 0, 0)).add(.1, m(0xC04A3A, SKIN), ell(0, 28.0, 2.9, .4, .12, 1.3)).cut(.06, BLACK, mx(ell(.38, 29.75, 4.65, .13, .09, .2)));
		for (int i = 0; i < 6; i++) h.add(.02, m(0xF3ECD8, BONE), mx(cap(.78 - (i == 0 ? .25 : 0), 28.72, 4.5 - i * .48, .76 - (i == 0 ? .25 : 0), 28.15 + .03 * i, 4.55 - i * .48, .13, .02)), mx(cap(.56 - (i == 0 ? .2 : 0), 27.85, 3.95 - i * .46, .6 - (i == 0 ? .2 : 0), 28.35, 4.0 - i * .46, .11, .02)));
		h.add(.3, sc, mx(cap(.6, 30.65, 1.9, 1.5, 30.95, .7, .38, .42))).cut(.15, null, mx(ell(1.12, 30.15, 1.65, .42, .26, .45))).add(.02, m(0xFFB61E, GLOW), mx(sph(1.0, 30.15, 1.3, .36))).paint(BLACK, mx(ell(1.12, 30.15, 1.6, .2, .30, .09)));
		h.add(.2, horn, mx(tube(.3, p(1.05, 31, -.6, .62), p(1.7, 32.2, -2.2, .52), p(2.1, 32.9, -3.9, .36), p(2.0, 34.2, -5.5, .04))), mx(tube(.2, p(1.7, 29.4, -.7, .4), p(2.5, 29.3, -2, .26), p(3.0, 29.9, -3, .03))), cap(0, 30.1, 3.6, 0, 31.1, 3.9, .3, .03)).add(.15, horn, cap(0, 31.3, .2, 0, 32.2, -.6, .36, .04), cap(0, 30.8, -1.4, 0, 31.6, -2.5, .36, .04), cap(0, 28.8, -2.1, 0, 29.1, -3.4, .36, .04));
		Part s = b.part(FigMesh.BODY, FigMesh.TAIL, .33, -2.6, .8, -14.5, 2.6, 17.8, -.8).pivot(0, 16, -1.6).weight((x, y, z) -> Math.pow(step(-1.6, -13, z), .8));
		s.add(.6, sc, tube(.8, p(0, 16, -1.6, 1.7), p(0, 12, -3.4, 1.45), p(0, 7, -5.4, 1.1), p(0, 3.6, -8.2, .8), p(0, 2.9, -11, .5), p(0, 4, -13.4, .2)));
		double[][] sp = {{14, -4.3}, {10.4, -5.6}, {6.9, -7.0}, {4.9, -9}, {4.0, -11}};
		for (double[] q : sp) s.add(.15, horn, cap(0, q[0] - .5, q[1] + .5, 0, q[0] + 1, q[1] - .7, .42, .04));
		s.add(.1, horn, mx(rot(ell(.35, 4.1, -13.2, 1.0, .28, .5), 0, 4, -13.2, 30, 38, 0)));
		wings(b, m(0x2F7A52, LEATHER).tone((x, y, z) -> .6 + .6 * fbm(x * .7, y * .7, 3)), sc, 14, 1);
		return b;
	}

	// ------------------------------------------------------------ Skelett
	static Body skelett() {
		Body b = new Body();
		b.hat = .68;
		Mat bone = m(0xD9CDB0, BONE).tone((x, y, z) -> .70 + .5 * fbm(x * 1.1, y * 1.1, z * 1.1)), old = m(0x9A8A68, BONE).worn(.2, 1.2);
		Part t = b.torso = b.part(FigMesh.BODY, FigMesh.RIGID, .235, -5.4, 13, -3.4, 5.4, 27.6, 3.2).thin();
		for (int i = 0; i < 12; i++) {
			double y = 15.9 + i * .93, z = -1.0 - .45 * Math.sin((y - 15.9) / 10.2 * Math.PI);
			t.add(.12, i % 2 == 0 ? bone : old, cyl('y', 0, y, z, .58, .36, .15), i > 9 ? sph(0, y, z, .3) : cap(0, y, z - .4, 0, y - .25, z - 1.25, .24, .15), mx(cap(.3, y, z, 1.0, y - .1, z - .35, .2, .12)));
		}
		for (int i = 0; i < 7; i++) {
			double y = 24.9 - i * .98, w = new double[]{1.9, 2.7, 3.15, 3.35, 3.35, 3.15, 2.8}[i], d = new double[]{1.5, 2.0, 2.3, 2.35, 2.25, 2.0, 1.6}[i], dr = 1.25;
			t.add(.1, bone, mx(tube(.12, p(.4, y, -1.35, .21), p(w * .7, y + .1, -1.55, .24), p(w, y - dr * .45, -.1, .25), p(w * .8, y - dr * .95, d * .78, .24), p(i < 5 ? .5 : w * .5, y - dr + (i < 5 ? .15 : -.05), d, .21))));
		}
		t.add(.15, bone, box(0, 22.3, 2.12, .48, 2.4, .2, .18), box(0, 24.7, 1.85, .7, .5, .22, .18)).add(.15, bone, mx(tube(.15, p(.5, 25.1, 1.7, .3), p(2.5, 25.4, .9, .26), p(4.3, 25.2, -.3, .32))), mx(and(rot(ell(2.9, 23.4, -2.0, 1.35, 2.1, .24), 2.9, 23.4, -2, 0, -18, 10), all())), mx(cap(3.2, 24.8, -1.9, 4.7, 24.9, -.5, .3, .36)));
		t.add(.25, bone, mx(rot(ell(1.75, 16.7, -.3, 1.55, 1.6, .42), 1.7, 16.7, 0, 18, 38, 0)), ell(0, 16.3, -1.1, .95, 1.1, .5), mx(cap(1.9, 15.6, .1, .35, 14.9, .95, .42, .33)), mx(cap(1.3, 15, -.6, .8, 14.2, .1, .36, .36)));
		Part a = b.arm = b.part(FigMesh.ARM, FigMesh.BEND, .2, 3.4, 13.8, -1.9, 7.2, 26, 2).mirror().thin().pivot(4.6, 24.6, 0).weight((x, y, z) -> step(20, 18.9, y));
		a.add(.25, bone, sph(4.75, 24.5, 0, .72), cap(4.8, 24.2, 0, 5.45, 20.1, -.15, .36, .33), sph(5.3, 19.75, -.1, .45), sph(5.72, 19.75, -.15, .42)).add(.2, bone, cap(5.3, 19, -.35, 5.75, 15.2, .2, .32, .24), cap(5.7, 19, .05, 6.05, 15.2, .8, .26, .32), sph(5.35, 19.2, -.5, .42), sph(5.9, 15, .5, .5));
		Part n = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .135, 4.9, 10.3, -.8, 7.1, 15.4, 2.9).mirror().thin().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		n.add(.12, old, ell(6, 14.6, .6, .36, .42, .68));
		for (int i = 0; i < 4; i++) {
			double z = -.02 + i * .5;
			n.add(.06, bone, cap(6.0, 14.2, .3 + i * .2, 6.08, 13.1, z, .15, .18), cap(6.1, 12.85, z, 6.14, 12.1, z + .04, .18, .14), cap(6.12, 11.85, z + .04, 5.98, 11.25, z + .06, .16, .1), cap(5.93, 11.05, z + .06, 5.75, 10.65, z + .06, .13, .07));
		}
		n.add(.06, bone, cap(5.95, 14.3, 1.1, 5.75, 13.5, 1.75, .17, .18), cap(5.72, 13.25, 1.9, 5.65, 12.6, 2.05, .17, .12));
		Part l = b.leg = b.part(FigMesh.LEG, FigMesh.BEND, .22, .8, 1.3, -1.9, 3.8, 17.6, 2).mirror().thin().pivot(2, 16.4, 0).weight((x, y, z) -> step(9.7, 8.5, y));
		l.add(.3, bone, sph(1.9, 16.3, 0, .72), cap(1.9, 16.2, 0, 2.55, 15.5, -.1, .42, .5), cap(2.45, 15.5, -.1, 2.15, 10.2, .25, .46, .42), sph(1.75, 9.75, .15, .58), sph(2.6, 9.75, .15, .55)).add(.15, bone, ell(2.18, 9.7, 1.0, .5, .6, .3)).add(.25, bone, sph(1.85, 8.75, .15, .5), sph(2.5, 8.75, .15, .48), cap(2.05, 8.7, .2, 2.05, 2.3, -.15, .46, .34), cap(2.75, 8.4, -.15, 2.7, 2.2, -.35, .2, .24));
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .165, .9, -1, -2, 3.8, 2.7, 3.9).mirror().thin().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.25, bone, ell(2.25, 1.6, -.2, .62, .55, .7), ell(2.2, .8, -1.1, .5, .75, .6), ell(2.25, 1.2, .7, .75, .42, .7));
		for (int i = 0; i < 5; i++) f.add(.08, bone, cap(1.75 + i * .25, 1.1, 1.1, 1.45 + i * .42, .55, 2.35 - Math.abs(i - 1) * .1, .19, .2), cap(1.45 + i * .42, .45, 2.65 - Math.abs(i - 1) * .12, 1.42 + i * .44, .3, 3.3 - Math.abs(i - 1) * .2, .18, .13));
		f.cut(0, null, below(0));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .12, -2.6, 25.3, -3.1, 2.6, 33, 3);
		for (int i = 0; i < 3; i++) h.add(.08, bone, cyl('y', 0, 25.9 + i * .72, -.5 + i * .08, .5, .26, .1));
		skull(h, bone, old, m(0xFF3A1E, GLOW));
		return b;
	}

	/** Totenkopf auf normaler Kopfhöhe. */
	static void skull(Part h, Mat bone, Mat old, Mat eye) {
		h.add(.6, bone, ell(0, 30.25, -.3, 1.95, 1.95, 2.25)).add(.45, bone, ell(0, 29.1, 1.1, 1.3, 1.0, 1.0), mx(cap(.95, 29.25, 1.45, 1.65, 29.35, .2, .26, .2))).add(.25, bone, mx(cap(.25, 30.35, 1.95, 1.35, 30.45, 1.45, .27, .26)));
		h.cut(.25, m(0x120C0A, RUBBER), mx(ell(.76, 29.72, 2.0, .53, .50, .95))).cut(.1, m(0x120C0A, RUBBER), and(mx(rot(ell(.17, 29.0, 2.1, .2, .42, .6), .1, 29, 2, 0, 0, -18))));
		h.add(.02, eye, mx(sph(.74, 29.72, 1.35, .17)));
		h.add(.2, bone, ell(0, 28.45, 1.35, .98, .42, .78)).add(.25, bone, mx(tube(.25, p(1.5, 29.3, .1, .28), p(1.45, 28, .25, .34), p(.85, 27.3, 1.5, .36), p(0, 27.15, 1.95, .38))));
		for (int i = 0; i < 8; i++) {
			double a = (i - 3.5) * .30, x = Math.sin(a) * 1.02, z = 1.2 + Math.cos(a) * .92;
			h.add(.03, old, box(x, 28.17, z, .125, .2, .12, .07), box(x * .97, 27.76, z - .02, .12, .19, .12, .07));
		}
		h.bump(all(), 0, (x, y, z) -> -.05 * step(.06, 0, cells(x * .5, y * .5, z * .5)));
	}

	// ------------------------------------------------------------ Sensenmann
	static Body sensenmann() {
		Body b = new Body();
		b.hat = .95;
		b.top = 33.6;
		Mat robe = m(0x16151C, CLOTH).tone((x, y, z) -> .8 + .5 * fbm(x * .5, y * .2, z * .5)), in = m(0x060508, CLOTH), bone = m(0xCFC4A8, BONE).tone((x, y, z) -> .68 + .5 * fbm(x * 1.1, y * 1.1, z * 1.1)), old = m(0x8E8062, BONE), soul = m(0x6CF0FF, GLOW), iron = m(0x6A6E78, METAL);
		b.torso(robe, .45, 1.04).bump(below(26), 1, drape(.34, .9));
		b.torso.add(.2, robe, and(ell(0, 25.1, -.1, 5.1, 2.1, 3.2), above(23.6))).bump(above(23.4), .5, drape(.26, .9)).cut(.1, in, and((x, y, z) -> z < 0 ? 9 : Math.abs(x) - (y - 20.5) * .18, front(2.2), above(20.6)));
		b.torso.layer(.50, .1, m(0x4A3A2C, LEATHER), between(17.2, 18.3)).add(.05, iron, torus('z', .2, 17.7, 3.2, .55, .17)).add(.05, iron, tube(.02, p(1.9, 17.4, 3.2, .18), p(2.1, 16.2, 3.9, .18), p(2.2, 15.2, 4.0, .18))).add(.05, soul, ell(2.2, 14.4, 4.0, .5, .7, .5));
		b.skirt(robe, 17.4, .9, 3.35, .15, 0, .55, 8).cut(.1, null, (x, y, z) -> y - 1.6 - 1.1 * fbm(x * 1.1, 0, z * 1.1) * 1.6);
		Part a = b.arm = b.part(FigMesh.ARM, FigMesh.BEND, .29, 1.8, 11.8, -4, 9.6, 28, 4.4).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> step(20.4, 18.4, y));
		a.add(.9, robe, ell(4.75, 24.3, 0, 1.75, 2.0, 1.85), cap(4.8, 24, 0, 5.5, 19.4, -.2, 1.55, 1.5), cap(5.5, 19.4, -.2, 6.0, 14.2, .2, 1.5, 2.25)).bump(all(), 0, drape(.36, .9)).cut(.1, null, (x, y, z) -> y - 13.6 - .8 * noise(x * 1.5, 1, z * 1.5)).cut(.15, in, cap(6.0, 12.8, .25, 5.8, 16.5, .1, 2.0, 1.1));
		skelett2(b, bone, old);
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .125, -4.2, 24.2, -5, 4.2, 35, 4.6);
		skull(h, bone, old, soul);
		F hd = any(.8, ell(0, 29.9, -.5, 3.1, 3.5, 3.5), cap(0, 32.3, -1, 0, 31.6, -3.6, 1.6, .5), ell(0, 26.6, -.3, 3.3, 2.0, 2.9));
		h.add(0, robe, and(skin(hd, .27), (x, y, z) -> z - 1.9 + .10 * Math.abs(x) + (y < 28 ? -(28 - y) * .35 : 0), above(24.9))).bump((x, y, z) -> -hd.d(x, y, z) - .1, .2, drape(.26, .9)).add(.2, robe, and(skin((x, y, z) -> (Math.hypot(x / 2.65, (y - 29.7) / 3.3) - 1) * 2.7, .32), (x, y, z) -> Math.abs(z - 1.85 - .35 * step(30, 33, y)) - .45, above(26.4)));
		h.paint(in, and(grow(hd, -.05), (x, y, z) -> 1.35 - Math.hypot(x / 1.7, (y - 29.3) / 2.2) * 1.0 - .0, (x, y, z) -> z - 2.2)).bump(all(), 0, (x, y, z) -> 0);
		return b;
	}

	static void skelett2(Body b, Mat bone, Mat old) {
		Part n = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .15, 4.9, 10.1, -.8, 7.1, 16.6, 2.9).mirror().thin().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		n.add(.12, old, ell(6, 14.6, .6, .36, .42, .68), cap(5.8, 16.5, .2, 5.9, 15, .5, .34, .4));
		for (int i = 0; i < 4; i++) {
			double z = -.02 + i * .5;
			n.add(.06, bone, cap(6.0, 14.2, .3 + i * .2, 6.08, 13.1, z, .16, .18), cap(6.1, 12.85, z, 6.14, 12.0, z + .04, .18, .15), cap(6.12, 11.75, z + .04, 5.98, 11.1, z + .06, .16, .11), cap(5.93, 10.9, z + .06, 5.75, 10.45, z + .06, .13, .07));
		}
		n.add(.06, bone, cap(5.95, 14.3, 1.1, 5.75, 13.5, 1.75, .17, .18), cap(5.72, 13.25, 1.9, 5.65, 12.6, 2.05, .17, .12));
	}

	// ------------------------------------------------------------ Alien
	static Body alien() {
		Body b = new Body();
		b.fine = .82;
		b.hat = .9;
		b.top = 34.6;
		Mat skin = m(0x8E9C93, SKIN).tone((x, y, z) -> .82 + .32 * fbm(x * .9, y * .9, z * .9)), dark = m(0x5E6E68, SKIN), suit = m(0x39424E, CARBON), glow = m(0x7CFF5A, GLOW), eye = m(0x050609, CHROME), steel = m(0xA9B2BE, METAL);
		b.torso(suit, -.30, .88).add(.9, suit, ell(0, 23.1, .1, 2.9, 2.7, 1.95));
		b.torso.add(.3, suit, and(ell(0, 24.9, -.1, 3.6, 1.1, 2.0))).paint(glow, and(front(0), skin(mx((x, y, z) -> Math.abs(x - .9 - .25 * Math.sin(y * .8)) - .02), .17), between(17, 24.3))).add(.05, steel, cyl('z', 0, 23.2, 1.85, .7, .3, .12)).add(.02, glow, sph(0, 23.2, 2.1, .36)).add(.1, steel, torus('y', 0, 25.9, -.2, 1.15, .22));
		b.torso.bump(and(between(17, 22)), .5, (x, y, z) -> .05 * Math.sin(y * 7));
		b.arm(suit, -.26, .95).paint(glow, and((x, y, z) -> Math.abs(z) - .15, (x, y, z) -> 5.2 - x, between(17.5, 24))).add(.05, steel, torus('y', 5.8, 16.8, .25, .68, .16)).paint(skin, below(16.7));
		Part n = b.hand = b.part(FigMesh.ARM, FigMesh.BEND, .15, 4.6, 8.8, -1.2, 7.4, 16.4, 3).mirror().thin().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		n.add(.35, skin, ell(6.0, 14.1, .6, .40, .95, .72), cap(5.9, 16, .4, 6, 14.6, .55, .48, .42));
		for (int i = 0; i < 3; i++) n.add(.14, skin, tube(.15, p(6.05, 13.5, .1 + i * .5, .25), p(6.2, 11.9, .0 + i * .58, .21), p(6.1, 10.6, .05 + i * .6, .22), p(5.8, 9.5, .05 + i * .6, .13)));
		n.add(.14, skin, tube(.15, p(5.85, 14.3, 1.2, .25), p(5.6, 13.2, 1.95, .2), p(5.55, 12.2, 2.1, .14)));
		b.leg(suit, -.28, .9).paint(glow, and((x, y, z) -> Math.abs(z - .1) - .15, (x, y, z) -> 2.6 - x, between(3.5, 15))).add(.05, steel, torus('y', 2.15, 9.2, .25, .95, .15));
		b.boot(suit, dark, 2.4, -.15).add(.05, steel, torus('y', 2.2, 2.4, -.35, .85, .16));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .14, -3.9, 25.3, -4.6, 3.9, 35.3, 3.6);
		h.add(.9, skin, ell(0, 31.4, -.75, 2.85, 2.95, 3.3), ell(0, 28.9, .55, 1.6, 1.9, 1.6)).add(.6, skin, ell(0, 27.35, 1.0, .68, .6, .62), cap(0, 25.5, -.3, 0, 28, -.2, .62, .72));
		h.cut(.3, dark, mx(rot(ell(1.22, 30.0, 1.72, .98, .62, .7), 1.2, 30, 1.7, 0, 24, 32))).add(.05, eye, mx(rot(ell(1.18, 30.0, 1.45, .95, .58, .58), 1.2, 30, 1.5, 0, 24, 32)));
		h.cut(.06, dark, mx(ell(.13, 28.75, 2.15, .07, .12, .2)), ell(0, 27.95, 1.75, .42, .04, .3)).bump(above(31.5), 1, (x, y, z) -> .10 * Math.sin(x * 2.4 + 2 * noise(x * .6, y * .6, z * .6)) - .10 * Math.exp(-x * x * 5)).add(.15, skin, mx(ell(1.55, 29.1, -.1, .1, .3, .3)));
		return b;
	}

	// ------------------------------------------------------------ Soldat
	static Body soldat() {
		Body b = new Body();
		b.hat = .82;
		b.top = 32.7;
		F camo = (x, y, z) -> {
			double a = fbm(x * .42 + 7, y * .42, z * .42), c = fbm(x * .55, y * .55 + 9, z * .55);
			return a > .56 ? .55 : c > .55 ? 1.35 : 1;
		};
		Mat uni = m(0x5E6247, CLOTH).tone(camo), vest = m(0x3C4032, CLOTH).worn(.1, .6), strap = m(0x2A2C24, CLOTH), black = m(0x17181B, PLASTIC), tan = m(0x77694C, LEATHER), green = m(0x4BFF6A, GLOW), skin = m(0xC08A66, SKIN);
		b.torso(uni, .24, 1).bump(below(25.5), 1, folds(.16, .5));
		// Weste mit Taschen und Magazinen
		b.torso.layer(.42, .12, vest, and(between(18.4, 25.1), (x, y, z) -> Math.abs(x) - 3.3)).layer(.5, .1, vest, and(between(25, 27), (x, y, z) -> Math.abs(Math.abs(x) - 2.0) - .62)).bump(and(between(18.4, 25), (x, y, z) -> Math.abs(x) - 3.2), .1, (x, y, z) -> .05 * Math.signum(Math.sin(y * 7)));
		for (int i = -1; i <= 1; i++) b.torso.add(.06, vest, box(i * 1.45, 20.0, 2.95, .64, 1.25, .42, .18)).add(.04, black, box(i * 1.45, 21.4, 2.95, .46, .5, .27, .1)).add(.03, strap, box(i * 1.45, 20.6, 3.35, .18, .5, .08, .04));
		b.torso.add(.05, black, box(-2.2, 23.7, 2.55, .5, .8, .35, .12), cap(-2.5, 24.2, 2.5, -2.6, 26.2, 1.9, .1, .07)).add(.04, strap, box(1.7, 23.6, 2.65, .95, .42, .15, .08)).add(.1, vest, box(0, 21.6, -2.9, 2.5, 2.7, .95, .5), box(0, 20.3, -3.95, 1.7, 1.1, .4, .25));
		b.belt(strap, black, 17.2, .45);
		b.torso.add(.06, vest, mx(box(3.1, 16.6, 1.0, .5, .85, .8, .2)));
		b.arm(uni, .24, 1).bump(all(), 0, folds(.15, .55)).add(.03, strap, and(ell(5.0, 23.4, 0, 1.72, .62, 1.7), (x, y, z) -> 5.4 - x)).layer(.1, .05, strap, between(15, 15.6)).add(.1, black, ell(5.6, 19.3, -.9, .95, 1.15, .6));
		b.hand(m(0x3A372E, LEATHER), .09).paint(black, and((x, y, z) -> 6.25 - x, between(12.9, 14)));
		b.leg(uni, .30, 1).bump(all(), 0, folds(.16, .5)).add(.08, black, ell(2.15, 9.2, 1.05, 1.05, 1.35, .7)).layer(.08, .05, strap, and(any(0, between(8.4, 8.8), between(9.7, 10.1)))).add(.06, uni, box(3.75, 12.4, .2, .35, 1.3, 1.05, .2));
		b.leg.add(.05, strap, box(3.7, 14.4, .2, .22, .7, .6, .1));
		b.boot(tan, m(0x1E1B16, RUBBER), 4.1, .12).layer(.07, .03, strap, and((x, y, z) -> Math.abs(x - 2.2) - .5, above(1.4), front(.3), (x, y, z) -> Math.abs(Math.sin(y * 4.6 + z * 2)) - .55)).bump(below(.45), .1, (x, y, z) -> .03 * Math.signum(Math.sin(z * 6)));
		b.face(skin, 0x3A4A2A, m(0x2A1C12, FUR));
		Part h = b.head;
		h.lo = new double[]{-3.5, 25.4, -4};
		h.hi = new double[]{3.5, 34, 5.2};
		h.layer(.16, .05, strap, any(0, below(28.95), (x, y, z) -> z - .9));
		h.add(.12, uni, and(ell(0, 30.45, -.3, 2.55, 2.45, 2.95), (x, y, z) -> 30.3 - y + Math.max(-1.2, Math.min(0, z * .8)))).layer(.1, .05, strap, and(above(29), (x, y, z) -> Math.abs(y - 30.75 + z * .05) - .12)).add(.05, black, mx(box(2.4, 30.6, -.1, .3, .28, 1.1, .1)), box(0, 31.7, 2.05, .6, .55, .35, .12));
		// Nachtsichtgerät hochgeklappt
		h.add(.05, black, rot(any(.05, mx(cyl('z', .62, 32.0, 3.1, .48, 1.0, .1)), box(0, 32.1, 2.7, .5, .3, .5, .1)), 0, 31.9, 2.3, -16, 0, 0)).paint(green, and(front(3.4), mx(rot(cyl('z', .62, 32.0, 4.1, .34, .6, 0), 0, 31.9, 2.3, -16, 0, 0))));
		h.add(.05, black, mx(ell(1.95, 29.3, -.1, .42, .85, .72))).add(.03, black, tube(.05, p(2.0, 28.9, .4, .1), p(1.6, 28.1, 1.9, .09), p(.75, 27.95, 2.55, .15)));
		return b;
	}

	// ------------------------------------------------------------ Motorradfahrer
	static Body biker() {
		Body b = new Body();
		b.fine = .82;
		b.hat = .84;
		b.top = 32.9;
		Mat lea = m(0x1B1B20, LEATHER), red = m(0xD11F2A, LEATHER), white = m(0xEDEDF0, LEATHER), black = m(0x101014, PLASTIC), steel = m(0xB4B9C4, METAL), shell = m(0xC9141F, PLASTIC);
		b.torso(lea, .22, 1.02).bump(between(16, 21), 1, rings(.09, 4)).paint(red, and(mx((x, y, z) -> 1.9 + (25.6 - y) * .18 - x), above(19.5))).paint(white, mx(skin((x, y, z) -> 1.9 + (25.6 - y) * .18 - x + (y < 19.5 ? 9 : 0), .17)));
		b.torso.add(.8, lea, ell(0, 22.8, .35, 2.9, 3, 2.35)).paint(steel, and(front(1), (x, y, z) -> Math.abs(x) - .16, between(16.5, 25.6))).add(.15, lea, and(torus('y', 0, 26.4, -.1, 1.45, .42))).add(.3, black, and(ell(0, 23.3, -2.3, 1.6, 2.7, .95)));
		b.belt(m(0x0E0E10, LEATHER), steel, 16.3, .32);
		b.arm(lea, .20, 1).bump(all(), 0, rings(.07, 4)).paint(red, and((x, y, z) -> 5 - x + (y < 21 ? .5 : 0), above(20.8))).layer(.08, .04, white, and((x, y, z) -> 4.4 - x, between(20.6, 21))).add(.2, black, ell(5.3, 25.0, 0, 1.45, 1.1, 1.45)).add(.12, black, ell(5.65, 19.2, -.95, .85, 1.2, .55)).paint(red, and(between(15.8, 18), (x, y, z) -> 5.9 - x));
		b.hand(m(0x17171B, LEATHER), .13).add(.08, black, box(6.5, 13.7, .75, .2, .8, .85, .15)).paint(red, and((x, y, z) -> 6.58 - x, between(13.3, 14)));
		b.leg(lea, .18, 1).bump(between(7.5, 11.5), .8, rings(.09, 5)).paint(red, and((x, y, z) -> 3.0 - x, above(10.5))).paint(white, and(skin((x, y, z) -> 3.0 - x, .14), above(10.5))).add(.12, black, ell(2.15, 9.3, 1.0, 1.0, 1.5, .7));
		b.boot(black, m(0x060607, RUBBER), 6.6, .40).add(.05, steel, box(3.35, 5.3, -.2, .15, .25, .5, .06), box(3.35, 3.8, -.3, .15, .25, .5, .06)).layer(.08, .04, red, and((x, y, z) -> 2.9 - x, between(2, 6))).layer(.1, .05, white, and(between(6.2, 6.6)));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .13, -3.3, 25.2, -4.2, 3.3, 33.6, 4.4);
		h.add(.3, m(0x141418, CLOTH), cap(0, 25.5, -.3, 0, 28, 0, 1.45, 1.5)).add(.7, shell, ell(0, 30, -.35, 2.5, 2.7, 3.0), ell(0, 28.3, 1.1, 2.0, 1.55, 2.0), cap(0, 27.6, 1.6, 0, 27.7, 2.4, 1.0, .9)).cut(.2, black, below(26.5));
		F vis = and(ell(0, 30.05, 1.2, 2.5, 1.12, 2.4), front(.2));
		h.cut(.08, black, grow(vis, .12)).add(.03, m(0x1A2E52, CHROME), and(vis, ell(0, 30, .1, 2.42, 2.6, 2.85))).paint(white, and(mx((x, y, z) -> Math.abs(x - .95 - (z + 3) * .06) - .24), above(30.9))).paint(black, and(mx((x, y, z) -> Math.abs((y - 28.5) - (z - .5) * .22) - .16), (x, y, z) -> .9 - Math.abs(x), (x, y, z) -> z - 2.6)).paint(white, and(mx((x, y, z) -> Math.abs((y - 28.05) - (z - .5) * .22) - .12), (x, y, z) -> .9 - Math.abs(x), (x, y, z) -> z - 2.4));
		h.paint(black, and(front(2), (x, y, z) -> Math.abs(x) - .8, (x, y, z) -> Math.abs(y - 27.75) - .3)).add(.05, steel, mx(cyl('x', 2.42, 29.9, .25, .42, .2, .08))).add(.3, shell, and(ell(0, 31.5, -2.7, 1.5, .55, 1.1)));
		return b;
	}

	// ------------------------------------------------------------ Tiefseetaucher
	static Body taucher() {
		Body b = new Body();
		b.hat = .95;
		b.top = 33.8;
		Mat canvas = m(0x8A7A55, CLOTH).tone((x, y, z) -> .72 + .5 * fbm(x * .6, y * .6, z * .6)), brass = m(0xC08A3A, METAL).worn(.18, .8), copper = m(0xA8603A, METAL).worn(.2, .7), lead = m(0x6A6E74, METAL).worn(.2, .9), rubber = m(0x2A2320, LEATHER), glass = m(0x1E4A4E, CHROME);
		b.torso(canvas, .60, 1.02).bump(below(24), 1, folds(.26, .45));
		b.torso.add(.2, copper, and(ell(0, 24.9, 0, 4.7, 2.2, 3.35), above(23.7))).add(.05, brass, and(skin(ell(0, 24.9, 0, 4.75, 2.25, 3.4), .15), between(23.6, 24.0)));
		for (int i = 0; i < 10; i++) {
			double a = i * Math.PI / 5 + .3;
			b.torso.add(.04, brass, sph(Math.sin(a) * 4.3, 24.45, Math.cos(a) * 3.05, .3));
		}
		b.torso.add(.05, lead, mx(box(1.45, 21.3, 2.95, 1.05, 1.35, .5, .2))).add(.05, rubber, mx(tube(.1, p(1.45, 24.1, 2.9, .22), p(1.45, 22.6, 3.1, .22)))).layer(.25, .1, rubber, between(16.4, 17.5)).add(.05, brass, box(0, 17, 3.0, .7, .6, .25, .12)).add(.05, lead, mx(box(2.45, 16.9, 2.35, .6, .7, .45, .15)), mx(box(3.5, 16.9, .2, .4, .7, .8, .15)));
		b.torso.add(.1, brass, mx(cyl('y', 1.35, 21.3, -3.7, 1.15, 3.0, .6))).add(.05, copper, mx(cyl('y', 1.35, 24.6, -3.7, .4, .5, .1)), cap(-1.3, 25, -3.7, 1.3, 25, -3.7, .2, .2)).layer(.06, .03, rubber, and((x, y, z) -> z + 2.6, any(0, between(19.5, 20), between(22.6, 23.1))));
		b.arm(canvas, .55, 1).bump(all(), 0, folds(.25, .5)).layer(.18, .1, rubber, between(14.5, 15.6)).add(.04, brass, torus('y', 5.95, 15.05, .5, 1.42, .13));
		b.hand(rubber, .24);
		b.leg(canvas, .58, 1).bump(all(), 0, folds(.26, .45)).layer(.16, .1, rubber, and(between(8, 10.5), front(.3)));
		b.boot(rubber, lead, 3.6, .42).add(.05, brass, and(ell(2.25, .95, 2.4, 1.55, 1.3, 1.35), front(2.2), above(.1))).layer(.12, .05, m(0x5A4630, LEATHER), and(any(0, between(2.9, 3.3), (x, y, z) -> Math.abs(z - .6 - (y - 1.5) * .3) - .3), above(.5)));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .14, -4.6, 25, -4.4, 4.6, 35, 4.8);
		h.add(.15, copper, ell(0, 29.7, 0, 3.15, 3.35, 3.15)).add(.1, brass, cyl('y', 0, 26.5, 0, 2.75, .55, .15)).bump(all(), 0, (x, y, z) -> .05 * (noise(x * 1.6, y * 1.6, z * 1.6) - .5));
		for (int i = 0; i < 8; i++) h.add(.03, brass, sph(Math.sin(i * Math.PI / 4 + .4) * 2.8, 26.65, Math.cos(i * Math.PI / 4 + .4) * 2.8, .25));
		porthole(h, brass, glass, 0, 29.6, 0, 0, 1.45);
		porthole(h, brass, glass, 0, 29.6, 62, 0, 1.0);
		porthole(h, brass, glass, 0, 29.6, -62, 0, 1.0);
		porthole(h, brass, glass, 0, 29.9, 0, -62, .85);
		h.add(.05, brass, cyl('y', 0, 33.2, -.3, .5, .5, .12), and(torus('z', 0, 34, -.3, .6, .17))).add(.1, brass, tube(.2, p(-1.4, 28.2, -2.5, .5), p(-2.4, 27.6, -3.3, .42), p(-2.6, 26, -3.6, .42))).add(.05, brass, mx(cyl('x', 3.2, 28, -.9, .42, .4, .1)));
		return b;
	}

	private static void porthole(Part h, Mat ring, Mat glass, double x, double y, double yaw, double pitch, double r) {
		F f = cyl('z', 0, 29.65, 3.0, r + .32, .42, .15), c = cyl('z', 0, 29.65, 3.5, r, .55, .05), g = and(ell(0, 29.65, 2.75, r, r, .45)), bars = any(0, and((a, b, d) -> Math.abs(Math.abs(a) - r * .38) - .07, cyl('z', 0, 29.65, 3.4, r + .1, .09, 0)), and((a, b, d) -> Math.abs(Math.abs(b - 29.65) - r * .38) - .07, cyl('z', 0, 29.65, 3.4, r + .1, .09, 0)));
		h.add(.05, ring, rot(f, 0, 29.65, 0, pitch, yaw, 0)).cut(.05, ring, rot(c, 0, 29.65, 0, pitch, yaw, 0)).add(.02, glass, rot(g, 0, 29.65, 0, pitch, yaw, 0)).add(.03, ring, rot(bars, 0, 29.65, 0, pitch, yaw, 0));
	}

	// ------------------------------------------------------------ Gorilla
	static Body gorilla() {
		Body b = new Body();
		b.hat = .84;
		b.top = 32.4;
		Mat fur = m(0x232328, FUR).tone((x, y, z) -> .65 + .8 * fbm(x * .8, y * .45, z * .8)), silver = m(0x7C7F86, FUR).tone((x, y, z) -> .7 + .6 * fbm(x * .9, y * .5, z * .9)), skin = m(0x34302F, LEATHER).worn(.15, 1.2), face = m(0x2C2827, SKIN).worn(.12, 1.6);
		F hair = hair(1);
		b.torso(fur, .55, 1.18).add(1.2, fur, ell(0, 19, .6, 3.7, 3.6, 2.7), ell(0, 24.7, -1.3, 4.1, 2.3, 2.3)).paint(silver, (x, y, z) -> Math.max(z + .3, Math.hypot(x / 3.1, (y - 19.6) / 4.2) - 1 + .25 * (noise(x, y, z) - .5))).add(.6, fur, mx(ell(1.75, 23.2, 1.7, 1.95, 1.5, 1.0))).bump((x, y, z) -> z - 1.6 + (y < 21.3 ? -9 : 0), .7, hair).bump(and(front(1), between(21.5, 25)), .5, (x, y, z) -> -.14 * Math.exp(-x * x * 7));
		b.arm(fur, .55, 1.10);
		b.biceps(fur, 1);
		b.arm.add(.7, fur, cap(5.5, 20, -.1, 6, 15.4, .4, 1.65, 1.45)).bump(all(), 0, hair);
		b.hand(skin, .30).layer(.12, .2, fur, above(14.8));
		b.leg(fur, .42, 1.08).bump(all(), 0, hair);
		Part f = b.foot = b.part(FigMesh.LEG, FigMesh.BEND, .2, -.2, -1, -2.7, 4.6, 4, 4.4).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> 1);
		f.add(.6, skin, cap(2.2, 3.8, -.3, 2.2, 1.2, -.5, 1.0, 1.0), ell(2.25, .8, .8, 1.2, .8, 1.8)).add(.2, skin, tube(.1, p(1.3, .6, .9, .5), p(.7, .5, 1.9, .42))).layer(.14, .3, fur, above(2.4));
		for (int i = 0; i < 4; i++) f.add(.15, skin, cap(1.6 + i * .5, .6, 2.1, 1.55 + i * .55, .42, 3.5 - i * .22, .38, .33));
		f.cut(0, null, below(0));
		Part h = b.head = b.part(FigMesh.HEAD, FigMesh.RIGID, .125, -3.6, 24.4, -4.4, 3.6, 33.9, 4.2);
		h.add(1, fur, ell(0, 29.9, -.45, 2.2, 2.25, 2.4), ell(0, 31.7, -1.1, 1.0, 1.5, 1.7), ell(0, 26.9, -.7, 2.6, 2.3, 2.2)).bump(all(), 0, hair);
		h.add(.5, face, ell(0, 29.7, 1.0, 1.55, 1.45, 1.15), ell(0, 28.15, 1.45, 1.4, 1.1, 1.25)).add(.45, face, mx(cap(.15, 30.5, 1.95, 1.35, 30.35, 1.45, .42, .36)), ell(0, 27.3, 1.5, 1.0, .6, .8));
		h.cut(.3, null, mx(ell(.72, 29.75, 2.2, .46, .27, .45))).add(.03, m(0x5A2E14, EYE), mx(sph(.70, 29.72, 1.78, .32))).paint(m(0x060404, EYE), mx(sph(.70, 29.72, 2.08, .12)));
		h.add(.3, face, mx(ell(.42, 28.85, 2.35, .42, .30, .35)), sph(0, 28.95, 2.45, .3)).cut(.1, BLACK, mx(ell(.40, 28.75, 2.65, .2, .14, .2))).cut(.08, m(0x140C0C, SKIN), (x, y, z) -> Math.max(Math.abs(y - 27.95 + .06 * x * x) - .05, Math.max(1.6 - z, Math.abs(x) - 1.15))).bump(and(front(1.6), between(26.8, 30.9)), .5, (x, y, z) -> .05 * Math.sin(y * 8 + 3 * noise(x * 2, y, z))).add(.2, face, mx(rot(ell(2.25, 29.6, -.1, .2, .6, .5), 2.2, 29.6, 0, 0, 24, 0)));
		return b;
	}

	// ------------------------------------------------------------ Eiskönig
	static Body eis() {
		Body b = new Body();
		b.hat = .8;
		b.top = 32.3;
		Mat ice = m(0x6FB4DC, PLASTIC).tone((x, y, z) -> .75 + .5 * fbm(x * .5, y * .5, z * .5)), deep = m(0x2A5C9A, PLASTIC).worn(.25, .6), core = m(0x9CF4FF, GLOW), fur = m(0xE8EEF4, FUR).worn(.14, 1), cloak = m(0x17325E, CLOTH), silver = m(0xC9D6E6, METAL);
		F facet = (x, y, z) -> .30 * (step(0, .5, cells(x * .45, y * .38, z * .45)) - .5);
		b.torso(deep, .18, 1.12).bump(below(25.8), .5, facet).layer(.05, .02, ice, (x, y, z) -> .60 - fbm(x * .5 + 9, y * .5, z * .5));
		b.torso.add(.1, silver, and(ell(0, 23.0, 2.1, 1.15, 1.3, .75))).add(.03, core, ell(0, 23.0, 2.65, .62, .8, .45)).layer(.3, .1, silver, between(16.8, 17.9)).add(.05, core, ell(0, 17.35, 2.7, .45, .4, .3));
		b.torso.add(.5, fur, mx(cap(1.2, 26.4, -.3, 4.9, 25.4, -.4, 1.05, 1.2)), mx(cap(1.2, 26.3, .6, 1.6, 24.8, 2.1, .8, .55))).bump(above(24.6), .2, (x, y, z) -> .20 * (fbm(x * 2, y * 2, z * 2) - .4));
		for (int i = 0; i < 3; i++) b.torso.add(.05, ice, mx(cap(3.0 + i * 1.05, 25.7 - i * .25, -.9, 3.6 + i * 1.5, 29.4 - i * .8, -1.6 - i * .2, .55, .05)));
		b.skirt(deep, 16.9, 8.5, 3.3, .11, 1.1, .2, 7);
		b.arm(deep, .14, 1.08);
		b.biceps(deep, .8);
		b.arm.bump(all(), 0, facet).layer(.05, .02, ice, (x, y, z) -> .60 - fbm(x * .5 + 9, y * .5, z * .5)).layer(.2, .05, silver, between(14.8, 16)).add(.05, ice, cap(6.2, 18.2, -.2, 7.9, 20.2, -.8, .5, .04), cap(6.3, 17, 0, 7.8, 18.1, -.4, .42, .04));
		b.hand(ice, .1);
		for (int i = 0; i < 4; i++) b.hand.add(.05, ice, cap(5.95, 11.4, .08 + i * .49, 5.8, 10.4, .12 + i * .49, .17, .02));
		b.leg(deep, .14, 1.05).bump(all(), 0, facet).layer(.05, .02, ice, (x, y, z) -> .60 - fbm(x * .5 + 9, y * .5, z * .5)).add(.05, ice, cap(2.15, 9.3, .9, 2.2, 11.2, 1.9, .7, .05));
		b.boot(silver, deep, 4.4, .1).add(.3, fur, torus('y', 2.2, 4.5, -.25, 1.0, .42)).bump(above(3.9), .2, (x, y, z) -> .16 * (fbm(x * 2, y * 2, z * 2) - .4)).add(.05, ice, cap(2.25, .9, 2.6, 2.3, .7, 4.0, .5, .04));
		b.face(m(0x8CC4E8, SKIN).worn(.08, .9), 0xE8FFFF, m(0xF2F8FF, FUR));
		Part h = b.head;
		h.lo = new double[]{-3.5, 23.4, -3.9};
		h.hi = new double[]{3.5, 37, 4};
		h.paint(core, mx(sph(.76, 29.68, 1.52, .53))).add(.35, fur, ell(0, 27.3, 1.35, 1.25, .85, .85), tube(.3, p(0, 27, 1.8, .85), p(0, 25.3, 2.1, .6), p(0, 23.8, 2.0, .1)), mx(tube(.2, p(.1, 28.45, 2.25, .22), p(.8, 28.3, 2.15, .26), p(1.3, 27.3, 1.8, .15))), mx(cap(1.55, 29.6, .3, 1.3, 27.6, .9, .35, .5)), and(ell(0, 29.6, -.8, 2.25, 2.8, 2.35), (x, y, z) -> z - .2)).bump(any(0, and(below(28.3), front(.8)), (x, y, z) -> z + .1), .3, (x, y, z) -> .11 * Math.sin(x * 7 + 4 * noise(x, y * .6, z)));
		h.add(.05, silver, and(skin(ell(0, 31.1, -.25, 2.1, 1.9, 2.45), .17), between(30.9, 31.6)));
		for (int i = 0; i < 9; i++) {
			double a = i * Math.PI * 2 / 9, l = i % 2 == 0 ? 3.9 : 2.5;
			if (i == 0) l = 4.8;
			h.add(.04, ice, cap(Math.sin(a) * 2.0, 31.4, Math.cos(a) * 2.35 - .25, Math.sin(a) * 2.5, 31.4 + l, Math.cos(a) * 2.8 - .3, .42, .03));
		}
		h.add(.03, core, ell(0, 31.3, 2.25, .32, .36, .22));
		b.cape(cloak, m(0xB8D4EE, FUR), 25.4, 22, 4.1, -2.9);
		return b;
	}
}
