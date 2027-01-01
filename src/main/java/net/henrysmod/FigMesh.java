package net.henrysmod;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/** Glattes Modell einer 3D-Figur: fertige Teile aus Punkten und Vierecken. Maße in Pixeln, y nach oben (0 = Boden, 32 = Scheitel), vorne = +z, links = +x. */
public final class FigMesh {
	public static final int HEAD = 0, BODY = 1, ARM = 2, LEG = 3;
	/** Bewegung: fest, mit Gelenk (Ellbogen oder Knie), Umhang, Rock über den Beinen, Schwanz, Flügel, dreht sich. */
	public static final int RIGID = 0, BEND = 1, CAPE = 2, SKIRT = 3, TAIL = 4, WING = 5;

	/** Schulter, Ellbogen, Handfläche, Hüfte, Knie, Hals (linke Seite). */
	public static final float[] SHOULDER = {4.6f, 24.6f, 0}, ELBOW = {5.5f, 19.4f, -.2f}, HAND = {6f, 13.4f, .9f}, HIP = {2f, 16.4f, 0}, KNEE = {2.15f, 9f, .25f}, NECK = {0, 25.9f, -.3f};

	public static final class Part {
		public int bone, mode;
		/** Gespiegelt noch einmal für die rechte Seite. */
		public boolean mirror;
		public float[] pivot = new float[3];
		/** pos x,y,z; nrm x,y,z; col 0xRRGGBB; mat Material; ao und w (Gewicht für die Bewegung) 0..1. */
		public float[] pos, nrm, ao, w;
		public int[] col;
		public byte[] mat;
		/** Vier Punkte je Viereck. */
		public int[] quad;

		private volatile float[] uv;

		public int count() {
			return pos.length / 3;
		}

		/** Lage im Muster-Bild für jede Ecke der Vierecke; das Muster liegt je nach Richtung der Fläche von vorne, der Seite oder oben auf. */
		public float[] uv() {
			if (uv != null) return uv;
			float[] o = new float[quad.length * 2];
			int T = FigShade.TILE;
			for (int q = 0; q < quad.length; q += 4) {
				int a = quad[q], tile = FigShade.tile(mat[a]);
				float nx = Math.abs(nrm[a * 3]), ny = Math.abs(nrm[a * 3 + 1]), nz = Math.abs(nrm[a * 3 + 2]), s = T / FigShade.size(mat[a]);
				int iu = nx > ny && nx > nz ? 2 : 0, iv = ny >= nx && ny >= nz ? 2 : 1;
				float ou = Float.MAX_VALUE, ov = Float.MAX_VALUE;
				for (int k = 0; k < 4; k++) {
					ou = Math.min(ou, pos[quad[q + k] * 3 + iu]);
					ov = Math.min(ov, pos[quad[q + k] * 3 + iv]);
				}
				ou = (float) Math.floor(ou * s / T) * T;
				ov = (float) Math.floor(ov * s / T) * T;
				for (int k = 0; k < 4; k++) {
					int i = quad[q + k] * 3;
					o[(q + k) * 2] = (tile % 4 * 2 * T + Math.max(.5f, Math.min(T * 2 - .5f, pos[i + iu] * s - ou))) / FigShade.AW;
					o[(q + k) * 2 + 1] = (tile / 4 * 2 * T + Math.max(.5f, Math.min(T * 2 - .5f, pos[i + iv] * s - ov))) / FigShade.AH;
				}
			}
			return uv = o;
		}
	}

	/** Drei Feinheiten: 0 = nah, 1 = ein paar Blöcke weg und in kleinen Vorschauen, 2 = weit weg. */
	@SuppressWarnings("unchecked")
	public final List<Part>[] lod = new List[]{new ArrayList<Part>(), new ArrayList<Part>(), new ArrayList<Part>()};
	/** Größe und Höhe vom Kopf für Hüte: {Breite gegenüber dem Minecraft-Kopf, Oberkante}. */
	public float hat = .66f, top = 32;

	public void write(OutputStream to) throws IOException {
		try (DataOutputStream o = new DataOutputStream(new DeflaterOutputStream(to, new java.util.zip.Deflater(9)))) {
			o.writeFloat(hat);
			o.writeFloat(top);
			for (List<Part> l : lod) {
				o.writeByte(l.size());
				for (Part p : l) {
					int n = p.count();
					o.writeByte(p.bone);
					o.writeByte(p.mode);
					o.writeBoolean(p.mirror);
					for (float f : p.pivot) o.writeFloat(f);
					o.writeInt(n);
					o.writeInt(p.quad.length);
					// gleichartige Werte hintereinander und als Unterschied zum vorigen: packt viel besser
					for (int a = 0; a < 3; a++) for (int i = 0, last = 0; i < n; i++) {
						int v = Math.round(p.pos[i * 3 + a] * 400);
						o.writeShort(v - last);
						last = v;
					}
					for (int a = 0; a < 3; a++) for (int i = 0; i < n; i++) o.writeByte(Math.round(p.nrm[i * 3 + a] * 127));
					for (int a = 16; a >= 0; a -= 8) for (int i = 0; i < n; i++) o.writeByte(p.col[i] >> a);
					o.write(p.mat);
					for (int i = 0; i < n; i++) o.writeByte(Math.round(p.ao[i] * 63) * 4);
					if (p.mode != RIGID) for (int i = 0; i < n; i++) o.writeByte(Math.round(p.w[i] * 255));
					for (int a = 0; a < 4; a++) for (int i = a, last = 0; i < p.quad.length; i += 4) {
						o.writeShort(p.quad[i] - last);
						last = p.quad[i];
					}
				}
			}
		}
	}

	public static FigMesh read(InputStream from) throws IOException {
		FigMesh m = new FigMesh();
		try (DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(new InflaterInputStream(from), 1 << 16))) {
			m.hat = in.readFloat();
			m.top = in.readFloat();
			for (List<Part> l : m.lod) {
				int parts = in.readUnsignedByte();
				for (int k = 0; k < parts; k++) {
					Part p = new Part();
					p.bone = in.readByte();
					p.mode = in.readByte();
					p.mirror = in.readBoolean();
					for (int i = 0; i < 3; i++) p.pivot[i] = in.readFloat();
					int n = in.readInt();
					p.quad = new int[in.readInt()];
					p.pos = new float[n * 3];
					p.nrm = new float[n * 3];
					p.col = new int[n];
					p.mat = new byte[n];
					p.ao = new float[n];
					p.w = new float[n];
					for (int a = 0; a < 3; a++) for (int i = 0, v = 0; i < n; i++) p.pos[i * 3 + a] = (v = (short) (v + in.readShort())) / 400f;
					for (int a = 0; a < 3; a++) for (int i = 0; i < n; i++) p.nrm[i * 3 + a] = in.readByte() / 127f;
					for (int a = 16; a >= 0; a -= 8) for (int i = 0; i < n; i++) p.col[i] |= in.readUnsignedByte() << a;
					in.readFully(p.mat);
					for (int i = 0; i < n; i++) p.ao[i] = in.readUnsignedByte() / 252f;
					if (p.mode != RIGID) for (int i = 0; i < n; i++) p.w[i] = in.readUnsignedByte() / 255f;
					for (int a = 0; a < 4; a++) for (int i = a, v = 0; i < p.quad.length; i += 4) p.quad[i] = v = v + in.readShort() & 0xFFFF;
					l.add(p);
					if (p.mirror) l.add(flip(p));
				}
			}
		}
		return m;
	}

	/** Dasselbe Teil für die rechte Seite. */
	private static Part flip(Part p) {
		Part o = new Part();
		o.bone = p.bone;
		o.mode = p.mode;
		o.pivot = new float[]{-p.pivot[0], p.pivot[1], p.pivot[2]};
		o.pos = p.pos.clone();
		o.nrm = p.nrm.clone();
		for (int i = 0; i < o.pos.length; i += 3) {
			o.pos[i] = -o.pos[i];
			o.nrm[i] = -o.nrm[i];
		}
		o.ao = p.ao;
		o.w = p.w;
		o.col = p.col;
		o.mat = p.mat;
		o.quad = new int[p.quad.length];
		for (int i = 0; i < o.quad.length; i += 4) {
			o.quad[i] = p.quad[i];
			o.quad[i + 1] = p.quad[i + 3];
			o.quad[i + 2] = p.quad[i + 2];
			o.quad[i + 3] = p.quad[i + 1];
		}
		return o;
	}
}
