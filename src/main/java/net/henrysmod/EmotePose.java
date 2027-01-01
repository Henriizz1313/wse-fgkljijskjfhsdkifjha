package net.henrysmod;

import java.util.ArrayList;
import java.util.List;

/**
 * Haltung eines Emotes. Winkel im Bogenmaß, Abstände in Pixeln (16 = 1 Block).
 * Arme und Beine: {Neigung (negativ = nach vorne/oben), nach innen, nach außen}, für beide Seiten gleich herum gedacht.
 */
public final class EmotePose {
	/** Ganze Figur: Verschiebung rechts/hoch/vorne, Neigung vor, Drehung rechts, Kippen rechts; gedreht wird um die Hüfte. */
	float x, y, z, rp, ry, rr;
	/** Oberkörper um die Hüfte: vor, rechts drehen, rechts kippen. */
	float tp, ty, tr;
	/** Kopf gegenüber dem Oberkörper. */
	float hp, hy, hr;
	final float[] ra = new float[3], la = new float[3], rl = new float[3], ll = new float[3];
	/** Arme und Beine anheben (hoch, vorne). */
	float rau, lau, raf, laf, rlu, llu, rlf, llf;
	/** Kopf folgt dem eigenen Blick. */
	boolean look;
	final List<Prop> props = new ArrayList<>();

	enum At {RIGHT, LEFT, BODY, HEAD, FIGURE, GROUND}

	/** Gegenstand: Lage in Pixeln (y negativ = oben, z negativ = vorne), Drehung im Bogenmaß, Größe. */
	record Prop(Models.Model model, At at, float x, float y, float z, float rx, float ry, float rz, float s) {}

	EmotePose r(double p, double in, double out) {
		return set(ra, p, in, out);
	}

	EmotePose l(double p, double in, double out) {
		return set(la, p, in, out);
	}

	EmotePose arms(double p, double in, double out) {
		return r(p, in, out).l(p, in, out);
	}

	EmotePose rleg(double p, double in, double out) {
		return set(rl, p, in, out);
	}

	EmotePose lleg(double p, double in, double out) {
		return set(ll, p, in, out);
	}

	EmotePose legs(double p, double in, double out) {
		return rleg(p, in, out).lleg(p, in, out);
	}

	EmotePose root(double x, double y, double z) {
		this.x = (float) x;
		this.y = (float) y;
		this.z = (float) z;
		return this;
	}

	EmotePose turn(double vor, double rechts, double kippen) {
		rp = (float) vor;
		ry = (float) rechts;
		rr = (float) kippen;
		return this;
	}

	EmotePose torso(double vor, double rechts, double kippen) {
		tp = (float) vor;
		ty = (float) rechts;
		tr = (float) kippen;
		return this;
	}

	EmotePose head(double vor, double rechts, double kippen) {
		hp = (float) vor;
		hy = (float) rechts;
		hr = (float) kippen;
		return this;
	}

	EmotePose prop(Models.Model m, At at, double x, double y, double z, double rx, double ry, double rz, double s) {
		if (s > 0.01) props.add(new Prop(m, at, (float) x, (float) y, (float) z, (float) rx, (float) ry, (float) rz, (float) s));
		return this;
	}

	private EmotePose set(float[] a, double p, double in, double out) {
		a[0] = (float) p;
		a[1] = (float) in;
		a[2] = (float) out;
		return this;
	}

	private static float m(float a, float b, float k) {
		return a + (b - a) * k;
	}

	private static float wrap(float a) {
		return (float) Math.IEEEremainder(a, Math.PI * 2);
	}

	/** Ganze Umdrehungen weglassen, damit beim Ausblenden nichts zurückwirbelt. */
	EmotePose calm() {
		rp = wrap(rp);
		ry = wrap(ry);
		rr = wrap(rr);
		return this;
	}

	/** Weicher Übergang; die Gegenstände kommen von der neuen Haltung. */
	static EmotePose mix(EmotePose a, EmotePose b, float k) {
		if (k >= 1) return b;
		EmotePose o = new EmotePose();
		o.x = m(a.x, b.x, k);
		o.y = m(a.y, b.y, k);
		o.z = m(a.z, b.z, k);
		o.rp = m(a.rp, b.rp, k);
		o.ry = m(a.ry, b.ry, k);
		o.rr = m(a.rr, b.rr, k);
		o.tp = m(a.tp, b.tp, k);
		o.ty = m(a.ty, b.ty, k);
		o.tr = m(a.tr, b.tr, k);
		o.hp = m(a.hp, b.hp, k);
		o.hy = m(a.hy, b.hy, k);
		o.hr = m(a.hr, b.hr, k);
		for (int i = 0; i < 3; i++) {
			o.ra[i] = m(a.ra[i], b.ra[i], k);
			o.la[i] = m(a.la[i], b.la[i], k);
			o.rl[i] = m(a.rl[i], b.rl[i], k);
			o.ll[i] = m(a.ll[i], b.ll[i], k);
		}
		o.rau = m(a.rau, b.rau, k);
		o.lau = m(a.lau, b.lau, k);
		o.raf = m(a.raf, b.raf, k);
		o.laf = m(a.laf, b.laf, k);
		o.rlu = m(a.rlu, b.rlu, k);
		o.llu = m(a.llu, b.llu, k);
		o.rlf = m(a.rlf, b.rlf, k);
		o.llf = m(a.llf, b.llf, k);
		o.look = b.look;
		for (Prop p : b.props) o.props.add(new Prop(p.model, p.at, p.x, p.y, p.z, p.rx, p.ry, p.rz, p.s * k));
		return o;
	}
}
