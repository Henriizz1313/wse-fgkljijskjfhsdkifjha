package net.henrysmod;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.system.MemoryStack;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

/** Farbfilter: färbt die fertig gezeichnete Welt auf der Grafikkarte um (shaders/core/filter.fsh). */
public final class ColorFilter {
	/** Sättigung, Kontrast, Helligkeit, Schatten- und Lichterfarbe mit Anteil, Vignette, Ausbleichen, Zweifarbigkeit. */
	public record Style(String name, float sat, float con, float bri, int dark, float da, int light, float la, float vig, float fade, float duo) {}

	public static final Style[] STYLES = {
		new Style("Aus", 1, 1, 1, 0x808080, 0, 0x808080, 0, 0, 0, 0),
		new Style("Kräftig", 1.45f, 1.14f, 1.03f, 0x808080, 0, 0x808080, 0, 0.10f, 0, 0),
		new Style("Sonnenuntergang", 1.18f, 1.06f, 1.02f, 0x8A5C94, 0.75f, 0xA88058, 0.85f, 0.25f, 0, 0),
		new Style("Kalt", 0.92f, 1.05f, 1.04f, 0x5C7AA8, 0.75f, 0x7488A0, 0.75f, 0.15f, 0, 0),
		new Style("Kino", 1.06f, 1.18f, 0.99f, 0x4C7C90, 0.85f, 0x9A8064, 0.80f, 0.45f, 0, 0),
		new Style("Pastell", 0.78f, 0.84f, 1.10f, 0x8A7C94, 0.6f, 0x8C8484, 0.6f, 0, 0.55f, 0),
		new Style("Schwarz-Weiß", 0, 1.20f, 1.05f, 0x808080, 0, 0x808080, 0, 0.35f, 0, 0),
		new Style("Neon", 1.55f, 1.22f, 1.04f, 0x6A2CC8, 0.9f, 0x5CA0C8, 0.8f, 0.40f, 0, 0.30f),
		new Style("Retro", 0.72f, 0.94f, 1.04f, 0x887460, 0.7f, 0x94846C, 0.8f, 0.50f, 0.5f, 0),
		new Style("Goldstunde", 1.12f, 1.02f, 1.06f, 0x8C7058, 0.6f, 0xA88A58, 0.9f, 0.15f, 0.12f, 0),
		new Style("Kirschblüte", 1.08f, 0.98f, 1.05f, 0x946C8C, 0.7f, 0x98808C, 0.7f, 0.10f, 0.2f, 0),
		new Style("Smaragd", 1.10f, 1.08f, 1.0f, 0x508868, 0.7f, 0x80947C, 0.7f, 0.30f, 0, 0),
		new Style("Mitternacht", 0.70f, 1.10f, 0.86f, 0x44549C, 0.9f, 0x6C80A8, 0.8f, 0.55f, 0, 0),
		new Style("Blutrot", 0.85f, 1.22f, 0.98f, 0xA04848, 0.85f, 0x947470, 0.7f, 0.55f, 0, 0),
		new Style("Sepia", 0, 1.04f, 1.04f, 0x907858, 0.9f, 0x94866C, 0.9f, 0.40f, 0.2f, 0),
		new Style("Traum", 1.15f, 0.90f, 1.08f, 0x7C6CA0, 0.7f, 0x908094, 0.6f, 0.12f, 0.4f, 0),
	};
	private static final int USE = GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC;
	private static final int SIZE = 96;

	private static final class Tex extends AbstractTexture {
		final Identifier id;
		int w, h;
		long drawn;

		Tex(Identifier id) {
			this.id = id;
			sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
		}

		void size(int nw, int nh) {
			if (glTexture != null && nw == w && nh == h) return;
			super.close();
			w = nw;
			h = nh;
			glTexture = RenderSystem.getDevice().createTexture(() -> "henrysmod filter", USE, TextureFormat.RGBA8, w, h, 1, 1);
			glTextureView = RenderSystem.getDevice().createTextureView(glTexture);
		}
	}

	private static RenderPipeline pipe;
	private static boolean broken;
	/** Unveränderte Kopie der Welt; wann sie gemacht wurde und bis wann das Menü sie braucht. */
	private static Tex copy;
	private static long copied, wanted;
	private static final Map<String, Tex> VIEWS = new HashMap<>();
	private static final Map<String, GpuBuffer> BUFFERS = new HashMap<>();
	private static int counter;

	private ColorFilter() {
	}

	private static int style() {
		int s = Config.get().cfStyle;
		return s < 0 || s >= STYLES.length ? 0 : s;
	}

	/** Gibt es gerade etwas zu tun? */
	public static boolean active() {
		Config c = Config.get();
		if (!Config.on("filter") || c.cfStrength < 0.01f) return false;
		return style() > 0 || c.cfSat != 1 || c.cfCon != 1 || c.cfBri != 1 || c.cfWarm != 0;
	}

	// ================================================================ Tasten

	private static int hold;

	public static void tick(MinecraftClient mc) {
		boolean up = HenrysMod.filterUp.isPressed(), down = HenrysMod.filterDown.isPressed();
		int d = 0;
		while (HenrysMod.filterUp.wasPressed()) d++;
		while (HenrysMod.filterDown.wasPressed()) d--;
		if (mc.player == null || mc.currentScreen != null || !Config.on("filter")) return;
		// gedrückt halten läuft weiter
		if (up != down) {
			if (++hold > 7 && hold % 2 == 0) d += up ? 1 : -1;
		} else hold = 0;
		if (d == 0) return;
		Config c = Config.get();
		if (c.cfStyle == 0) {
			mc.player.sendMessage(Text.literal(Lang.t("Wähle zuerst einen Farbfilter im Menü aus")), true);
			return;
		}
		c.cfStrength = Math.max(0, Math.min(1, Math.round((c.cfStrength + d * 0.05f) * 20) / 20f));
		Config.save();
		mc.player.sendMessage(Text.literal(Lang.t(STYLES[style()].name()) + ": " + Math.round(c.cfStrength * 100) + " %"), true);
	}

	// ================================================================ Zeichnen

	private static boolean ready() {
		if (broken) return false;
		if (pipe == null) pipe = RenderPipeline.builder()
			.withLocation(Identifier.of("henrysmod", "pipeline/filter"))
			.withVertexShader(Identifier.ofVanilla("core/screenquad"))
			.withFragmentShader(Identifier.of("henrysmod", "core/filter"))
			.withSampler("InSampler")
			.withUniform("FilterInfo", UniformType.UNIFORM_BUFFER)
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withDepthWrite(false)
			.withoutBlend()
			.withCull(false)
			.withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
			.build();
		if (!RenderSystem.getDevice().precompilePipeline(pipe).isValid()) broken = true;
		return !broken;
	}

	/** Direkt nach der Welt aufgerufen. */
	public static void world() {
		long now = Util.getMeasuringTimeMs();
		boolean on = active();
		if (broken || !on && now > wanted) return;
		try {
			var fb = MinecraftClient.getInstance().getFramebuffer();
			if (fb.getColorAttachment() == null || !ready()) return;
			if (copy == null) copy = new Tex(null);
			copy.size(fb.textureWidth, fb.textureHeight);
			RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(fb.getColorAttachment(), copy.getGlTexture(), 0, 0, 0, 0, 0, copy.w, copy.h);
			copied = now;
			if (on) pass("world", copy, fb.getColorAttachmentView(), style(), Config.get().cfStrength, true, 1, 1, 0, 0, 0);
		} catch (RuntimeException e) {
			fail(e);
		}
	}

	private static void fail(RuntimeException e) {
		broken = true;
		org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Farbfilter geht auf dieser Grafikkarte nicht", e);
	}

	private static void pass(String key, AbstractTexture src, GpuTextureView dst, int style, float strength, boolean fine, float us, float vs, float uo, float vo, float split) {
		Style s = STYLES[style];
		Config c = Config.get();
		var dev = RenderSystem.getDevice();
		GpuBuffer buf = BUFFERS.computeIfAbsent(key, k -> dev.createBuffer(() -> "henrysmod filter info", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, SIZE));
		var enc = dev.createCommandEncoder();
		float warm = fine ? c.cfWarm : 0;
		try (MemoryStack st = MemoryStack.stackPush()) {
			enc.writeToBuffer(buf.slice(), Std140Builder.onStack(st, SIZE).putVec4(us, vs, uo, vo)
				.putVec4(s.sat * (fine ? c.cfSat : 1), s.con * (fine ? c.cfCon : 1), s.bri * (fine ? c.cfBri : 1), strength)
				.putVec4((s.dark >> 16 & 255) / 255f, (s.dark >> 8 & 255) / 255f, (s.dark & 255) / 255f, s.da)
				.putVec4((s.light >> 16 & 255) / 255f, (s.light >> 8 & 255) / 255f, (s.light & 255) / 255f, s.la)
				.putVec4(s.vig, s.fade, s.duo, split)
				.putVec4(1 + 0.16f * warm, 1 + 0.02f * warm, 1 - 0.18f * warm, 1).get());
		}
		try (var pass = enc.createRenderPass(() -> "henrysmod filter", dst, OptionalInt.empty())) {
			pass.setPipeline(pipe);
			pass.bindTexture("InSampler", src.getGlTextureView(), src.getSampler());
			pass.setUniform("FilterInfo", buf);
			pass.draw(0, 3);
		}
	}

	/**
	 * Vorschau im Menü: dein Spiel (oder ein Standbild) mit diesem Filter. rw/rh = echte Bildpunkte, split = Anteil links ohne Filter
	 * (unter 0 = kleines Bild). Kleine Bilder werden nur rund zehnmal pro Sekunde neu berechnet.
	 */
	public static boolean preview(DrawContext c, String key, int style, float strength, boolean fine, float split, int x, int y, int w, int h, int rw, int rh) {
		if (broken) return false;
		long now = Util.getMeasuringTimeMs();
		wanted = now + 500;
		try {
			if (!ready()) return false;
			MinecraftClient mc = MinecraftClient.getInstance();
			boolean live = mc.world != null && copy != null && copy.getGlTexture() != null && now - copied < 1000;
			AbstractTexture src = live ? copy : mc.getTextureManager().getTexture(Identifier.of("henrysmod", "textures/gui/scene/0.png"));
			float sa = live ? copy.w / (float) copy.h : 16 / 9f, da = w / (float) h, us = Math.min(1, da / sa), vs = Math.min(1, sa / da);
			Tex t = VIEWS.get(key);
			if (t == null) {
				t = new Tex(Identifier.of("henrysmod", "filter/" + counter++));
				t.size(Math.max(8, rw), Math.max(8, rh));
				mc.getTextureManager().registerTexture(t.id, t);
				VIEWS.put(key, t);
			}
			t.size(Math.max(8, rw), Math.max(8, rh));
			// die Kopie der Welt steht auf dem Kopf, das Standbild nicht
			if (split >= 0 || now - t.drawn > 90) pass(key, src, t.getGlTextureView(), style, strength, fine, us, live ? -vs : vs, (1 - us) / 2, live ? (1 + vs) / 2 : (1 - vs) / 2, Math.max(0, split));
			if (split >= 0 || now - t.drawn > 90) t.drawn = now;
			c.drawTexture(RenderPipelines.GUI_TEXTURED, t.id, x, y, 0, 0, w, h, w, h, w, h, 0xFFFFFFFF);
			return true;
		} catch (RuntimeException e) {
			fail(e);
			return false;
		}
	}

	/** Beim Schließen des Menüs die Vorschaubilder freigeben. */
	public static void release() {
		var tm = MinecraftClient.getInstance().getTextureManager();
		for (Tex t : VIEWS.values()) tm.destroyTexture(t.id);
		VIEWS.clear();
		BUFFERS.entrySet().removeIf(e -> {
			if (e.getKey().equals("world")) return false;
			e.getValue().close();
			return true;
		});
		wanted = 0;
	}
}
