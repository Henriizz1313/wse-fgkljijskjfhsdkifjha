package net.henrysmod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Liest eigene 3D-Modelle: Blockbench (.bbmodel), Bedrock (.geo.json), Block-Modelle (.json), .obj, .glb/.gltf und Minecraft-Skins (.png).
 * Heraus kommen Flächen je Körperteil in den Maßen des Spielers (y nach unten, Füße bei 24, vorne = -z).
 */
public final class OwnModel {
	/** Viereck: 4 Punkte mit Bildpunkten 0..1; tex = Nummer der Textur oder -1. */
	static final class Face {
		String part;
		final float[] p = new float[12], uv = new float[8];
		int tex = -1, color = 0xFFFFFFFF;
	}

	/** Fertiges Modell; pivots = Drehpunkte je Körperteil, leer = bewegt sich nur als Ganzes. */
	record Result(List<Face> faces, List<BufferedImage> textures, Map<String, float[]> pivots) {}

	static final int MAX_FACES = 12_000;
	private static final long MAX_BYTES = 150L * 1024 * 1024;

	private final Map<String, byte[]> files;
	private final List<Face> faces = new ArrayList<>();
	private final List<BufferedImage> textures = new ArrayList<>();
	private final Map<String, float[]> pivots = new HashMap<>();
	private final Map<String, Integer> texIds = new HashMap<>();

	private OwnModel(Map<String, byte[]> files) {
		this.files = files;
	}

	// ============================================================ Dateien
	static boolean isModel(String n) {
		n = n.toLowerCase(Locale.ROOT);
		return n.endsWith(".bbmodel") || n.endsWith(".glb") || n.endsWith(".gltf") || n.endsWith(".obj") || n.endsWith(".json");
	}

	static boolean isSkin(byte[] d) {
		try {
			BufferedImage b = ImageIO.read(new ByteArrayInputStream(d));
			return b != null && b.getWidth() % 64 == 0 && b.getWidth() <= 1024 && (b.getHeight() == b.getWidth() || b.getHeight() * 2 == b.getWidth());
		} catch (Exception e) {
			return false;
		}
	}

	private static String base(String n) {
		return n.substring(Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\')) + 1).toLowerCase(Locale.ROOT);
	}

	/** Datei mit allem, was dazugehört (Texturen daneben oder im ZIP). */
	static Map<String, byte[]> read(Path f) throws IOException {
		Map<String, byte[]> m = new LinkedHashMap<>();
		String n = f.getFileName().toString();
		if (Files.size(f) > MAX_BYTES) throw new IOException("Die Datei ist zu groß (über 150 MB).");
		if (n.toLowerCase(Locale.ROOT).endsWith(".zip")) {
			long sum = 0;
			try (ZipInputStream z = new ZipInputStream(Files.newInputStream(f))) {
				for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
					if (e.isDirectory() || !base(e.getName()).matches(".*\\.(bbmodel|glb|gltf|obj|json|mtl|bin|png|jpe?g|bmp)")) continue;
					byte[] d = z.readNBytes((int) (MAX_BYTES - sum) + 1);
					if ((sum += d.length) > MAX_BYTES) throw new IOException("Das ZIP ist entpackt zu groß.");
					m.putIfAbsent(base(e.getName()), d);
				}
			}
			return m;
		}
		byte[] d = Files.readAllBytes(f);
		m.put(base(n), d);
		String l = n.toLowerCase(Locale.ROOT);
		if (l.endsWith(".png") || l.endsWith(".bbmodel") || l.endsWith(".glb") || f.toAbsolutePath().getParent() == null) return m;
		// nur Dateien, die das Modell selbst beim Namen nennt, oder ein Bild mit demselben Namen
		String text = new String(d, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT), stem = l.replaceAll("(\\.geo)?\\.[^.]*$", "");
		for (int round = 0; round < 2; round++) {
			String now = text;
			try (var st = Files.list(f.toAbsolutePath().getParent())) {
				for (Path q : st.limit(3000).toList()) {
					String k = base(q.getFileName().toString()), ks = k.replaceAll("\\.[^.]*$", "");
					if (m.containsKey(k) || !k.matches(".*\\.(mtl|bin|png|jpe?g|bmp)") || !ks.equals(stem) && !now.contains(k) && !(l.endsWith(".json") && now.contains("/" + ks + "\""))) continue;
					if (Files.size(q) > MAX_BYTES) continue;
					byte[] b = Files.readAllBytes(q);
					m.put(k, b);
					if (k.endsWith(".mtl")) text += new String(b, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
				}
			}
		}
		return m;
	}

	static Result load(Map<String, byte[]> files) throws IOException {
		OwnModel o = new OwnModel(files);
		String pick = null;
		for (String ext : new String[]{".bbmodel", ".glb", ".gltf", ".obj", ".json"}) {
			for (String k : files.keySet()) if (pick == null && k.endsWith(ext) && !k.equals("pack.json")) pick = k;
		}
		float scale = 0;
		if (pick == null) {
			byte[] png = files.entrySet().stream().filter(e -> e.getKey().endsWith(".png") && isSkin(e.getValue())).map(Map.Entry::getValue).findFirst().orElse(null);
			if (png == null) throw new IOException("Darin ist kein 3D-Modell.");
			o.skin(png);
			scale = 1;
		} else if (pick.endsWith(".bbmodel")) o.blockbench(json(files.get(pick)));
		else if (pick.endsWith(".glb") || pick.endsWith(".gltf")) o.gltf(files.get(pick), pick.endsWith(".glb"));
		else if (pick.endsWith(".obj")) o.obj(new String(files.get(pick), StandardCharsets.UTF_8));
		else {
			JsonObject j = json(files.get(pick));
			if (j.has("minecraft:geometry") || j.keySet().stream().anyMatch(k -> k.startsWith("geometry."))) o.bedrock(j, pick);
			else if (j.has("elements")) o.block(j, pick);
			else throw new IOException("Diese JSON-Datei ist kein 3D-Modell.");
		}
		if (o.faces.isEmpty()) throw new IOException("Das Modell ist leer.");
		for (Face f : o.faces) for (float v : f.p) if (!Float.isFinite(v)) throw new IOException("Das Modell ist kaputt.");
		o.fit(scale);
		return new Result(o.faces.size() > MAX_FACES ? simplify(o.faces) : o.faces, o.textures, o.pivots);
	}

	private static JsonObject json(byte[] d) throws IOException {
		try {
			String s = new String(d, StandardCharsets.UTF_8);
			return JsonParser.parseString(s.startsWith("\uFEFF") ? s.substring(1) : s).getAsJsonObject();
		} catch (RuntimeException e) {
			throw new IOException("Die Datei ist kaputt.");
		}
	}

	// ============================================================ Texturen
	private int texture(String key, byte[] d) {
		Integer id = texIds.get(key);
		if (id != null) return id;
		int r = -1;
		try {
			BufferedImage b = d == null ? null : ImageIO.read(new ByteArrayInputStream(d));
			if (b != null) {
				if (b.getWidth() > 2048 || b.getHeight() > 2048) {
					double s = 2048.0 / Math.max(b.getWidth(), b.getHeight());
					BufferedImage k = new BufferedImage(Math.max(1, (int) (b.getWidth() * s)), Math.max(1, (int) (b.getHeight() * s)), BufferedImage.TYPE_INT_ARGB);
					var g = k.createGraphics();
					g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
					g.drawImage(b, 0, 0, k.getWidth(), k.getHeight(), null);
					g.dispose();
					b = k;
				}
				textures.add(b);
				r = textures.size() - 1;
			}
		} catch (Exception ignored) {
			// ohne Bild bleibt die Fläche einfarbig
		}
		texIds.put(key, r);
		return r;
	}

	private int file(String name) {
		if (name == null) return -1;
		String n = base(name.trim());
		byte[] d = files.get(n);
		if (d == null) d = files.get(n + ".png");
		return texture(n, d);
	}

	/** Irgendein passendes Bild: gleicher Name oder das einzige, das dabei ist. */
	private int anyImage(String model) {
		String stem = model.replaceAll("(\\.geo)?\\.[^.]*$", "");
		if (files.containsKey(stem + ".png")) return file(stem + ".png");
		return files.keySet().stream().filter(k -> k.matches(".*\\.(png|jpe?g)")).findFirst().map(this::file).orElse(-1);
	}

	// ============================================================ Körperteile erkennen
	/** Name eines Knochens → Körperteil, null = sagt nichts aus. */
	static String part(String name) {
		if (name == null) return null;
		String n = name.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
		boolean l = n.contains("left") || n.contains("links") || n.matches("(.*[^a-z])?l([^a-z].*)?") || n.matches("l(arm|leg|hand|foot).*"),
			r = n.contains("right") || n.contains("rechts") || n.matches("(.*[^a-z])?r([^a-z].*)?") || n.matches("r(arm|leg|hand|foot).*");
		if (n.matches(".*(head|kopf|hair|face|eye|jaw|helmet|hat($|[^a-z])).*")) return "head";
		String s = l && !r ? "l" : r && !l ? "r" : "?";
		if (n.matches(".*(leg|thigh|calf|foot|toe|shin|knee|bein|shoe|boot).*")) return s + "leg";
		if (n.matches(".*(forearm|upperarm|(^|[^a-z])arm|[lr]arm|hand|finger|thumb|wrist|elbow|sleeve).*")) return s + "arm";
		if (n.matches(".*(body|torso|chest|spine|hips|pelvis|waist|root|neck|clavicle|shoulder|tail|cape).*")) return "body";
		return null;
	}

	private Face face(String part, int tex) {
		Face f = new Face();
		f.part = part == null ? "body" : part;
		f.tex = tex;
		faces.add(f);
		return f;
	}

	/** Punkt aus der normalen Welt (y oben, rechte Hand bei +x) in Spieler-Maße. */
	private static void put(Face f, int i, Vector3f v) {
		f.p[i * 3] = -v.x;
		f.p[i * 3 + 1] = 24 - v.y;
		f.p[i * 3 + 2] = v.z;
	}

	// ============================================================ Würfel (Blockbench, Bedrock, Block-Modelle)
	private static final String[] SIDES = {"north", "south", "east", "west", "up", "down"};
	/** Ecken je Seite: oben links, oben rechts, unten rechts, unten links; Bits = x, y, z am großen Ende. */
	private static final int[][] CORNERS = {{3, 2, 0, 1}, {6, 7, 5, 4}, {7, 3, 1, 5}, {2, 6, 4, 0}, {2, 3, 7, 6}, {4, 5, 1, 0}};

	private void cube(String part, Matrix4f m, float[] a, float[] b, int side, float[] uv, int turn, int tex, float tw, float th) {
		if (uv == null) return;
		Face f = face(part, tex);
		float[][] c = {{uv[0], uv[1]}, {uv[2], uv[1]}, {uv[2], uv[3]}, {uv[0], uv[3]}};
		for (int i = 0; i < 4; i++) {
			int k = CORNERS[side][i];
			put(f, i, m.transformPosition(new Vector3f((k & 1) != 0 ? b[0] : a[0], (k & 2) != 0 ? b[1] : a[1], (k & 4) != 0 ? b[2] : a[2])));
			float[] q = c[Math.floorMod(i - turn, 4)];
			f.uv[i * 2] = q[0] / tw;
			f.uv[i * 2 + 1] = q[1] / th;
		}
	}

	private static float[] nums(JsonElement e, float... def) {
		if (e == null || !e.isJsonArray()) return def;
		JsonArray a = e.getAsJsonArray();
		float[] r = new float[Math.max(a.size(), def.length)];
		for (int i = 0; i < r.length; i++) {
			try {
				r[i] = i < a.size() ? a.get(i).getAsFloat() : def[i];
			} catch (RuntimeException x) {
				r[i] = i < def.length ? def[i] : 0;
			}
		}
		return r;
	}

	private static float num(JsonObject o, String k, float d) {
		try {
			return o.has(k) ? o.get(k).getAsFloat() : d;
		} catch (RuntimeException e) {
			return d;
		}
	}

	private static String str(JsonObject o, String k) {
		return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
	}

	/** Drehung um einen Punkt in Grad, Reihenfolge wie in Blockbench. */
	private static Matrix4f turn(Matrix4f m, float[] o, float[] r) {
		Matrix4f q = new Matrix4f(m);
		if (r[0] == 0 && r[1] == 0 && r[2] == 0) return q;
		return q.translate(o[0], o[1], o[2]).rotateZ((float) Math.toRadians(r[2])).rotateY((float) Math.toRadians(r[1])).rotateX((float) Math.toRadians(r[0])).translate(-o[0], -o[1], -o[2]);
	}

	private void pivot(String part, float[] o, Matrix4f m) {
		if (part == null || part.startsWith("?") || pivots.containsKey(part)) return;
		Vector3f v = m.transformPosition(new Vector3f(o[0], o[1], o[2]));
		pivots.put(part, new float[]{-v.x, 24 - v.y, v.z});
	}

	private void blockbench(JsonObject j) throws IOException {
		JsonObject res = j.has("resolution") ? j.getAsJsonObject("resolution") : new JsonObject();
		float rw = num(res, "width", 16), rh = num(res, "height", 16);
		List<Integer> tex = new ArrayList<>();
		List<float[]> size = new ArrayList<>();
		if (j.has("textures")) for (JsonElement e : j.getAsJsonArray("textures")) {
			JsonObject t = e.getAsJsonObject();
			String src = str(t, "source");
			int at = src.indexOf("base64,");
			tex.add(at > 0 ? texture("bb" + tex.size(), Base64.getMimeDecoder().decode(src.substring(at + 7))) : file(str(t, "name")));
			size.add(new float[]{num(t, "uv_width", 0) > 0 ? num(t, "uv_width", rw) : rw, num(t, "uv_height", 0) > 0 ? num(t, "uv_height", rh) : rh});
		}
		Map<String, JsonObject> el = new LinkedHashMap<>(), groups = new HashMap<>();
		for (JsonElement e : j.getAsJsonArray("elements")) el.put(str(e.getAsJsonObject(), "uuid"), e.getAsJsonObject());
		// neuere Blockbench-Dateien führen die Gruppen getrennt
		if (j.has("groups")) for (JsonElement e : j.getAsJsonArray("groups")) if (e.isJsonObject()) groups.put(str(e.getAsJsonObject(), "uuid"), e.getAsJsonObject());
		if (j.has("outliner")) outline(j.getAsJsonArray("outliner"), null, new Matrix4f(), el, groups, tex, size, 0);
		for (JsonObject e : new ArrayList<>(el.values())) element(e, part(str(e, "name")), new Matrix4f(), tex, size);
	}

	private void outline(JsonArray a, String part, Matrix4f m, Map<String, JsonObject> el, Map<String, JsonObject> groups, List<Integer> tex, List<float[]> size, int depth) {
		if (depth > 60) return;
		for (JsonElement e : a) {
			if (e.isJsonPrimitive()) {
				JsonObject o = el.remove(e.getAsString());
				if (o != null) element(o, part != null ? part : part(str(o, "name")), m, tex, size);
			} else if (e.isJsonObject()) {
				JsonObject g = e.getAsJsonObject(), info = groups.getOrDefault(str(g, "uuid"), g);
				String p = part(str(info, "name"));
				float[] o = nums(info.get("origin"), 0, 0, 0);
				// Ärmel und Hände gehören zu dem Teil, an dem sie hängen
				String use = part != null && !part.equals("body") ? part : p != null ? p : part;
				if (p != null) pivot(use, o, m);
				if (g.has("children")) outline(g.getAsJsonArray("children"), use, turn(m, o, nums(info.get("rotation"), 0, 0, 0)), el, groups, tex, size, depth + 1);
			}
		}
	}

	private void element(JsonObject e, String part, Matrix4f m, List<Integer> tex, List<float[]> size) {
		if (e.has("visibility") && !e.get("visibility").getAsBoolean() || e.has("export") && !e.get("export").getAsBoolean() || !e.has("faces")) return;
		float[] o = nums(e.get("origin"), 0, 0, 0);
		Matrix4f q = turn(m, o, nums(e.get("rotation"), 0, 0, 0));
		JsonObject fs = e.getAsJsonObject("faces");
		if (str(e, "type").equals("mesh")) {
			q = new Matrix4f(q).translate(o[0], o[1], o[2]);
			JsonObject vs = e.getAsJsonObject("vertices");
			for (var en : fs.entrySet()) {
				JsonObject f = en.getValue().getAsJsonObject();
				JsonObject uv = f.has("uv") ? f.getAsJsonObject("uv") : new JsonObject();
				int t = index(f, tex);
				float[] sz = t >= 0 ? size.get(t) : new float[]{16, 16};
				List<float[]> pts = new ArrayList<>();
				for (JsonElement v : f.getAsJsonArray("vertices")) {
					float[] a = nums(vs.get(v.getAsString()), 0, 0, 0), c = nums(uv.get(v.getAsString()), 0, 0);
					pts.add(new float[]{a[0], a[1], a[2], c[0] / sz[0], c[1] / sz[1]});
				}
				if (pts.size() < 3) continue;
				if (pts.size() == 4) order(pts);
				Face out = face(part, t < 0 ? -1 : tex.get(t));
				for (int i = 0; i < 4; i++) {
					float[] a = pts.get(Math.min(i, pts.size() - 1));
					put(out, i, q.transformPosition(new Vector3f(a[0], a[1], a[2])));
					out.uv[i * 2] = a[3];
					out.uv[i * 2 + 1] = a[4];
				}
			}
			return;
		}
		if (!e.has("from") || !e.has("to")) return;
		float[] a = nums(e.get("from"), 0, 0, 0), b = nums(e.get("to"), 0, 0, 0);
		float in = num(e, "inflate", 0);
		for (int i = 0; i < 3; i++) {
			a[i] -= in;
			b[i] += in;
		}
		for (int s = 0; s < 6; s++) if (fs.has(SIDES[s])) {
			JsonObject f = fs.getAsJsonObject(SIDES[s]);
			int t = index(f, tex);
			// Seiten ohne Textur sind in Blockbench unsichtbar
			if (t < 0 && !tex.isEmpty()) continue;
			float[] sz = t >= 0 ? size.get(t) : new float[]{16, 16};
			cube(part, q, a, b, s, nums(f.get("uv"), 0, 0, 16, 16), Math.round(num(f, "rotation", 0) / 90), t < 0 ? -1 : tex.get(t), sz[0], sz[1]);
		}
	}

	private static int index(JsonObject f, List<Integer> tex) {
		if (!f.has("texture") || !f.get("texture").isJsonPrimitive()) return -1;
		try {
			int i = f.get("texture").getAsInt();
			return i >= 0 && i < tex.size() ? i : -1;
		} catch (RuntimeException e) {
			return -1;
		}
	}

	/** Vier Punkte rundherum sortieren, damit das Viereck nicht verdreht ist. */
	private static void order(List<float[]> p) {
		Vector3f c = new Vector3f();
		for (float[] a : p) c.add(a[0] / 4, a[1] / 4, a[2] / 4);
		Vector3f u = new Vector3f(p.get(0)[0], p.get(0)[1], p.get(0)[2]).sub(c), n = new Vector3f();
		for (int i = 1; i < 4 && n.lengthSquared() < 1e-8f; i++) n = new Vector3f(u).cross(new Vector3f(p.get(i)[0], p.get(i)[1], p.get(i)[2]).sub(c));
		if (n.lengthSquared() < 1e-8f) return;
		Vector3f w = new Vector3f(n).normalize().cross(u);
		p.sort(java.util.Comparator.comparingDouble(a -> {
			Vector3f d = new Vector3f(a[0], a[1], a[2]).sub(c);
			return Math.atan2(d.dot(w), d.dot(u));
		}));
	}

	private void bedrock(JsonObject j, String name) throws IOException {
		JsonObject g = null;
		float tw = 64, th = 64;
		if (j.has("minecraft:geometry")) {
			g = j.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
			JsonObject d = g.has("description") ? g.getAsJsonObject("description") : new JsonObject();
			tw = num(d, "texture_width", 64);
			th = num(d, "texture_height", 64);
		} else for (String k : j.keySet()) if (g == null && k.startsWith("geometry.")) {
			g = j.getAsJsonObject(k);
			tw = num(g, "texturewidth", 64);
			th = num(g, "textureheight", 64);
		}
		if (g == null || !g.has("bones")) throw new IOException("Das Modell ist leer.");
		int tex = anyImage(name);
		Map<String, JsonObject> bones = new LinkedHashMap<>();
		for (JsonElement e : g.getAsJsonArray("bones")) bones.put(str(e.getAsJsonObject(), "name").toLowerCase(Locale.ROOT), e.getAsJsonObject());
		for (JsonObject b : bones.values()) {
			// Kette der Eltern: von oben nach unten drehen
			List<JsonObject> chain = new ArrayList<>();
			for (JsonObject k = b; k != null && chain.size() < 60; k = bones.get(str(k, "parent").toLowerCase(Locale.ROOT))) chain.add(0, k);
			Matrix4f m = new Matrix4f();
			String part = null;
			for (JsonObject k : chain) {
				float[] o = nums(k.get("pivot"), 0, 0, 0), r = nums(k.get("rotation"), 0, 0, 0);
				o[0] = -o[0];
				String p = part(str(k, "name"));
				if (part == null || part.equals("body")) part = p != null ? p : part;
				if (p != null) pivot(part, o, m);
				m = turn(m, o, new float[]{-r[0], -r[1], r[2]});
			}
			if (!b.has("cubes")) continue;
			boolean bm = b.has("mirror") && b.get("mirror").getAsBoolean();
			for (JsonElement ce : b.getAsJsonArray("cubes")) {
				JsonObject c = ce.getAsJsonObject();
				float[] o = nums(c.get("origin"), 0, 0, 0), s = nums(c.get("size"), 0, 0, 0), pv = nums(c.get("pivot"), 0, 0, 0), r = nums(c.get("rotation"), 0, 0, 0);
				float in = num(c, "inflate", num(b, "inflate", 0));
				float[] a = {-o[0] - s[0] - in, o[1] - in, o[2] - in}, e = {-o[0] + in, o[1] + s[1] + in, o[2] + s[2] + in};
				Matrix4f q = turn(m, new float[]{-pv[0], pv[1], pv[2]}, new float[]{-r[0], -r[1], r[2]});
				JsonElement uv = c.get("uv");
				boolean mir = c.has("mirror") ? c.get("mirror").getAsBoolean() : bm;
				for (int k = 0; k < 6; k++) {
					float[] t;
					if (uv != null && uv.isJsonObject()) {
						if (!uv.getAsJsonObject().has(SIDES[k])) continue;
						JsonObject f = uv.getAsJsonObject().getAsJsonObject(SIDES[k]);
						float[] p = nums(f.get("uv"), 0, 0), z = nums(f.get("uv_size"), s[0], s[1]);
						t = k < 4 ? new float[]{p[0], p[1], p[0] + z[0], p[1] + z[1]} : new float[]{p[0] + z[0], p[1] + z[1], p[0], p[1]};
					} else {
						float[] p = nums(uv, 0, 0);
						t = boxUv(k, p[0], p[1], (float) Math.floor(s[0]), (float) Math.floor(s[1]), (float) Math.floor(s[2]), mir);
					}
					cube(part, q, a, e, k, t, 0, tex, tw, th);
				}
			}
		}
	}

	/** Aufgeklappter Würfel wie bei Minecraft-Skins. */
	private static float[] boxUv(int side, float u, float v, float w, float h, float d, boolean mirror) {
		if (mirror && (side == 2 || side == 3)) side = 5 - side;
		float[] t = switch (side) {
			case 0 -> new float[]{u + d, v + d, u + d + w, v + d + h};
			case 1 -> new float[]{u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h};
			case 2 -> new float[]{u, v + d, u + d, v + d + h};
			case 3 -> new float[]{u + d + w, v + d, u + 2 * d + w, v + d + h};
			case 4 -> new float[]{u + d + w, v + d, u + d, v};
			default -> new float[]{u + d + 2 * w, v, u + d + w, v + d};
		};
		return mirror ? new float[]{t[2], t[1], t[0], t[3]} : t;
	}

	private void block(JsonObject j, String name) {
		JsonObject tx = j.has("textures") ? j.getAsJsonObject("textures") : new JsonObject();
		float[] sz = nums(j.get("texture_size"), 16, 16);
		for (JsonElement ee : j.getAsJsonArray("elements")) {
			JsonObject e = ee.getAsJsonObject();
			if (!e.has("faces")) continue;
			Matrix4f m = new Matrix4f();
			if (e.has("rotation") && e.get("rotation").isJsonObject()) {
				JsonObject r = e.getAsJsonObject("rotation");
				float an = num(r, "angle", 0);
				String ax = str(r, "axis");
				m = turn(m, nums(r.get("origin"), 8, 8, 8), new float[]{ax.equals("x") ? an : num(r, "x", 0), ax.equals("y") ? an : num(r, "y", 0), ax.equals("z") ? an : num(r, "z", 0)});
			}
			JsonObject fs = e.getAsJsonObject("faces");
			for (int s = 0; s < 6; s++) if (fs.has(SIDES[s])) {
				JsonObject f = fs.getAsJsonObject(SIDES[s]);
				String t = str(f, "texture");
				for (int i = 0; i < 10 && t.startsWith("#"); i++) t = str(tx, t.substring(1));
				int id = t.isEmpty() ? -1 : file(t);
				// Bilddaten sind immer 16 breit gerechnet, egal wie groß das Bild ist
				cube(part(str(e, "name")), m, nums(e.get("from"), 0, 0, 0), nums(e.get("to"), 16, 16, 16), s, nums(f.get("uv"), 0, 0, 16, 16), Math.round(num(f, "rotation", 0) / 90), id < 0 ? anyImage(name) : id, 16, 16);
			}
		}
	}

	// ============================================================ OBJ
	private void obj(String text) {
		List<float[]> v = new ArrayList<>(), vt = new ArrayList<>();
		Map<String, int[]> mats = new HashMap<>();
		int[] mat = {-1, 0xFFFFFFFF};
		String part = null;
		for (String raw : text.split("\\R")) {
			String line = raw.trim();
			int sp = line.indexOf(' ');
			if (sp < 0 || line.startsWith("#")) continue;
			String k = line.substring(0, sp), rest = line.substring(sp + 1).trim();
			switch (k) {
				case "v" -> v.add(floats(rest));
				case "vt" -> vt.add(floats(rest));
				case "o", "g" -> part = part(rest);
				case "mtllib" -> mtl(files.get(base(rest)), mats);
				case "usemtl" -> mat = mats.getOrDefault(rest, new int[]{anyTex(), 0xFFFFFFFF});
				case "f" -> {
					String[] c = rest.split("\\s+");
					for (int i = 1; i + 1 < c.length; i += c.length == 4 ? 2 : 1) {
						int[] use = c.length == 4 ? new int[]{0, 1, 2, 3} : new int[]{0, i, i + 1, i + 1};
						Face f = new Face();
						f.part = part == null ? "body" : part;
						f.tex = mat[0];
						f.color = mat[1];
						boolean ok = true;
						for (int n = 0; n < 4; n++) {
							String[] q = c[use[n]].split("/");
							int a = at(q[0], v.size()), t = q.length > 1 && !q[1].isEmpty() ? at(q[1], vt.size()) : -1;
							if (a < 0 || a >= v.size() || v.get(a).length < 3) {
								ok = false;
								break;
							}
							float[] p = v.get(a);
							// die meisten Programme schauen nach +z
							put(f, n, new Vector3f(-p[0], p[1], -p[2]));
							if (p.length >= 6 && mat[0] < 0 && n == 0) f.color = rgb(p[3], p[4], p[5]);
							if (t >= 0 && t < vt.size() && vt.get(t).length > 1) {
								f.uv[n * 2] = vt.get(t)[0];
								f.uv[n * 2 + 1] = 1 - vt.get(t)[1];
							}
						}
						if (ok) faces.add(f);
					}
				}
				default -> {
				}
			}
		}
		if (mats.isEmpty() && anyTex() >= 0) for (Face f : faces) f.tex = anyTex();
	}

	private int anyTex() {
		return anyImage("?");
	}

	private static int at(String s, int n) {
		try {
			int i = Integer.parseInt(s);
			return i < 0 ? n + i : i - 1;
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	private static float[] floats(String s) {
		String[] p = s.split("\\s+");
		float[] r = new float[p.length];
		for (int i = 0; i < r.length; i++) try {
			r[i] = Float.parseFloat(p[i]);
		} catch (NumberFormatException e) {
			r[i] = 0;
		}
		return r;
	}

	private static int rgb(float r, float g, float b) {
		return 0xFF000000 | c8(r) << 16 | c8(g) << 8 | c8(b);
	}

	private static int c8(float f) {
		return Math.max(0, Math.min(255, Math.round(f * 255)));
	}

	private void mtl(byte[] d, Map<String, int[]> out) {
		if (d == null) return;
		int[] cur = null;
		for (String raw : new String(d, StandardCharsets.UTF_8).split("\\R")) {
			String l = raw.trim();
			if (l.startsWith("newmtl ")) out.put(l.substring(7).trim(), cur = new int[]{-1, 0xFFFFFFFF});
			else if (cur != null && l.startsWith("Kd ")) {
				float[] c = floats(l.substring(3).trim());
				if (c.length >= 3 && cur[0] < 0) cur[1] = rgb(c[0], c[1], c[2]);
			} else if (cur != null && l.startsWith("map_Kd ")) {
				String[] n = l.substring(7).trim().split("[/\\\\]");
				int t = file(n[n.length - 1]);
				if (t < 0) t = file(l.substring(l.lastIndexOf(' ') + 1));
				if (t >= 0) {
					cur[0] = t;
					cur[1] = 0xFFFFFFFF;
				}
			}
		}
	}

	// ============================================================ glTF / GLB
	private JsonObject gl;
	private byte[][] bufs;

	private void gltf(byte[] d, boolean glb) throws IOException {
		byte[] bin = null;
		if (glb) {
			ByteBuffer b = ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN);
			if (d.length < 20 || b.getInt(0) != 0x46546C67) throw new IOException("Die GLB-Datei ist kaputt.");
			for (int o = 12; o + 8 <= d.length; ) {
				int len = b.getInt(o), type = b.getInt(o + 4);
				if (len < 0 || o + 8 + (long) len > d.length) break;
				byte[] c = Arrays.copyOfRange(d, o + 8, o + 8 + len);
				if (type == 0x4E4F534A) gl = json(c);
				else if (type == 0x004E4942 && bin == null) bin = c;
				o += 8 + len;
			}
		} else gl = json(d);
		if (gl == null) throw new IOException("Die GLB-Datei ist kaputt.");
		if (gl.has("extensionsRequired") && gl.get("extensionsRequired").toString().matches(".*(draco|meshopt).*"))
			throw new IOException("Dieses Modell ist gepackt (Draco). Bitte ohne Kompression speichern.");
		JsonArray bs = arr("buffers");
		bufs = new byte[bs.size()][];
		for (int i = 0; i < bufs.length; i++) {
			String u = str(bs.get(i).getAsJsonObject(), "uri");
			bufs[i] = u.isEmpty() ? bin : data(u);
			if (bufs[i] == null) throw new IOException("Zum Modell fehlt die Datei " + u + ". Am besten alles zusammen als ZIP reinziehen.");
		}
		JsonArray nodes = arr("nodes");
		int n = nodes.size();
		int[] parent = new int[n];
		Arrays.fill(parent, -1);
		for (int i = 0; i < n; i++) if (node(i).has("children")) for (JsonElement c : node(i).getAsJsonArray("children")) if (c.getAsInt() < n) parent[c.getAsInt()] = i;
		Matrix4f[] world = new Matrix4f[n];
		for (int i = 0; i < n; i++) world(i, parent, world, 0);
		boolean[] used = new boolean[n];
		JsonArray sc = arr("scenes");
		if (sc.isEmpty()) Arrays.fill(used, true);
		else {
			JsonObject s = sc.get(Math.min(sc.size() - 1, Math.max(0, (int) num(gl, "scene", 0)))).getAsJsonObject();
			if (s.has("nodes")) for (JsonElement e : s.getAsJsonArray("nodes")) mark(e.getAsInt(), used);
		}
		for (int i = 0; i < n; i++) if (used[i] && node(i).has("mesh")) mesh(i, parent, world);
	}

	private JsonObject node(int i) {
		return gl.getAsJsonArray("nodes").get(i).getAsJsonObject();
	}

	private void mark(int i, boolean[] used) {
		if (i < 0 || i >= used.length || used[i]) return;
		used[i] = true;
		if (node(i).has("children")) for (JsonElement c : node(i).getAsJsonArray("children")) mark(c.getAsInt(), used);
	}

	private JsonArray arr(String k) {
		return gl.has(k) ? gl.getAsJsonArray(k) : new JsonArray();
	}

	private byte[] data(String uri) {
		int b = uri.indexOf("base64,");
		return uri.startsWith("data:") && b > 0 ? Base64.getMimeDecoder().decode(uri.substring(b + 7)) : files.get(base(java.net.URLDecoder.decode(uri.replace("+", "%2B"), StandardCharsets.UTF_8)));
	}

	private Matrix4f world(int i, int[] parent, Matrix4f[] w, int depth) {
		if (w[i] != null) return w[i];
		JsonObject o = node(i);
		Matrix4f m = new Matrix4f();
		if (o.has("matrix")) m.set(nums(o.get("matrix")));
		else {
			float[] t = nums(o.get("translation"), 0, 0, 0), r = nums(o.get("rotation"), 0, 0, 0, 1), s = nums(o.get("scale"), 1, 1, 1);
			m.translationRotateScale(new Vector3f(t[0], t[1], t[2]), new Quaternionf(r[0], r[1], r[2], r[3]), new Vector3f(s[0], s[1], s[2]));
		}
		if (parent[i] >= 0 && depth < 200) m = new Matrix4f(world(parent[i], parent, w, depth + 1)).mul(m);
		return w[i] = m;
	}

	/** Zahlen einer Tabelle, je Eintrag so viele wie der Typ hat. */
	private float[] read(int acc, int want) throws IOException {
		JsonObject a = arr("accessors").get(acc).getAsJsonObject();
		int count = (int) num(a, "count", 0), type = (int) num(a, "componentType", 5126);
		int have = switch (str(a, "type")) {
			case "VEC2" -> 2;
			case "VEC3" -> 3;
			case "VEC4" -> 4;
			case "MAT4" -> 16;
			default -> 1;
		};
		if (count < 0 || count > 6_000_000) throw new IOException("Das Modell hat zu viele Punkte.");
		float[] out = new float[count * want];
		if (!a.has("bufferView")) return out;
		JsonObject v = arr("bufferViews").get(a.get("bufferView").getAsInt()).getAsJsonObject();
		int size = type == 5120 || type == 5121 ? 1 : type == 5122 || type == 5123 ? 2 : 4;
		int stride = (int) num(v, "byteStride", 0), off = (int) num(v, "byteOffset", 0) + (int) num(a, "byteOffset", 0);
		if (stride == 0) stride = size * have;
		boolean norm = a.has("normalized") && a.get("normalized").getAsBoolean();
		ByteBuffer b = ByteBuffer.wrap(bufs[(int) num(v, "buffer", 0)]).order(ByteOrder.LITTLE_ENDIAN);
		for (int i = 0; i < count; i++) for (int k = 0; k < want; k++) {
			if (k >= have) {
				out[i * want + k] = 1;
				continue;
			}
			int o = off + i * stride + k * size;
			out[i * want + k] = switch (type) {
				case 5120 -> norm ? Math.max(-1, b.get(o) / 127f) : b.get(o);
				case 5121 -> (b.get(o) & 255) / (norm ? 255f : 1);
				case 5122 -> norm ? Math.max(-1, b.getShort(o) / 32767f) : b.getShort(o);
				case 5123 -> (b.getShort(o) & 65535) / (norm ? 65535f : 1);
				case 5125 -> b.getInt(o) & 0xFFFFFFFFL;
				default -> b.getFloat(o);
			};
		}
		return out;
	}

	private String partOf(int node, int[] parent) {
		String body = null;
		for (int i = node, g = 0; i >= 0 && g < 200; i = parent[i], g++) {
			String p = part(str(node(i), "name"));
			if (p != null && !p.equals("body")) return p;
			if (p != null) body = p;
		}
		return body;
	}

	private void mesh(int node, int[] parent, Matrix4f[] world) throws IOException {
		JsonObject no = node(node), me = arr("meshes").get(no.get("mesh").getAsInt()).getAsJsonObject();
		Matrix4f[] joints = null;
		String[] jp = null;
		if (no.has("skin")) {
			JsonObject sk = arr("skins").get(no.get("skin").getAsInt()).getAsJsonObject();
			JsonArray js = sk.getAsJsonArray("joints");
			float[] inv = sk.has("inverseBindMatrices") ? read(sk.get("inverseBindMatrices").getAsInt(), 16) : null;
			joints = new Matrix4f[js.size()];
			jp = new String[js.size()];
			for (int i = 0; i < joints.length; i++) {
				int j = js.get(i).getAsInt();
				joints[i] = new Matrix4f(world[j]);
				if (inv != null) joints[i].mul(new Matrix4f().set(Arrays.copyOfRange(inv, i * 16, i * 16 + 16)));
				jp[i] = partOf(j, parent);
			}
			for (int i = 0; i < joints.length; i++) {
				int j = js.get(i).getAsInt();
				String up = parent[j] < 0 ? null : partOf(parent[j], parent);
				if (jp[i] != null && !jp[i].equals(up)) pivot(jp[i], flip(world[j].getTranslation(new Vector3f())), new Matrix4f());
			}
		}
		String own = partOf(node, parent);
		if (own == null) own = part(str(me, "name"));
		for (JsonElement pe : me.getAsJsonArray("primitives")) {
			JsonObject pr = pe.getAsJsonObject(), at = pr.getAsJsonObject("attributes");
			int mode = (int) num(pr, "mode", 4);
			if (mode < 4 || !at.has("POSITION")) continue;
			float[] pos = read(at.get("POSITION").getAsInt(), 3), uv = at.has("TEXCOORD_0") ? read(at.get("TEXCOORD_0").getAsInt(), 2) : null;
			float[] vc = at.has("COLOR_0") ? read(at.get("COLOR_0").getAsInt(), 4) : null;
			float[] jo = joints != null && at.has("JOINTS_0") ? read(at.get("JOINTS_0").getAsInt(), 4) : null, we = jo != null && at.has("WEIGHTS_0") ? read(at.get("WEIGHTS_0").getAsInt(), 4) : null;
			int cnt = pos.length / 3;
			String[] vp = new String[cnt];
			for (int i = 0; i < cnt; i++) {
				Vector3f v = new Vector3f(pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2]);
				vp[i] = own;
				if (we != null) {
					Vector3f s = new Vector3f();
					float sum = 0, top = 0;
					for (int k = 0; k < 4; k++) {
						float w = we[i * 4 + k];
						int j = (int) jo[i * 4 + k];
						if (w <= 0 || j < 0 || j >= joints.length) continue;
						s.add(joints[j].transformPosition(new Vector3f(v)).mul(w));
						sum += w;
						if (w > top) {
							top = w;
							vp[i] = jp[j];
						}
					}
					if (sum > 0) v = s.div(sum);
				} else v = world[node].transformPosition(v);
				float[] q = flip(v);
				System.arraycopy(q, 0, pos, i * 3, 3);
			}
			int tex = -1, color = 0xFFFFFFFF;
			if (pr.has("material")) {
				JsonObject ma = arr("materials").get(pr.get("material").getAsInt()).getAsJsonObject();
				JsonObject b = ma.has("pbrMetallicRoughness") ? ma.getAsJsonObject("pbrMetallicRoughness") : new JsonObject();
				JsonObject sg = ma.has("extensions") && ma.getAsJsonObject("extensions").has("KHR_materials_pbrSpecularGlossiness") ? ma.getAsJsonObject("extensions").getAsJsonObject("KHR_materials_pbrSpecularGlossiness") : null;
				float[] c = nums(sg != null ? sg.get("diffuseFactor") : b.get("baseColorFactor"), 1, 1, 1, 1);
				JsonElement t = sg != null && sg.has("diffuseTexture") ? sg.get("diffuseTexture") : b.has("baseColorTexture") ? b.get("baseColorTexture") : ma.get("emissiveTexture");
				if (t != null) tex = image((int) num(t.getAsJsonObject(), "index", -1));
				// Farben stehen dort in hell gerechneten Werten
				color = rgb((float) Math.pow(c[0], 1 / 2.2), (float) Math.pow(c[1], 1 / 2.2), (float) Math.pow(c[2], 1 / 2.2));
			}
			float[] ix = pr.has("indices") ? read(pr.get("indices").getAsInt(), 1) : null;
			int m = ix == null ? cnt : ix.length;
			for (int i = 0; i + 2 < m; i += mode == 4 ? 3 : 1) {
				int[] t = {mode == 6 ? 0 : i, mode == 5 && i % 2 == 1 ? i + 2 : i + 1, mode == 5 && i % 2 == 1 ? i + 1 : i + 2, 0};
				t[3] = t[2];
				Face f = new Face();
				f.tex = tex;
				f.color = color;
				boolean ok = true;
				for (int k = 0; k < 4 && ok; k++) {
					int a = ix == null ? t[k] : (int) ix[t[k]];
					if (!(ok = a >= 0 && a < cnt)) break;
					put(f, k, new Vector3f(pos[a * 3], pos[a * 3 + 1], pos[a * 3 + 2]));
					if (uv != null && a * 2 + 1 < uv.length) {
						f.uv[k * 2] = uv[a * 2];
						f.uv[k * 2 + 1] = uv[a * 2 + 1];
					}
					if (k == 0) {
						f.part = vp[a] == null ? "body" : vp[a];
						if (vc != null && tex < 0) f.color = rgb(vc[a * 4], vc[a * 4 + 1], vc[a * 4 + 2]);
					}
				}
				if (ok) faces.add(f);
			}
			if (faces.size() > 900_000) throw new IOException("Das Modell ist zu genau (über 900.000 Flächen).");
		}
	}

	/** glTF schaut nach +z, Minecraft nach -z. */
	private static float[] flip(Vector3f v) {
		return new float[]{-v.x, v.y, -v.z};
	}

	private int image(int tex) {
		JsonArray ts = arr("textures"), is = arr("images");
		if (tex < 0 || tex >= ts.size()) return -1;
		int s = (int) num(ts.get(tex).getAsJsonObject(), "source", -1);
		if (s < 0 || s >= is.size()) return -1;
		JsonObject i = is.get(s).getAsJsonObject();
		byte[] d;
		if (i.has("bufferView")) {
			JsonObject v = arr("bufferViews").get(i.get("bufferView").getAsInt()).getAsJsonObject();
			int o = (int) num(v, "byteOffset", 0);
			d = Arrays.copyOfRange(bufs[(int) num(v, "buffer", 0)], o, o + (int) num(v, "byteLength", 0));
		} else d = data(str(i, "uri"));
		return texture("gl" + s, d);
	}

	// ============================================================ Minecraft-Skin mit echter 3D-Außenschicht
	private void skin(byte[] png) throws IOException {
		int tex = texture("skin", png);
		if (tex < 0) throw new IOException("Das Bild konnte nicht gelesen werden.");
		BufferedImage b = textures.get(tex);
		int k = b.getWidth() / 64;
		boolean old = b.getHeight() * 2 == b.getWidth(), slim = !old && b.getRGB(54 * k, 20 * k) >>> 24 < 128;
		float th = old ? 32 : 64, aw = slim ? 3 : 4;
		Object[][] boxes = {{"head", 4f, 24f, -4f, 8f, 8f, 8f, 0, 0, 32, 0, false}, {"body", 4f, 12f, -2f, 8f, 12f, 4f, 16, 16, 16, 32, false},
			{"rarm", 4f + aw, 12f, -2f, aw, 12f, 4f, 40, 16, 40, 32, false}, {"larm", -4f, 12f, -2f, aw, 12f, 4f, old ? 40 : 32, old ? 16 : 48, 48, 48, old},
			{"rleg", 4f, 0f, -2f, 4f, 12f, 4f, 0, 16, 0, 32, false}, {"lleg", 0f, 0f, -2f, 4f, 12f, 4f, old ? 0 : 16, old ? 16 : 48, 0, 48, old}};
		float[][] pv = {{0, 0, 0}, {0, 0, 0}, {-5, 2, 0}, {5, 2, 0}, {-2, 12, 0}, {2, 12, 0}};
		Matrix4f id = new Matrix4f();
		int n = 0;
		for (Object[] o : boxes) {
			String part = (String) o[0];
			pivots.put(part, pv[n++]);
			float x1 = (float) o[1], y0 = (float) o[2], z0 = (float) o[3], w = (float) o[4], h = (float) o[5], d = (float) o[6];
			float[] a = {x1 - w, y0, z0}, e = {x1, y0 + h, z0 + d};
			for (int s = 0; s < 6; s++) cube(part, id, a, e, s, boxUv(s, (int) o[7], (int) o[8], w, h, d, (boolean) o[11]), 0, tex, 64, th);
			if (old && !part.equals("head")) continue;
			// jede bemalte Stelle der Außenschicht wird ein kleiner Würfel
			for (int s = 0; s < 6; s++) {
				float[] t = boxUv(s, (int) o[9], (int) o[10], w, h, d, false);
				int cols = Math.round(Math.abs(t[2] - t[0])), rows = Math.round(Math.abs(t[3] - t[1]));
				for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
					float u = t[0] + (t[2] > t[0] ? c + .5f : -c - .5f), v = t[1] + (t[3] > t[1] ? r + .5f : -r - .5f);
					int px = (int) (u * k), py = (int) (v * k);
					if (px < 0 || py < 0 || px >= b.getWidth() || py >= b.getHeight() || b.getRGB(px, py) >>> 24 < 128) continue;
					voxel(part, a, e, s, c / (float) cols, r / (float) rows, (c + 1f) / cols, (r + 1f) / rows, u, v, tex, th);
				}
			}
		}
	}

	private void voxel(String part, float[] a, float[] e, int side, float c0, float r0, float c1, float r1, float u, float v, int tex, float th) {
		Vector3f[] q = new Vector3f[4];
		for (int i = 0; i < 4; i++) {
			int k = CORNERS[side][i];
			q[i] = new Vector3f((k & 1) != 0 ? e[0] : a[0], (k & 2) != 0 ? e[1] : a[1], (k & 4) != 0 ? e[2] : a[2]);
		}
		Vector3f ax = new Vector3f(q[1]).sub(q[0]), ay = new Vector3f(q[3]).sub(q[0]), out = new Vector3f(side == 2 ? 1 : side == 3 ? -1 : 0, side == 4 ? 1 : side == 5 ? -1 : 0, side == 1 ? 1 : side == 0 ? -1 : 0);
		Vector3f lo = new Vector3f(q[0]).fma(c0, ax).fma(r0, ay), hi = new Vector3f(q[0]).fma(c1, ax).fma(r1, ay).fma(0.55f, out);
		float g = 0.02f;
		float[] x = {Math.min(lo.x, hi.x) - g, Math.min(lo.y, hi.y) - g, Math.min(lo.z, hi.z) - g}, y = {Math.max(lo.x, hi.x) + g, Math.max(lo.y, hi.y) + g, Math.max(lo.z, hi.z) + g};
		for (int s = 0; s < 6; s++) if (s != (side ^ 1)) cube(part, new Matrix4f(), x, y, s, new float[]{u, v, u, v}, 0, tex, 64, th);
	}

	// ============================================================ Einpassen
	private void fit(float fixed) {
		// Arme und Beine ohne Seitenangabe nach ihrer Lage zuordnen
		for (Face f : faces) if (f.part.startsWith("?")) f.part = (f.p[0] + f.p[3] + f.p[6] < 0 ? "r" : "l") + f.part.substring(1);
		boolean limbs = faces.stream().anyMatch(f -> !f.part.equals("body"));
		if (!limbs) pivots.clear();
		for (String p : new String[]{"rarm", "larm"}) hang(p);
		float[] lo = {1e9f, 1e9f, 1e9f}, hi = {-1e9f, -1e9f, -1e9f};
		for (Face f : faces) for (int i = 0; i < 12; i++) {
			lo[i % 3] = Math.min(lo[i % 3], f.p[i]);
			hi[i % 3] = Math.max(hi[i % 3], f.p[i]);
		}
		float w = hi[0] - lo[0], h = hi[1] - lo[1], d = hi[2] - lo[2];
		boolean fits = fixed > 0 || limbs && h > 25 && h < 44 && Math.abs(hi[1] - 24) < 3;
		float s = fits ? 1 : 32 / Math.max(0.001f, Math.max(h, Math.max(w / 1.4f, d / 1.6f)));
		float ox = fits ? 0 : -(lo[0] + hi[0]) / 2, oy = fits ? 0 : -hi[1], oz = fits ? 0 : -(lo[2] + hi[2]) / 2, down = fits ? 0 : 24;
		for (Face f : faces) for (int i = 0; i < 4; i++) move(f.p, i * 3, ox, oy, oz, s, down);
		for (float[] p : pivots.values()) move(p, 0, ox, oy, oz, s, down);
		if (limbs) for (String p : Figures.PARTS) {
			if (pivots.containsKey(p)) continue;
			float[] b = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f};
			for (Face f : faces) if (f.part.equals(p)) for (int i = 0; i < 12; i++) {
				b[i % 3] = Math.min(b[i % 3], f.p[i]);
				b[3 + i % 3] = Math.max(b[3 + i % 3], f.p[i]);
			}
			if (b[0] > b[3]) continue;
			float mx = (b[0] + b[3]) / 2, mz = (b[2] + b[5]) / 2;
			pivots.put(p, p.equals("head") ? new float[]{mx, b[4], mz} : new float[]{mx, Math.min(b[4], b[1] + (p.endsWith("arm") ? 2 : 0)), mz});
		}
	}

	private static void move(float[] p, int i, float ox, float oy, float oz, float s, float down) {
		p[i] = (p[i] + ox) * s;
		p[i + 1] = (p[i + 1] + oy) * s + down;
		p[i + 2] = (p[i + 2] + oz) * s;
	}

	/** Zur Seite ausgestreckte Arme (T-Haltung) nach unten drehen. */
	private void hang(String part) {
		float[] o = pivots.get(part);
		double x = 0, y = 0;
		int n = 0;
		for (Face f : faces) if (f.part.equals(part)) for (int i = 0; i < 4; i++, n++) {
			x += f.p[i * 3];
			y += f.p[i * 3 + 1];
		}
		if (o == null || n == 0) return;
		x = x / n - o[0];
		y = y / n - o[1];
		double a = Math.atan2(x, y);
		if (Math.abs(a) < Math.toRadians(30) || Math.abs(a) > Math.toRadians(130)) return;
		a -= Math.signum(a) * Math.toRadians(6);
		float c = (float) Math.cos(a), s = (float) Math.sin(a);
		for (Face f : faces) if (f.part.equals(part)) for (int i = 0; i < 12; i += 3) {
			float dx = f.p[i] - o[0], dy = f.p[i + 1] - o[1];
			f.p[i] = o[0] + dx * c - dy * s;
			f.p[i + 1] = o[1] + dx * s + dy * c;
		}
	}

	/** Zu genaue Modelle vereinfachen: Punkte auf ein Raster ziehen und zusammengefallene Flächen weglassen. */
	private static List<Face> simplify(List<Face> in) {
		List<Face> out = in;
		for (float cell = 0.12f; out.size() > MAX_FACES && cell < 4; cell *= 1.3f) {
			out = new ArrayList<>();
			java.util.Set<String> seen = new java.util.HashSet<>();
			for (Face f : in) {
				Face g = new Face();
				g.part = f.part;
				g.tex = f.tex;
				g.color = f.color;
				System.arraycopy(f.uv, 0, g.uv, 0, 8);
				long[] k = new long[4];
				for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) {
					int r = Math.round(f.p[i * 3 + j] / cell);
					g.p[i * 3 + j] = r * cell;
					k[i] = k[i] * 100_003 + r;
				}
				long same = Arrays.stream(k).distinct().count();
				if (same < 3) continue;
				Arrays.sort(k);
				if (seen.add(f.part + Arrays.toString(k))) out.add(g);
			}
		}
		return out.size() > MAX_FACES ? new ArrayList<>(out.subList(0, MAX_FACES)) : out;
	}
}
