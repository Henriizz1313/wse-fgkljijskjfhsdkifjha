package net.henrysmod;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Custom Sky: eine echte Skybox aus 6 Würfelseiten rund um die Kamera.
 * Vorgefertigte Himmel oder eigene Bilder (Panorama, Würfel-Kreuz oder normales Foto) aus config/henrysmod/skies.
 */
public final class SkyBox {
	public static final String CUSTOM = "custom:";

	private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "HENRIIZZ-Sky");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});

	private record Built(String key, NativeImage[] faces, boolean night) {}

	private static volatile Built ready;
	private static volatile String building;
	private static final Map<String, Boolean> FAILED = new ConcurrentHashMap<>();

	private static String loadedKey;
	private static boolean loadedNight;
	private static Identifier[] faceIds;
	private static NativeImageBackedTexture[] faceTex;
	private static GpuBuffer[] vbuf;
	private static int gen;
	private static boolean drawnThisFrame;

	private static final Map<String, NativeImage> READY_THUMB = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> PENDING_THUMB = new ConcurrentHashMap<>();
	private static final Map<String, Identifier> THUMB = new HashMap<>();
	private static final Map<String, int[]> THUMB_SIZE = new HashMap<>();
	private static List<String> customCache;
	private static long customTime;

	private SkyBox() {
	}

	// ---------- Dateien ----------

	public static Path dir() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("henrysmod").resolve("skies");
	}

	public static boolean supported(Path f) {
		String n = f.getFileName().toString().toLowerCase(Locale.ROOT);
		return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".bmp") || n.endsWith(".gif");
	}

	public static List<String> customs() {
		long now = System.currentTimeMillis();
		if (customCache == null || now - customTime > 2000) {
			List<String> out = new ArrayList<>();
			try (var st = Files.list(dir())) {
				st.filter(f -> Files.isRegularFile(f) && supported(f)).sorted().forEach(f -> out.add(CUSTOM + f.getFileName()));
			} catch (Exception ignored) {
			}
			customCache = out;
			customTime = now;
		}
		return customCache;
	}

	/** Alle Himmel: "" (normaler Minecraft-Himmel), die vorgefertigten und die eigenen. */
	public static List<String> all() {
		List<String> l = new ArrayList<>();
		l.add("");
		for (SkyPresets.Preset p : SkyPresets.ALL) l.add(p.name());
		l.addAll(customs());
		return l;
	}

	public static String importFile(Path src) throws IOException {
		if (!supported(src)) return null;
		Files.createDirectories(dir());
		String name = src.getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
		Files.copy(src, dir().resolve(name), StandardCopyOption.REPLACE_EXISTING);
		forget(CUSTOM + name);
		customCache = null;
		return CUSTOM + name;
	}

	public static void delete(String key) {
		if (!key.startsWith(CUSTOM)) return;
		forget(key);
		try {
			Files.deleteIfExists(dir().resolve(key.substring(CUSTOM.length())));
		} catch (IOException ignored) {
		}
		customCache = null;
	}

	private static void forget(String key) {
		FAILED.remove(key);
		for (String k : new ArrayList<>(THUMB.keySet()))
			if (k.startsWith(key + "@")) MinecraftClient.getInstance().getTextureManager().destroyTexture(THUMB.remove(k));
		if (key.equals(loadedKey)) release();
	}

	public static String label(String key) {
		if (key == null || key.isEmpty()) return "Minecraft (Standard)";
		if (key.startsWith(CUSTOM)) {
			String f = key.substring(CUSTOM.length());
			int dot = f.lastIndexOf('.');
			return "Eigenes: " + (dot > 0 ? f.substring(0, dot) : f);
		}
		return key;
	}

	public static boolean failed(String key) {
		return FAILED.containsKey(key);
	}

	private static final Map<String, String> KIND = new ConcurrentHashMap<>();

	/** Was die Mod in einem eigenen Bild erkannt hat ("" = noch nicht angesehen). */
	public static String kind(String key) {
		return KIND.getOrDefault(key, "");
	}

	public static boolean loading() {
		String k = Config.get().sky;
		return k != null && !k.isEmpty() && !k.equals(loadedKey) && !FAILED.containsKey(k);
	}

	private record Source(SkyPresets.Dir fn, int size, int ss, boolean night, String kind) {}

	/** Richtungs-Funktion für einen Himmel (läuft im Hintergrund-Thread). */
	private static Source source(String key, boolean full) throws IOException {
		if (key.startsWith(CUSTOM)) {
			BufferedImage img = ImageIO.read(dir().resolve(key.substring(CUSTOM.length())).toFile());
			if (img == null) throw new IOException("Bild unlesbar");
			img = SkyPhoto.trim(img);
			int w = img.getWidth(), h = img.getHeight();
			if (!full && w > 1024) {
				// für die Vorschau reicht ein kleineres Bild
				int nw = 1024, nh = Math.max(1, h * 1024 / w);
				BufferedImage sm = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB);
				var g = sm.createGraphics();
				g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				g.drawImage(img, 0, 0, nw, nh, null);
				g.dispose();
				img = sm;
			}
			w = img.getWidth();
			h = img.getHeight();
			int[] px = img.getRGB(0, 0, w, h, null, 0, w);
			String kind = SkyPhoto.kind(px, w, h);
			KIND.put(key, kind);
			boolean photo = kind.equals(SkyPhoto.PHOTO);
			int size = photo ? Math.max(1024, Math.min(1536, w / 2)) : Math.max(512, Math.min(1536, w / 4));
			int ss = w > size * 6 ? 2 : 1;
			return new Source(SkyPresets.fromImage(img, px, kind), size, ss, false, kind);
		}
		SkyPresets.Preset p = SkyPresets.find(key);
		if (p == null) throw new IOException("Himmel fehlt");
		return new Source(p.fn(), 768, 1, p.night(), "Vorgefertigt");
	}

	private static NativeImage toNative(int[] px, int w, int h) {
		NativeImage ni = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) ni.setColorArgb(x, y, px[y * w + x]);
		return ni;
	}

	// ---------- Vorschau-Bilder für das Menü ----------

	/** Vorschau eines Himmels (rundherum, 360°) in das Rechteck zeichnen. */
	public static void drawThumb(DrawContext c, String key, int x, int y, int w, int h) {
		if (key == null || key.isEmpty()) {
			c.fillGradient(x, y, x + w, y + h, 0xFF7FA8FF, 0xFFC4D8FF);
			return;
		}
		var win = MinecraftClient.getInstance().getWindow();
		float s = Math.max(1f, win.getFramebufferWidth() / (float) Math.max(1, win.getScaledWidth()));
		int rw = Math.max(16, Math.round(w * s)), rh = Math.max(16, Math.round(h * s));
		String tk = key + "@" + rw + "x" + rh;
		Identifier id = THUMB.get(tk);
		if (id == null) {
			NativeImage ni = READY_THUMB.remove(tk);
			if (ni != null) {
				id = Identifier.of("henrysmod", "sky/thumb" + (gen++));
				MinecraftClient.getInstance().getTextureManager().registerTexture(id, new net.henrysmod.gui.SmoothTexture("henrysmod_sky_thumb", ni));
				THUMB.put(tk, id);
				THUMB_SIZE.put(tk, new int[]{rw, rh});
				PENDING_THUMB.remove(tk);
			} else if (PENDING_THUMB.putIfAbsent(tk, Boolean.TRUE) == null) {
				WORKER.submit(() -> {
					try {
						Source src = source(key, false);
						READY_THUMB.put(tk, toNative(SkyPresets.thumb(src.fn(), rw, rh), rw, rh));
					} catch (Throwable e) {
						FAILED.put(key, Boolean.TRUE);
					}
				});
			}
		}
		if (id == null) {
			c.fillGradient(x, y, x + w, y + h, 0xFF1A1C28, 0xFF07080C);
			return;
		}
		int[] sz = THUMB_SIZE.get(tk);
		c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, w, h, sz[0], sz[1], sz[0], sz[1], 0xFFFFFFFF);
	}

	// ---------- Skybox im Spiel ----------

	public static boolean active() {
		Config c = Config.get();
		return c.sky != null && !c.sky.isEmpty() && Config.on("sky");
	}

	/** Wurde der Himmel in diesem Bild von uns gezeichnet? (Dann Sonnenaufgangs-Fächer usw. weglassen.) */
	public static boolean drawn() {
		return drawnThisFrame;
	}

	/** Fertige Seiten übernehmen bzw. neue im Hintergrund bauen lassen. */
	private static void update() {
		String want = active() ? Config.get().sky : null;
		Built b = ready;
		if (b != null) {
			ready = null;
			if (b.key().equals(want)) install(b);
			else for (NativeImage ni : b.faces()) ni.close();
		}
		if (want == null) {
			if (loadedKey != null) release();
			return;
		}
		if (want.equals(loadedKey) || want.equals(building) || FAILED.containsKey(want)) return;
		building = want;
		WORKER.submit(() -> {
			try {
				Source src = source(want, true);
				NativeImage[] faces = new NativeImage[6];
				for (int f = 0; f < 6; f++) faces[f] = toNative(SkyPresets.face(src.fn(), f, src.size(), src.ss()), src.size(), src.size());
				ready = new Built(want, faces, src.night());
			} catch (Throwable e) {
				FAILED.put(want, Boolean.TRUE);
			} finally {
				building = null;
			}
		});
	}

	private static void install(Built b) {
		release();
		var tm = MinecraftClient.getInstance().getTextureManager();
		faceIds = new Identifier[6];
		faceTex = new NativeImageBackedTexture[6];
		int g = gen++;
		for (int f = 0; f < 6; f++) {
			faceIds[f] = Identifier.of("henrysmod", "sky/face" + g + "_" + f);
			faceTex[f] = new NativeImageBackedTexture(() -> "henrysmod_sky", b.faces()[f]);
			tm.registerTexture(faceIds[f], faceTex[f]);
		}
		loadedKey = b.key();
		loadedNight = b.night();
	}

	private static void release() {
		if (faceIds != null) {
			var tm = MinecraftClient.getInstance().getTextureManager();
			for (Identifier id : faceIds) tm.destroyTexture(id);
		}
		faceIds = null;
		faceTex = null;
		loadedKey = null;
	}

	/** Je Seite ein Viereck – in beiden Drehrichtungen, damit es von innen immer sichtbar ist. */
	private static void buildBuffers() {
		vbuf = new GpuBuffer[6];
		VertexFormat fmt = VertexFormats.POSITION_TEXTURE_COLOR;
		float[][] uv = {{0, 0}, {0, 1}, {1, 1}, {1, 0}};
		for (int f = 0; f < 6; f++) {
			double[] c = SkyPresets.C[f], r = SkyPresets.R[f], u = SkyPresets.U[f];
			float[][] pos = new float[4][3];
			for (int k = 0; k < 4; k++) {
				double a = 2 * uv[k][0] - 1, b = 1 - 2 * uv[k][1];
				for (int i = 0; i < 3; i++) pos[k][i] = (float) ((c[i] + a * r[i] + b * u[i]) * 100.0);
			}
			try (BufferAllocator alloc = BufferAllocator.fixedSized(8 * fmt.getVertexSize())) {
				BufferBuilder bb = new BufferBuilder(alloc, VertexFormat.DrawMode.QUADS, fmt);
				int[] order = {0, 1, 2, 3, 3, 2, 1, 0};
				for (int k : order) bb.vertex(pos[k][0], pos[k][1], pos[k][2]).texture(uv[k][0], uv[k][1]).color(-1);
				try (BuiltBuffer built = bb.end()) {
					vbuf[f] = RenderSystem.getDevice().createBuffer(() -> "HENRIIZZ Sky", 40, built.getBuffer());
				}
			}
		}
	}

	/** Helligkeit nach Tageszeit (nachts dunkler), wie der normale Himmel. */
	private static float brightness() {
		Config cfg = Config.get();
		if (!cfg.skyDayNight || loadedNight) return 1f;
		ClientWorld w = MinecraftClient.getInstance().world;
		if (w == null) return 1f;
		double f = w.getTimeOfDay() / 24000.0 - 0.25;
		f = f - Math.floor(f);
		double f2 = 0.5 - Math.cos(f * Math.PI) / 2;
		double angle = (f * 2 + f2) / 3;
		double b = Math.max(0, Math.min(1, Math.cos(angle * Math.PI * 2) * 2 + 0.5));
		double rain = w.getRainGradient(1f);
		return (float) ((0.22 + 0.78 * b) * (1 - rain * 0.3));
	}

	/** Zeichnet die Skybox; false = normalen Himmel zeigen (aus oder noch am Laden). */
	public static boolean render() {
		drawnThisFrame = false;
		try {
			update();
			if (!active() || faceTex == null || !Config.get().sky.equals(loadedKey)) return false;
			if (vbuf == null) buildBuffers();
			RenderSystem.ShapeIndexBuffer shape = RenderSystem.getSequentialBuffer(VertexFormat.DrawMode.QUADS);
			GpuBuffer idx = shape.getIndexBuffer(12);
			Framebuffer fb = MinecraftClient.getInstance().getFramebuffer();
			Matrix4f mv = new Matrix4f(RenderSystem.getModelViewMatrix());
			if (Config.get().skySpin) mv.rotateY((float) ((Util.getMeasuringTimeMs() % 600_000L) / 600_000.0 * Math.PI * 2));
			float br = brightness();
			GpuBufferSlice tr = RenderSystem.getDynamicUniforms().write(mv, new Vector4f(br, br, br, 1f), new Vector3f(), new Matrix4f());
			GpuSampler sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
			try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "HENRIIZZ Sky",
				fb.getColorAttachmentView(), OptionalInt.empty(), fb.getDepthAttachmentView(), OptionalDouble.empty())) {
				pass.setPipeline(RenderPipelines.POSITION_TEX_COLOR_END_SKY);
				RenderSystem.bindDefaultUniforms(pass);
				pass.setUniform("DynamicTransforms", tr);
				pass.setIndexBuffer(idx, shape.getIndexType());
				for (int f = 0; f < 6; f++) {
					pass.bindTexture("Sampler0", faceTex[f].getGlTextureView(), sampler);
					pass.setVertexBuffer(0, vbuf[f]);
					pass.drawIndexed(0, 0, 12, 1);
				}
			}
			drawnThisFrame = true;
			return true;
		} catch (Throwable e) {
			return false;
		}
	}
}
