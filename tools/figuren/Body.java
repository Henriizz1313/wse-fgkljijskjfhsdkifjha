import net.henrysmod.FigMesh;
import net.henrysmod.FigShade;

import java.util.ArrayList;
import java.util.List;

/** Grundkörper mit echten Muskeln und Gelenken; die Figuren ziehen ihm Kleidung und Rüstung an. */
class Body extends Sculpt {
	final List<Part> parts = new ArrayList<>();
	double hat = .66, top = 32;
	/** Schultern und Hüften nahtlos verschmelzen (aus bei Rüstungen und Robotern). */
	boolean soft = true;
	/** Kleiner = feineres Netz. */
	double fine = 1;
	Part torso, arm, hand, leg, foot, head;

	static final int CLOTH = FigShade.CLOTH, LEATHER = FigShade.LEATHER, SKIN = FigShade.SKIN, METAL = FigShade.METAL, CHROME = FigShade.CHROME, PLASTIC = FigShade.PLASTIC, GLOW = FigShade.GLOW, FUR = FigShade.FUR, BONE = FigShade.BONE, RUBBER = FigShade.RUBBER, SCALE = FigShade.SCALE, CARBON = FigShade.CARBON, EYE = FigShade.EYE;

	static Mat m(int rgb, int type) {
		return new Mat(rgb, type);
	}

	Part part(int bone, int mode, double cell, double x0, double y0, double z0, double x1, double y1, double z1) {
		Part p = new Part(bone, mode, cell, x0, y0, z0, x1, y1, z1);
		parts.add(p);
		return p;
	}

	/** Falten im Stoff. */
	static F folds(double amount, double freq) {
		return (x, y, z) -> amount * (1 - 2.2 * Math.abs(fbm(x * freq * .7 + 5, y * freq * 1.5, z * freq * .7) - .5) * 2);
	}

	/** Lange Falten, die nach unten fallen. */
	static F drape(double amount, double freq) {
		return (x, y, z) -> amount * (fbm(x * freq + 3, y * freq * .16, z * freq) * 2 - 1);
	}

	/** Fell in Büscheln. */
	static F hair(double k) {
		return (x, y, z) -> k * (.30 * (fbm(x * 1.7, y * .85, z * 1.7) - .45) + .07 * Math.sin(x * 4.2 + z * 3.4 + y * 1.3 + 8 * noise(x * .8, y * .55, z * .8)));
	}

	/** Querfalten, wie sie an Ellbogen und Knien entstehen. */
	static F rings(double amount, double freq) {
		return (x, y, z) -> amount * Math.sin(y * freq + 1.3 * noise(x * .6, y * .3, z * .6) * 3);
	}

	/** t = Dicke der Kleidung, w = Schulterbreite (1 = normal). */
	Part torso(Mat m, double t, double w) {
		Part p = torso = part(FigMesh.BODY, FigMesh.RIGID, .30, -8.6, 12.6, -5.6, 8.6, 28, 5.6);
		p.add(1.3, m, grow(ell(0, 16.5, -.1, 3.3, 2.3, 2.1), t), grow(ell(0, 19.3, .05, 2.9 * w, 2.9, 1.8), t), grow(ell(0, 22.5, -.1, 3.75 * w, 3.5, 2.25), t));
		p.add(1.1, m, grow(mx(cap(2.6, 24.9, -.2, 4.3 * w, 24.6, -.1, 1.35, 1.25)), t), grow(mx(cap(.7, 26.3, -.5, 3.3 * w, 25.2, -.5, .75, .7)), t));
		p.add(.7, m, grow(mx(ell(1.65 * w, 23.5, 1.5, 1.75 * w, 1.25, .85)), t * .8), grow(mx(ell(1.5, 15.7, -1.2, 1.55, 1.6, 1.3)), t));
		p.add(.8, m, grow(mx(ell(2.4 * w, 22, -1.35, 1.6, 2.5, .9)), t * .7));
		p.add(.9, m, cap(0, 25, -.3, 0, 27.6, .1, 1.25, 1.1));
		return p;
	}

	/** Bauchmuskeln und Brustlinie für nackte Haut. */
	void abs(double k) {
		torso.bump(and(front(.2), between(16, 25)), .8, (x, y, z) -> {
			double ax = Math.abs(x), mid = -.16 * Math.exp(-ax * ax * 9) * step(16.5, 18, y), rows = y < 21.3 ? -.13 * Math.pow(Math.abs(Math.cos((y - 16.2) * Math.PI / 1.55)), 14) * step(2, 1.2, ax) : 0, side = y < 21.5 ? -.12 * Math.exp(-Math.pow((ax - 1.55) * 3, 2)) : 0;
			return k * (mid + rows + side);
		});
	}

	Part arm(Mat m, double t, double w) {
		Part p = arm = part(FigMesh.ARM, FigMesh.BEND, .27, 1.9, 13.6, -3.6, 9.2, 28, 3.6).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> step(20.4, 18.4, y));
		p.add(.9, m, grow(ell(4.75 * w, 24.3, 0, 1.28, 1.8, 1.38), t), grow(cap(4.75 * w, 24.2, 0, 5.5, 19.6, -.2, 1.15, .95), t), grow(ell(5.1, 21.9, .3, 1.0, 1.7, 1.0), t));
		p.add(.8, m, grow(cap(5.5, 19.4, -.2, 5.95, 15, .5, 1.0, .68), t), grow(ell(5.75, 18, 0, 1.05, 1.7, 1.0), t));
		return p;
	}

	/** Oberarm gebeugt dicker. */
	void biceps(Mat m, double k) {
		arm.add(.5, m, ell(5.05, 22, .55, .75 + .25 * k, 1.5, .8 + .2 * k), ell(5.3, 21.9, -.75, .7 + .2 * k, 1.7, .6 + .2 * k), ell(6, 18.1, .2, .7 + .1 * k, 1.6, .8 + .1 * k));
	}

	Part hand(Mat m, double t) {
		Part p = hand = part(FigMesh.ARM, FigMesh.BEND, .17, 4.2, 10, -1.6, 7.9, 16.6, 3.2).mirror().pivot(4.6, 24.6, 0).weight((x, y, z) -> 1);
		p.add(.35, m, grow(box(6.02, 13.75, .75, .40, .95, .88, .36), t), grow(cap(5.95, 15.6, .45, 6, 14.4, .65, .66, .55), t));
		for (int i = 0; i < 4; i++) {
			double z = .02 + i * .49, l = i == 0 || i == 3 ? .85 : 1;
			p.add(.16, m, grow(tube(.1, p(6.05, 13.1, z, .27), p(6.14, 12.95 - .95 * l, z + .05, .26), p(5.92, 12.9 - 1.75 * l, z + .08, .22)), t * .7));
		}
		p.add(.22, m, grow(tube(.1, p(5.9, 14.2, 1.45, .33), p(5.7, 13.3, 1.95, .30), p(5.65, 12.55, 2.0, .24)), t * .7));
		return p;
	}

	Part leg(Mat m, double t, double w) {
		Part p = leg = part(FigMesh.LEG, FigMesh.BEND, .29, -.9, 1, -4, 5.6, 19, 4).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> step(10.3, 7.7, y));
		p.add(.9, m, grow(cap(2, 16.2, 0, 2.1, 9.6, .2, 1.62 * w, 1.15), t), grow(ell(2.15, 13.6, .45, 1.45 * w, 2.9, 1.35), t));
		p.add(.8, m, grow(cap(2.15, 9, .2, 2.2, 2, -.35, 1.08, .70), t), grow(ell(2.15, 6.7, -.55, .98, 2.0, 1.0), t), grow(ell(2.15, 9.2, .65, .75, .95, .65), t * .9));
		return p;
	}

	/** Stiefel: h = Höhe vom Schaft. */
	Part boot(Mat m, Mat sole, double h, double t) {
		Part p = foot = part(FigMesh.LEG, FigMesh.BEND, .22, .2, -1, -2.6, 4.4, h + 1.2, 4.2).mirror().pivot(2, 16.4, 0).weight((x, y, z) -> step(10.3, 7.7, y));
		p.add(.8, m, grow(cap(2.18, h, -.2, 2.2, 1.7, -.5, 1.02, .88), t), grow(ell(2.25, 1.05, 1.0, 1.02, .95, 2.05), t), grow(ell(2.2, .95, -.55, .9, .95, .95), t));
		p.cut(.15, null, below(.05)).cut(.2, null, above(h));
		p.add(.05, sole, and(grow(any(.6, ell(2.25, .5, 1.0, 1.05, 1.0, 2.1), ell(2.2, .5, -.6, .95, 1.0, 1.05)), t + .06), below(.42), above(.02)));
		return p;
	}

	static F below2(double y) {
		return below(y);
	}

	/** Echter Kopf mit Augenhöhlen, Nase, Mund, Ohren. */
	Part face(Mat skin, int iris, Mat brow) {
		Part p = head = part(FigMesh.HEAD, FigMesh.RIGID, .11, -3.3, 25.6, -3.6, 3.3, 33.6, 3.8);
		p.add(.9, skin, ell(0, 29.95, -.25, 1.83, 2.05, 2.25), ell(0, 28.5, .55, 1.48, 1.55, 1.55));
		p.add(.6, skin, mx(ell(.85, 28.75, 1.2, .72, .6, .7)), ell(0, 27.35, 1.35, .72, .5, .6), cap(0, 25.6, -.35, 0, 27.6, -.2, 1.12, 1.05));
		p.add(.45, skin, mx(ell(.72, 30.25, 1.72, .78, .26, .42)), cap(0, 30.1, 2.0, 0, 29.05, 2.52, .24, .30));
		p.add(.3, skin, mx(ell(.33, 28.92, 2.18, .27, .22, .30)), sph(0, 28.98, 2.5, .32));
		p.cut(.35, null, mx(ell(.78, 29.72, 2.28, .52, .34, .42)));
		p.add(.02, m(0xF4F1EA, EYE), mx(sph(.76, 29.68, 1.52, .52)));
		p.paint(m(iris, EYE), mx(sph(.74, 29.68, 2.02, .25))).paint(m(0x08080A, EYE), mx(sph(.74, 29.68, 2.06, .135)));
		p.add(.10, skin, mx(and(skin(sph(.76, 29.68, 1.5, .60), .07), any(0, above(29.90), below(29.42)))));
		// Lippen
		Mat lip = m(mixRgb(skin.rgb(), 0x9A3A3A, .42), SKIN);
		p.add(.18, lip, ell(0, 28.22, 2.03, .62, .13, .25), ell(0, 27.98, 2.0, .52, .15, .25));
		p.cut(.06, m(0x3A1614, SKIN), ell(0, 28.10, 2.24, .60, .055, .22));
		p.add(.2, skin, mx(rot(ell(1.88, 29.55, -.05, .17, .62, .42), 1.88, 29.55, 0, 12, 18, 0)));
		p.cut(.1, null, mx(ell(2.03, 29.6, .05, .10, .36, .22)));
		if (brow != null) p.add(.05, brow, mx(rot(ell(.76, 30.30, 2.02, .50, .10, .14), .76, 30.3, 2, 0, 14, -6)));
		p.bump(all(), 0, (x, y, z) -> .012 * (noise(x * 7, y * 7, z * 7) - .5));
		return p;
	}

	static int mixRgb(int a, int b, double k) {
		int o = 0;
		for (int s = 16; s >= 0; s -= 8) o |= (int) Math.round((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s;
		return o;
	}

	/** Umhang am Rücken; len = Länge nach unten. */
	Part cape(Mat m, Mat inside, double from, double len, double wide, double z0) {
		Part p = part(FigMesh.BODY, FigMesh.CAPE, .38, -wide - 3.4, from - len - 1, z0 - 4.6, wide + 3.4, from + 1, z0 + 2.6).pivot(0, from, z0).weight((x, y, z) -> Math.pow(Math.max(0, Math.min(1, (from - y) / len)), 1.25));
		F sheet = (x, y, z) -> {
			double t = Math.max(0, (from - y) / len), hw = wide + 2.3 * t, c = z0 - .9 * Math.sqrt(t) - .5 * t + .09 * x * x * (1 - t) * .55 + (.12 + .5 * t) * Math.sin(x * (1.75 - .35 * t) + 1.2 * Math.sin(y * .25)) * .8;
			double hem = from - len + .5 * Math.sin(x * 1.1) * .6;
			return Math.max(Math.abs(z - c) - .56, Math.max(Math.abs(x) - hw, Math.max(hem - y, y - from))) * .72;
		};
		p.add(0, m, sheet).paint(inside, (x, y, z) -> {
			double t = Math.max(0, (from - y) / len), c = z0 - .9 * Math.sqrt(t) - .5 * t + .09 * x * x * (1 - t) * .55 + (.12 + .5 * t) * Math.sin(x * (1.75 - .35 * t) + 1.2 * Math.sin(y * .25)) * .8;
			return c - z;
		});
		return p;
	}

	/** Rock oder Mantel über den Beinen, unten offen; open = Spalt vorne (0 = zu). */
	Part skirt(Mat m, double from, double to, double r, double flare, double open, double fold, int waves) {
		double R = r + flare * (from - to) + 2.1;
		Part p = part(FigMesh.BODY, FigMesh.SKIRT, .36, -R, to - .6, -R, R, from + 1, R).pivot(0, from, 0).weight((x, y, z) -> step(from, from - 3.2, y));
		F f = (x, y, z) -> {
			double t = Math.max(0, from - y), a = Math.atan2(z, x), q = Math.hypot(x, z * 1.20), w = r + .3 + .38 * step(0, 1.6, t) + flare * t + fold * Math.min(1, t / 7) * Math.sin(a * waves + 1.5 * Math.sin(y * .22)) + fold * .5 * Math.min(1, t / 5) * Math.sin(a * (waves * 2 + 1) + 2);
			double d = Math.max(Math.abs(q - w + .22) * .80 - .50, Math.max(to - y, y - from));
			return open > 0 && z > 0 ? Math.max(d, open * (.4 + t * .18) - Math.abs(x)) : d;
		};
		p.add(0, m, f);
		return p;
	}

	/** Gürtel um die Hüfte mit Schnalle. */
	void belt(Mat m, Mat buckle, double y, double h) {
		torso.layer(.28, .12, m, between(y - h, y + h));
		if (buckle != null) torso.add(.05, buckle, box(0, y, 2.55, .75, h + .15, .35, .15));
	}

	FigMesh build() {
		if (soft && torso != null) for (Part p : new Part[]{arm, leg}) if (p != null) {
			p.join.add(torso);
			torso.join.add(p);
		}
		for (Part p : parts) {
			for (Part q : parts) if (q != p && p.mode == FigMesh.RIGID | p.bone == q.bone && (q.bone == p.bone || p.bone == FigMesh.BODY && q.bone != FigMesh.ARM || p.bone == FigMesh.HEAD && q == torso)) p.near.add(q);
			if (p.bone == FigMesh.LEG || p.bone == FigMesh.ARM) p.near.add(torso);
		}
		FigMesh m = new FigMesh();
		m.hat = (float) hat;
		m.top = (float) top;
		for (int l = 0; l < 3; l++) for (Part p : parts) m.lod[l].add(p.mesh(l == 2 ? p.mode == FigMesh.CAPE || p.mode == FigMesh.SKIRT || p.thin ? 2 : p.cell < .2 ? 4 : 3.2 : l == 0 ? p.cell > .34 ? 1.1 : p.cell > .25 ? 1.22 * fine : p.bone == FigMesh.HEAD && p.cell < .2 ? 1 : 1.22 : p.mode == FigMesh.CAPE || p.mode == FigMesh.SKIRT || p.thin ? 1.35 : p.cell < .2 ? 2.2 : 1.9));
		return m;
	}
}
