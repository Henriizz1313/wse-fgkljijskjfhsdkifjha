package net.henrysmod.gui;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.system.MemoryStack;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Animierte Hintergründe, die die Grafikkarte live berechnet (shaders/core/scenes.fsh). Gerendert wird in eine eigene
 * Textur; ist der PC zu langsam, sinkt nur deren Auflösung.
 */
final class SceneShader {
	private static final int GPU = GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_DST;
	/** Startzeit der Szenen: passt zu den mitgelieferten Vorschaubildern. */
	private static final double START = 37;

	private static final class Target extends AbstractTexture {
		final Identifier id;
		final GpuBuffer info = RenderSystem.getDevice().createBuffer(() -> "henrysmod scene info", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
		int w, h;
		long used, drawn;

		Target(Identifier id) {
			this.id = id;
			this.sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
		}

		void size(int nw, int nh) {
			if (glTexture != null && nw == w && nh == h) return;
			super.close();
			w = nw;
			h = nh;
			glTexture = RenderSystem.getDevice().createTexture(() -> "henrysmod scene", GPU, TextureFormat.RGBA8, w, h, 1, 1);
			glTextureView = RenderSystem.getDevice().createTextureView(glTexture);
		}

		boolean glTextureReady() {
			return drawn != 0 && glTexture != null;
		}

		@Override
		public void close() {
			super.close();
			info.close();
		}
	}

	private static final Map<Integer, RenderPipeline> PIPES = new HashMap<>();
	private static final Map<Integer, Boolean> BROKEN = new HashMap<>();
	private static final Map<String, Target> TARGETS = new HashMap<>();
	private static int counter;
	private static long zero;
	/** Auflösung 0.4 .. 1, wird bei zu wenig FPS gesenkt. */
	private static float quality = 1f;
	private static long lastCheck, bigSince, bigLast;

	private SceneShader() {
	}

	private static RenderPipeline pipe(int scene) {
		return PIPES.computeIfAbsent(scene, s -> RenderPipeline.builder()
			.withLocation(Identifier.of("henrysmod", "pipeline/scene_" + s))
			.withVertexShader(Identifier.ofVanilla("core/screenquad"))
			.withFragmentShader(Identifier.of("henrysmod", "core/scenes"))
			.withShaderDefine("SCENE", s)
			.withUniform("BgInfo", UniformType.UNIFORM_BUFFER)
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withDepthWrite(false)
			.withoutBlend()
			.withCull(false)
			.withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
			.build());
	}

	/** Quelltext direkt aus den Spieldateien: so laufen die Szenen schon, während Minecraft noch lädt. */
	private static String source(Identifier id, com.mojang.blaze3d.shaders.ShaderType type) {
		boolean own = id.getNamespace().equals("henrysmod");
		String path = "/assets/" + id.getNamespace() + "/shaders/" + id.getPath() + (type == com.mojang.blaze3d.shaders.ShaderType.VERTEX ? ".vsh" : ".fsh");
		try (var in = (own ? SceneShader.class : MinecraftClient.class).getResourceAsStream(path)) {
			return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		} catch (java.io.IOException e) {
			return null;
		}
	}

	/** Szene zeichnen. false = geht auf dieser Grafikkarte nicht, dann das Standbild zeigen. */
	static boolean draw(DrawContext c, int scene, boolean heavy, int x, int y, int w, int h, int rw, int rh, boolean small) {
		if (BROKEN.containsKey(scene)) return false;
		try {
			long now = Util.getMeasuringTimeMs();
			if (zero == 0) zero = now;
			clean(now);
			if (!small) {
				watch(now);
				float k = quality * Math.min(1f, (heavy ? 1120f : StylesScreen.hidesWorld() ? 1280f : 1920f) / rw);
				rw = Math.round(rw * k);
				rh = Math.round(rh * k);
			}
			rw = Math.max(16, rw);
			rh = Math.max(16, rh);
			var dev = RenderSystem.getDevice();
			RenderPipeline p = pipe(scene);
			if (!dev.precompilePipeline(p, SceneShader::source).isValid()) {
				BROKEN.put(scene, true);
				return false;
			}
			String key = scene + (small ? "s" + rw : "b");
			Target t = TARGETS.get(key);
			if (t == null) {
				t = new Target(Identifier.of("henrysmod", "scene/" + (counter++)));
				t.size(rw, rh);
				MinecraftClient.getInstance().getTextureManager().registerTexture(t.id, t);
				TARGETS.put(key, t);
			}
			// höchstens rund 60 neue Bilder pro Sekunde, dazwischen das letzte wiederverwenden
			if (t.glTextureReady() && now - t.drawn < 15) {
				t.used = now;
				c.drawTexture(RenderPipelines.GUI_TEXTURED, t.id, x, y, 0, 0, w, h, w, h, w, h, 0xFFFFFFFF);
				return true;
			}
			t.size(rw, rh);
			t.used = now;
			t.drawn = now;
			float time = (float) (START + ((now - zero) % 7_200_000L) / 1000.0);
			var enc = dev.createCommandEncoder();
			try (MemoryStack st = MemoryStack.stackPush()) {
				enc.writeToBuffer(t.info.slice(), Std140Builder.onStack(st, 16).putVec4(time, rw, rh, 0f).get());
			}
			try (var pass = enc.createRenderPass(() -> "henrysmod scene", t.getGlTextureView(), OptionalInt.empty())) {
				pass.setPipeline(p);
				pass.setUniform("BgInfo", t.info);
				pass.draw(0, 3);
			}
			c.drawTexture(RenderPipelines.GUI_TEXTURED, t.id, x, y, 0, 0, w, h, w, h, w, h, 0xFFFFFFFF);
			return true;
		} catch (RuntimeException e) {
			BROKEN.put(scene, true);
			org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Hintergrund {} geht nicht", scene, e);
			return false;
		}
	}

	/** Alle 1,5 Sekunden schauen, ob es flüssig läuft; sonst die Auflösung senken. */
	private static void watch(long now) {
		if (Loading.recent() || MinecraftClient.getInstance().getOverlay() != null) {
			bigLast = 0;
			return;
		}
		if (now - bigLast > 500) {
			bigSince = now;
			lastCheck = now + 1500;
		}
		bigLast = now;
		if (now - bigSince < 3000 || now - lastCheck < 1500) return;
		lastCheck = now;
		var mc = MinecraftClient.getInstance();
		if (!mc.isWindowFocused()) return;
		int want = Math.min(45, mc.options.getMaxFps().getValue() * 3 / 4);
		if (mc.getCurrentFps() < want && quality > 0.4f) quality = Math.max(0.4f, quality * 0.8f);
	}

	private static void clean(long now) {
		for (Iterator<Target> it = TARGETS.values().iterator(); it.hasNext(); ) {
			Target t = it.next();
			if (now - t.used < 4000) continue;
			it.remove();
			MinecraftClient.getInstance().getTextureManager().destroyTexture(t.id);
		}
	}
}
