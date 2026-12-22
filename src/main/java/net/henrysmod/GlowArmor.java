package net.henrysmod;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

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
		if (Afterimage.drawing) return 0;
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

	/** Lichtschein: durchsichtige Hüllen, von innen (0) nach außen (2) größer und schwächer. */
	public static int shell(int style, int layer) {
		int a = Math.round(255 * new float[]{0.30f, 0.26f, 0.22f}[layer] * glow());
		return a << 24 | tint(style) & 0xFFFFFF;
	}

	/** Stärke des Lichtscheins mit Pulsieren. */
	private static float glow() {
		Config c = Config.get();
		float k = c.arPulse ? 0.82f + 0.18f * (float) Math.sin(Util.getMeasuringTimeMs() / 1000.0 * 2.4) : 1f;
		return Math.max(0, Math.min(1, c.arGlow)) * k;
	}

	/** Kräftige Farbe des Looks für Aura, Boden und Funken. */
	public static int color(int style) {
		return 0xFF000000 | (style == RAINBOW || style == OWN ? tint(style) : style == 9 ? 0x6A3CD8 : STYLES[style].mid);
	}

	/** Aura hinter dem Spieler, Licht auf dem Boden und aufsteigende Funken; in der Ich-Ansicht nur das Bodenlicht. */
	public static void render(WorldRenderContext ctx) {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		int style = cfg.arStyle;
		float g = glow();
		if (!Config.on("glowarmor") || mc.world == null || mc.player == null || style <= 0 || style >= STYLES.length || g < 0.02f) return;
		float td = mc.getRenderTickCounter().getTickProgress(false);
		Vec3d cp = mc.gameRenderer.getCamera().getCameraPos();
		float[] cam = HitFx.camAxes();
		int col = color(style), hot = HitFx.mix(col, 0xFFFFFFFF, 0.55f);
		double t = Util.getMeasuringTimeMs() / 1000.0;
		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			boolean own = p == mc.player;
			if (!own && (!cfg.arOthers || p.squaredDistanceTo(mc.player) > 64 * 64) || p.isInvisible() || p.isSpectator()) continue;
			float worn = worn(p);
			if (worn == 0) continue;
			Vec3d pos = p.getLerpedPos(td);
			float x = (float) (pos.x - cp.x), y = (float) (pos.y - cp.y), z = (float) (pos.z - cp.z), h = p.getHeight(), k = g * worn;
			HitFx.Draw d = new HitFx.Draw(cam, h, col, hot, 1, 1, p.getId() * 31);
			double floor = floor(p, pos);
			if (floor >= 0) {
				float a = (float) (1 - floor / 3) * k;
				d.flat(HitFx.GLOW, x, y - (float) floor + 0.03f, z, 2.1f, 0, col, Math.min(1, a * 1.1f));
				d.flat(HitFx.GLOW, x, y - (float) floor + 0.04f, z, 1.1f, 0, hot, a * 0.7f);
			}
			if (!own || !mc.options.getPerspective().isFirstPerson()) {
				// ein Stück hinter dem Körper, von der Kamera weg
				float b = 0.55f, cx = x + cam[6] * b, cy = y + h * 0.52f + cam[7] * b, cz = z + cam[8] * b;
				d.sprite(HitFx.GLOW, cx, cy, cz, 1.75f, h * 1.05f, 0, col, Math.min(1, k * 1.25f));
				d.sprite(HitFx.GLOW, cx, cy, cz, 1.10f, h * 0.78f, 0, hot, k * 0.6f);
				for (int i = 0; i < 14; i++) {
					double ph = t * (0.32 + 0.25 * d.r(i, 1)) + d.r(i, 2);
					int run = (int) Math.floor(ph) % 1000;
					float f = (float) (ph - Math.floor(ph)), ang = d.r(i + run * 17, 3) * 6.2832f + f * 1.2f, r = 0.45f + 0.35f * d.r(i, 4);
					d.light(x + (float) Math.cos(ang) * r, y + f * h * 1.15f, z + (float) Math.sin(ang) * r, 0.022f + 0.02f * d.r(i, 5), col, (float) Math.sin(Math.PI * f) * Math.min(1, k * 1.5f));
				}
			}
			d.world(ctx, ctx.matrices(), 0, 0, 0, 1, 0, 1);
		}
	}

	/** Anteil getragener Rüstung (0 = keine, 1 = volles Set). Elytra und Köpfe zählen nicht. */
	private static float worn(AbstractClientPlayerEntity p) {
		int n = 0;
		for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			ItemStack st = p.getEquippedStack(s);
			var eq = st.get(DataComponentTypes.EQUIPPABLE);
			if (eq != null && eq.assetId().isPresent() && !st.isOf(Items.ELYTRA)) n++;
		}
		return n == 0 ? 0 : 0.55f + 0.45f * n / 4f;
	}

	/** Abstand zum Boden unter dem Spieler, -1 = mehr als 3 Blöcke. */
	private static double floor(AbstractClientPlayerEntity p, Vec3d pos) {
		var w = p.getEntityWorld();
		for (int i = 0; i <= 3; i++) {
			BlockPos b = BlockPos.ofFloored(pos.x, pos.y - 0.01 - i, pos.z);
			var shape = w.getBlockState(b).getCollisionShape(w, b);
			if (shape.isEmpty()) continue;
			double d = pos.y - b.getY() - shape.getMax(net.minecraft.util.math.Direction.Axis.Y);
			if (d > -0.6) return d >= 3 ? -1 : Math.max(0, d);
		}
		return -1;
	}

	/** Eingefärbtes Bild der Rüstung; null, wenn es sich nicht lesen lässt. */
	public static Identifier texture(Identifier tex, int style, boolean solid) {
		String key = (style == OWN ? RAINBOW : style) + (solid ? "s|" : "|") + tex;
		if (BAKED.containsKey(key)) return BAKED.get(key);
		Identifier id = null;
		MinecraftClient mc = MinecraftClient.getInstance();
		try (var in = mc.getResourceManager().getResourceOrThrow(tex).getInputStream()) {
			NativeImage img = NativeImage.read(in);
			if (solid) {
				int col = style == RAINBOW || style == OWN ? 0xFFFFFF : color(style) & 0xFFFFFF;
				for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++)
					if (img.getColorArgb(x, y) >>> 24 >= 20) img.setColorArgb(x, y, 0xFF000000 | col);
			} else bake(img, STYLES[style]);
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
