package net.henrysmod;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/** Dropped Loot: zeichnet Items auf dem Boden (Lage, Leuchten, Lichtstrahl, Name). */
public final class LootRender {
	public static final String[] STYLES = {"Minecraft", "Realistisch", "Schwebend", "Zur Kamera", "Angelehnt", "Aufrecht"};
	public static final String[] INFO = {
		"Drehen und schweben wie immer",
		"Purzeln durch die Luft und bleiben liegen",
		"Gleiten ruhig und drehen sich langsam",
		"Schauen dich immer an, gut zu erkennen",
		"Stecken schräg im Boden",
		"Stehen still auf dem Boden"
	};
	public static final int[] COLORS = {0xFFDDE6F5, 0xFFFFDF4A, 0xFF4FE3FF, 0xFFE070FF};
	private static final Identifier GLOW = Identifier.of("henrysmod", "textures/gui/glow.png");
	private static final int FULL = 0xF000F0;
	private static final float HALF_PI = (float) (Math.PI / 2);
	private static final Random RND = Random.create();
	/** Alter bei der Landung je Item. */
	private static final Map<Entity, Float> LANDED = new WeakHashMap<>();

	private LootRender() {
	}

	// ------------------------------------------------------------ Daten vom Item übernehmen
	public static void fill(LootInfo d, Entity e, ItemStack st, float age) {
		d.id = Registries.ITEM.getId(st.getItem()).toString();
		d.pickup = null;
		if (!Config.on("loot") || e == null) return;
		Config c = Config.get();
		d.count = st.getCount();
		d.rank = rank(st, d.id);
		d.name = c.lootName > 0 ? st.getName() : null;
		d.water = e.isTouchingWater();
		if (e.isOnGround() || d.water) d.landed = LANDED.computeIfAbsent(e, k -> age < 3 ? -100f : age);
		else if (e.getVelocity().lengthSquared() > 0.004) {
			LANDED.remove(e);
			d.landed = -1;
		} else d.landed = LANDED.getOrDefault(e, -1f);
	}

	public static int rank(ItemStack st, String id) {
		int r = st.getRarity().ordinal();
		if (id.contains("netherite") || id.contains("spawner")) r = Math.max(r, 2);
		if (id.endsWith("elytra") || id.endsWith(":mace") || id.contains("nether_star") || id.contains("enchanted_golden_apple")) r = 3;
		if (id.contains("diamond") || id.contains("golden_apple") || id.contains("shulker_box") || id.endsWith("end_crystal") || id.contains("totem"))
			r = Math.max(r, 1);
		return Math.min(3, r);
	}

	// ------------------------------------------------------------ Zeichnen
	/** @return true = fertig gezeichnet, false = Minecraft soll das Item selbst zeichnen */
	public static boolean draw(ItemEntityRenderState s, LootInfo d, MatrixStack m, OrderedRenderCommandQueue q, CameraRenderState cam) {
		if (s.itemRenderState.isEmpty()) return true;
		Config c = Config.get();
		boolean loot = Config.on("loot");
		float scale = Config.on("scale") ? c.lootScaleFor(d.id) : 1f;
		int style = loot ? c.lootStyle : 0;
		if (d.pickup != null) {
			pickup(s, d.pickup, d.pickupP, style, scale, m, q);
			return true;
		}
		if (loot) decor(s, d, m, q, cam, c, scale);
		// Aufploppen beim Erscheinen
		if (loot && c.lootPop && s.age < 6) scale *= pop(s.age / 6f);
		if (style == 0 && Math.abs(scale - 1f) < 0.001f) return false;
		Box b = s.itemRenderState.getModelBoundingBox();
		boolean solid = b.getLengthZ() > 0.2;
		float yaw = s.uniqueOffset;
		m.push();
		m.scale(scale, scale, scale);
		switch (style) {
			case 1 -> lying(s, d, b, solid, yaw, m, q);
			case 4 -> {
				float h = (float) b.getLengthY();
				m.translate(0f, h * (solid ? 0.42f : 0.36f), 0f);
				m.multiply(new Quaternionf().rotationY(yaw).rotateX(solid ? 0.3f : -0.62f).rotateZ(solid ? 0.35f : 0.2f));
				stack(s, b, m, q);
			}
			default -> {
				float t = s.age * 0.05f * c.lootSpeed;
				float bob = style == 5 ? 0f : style == 0 ? (float) Math.sin(s.age / 10f + yaw) * 0.1f + 0.1f
					: 0.09f + (float) Math.sin(t * 1.7f + yaw) * 0.045f;
				m.translate(0f, (float) b.getLengthY() / 2f + bob + 0.02f, 0f);
				if (style == 3) {
					Vector3f f = new Vector3f(0, 0, 1).rotate(cam.orientation);
					m.multiply(new Quaternionf().rotationY((float) Math.atan2(f.x, f.z)));
				} else if (style == 5) m.multiply(new Quaternionf().rotationY(yaw));
				else m.multiply(new Quaternionf().rotationY(style == 0 ? s.age / 20f + yaw : t * 0.9f + yaw));
				stack(s, b, m, q);
			}
		}
		m.pop();
		if (s.displayName != null) q.submitLabel(m, s.nameLabelPos, 0, s.displayName, !s.sneaking, s.light, s.squaredDistanceToCamera, cam);
		return true;
	}

	private static float pop(float t) {
		float u = Math.max(0f, Math.min(1f, t)) - 1f;
		return Math.max(0.05f, 1f + 2.4f * u * u * u + 1.4f * u * u);
	}

	/** Wie echt hingeworfen: dreht sich im Flug und legt sich nach der Landung flach hin. */
	private static void lying(ItemEntityRenderState s, LootInfo d, Box b, boolean solid, float yaw, MatrixStack m, OrderedRenderCommandQueue q) {
		boolean land = d.landed != -1;
		// Drehwinkel im Flug läuft stetig weiter und rastet nach der Landung auf der nächsten flachen Lage ein
		float speed = 0.33f, rest = solid ? 0f : -HALF_PI, step = solid ? HALF_PI : (float) Math.PI;
		float a0 = speed * (land ? Math.max(0f, d.landed) : s.age) + yaw, ang = a0, k = 0f;
		if (land) {
			float target = rest + step * (float) Math.ceil((a0 - rest) / step);
			k = Math.min(1f, Math.max(0f, (s.age - d.landed) / 5f));
			float e = 1f - (1f - k) * (1f - k);
			ang = a0 + (target - a0) * e;
		}
		float ly = (float) b.getLengthY(), lz = (float) b.getLengthZ();
		// Höhe der Mitte, damit das gedrehte Item genau aufliegt
		float half = (Math.abs((float) Math.cos(ang)) * ly + Math.abs((float) Math.sin(ang)) * lz) / 2f;
		float air = land ? (1f - k) * 0.12f : 0.12f;
		float float0 = d.water ? 0.05f + (float) Math.sin(s.age * 0.09f + yaw) * 0.04f : 0f;
		m.translate(0f, half + air + float0 + 0.004f + (yaw % 1f) * 0.006f, 0f);
		int n = Math.max(1, s.renderedAmount);
		RND.setSeed(s.seed);
		for (int i = 0; i < n; i++) {
			m.push();
			if (i > 0) {
				float r = solid ? 0.17f : 0.14f;
				m.translate((RND.nextFloat() * 2 - 1) * r, i * (solid ? 0.03f : Math.min(0.04f, lz) + 0.003f), (RND.nextFloat() * 2 - 1) * r);
			}
			m.multiply(new Quaternionf().rotationY(yaw * 3f + i * (solid ? 0.5f : 0.8f)).rotateX(ang));
			one(s, b, m, q);
			m.pop();
		}
	}

	private static void one(ItemEntityRenderState s, Box b, MatrixStack m, OrderedRenderCommandQueue q) {
		Vec3d c = b.getCenter();
		m.translate(-c.x, -c.y, -c.z);
		s.itemRenderState.render(m, q, s.light, OverlayTexture.DEFAULT_UV, s.outlineColor);
	}

	private static void stack(ItemEntityRenderState s, Box b, MatrixStack m, OrderedRenderCommandQueue q) {
		Vec3d c = b.getCenter();
		m.translate(-c.x, -c.y, -c.z);
		RND.setSeed(s.seed);
		ItemEntityRenderer.render(m, q, s.light, s, RND, b);
	}

	/** Aufgehobenes Item in der Pose der Pickup-Animation. */
	private static void pickup(ItemEntityRenderState s, PickupAnim.Pose o, float p, int style, float scale, MatrixStack m, OrderedRenderCommandQueue q) {
		Box b = s.itemRenderState.getModelBoundingBox();
		float up = Math.min(1f, p / 0.25f), half = (float) b.getLengthY() / 2f;
		m.push();
		m.scale(scale, scale, scale);
		// Unterseite bleibt beim Stauchen am Boden
		m.translate(0f, half * o.squash * o.scale + 0.02f, 0f);
		float w = o.scale / (float) Math.sqrt(Math.max(0.2f, o.squash));
		m.scale(w, o.scale * o.squash, w);
		// liegende Items richten sich beim Abheben auf
		float flat = style == 1 && b.getLengthZ() <= 0.2 ? -HALF_PI * (1f - up) : 0f;
		m.multiply(new Quaternionf().rotationY(s.uniqueOffset * (style == 1 ? 3f : 1f) + (style == 0 ? s.age / 20f : 0f) + o.spin).rotateX(flat));
		stack(s, b, m, q);
		m.pop();
	}

	// ------------------------------------------------------------ Leuchten, Strahl, Name
	private static void decor(ItemEntityRenderState s, LootInfo d, MatrixStack m, OrderedRenderCommandQueue q, CameraRenderState cam, Config c, float scale) {
		double dist = s.squaredDistanceToCamera;
		if (dist > 64 * 64) return;
		int col = COLORS[d.rank];
		float in = Math.min(1f, s.age / 8f), pulse = 0.85f + 0.15f * (float) Math.sin(s.age * 0.12f + s.uniqueOffset);
		boolean rare = d.rank > 0;
		if (d.landed != -1 && !d.water && (c.lootGlow == 2 || c.lootGlow == 1 && rare)) {
			float r = (rare ? 0.55f : 0.42f) * (0.7f + 0.3f * scale) * in;
			int cc = argb(col, (rare ? 0.75f : 0.35f) * pulse * in);
			m.push();
			m.translate(0f, 0.012f + (s.uniqueOffset % 1f) * 0.004f, 0f);
			quad(q, m, cc, -r, 0, -r, 0, 0, -r, 0, r, 0, 1, r, 0, r, 1, 1, r, 0, -r, 1, 0);
			m.pop();
		}
		if (c.lootBeam == 2 || c.lootBeam == 1 && rare) {
			float h = (rare ? 1.5f + 0.45f * d.rank : 1.1f) * in, w = (rare ? 0.13f + 0.02f * d.rank : 0.09f) * pulse;
			float yaw = (float) Math.atan2(cam.pos.x - s.x, cam.pos.z - s.z);
			m.push();
			m.multiply(new Quaternionf().rotationY(yaw));
			// breiter weicher Schein und heller Kern, nach oben auslaufend
			beam(q, m, w * 1.9f, h, argb(col, 0.38f * in));
			beam(q, m, w * 0.6f, h * 0.92f, argb(mix(col), 0.8f * in));
			m.pop();
		}
		if (c.lootName > 0 && d.name != null && dist < (c.lootName == 2 ? 10 * 10 : 14 * 14) && (c.lootName == 2 || looking(s, cam))) {
			MutableText t = Text.literal(d.count > 1 ? d.count + "x " : "").append(d.name.copy().withColor(col & 0xFFFFFF));
			q.submitLabel(m, new Vec3d(0, 0.42 + 0.25 * scale, 0), 0, t, true, FULL, dist, cam);
		}
	}

	private static void beam(OrderedRenderCommandQueue q, MatrixStack m, float w, float h, int col) {
		quad(q, m, col, -w, h, 0, 0, 0, -w, 0, 0, 0, 0.5f, w, 0, 0, 1, 0.5f, w, h, 0, 1, 0);
	}

	private static int argb(int rgb, float a) {
		return Math.max(0, Math.min(255, (int) (a * 255))) << 24 | rgb & 0xFFFFFF;
	}

	private static int mix(int rgb) {
		int r = (rgb >> 16 & 255) + 255 >> 1, g = (rgb >> 8 & 255) + 255 >> 1, b = (rgb & 255) + 255 >> 1;
		return r << 16 | g << 8 | b;
	}

	private static boolean looking(ItemEntityRenderState s, CameraRenderState cam) {
		Vector3f f = new Vector3f(0, 0, -1).rotate(cam.orientation);
		double dx = s.x - cam.pos.x, dy = s.y + 0.2 - cam.pos.y, dz = s.z - cam.pos.z;
		double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (l < 0.01) return false;
		double cos = (dx * f.x + dy * f.y + dz * f.z) / l;
		// höchstens etwa 0,45 Blöcke neben dem Fadenkreuz
		return cos > 0 && l * Math.sqrt(Math.max(0, 1 - cos * cos)) < 0.45;
	}

	/** Leuchtendes Viereck (4 Ecken je x,y,z,u,v), von beiden Seiten sichtbar. */
	private static void quad(OrderedRenderCommandQueue q, MatrixStack m, int col, float... v) {
		RenderLayer layer = RenderLayers.eyes(GLOW);
		q.getBatchingQueue(1).submitCustom(m, layer, (e, vc) -> {
			for (int i = 0; i < 4; i++) vertex(vc, e, col, v, i * 5);
		});
	}

	private static void vertex(VertexConsumer vc, MatrixStack.Entry e, int col, float[] v, int i) {
		vc.vertex(e, v[i], v[i + 1], v[i + 2]).color(col).texture(v[i + 3], v[i + 4]).overlay(OverlayTexture.DEFAULT_UV).light(FULL).normal(e, 0, 1, 0);
	}

}
