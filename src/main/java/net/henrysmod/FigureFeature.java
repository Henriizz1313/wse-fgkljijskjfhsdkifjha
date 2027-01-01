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
		return id.startsWith(OwnModels.OWN) ? OwnModels.get(id) : ready(Figures.find(id));
	}

	/** Solange eine Figur noch lädt, bleibt der normale Skin. */
	private static Figures.Figure ready(Figures.Figure f) {
		return f == null || f.mesh() == null ? null : f;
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
		return mc.world.getEntityById(ps.id) instanceof AbstractClientPlayerEntity p ? ready(Figures.find(Online.figure(p))) : null;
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
		FigMesh mesh = ((Figures.Figure) fig).mesh();
		FigRig.Bones b = bones(ps, model);
		// in Menüs zählt die Größe auf dem Bildschirm, in der Welt der Abstand
		var pm = m.peek().getPositionMatrix();
		float px = (float) Math.sqrt(pm.m00() * pm.m00() + pm.m01() * pm.m01() + pm.m02() * pm.m02());
		Baked.zoom = zoom(mc);
		float tall = menu ? 0 : Baked.zoom * 1.9f / (float) Math.sqrt(Math.max(.1, ps.squaredDistanceToCamera));
		boolean own = mc.player != null && ps.id == mc.player.getId();
		int lod = menu ? px > 110 ? 0 : 1 : tall > (own ? 180 : 450) ? 0 : tall > 150 ? 1 : 2;
		boolean flat = !menu && ps.squaredDistanceToCamera > 500;
		m.push();
		lift(m, state);
		for (FigMesh.Part part : mesh.lod[lod]) {
			if (!cape && part.mode == FigMesh.CAPE && part.bone == FigMesh.BODY || !wings && part.mode == FigMesh.WING) continue;
			FigRig.Job job = FigRig.start(part, b, m.peek().getPositionMatrix(), menu ? 1 : 0, menu ? -1 : 1, flat ? mean : 0xFFFFFF);
			submit(q, m, flat ? WHITE : atlas(), (e, vc) -> job.emit(sink(vc, light, over, menu)));
		}
		m.pop();
	}

	/** Bildpunkte je Block in einem Block Entfernung. */
	static float zoom(MinecraftClient mc) {
		return mc.getWindow().getFramebufferHeight() / (2 * (float) Math.tan(Math.toRadians(Math.max(10, mc.options.getFov().getValue()) / 2.0)));
	}

	private static void submit(OrderedRenderCommandQueue q, MatrixStack m, Identifier tex, OrderedRenderCommandQueue.Custom c) {
		q.getBatchingQueue(-1).submitCustom(m, RenderLayers.entityCutoutNoCull(tex), c);
	}

	private static FigRig.Sink sink(net.minecraft.client.render.VertexConsumer vc, int light, int over, boolean menu) {
		float dir = menu ? -1 : 1;
		// das Licht ist schon in der Farbe; die feste Richtung hält Minecrafts eigene Schattierung heraus
		return (x, y, z, argb, u, v, glow) -> vc.vertex(x, y, z, argb, u, v, over, glow ? FULL : light, 0f, dir, 0f);
	}

	private static Identifier atlas;
	private static int mean = 0xFFFFFF;

	/** Feine Muster (Stoff, Fell, Schuppen …) als Textur; wird einmal berechnet. */
	private static Identifier atlas() {
		if (atlas != null) return atlas;
		int[] a = FigShade.atlas();
		var img = new net.minecraft.client.texture.NativeImage(FigShade.AW, FigShade.AH, false);
		long s = 0;
		for (int i = 0; i < a.length; i++) {
			img.setColorArgb(i % FigShade.AW, i / FigShade.AW, 0xFF000000 | a[i]);
			s += a[i] & 255;
		}
		int k = (int) (s / a.length);
		mean = k << 16 | k << 8 | k;
		Identifier id = Identifier.of("henrysmod", "figuren_muster");
		MinecraftClient.getInstance().getTextureManager().registerTexture(id, new net.henrysmod.gui.SmoothTexture("henrysmod_figuren", img));
		return atlas = id;
	}

	private static void joint(FigRig.Bones b, int i, ModelPart p) {
		b.joint[i].set(p.originX, p.originY, p.originZ, p.pitch, p.yaw, p.roll);
	}

	private static float step(float a, float b, float x) {
		float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}

	/** Haltung vom Minecraft-Körper übernehmen und Ellbogen, Knie, Umhang, Schweif und Flügel dazu bewegen. */
	static FigRig.Bones bones(PlayerEntityRenderState ps, BipedEntityModel m) {
		FigRig.Bones b = new FigRig.Bones();
		joint(b, FigRig.BODY, m.body);
		joint(b, FigRig.HEAD, m.head);
		joint(b, FigRig.RARM, m.rightArm);
		joint(b, FigRig.LARM, m.leftArm);
		joint(b, FigRig.RLEG, m.rightLeg);
		joint(b, FigRig.LLEG, m.leftLeg);
		double t = Util.getMeasuringTimeMs() / 1000.0 + ps.id % 17;
		b.emote = Emotes.active(ps);
		b.ride = ps.hasVehicle;
		b.sneak = ps.isInSneakingPose && !b.ride && !b.emote;
		// gelaufen wird genau wie in Minecraft: gerade Beine, die Arme nur leicht gebeugt
		if (!b.emote && !b.ride) {
			// die Beine sind länger als beim Skin: so heben sich die Füße gleich hoch
			b.joint[FigRig.RLEG].pitch *= .855f;
			b.joint[FigRig.LLEG].pitch *= .855f;
		}
		float[] go = Emotes.stride(ps);
		float walk = b.emote ? go[1] : Math.min(1, ps.limbSwingAmplitude);
		if (b.ride) b.kr = b.kl = 1.25f;
		if (b.emote && !(m.rightLeg.pitch < -1.1f && m.leftLeg.pitch < -1.1f)) {
			b.kr = Math.max(0, -m.rightLeg.pitch - .25f) * .9f * (1 - go[0]);
			b.kl = Math.max(0, -m.leftLeg.pitch - .25f) * .9f * (1 - go[0]);
			b.joint[FigRig.RLEG].pitch *= 1 - .145f * go[0];
			b.joint[FigRig.LLEG].pitch *= 1 - .145f * go[0];
		}
		// weit gehobene Arme (Bogen, Schild, Schlag) bleiben fast gestreckt
		float bend = .16f;
		b.er = bend * (1 - .8f * step(.9f, 1.5f, Math.abs(m.rightArm.pitch)));
		b.el = bend * (1 - .8f * step(.9f, 1.5f, Math.abs(m.leftArm.pitch)));
		b.cape = .07f + walk * .75f + (float) Math.sin(t * (1.8 + walk * 4)) * (.03f + walk * .07f) + (b.ride ? .5f : 0);
		b.tail = (float) Math.sin(t * (2.0 + walk * 4)) * (.20f + walk * .14f);
		b.tailUp = (float) Math.sin(t * 1.3) * .05f + walk * .18f + (b.ride ? .9f : 0);
		b.wing = .12f + (float) Math.sin(t * (1.9 + walk * 3)) * .22f;
		b.solve();
		return b;
	}

	/** Beim Handstand und bei Liegestützen sind die Arme der Figur länger als die vom Minecraft-Körper. */
	private static void lift(MatrixStack m, Object state) {
		String id = Emotes.current(state);
		if ("handstand".equals(id)) m.translate(0, 5 / 16f, 0);
		else if ("pushup".equals(id)) m.translate(0, 0, 2 / 16f);
	}

	/** Verschiebt m in die Hand der Figur (side 0 = rechts); false = normaler Skin. */
	public static boolean hand(Object state, BipedEntityModel model, int side, MatrixStack m) {
		if (!(shown(state) instanceof Figures.Figure)) return false;
		place(m, bones((PlayerEntityRenderState) state, model).hand(side));
		return true;
	}

	/** Verschiebt m so auf den Kopf der Figur, dass Hüte für den eckigen Kopf passen; false = normaler Skin. */
	static boolean head(Object state, BipedEntityModel model, MatrixStack m) {
		if (!(shown(state) instanceof Figures.Figure f)) return false;
		float k = f.mesh().hat;
		place(m, new Matrix4f(bones((PlayerEntityRenderState) state, model).head()).translate(0, 24.7f - f.mesh().top + 8 * k, .2f).scale(k));
		return true;
	}

	/** Lage in Pixeln auf einen Stapel in Blöcken anwenden. */
	private static void place(MatrixStack m, Matrix4f px) {
		m.multiplyPositionMatrix(new Matrix4f().scale(1 / 16f).mul(px).scale(16));
	}

	static void part(OrderedRenderCommandQueue q, MatrixStack m, Baked.Part part, double t, float walk, int light, int over, boolean menu, boolean cull) {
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
		if (fig instanceof Figures.Figure f) {
			arm.resetTransform();
			arm.roll = right ? 0.1f : -0.1f;
			m.push();
			arm.applyTransform(m);
			int side = right ? -1 : 1;
			for (FigMesh.Part p : f.mesh().lod[0]) {
				if (p.bone != FigMesh.ARM || p.pos.length == 0 || FigRig.side(p) != (right ? 0 : 1)) continue;
				FigRig.Job job = FigRig.start(p, new Matrix4f(m.peek().getPositionMatrix()).scale(1.12f / 16).translate(-side * 5.2f, -3.6f, 0), null, null, 0, 1, 0xFFFFFF);
				submit(q, m, atlas(), (e, vc) -> job.emit(sink(vc, light, OverlayTexture.DEFAULT_UV, false)));
			}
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
