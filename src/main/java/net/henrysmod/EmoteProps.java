package net.henrysmod;

import net.henrysmod.Models.B;
import net.henrysmod.Models.Model;

/** Gegenstände für die Emotes. Einheit = 1 Pixel, y negativ = oben, z negativ = vorne. */
final class EmoteProps {
	private EmoteProps() {
	}

	interface Paint {
		int at(float x, float y, float z);
	}

	/** Kugel aus kleinen Würfeln. */
	private static B ball(B b, float r, float step, Paint p) {
		for (float x = -r; x < r - 0.01f; x += step) for (float y = -r; y < r - 0.01f; y += step) {
			float mx = x + step / 2, my = y + step / 2, d = r * r - mx * mx - my * my;
			if (d <= 0) continue;
			float z = (float) Math.sqrt(d);
			b.flat(x, y, 0, x + step, y + step, z, p.at(mx, my, z)).flat(x, y, -z, x + step, y + step, 0, p.at(mx, my, -z));
		}
		return b;
	}

	/** Runde Scheibe oder Rolle entlang x, y oder z. */
	private static B disc(B b, char axis, float cx, float cy, float cz, float r, float from, float to, int c, boolean glow) {
		int n = Math.max(4, Math.round(r * 2.6f));
		for (int i = 0; i < n; i++) {
			float a = -r + 2 * r * i / n, e = -r + 2 * r * (i + 1) / n, m = (a + e) / 2, h = (float) Math.sqrt(Math.max(0, r * r - m * m));
			float[] q = axis == 'x' ? new float[]{from, a, -h, to, e, h} : axis == 'y' ? new float[]{a, from, -h, e, to, h} : new float[]{a, -h, from, e, h, to};
			if (glow) b.gl(cx + q[0], cy + q[1], cz + q[2], cx + q[3], cy + q[4], cz + q[5], c);
			else b.flat(cx + q[0], cy + q[1], cz + q[2], cx + q[3], cy + q[4], cz + q[5], c);
		}
		return b;
	}

	static final Model FOOTBALL = ball(new B(), 2.6f, 0.65f, (x, y, z) -> {
		double a = Math.atan2(z, x), e = Math.asin(Math.max(-1, Math.min(1, y / 2.6)));
		boolean cap = Math.abs(y) > 2.15, spot = Math.cos(a * 5 + (y > 0 ? Math.PI : 0)) > 0.35 && Math.abs(Math.abs(e) - 0.42) < 0.27;
		return cap || spot ? 0xFF1B1B22 : 0xFFF6F6F4;
	}).done();

	static final Model BASKETBALL = ball(new B(), 2.9f, 0.58f, (x, y, z) -> Math.abs(x) < 0.3f || Math.abs(y) < 0.3f || Math.abs(Math.abs(x) - 1.9f + y * y * 0.09f) < 0.3f ? 0xFF2A1A12 : 0xFFE8762A).done();

	static final Model GUITAR = guitar();

	/** Liegt entlang x: Korpus rechts (-x), Kopf links (+x), Vorderseite -z. */
	private static Model guitar() {
		B b = new B();
		int red = 0xFFC8202C, dark = 0xFF7E1018, wood = 0xFF8A5A30;
		disc(b, 'z', -4.5f, 0.3f, 0, 3.6f, -0.8f, 0.8f, red, false);
		disc(b, 'z', -0.6f, 0, 0, 2.7f, -0.8f, 0.8f, red, false);
		disc(b, 'z', -4.5f, 0.3f, 0, 3.75f, -0.5f, 0.5f, dark, false);
		b.flat(-2, -2.3f, -0.95f, 1.2f, 2, -0.8f, 0xFFF2EFE6);
		b.flat(-3.1f, -1, -1.2f, -2.5f, 1, -0.9f, 0xFF15151A).flat(-0.6f, -1, -1.2f, 0, 1, -0.9f, 0xFF15151A).flat(-5.4f, -1.1f, -1.2f, -4.9f, 1.1f, -0.8f, 0xFFC9CCD6);
		b.flat(1.6f, -0.6f, -1, 13, 0.6f, -0.3f, wood).flat(1.6f, -0.55f, -1.1f, 13, 0.55f, -1, 0xFF2B1A10);
		for (int i = 0; i < 9; i++) b.flat(3 + i * 1.1f, -0.55f, -1.16f, 3.14f + i * 1.1f, 0.55f, -1.1f, 0xFFD8D8E0);
		b.flat(13, -1, -0.95f, 16, 0.9f, -0.35f, red);
		for (int i = 0; i < 3; i++) b.flat(13.4f + i * 0.9f, -1.6f, -0.8f, 13.8f + i * 0.9f, -1, -0.5f, 0xFFE0E0E8).flat(13.4f + i * 0.9f, 0.9f, -0.8f, 13.8f + i * 0.9f, 1.5f, -0.5f, 0xFFE0E0E8);
		for (int i = 0; i < 4; i++) b.flat(-5.2f, -0.45f + i * 0.28f, -1.28f, 14, -0.39f + i * 0.28f, -1.22f, 0xFFF4F4FA);
		return b.done();
	}

	static final Model BARBELL = barbell();

	private static Model barbell() {
		B b = new B();
		b.flat(-15, -0.4f, -0.4f, 15, 0.4f, 0.4f, 0xFFB9BDC8);
		for (int s = -1; s <= 1; s += 2) {
			float[][] w = {{9.6f, 10.8f, 5}, {10.9f, 12, 4.2f}, {12.1f, 13, 3.2f}};
			int[] c = {0xFFD23A3A, 0xFF2F63D8, 0xFFE2B52E};
			for (int i = 0; i < 3; i++) disc(b, 'x', 0, 0, 0, w[i][2], s < 0 ? -w[i][1] : w[i][0], s < 0 ? -w[i][0] : w[i][1], c[i], false);
			disc(b, 'x', 0, 0, 0, 5.05f, s < 0 ? -10.4f : 10, s < 0 ? -10 : 10.4f, 0xFF26262E, false);
		}
		return b.done();
	}

	static final Model CUP = cup();

	private static Model cup() {
		B b = new B();
		disc(b, 'y', 0, 0, 0, 1.5f, -2.6f, 0.2f, 0xFFF4F4F8, false);
		disc(b, 'y', 0, 0, 0, 1.25f, -2.66f, -2.55f, 0xFF7A4A22, false);
		disc(b, 'y', 0, 0, 0, 1.55f, -1.4f, -0.8f, 0xFF4F8BE8, false);
		return b.flat(-0.25f, -2.1f, 1.4f, 0.25f, -1.8f, 2.3f, 0xFFF4F4F8).flat(-0.25f, -0.7f, 1.4f, 0.25f, -0.4f, 2.3f, 0xFFF4F4F8).flat(-0.25f, -2.1f, 2.1f, 0.25f, -0.4f, 2.45f, 0xFFF4F4F8).done();
	}

	static final Model LOGS = logs();
	static final Model FLAME = flame();

	private static Model logs() {
		B b = new B();
		for (int i = 0; i < 9; i++) {
			double a = i * Math.PI * 2 / 9;
			float x = (float) Math.cos(a) * 6, z = (float) Math.sin(a) * 6;
			b.flat(x - 1.2f, -1.5f, z - 1.2f, x + 1.2f, 0, z + 1.2f, i % 2 == 0 ? 0xFF7E8088 : 0xFF6A6C74);
		}
		b.flat(-4.5f, -1.4f, -1, 4.5f, 0, 1, 0xFF6B4426).flat(-1, -2.4f, -4.5f, 1, -1, 4.5f, 0xFF7C5130).flat(-4.6f, -1.2f, -0.7f, -4.5f, -0.2f, 0.7f, 0xFFD3A56E).flat(4.5f, -1.2f, -0.7f, 4.6f, -0.2f, 0.7f, 0xFFD3A56E);
		return b.gl(-3, -0.3f, -3, 3, -0.1f, 3, 0xFFFF6A1E).done();
	}

	private static Model flame() {
		B b = new B();
		float[][] f = {{2.6f, 0, 2.2f}, {2.2f, 2.2f, 2}, {1.6f, 4.2f, 2}, {1, 6.2f, 1.6f}, {0.5f, 7.8f, 1.4f}};
		int[] c = {0xFFFF5A14, 0xFFFF7A1C, 0xFFFF9A28, 0xFFFFC040, 0xFFFFE070};
		for (int i = 0; i < 5; i++) b.gl(-f[i][0], -f[i][1] - f[i][2], -f[i][0], f[i][0], -f[i][1], f[i][0], c[i]);
		return b.gl(-1.2f, -3.4f, -2.7f, 1.2f, 0, 2.7f, 0xFFFFE68A).done();
	}

	static final Model STICK = new B().flat(-0.25f, -0.25f, -13, 0.25f, 0.25f, 1.5f, 0xFF8A6238).flat(-0.9f, -0.9f, -14.4f, 0.9f, 0.9f, -12.4f, 0xFFFFF6EA).flat(-0.95f, 0.2f, -14, 0.95f, 0.95f, -12.8f, 0xFFE0A868).done();

	static final Model CHAIR = chair();

	private static Model chair() {
		B b = new B();
		int[] c = {0xFF2F9BE0, 0xFFF6F6FA};
		for (int i = 0; i < 9; i++) b.flat(-5, -4.2f, -14 + i * 2, 5, -3.6f, -12 + i * 2, c[i % 2]);
		// Rückenlehne schräg nach hinten
		for (int i = 0; i < 11; i++) b.flat(-5, -4.4f - i * 1.05f, 4 + i * 1.05f, 5, -3.2f - i * 1.05f, 5.2f + i * 1.05f, c[(i / 2 + 1) % 2]);
		for (int s = -1; s <= 1; s += 2) {
			float x = s * 5.4f;
			b.flat(x - 0.4f, -4.3f, -14.4f, x + 0.4f, -3.5f, 4.6f, 0xFFC98F52).flat(x - 0.4f, -3.6f, -12, x + 0.4f, 0, -11, 0xFFB27C44).flat(x - 0.4f, -3.6f, 3, x + 0.4f, 0, 4, 0xFFB27C44);
			for (int i = 0; i < 11; i++) b.flat(x - 0.4f, -4.5f - i * 1.05f, 4 + i * 1.05f, x + 0.4f, -3.1f - i * 1.05f, 5.3f + i * 1.05f, 0xFFC98F52);
		}
		return b.done();
	}

	static final Model PARASOL = parasol();

	private static Model parasol() {
		B b = new B();
		b.flat(-0.4f, -34, -0.4f, 0.4f, 0, 0.4f, 0xFFE8E8EE);
		for (int i = 0; i < 6; i++) {
			float r = 13 - i * 2.1f, y = -29 - i * 0.9f;
			for (int k = 0; k < 8; k++) {
				float a = -r + k * r / 4;
				b.flat(a, y - 0.9f, -r, a + r / 4, y, r, k % 2 == 0 ? 0xFFF0483E : 0xFFFFFFFF);
			}
		}
		return b.done();
	}

	static final Model GLASSES = new B().flat(-3.9f, -4.9f, -4.7f, -0.5f, -2.9f, -4.25f, 0xFF101014).flat(0.5f, -4.9f, -4.7f, 3.9f, -2.9f, -4.25f, 0xFF101014).flat(-0.5f, -4.7f, -4.6f, 0.5f, -4.1f, -4.3f, 0xFF2A2A32)
		.pair(3.9f, -4.8f, -4.6f, 4.4f, -4.1f, 1, 0xFF2A2A32, false).flat(-3.4f, -4.6f, -4.75f, -2.4f, -4.2f, -4.7f, 0xFF6C7C98).flat(1, -4.6f, -4.75f, 2, -4.2f, -4.7f, 0xFF6C7C98).done();

	static final Model PILLOW = new B().flat(-6, -2.2f, -4, 6, 0, 4, 0xFFF2F4FF).flat(-5.4f, -2.8f, -3.4f, 5.4f, 0, 3.4f, 0xFFFFFFFF).flat(-6.4f, -1.5f, -4.4f, 6.4f, -0.8f, 4.4f, 0xFFB9C6F0).done();

	static final Model BLANKET = new B().flat(-6, -5.6f, -10, 6, 0, 8, 0xFF4B6BD0).flat(-6.1f, -5.7f, -10.2f, 6.1f, 0, -7.6f, 0xFFF4F4FF).flat(-6.05f, -5.65f, -2, 6.05f, 0, -0.6f, 0xFF7D99F0).flat(-6.05f, -5.65f, 3, 6.05f, 0, 4.4f, 0xFF7D99F0).done();

	static final Model Z = z();

	private static Model z() {
		B b = new B();
		b.gl(-1.6f, -2, -0.3f, 1.6f, -1.3f, 0.3f, 0xFFBFD4FF).gl(-1.6f, 1.3f, -0.3f, 1.6f, 2, 0.3f, 0xFFBFD4FF);
		for (int i = 0; i < 5; i++) b.gl(0.8f - i * 0.6f, -1.3f + i * 0.52f, -0.3f, 1.6f - i * 0.6f, -0.75f + i * 0.52f, 0.3f, 0xFFBFD4FF);
		return b.done();
	}

	static final Model HEART = heart();

	private static Model heart() {
		B b = new B();
		Models.heart(b, 0, 0, 1, 0xFFFF4466);
		return b.done();
	}

	static final Model BALLOONS = balloons();

	private static Model balloons() {
		B b = new B();
		float[][] p = {{-5, -19, 1, 4}, {4.6f, -21, 1.6f, 4.2f}, {0, -26, -2, 4.4f}, {-0.5f, -18, -4.5f, 3.8f}};
		int[] c = {0xFFF0434E, 0xFF3F8DF2, 0xFFFFC933, 0xFF56CC6A};
		for (int i = 0; i < 4; i++) {
			float r = p[i][3], cx = p[i][0], cy = p[i][1], cz = p[i][2];
			for (float x = -r; x < r - 0.01f; x += 0.8f) for (float y = -r; y < r - 0.01f; y += 0.8f) {
				float mx = x + 0.4f, my = y + 0.4f, d = r * r - mx * mx - my * my;
				if (d <= 0) continue;
				float z = (float) Math.sqrt(d);
				boolean shine = mx > r * 0.25f && mx < r * 0.6f && my < -r * 0.3f && my > -r * 0.7f;
				b.flat(cx + x, cy + y, cz - z, cx + x + 0.8f, cy + y + 0.8f, cz + z, shine ? net.henrysmod.gui.Ui.lerp(c[i], 0xFFFFFFFF, 0.6f) | 0xFF000000 : c[i]);
			}
			// Schnur läuft unten in der Hand zusammen
			for (int k = 0; k < 10; k++) {
				float t = k / 10f, x = cx * (1 - t), y = (cy + r) * (1 - t), z = cz * (1 - t), y2 = (cy + r) * (0.9f - t);
				b.flat(x - 0.1f, y, z - 0.1f, x + 0.1f, y2, z + 0.1f, 0xFFF4F4F4);
			}
		}
		return b.done();
	}

	static final Model CHUTE = chute();

	/** Fallschirm über dem Kopf, 0 = Schultern. */
	private static Model chute() {
		B b = new B();
		for (int i = 0; i < 9; i++) {
			float a = -1.15f + i * 0.2556f, e = a + 0.2556f, r = 17;
			float x0 = (float) Math.sin(a) * r, x1 = (float) Math.sin(e) * r, y = -12 - (float) Math.cos((a + e) / 2) * r;
			for (int k = 0; k < 4; k++) {
				float z = -7 + k * 3.5f, d = Math.abs(k - 1.5f) * 0.6f;
				b.flat(x0, y + d, z, x1, y + d + 1, z + 3.5f, i % 2 == 0 ? 0xFFFF7A2A : 0xFFFFFFFF);
			}
		}
		for (int s = -1; s <= 1; s += 2) for (int f = -1; f <= 1; f += 2) for (int k = 0; k < 14; k++) {
			float t = k / 14f, x = s * (4 + 11 * t), z = f * (1 + 5 * t), y = -1 - 17 * t;
			b.flat(x - 0.12f, y - 1.3f, z - 0.12f, x + 0.12f, y, z + 0.12f, 0xFFE8E8EE);
		}
		return b.done();
	}

	static final Model JET = new B().gl(-1.6f, 0, -1.6f, 1.6f, 3, 1.6f, 0xFFFFF0B0).gl(-1.3f, 3, -1.3f, 1.3f, 6, 1.3f, 0xFFFFC040).gl(-0.9f, 6, -0.9f, 0.9f, 9, 0.9f, 0xFFFF8020).gl(-0.5f, 9, -0.5f, 0.5f, 11.5f, 0.5f, 0xFFFF4A10).done();

	static final Model CONE = cone();

	/** Raketenspitze auf dem Kopf und Flossen am Rücken. */
	private static Model cone() {
		B b = new B();
		for (int i = 0; i < 8; i++) disc(b, 'y', 0, 0, 0, 5.4f - i * 0.66f, -9.3f - i, -8.3f - i, i < 1 ? 0xFFE9E9F0 : 0xFFE23A3A, false);
		return b.done();
	}

	static final Model DESK = desk();

	private static Model desk() {
		B b = new B();
		b.flat(-13, -13, -4.5f, 13, -11.6f, 4.5f, 0xFF25252E).flat(-12, -11.6f, -4, 12, 0, 3, 0xFF17171E).gl(-11, -9.6f, -4.1f, 11, -9, -4, 0xFF38E0FF).gl(-11, -2.4f, -4.1f, 11, -1.8f, -4, 0xFFFF3FA8);
		for (int i = 0; i < 9; i++) b.gl(-9.6f + i * 2.2f, -3.4f - (i * 37 % 5), -4.1f, -8.2f + i * 2.2f, -3, -4, new int[]{0xFF38E0FF, 0xFF8A5CFF, 0xFFFF3FA8}[i % 3]);
		for (int i = 0; i < 8; i++) b.gl(-2 + i % 4 * 1.05f, -13.3f, -2.4f + i / 4 * 1.4f, -1.3f + i % 4 * 1.05f, -13, -1.5f + i / 4 * 1.4f, new int[]{0xFFFFD23F, 0xFF4CE07A, 0xFF38E0FF, 0xFFFF3FA8}[i * 3 % 4]);
		return b.flat(-0.3f, -13.2f, 1.2f, 0.3f, -13, 4, 0xFF6A6A78).flat(-0.8f, -13.6f, 2.2f, 0.8f, -13, 2.9f, 0xFFE8E8F0).done();
	}

	static final Model RECORD = record();

	private static Model record() {
		B b = new B();
		disc(b, 'y', 0, 0, 0, 4, -0.5f, 0, 0xFF0E0E12, false);
		disc(b, 'y', 0, 0, 0, 1.4f, -0.58f, -0.4f, 0xFFFF7A2A, false);
		return b.flat(0.4f, -0.56f, -3.6f, 0.8f, -0.48f, -1.5f, 0xFF4A4A58).flat(-0.8f, -0.56f, 1.5f, -0.4f, -0.48f, 3.6f, 0xFF4A4A58).done();
	}

	static final Model PHONES = new B().pair(4, -5.6f, -1.7f, 5.5f, -2, 1.7f, 0xFF1C1C24, false).pair(5.5f, -4.8f, -0.9f, 5.7f, -2.8f, 0.9f, 0xFF38E0FF, true).flat(-4.9f, -9.1f, -0.8f, 4.9f, -8.1f, 0.8f, 0xFF2C2C36).pair(4.1f, -8.6f, -0.8f, 4.9f, -5, 0.8f, 0xFF2C2C36, false).done();

	static final Model NOTE = new B().flat(-1.8f, -0.06f, -0.85f, 1.8f, 0.06f, 0.85f, 0xFF6FBF73).flat(-1.5f, -0.09f, -0.6f, 1.5f, 0.09f, 0.6f, 0xFFA8E0A4).flat(-0.45f, -0.12f, -0.45f, 0.45f, 0.12f, 0.45f, 0xFF3E8E49).done();

	static final Model STACK = new B().flat(-1.9f, -1.4f, -0.95f, 1.9f, 0, 0.95f, 0xFF6FBF73).flat(-1.92f, -1, -0.97f, 1.92f, -0.8f, 0.97f, 0xFF3E8E49).flat(-1.92f, -0.5f, -0.97f, 1.92f, -0.3f, 0.97f, 0xFF3E8E49).flat(-0.5f, -1.45f, -1, 0.5f, 0.02f, 1, 0xFFF4F4F4).done();

	static final Model TEAR = new B().gl(-0.35f, -0.7f, -0.35f, 0.35f, 0.5f, 0.35f, 0xFF6CC4FF).done();

	static final Model WIND = ring(9);

	/** Zerrissener Windring für den Tornado. */
	private static Model ring(float r) {
		B b = new B();
		int n = Math.round(r * 3);
		for (int i = 0; i < n; i++) {
			if (i % 7 == 5 || i % 11 == 3) continue;
			double a = i * Math.PI * 2 / n;
			float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r, h = 0.5f + (i * 31 % 5) * 0.16f;
			b.flat(x - 1, -h, z - 1, x + 1, h, z + 1, new int[]{0xFFDDE6F0, 0xFFC2CEDC, 0xFFEEF4FA}[i % 3]);
		}
		return b.done();
	}

	static final Model STEAM = new B().flat(-0.9f, -0.9f, -0.9f, 0.9f, 0.9f, 0.9f, 0xFFF2F2F6).flat(-1.3f, -0.5f, -0.5f, 1.3f, 0.5f, 0.5f, 0xFFE2E2EA).done();
	static final Model STAR = new B().gl(-0.4f, -1.6f, -0.3f, 0.4f, 1.6f, 0.3f, 0xFFFFE066).gl(-1.6f, -0.4f, -0.3f, 1.6f, 0.4f, 0.3f, 0xFFFFE066).gl(-0.8f, -0.8f, -0.3f, 0.8f, 0.8f, 0.3f, 0xFFFFF2B0).done();

	// ------------------------------------------------------------ Partner-Emotes

	static final Model MUG = mug();

	/** Glas Limo mit Henkel und Strohhalm; steht auf y 2, offen nach oben. */
	private static Model mug() {
		B b = new B();
		disc(b, 'y', 0, 0, 0, 1.9f, -2.4f, 2, 0xFFFFA726, false);
		disc(b, 'y', 0, 0, 0, 2, 1.6f, 2.2f, 0xFFD8EAF4, false);
		disc(b, 'y', 0, 0, 0, 2, -3, -2.3f, 0xFFF6FBFF, false);
		return b.flat(-0.3f, -1.9f, 1.9f, 0.3f, -1.4f, 3.3f, 0xFFD8EAF4).flat(-0.3f, 0.5f, 1.9f, 0.3f, 1, 3.3f, 0xFFD8EAF4).flat(-0.3f, -1.9f, 2.9f, 0.3f, 1, 3.4f, 0xFFD8EAF4).flat(0.5f, -6, -0.9f, 0.9f, -2.6f, -0.5f, 0xFFE8384F).done();
	}

	/** Stein, Papier, Schere. */
	static final Model[] RPS = {
		ball(new B(), 2.6f, 0.65f, (x, y, z) -> Math.sin(x * 3.1 + y * 1.7) * Math.cos(z * 2.3 - y) > 0.25 ? 0xFF7D8088 : 0xFF989CA6).done(),
		new B().flat(-2.2f, -3, -0.15f, 2.2f, 3, 0.15f, 0xFFFAFAFC).flat(-1.6f, -2.2f, -0.22f, 1.6f, -1.9f, 0.22f, 0xFF7FA8E8).flat(-1.6f, -1.2f, -0.22f, 1.6f, -0.9f, 0.22f, 0xFF7FA8E8).flat(-1.6f, -0.2f, -0.22f, 1.6f, 0.1f, 0.22f, 0xFF7FA8E8).flat(-1.6f, 0.8f, -0.22f, 0.6f, 1.1f, 0.22f, 0xFF7FA8E8).done(),
		scissors()};

	private static Model scissors() {
		B b = new B();
		for (int s = -1; s <= 1; s += 2) {
			for (int i = 0; i < 12; i++) {
				float y = 0.4f - i * 0.32f, x = s * (i * 0.15f);
				b.flat(x - 0.32f, y - 0.34f, s * 0.12f - 0.12f, x + 0.32f, y, s * 0.12f + 0.12f, 0xFFD5DAE4);
			}
			for (int i = 0; i < 14; i++) {
				double a = i * Math.PI * 2 / 14;
				float x = -s * 1.25f + (float) Math.cos(a) * 1.1f, y = 2 + (float) Math.sin(a) * 1.3f;
				b.flat(x - 0.32f, y - 0.32f, -0.3f, x + 0.32f, y + 0.32f, 0.3f, 0xFFE8384F);
			}
		}
		return disc(b, 'z', 0, 0.3f, 0, 0.35f, -0.35f, 0.35f, 0xFF7C828E, false).done();
	}

	static final Model ROPE = rope();

	/** Seil entlang z, Mitte mit rotem Tuch. */
	private static Model rope() {
		B b = new B();
		for (int i = 0; i < 44; i++) {
			float z = -22 + i, d = i % 2 * 0.12f;
			b.flat(-0.55f + d, -0.55f + d, z, 0.55f - d, 0.55f - d, z + 1, i % 2 == 0 ? 0xFFD9B77E : 0xFFB88F54);
		}
		return b.flat(-0.75f, -0.75f, -0.8f, 0.75f, 0.75f, 0.8f, 0xFFE8384F).flat(-0.15f, 0.6f, -0.7f, 0.15f, 3.6f, 0.7f, 0xFFE8384F).done();
	}

	static final Model GLOVE = new B().flat(-2.3f, -2, -2.5f, 2.3f, 2.2f, 2.5f, 0xFFD6263A).flat(-2, 2.2f, -2.2f, 2, 2.9f, 2.2f, 0xFFD6263A).flat(-2.6f, -1.4f, -2.1f, 2.6f, 1.8f, 2.1f, 0xFFD6263A).flat(-2.45f, -3, -2.45f, 2.45f, -2, 2.45f, 0xFFF4F4F6).done();

	static final Model SWORD = sword();

	/** Klinge zeigt nach vorne (-z), Griff in der Hand. */
	private static Model sword() {
		B b = new B();
		b.flat(-0.4f, -0.4f, -1.6f, 0.4f, 0.4f, 2.2f, 0xFF4A2F1E).flat(-0.6f, -0.6f, 2.2f, 0.6f, 0.6f, 3.1f, 0xFFE2B13C).flat(-0.45f, -2.3f, -2.3f, 0.45f, 2.3f, -1.6f, 0xFFE2B13C);
		b.flat(-0.18f, -0.95f, -15, 0.18f, 0.95f, -2.3f, 0xFFD9E0EA).flat(-0.24f, -0.25f, -14.4f, 0.24f, 0.25f, -2.3f, 0xFFA9B3C2);
		for (int i = 0; i < 5; i++) b.flat(-0.16f, -0.95f + i * 0.19f, -15.4f - i * 0.4f, 0.16f, 0.95f - i * 0.19f, -15 - i * 0.4f, 0xFFD9E0EA);
		return b.done();
	}

	static final Model TABLE = table();

	private static Model table() {
		B b = new B();
		disc(b, 'y', 0, 0, 0, 7.5f, -14.2f, -13, 0xFF8A5A34, false);
		disc(b, 'y', 0, 0, 0, 7.1f, -14.35f, -14.2f, 0xFFA87144, false);
		disc(b, 'y', 0, 0, 0, 1.3f, -13, -0.8f, 0xFF3A3A44, false);
		return disc(b, 'y', 0, 0, 0, 4, -0.8f, 0, 0xFF3A3A44, false).done();
	}

	/** Brett der Wippe entlang z mit Sitzen und Griffen; gedreht wird um die Mitte. */
	static final Model PLANK = new B().flat(-1.8f, -0.5f, -28, 1.8f, 0.5f, 28, 0xFFE2A23C).flat(-1.85f, -0.55f, -2, 1.85f, 0.55f, 2, 0xFFC8432E).flat(-2.6f, -0.9f, -28.4f, 2.6f, -0.1f, -20.5f, 0xFF2F7FE0).flat(-2.6f, -0.9f, 20.5f, 2.6f, -0.1f, 28.4f, 0xFF2F7FE0)
		.flat(-0.5f, -5, -16.5f, 0.5f, -0.5f, -15.5f, 0xFF50545E).flat(-4, -5.6f, -16.6f, 4, -4.6f, -15.4f, 0xFF2A2C34).flat(-0.5f, -5, 15.5f, 0.5f, -0.5f, 16.5f, 0xFF50545E).flat(-4, -5.6f, 15.4f, 4, -4.6f, 16.6f, 0xFF2A2C34).done();

	static final Model STAND = new B().pair(2, -9.2f, -0.9f, 3, 0, 0.9f, 0xFF50545E, false).flat(-3, -9.7f, -0.6f, 3, -8.6f, 0.6f, 0xFF3A3D46).pair(1.7f, -0.9f, -4, 3.3f, 0, 4, 0xFF50545E, false).done();
}
