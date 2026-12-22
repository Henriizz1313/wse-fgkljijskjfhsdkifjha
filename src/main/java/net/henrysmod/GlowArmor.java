package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Leuchtende Rüstung: die Rüstung wird in der gewählten Farbe eingefärbt und immer mit vollem Licht gezeichnet. Nur du siehst das. */
public final class GlowArmor {
	/** Dunkle, mittlere und helle Farbe; stars = Sternchen im Muster. */
	public record Style(String name, int dark, int mid, int light, boolean stars) {}

	public static final Style[] STYLES = {
		new Style("Aus", 0, 0, 0, false),
		new Style("Pink", 0x7A0F52, 0xFF4FB4, 0xFFD6F0, false),
		new Style("Eis", 0x1C5C9C, 0x6FD0FF, 0xF2FCFF, false),
		new Style("Gold", 0x8A4A06, 0xFFB81F, 0xFFF4B8, false),
		new Style("Galaxie", 0x1A0B4A, 0x7A3DF0, 0xFF8AE8, true),
		new Style("Lava", 0x5A0A04, 0xFF5A14, 0xFFE86A, false),
		new Style("Smaragd", 0x064A2A, 0x1FE07A, 0xD2FFE4, false),
		new Style("Neonblau", 0x0A1E8A, 0x2A7BFF, 0xA8F4FF, false),
		new Style("Blutrot", 0x4A0410, 0xF01A34, 0xFFB0A8, false),
		new Style("Schatten", 0x07050E, 0x2A2140, 0xA870FF, false),
		new Style("Licht", 0x9AA4C0, 0xEEF2FF, 0xFFFFFF, false),
		new Style("Regenbogen", 0x6A6A6A, 0xD8D8D8, 0xFFFFFF, false),
		new Style("Eigene", 0x6A6A6A, 0xD8D8D8, 0xFFFFFF, false),
	};
	public static final int RAINBOW = 11, OWN = 12;

	/** Figuren im Menü mit eigener Auswahl. */
	public static final Map<Object, Integer> PREVIEW = Collections.synchronizedMap(new WeakHashMap<>());
	private static final Map<String, Identifier> BAKED = new HashMap<>();
	private static int counter;

	private GlowArmor() {
	}

	/** Farbe, in der diese Figur ihre Rüstung trägt (0 = normal). */
	public static int styleOf(Object state) {
		Integer p = PREVIEW.get(state);
		if (p != null) return p;
		if (!(state instanceof PlayerEntityRenderState ps) || !Config.on("glowarmor")) return 0;
		Config c = Config.get();
		var pl = MinecraftClient.getInstance().player;
		if (pl == null || ps.id != pl.getId() && !c.arOthers) return 0;
		return c.arStyle > 0 && c.arStyle < STYLES.length ? c.arStyle : 0;
	}

	/** Farbton, der mit dem Bild multipliziert wird. */
	public static int tint(int style) {
		double t = Util.getMeasuringTimeMs() / 1000.0;
		int c = style == RAINBOW ? java.awt.Color.HSBtoRGB((float) (t / 6 % 1), 0.62f, 1f) : style == OWN ? Config.get().arColor : 0xFFFFFF;
		float k = Config.get().arPulse ? 0.86f + 0.14f * (float) Math.sin(t * 2.4) : 1f;
		return 0xFF000000 | Math.round((c >> 16 & 255) * k) << 16 | Math.round((c >> 8 & 255) * k) << 8 | Math.round((c & 255) * k);
	}

	/** Lichtschein: etwas größere, durchsichtige Hülle. */
	public static int shell(int style) {
		int a = Math.round(120 * Math.max(0, Math.min(1, Config.get().arGlow)));
		return a << 24 | tint(style) & 0xFFFFFF;
	}

	/** Eingefärbtes Bild der Rüstung; null, wenn es sich nicht lesen lässt. */
	public static Identifier texture(Identifier tex, int style) {
		String key = (style == OWN ? RAINBOW : style) + "|" + tex;
		if (BAKED.containsKey(key)) return BAKED.get(key);
		Identifier id = null;
		MinecraftClient mc = MinecraftClient.getInstance();
		try (var in = mc.getResourceManager().getResourceOrThrow(tex).getInputStream()) {
			NativeImage img = NativeImage.read(in);
			bake(img, STYLES[style]);
			id = Identifier.of("henrysmod", "glow_armor/" + counter++);
			mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod glow armor", img));
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Rüstung {} lässt sich nicht einfärben", tex);
		}
		BAKED.put(key, id);
		return id;
	}

	private static void bake(NativeImage img, Style st) {
		int w = img.getWidth(), h = img.getHeight();
		float lo = 1, hi = 0;
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			int c = img.getColorArgb(x, y);
			if (c >>> 24 < 20) continue;
			float l = lum(c);
			lo = Math.min(lo, l);
			hi = Math.max(hi, l);
		}
		float span = Math.max(0.12f, hi - lo);
		for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
			int c = img.getColorArgb(x, y);
			if (c >>> 24 < 20) continue;
			float l = (float) Math.pow(Math.max(0, Math.min(1, (lum(c) - lo) / span)), 0.72);
			int col = l < 0.5f ? HitFx.mix(st.dark, st.mid, l * 2) : HitFx.mix(st.mid, st.light, l * 2 - 1);
			if (st.stars) {
				int n = x * 7919 + y * 104729;
				n = (n << 13) ^ n;
				int r = (n * (n * n * 15731 + 789221) + 1376312589 & 0x7FFFFFFF) % 100;
				if (r < 5) col = 0xFFFFFF;
				else if (r < 24) col = HitFx.mix(col, 0x3AA0FF, 0.45f);
			}
			img.setColorArgb(x, y, c & 0xFF000000 | col & 0xFFFFFF);
		}
	}

	private static float lum(int c) {
		return ((c >> 16 & 255) * 0.30f + (c >> 8 & 255) * 0.59f + (c & 255) * 0.11f) / 255f;
	}

	/** Nach dem Wechsel von Texturen (Styles, Resource Packs) neu einfärben. */
	public static void clear() {
		var tm = MinecraftClient.getInstance().getTextureManager();
		for (Identifier id : BAKED.values()) if (id != null && tm != null) tm.destroyTexture(id);
		BAKED.clear();
	}
}
