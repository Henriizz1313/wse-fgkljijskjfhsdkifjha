package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.ModelBaker;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Block Break Animation: tauscht die 10 Abbau-Stufen von Minecraft gegen die gewählte Bruchart. */
public final class BlockBreak {
	private BlockBreak() {
	}

	private static final NativeImageBackedTexture[] OURS = new NativeImageBackedTexture[BreakArt.STAGES];
	private static int applied = 0;

	private static NativeImage image(int[] argb) {
		NativeImage ni = new NativeImage(BreakArt.SIZE, BreakArt.SIZE, true);
		for (int y = 0; y < BreakArt.SIZE; y++)
			for (int x = 0; x < BreakArt.SIZE; x++) ni.setColorArgb(x, y, argb[y * BreakArt.SIZE + x]);
		return ni;
	}

	/** Jeden Client-Tick: passende Texturen setzen (auch nach einem Resource-Reload wieder). */
	public static void tick(MinecraftClient mc) {
		try {
			Config cfg = Config.get();
			int want = Config.on("blockbreak") ? Math.max(0, Math.min(BreakArt.NAMES.length - 1, cfg.bbStyle)) : 0;
			TextureManager tm = mc.getTextureManager();
			List<Identifier> ids = ModelBaker.BLOCK_DESTRUCTION_STAGE_TEXTURES;
			if (want == 0) {
				if (applied != 0) {
					for (int i = 0; i < ids.size(); i++) {
						tm.registerTexture(ids.get(i));
						OURS[i] = null;
					}
					applied = 0;
				}
				return;
			}
			boolean lost = false;
			for (int i = 0; i < ids.size() && i < OURS.length; i++) {
				AbstractTexture t = tm.getTexture(ids.get(i));
				if (OURS[i] == null || t != OURS[i]) lost = true;
			}
			if (want == applied && !lost) return;
			for (int i = 0; i < ids.size() && i < OURS.length; i++) {
				NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "henrysmod_break", image(BreakArt.stage(want, i)));
				OURS[i] = tex;
				tm.registerTexture(ids.get(i), tex);
			}
			applied = want;
		} catch (Throwable ignored) {
		}
	}

	// ---------------------------------------------------------------- Vorschau im Menü
	public static final String[] BLOCKS = {"stone", "oak_planks", "deepslate", "dirt", "diamond_ore"};
	private static final Map<String, Identifier> PREVIEW = new HashMap<>();
	private static final Map<String, int[]> BASE = new HashMap<>();
	private static int counter;

	/** Blockbild (16x16 ARGB) aus den Spiel-Texturen. */
	public static int[] base(String block) {
		return BASE.computeIfAbsent(block, b -> {
			int[] px = new int[256];
			try {
				var res = MinecraftClient.getInstance().getResourceManager().getResource(Identifier.ofVanilla("textures/block/" + b + ".png"));
				if (res.isPresent()) try (InputStream in = res.get().getInputStream(); NativeImage ni = NativeImage.read(in)) {
					for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px[y * 16 + x] = ni.getColorArgb(x, y);
					return px;
				}
			} catch (Throwable ignored) {
			}
			java.util.Arrays.fill(px, 0xFF7A7A7A);
			return px;
		});
	}

	/** Fertig gemischtes Vorschaubild (32x32): Block mit Bruch-Stufe drauf, wie im Spiel. stage -1 = heil. */
	public static Identifier preview(int style, int block, int stage) {
		String key = style + "_" + block + "_" + stage;
		Identifier have = PREVIEW.get(key);
		if (have != null) return have;
		int[] b = base(BLOCKS[Math.floorMod(block, BLOCKS.length)]);
		int[] o = stage >= 0 ? (style == 0 ? vanilla(stage) : BreakArt.stage(style, stage)) : null;
		NativeImage ni = new NativeImage(32, 32, true);
		for (int y = 0; y < 32; y++)
			for (int x = 0; x < 32; x++) {
				int d = b[(y / 2) * 16 + x / 2];
				int q = o == null ? 0 : o[y * 32 + x];
				int out = d;
				if ((q >>> 24) >= 26) {
					int r = Math.min(255, 2 * ((q >> 16) & 255) * ((d >> 16) & 255) / 255);
					int g = Math.min(255, 2 * ((q >> 8) & 255) * ((d >> 8) & 255) / 255);
					int bl = Math.min(255, 2 * (q & 255) * (d & 255) / 255);
					out = 0xFF000000 | r << 16 | g << 8 | bl;
				}
				ni.setColorArgb(x, y, out | 0xFF000000);
			}
		Identifier id = Identifier.of("henrysmod", "bbprev/p" + (counter++));
		MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod_bbprev", ni));
		PREVIEW.put(key, id);
		return id;
	}

	/** Die echten Minecraft-Risse (für die Vorschau von "Minecraft"), auf 32x32 vergrößert. */
	private static int[] vanilla(int stage) {
		int[] out = new int[32 * 32];
		try {
			var res = MinecraftClient.getInstance().getResourceManager().getResource(Identifier.ofVanilla("textures/block/destroy_stage_" + stage + ".png"));
			if (res.isPresent()) try (InputStream in = res.get().getInputStream(); NativeImage ni = NativeImage.read(in)) {
				int w = ni.getWidth(), h = ni.getHeight();
				for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) out[y * 32 + x] = ni.getColorArgb(x * w / 32, y * h / 32);
			}
		} catch (Throwable ignored) {
		}
		return out;
	}
}
