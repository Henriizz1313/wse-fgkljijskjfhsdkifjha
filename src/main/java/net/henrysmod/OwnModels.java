package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Eigene 3D-Modelle aus config/henrysmod/models: bleiben auf diesem PC und werden nie verschickt. */
public final class OwnModels {
	public static final String OWN = "own:";

	/** Flächen eines Körperteils mit derselben Textur. */
	static final class Mesh {
		float[] pos, uv;
		int[] col;
		Identifier tex;
		int n;
	}

	static final class Ready {
		final Map<String, List<Mesh>> parts = new LinkedHashMap<>();
		Map<String, float[]> pivots = Map.of();
		final List<Identifier> textures = new ArrayList<>();
	}

	private static final Map<String, Ready> READY = new HashMap<>();
	private static final Map<String, String> FAILED = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> BUSY = new ConcurrentHashMap<>();
	private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "HENRIIZZ-Modelle");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});
	private static List<String> list;
	private static long listed;
	private static int counter;

	private OwnModels() {
	}

	public static Path dir() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("henrysmod").resolve("models");
	}

	/** Alle eigenen Modelle als "own:datei". */
	public static List<String> all() {
		long now = System.currentTimeMillis();
		if (list == null || now - listed > 2000) {
			List<String> l = new ArrayList<>();
			try (var st = Files.list(dir())) {
				st.map(f -> f.getFileName().toString()).filter(n -> n.toLowerCase(Locale.ROOT).matches(".*\\.(zip|bbmodel|glb|gltf|obj|json)")).sorted().forEach(n -> l.add(OWN + n));
			} catch (IOException ignored) {
				// Ordner gibt es noch nicht
			}
			list = l;
			listed = now;
		}
		return list;
	}

	public static String label(String id) {
		String n = id.substring(OWN.length());
		return n.replaceAll("(\\.geo)?\\.[^.]*$", "").replace('_', ' ');
	}

	public static String error(String id) {
		return FAILED.get(id);
	}

	public interface Done {
		void done(String id, String error);
	}

	/** Modelle prüfen und mit allen Texturen in den Ordner legen. */
	public static void add(List<Path> drop, Done done) {
		WORKER.submit(() -> {
			boolean any = drop.stream().anyMatch(f -> OwnModel.isModel(f.getFileName().toString()) || f.toString().toLowerCase(Locale.ROOT).endsWith(".zip"));
			String last = null, err = any || drop.stream().anyMatch(f -> f.toString().toLowerCase(Locale.ROOT).endsWith(".png")) ? null
				: "Das geht nicht als 3D-Modell. Möglich: Blockbench (.bbmodel), .glb, .gltf, .obj, .json, .zip oder ein Skin als .png";
			for (Path f : drop) {
				String n = f.getFileName().toString(), low = n.toLowerCase(Locale.ROOT);
				boolean zip = low.endsWith(".zip"), png = low.endsWith(".png");
				if (!zip && !OwnModel.isModel(n) && (!png || any)) continue;
				try {
					Map<String, byte[]> files = new LinkedHashMap<>(OwnModel.read(f));
					// gleichzeitig reingezogene Bilder gehören dazu
					if (!zip && !png) for (Path q : drop) {
						String k = q.getFileName().toString().toLowerCase(Locale.ROOT);
						if (k.matches(".*\\.(mtl|bin|png|jpe?g|bmp)")) files.putIfAbsent(k, Files.readAllBytes(q));
					}
					if (png && !OwnModel.isSkin(files.values().iterator().next())) throw new IOException("Ein Bild geht nur, wenn es ein Minecraft-Skin (64×64) ist.");
					OwnModel.load(files);
					Files.createDirectories(dir());
					String stem = n.replaceAll("(?i)(\\.geo)?\\.[^.]*$", "").replaceAll("[^\\p{L}\\p{N}_-]", "_");
					Path out = dir().resolve((stem.isEmpty() ? "Modell" : stem.substring(0, Math.min(40, stem.length()))) + ".zip"), tmp = dir().resolve("neu.tmp");
					try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(tmp))) {
						for (var e : files.entrySet()) {
							z.putNextEntry(new ZipEntry(e.getKey()));
							z.write(e.getValue());
							z.closeEntry();
						}
					}
					Files.move(tmp, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
					last = OWN + out.getFileName();
				} catch (IOException e) {
					err = e.getMessage();
				} catch (Throwable e) {
					err = "Dieses Modell konnte nicht gelesen werden.";
				}
			}
			String l = last, m = err;
			MinecraftClient.getInstance().execute(() -> {
				if (l != null) forget(l);
				list = null;
				done.done(l, m);
			});
		});
	}

	public static void delete(String id) {
		forget(id);
		try {
			Files.deleteIfExists(dir().resolve(id.substring(OWN.length())));
		} catch (IOException ignored) {
			// bleibt dann in der Liste
		}
		list = null;
	}

	private static void forget(String id) {
		FAILED.remove(id);
		Ready r = READY.remove(id);
		if (r != null) for (Identifier t : r.textures) MinecraftClient.getInstance().getTextureManager().destroyTexture(t);
	}

	/** Geladenes Modell oder null, solange es noch lädt. */
	static Ready get(String id) {
		Ready r = READY.get(id);
		if (r != null || FAILED.containsKey(id) || BUSY.putIfAbsent(id, true) != null) return r;
		WORKER.submit(() -> {
			try {
				Path f = dir().resolve(id.substring(OWN.length())).normalize();
				if (!f.startsWith(dir())) throw new IOException("Datei fehlt");
				OwnModel.Result m = OwnModel.load(OwnModel.read(f));
				List<NativeImage> img = new ArrayList<>();
				for (BufferedImage b : m.textures()) img.add(nat(b));
				MinecraftClient.getInstance().execute(() -> {
					READY.put(id, install(m, img));
					BUSY.remove(id);
				});
			} catch (Throwable e) {
				FAILED.put(id, e instanceof IOException && e.getMessage() != null ? e.getMessage() : "Modell konnte nicht gelesen werden");
				BUSY.remove(id);
			}
		});
		return null;
	}

	private static NativeImage nat(BufferedImage b) {
		int w = b.getWidth(), h = b.getHeight();
		int[] px = b.getRGB(0, 0, w, h, null, 0, w);
		NativeImage n = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) n.setColorArgb(x, y, px[y * w + x]);
		return n;
	}

	/** Zeigen die Flächen nach innen? Rechnet den Rauminhalt mit Vorzeichen aus. */
	private static boolean inside(List<OwnModel.Face> l) {
		double x = 0, y = 0, z = 0, sum = 0;
		for (OwnModel.Face f : l) {
			x += f.p[0] / l.size();
			y += f.p[1] / l.size();
			z += f.p[2] / l.size();
		}
		for (OwnModel.Face f : l) for (int k = 1; k < 3; k++) {
			double ax = f.p[0] - x, ay = f.p[1] - y, az = f.p[2] - z, bx = f.p[k * 3] - x, by = f.p[k * 3 + 1] - y, bz = f.p[k * 3 + 2] - z;
			double cx = f.p[k * 3 + 3] - x, cy = f.p[k * 3 + 4] - y, cz = f.p[k * 3 + 5] - z;
			sum += ax * (by * cz - bz * cy) + ay * (bz * cx - bx * cz) + az * (bx * cy - by * cx);
		}
		return sum < 0;
	}

	private static Ready install(OwnModel.Result m, List<NativeImage> img) {
		Ready r = new Ready();
		r.pivots = m.pivots();
		for (NativeImage n : img) {
			Identifier id = Identifier.of("henrysmod", "eigen/m" + counter++);
			MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod_modell", n));
			r.textures.add(id);
		}
		Map<String, List<OwnModel.Face>> by = new LinkedHashMap<>();
		for (OwnModel.Face f : m.faces()) by.computeIfAbsent(f.part + "|" + f.tex, k -> new ArrayList<>()).add(f);
		for (List<OwnModel.Face> l : by.values()) {
			Mesh q = new Mesh();
			q.n = l.size() * 4;
			q.pos = new float[q.n * 3];
			q.uv = new float[q.n * 2];
			q.col = new int[q.n];
			int t = l.get(0).tex, i = 0;
			// Drehrichtung der Flächen: falsch herum würden sie von innen beleuchtet und viel zu dunkel
			boolean turn = inside(l);
			q.tex = t < 0 ? Identifier.of("henrysmod", "textures/cosmetic/white.png") : r.textures.get(t);
			for (OwnModel.Face f : l) {
				if (turn) for (int[] sw : new int[][]{{0, 3}, {1, 2}}) for (int k = 0; k < 3; k++) {
					float h = f.p[sw[0] * 3 + k];
					f.p[sw[0] * 3 + k] = f.p[sw[1] * 3 + k];
					f.p[sw[1] * 3 + k] = h;
					if (k == 2) continue;
					h = f.uv[sw[0] * 2 + k];
					f.uv[sw[0] * 2 + k] = f.uv[sw[1] * 2 + k];
					f.uv[sw[1] * 2 + k] = h;
				}
				float[] p = f.p;
				float ux = p[6] - p[0], uy = p[7] - p[1], uz = p[8] - p[2], vx = p[9] - p[3], vy = p[10] - p[4], vz = p[11] - p[5];
				float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx, len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
				if (len > 0) ny /= len;
				if (len > 0) nx /= len;
				// oben hell, Seiten etwas dunkler, unten am dunkelsten (unabhängig von der Drehrichtung der Fläche)
				float mid = (p[1] + p[4] + p[7]) / 3;
				int c = Baked.shade(f.color, 1f - 0.12f * Math.abs(nx) - 0.08f * (1 - Math.abs(ny)) - 0.06f * Math.max(0, Math.min(1, (mid + 8) / 32)));
				for (int k = 0; k < 4; k++, i++) {
					System.arraycopy(p, k * 3, q.pos, i * 3, 3);
					q.uv[i * 2] = f.uv[k * 2];
					q.uv[i * 2 + 1] = f.uv[k * 2 + 1];
					q.col[i] = c;
				}
			}
			r.parts.computeIfAbsent(l.get(0).part, k -> new ArrayList<>()).add(q);
		}
		return r;
	}
}
