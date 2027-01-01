package net.henrysmod;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Skelett der 3D-Figuren: überträgt die Haltung vom Minecraft-Körper auf einen Körper mit echten Größen, Ellbogen und Knien. */
public final class FigRig {
	/** Nimmt die fertigen Ecken entgegen, immer vier für ein Viereck. */
	public interface Sink {
		void vertex(float x, float y, float z, int argb, float u, float v, boolean glow);
	}

	/** Haltung eines Körperteils in Minecraft-Maßen: Ursprung und Drehung. */
	public static final class Joint {
		public float x, y, z, pitch, yaw, roll;

		public Joint set(float x, float y, float z, float pitch, float yaw, float roll) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.pitch = pitch;
			this.yaw = yaw;
			this.roll = roll;
			return this;
		}

		private Matrix4f at(Matrix4f m) {
			return m.translation(x, y, z).rotateZYX(roll, yaw, pitch);
		}
	}

	public static final int BODY = 0, HEAD = 1, RARM = 2, LARM = 3, RLEG = 4, LLEG = 5;

	/** Alle Gelenke; sneak = duckt sich; cape, tail, wing = Schwung in Bogenmaß. */
	public static final class Bones {
		public final Joint[] joint = new Joint[6];
		/** Beugung: Ellbogen rechts, links, Knie rechts, links. */
		public float er = .18f, el = .18f, kr, kl, cape = .08f, tail, tailUp, wing;
		public boolean sneak;
		/** Emotes senken den Körper selbst ab; beim Reiten sitzt die Hüfte auf Minecraft-Höhe. */
		public boolean emote, ride;
		final Matrix4f body = new Matrix4f(), head = new Matrix4f();
		final Matrix4f[] arm = {new Matrix4f(), new Matrix4f()}, fore = {new Matrix4f(), new Matrix4f()}, leg = {new Matrix4f(), new Matrix4f()}, shin = {new Matrix4f(), new Matrix4f()};

		public Bones() {
			for (int i = 0; i < 6; i++) joint[i] = new Joint();
			joint[RARM].set(-5, 2, 0, 0, 0, 0);
			joint[LARM].set(5, 2, 0, 0, 0, 0);
			joint[RLEG].set(-1.9f, 12, 0, 0, 0, 0);
			joint[LLEG].set(1.9f, 12, 0, 0, 0, 0);
		}

		/** Gelenke aus den Haltungen berechnen (alles in Minecraft-Pixeln, y nach unten). */
		public void solve() {
			float hy = 24 - FigMesh.HIP[1], hx = FigMesh.HIP[0];
			Joint b = joint[BODY], r = joint[RLEG], l = joint[LLEG];
			Matrix4f old = b.at(new Matrix4f());
			if (sneak) {
				kr += .95f;
				kl += .95f;
			}
			// beim Laufen bleibt die Hüfte wie bei Minecraft immer gleich hoch; nur Sitzen, Ducken und Emotes senken sie
			float sink = ride ? FigMesh.HIP[1] - 12 : emote ? Math.max(-2, Math.min(reach(r.pitch, r.roll, kr), reach(l.pitch, l.roll, kl))) : sneak ? reach(-.55f, 0, .95f) : 0;
			// beim Ducken schiebt Minecraft den ganzen Körper in den Boden; die Füße sollen oben bleiben
			if (sneak) sink -= 2;
			float mx = (r.x + l.x) / 2, my = (r.y + l.y) / 2 - 12, mz = (r.z + l.z) / 2;
			if (sneak) mz *= .55f;
			body.translation(mx, hy + my + sink, mz).rotateZYX(b.roll, b.yaw, sneak ? b.pitch * .55f : b.pitch).translate(0, -hy, 0);
			Vector3f v = new Vector3f(), o = new Vector3f();
			float ny = 24 - FigMesh.NECK[1], nz = -FigMesh.NECK[2];
			Joint h = joint[HEAD];
			old.transformPosition(o.set(0, 0, 0));
			body.transformPosition(v.set(0, ny, nz));
			if (!sneak) v.add(h.x - o.x, h.y - o.y, h.z - o.z);
			head.translation(v).rotateZYX(h.roll, h.yaw, h.pitch).translate(0, -ny, -nz);
			for (int s = 0; s < 2; s++) {
				int m = s == 0 ? -1 : 1;
				Joint a = joint[RARM + s];
				float sx = m * FigMesh.SHOULDER[0], sy = 24 - FigMesh.SHOULDER[1], sz = -FigMesh.SHOULDER[2];
				old.transformPosition(o.set(m * 5, 2, 0));
				body.transformPosition(v.set(sx, sy, sz));
				if (!sneak) v.add(a.x - o.x, a.y - o.y, a.z - o.z);
				arm[s].translation(v).rotateZYX(a.roll, a.yaw, a.pitch).translate(-sx, -sy, -sz);
				float ex = m * FigMesh.ELBOW[0], ey = 24 - FigMesh.ELBOW[1], ez = -FigMesh.ELBOW[2];
				fore[s].set(arm[s]).translate(ex, ey, ez).rotateX(-(s == 0 ? er : el)).translate(-ex, -ey, -ez);
				Joint g = s == 0 ? r : l;
				float gy = g.y - 12 + hy + sink, gz = sneak ? g.z * .55f : g.z;
				leg[s].translation(g.x - m * 1.9f + m * hx, gy, gz).rotateZYX(g.roll, g.yaw, g.pitch - (sneak ? .55f : 0)).translate(-m * hx, -hy, 0);
				float kx = m * FigMesh.KNEE[0], ky = 24 - FigMesh.KNEE[1], kz = -FigMesh.KNEE[2];
				shin[s].set(leg[s]).translate(kx, ky, kz).rotateX(s == 0 ? kr : kl).translate(-kx, -ky, -kz);
			}
		}

		/** Wie viel die Hüfte sinken muss, damit dieses Bein den Boden berührt. */
		private float reach(float p, float roll, float knee) {
			float side = (float) Math.cos(roll), up = FigMesh.HIP[1] - FigMesh.KNEE[1];
			float len = (float) (up * Math.cos(p) + FigMesh.KNEE[1] * Math.cos(p + knee)) * side;
			return FigMesh.HIP[1] - len - (emote ? 12 - 12 * (float) Math.cos(p) * side : 0);
		}

		/** Punkt in der Hand (Minecraft-Pixel), zum Halten von Items; side 0 = rechts. */
		public Matrix4f hand(int side) {
			int m = side == 0 ? -1 : 1;
			// Minecraft erwartet die Hand 10 Pixel unter der Schulter
			return new Matrix4f(fore[side]).translate(m * FigMesh.HAND[0] - m, 24 - FigMesh.HAND[1] - 10, -FigMesh.HAND[2]);
		}

		public Matrix4f head() {
			return head;
		}

		public Matrix4f body() {
			return body;
		}

		public Matrix4f fore(int side) {
			return fore[side];
		}
	}

	/** Speicher für die fertigen Ecken eines Teils. */
	private static final class Buf {
		float[] out = new float[0], face = new float[0];
		int[] color = new int[0];
		/** Blickrichtung wie bei skin und ob die Ansicht gespiegelt ist. */
		float gui, turn;
		long done;
	}

	private static final ArrayDeque<Buf> FREE = new ArrayDeque<>(), USED = new ArrayDeque<>();
	private static final ExecutorService POOL = Executors.newFixedThreadPool(Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 2 - 1)), r -> {
		Thread t = new Thread(r, "HenriizzMod 3D-Figuren");
		t.setDaemon(true);
		return t;
	});

	/** Ein Teil, das nebenbei ausgerechnet und später gezeichnet wird. Nur im Zeichen-Thread anlegen und zeichnen. */
	public static final class Job {
		private final FigMesh.Part p;
		private final Matrix4f a, b, c;
		private final float gui, up;
		private final int tint;
		/** Wie weit das linke Bein vor dem rechten steht, -1 bis 1 (nur für Röcke). */
		private float stride;
		private final AtomicBoolean begun = new AtomicBoolean();
		private final CountDownLatch ready = new CountDownLatch(1);
		private Buf buf;

		private Job(FigMesh.Part p, Matrix4f a, Matrix4f b, Matrix4f c, float gui, float up, int tint) {
			this.p = p;
			this.a = a;
			this.b = b;
			this.c = c;
			this.gui = gui;
			this.up = up;
			this.tint = tint;
		}

		private void run() {
			if (!begun.compareAndSet(false, true)) return;
			try {
				skin(buf, p, a, b, c, gui, up, tint, stride);
			} finally {
				ready.countDown();
			}
		}

		public void emit(Sink sink) {
			long now = System.nanoTime();
			// hat noch kein anderer Kern angefangen, rechnet dieser hier selbst
			run();
			try {
				ready.await();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			}
			if (buf.done == 0) USED.add(buf);
			buf.done = now;
			FigRig.emit(buf, p, sink);
		}
	}

	private static Buf take() {
		// Speicher erst wieder benutzen, wenn das Bild längst fertig ist (Shader zeichnen manches doppelt)
		long now = System.nanoTime();
		while (!USED.isEmpty() && now - USED.peek().done > 150_000_000L) FREE.add(USED.poll());
		Buf b = FREE.poll();
		if (b == null) b = new Buf();
		b.done = 0;
		return b;
	}

	/** Startet das Ausrechnen eines Teils nebenbei. */
	public static Job start(FigMesh.Part p, Matrix4f a, Matrix4f b, Matrix4f c, float gui, float up, int tint) {
		Job j = new Job(p, a, b, c, gui, up, tint);
		j.buf = take();
		POOL.execute(j::run);
		return j;
	}

	private FigRig() {
	}

	/** Sofort ausrechnen und zeichnen (fürs Modellier-Werkzeug). */
	public static void draw(FigMesh.Part p, Bones b, Matrix4f view, float gui, float up, int tint, Sink sink) {
		Job j = job(p, b, view, gui, up, tint);
		j.buf = new Buf();
		j.emit(sink);
	}

	/** Teil mit dieser Haltung nebenbei ausrechnen lassen. */
	public static Job start(FigMesh.Part p, Bones b, Matrix4f view, float gui, float up, int tint) {
		Job j = job(p, b, view, gui, up, tint);
		j.buf = take();
		POOL.execute(j::run);
		return j;
	}

	private static Job job(FigMesh.Part p, Bones b, Matrix4f view, float gui, float up, int tint) {
		int side = side(p);
		Matrix4f m0 = switch (p.bone) {
			case FigMesh.HEAD -> b.head;
			case FigMesh.ARM -> b.arm[side];
			case FigMesh.LEG -> b.leg[side];
			default -> b.body;
		}, m1 = m0, m2 = null;
		float px = p.pivot[0], py = 24 - p.pivot[1], pz = -p.pivot[2];
		switch (p.mode) {
			case FigMesh.BEND -> m1 = p.bone == FigMesh.ARM ? b.fore[side] : b.shin[side];
			case FigMesh.CAPE -> {
				float lift = b.cape;
				if (p.bone == FigMesh.BODY) {
					// bei großen Schritten schiebt das hintere Bein den Umhang mit
					Matrix4f in = new Matrix4f(m0).invert();
					float back = Math.max(new Matrix4f(in).mul(b.leg[0]).transformPosition(new org.joml.Vector3f(-2, 22, 0)).z, in.mul(b.leg[1]).transformPosition(new org.joml.Vector3f(2, 22, 0)).z);
					lift = Math.max(lift, .07f + Math.max(0, back) / 15);
				}
				m1 = new Matrix4f(m0).translate(px, py, pz).rotateX(lift).translate(-px, -py, -pz);
			}
			case FigMesh.TAIL -> m1 = new Matrix4f(m0).translate(px, py, pz).rotateY(b.tail).rotateX(b.tailUp).translate(-px, -py, -pz);
			case FigMesh.WING -> m1 = new Matrix4f(m0).translate(px, py, pz).rotateY(side == 0 ? b.wing : -b.wing).translate(-px, -py, -pz);
			case FigMesh.SKIRT -> {
				m1 = b.leg[0];
				m2 = b.leg[1];
			}
			default -> {
			}
		}
		Job j = new Job(p, new Matrix4f(view).scale(1 / 16f).mul(m0), m1 == m0 ? null : new Matrix4f(view).scale(1 / 16f).mul(m1), m2 == null ? null : new Matrix4f(view).scale(1 / 16f).mul(m2), gui, up, tint);
		if (m2 != null) {
			Matrix4f in = new Matrix4f(m0).invert();
			float zr = new Matrix4f(in).mul(m1).transformPosition(new org.joml.Vector3f(-2, 22, 0)).z, zl = in.mul(m2).transformPosition(new org.joml.Vector3f(2, 22, 0)).z;
			j.stride = Math.max(-1, Math.min(1, (zr - zl) / 5));
		}
		return j;
	}

	/** 0 = rechts, 1 = links. */
	public static int side(FigMesh.Part p) {
		return p.pos.length > 0 && mid(p) < 0 ? 0 : 1;
	}

	private static float mid(FigMesh.Part p) {
		float s = 0;
		int n = Math.min(40, p.count());
		for (int i = 0; i < n; i++) s += p.pos[i * p.count() / n * 3];
		return s;
	}

	private static void skin(Buf o, FigMesh.Part p, Matrix4f a, Matrix4f b, Matrix4f c, float gui, float up, int tint, float stride) {
		int n = p.count();
		if (o.face.length < n) {
			o.out = new float[n * 3 + 1500];
			o.color = new int[n + 500];
			o.face = new float[n + 500];
		}
		float[] out = o.out, face = o.face;
		int[] color = o.color;
		float il = (float) (1 / Math.sqrt(a.m00() * a.m00() + a.m01() * a.m01() + a.m02() * a.m02()));
		o.gui = gui;
		o.turn = a.determinant() < 0 ? -1 : 1;
		int tr = tint >> 16 & 255, tg = tint >> 8 & 255, tb = tint & 255;
		for (int i = 0; i < n; i++) {
			float x = p.pos[i * 3], y = 24 - p.pos[i * 3 + 1], z = -p.pos[i * 3 + 2], nx = p.nrm[i * 3], ny = -p.nrm[i * 3 + 1], nz = -p.nrm[i * 3 + 2], w = b == null ? 0 : p.w[i];
			float X = a.m00() * x + a.m10() * y + a.m20() * z + a.m30(), Y = a.m01() * x + a.m11() * y + a.m21() * z + a.m31(), Z = a.m02() * x + a.m12() * y + a.m22() * z + a.m32();
			float A = a.m00() * nx + a.m10() * ny + a.m20() * nz, B = a.m01() * nx + a.m11() * ny + a.m21() * nz, C = a.m02() * nx + a.m12() * ny + a.m22() * nz;
			if (w > 0) {
				float k = 0;
				if (c != null) {
					float q = Math.max(0, Math.min(1, x / 5 + .5f));
					q = q * q * (3 - 2 * q);
					// Stoff vorne hängt am vorderen Bein, hinten am hinteren
					float s = Math.max(-1, Math.min(1, -z / 3)) * stride * .85f;
					q += s > 0 ? (1 - q) * s : q * s;
					k = w * q;
					w -= k;
				}
				float q = 1 - w - k;
				X = X * q + (b.m00() * x + b.m10() * y + b.m20() * z + b.m30()) * w;
				Y = Y * q + (b.m01() * x + b.m11() * y + b.m21() * z + b.m31()) * w;
				Z = Z * q + (b.m02() * x + b.m12() * y + b.m22() * z + b.m32()) * w;
				A = A * q + (b.m00() * nx + b.m10() * ny + b.m20() * nz) * w;
				B = B * q + (b.m01() * nx + b.m11() * ny + b.m21() * nz) * w;
				C = C * q + (b.m02() * nx + b.m12() * ny + b.m22() * nz) * w;
				if (k > 0) {
					X += (c.m00() * x + c.m10() * y + c.m20() * z + c.m30()) * k;
					Y += (c.m01() * x + c.m11() * y + c.m21() * z + c.m31()) * k;
					Z += (c.m02() * x + c.m12() * y + c.m22() * z + c.m32()) * k;
					A += (c.m00() * nx + c.m10() * ny + c.m20() * nz) * k;
					B += (c.m01() * nx + c.m11() * ny + c.m21() * nz) * k;
					C += (c.m02() * nx + c.m12() * ny + c.m22() * nz) * k;
				}
				float l = (float) (1 / Math.sqrt(A * A + B * B + C * C + 1e-9));
				A *= l;
				B *= l;
				C *= l;
			} else {
				A *= il;
				B *= il;
				C *= il;
			}
			out[i * 3] = X;
			out[i * 3 + 1] = Y;
			out[i * 3 + 2] = Z;
			float vx = 0, vy = 0, vz = gui;
			if (gui == 0) {
				float l = (float) (-1 / Math.sqrt(X * X + Y * Y + Z * Z + 1e-9));
				vx = X * l;
				vy = Y * l;
				vz = Z * l;
			}
			float f = face[i] = A * vx + B * vy + C * vz;
			if (f < -.35f && c == null) continue;
			int q = FigShade.shade(p.col[i], p.mat[i], p.ao[i], A, B, C, vx, vy, vz, up);
			if (tint != 0xFFFFFF) q = 0xFF000000 | (q >> 16 & 255) * tr / 255 << 16 | (q >> 8 & 255) * tg / 255 << 8 | (q & 255) * tb / 255;
			color[i] = q;
		}
		p.uv();
	}

	private static void emit(Buf o, FigMesh.Part p, Sink sink) {
		float[] out = o.out, face = o.face, uv = p.uv();
		int[] color = o.color;
		boolean cloth = p.mode == FigMesh.SKIRT;
		for (int q = 0; q < p.quad.length; q += 4) {
			int a0 = p.quad[q], a1 = p.quad[q + 1], a2 = p.quad[q + 2], a3 = p.quad[q + 3];
			// Rückseiten sieht man nie; bei bewegtem Stoff zählt die echte Fläche, nicht die alte Richtung
			if (cloth) {
				if (!front(p, out, a0, a1, a2, a3, o.gui, o.turn)) continue;
			} else if (face[a0] < -.02f && face[a1] < -.02f && face[a2] < -.02f && face[a3] < -.02f) continue;
			else if (Math.min(Math.min(face[a0], face[a1]), Math.min(face[a2], face[a3])) < -.35f && Math.max(Math.max(face[a0], face[a1]), Math.max(face[a2], face[a3])) < .1f) continue;
			for (int k = 0; k < 4; k++) {
				int i = p.quad[q + k];
				sink.vertex(out[i * 3], out[i * 3 + 1], out[i * 3 + 2], !cloth && face[i] < -.35f ? color[a0] | 0xFF000000 : color[i], uv[(q + k) * 2], uv[(q + k) * 2 + 1], p.mat[i] == FigShade.GLOW);
			}
		}
	}

	/** Zeigt die verformte Fläche zum Betrachter? */
	private static boolean front(FigMesh.Part p, float[] v, int a, int b, int c, int d, float gui, float turn) {
		float side = across(p.pos, a * 3, b * 3, c * 3, d * 3, p.nrm[a * 3] + p.nrm[c * 3], p.nrm[a * 3 + 1] + p.nrm[c * 3 + 1], p.nrm[a * 3 + 2] + p.nrm[c * 3 + 2]) < 0 ? -turn : turn;
		a *= 3;
		return across(v, a, b * 3, c * 3, d * 3, gui == 0 ? -v[a] : 0, gui == 0 ? -v[a + 1] : 0, gui == 0 ? -v[a + 2] : gui) * side > 0;
	}

	/** Senkrechte der Fläche, malgenommen mit einer Richtung. */
	private static float across(float[] v, int a, int b, int c, int d, float x, float y, float z) {
		float ux = v[c] - v[a], uy = v[c + 1] - v[a + 1], uz = v[c + 2] - v[a + 2], wx = v[d] - v[b], wy = v[d + 1] - v[b + 1], wz = v[d + 2] - v[b + 2];
		return (uy * wz - uz * wy) * x + (uz * wx - ux * wz) * y + (ux * wy - uy * wx) * z;
	}
}
