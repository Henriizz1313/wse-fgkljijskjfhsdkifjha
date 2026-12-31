package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Zeichnet die gewählte 3D-Figur anstelle des Skins; sie macht alle Bewegungen des Spielers mit. */
@SuppressWarnings({"rawtypes", "unchecked"})
public class FigureFeature extends FeatureRenderer {
	/** Vorschau im Menü: Zustand → Figur ("" = normaler Skin). */
	public static final Map<EntityRenderState, String> PREVIEW = Collections.synchronizedMap(new WeakHashMap<>());
	private static final Identifier WHITE = Identifier.of("henrysmod", "textures/cosmetic/white.png");
	private static final int FULL = 0xF000F0;
	private static final boolean SHADERS = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");
	/** Drehpunkte der Teile beim normalen Spieler. */
	private static final Map<String, float[]> USUAL = Map.of("head", new float[]{0, 0, 0}, "body", new float[]{0, 0, 0},
		"rarm", new float[]{-5, 2, 0}, "larm", new float[]{5, 2, 0}, "rleg", new float[]{-1.9f, 12, 0}, "lleg", new float[]{1.9f, 12, 0});

	public FigureFeature(FeatureRendererContext ctx) {
		super(ctx);
	}

	private static Object load(String id) {
		if (id == null || id.isEmpty()) return null;
		return id.startsWith(OwnModels.OWN) ? OwnModels.get(id) : Figures.find(id);
	}

	/** Die Figur, die dieser Spieler gerade trägt, oder null für den normalen Skin. */
	public static Object shown(Object state) {
		if (!(state instanceof PlayerEntityRenderState ps)) return null;
		String pv = PREVIEW.get(ps);
		if (pv != null) return load(pv);
		MinecraftClient mc = MinecraftClient.getInstance();
		// Unsichtbare zeigen nie eine Figur; beim Leuchten bleibt der Skin, damit der Umriss stimmt
		if (mc.player == null || mc.world == null || ps.invisible || ps.hasOutline() || !Config.on("figures")) return null;
		if (ps.id == mc.player.getId()) return load(Config.get().figure);
		return mc.world.getEntityById(ps.id) instanceof AbstractClientPlayerEntity p ? Figures.find(Online.figure(p)) : null;
	}

	/** Verdeckt die Figur die Rüstung? */
	public static boolean hidesArmor(Object state) {
		return !Config.get().figArmor && shown(state) != null;
	}

	private static String current(PlayerEntityRenderState ps) {
		String pv = PREVIEW.get(ps);
		return pv != null ? pv : Config.get().figure;
	}

	private static ModelPart bone(BipedEntityModel m, String part) {
		return switch (part) {
			case "head" -> m.head;
			case "rarm" -> m.rightArm;
			case "larm" -> m.leftArm;
			case "rleg" -> m.rightLeg;
			case "lleg" -> m.leftLeg;
			default -> m.body;
		};
	}

	@Override
	public void render(MatrixStack m, OrderedRenderCommandQueue q, int light, EntityRenderState state, float yaw, float pitch) {
		Object fig = shown(state);
		if (fig == null) return;
		PlayerEntityRenderState ps = (PlayerEntityRenderState) state;
		MinecraftClient mc = MinecraftClient.getInstance();
		boolean menu = PREVIEW.containsKey(state) || state.light == FULL;
		BipedEntityModel model = (BipedEntityModel) getContextModel();
		int over = OverlayTexture.getUv(0, ps.hurt);
		if (fig instanceof OwnModels.Ready own) {
			own(q, m, own, model, current(ps), ps.limbSwingAnimationProgress, Math.min(1, ps.limbSwingAmplitude), light, over, menu);
			return;
		}
		// ein echtes Cape, eine Elytra oder Cosmetic-Flügel ersetzen den Umhang und die Flügel der Figur
		boolean cape = true, wings = true;
		if (mc.world != null && mc.world.getEntityById(ps.id) instanceof AbstractClientPlayerEntity p) {
			boolean ely = p.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA), self = p == mc.player;
			Cosmetics.Profile c = CosmeticFeature.PREVIEW.get(state);
			if (c == null && Config.on("cosmetics")) c = self ? Cosmetics.Profile.of(Config.get()) : Online.profile(p);
			cape = !ely && (c == null || Cosmetics.find(Cosmetics.CAPES, c.cosCape) == null) && !(ps.capeVisible && ps.skinTextures != null && ps.skinTextures.cape() != null);
			wings = !ely && (c == null || Cosmetics.find(Cosmetics.WINGS, c.cosWings) == null);
		}
		double t = Util.getMeasuringTimeMs() / 1000.0 + ps.id % 17;
		float walk = Math.min(1, ps.limbSwingAmplitude);
		for (Map.Entry<String, Models.Model> e : ((Figures.Figure) fig).parts().entrySet()) {
			m.push();
			bone(model, e.getKey()).applyTransform(m);
			m.scale(1 / 16f, 1 / 16f, 1 / 16f);
			for (Baked.Part part : Baked.of(e.getValue())) {
				if (!cape && part.group().equals("cape") || !wings && part.group().startsWith("wing")) continue;
				part(q, m, part, t, walk, light, over, menu, true);
			}
			m.pop();
		}
	}

	private static void part(OrderedRenderCommandQueue q, MatrixStack m, Baked.Part part, double t, float walk, int light, int over, boolean menu, boolean cull) {
		m.push();
		float[] pv = part.pivot();
		if (pv != null) {
			float[] a = pose(part.group(), t, walk);
			m.translate(pv[0], pv[1] + a[3], pv[2]);
			m.multiply(new Quaternionf().rotationYXZ((float) Math.toRadians(a[1]), (float) Math.toRadians(a[0]), (float) Math.toRadians(a[2])));
			m.scale(a[4], a[4], a[4]);
			m.translate(-pv[0], -pv[1], -pv[2]);
		}
		float dir = menu ? -1f : 1f;
		boolean front = cull && !menu && !SHADERS;
		Baked.Mesh body = part.body(), glow = part.glow();
		q.getBatchingQueue(-1).submitCustom(m, RenderLayers.entityCutoutNoCull(WHITE), (e, vc) -> Baked.pick(body, e, menu, 0.5f).draw(vc, e, dir, light, -1, front, over));
		if (glow != null) {
			int k = Math.round((0.5f + 0.25f * (float) Math.sin(t * 2.4)) * 255);
			q.getBatchingQueue(1).submitCustom(m, RenderLayers.entityTranslucentEmissive(WHITE), (e, vc) -> Baked.pick(glow, e, menu, 0.9f).draw(vc, e, dir, FULL, k, false, OverlayTexture.DEFAULT_UV));
		}
		m.pop();
	}

	/** Bewegung einer Gruppe: Drehung x, y, z in Grad, Höhe, Größe. */
	private static float[] pose(String g, double t, float walk) {
		float s = (float) Math.sin(t * 2);
		if (g.startsWith("sway")) {
			double k = g.charAt(4) * 1.7;
			return new float[]{(float) Math.sin(t * 1.6 + k) * 5 + walk * 8, 0, (float) Math.sin(t * 2 + k) * 6, 0, 1};
		}
		return switch (g) {
			case "cape" -> new float[]{5 + walk * 42 + (float) Math.sin(t * (2 + walk * 5)) * (2 + walk * 4), 0, 0, 0, 1};
			case "tail" -> new float[]{(float) Math.sin(t * 1.3) * 3, (float) Math.sin(t * (2.2 + walk * 4)) * (12 + walk * 8), 0, 0, 1};
			case "wingL" -> new float[]{0, -28 - (float) Math.sin(t * (2 + walk * 3)) * 13, 0, 0, 1};
			case "wingR" -> new float[]{0, 28 + (float) Math.sin(t * (2 + walk * 3)) * 13, 0, 0, 1};
			case "float" -> new float[]{0, (float) (t * 20 % 360), 0, s * 0.5f, 1};
			case "spin" -> new float[]{4, (float) (t * 70 % 360), 0, 0, 1};
			case "gear" -> new float[]{0, 0, (float) (t * 50 % 360), 0, 1};
			case "hop" -> new float[]{0, 0, s * 3, -Math.abs((float) Math.sin(t * 2.6)) * 1.1f, 1};
			case "puff" -> {
				float k = (float) (t * 0.7 % 1);
				yield new float[]{0, 0, 0, -k * 5, 1.1f - 0.7f * k};
			}
			default -> new float[]{0, 0, 0, 0, 1};
		};
	}

	/** Eigenes Modell: Teile mit Drehpunkt bewegen sich wie der Spieler, der Rest folgt dem Körper. */
	private static void own(OrderedRenderCommandQueue q, MatrixStack m, OwnModels.Ready own, BipedEntityModel model, String id, float step, float walk, int light, int over, boolean menu) {
		float[] set = Config.get().figSet(id);
		boolean limbs = !own.pivots.isEmpty();
		m.push();
		m.translate(0, 1.5f, 0);
		m.multiply(new Quaternionf().rotationY((float) Math.toRadians(set[0])));
		m.scale(set[1], set[1], set[1]);
		// ohne Gelenke: beim Laufen leicht hüpfen und wippen
		if (!limbs) {
			m.translate(0, -Math.abs((float) Math.sin(step * 0.66f)) * 0.09f * walk, 0);
			m.multiply(new Quaternionf().rotationZ((float) Math.sin(step * 0.66f) * 0.07f * walk));
		}
		m.translate(0, -1.5f, 0);
		for (Map.Entry<String, List<OwnModels.Mesh>> e : own.parts.entrySet()) {
			float[] pv = own.pivots.get(e.getKey()), us = USUAL.get(e.getKey());
			m.push();
			if (limbs) {
				if (pv == null) pv = us;
				m.translate((pv[0] - us[0]) / 16, (pv[1] - us[1]) / 16, (pv[2] - us[2]) / 16);
				bone(model, e.getKey()).applyTransform(m);
			}
			m.scale(1 / 16f, 1 / 16f, 1 / 16f);
			if (limbs) m.translate(-pv[0], -pv[1], -pv[2]);
			for (OwnModels.Mesh k : e.getValue()) draw(q, m, k, light, over, menu);
			m.pop();
		}
		m.pop();
	}

	private static void draw(OrderedRenderCommandQueue q, MatrixStack m, OwnModels.Mesh k, int light, int over, boolean menu) {
		float dir = menu ? -1f : 1f;
		q.getBatchingQueue(-1).submitCustom(m, RenderLayers.entityCutoutNoCull(k.tex), (e, vc) -> {
			Matrix4f a = e.getPositionMatrix();
			for (int i = 0; i < k.n; i++) {
				float x = k.pos[i * 3], y = k.pos[i * 3 + 1], z = k.pos[i * 3 + 2];
				vc.vertex(a.m00() * x + a.m10() * y + a.m20() * z + a.m30(), a.m01() * x + a.m11() * y + a.m21() * z + a.m31(), a.m02() * x + a.m12() * y + a.m22() * z + a.m32(),
					k.col[i], k.uv[i * 2], k.uv[i * 2 + 1], over, light, 0f, dir, 0f);
			}
		});
	}

	/** Arm in der Ich-Ansicht; false = normalen Arm zeichnen. */
	public static boolean arm(OrderedRenderCommandQueue q, MatrixStack m, int light, ModelPart arm, boolean right) {
		if (!Config.on("figures")) return false;
		Object fig = load(Config.get().figure);
		String part = right ? "rarm" : "larm";
		if (fig instanceof Figures.Figure f && f.parts().get(part) != null) {
			arm.resetTransform();
			arm.roll = right ? 0.1f : -0.1f;
			m.push();
			arm.applyTransform(m);
			m.scale(1 / 16f, 1 / 16f, 1 / 16f);
			double t = Util.getMeasuringTimeMs() / 1000.0;
			for (Baked.Part p : Baked.of(f.parts().get(part))) part(q, m, p, t, 0, light, OverlayTexture.DEFAULT_UV, false, false);
			m.pop();
			return true;
		}
		if (fig instanceof OwnModels.Ready own && own.parts.get(part) != null && own.pivots.get(part) != null) {
			float[] pv = own.pivots.get(part);
			float s = Config.get().figSet(Config.get().figure)[1];
			arm.resetTransform();
			arm.roll = right ? 0.1f : -0.1f;
			m.push();
			arm.applyTransform(m);
			m.scale(s / 16f, s / 16f, s / 16f);
			m.translate(-pv[0], -pv[1], -pv[2]);
			for (OwnModels.Mesh k : own.parts.get(part)) draw(q, m, k, light, OverlayTexture.DEFAULT_UV, false);
			m.pop();
			return true;
		}
		return false;
	}
}
