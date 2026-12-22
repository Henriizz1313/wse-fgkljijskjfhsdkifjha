package net.henrysmod;

import net.henrysmod.gui.Previews;
import net.henrysmod.mixin.BreakProgressAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.ModelBaker;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Block Break Animation: tauscht die Abbau-Bilder von Minecraft gegen die gewählte Bruchart.
 * Beim eigenen Abbauen wird das Bild laufend nach dem genauen Fortschritt erneuert, dadurch wächst es flüssig statt in 10 Stufen.
 */
public final class BlockBreak {
	private BlockBreak() {
	}

	private static final int S = BreakArt.SIZE;
	private static final NativeImageBackedTexture[] OURS = new NativeImageBackedTexture[BreakArt.STAGES];
	private static int applied, lastFrame = -1;
	private static final Map<Integer, int[]> FRAMES = new ConcurrentHashMap<>();

	/** Fertiges Bild (step 0..STEPS); null, solange es noch im Hintergrund gemalt wird. */
	public static int[] frame(int style, int step) {
		int key = style * 100 + step;
		int[] f = FRAMES.get(key);
		if (f == null) Previews.later("break|" + key, () -> FRAMES.computeIfAbsent(key, k -> style == 0 ? vanilla(Math.max(0, Math.min(9, step * 10 / BreakArt.STEPS))) : BreakArt.image(style, step / (float) BreakArt.STEPS)));
		return f;
	}

	private static int style() {
		return Config.on("blockbreak") ? Math.max(0, Math.min(BreakArt.STYLES.length - 1, Config.get().bbStyle)) : 0;
	}

	private static int stepOf(int stage) {
		return Math.round((stage + 1) * BreakArt.STEPS / (float) BreakArt.STAGES);
	}

	private static void fill(NativeImage ni, int[] argb, float pulse) {
		for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) ni.setColorArgb(x, y, pulse == 1f ? argb[y * S + x] : BreakArt.pulse(argb[y * S + x], pulse));
	}

	/** Jeden Client-Tick: passende Bilder setzen (auch nach einem Resource-Reload wieder). */
	public static void tick(MinecraftClient mc) {
		int want = style();
		TextureManager tm = mc.getTextureManager();
		List<Identifier> ids = ModelBaker.BLOCK_DESTRUCTION_STAGE_TEXTURES;
		int n = Math.min(ids.size(), OURS.length);
		if (want == 0) {
			if (applied == 0) return;
			for (int i = 0; i < n; i++) {
				tm.registerTexture(ids.get(i));
				OURS[i] = null;
			}
			applied = 0;
			return;
		}
		boolean lost = want != applied;
		for (int i = 0; i < n && !lost; i++) lost = OURS[i] == null || tm.getTexture(ids.get(i)) != OURS[i];
		if (lost) {
			boolean ready = true;
			for (int i = 0; i < n; i++) ready &= frame(want, stepOf(i)) != null;
			if (!ready) return;
			for (int i = 0; i < n; i++) {
				NativeImage ni = new NativeImage(S, S, true);
				fill(ni, frame(want, stepOf(i)), 1f);
				OURS[i] = new NativeImageBackedTexture(() -> "henrysmod_break", ni);
				tm.registerTexture(ids.get(i), OURS[i]);
			}
			applied = want;
			lastFrame = -1;
		}
		live(mc, want);
	}

	/** Eigener Block: Bild der gerade gezeigten Stufe auf den genauen Fortschritt bringen und Leuchten pulsieren lassen. */
	private static void live(MinecraftClient mc, int style) {
		if (mc.interactionManager == null || !mc.interactionManager.isBreakingBlock()) {
			lastFrame = -1;
			return;
		}
		float p = ((BreakProgressAccessor) mc.interactionManager).henrys$progress();
		int stage = (int) (p * 10) - 1, step = Math.max(1, Math.min(BreakArt.STEPS, Math.round(p * BreakArt.STEPS)));
		if (stage < 0 || stage > 9 || OURS[stage] == null) return;
		boolean glow = BreakArt.STYLES[style].glow();
		int[] f = frame(style, step);
		if (f == null || !glow && lastFrame == step * 10 + stage || OURS[stage].getImage() == null) return;
		lastFrame = step * 10 + stage;
		fill(OURS[stage].getImage(), f, glow ? wave() : 1f);
		OURS[stage].upload();
	}

	public static float wave() {
		return 0.86f + 0.16f * (float) Math.sin(Util.getMeasuringTimeMs() / 95.0);
	}

	// ---------------------------------------------------------------- Vorschau im Menü
	public static final String[] BLOCKS = {"stone", "oak_planks", "deepslate", "diamond_ore", "obsidian", "dirt"};
	public static final String[] BLOCK_NAMES = {"Stein", "Eiche", "Tiefenschiefer", "Diamanterz", "Obsidian", "Erde"};
	private static final Map<String, int[]> BASE = new ConcurrentHashMap<>();

	/** Blockbild (16x16 ARGB) aus den Spiel-Texturen. */
	private static int[] base(String block) {
		return BASE.computeIfAbsent(block, b -> {
			int[] px = new int[256];
			java.util.Arrays.fill(px, 0xFF7A7A7A);
			try (InputStream in = MinecraftClient.getInstance().getResourceManager().open(Identifier.ofVanilla("textures/block/" + b + ".png")); NativeImage ni = NativeImage.read(in)) {
				for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[y * 16 + x] = ni.getColorArgb(x * ni.getWidth() / 16, y * ni.getWidth() / 16);
			} catch (Exception ignored) {
			}
			return px;
		});
	}

	/** Block mit Bruch-Bild darauf, gemischt wie im Spiel. */
	public static void compose(NativeImage out, int[] frame, int block, float pulse) {
		int[] b = base(BLOCKS[block]);
		for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) {
			int d = b[y * 16 / S * 16 + x * 16 / S], q = frame == null ? 0 : frame[y * S + x];
			if (pulse != 1f) q = BreakArt.pulse(q, pulse);
			if (q >>> 24 >= 26) d = 0xFF000000 | mix(d >> 16, q >> 16) << 16 | mix(d >> 8, q >> 8) << 8 | mix(d, q);
			out.setColorArgb(x, y, d | 0xFF000000);
		}
	}

	private static int mix(int a, int b) {
		return Math.min(255, 2 * (a & 255) * (b & 255) / 255);
	}

	/** Die echten Minecraft-Risse, vergrößert. */
	private static int[] vanilla(int stage) {
		int[] out = new int[S * S];
		try (InputStream in = MinecraftClient.getInstance().getResourceManager().open(Identifier.ofVanilla("textures/block/destroy_stage_" + stage + ".png")); NativeImage ni = NativeImage.read(in)) {
			int w = ni.getWidth(), h = ni.getHeight();
			for (int y = 0; y < S; y++) for (int x = 0; x < S; x++) out[y * S + x] = ni.getColorArgb(x * w / S, y * h / S);
		} catch (Exception ignored) {
		}
		return out;
	}
}
