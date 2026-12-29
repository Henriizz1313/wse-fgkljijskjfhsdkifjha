package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.joml.Quaternionf;

/**
 * Zeichnet Cape (3D, animiert, leuchtend), Flügel, animierte Kopf-Cosmetics und das Schulter-Pet
 * an deinem eigenen Spieler (nur für dich sichtbar).
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class CosmeticFeature extends FeatureRenderer {
	private static final int FULL_LIGHT = 0xF000F0;
	private static final Identifier WHITE = tex("white");

	/** Vorschau-Profile: Render-Zustand -> Cosmetics (für die Avatar-Karten im Menü). */
	public static final java.util.Map<EntityRenderState, Cosmetics.Profile> PREVIEW = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

	public CosmeticFeature(FeatureRendererContext ctx) {
		super(ctx);
	}

	// Weich nachgezogene Bewegungswerte, damit nichts springt oder zittert.
	private static float capeSwing, capeSide, wingSpeed = 2f;
	private static double wingPhase, lastT = -1;
	/** Spieler, der gerade gezeichnet wird. */
	private static net.minecraft.client.network.AbstractClientPlayerEntity cur;
	/** Bewegungszustand (Cape, Flügelschlag) je Spieler. */
	private static final java.util.Map<Integer, double[]> MOTION = new java.util.HashMap<>();
	/** Wie weit das Cape auf Flügelhöhe vom Rücken absteht (wird beim Cape-Zeichnen berechnet). */
	private static float capeBulge;
	/** Trägt der gerade gezeichnete Spieler Flügel? Dann liegt das Cape oben flach am Rücken. */
	private static boolean wingsOn;

	private static Identifier tex(String name) {
		return Baked.keep("t:", name, k -> Identifier.of("henrysmod", "textures/cosmetic/" + k + ".png"));
	}

	private static void updateMotion(MinecraftClient mc, double t) {
		double dt = lastT < 0 ? 0 : Math.max(0, Math.min(0.1, t - lastT));
		lastT = t;
		if (dt <= 0) return;
		net.minecraft.util.math.Vec3d v = cur.getVelocity();
		double yaw = Math.toRadians(cur.bodyYaw);
		double fwd = -v.x * Math.sin(yaw) + v.z * Math.cos(yaw);
		double side = v.x * Math.cos(yaw) + v.z * Math.sin(yaw);
		double horiz = Math.sqrt(v.x * v.x + v.z * v.z);
		double vy = cur.isOnGround() ? 0 : v.y;
		float targetSwing = (float) (Math.max(0, fwd) * 190 + Math.max(0, -vy) * 35 + (cur.isSneaking() ? 12 : 0));
		targetSwing = Math.max(0f, Math.min(70f, targetSwing));
		float targetSide = (float) Math.max(-8, Math.min(8, side * 45));
		float k = (float) (1 - Math.exp(-dt * 6));
		capeSwing += (targetSwing - capeSwing) * k;
		capeSide += (targetSide - capeSide) * k;
		float targetSpeed = (float) (1.7 + Math.min(1.0, horiz / 0.28) * 1.9);
		wingSpeed += (targetSpeed - wingSpeed) * (float) (1 - Math.exp(-dt * 2));
		wingPhase = (wingPhase + dt * wingSpeed) % (Math.PI * 2);
	}

	/** Helligkeit 0..1 als Graustufen-Farbe für die Leucht-Ebene. */
	private static int glowColor(float k) {
		int a = Math.max(0, Math.min(255, Math.round(k * 255)));
		return (a << 24) | 0xFFFFFF;
	}

	/** Leuchtende Formen blenden durchsichtig aus statt dunkel zu werden (sonst sieht man vor hellem Himmel schwarze Streifen). */
	private static boolean soft;
	/** Wird die Figur gerade für ein Menü gezeichnet? */
	private static boolean inMenu;

	private static int tint(int col, float k) {
		if (soft && k < 1f) return (Math.round((col >>> 24) * Math.max(0f, k)) << 24) | (col & 0xFFFFFF);
		int r = Math.min(255, Math.round(((col >> 16) & 255) * k));
		int g = Math.min(255, Math.round(((col >> 8) & 255) * k));
		int b = Math.min(255, Math.round((col & 255) * k));
		return (col & 0xFF000000) | (r << 16) | (g << 8) | b;
	}

	@Override
	public void render(MatrixStack m, OrderedRenderCommandQueue queue, int light, EntityRenderState state, float yawUnused, float pitchUnused) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!(state instanceof PlayerEntityRenderState ps) || mc.player == null || mc.world == null) return;
		if (!Config.on("cosmetics")) return;
		// eigener Spieler: Cosmetics aus der Config; andere Mod-Nutzer: Cosmetics vom Online-Server
		boolean self = ps.id == mc.player.getId();
		net.minecraft.entity.Entity en = self ? mc.player : mc.world.getEntityById(ps.id);
		if (!(en instanceof net.minecraft.client.network.AbstractClientPlayerEntity pl)) return;
		Cosmetics.Profile pv = PREVIEW.get(state);
		Cosmetics.Profile cfg = pv != null ? pv : self ? Cosmetics.Profile.of(Config.get()) : Online.profile(pl.getName().getString());
		if (cfg == null) return;
		cur = pl;
		if (self) Baked.zoom = mc.getWindow().getFramebufferHeight() / (2 * (float) Math.tan(Math.toRadians(Math.max(10, mc.options.getFov().getValue()) / 2.0)));
		// Figuren in Menüs haben immer volles Block- und Himmelslicht
		inMenu = pv != null || state.light == FULL_LIGHT;
		BipedEntityModel model = (BipedEntityModel) this.getContextModel();
		double t = Util.getMeasuringTimeMs() / 1000.0;
		// Die letzten beiden Parameter von render() sind Kopf-Drehung und Blickwinkel, NICHT die Laufgeschwindigkeit.
		double[] mo = MOTION.computeIfAbsent(ps.id, k -> new double[]{0, 0, 2, 0, -1});
		capeSwing = (float) mo[0];
		capeSide = (float) mo[1];
		wingSpeed = (float) mo[2];
		wingPhase = mo[3];
		lastT = mo[4];
		updateMotion(mc, t);
		mo[0] = capeSwing;
		mo[1] = capeSide;
		mo[2] = wingSpeed;
		mo[3] = wingPhase;
		mo[4] = lastT;
		if (MOTION.size() > 200) MOTION.clear();
		boolean chest = !cur.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isEmpty();

		Cosmetics.Item cape = Cosmetics.find(Cosmetics.CAPES, cfg.cosCape);
		wingsOn = Cosmetics.find(Cosmetics.WINGS, cfg.cosWings) != null;
		if (cape != null) {
			m.push();
			model.body.applyTransform(m);
			m.translate(0f, 0f, chest ? 0.19f : 0.13f);
			m.multiply(new Quaternionf().rotationZ((float) Math.toRadians(capeSide)));
			cape(queue, m, cape, t, light);
			m.pop();
		}

		Cosmetics.Item wings = Cosmetics.find(Cosmetics.WINGS, cfg.cosWings);
		if (wings != null) {
			// Zweiteiliger Flügelschlag: innerer Teil schlägt, äußerer Teil faltet leicht verzögert nach
			float inner = (float) Math.toRadians(30 + Math.sin(wingPhase) * 17);
			float fold = (float) Math.toRadians(12 + Math.sin(wingPhase - 0.9) * 15);
			float roll = (float) Math.toRadians(7 + Math.sin(wingPhase + 0.4) * 5);
			float pulse = 0.88f + 0.12f * (float) Math.sin(t * 1.6);
			// Mit Cape: Flügel sitzen außen auf dem Cape und etwas weiter auseinander, damit das Cape in der Mitte sichtbar bleibt
			// fest am Körper: nur knapp über dem (oben flach anliegenden) Cape
			float wz = cape != null ? (chest ? 0.19f : 0.13f) + Math.min(capeBulge, 0.05f) + 0.055f + 0.02f : (chest ? 0.2f : 0.15f);
			float wx = cape != null ? 0.1f : 0.05f;
			for (int side = -1; side <= 1; side += 2) {
				m.push();
				model.body.applyTransform(m);
				m.translate(side * wx, 0.2f, wz);
				m.multiply(new Quaternionf().rotationY(-side * inner));
				m.multiply(new Quaternionf().rotationZ(-side * roll));
				wing(queue, m, tex(wings.tex()), side, fold, 0xFFFFFFFF, light, false);
				wing(queue, m, tex(wings.tex() + "_glow"), side, fold, glowColor(pulse), FULL_LIGHT, true);
				m.pop();
			}
		}

		Cosmetics.Item head = Cosmetics.find(Cosmetics.HEAD, cfg.cosHead);
		if (head != null) {
			m.push();
			model.head.applyTransform(m);
			Models.Model hm = Baked.keep("h:", head.id(), Models::head);
			boolean helmet = !cur.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD).isEmpty();
			if (hm != null) renderModel(queue, m, hm, t, light, cfg.cosHeadSpin, helmet);
			else if (head.id().startsWith("bandana_")) bandana(queue, m, head, t, light, helmet);
			else {
				boolean floats = head.id().endsWith("halo") || head.id().equals("crystal") || head.id().equals("orbit");
				if (helmet && !floats) overHelmet(m);
				head(queue, m, head, t, light);
			}
			m.pop();
		}

		Cosmetics.Item aura = Cosmetics.find(Cosmetics.AURA, cfg.cosAura);
		if (aura != null && "3d".equals(aura.tex()) && (pv != null || !self || Config.get().cosAuraF5 && !ownView())) {
			int ac = cfg.cosAuraColor != 0 ? (0xFF000000 | cfg.cosAuraColor) : aura.color();
			soft = true;
			try {
				aura3d(queue, m, aura.id(), ac, Math.max(0.4f, Math.min(2.2f, cfg.cosAuraSize)), t);
			} finally {
				soft = false;
			}
		}

		Cosmetics.Item ov = Cosmetics.find(Cosmetics.OVERLAYS, cfg.cosOverlay);
		if (ov != null) overlay(queue, m, model, ov, t, slim(mc), mc, cfg.cosOvSpeed, cfg.cosOvStrength);

		// mehrere Accessoires: was am selben Platz sitzt, rückt etwas nach außen und dreht sich leicht weg
		int[] used = new int[3];
		for (Cosmetics.Item acc : Cosmetics.accessories(cfg.cosAcc)) {
			Models.Acc ac = Baked.keep("a:", acc.id(), Models::acc);
			if (ac != null) {
				m.push();
				model.body.applyTransform(m);
				m.scale(1 / 16f, 1 / 16f, 1 / 16f);
				float armor = chest ? 1f : 0f;
				switch (ac.anchor()) {
					case "back" -> m.translate(0f, 0f, armor + (cape != null ? 1f : 0f) + used[0]++ * 1.5f);
					case "diag" -> {
						int k = used[1]++;
						m.translate(0f, 5.5f, armor + (cape != null ? 1f : 0f) + (used[0] > 0 ? 2f : 0f) + k * 0.9f);
						m.multiply(new Quaternionf().rotationZ((float) Math.toRadians(diagonal(k))));
					}
					case "chest" -> m.translate(0f, 0f, -armor - used[2]++ * 0.35f);
					case "belt" -> m.translate(0f, 0f, 0f);
					default -> {
					}
				}
				renderBoxes(queue, m, ac.model(), t, light);
				m.pop();
			} else if (acc.id().startsWith("minime_")) {
				miniMe(queue, m, model, acc.id(), t, light, mc);
			} else {
				boolean hip = cfg.cosSwordSide;
				Models.Sword sw = Baked.keep(hip ? "sh:" : "sb:", acc.id(), k -> Models.sword(k, hip));
				if (sw != null) {
					m.push();
					model.body.applyTransform(m);
					if (cfg.cosSwordSide) {
						// an der rechten Hüfte (Spieler-rechts = -x) in einer Scheide: Griff vorne oben, Klinge schräg nach hinten unten
						m.translate(-0.31f - (chest ? 0.03f : 0f), 0.68f, 0f);
						m.multiply(new Quaternionf().rotationX((float) Math.toRadians(62 + Math.sin(t * 2.5) * 1.5)));
						m.multiply(new Quaternionf().rotationZ((float) Math.toRadians(8)));
						m.scale(1 / 16f, 1 / 16f, 1 / 16f);
						m.translate(0f, -5.5f, 0f);
					} else {
						int k = used[1]++;
						m.translate(0f, 0.38f, (chest ? 0.2f : 0.16f) + (cape != null ? 0.06f : 0f) + (used[0] > 0 ? 0.12f : 0f) + k * 0.055f);
						m.multiply(new Quaternionf().rotationZ((float) Math.toRadians(diagonal(k) + 3)));
						m.scale(1 / 16f, 1 / 16f, 1 / 16f);
						m.translate(0f, -15f, 0.6f);
					}
					renderBoxes(queue, m, sw.model(), t, light);
					if (cfg.cosSwordSide) renderBoxes(queue, m, Baked.keep("ss:", acc.id(), k -> Models.sheath(sw)), t, light);
					else swordFx(queue, m, sw, t);
					m.pop();
				}
			}
		}

		Cosmetics.Item pet = Cosmetics.find(Cosmetics.PETS, cfg.cosPet);
		if (pet != null) {
			m.push();
			model.body.applyTransform(m);
			// rechte Schulter (Spieler-rechts = -x)
			m.translate(-0.36f, -0.005f, 0.02f);
			pet(queue, m, Baked.keep("p:", pet.id(), PetModels::get), t, light, cfg.cosPetColor, Math.max(0.5f, Math.min(2f, cfg.cosPetSize)));
			m.pop();
		}
	}

	/** Winkel für das k-te schräge Teil auf dem Rücken: erst über Kreuz, dann aufgefächert. */
	private static float diagonal(int k) {
		return k == 0 ? 35 : k == 1 ? -35 : (k % 2 == 0 ? 1 : -1) * (k < 4 ? 62 : 14);
	}

	// ------------------------------------------------------------ Grundformen
	private static void vtx(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float u, float v, int col, int light) {
		put(vc, e, x, y, z, u, v, col, light, -1f);
	}

	/** Richtung zum Licht: in der Welt +1, in Menü-Vorschauen (dort ist das Licht gespiegelt) -1. */
	private static float lightDir = 1f;

	/** Eckpunkt geschlossener Körper, deren Flächen nach außen zeigen: volles Licht auf der sichtbaren Seite. */
	private static void lit(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, int col, int light) {
		put(vc, e, x, y, z, 0.5f, 0.5f, col, light, lightDir);
	}

	/** Lichtrichtung immer senkrecht, unabhängig davon, wie das Teil gedreht ist. */
	private static void put(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float u, float v, int col, int light, float up) {
		org.joml.Matrix4f m = e.getPositionMatrix();
		// ein Aufruf statt sechs: diesen Weg schreiben Minecraft und Sodium direkt in den Speicher
		vc.vertex(m.m00() * x + (m.m10() * y + (m.m20() * z + m.m30())), m.m01() * x + (m.m11() * y + (m.m21() * z + m.m31())), m.m02() * x + (m.m12() * y + (m.m22() * z + m.m32())),
			col, u, v, OverlayTexture.DEFAULT_UV, light, 0f, up, 0f);
	}

	private static void quadOut(VertexConsumer vc, MatrixStack.Entry e, float[] a, float[] b, float[] c, float[] d, int ca, int cb, int cc, int cd, int light) {
		lit(vc, e, a[0], a[1], a[2], ca, light);
		lit(vc, e, b[0], b[1], b[2], cb, light);
		lit(vc, e, c[0], c[1], c[2], cc, light);
		lit(vc, e, d[0], d[1], d[2], cd, light);
	}

	private static void quad(VertexConsumer vc, MatrixStack.Entry e, float[] a, float[] b, float[] c, float[] d, int col, int light) {
		vtx(vc, e, a[0], a[1], a[2], a[3], a[4], col, light);
		vtx(vc, e, b[0], b[1], b[2], b[3], b[4], col, light);
		vtx(vc, e, c[0], c[1], c[2], c[3], c[4], col, light);
		vtx(vc, e, d[0], d[1], d[2], d[3], d[4], col, light);
	}

	private static void quad2(VertexConsumer vc, MatrixStack.Entry e, float[] a, float[] b, float[] c, float[] d, int col, int light) {
		quad(vc, e, a, b, c, d, col, light);
		quad(vc, e, d, c, b, a, col, light);
	}

	private static float[] p(float x, float y, float z, float u, float v) {
		return new float[]{x, y, z, u, v};
	}

	/** Gefüllte, schattierte Box (Farbe über die weiße Textur). */
	private static void box(VertexConsumer vc, MatrixStack.Entry e, float x0, float y0, float z0, float x1, float y1, float z1, int col, int light) {
		int top = col, side1 = tint(col, 0.86f), side2 = tint(col, 0.74f), bot = tint(col, 0.6f);
		quad(vc, e, p(x0, y0, z0, 0, 0), p(x0, y0, z1, 0, 1), p(x1, y0, z1, 1, 1), p(x1, y0, z0, 1, 0), top, light);
		quad(vc, e, p(x0, y1, z0, 0, 0), p(x1, y1, z0, 1, 0), p(x1, y1, z1, 1, 1), p(x0, y1, z1, 0, 1), bot, light);
		quad(vc, e, p(x0, y0, z0, 0, 0), p(x1, y0, z0, 1, 0), p(x1, y1, z0, 1, 1), p(x0, y1, z0, 0, 1), side1, light);
		quad(vc, e, p(x0, y0, z1, 0, 0), p(x0, y1, z1, 0, 1), p(x1, y1, z1, 1, 1), p(x1, y0, z1, 1, 0), side1, light);
		quad(vc, e, p(x0, y0, z0, 0, 0), p(x0, y1, z0, 0, 1), p(x0, y1, z1, 1, 1), p(x0, y0, z1, 1, 0), side2, light);
		quad(vc, e, p(x1, y0, z0, 0, 0), p(x1, y0, z1, 1, 0), p(x1, y1, z1, 1, 1), p(x1, y1, z0, 0, 1), side2, light);
	}

	private static final int OVERLAY_ORDER = 8;
	private static final boolean SHADERS = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");

	private static void submit(OrderedRenderCommandQueue q, MatrixStack m, RenderLayer layer, java.util.function.BiConsumer<MatrixStack.Entry, VertexConsumer> draw) {
		final float dir = inMenu ? -1f : 1f;
		// Leuchtendes merkt sich keine Tiefe: immer zuletzt, sonst wird es von Cape oder Flügeln dahinter übermalt
		q.getBatchingQueue(layer.getRenderPipeline().isWriteDepth() ? 0 : 1).submitCustom(m, layer, (e, vc) -> {
			lightDir = dir;
			soft = layer == RenderLayers.eyes(WHITE);
			try {
				draw.accept(e, vc);
			} finally {
				soft = false;
			}
		});
	}

	/** Fertiges Modellteil. Undurchsichtiges kommt vor allem anderen und ohne das teure Sortieren jeder Fläche. */
	private static void submit(OrderedRenderCommandQueue q, MatrixStack m, Baked.Mesh mesh, int light) {
		// in Menüs gibt es kein Auge im Nullpunkt, und Shader-Mods zeichnen auch aus Sicht der Sonne
		final boolean front = mesh.opaque && !inMenu && !SHADERS;
		final float dir = inMenu ? -1f : 1f;
		q.getBatchingQueue(mesh.opaque ? -1 : 0).submitCustom(m, mesh.opaque ? RenderLayers.entityCutoutNoCull(WHITE) : RenderLayers.entityTranslucent(WHITE), (e, vc) -> Baked.pick(mesh, e, dir < 0, 0.5f).draw(vc, e, dir, light, -1, front));
	}

	// ------------------------------------------------------------ Cape
	/**
	 * Cape wie bei "Wavy Capes", aber mit Dicke: 16 Streifen, eine Welle läuft durch den Stoff.
	 * Außenseite zeigt das animierte Bild, darüber liegt die Leucht-Ebene, Innenseite und Kanten sind dunkler.
	 */
	private static void cape(OrderedRenderCommandQueue q, MatrixStack m, Cosmetics.Item cape, double t, int light) {
		final int n = 16;
		final float seg = 1f / n, hw = 0.3125f, th = 0.055f;
		float move = Math.min(1f, capeSwing / 45f);
		float amp = 2.5f + move * 7f;
		double speed = 2.4 + move * 4.0;
		float[] ys = new float[n + 1], zs = new float[n + 1];
		float base = 5f + capeSwing;
		for (int i = 0; i < n; i++) {
			float f = (float) i / n;
			float a = base * (0.75f + 0.5f * f) + (float) Math.sin(t * speed - i * 0.55) * amp * (0.25f + f);
			a = Math.max(0f, Math.min(95f, a));
			// mit Flügeln: oberer Teil bleibt flach am Rücken (unter den Flügeln), weht erst darunter
			if (wingsOn && ys[i] < 0.45f) a = Math.min(a, 6f);
			double r = Math.toRadians(a);
			ys[i + 1] = ys[i] + seg * (float) Math.cos(r);
			zs[i + 1] = zs[i] + seg * (float) Math.sin(r);
		}
		// Abstand des Capes vom Rücken auf Flügelhöhe (y bis 0.4) für die Flügel merken
		float bulge = 0;
		for (int i = 0; i <= n; i++) if (ys[i] <= 0.42f) bulge = Math.max(bulge, zs[i]);
		capeBulge = bulge;
		double ft = t * Cosmetics.CAPE_FPS;
		int frame = (int) Math.floor(ft) % Cosmetics.CAPE_FRAMES, next = (frame + 1) % Cosmetics.CAPE_FRAMES;
		float mixK = (float) (ft - Math.floor(ft));
		mixK = mixK * mixK * (3 - 2 * mixK);
		// halbes Texel Abstand zum Nachbarbild, damit die weiche Filterung nicht ins nächste Bild blutet
		float fs = 1f / Cosmetics.CAPE_FRAMES, inset = 0.5f / (Cosmetics.CAPE_H * Cosmetics.CAPE_FRAMES);
		float v0f = frame * fs + inset, v1f = next * fs + inset;
		float fv = fs - 2 * inset;
		float pulse = 0.9f + 0.1f * (float) Math.sin(t * 1.8);
		Identifier base0 = tex(cape.tex()), glow = tex(cape.tex() + "_glow");

		submit(q, m, RenderLayers.entityTranslucent(base0), (e, vc) -> {
			for (int i = 0; i < n; i++) {
				float va = v0f + fv * i / n, vb = v0f + fv * (i + 1) / n;
				float y0 = ys[i], y1 = ys[i + 1], zo0 = zs[i] + th, zo1 = zs[i + 1] + th, zi0 = zs[i], zi1 = zs[i + 1];
				// Außenseite (von hinten sichtbar), je nach Neigung leicht schattiert -> Stoff wirkt plastischer
				float slope = (zs[i + 1] - zs[i]) / seg;
				int sh = tint(0xFFFFFFFF, 0.82f + 0.18f * (float) Math.cos(slope * 1.4f) + (i == 0 ? 0f : 0.04f * (float) Math.sin(i * 0.9 + t * 2)));
				quad2(vc, e, p(-hw, y0, zo0, 0, va), p(-hw, y1, zo1, 0, vb), p(hw, y1, zo1, 1, vb), p(hw, y0, zo0, 1, va), sh, light);
				// Innenseite, gespiegelt und abgedunkelt
				quad2(vc, e, p(-hw, y0, zi0, 1, va), p(-hw, y1, zi1, 1, vb), p(hw, y1, zi1, 0, vb), p(hw, y0, zi0, 0, va), 0xFF6A6A70, light);
				// Seitenkanten mit dem Randfarbton
				quad2(vc, e, p(-hw, y0, zi0, 0.004f, va), p(-hw, y1, zi1, 0.004f, vb), p(-hw, y1, zo1, 0.004f, vb), p(-hw, y0, zo0, 0.004f, va), 0xFFB0B0B0, light);
				quad2(vc, e, p(hw, y0, zi0, 0.996f, va), p(hw, y1, zi1, 0.996f, vb), p(hw, y1, zo1, 0.996f, vb), p(hw, y0, zo0, 0.996f, va), 0xFFB0B0B0, light);
			}
			float yb = ys[n], zb = zs[n], vEnd = v0f + fv * 0.995f;
			quad2(vc, e, p(-hw, yb, zb, 0, vEnd), p(hw, yb, zb, 1, vEnd), p(hw, yb, zb + th, 1, vEnd), p(-hw, yb, zb + th, 0, vEnd), 0xFFA0A0A0, light);
			quad2(vc, e, p(-hw, 0, 0, 0, v0f), p(hw, 0, 0, 1, v0f), p(hw, 0, th, 1, v0f), p(-hw, 0, th, 0, v0f), 0xFFA0A0A0, light);
		});
		// nächstes Bild weich darüber einblenden statt hart umzuschalten
		final float mk = mixK;
		submit(q, m, RenderLayers.entityTranslucent(base0), (e, vc) -> {
			int c = (Math.round(mk * 255) << 24) | 0xFFFFFF;
			for (int i = 0; i < n; i++) {
				float va = v1f + fv * i / n, vb = v1f + fv * (i + 1) / n;
				float y0 = ys[i], y1 = ys[i + 1], z0 = zs[i] + th + 0.006f, z1 = zs[i + 1] + th + 0.006f;
				quad(vc, e, p(-hw, y0, z0, 0, va), p(-hw, y1, z1, 0, vb), p(hw, y1, z1, 1, vb), p(hw, y0, z0, 1, va), c, light);
			}
		});
		submit(q, m, RenderLayers.entityTranslucentEmissive(glow), (e, vc) -> {
			for (int pass = 0; pass < 2; pass++) {
				float vs = pass == 0 ? v0f : v1f, w = pass == 0 ? 1 - mk : mk, off = pass == 0 ? 0.012f : 0.015f;
				int gc = glowColor(pulse * w);
				for (int i = 0; i < n; i++) {
					float va = vs + fv * i / n, vb = vs + fv * (i + 1) / n;
					float y0 = ys[i], y1 = ys[i + 1], z0 = zs[i] + th + off, z1 = zs[i + 1] + th + off;
					quad(vc, e, p(-hw, y0, z0, 0, va), p(-hw, y1, z1, 0, vb), p(hw, y1, z1, 1, vb), p(hw, y0, z0, 1, va), gc, FULL_LIGHT);
				}
			}
		});
	}

	// ------------------------------------------------------------ Flügel
	/**
	 * Ein Flügel aus zwei Teilen: Bild 128x128, Ansatz links bei (2, 80), Gelenk bei der Bildmitte.
	 * side = +1 links, -1 rechts (gespiegelt). fold = wie weit der äußere Teil nach hinten knickt.
	 */
	private static void wing(OrderedRenderCommandQueue q, MatrixStack m, Identifier tex, int side, float fold, int col, int light, boolean glow) {
		final float s = 1.15f, top = -s * 0.625f, bot = s * 0.375f, rootU = 2f / 128f;
		float xa = -rootU * s * side, xm = (0.5f - rootU) * s * side, xb = (1f - rootU) * s * side;
		RenderLayer layer = glow ? RenderLayers.entityTranslucentEmissive(tex) : RenderLayers.entityTranslucent(tex);
		float zo = glow ? 0.012f : 0f;
		submit(q, m, layer, (e, vc) -> quad2(vc, e, p(xa, top, zo, 0, 0), p(xa, bot, zo, 0, 1), p(xm, bot, zo, 0.5f, 1), p(xm, top, zo, 0.5f, 0), col, light));
		m.push();
		m.translate(xm, 0f, 0f);
		m.multiply(new Quaternionf().rotationY(-side * fold));
		m.translate(-xm, 0f, 0f);
		submit(q, m, layer, (e, vc) -> quad2(vc, e, p(xm, top, zo, 0.5f, 0), p(xm, bot, zo, 0.5f, 1), p(xb, bot, zo, 1, 1), p(xb, top, zo, 1, 0), col, light));
		m.pop();
	}

	// ------------------------------------------------------------ Kopf
	private static void head(OrderedRenderCommandQueue q, MatrixStack m, Cosmetics.Item it, double t, int light) {
		float pulse = 0.6f + 0.4f * (float) Math.sin(t * 3);
		int col = it.color();
		switch (it.id()) {
			case "halo" -> {
				m.translate(0f, -0.82f + (float) Math.sin(t * 2) * 0.025f, 0f);
				m.multiply(new Quaternionf().rotationX((float) Math.toRadians(8 * Math.sin(t * 1.3))));
				m.multiply(new Quaternionf().rotationY((float) (t * 0.6)));
				// poliertes Gold, das von innen leuchtet
				torus(q, m, 0.27f, 0.028f, 0xFFE8B43A, 0xFFFFF4C8, 0.9f, FULL_LIGHT, false);
				torus(q, m, 0.27f, 0.05f, (Math.round(70 * pulse) << 24) | 0xFFE066, 0, 0, FULL_LIGHT, true);
			}
			case "obsidian_halo" -> {
				m.translate(0f, -0.82f + (float) Math.sin(t * 2) * 0.025f, 0f);
				m.multiply(new Quaternionf().rotationX((float) Math.toRadians(6 * Math.sin(t * 1.1))));
				m.multiply(new Quaternionf().rotationY((float) (t * 0.5)));
				// tiefschwarzes, glänzendes Obsidian mit lila Schimmer und weißem Glanzlicht
				torus(q, m, 0.27f, 0.034f, 0xFF0E0A16, 0xFFD8C8FF, 1f, light | 0x00A0, false);
				torus(q, m, 0.27f, 0.052f, (Math.round(55 * pulse) << 24) | 0x8A3CFF, 0, 0, FULL_LIGHT, true);
				// glühende Splitter wie bei weinendem Obsidian
				for (int i = 0; i < 6; i++) {
					double a = i * Math.PI / 3 + t * 0.3;
					float x = (float) Math.cos(a) * 0.27f, z = (float) Math.sin(a) * 0.27f;
					float k = 0.5f + 0.5f * (float) Math.sin(t * 3 + i * 1.7);
					float sz = 0.012f + 0.008f * k;
					glowBox(q, m, x - sz, -0.036f - sz, z - sz, x + sz, -0.036f + sz, z + sz, 0xFFB46CFF, 0.6f + 0.4f * k);
				}
			}
			case "frost_halo" -> {
				m.translate(0f, -0.82f + (float) Math.sin(t * 2) * 0.025f, 0f);
				m.multiply(new Quaternionf().rotationX((float) Math.toRadians(6 * Math.sin(t * 1.2))));
				m.multiply(new Quaternionf().rotationY((float) (t * 0.5)));
				// klares Eis: durchscheinend hellblau, weiße Glanzkante
				torus(q, m, 0.27f, 0.03f, 0xD08FD0F0, 0xFFFFFFFF, 1f, FULL_LIGHT, false);
				torus(q, m, 0.27f, 0.05f, (Math.round(60 * pulse) << 24) | 0x9FE4FF, 0, 0, FULL_LIGHT, true);
				// Eiskristalle stehen nach oben und unten aus dem Ring
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4;
					float x = (float) Math.cos(a) * 0.27f, z = (float) Math.sin(a) * 0.27f;
					float hh = i % 2 == 0 ? 0.09f : 0.055f;
					m.push();
					m.translate(x, 0f, z);
					m.multiply(new Quaternionf().rotationY((float) -a));
					octa(q, m, 0.018f, hh, 0xE0DFF6FF, FULL_LIGHT, false);
					octa(q, m, 0.018f, hh, Math.round(90 * pulse) << 24 | 0xBFEFFF, FULL_LIGHT, true);
					m.pop();
				}
			}
			case "crown" -> {
				m.translate(0f, -0.5f, 0f);
				band(q, m, 0.29f, 0.12f, col, light);
				spikes(q, m, -0.12f, 0.29f, tint(col, 1.1f), light);
				int[] gems = {0xFFFF3B3B, 0xFF3DB7FF, 0xFF4ADE80, 0xFFB055FF};
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4;
					float x = (float) Math.cos(a) * 0.3f, z = (float) Math.sin(a) * 0.3f;
					glowBox(q, m, x - 0.025f, -0.085f, z - 0.025f, x + 0.025f, -0.035f, z + 0.025f, gems[i % 4], pulse);
				}
			}
			case "crystal" -> {
				m.translate(0f, -0.95f + (float) Math.sin(t * 2) * 0.05f, 0f);
				m.multiply(new Quaternionf().rotationY((float) (t * 1.6)));
				octa(q, m, 0.12f, 0.2f, col, light, false);
				octa(q, m, 0.12f, 0.2f, tint(col, pulse), FULL_LIGHT, true);
				for (int i = 0; i < 3; i++) {
					double a = t * 2.5 + i * Math.PI * 2 / 3;
					float x = (float) Math.cos(a) * 0.22f, z = (float) Math.sin(a) * 0.22f, y = (float) Math.sin(a * 2) * 0.05f;
					glowBox(q, m, x - 0.018f, y - 0.018f, z - 0.018f, x + 0.018f, y + 0.018f, z + 0.018f, col, 1f);
				}
			}
			case "horns" -> {
				for (int side = -1; side <= 1; side += 2) {
					final int sd = side;
					submit(q, m, RenderLayers.entityTranslucent(WHITE), (e, vc) -> {
						for (int k = 0; k < 6; k++) {
							float s = 0.07f - k * 0.01f;
							float x = sd * (0.2f + k * 0.035f), y = -0.5f - k * 0.055f, z = -0.05f + k * k * 0.006f;
							int c = k < 4 ? tint(0xFF5A0F14, 1f + k * 0.12f) : 0xFF1A0A0A;
							box(vc, e, x - s, y - 0.035f, z - s, x + s, y + 0.035f, z + s, c, light);
						}
					});
					float tx = sd * (0.2f + 5 * 0.035f), ty = -0.5f - 5 * 0.055f, tz = -0.05f + 25 * 0.006f;
					glowBox(q, m, tx - 0.02f, ty - 0.06f, tz - 0.02f, tx + 0.02f, ty - 0.02f, tz + 0.02f, 0xFFFF5A1A, pulse);
				}
			}
			case "orbit" -> {
				for (int i = 0; i < 5; i++) {
					double a = t * 1.8 + i * Math.PI * 2 / 5;
					float x = (float) Math.cos(a) * 0.45f, z = (float) Math.sin(a) * 0.45f;
					float y = -0.35f + (float) Math.sin(a * 2 + t) * 0.08f;
					m.push();
					m.translate(x, y, z);
					m.multiply(new Quaternionf().rotationY((float) (t * 4 + i)));
					octa(q, m, 0.035f, 0.05f, col, FULL_LIGHT, false);
					octa(q, m, 0.035f, 0.05f, tint(col, pulse), FULL_LIGHT, true);
					m.pop();
				}
			}
			default -> { // Flammenkrone
				m.translate(0f, -0.5f, 0f);
				for (int i = 0; i < 10; i++) {
					double a = i * Math.PI * 2 / 10;
					float flick = 0.75f + 0.25f * (float) Math.sin(t * 9 + i * 1.7);
					float h = 0.16f * flick, w = 0.06f;
					float cx = (float) Math.cos(a) * 0.29f, cz = (float) Math.sin(a) * 0.29f;
					float tx = (float) -Math.sin(a) * w, tz = (float) Math.cos(a) * w;
					int c1 = 0xFFFF5A1A, c2 = 0xFFFFE066;
					for (int pass = 0; pass < 2; pass++) {
						RenderLayer layer = pass == 0 ? RenderLayers.entityTranslucent(WHITE) : RenderLayers.eyes(WHITE);
						int lt = pass == 0 ? light : FULL_LIGHT;
						float k = pass == 0 ? 1f : pulse;
						submit(q, m, layer, (e, vc) -> {
							vtx(vc, e, cx - tx, 0, cz - tz, 0, 1, tint(c1, k), lt);
							vtx(vc, e, cx + tx, 0, cz + tz, 1, 1, tint(c1, k), lt);
							vtx(vc, e, cx, -h, cz, 0.5f, 0, tint(c2, k), lt);
							vtx(vc, e, cx, -h, cz, 0.5f, 0, tint(c2, k), lt);
							vtx(vc, e, cx, -h, cz, 0.5f, 0, tint(c2, k), lt);
							vtx(vc, e, cx + tx, 0, cz + tz, 1, 1, tint(c1, k), lt);
							vtx(vc, e, cx - tx, 0, cz - tz, 0, 1, tint(c1, k), lt);
							vtx(vc, e, cx, -h, cz, 0.5f, 0, tint(c2, k), lt);
						});
					}
				}
			}
		}
	}

	private static void glowBox(OrderedRenderCommandQueue q, MatrixStack m, float x0, float y0, float z0, float x1, float y1, float z1, int col, float k) {
		submit(q, m, RenderLayers.entityTranslucent(WHITE), (e, vc) -> box(vc, e, x0, y0, z0, x1, y1, z1, col, FULL_LIGHT));
		submit(q, m, RenderLayers.eyes(WHITE), (e, vc) -> box(vc, e, x0, y0, z0, x1, y1, z1, tint(col, k), FULL_LIGHT));
	}

	/**
	 * Glatter Ring (Torus) mit echter Rundung: Licht von oben, Glanzlicht, dunkle Unterseite.
	 * spec = Farbe des Glanzlichts, gloss 0..1 = wie stark es glänzt. glow = leuchtende Hülle.
	 */
	private static void torus(OrderedRenderCommandQueue q, MatrixStack m, float big, float tube, int col, int spec, float gloss, int light, boolean glow) {
		submit(q, m, glow ? RenderLayers.eyes(WHITE) : RenderLayers.entityTranslucent(WHITE), (e, vc) -> {
			int su = 64, sv = 14;
			for (int i = 0; i < su; i++) {
				double a0 = Math.PI * 2 * i / su, a1 = Math.PI * 2 * (i + 1) / su;
				for (int j = 0; j < sv; j++) {
					double b0 = Math.PI * 2 * j / sv, b1 = Math.PI * 2 * (j + 1) / sv;
					float[] p00 = tp(big, tube, a0, b0), p10 = tp(big, tube, a1, b0), p11 = tp(big, tube, a1, b1), p01 = tp(big, tube, a0, b1);
					if (glow) quad2(vc, e, p00, p10, p11, p01, col, light);
					else quadOut(vc, e, p00, p10, p11, p01, shadeT(col, spec, gloss, a0, b0), shadeT(col, spec, gloss, a1, b0), shadeT(col, spec, gloss, a1, b1), shadeT(col, spec, gloss, a0, b1), light);
				}
			}
		});
	}

	private static float[] tp(float big, float tube, double a, double b) {
		float r = big + tube * (float) Math.cos(b);
		return p(r * (float) Math.cos(a), -tube * (float) Math.sin(b), r * (float) Math.sin(a), 0.5f, 0.5f);
	}

	/** Farbe eines Torus-Punkts: Normale nach oben = hell, nach unten = dunkel, plus scharfes Glanzlicht. */
	private static int shadeT(int col, int spec, float gloss, double a, double b) {
		float up = (float) Math.sin(b); // 1 = oben
		float out = (float) Math.cos(b);
		float diff = 0.45f + 0.55f * Math.max(0f, up * 0.8f + out * 0.35f);
		int c = tint(col, diff);
		// Glanzlicht: schmale helle Linie oben-außen, wandert leicht um den Ring
		float hl = (float) Math.pow(Math.max(0, up * 0.75f + out * 0.45f + 0.08f * Math.sin(a * 2)), 14) * gloss;
		int base = Models.Util.mixColor(c, 0xFF000000 | (spec & 0xFFFFFF), Math.min(1f, hl));
		return (col & 0xFF000000) | (base & 0xFFFFFF);
	}

	/** Flacher Ring auf Höhe 0. */
	private static void ring(OrderedRenderCommandQueue q, MatrixStack m, float r, float width, int col, int light, boolean glow) {
		submit(q, m, glow ? RenderLayers.eyes(WHITE) : RenderLayers.entityTranslucent(WHITE), (e, vc) -> {
			int seg = 32;
			float ri = r - width;
			for (int i = 0; i < seg; i++) {
				double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
				float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
				quad2(vc, e, p(c0 * ri, 0, s0 * ri, 0, 0), p(c0 * r, 0, s0 * r, 0, 1), p(c1 * r, 0, s1 * r, 1, 1), p(c1 * ri, 0, s1 * ri, 1, 0), col, light);
				// etwas Höhe, damit der Ring von der Seite sichtbar ist
				quad2(vc, e, p(c0 * r, -0.02f, s0 * r, 0, 0), p(c0 * r, 0.02f, s0 * r, 0, 1), p(c1 * r, 0.02f, s1 * r, 1, 1), p(c1 * r, -0.02f, s1 * r, 1, 0), col, light);
			}
		});
	}

	/** Senkrechtes Band (Krone) von y=0 nach oben. */
	private static void band(OrderedRenderCommandQueue q, MatrixStack m, float r, float h, int col, int light) {
		submit(q, m, RenderLayers.entityTranslucent(WHITE), (e, vc) -> {
			int seg = 24;
			for (int i = 0; i < seg; i++) {
				double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
				float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
				int shade = tint(col, 0.8f + 0.2f * (float) Math.abs(Math.cos(a0)));
				quad2(vc, e, p(c0 * r, 0, s0 * r, 0, 1), p(c0 * r, -h, s0 * r, 0, 0), p(c1 * r, -h, s1 * r, 1, 0), p(c1 * r, 0, s1 * r, 1, 1), shade, light);
			}
		});
	}

	/** Zacken der Krone. */
	private static void spikes(OrderedRenderCommandQueue q, MatrixStack m, float y, float r, int col, int light) {
		submit(q, m, RenderLayers.entityTranslucent(WHITE), (e, vc) -> {
			int n = 8;
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n, aw = Math.PI / n * 0.6;
				float cl = (float) Math.cos(a - aw), sl = (float) Math.sin(a - aw), cr = (float) Math.cos(a + aw), sr = (float) Math.sin(a + aw);
				float ct = (float) Math.cos(a), st = (float) Math.sin(a);
				float tip = y - 0.12f;
				quad2(vc, e, p(cl * r, y, sl * r, 0, 1), p(cr * r, y, sr * r, 1, 1), p(ct * r, tip, st * r, 0.5f, 0), p(ct * r, tip, st * r, 0.5f, 0), col, light);
			}
		});
	}

	/** Doppelpyramide (Kristall). */
	private static void octa(OrderedRenderCommandQueue q, MatrixStack m, float w, float h, int col, int light, boolean glow) {
		submit(q, m, glow ? RenderLayers.eyes(WHITE) : RenderLayers.entityTranslucent(WHITE), (e, vc) -> {
			float[][] ring = {{w, 0, 0}, {0, 0, w}, {-w, 0, 0}, {0, 0, -w}};
			for (int i = 0; i < 4; i++) {
				float[] a = ring[i], b = ring[(i + 1) % 4];
				int c = tint(col, i % 2 == 0 ? 1f : 0.8f);
				if (!glow) {
					int cb = tint(c, 0.75f), ct = tint(c, 1.15f);
					quadOut(vc, e, p(a[0], 0, a[2], 0, 1), p(b[0], 0, b[2], 1, 1), p(0, -h, 0, 0.5f, 0), p(0, -h, 0, 0.5f, 0), c, c, ct, ct, light);
					quadOut(vc, e, p(b[0], 0, b[2], 1, 0), p(a[0], 0, a[2], 0, 0), p(0, h * 0.8f, 0, 0.5f, 1), p(0, h * 0.8f, 0, 0.5f, 1), c, c, cb, cb, light);
					continue;
				}
				quad2(vc, e, p(a[0], 0, a[2], 0, 1), p(b[0], 0, b[2], 1, 1), p(0, -h, 0, 0.5f, 0), p(0, -h, 0, 0.5f, 0), c, light);
				quad2(vc, e, p(a[0], 0, a[2], 0, 0), p(b[0], 0, b[2], 1, 0), p(0, h * 0.8f, 0, 0.5f, 1), p(0, h * 0.8f, 0, 0.5f, 1), tint(c, 0.75f), light);
			}
		});
	}

	// ------------------------------------------------------------ 3D-Auren
	private static void glow(OrderedRenderCommandQueue q, MatrixStack m, java.util.function.BiConsumer<MatrixStack.Entry, VertexConsumer> draw) {
		submit(q, m, RenderLayers.eyes(WHITE), draw);
	}

	/** Leuchtendes Band auf dem Boden (Höhe y) von (x0,z0) nach (x1,z1). */
	private static void flatLine(VertexConsumer vc, MatrixStack.Entry e, float x0, float z0, float x1, float z1, float y, float w, int col) {
		float dx = x1 - x0, dz = z1 - z0, l = (float) Math.sqrt(dx * dx + dz * dz) + 1e-6f;
		float nx = -dz / l * w, nz = dx / l * w;
		quad2(vc, e, p(x0 + nx, y, z0 + nz, 0, 0), p(x1 + nx, y, z1 + nz, 1, 0), p(x1 - nx, y, z1 - nz, 1, 1), p(x0 - nx, y, z0 - nz, 0, 1), col, FULL_LIGHT);
	}

	/** Dünner Strahl zwischen zwei Punkten (drei gekreuzte Bänder, von überall sichtbar). */
	private static void beam(VertexConsumer vc, MatrixStack.Entry e, float ax, float ay, float az, float bx, float by, float bz, float w, int col) {
		float[][] off = {{w, 0, 0}, {0, w, 0}, {0, 0, w}};
		for (float[] o : off)
			quad2(vc, e, p(ax - o[0], ay - o[1], az - o[2], 0, 0), p(bx - o[0], by - o[1], bz - o[2], 1, 0), p(bx + o[0], by + o[1], bz + o[2], 1, 1),
				p(ax + o[0], ay + o[1], az + o[2], 0, 1), col, FULL_LIGHT);
	}

	/** Kleine leuchtende Kugel. */
	private static void cube(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float s, int col) {
		Baked.orb(vc, e, x, y, z, s * 1.15f, col, soft, lightDir, lightDir > 0 && !SHADERS);
	}

	/** Glattes, gewölbtes Herz (Breite etwa 2 * s), blickt nach z. */
	private static void heart3(VertexConsumer vc, MatrixStack.Entry e, float s, int col, int hi) {
		int n = 28;
		for (int side = -1; side <= 1; side += 2)
			for (int ring = 0; ring < 3; ring++) {
				float r0 = ring / 3f, r1 = (ring + 1) / 3f, z0 = side * s * 0.34f * (float) Math.sqrt(1 - r0 * r0), z1 = side * s * 0.34f * (float) Math.sqrt(Math.max(0, 1 - r1 * r1));
				int c0 = Ui3.lerp(hi, col, r0), c1 = Ui3.lerp(hi, col, r1);
				for (int i = 0; i < n; i++) {
					float[] a = heartPt(i * Math.PI * 2 / n, s), b = heartPt((i + 1) * Math.PI * 2 / n, s);
					quadG(vc, e, p(a[0] * r0, a[1] * r0, z0, 0, 0), p(b[0] * r0, b[1] * r0, z0, 1, 0), p(b[0] * r1, b[1] * r1, z1, 1, 1), p(a[0] * r1, a[1] * r1, z1, 0, 1), c0, c0, c1, c1, FULL_LIGHT);
				}
			}
	}

	private static float[] heartPt(double a, float s) {
		double sn = Math.sin(a);
		return new float[]{(float) (sn * sn * sn) * s, (float) (-(13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 16) * s};
	}

	private static double h01(int i, int k) {
		int h = i * 374761393 + k * 668265263;
		h = (h ^ (h >>> 13)) * 1274126177;
		return ((h ^ (h >>> 16)) & 0xFFFF) / 65535.0;
	}

	/** Kleine Figuren, die um dich kreisen: n Stück, Radius r, Tempo, Höhenstreuung. Alle schauen in Flugrichtung. */
	private static void minis(OrderedRenderCommandQueue q, MatrixStack m, double t, int n, float r, float speed, float spread, java.util.function.IntFunction<String> kind) {
		for (int i = 0; i < n; i++) {
			double a = t * speed + i * Math.PI * 2 / n;
			String k = kind.apply(i);
			m.push();
			m.translate((float) Math.cos(a) * r, -1.05f + spread * ((float) h01(i, 7) - 0.5f) + 0.07f * (float) Math.sin(t * 1.8 + i * 1.7), (float) Math.sin(a) * r);
			boolean fish = k.startsWith("fish"), bat = k.equals("bat");
			m.multiply(new Quaternionf().rotationY((float) (-a + (fish ? Math.PI / 2 : bat ? Math.PI : Math.PI / 2))));
			if (bat) m.multiply(new Quaternionf().rotationX((float) (0.25 * Math.sin(t * 9 + i))));
			else if (fish) m.multiply(new Quaternionf().rotationY((float) (0.2 * Math.sin(t * 6 + i))));
			else if (k.equals("flake")) m.multiply(new Quaternionf().rotationZ((float) (t * 0.8 + i)));
			else if (!k.equals("star")) m.multiply(new Quaternionf().rotationZ((float) (0.22 * Math.sin(t * 1.6 + i * 2))));
			float sc = 1 / 22f;
			m.scale(sc, bat ? sc * (0.8f + 0.35f * (float) Math.sin(t * 12 + i)) : sc, sc);
			renderBoxes(q, m, ModelsNew.mini(k), t, FULL_LIGHT);
			m.pop();
		}
	}

	/** Echte 3D-Auren um den Spieler; Farbe und Größe kommen aus den Einstellungen. Koordinaten: y = 0 Füße, nach oben negativ. */
	/** Ich-Ansicht im Spiel; andere Mods zeichnen dort manchmal den eigenen Körper mit. Im Inventar bleibt die Aura zu sehen. */
	private static boolean ownView() {
		var mc = net.minecraft.client.MinecraftClient.getInstance();
		return mc.currentScreen == null && mc.options.getPerspective().isFirstPerson();
	}

	private static void aura3d(OrderedRenderCommandQueue q, MatrixStack m, String id, int col, float size, double t) {
		m.push();
		m.translate(0f, 1.5f, 0f);
		m.scale(size, size, size);
		int white = 0xFFFFFFFF, light = Ui3.lerp(col, white, 0.55f);
		float pulse = 0.75f + 0.25f * (float) Math.sin(t * 2.4);
		switch (id) {
			case "glow_rings" -> {
				for (int k = 0; k < 3; k++) {
					m.push();
					m.translate(0f, -0.35f - k * 0.65f + (float) Math.sin(t * 1.3 + k) * 0.08f, 0f);
					m.multiply(new Quaternionf().rotationY((float) (t * (0.9 + k * 0.4) * (k % 2 == 0 ? 1 : -1))));
					m.multiply(new Quaternionf().rotationX((float) (0.35 * Math.sin(t * 0.8 + k * 2))));
					ring(q, m, 0.72f - k * 0.06f, 0.035f, tint(col, pulse), FULL_LIGHT, true);
					ring(q, m, 0.72f - k * 0.06f, 0.012f, light, FULL_LIGHT, true);
					m.pop();
				}
			}
			case "helix" -> glow(q, m, (e, vc) -> {
				for (int s = 0; s < 2; s++)
					for (int i = 0; i < 48; i++) {
						double f = i / 48.0, a = f * Math.PI * 5 + t * 2.2 + s * Math.PI;
						float r = 0.62f, y = (float) (-f * 2.1);
						float k = (float) Math.sin(f * Math.PI);
						cube(vc, e, (float) Math.cos(a) * r, y, (float) Math.sin(a) * r, 0.03f + 0.015f * k, tint(s == 0 ? col : light, 0.35f + 0.65f * k));
					}
			});
			case "magic_circle" -> {
				m.push();
				m.multiply(new Quaternionf().rotationY((float) (t * 0.6)));
				glow(q, m, (e, vc) -> {
					int c1 = tint(col, pulse);
					for (int i = 0; i < 48; i++) {
						double a0 = i * Math.PI / 24, a1 = (i + 1) * Math.PI / 24;
						flatLine(vc, e, (float) Math.cos(a0) * 1.05f, (float) Math.sin(a0) * 1.05f, (float) Math.cos(a1) * 1.05f, (float) Math.sin(a1) * 1.05f, -0.02f, 0.025f, c1);
						flatLine(vc, e, (float) Math.cos(a0) * 0.82f, (float) Math.sin(a0) * 0.82f, (float) Math.cos(a1) * 0.82f, (float) Math.sin(a1) * 0.82f, -0.02f, 0.015f, c1);
						if (i % 2 == 0) flatLine(vc, e, (float) Math.cos(a0) * 0.86f, (float) Math.sin(a0) * 0.86f, (float) Math.cos(a0) * 1.0f, (float) Math.sin(a0) * 1.0f, -0.021f, 0.012f, light);
					}
					for (int i = 0; i < 6; i++) {
						double a0 = i * Math.PI / 3, a1 = a0 + Math.PI * 2 / 3;
						flatLine(vc, e, (float) Math.cos(a0) * 0.82f, (float) Math.sin(a0) * 0.82f, (float) Math.cos(a1) * 0.82f, (float) Math.sin(a1) * 0.82f, -0.022f, 0.014f, c1);
					}
				});
				m.pop();
				m.push();
				m.multiply(new Quaternionf().rotationY((float) (-t * 1.4)));
				glow(q, m, (e, vc) -> {
					for (int i = 0; i < 8; i++) {
						double a = i * Math.PI / 4;
						float x = (float) Math.cos(a) * 1.25f, z = (float) Math.sin(a) * 1.25f, y = -0.15f - (float) Math.abs(Math.sin(t * 2 + i)) * 0.15f;
						cube(vc, e, x, y, z, 0.045f, tint(light, pulse));
					}
				});
				m.pop();
			}
			case "flame_ring" -> glow(q, m, (e, vc) -> {
				for (int i = 0; i < 18; i++) {
					double a = i * Math.PI * 2 / 18 + t * 0.4;
					float fl = 0.7f + 0.3f * (float) Math.sin(t * 9 + i * 1.7);
					float h = 0.45f * fl, w = 0.09f, r = 0.78f;
					float cx = (float) Math.cos(a) * r, cz = (float) Math.sin(a) * r, tx = (float) -Math.sin(a) * w, tz = (float) Math.cos(a) * w;
					int c1 = col, c2 = Ui3.lerp(col, 0xFFFFE08A, 0.7f);
					for (int side = 0; side < 2; side++) {
						vtx(vc, e, cx - tx, 0, cz - tz, 0, 1, c1, FULL_LIGHT);
						vtx(vc, e, cx + tx, 0, cz + tz, 1, 1, c1, FULL_LIGHT);
						vtx(vc, e, cx, -h, cz, 0.5f, 0, c2, FULL_LIGHT);
						vtx(vc, e, cx, -h, cz, 0.5f, 0, c2, FULL_LIGHT);
						tx = -tx;
						tz = -tz;
					}
				}
			});
			case "pillar" -> glow(q, m, (e, vc) -> {
				int n = 28;
				for (int i = 0; i < n; i++) {
					double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
					float r = 0.7f;
					for (int k = 0; k < 8; k++) {
						float y0 = -k * 0.3f, y1 = -(k + 1) * 0.3f;
						float b0 = (1 - k / 8f) * (0.45f + 0.25f * (float) Math.sin(k * 1.4 - t * 4)), b1 = (1 - (k + 1) / 8f) * (0.45f + 0.25f * (float) Math.sin((k + 1) * 1.4 - t * 4));
						int c0 = tint(col, Math.max(0, b0)), cc1 = tint(col, Math.max(0, b1));
						quadG(vc, e, p((float) Math.cos(a0) * r, y0, (float) Math.sin(a0) * r, 0, 0), p((float) Math.cos(a1) * r, y0, (float) Math.sin(a1) * r, 1, 0),
							p((float) Math.cos(a1) * r, y1, (float) Math.sin(a1) * r, 1, 1), p((float) Math.cos(a0) * r, y1, (float) Math.sin(a0) * r, 0, 1), c0, c0, cc1, cc1, FULL_LIGHT);
					}
				}
				for (int i = 0; i < 10; i++) {
					double ph = (t * 0.35 + h01(i, 1)) % 1.0, a = h01(i, 2) * Math.PI * 2;
					cube(vc, e, (float) Math.cos(a) * 0.55f, (float) (-ph * 2.4), (float) Math.sin(a) * 0.55f, 0.025f, tint(light, (float) Math.sin(ph * Math.PI)));
				}
			});
			case "orbs", "crystal_ring" -> {
				boolean cr = id.equals("crystal_ring");
				int n = cr ? 8 : 6;
				for (int i = 0; i < n; i++) {
					double a = t * (cr ? 0.9 : 1.6) + i * Math.PI * 2 / n;
					float y = cr ? -1.0f + (float) Math.sin(t * 2 + i) * 0.05f : -0.4f - (float) ((i * 0.37) % 1.0) * 1.5f + (float) Math.sin(t * 1.5 + i) * 0.12f;
					float r = cr ? 0.78f : 0.85f;
					m.push();
					m.translate((float) Math.cos(a) * r, y, (float) Math.sin(a) * r);
					m.multiply(new Quaternionf().rotationY((float) (t * 3 + i)));
					if (cr) {
						octa(q, m, 0.06f, 0.15f, col, FULL_LIGHT, false);
						octa(q, m, 0.06f, 0.15f, tint(light, pulse), FULL_LIGHT, true);
					} else {
						octa(q, m, 0.07f, 0.07f, tint(col, pulse), FULL_LIGHT, true);
						glow(q, m, (e, vc) -> cube(vc, e, 0, 0, 0, 0.035f, white));
					}
					m.pop();
				}
			}
			case "heart_ring" -> {
				for (int i = 0; i < 7; i++) {
					double a = t * 0.8 + i * Math.PI * 2 / 7;
					m.push();
					m.translate((float) Math.cos(a) * 0.85f, -1.05f + (float) Math.sin(t * 2 + i) * 0.15f, (float) Math.sin(a) * 0.85f);
					m.multiply(new Quaternionf().rotationY((float) (-a + Math.PI / 2)));
					glow(q, m, (e, vc) -> heart3(vc, e, 0.13f, tint(col, pulse), light));
					m.pop();
				}
			}
			case "sparkles" -> glow(q, m, (e, vc) -> {
				for (int i = 0; i < 22; i++) {
					double a = h01(i, 3) * Math.PI * 2 + t * 0.3, r = 0.5 + h01(i, 4) * 0.5;
					float x = (float) (Math.cos(a) * r), z = (float) (Math.sin(a) * r), y = (float) (-0.2 - h01(i, 5) * 2.1);
					float tw = (float) Math.max(0, Math.sin(t * (2 + h01(i, 6) * 2) + i * 1.7));
					float l = 0.09f * tw, w = 0.01f;
					int cc = tint(i % 3 == 0 ? white : light, tw);
					box(vc, e, x - l, y - w, z - w, x + l, y + w, z + w, cc, FULL_LIGHT);
					box(vc, e, x - w, y - l, z - w, x + w, y + l, z + w, cc, FULL_LIGHT);
					box(vc, e, x - w, y - w, z - l, x + w, y + w, z + l, cc, FULL_LIGHT);
				}
			});
			case "lightning" -> glow(q, m, (e, vc) -> {
				int seed = (int) Math.floor(t * 7);
				java.util.Random r = new java.util.Random(seed * 7919L);
				for (int b = 0; b < 3; b++) {
					double a = r.nextDouble() * Math.PI * 2;
					float px = (float) Math.cos(a) * 0.7f, pz = (float) Math.sin(a) * 0.7f, py = -2.2f;
					for (int s = 0; s < 7; s++) {
						float nx = (float) Math.cos(a) * 0.7f + (r.nextFloat() - 0.5f) * 0.35f, nz = (float) Math.sin(a) * 0.7f + (r.nextFloat() - 0.5f) * 0.35f;
						float ny = py + 2.2f / 7;
						beam(vc, e, px, py, pz, nx, ny, nz, 0.022f, tint(col, 0.6f));
						beam(vc, e, px, py, pz, nx, ny, nz, 0.008f, white);
						px = nx;
						py = ny;
						pz = nz;
					}
				}
			});
			case "snow_globe" -> glow(q, m, (e, vc) -> {
				for (int i = 0; i < 36; i++) {
					double ph = (t * (0.12 + h01(i, 1) * 0.1) + h01(i, 2)) % 1.0, a = h01(i, 3) * Math.PI * 2 + t * 0.2, r = 0.35 + h01(i, 4) * 0.7;
					float x = (float) (Math.cos(a) * r + Math.sin(t * 1.5 + i) * 0.05), z = (float) (Math.sin(a) * r), y = (float) (-2.5 + ph * 2.5);
					float s = 0.035f, w = 0.007f;
					int cc = tint(i % 4 == 0 ? col : light, (float) Math.sin(ph * Math.PI));
					box(vc, e, x - s, y - w, z - w, x + s, y + w, z + w, cc, FULL_LIGHT);
					box(vc, e, x - w, y - s, z - w, x + w, y + s, z + w, cc, FULL_LIGHT);
					box(vc, e, x - w, y - w, z - s, x + w, y + w, z + s, cc, FULL_LIGHT);
				}
			});
			case "ripples" -> glow(q, m, (e, vc) -> {
				for (int k = 0; k < 3; k++) {
					double ph = (t * 0.45 + k / 3.0) % 1.0;
					float r = (float) (0.3 + ph * 1.1);
					int cc = tint(col, (float) (1 - ph));
					for (int i = 0; i < 40; i++) {
						double a0 = i * Math.PI / 20, a1 = (i + 1) * Math.PI / 20;
						flatLine(vc, e, (float) Math.cos(a0) * r, (float) Math.sin(a0) * r, (float) Math.cos(a1) * r, (float) Math.sin(a1) * r, -0.02f, 0.03f, cc);
					}
				}
			});
			case "galaxy_disc" -> {
				m.push();
				m.translate(0f, -0.95f, 0f);
				m.multiply(new Quaternionf().rotationX(0.25f));
				m.multiply(new Quaternionf().rotationY((float) (t * 0.7)));
				glow(q, m, (e, vc) -> {
					for (int arm = 0; arm < 3; arm++)
						for (int i = 0; i < 26; i++) {
							double f = i / 26.0, a = arm * Math.PI * 2 / 3 + f * 3.2;
							float r = (float) (0.25 + f * 0.85);
							float jx = (float) (h01(i, arm) - 0.5) * 0.08f, jz = (float) (h01(i, arm + 9) - 0.5) * 0.08f;
							int cc = Ui3.lerp(light, col, (float) f);
							cube(vc, e, (float) Math.cos(a) * r + jx, 0, (float) Math.sin(a) * r + jz, 0.028f * (float) (1.1 - f * 0.5), tint(cc, (float) (1 - f * 0.5)));
						}
					cube(vc, e, 0, 0, 0, 0.06f, white);
				});
				m.pop();
			}
			case "force_field" -> glow(q, m, (e, vc) -> { // Kuppel aus Waben, über die eine Welle läuft
				for (int row = 0; row < 9; row++) {
					double la = -Math.PI / 2 + (row + 0.5) * Math.PI / 9;
					int cnt = Math.max(3, (int) Math.round(18 * Math.cos(la)));
					for (int i = 0; i < cnt; i++) {
						double lo = (i + (row % 2) * 0.5) * Math.PI * 2 / cnt + t * 0.12;
						float[] nn = {(float) (Math.cos(la) * Math.cos(lo)), (float) Math.sin(la), (float) (Math.cos(la) * Math.sin(lo))};
						float[] u = {(float) -Math.sin(lo), 0, (float) Math.cos(lo)}, w = {(float) (-Math.sin(la) * Math.cos(lo)), (float) Math.cos(la), (float) (-Math.sin(la) * Math.sin(lo))};
						float br = 0.30f + 0.7f * (float) Math.pow(0.5 + 0.5 * Math.sin(la * 3 - t * 2.4 + Math.sin(lo * 2)), 4);
						int cc = tint(col, br * pulse);
						for (int k = 0; k < 6; k++) {
							double a0 = k * Math.PI / 3 + Math.PI / 6, a1 = a0 + Math.PI / 3;
							float[][] q4 = new float[4][];
							for (int v = 0; v < 4; v++) {
								double aa = v == 0 || v == 3 ? a0 : a1;
								float rr = v < 2 ? 0.185f : 0.165f, cu = (float) Math.cos(aa) * rr, cw = (float) Math.sin(aa) * rr;
								q4[v] = p(nn[0] * 1.02f + u[0] * cu + w[0] * cw, -0.98f + (nn[1] + w[1] * cw) * 1.16f, nn[2] * 1.02f + u[2] * cu + w[2] * cw, 0, 0);
							}
							quad2(vc, e, q4[0], q4[1], q4[2], q4[3], cc, FULL_LIGHT);
						}
					}
				}
			});
			case "butterflies" -> glow(q, m, (e, vc) -> {
				for (int i = 0; i < 9; i++) {
					double a = t * (0.5 + 0.25 * h01(i, 1)) * (i % 2 == 0 ? 1 : -1) + i * 2.4;
					float r = 0.65f + 0.3f * (float) h01(i, 2), x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
					float y = -0.3f - 1.8f * (float) h01(i, 3) + 0.14f * (float) Math.sin(t * 1.9 + i * 2);
					double dir = a + (i % 2 == 0 ? Math.PI / 2 : -Math.PI / 2), fl = Math.toRadians(20 + 55 * Math.abs(Math.sin(t * 7 + i)));
					float fx = (float) Math.cos(dir), fz = (float) Math.sin(dir), s = 0.10f + 0.03f * (float) h01(i, 4);
					int c1 = i % 3 == 0 ? light : col, c2 = tint(col, 0.45f);
					for (int sd = -1; sd <= 1; sd += 2) {
						float ox = -fz * sd * (float) Math.cos(fl), oz = fx * sd * (float) Math.cos(fl), oy = -(float) Math.sin(fl);
						// Vorder- und Hinterflügel
						quadG(vc, e, p(x, y, z, 0, 0), p(x + (ox * 0.7f + fx * 0.9f) * s, y + oy * 0.7f * s, z + (oz * 0.7f + fz * 0.9f) * s, 0, 0),
							p(x + (ox * 1.25f + fx * 0.75f) * s, y + oy * 1.25f * s, z + (oz * 1.25f + fz * 0.75f) * s, 0, 0), p(x + ox * s, y + oy * s, z + oz * s, 0, 0), c1, col, c2, col, FULL_LIGHT);
						quadG(vc, e, p(x, y, z, 0, 0), p(x + ox * s, y + oy * s, z + oz * s, 0, 0), p(x + (ox * 0.8f - fx * 0.75f) * s, y + oy * 0.8f * s, z + (oz * 0.8f - fz * 0.75f) * s, 0, 0),
							p(x + (ox * 0.25f - fx * 0.6f) * s, y + oy * 0.25f * s, z + (oz * 0.25f - fz * 0.6f) * s, 0, 0), c1, col, c2, c1, FULL_LIGHT);
					}
					beam(vc, e, x - fx * s * 0.5f, y, z - fz * s * 0.5f, x + fx * s * 0.6f, y, z + fz * s * 0.6f, 0.008f, white);
				}
			});
			case "tornado" -> glow(q, m, (e, vc) -> {
				for (int k = 0; k < 11; k++) {
					double f = k / 10.0;
					float r0 = 0.28f + 0.72f * (float) Math.pow(f, 1.3), y0 = -(float) f * 2.1f, ox = 0.07f * (float) Math.sin(t * 1.7 + f * 4), oz = 0.07f * (float) Math.cos(t * 1.4 + f * 4);
					double sp = t * (5.5 - 3.2 * f) + k * 1.7;
					int n = 26;
					for (int i = 0; i < n; i++) {
						double g0 = i / (double) n, g1 = (i + 1) / (double) n, a0 = sp + g0 * 4.6, a1 = sp + g1 * 4.6;
						int c0 = tint(k % 3 == 0 ? light : col, (float) (g0 * (0.75 - 0.35 * f))), c1 = tint(k % 3 == 0 ? light : col, (float) (g1 * (0.75 - 0.35 * f)));
						float h0 = 0.008f + 0.05f * (float) g0, h1 = 0.008f + 0.05f * (float) g1;
						float x0 = ox + (float) Math.cos(a0) * r0, z0 = oz + (float) Math.sin(a0) * r0, x1 = ox + (float) Math.cos(a1) * r0, z1 = oz + (float) Math.sin(a1) * r0;
						quadG(vc, e, p(x0, y0 - h0, z0, 0, 0), p(x1, y0 - h1, z1, 1, 0), p(x1, y0 + h1, z1, 1, 1), p(x0, y0 + h0, z0, 0, 1), c0, c1, c1, c0, FULL_LIGHT);
					}
				}
			});
			case "spirit_dragon" -> { // Drachengeist, der sich um dich windet
				java.util.function.DoubleFunction<float[]> path = f -> {
					double a = t * 1.5 - f * 5.2;
					float r = 0.78f + 0.10f * (float) Math.sin(a * 2 + t);
					return new float[]{(float) Math.cos(a) * r, -1.05f + 0.75f * (float) Math.sin(t * 0.7 - f * 3.4), (float) Math.sin(a) * r};
				};
				glow(q, m, (e, vc) -> {
					int n = 44;
					for (int i = 0; i < n; i++) {
						double f = i / (double) n;
						float[] a = path.apply(f), b = path.apply(f + 1.0 / n);
						float w = 0.062f * (float) Math.pow(1 - f, 0.7) * (i < 3 ? 0.8f : 1f);
						int cc = tint(Ui3.lerp(light, col, (float) Math.min(1, f * 2)), 1f - 0.65f * (float) f);
						beam(vc, e, a[0], a[1], a[2], b[0], b[1], b[2], w, tint(cc, 0.55f));
						beam(vc, e, a[0], a[1], a[2], b[0], b[1], b[2], w * 0.45f, cc);
						if (i > 3 && i % 3 == 0 && i < 38) quad2(vc, e, p(a[0], a[1] - w, a[2], 0, 0), p(b[0], b[1] - w, b[2], 1, 0), p(b[0], b[1] - w * 2.4f, b[2], 1, 1), p(b[0], b[1] - w * 2.4f, b[2], 0, 1), light, FULL_LIGHT);
					}
					float[] h0 = path.apply(0), h1 = path.apply(-0.03);
					cube(vc, e, h0[0], h0[1], h0[2], 0.075f, col);
					beam(vc, e, h0[0], h0[1], h0[2], h1[0], h1[1] + 0.02f, h1[2], 0.05f, light);
					float dx = h1[0] - h0[0], dz = h1[2] - h0[2], l = (float) Math.sqrt(dx * dx + dz * dz) + 1e-5f, sx = -dz / l, sz = dx / l;
					for (int sd = -1; sd <= 1; sd += 2) {
						cube(vc, e, h0[0] + sx * sd * 0.055f + dx * 0.3f, h0[1] - 0.045f, h0[2] + sz * sd * 0.055f + dz * 0.3f, 0.016f, white);
						beam(vc, e, h0[0] + sx * sd * 0.045f, h0[1] - 0.06f, h0[2] + sz * sd * 0.045f, h0[0] + sx * sd * 0.10f - dx * 0.9f, h0[1] - 0.20f, h0[2] + sz * sd * 0.10f - dz * 0.9f, 0.012f, light);
					}
				});
			}
			case "atom" -> {
				for (int k = 0; k < 3; k++) {
					m.push();
					m.translate(0f, -0.95f, 0f);
					m.multiply(new Quaternionf().rotationY((float) (k * Math.PI / 3 + t * 0.25)));
					m.multiply(new Quaternionf().rotationX((float) Math.toRadians(62)));
					ring(q, m, 0.98f, 0.024f, tint(col, 0.9f * pulse), FULL_LIGHT, true);
					double a = t * (2.6 + k * 0.5) + k * 2;
					glow(q, m, (e, vc) -> {
						for (int i = 9; i >= 0; i--) {
							double aa = a - i * 0.085;
							cube(vc, e, (float) Math.cos(aa) * 0.97f, 0, (float) Math.sin(aa) * 0.97f, 0.055f * (1 - i / 11f), tint(i == 0 ? white : light, 1 - i / 10f));
						}
					});
					m.pop();
				}
			}
			case "planets" -> {
				int[] cols = {0xFFFF8A4A, 0xFF4AA8FF, 0xFFFFE08A, 0xFF8AFFB0, 0xFFC890FF};
				for (int k = 0; k < 5; k++) {
					double a = t * (1.3 - k * 0.17) + k * 1.9;
					float r = 0.6f + k * 0.12f, y = -1.95f + k * 0.40f;
					m.push();
					m.translate((float) Math.cos(a) * r, y + 0.05f * (float) Math.sin(t + k), (float) Math.sin(a) * r);
					m.multiply(new Quaternionf().rotationZ(0.4f));
					float s = 0.075f + 0.022f * ((k * 2) % 3);
					int pc = Ui3.lerp(cols[k], col, 0.25f);
					submit(q, m, RenderLayers.entityTranslucent(WHITE), (e, vc) -> cube(vc, e, 0, 0, 0, s, pc));
					if (k == 2) ring(q, m, s * 2.1f, s * 0.7f, tint(pc, 0.7f), FULL_LIGHT, true);
					m.pop();
				}
				glow(q, m, (e, vc) -> {
					for (int i = 0; i < 20; i++) {
						float tw = (float) Math.max(0, Math.sin(t * (1.5 + h01(i, 6)) + i * 1.7));
						double a = h01(i, 3) * Math.PI * 2;
						cube(vc, e, (float) Math.cos(a) * 0.95f, (float) (-0.1 - h01(i, 5) * 2.2), (float) Math.sin(a) * 0.95f, 0.012f, tint(light, tw));
					}
				});
			}
			case "xmas_lights" -> { // bunte Lichterkette, die sich um dich wickelt
				int[] cs = {0xFFFF3A4A, 0xFFFFD04A, 0xFF4AE07A, 0xFF4AB4FF, 0xFFFF6AD8};
				glow(q, m, (e, vc) -> {
					int n = 34;
					float px = 0, py = 0, pz = 0;
					for (int i = 0; i <= n; i++) {
						double f = i / (double) n, a = f * Math.PI * 6 + t * 0.35;
						float r = 0.86f - 0.36f * (float) f, x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r, y = -0.12f - 2.05f * (float) f + 0.05f * (float) Math.sin(i * 1.9);
						if (i > 0) beam(vc, e, px, py, pz, x, y, z, 0.007f, 0xFF1E5A34);
						px = x;
						py = y;
						pz = z;
						float k = 0.35f + 0.65f * (float) Math.max(0, Math.sin(t * 3.2 + i * 1.257));
						cube(vc, e, x, y + 0.045f, z, 0.034f, tint(cs[i % 5], k));
						cube(vc, e, x, y + 0.045f, z, 0.056f, tint(cs[i % 5], k * 0.35f));
					}
				});
				m.push();
				m.translate(0f, -2.35f, 0f);
				m.multiply(new Quaternionf().rotationY((float) (t * 1.2)));
				m.scale(1 / 24f, 1 / 24f, 1 / 24f);
				renderBoxes(q, m, ModelsNew.mini("star"), t, FULL_LIGHT);
				m.pop();
			}
			case "snowflake_ring" -> minis(q, m, t, 9, 0.9f, 0.7f, 1.1f, i -> "flake");
			case "gift_ring" -> minis(q, m, t, 6, 0.9f, 0.9f, 0.5f, i -> "gift" + i % 3);
			case "pumpkin_ring" -> minis(q, m, t, 6, 0.9f, 0.8f, 0.5f, i -> "pumpkin");
			case "bauble_ring" -> minis(q, m, t, 8, 0.9f, 0.8f, 1.0f, i -> "bauble" + i % 3);
			case "ghost_ring" -> minis(q, m, t, 6, 0.95f, 0.9f, 0.9f, i -> "ghost");
			case "bat_ring" -> minis(q, m, t, 8, 0.95f, 1.5f, 1.4f, i -> "bat");
			case "candy_ring" -> minis(q, m, t, 8, 0.9f, 0.9f, 1.0f, i -> "candy" + i % 3);
			case "fish_ring" -> minis(q, m, t, 9, 0.95f, 1.1f, 1.5f, i -> "fish" + i % 2);
			case "shroom_ring" -> minis(q, m, t, 7, 0.9f, 0.5f, 0.3f, i -> "shroom");
			case "star_ring" -> minis(q, m, t, 8, 0.9f, 0.9f, 1.2f, i -> "star");
			default -> glow(q, m, (e, vc) -> { // Blütenwirbel
				for (int i = 0; i < 26; i++) {
					double ph = (t * 0.18 + h01(i, 1)) % 1.0, a = ph * Math.PI * 4 + h01(i, 2) * Math.PI * 2;
					float r = (float) (0.55 + 0.25 * Math.sin(ph * Math.PI));
					float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r, y = (float) (-ph * 2.4);
					float s = 0.05f, rot = (float) (t * 3 + i);
					float cx = (float) Math.cos(rot) * s, sz = (float) Math.sin(rot) * s;
					int cc = tint(i % 3 == 0 ? light : col, (float) Math.sin(ph * Math.PI));
					quad2(vc, e, p(x - cx, y, z - sz, 0, 0), p(x, y - s * 0.6f, z, 1, 0), p(x + cx, y, z + sz, 1, 1), p(x, y + s * 0.6f, z, 0, 1), cc, FULL_LIGHT);
				}
			});
		}
		m.pop();
	}

	/** Kleine Farbhilfe. */
	private static final class Ui3 {
		static int lerp(int a, int b, float t) {
			return Models.Util.mixColor(a, b, t);
		}
	}

	// ------------------------------------------------------------ Pet
	/** Färbt eine Pet-Farbe um: Helligkeit bleibt, Farbton kommt von target (Schwarz, Weiß und Augen bleiben). */
	public static int recolor(int c, int target) {
		if (target == 0) return c;
		float[] hsb = java.awt.Color.RGBtoHSB((c >> 16) & 255, (c >> 8) & 255, c & 255, null);
		if (hsb[2] < 0.22f || (hsb[1] < 0.12f && hsb[2] > 0.85f)) return c;
		float[] th = java.awt.Color.RGBtoHSB((target >> 16) & 255, (target >> 8) & 255, target & 255, null);
		int rgb = java.awt.Color.HSBtoRGB(th[0], Math.max(th[1] * 0.9f, Math.min(1f, hsb[1] + 0.2f)), Math.min(1f, hsb[2] * (0.55f + th[2] * 0.5f)));
		return (c & 0xFF000000) | (rgb & 0xFFFFFF);
	}

	private static void pet(OrderedRenderCommandQueue q, MatrixStack m, PetModels.Pet pet, double t, int light, int recol, float size) {
		final float px = 0.03f * size;
		m.translate(0f, (float) Math.sin(t * 2.5) * 0.006f, 0f);
		m.scale(px, px, px);
		for (Baked.Part part : Baked.of(pet, recol)) {
			m.push();
			float[] pv = part.pivot();
			if (pv != null) {
				float[] pose = PetModels.pose(part.group(), pet, t);
				m.translate(pv[0], pv[1], pv[2]);
				m.multiply(new Quaternionf().rotationYXZ((float) Math.toRadians(pose[0]), (float) Math.toRadians(pose[1]), (float) Math.toRadians(pose[2])));
				m.translate(-pv[0], -pv[1], -pv[2]);
			}
			submit(q, m, part.body(), light);
			m.pop();
		}
	}

	// ------------------------------------------------------------ Block-Modelle (Köpfe, Schwerter)
	private static void quadG(VertexConsumer vc, MatrixStack.Entry e, float[] a, float[] b, float[] c, float[] d, int ca, int cb, int cc, int cd, int light) {
		vtx(vc, e, a[0], a[1], a[2], a[3], a[4], ca, light);
		vtx(vc, e, b[0], b[1], b[2], b[3], b[4], cb, light);
		vtx(vc, e, c[0], c[1], c[2], c[3], c[4], cc, light);
		vtx(vc, e, d[0], d[1], d[2], d[3], d[4], cd, light);
		vtx(vc, e, d[0], d[1], d[2], d[3], d[4], cd, light);
		vtx(vc, e, c[0], c[1], c[2], c[3], c[4], cc, light);
		vtx(vc, e, b[0], b[1], b[2], b[3], b[4], cb, light);
		vtx(vc, e, a[0], a[1], a[2], a[3], a[4], ca, light);
	}

	/** Box mit runden Kanten: oben hell, Seiten mit weichem Verlauf, unten dunkel. */
	private static void cleanBox(VertexConsumer vc, MatrixStack.Entry e, Models.Box b, int col, int light) {
		float y0 = b.y0(), h = Math.max(0.01f, b.y1() - y0);
		RoundBox.mesh(b.x0(), y0, b.z0(), b.x1(), b.y1(), b.z1(), RoundBox.radius(b.x1() - b.x0(), h, b.z1() - b.z0()), 1, (x, y, z, nx, ny, nz) -> {
			float k = 0.90f - 0.20f * ny - 0.10f * Math.abs(nx) + 0.06f * Math.abs(nz) - 0.14f * (y - y0) / h * (1 - Math.abs(ny));
			lit(vc, e, x, y, z, tint(col, k), light);
		});
	}

	private static void modelBox(VertexConsumer vc, MatrixStack.Entry e, Models.Box b, int col, int light, boolean shade) {
		if (shade) {
			cleanBox(vc, e, b, col, light);
			return;
		}
		RoundBox.mesh(b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), RoundBox.radius(b.x1() - b.x0(), b.y1() - b.y0(), b.z1() - b.z0()), 1,
			(x, y, z, nx, ny, nz) -> lit(vc, e, x, y, z, col, light));
	}

	/** Zeichnet die Boxen eines Modells gruppenweise mit ihren Bewegungen; Leucht-Boxen bekommen eine zweite, helle Ebene. */
	private static void renderBoxes(OrderedRenderCommandQueue q, MatrixStack m, Models.Model mdl, double t, int light) {
		float pulse = 0.55f + 0.35f * (float) Math.sin(t * 2.8);
		final float dir = inMenu ? -1f : 1f;
		final int a = Math.round(pulse * 255);
		for (Baked.Part part : Baked.of(mdl)) {
			m.push();
			float[] pv = part.pivot();
			if (pv != null) {
				float[] ps = Models.pose(part.group(), t);
				m.translate(pv[0] + ps[0], pv[1] + ps[1], pv[2] + ps[2]);
				m.multiply(new Quaternionf().rotationYXZ((float) Math.toRadians(ps[3]), (float) Math.toRadians(ps[4]), (float) Math.toRadians(ps[5])));
				m.scale(ps[6], ps[6], ps[6]);
				m.translate(-pv[0], -pv[1], -pv[2]);
			}
			submit(q, m, part.body(), light);
			Baked.Mesh glow = part.glow();
			if (glow != null) q.getBatchingQueue(1).submitCustom(m, RenderLayers.entityTranslucentEmissive(WHITE), (e, vc) -> Baked.pick(glow, e, dir < 0, 0.9f).draw(vc, e, dir, FULL_LIGHT, a, false));
			m.pop();
		}
	}

	/** Kopfbedeckung: schwebt/wippt und dreht sich langsam auf dem Kopf. */
	private static void renderModel(OrderedRenderCommandQueue q, MatrixStack m, Models.Model mdl, double t, int light, boolean spin, boolean helmet) {
		m.push();
		if (!mdl.floating()) {
			// fest auf dem Kopf: dreht sich nicht; mit Helm etwas größer, damit es über dem Helm sitzt
			if (helmet) overHelmet(m);
			m.scale(1 / 16f, 1 / 16f, 1 / 16f);
			renderBoxes(q, m, mdl, t, light);
			m.pop();
			return;
		}
		// Schwebendes: Unterkante über den Kopf heben (Helm reicht bis y = -9), dann sanft schweben
		float bottom = -99;
		for (Models.Box b : mdl.boxes()) if (b.group().equals("main")) bottom = Math.max(bottom, b.y1());
		float target = helmet ? -10.6f : -9.6f;
		float raise = Math.max(0f, bottom - target) + 0.6f;
		float bob = (float) Math.sin(t * 2) * Math.max(0.5f, mdl.bob());
		m.translate(0f, (-mdl.lift() - raise + bob) / 16f, 0f);
		if (spin && mdl.spin() != 0) m.multiply(new Quaternionf().rotationY((float) Math.toRadians(t * mdl.spin())));
		m.scale(1 / 16f, 1 / 16f, 1 / 16f);
		renderBoxes(q, m, mdl, t, light);
		m.pop();
	}

	/** Vergrößert um die Kopfmitte, so dass Kopf-Sachen über einem Helm sitzen. */
	private static void overHelmet(MatrixStack m) {
		m.translate(0f, -0.25f, 0f);
		m.scale(1.16f, 1.16f, 1.16f);
		m.translate(0f, 0.25f, 0f);
	}

	/** Leuchtende Teilchen, die am Schwert aufsteigen. */
	private static void swordFx(OrderedRenderCommandQueue q, MatrixStack m, Models.Sword sw, double t) {
		if (!sw.flames()) return;
		int col = sw.particle();
		submit(q, m, RenderLayers.entityTranslucentEmissive(WHITE), (e, vc) -> {
			for (int i = 0; i < 9; i++) {
				double cyc = (t * 0.55 + i * 0.137) % 1.0;
				float y = 10 + i * 2.1f, x = (float) Math.sin(i * 2.3 + t) * 1.8f + (float) (cyc * 3 * (i % 2 == 0 ? 1 : -1));
				float z = (float) Math.cos(i * 1.7) * 1.2f, s = 0.45f * (float) Math.sin(cyc * Math.PI);
				float yy = y - (float) cyc * 4;
				int a = Math.round(220 * (float) Math.sin(cyc * Math.PI));
				Models.Box b = new Models.Box("fx", x - s, yy - s, z - s, x + s, yy + s, z + s, 0, 0);
				modelBox(vc, e, b, (a << 24) | (col & 0xFFFFFF), FULL_LIGHT, false);
			}
		});
	}

	// ------------------------------------------------------------ Bandana
	private static void bandana(OrderedRenderCommandQueue q, MatrixStack m, Cosmetics.Item it, double t, int light, boolean helmet) {
		final float r = (helmet ? 5.7f : 5.1f) / 16f;
		float fl = (float) Math.sin(t * 2) * 0.15f / 16f;
		final float ya = -7.6f / 16f + fl, yb = -5.1f / 16f + fl;
		float off = (float) ((t * 0.06) % 1.0);
		Identifier base = tex(it.tex()), glow = tex(it.tex() + "_glow");
		int ga = Math.round((0.6f + 0.4f * (float) Math.sin(t * 2.4)) * 255);
		for (int pass = 0; pass < 2; pass++) {
			RenderLayer layer = pass == 0 ? RenderLayers.entityTranslucent(base) : RenderLayers.entityTranslucentEmissive(glow);
			int col = pass == 0 ? 0xFFFFFFFF : (ga << 24) | 0xFFFFFF;
			int lt = pass == 0 ? light : FULL_LIGHT;
			float rr = r + pass * 0.003f;
			submit(q, m, layer, (e, vc) -> {
				float[][] c = {{-rr, -rr}, {rr, -rr}, {rr, rr}, {-rr, rr}, {-rr, -rr}};
				for (int i = 0; i < 4; i++) {
					float u0 = off + i * 0.5f, u1 = u0 + 0.5f;
					quad2(vc, e, p(c[i][0], ya, c[i][1], u0, 0), p(c[i][0], yb, c[i][1], u0, 1), p(c[i + 1][0], yb, c[i + 1][1], u1, 1),
						p(c[i + 1][0], ya, c[i + 1][1], u1, 0), col, lt);
				}
				// Knoten und zwei flatternde Enden hinten
				float kz = rr + 0.02f, ky = (ya + yb) / 2;
				for (int s = -1; s <= 1; s += 2) {
					float x0 = s * 0.01f, x1 = s * 0.09f;
					float y = ky, z = kz;
					for (int k = 0; k < 6; k++) {
						double ang = Math.toRadians(40 + k * 7 + Math.sin(t * 6 - k * 0.7 + s) * (8 + k * 3));
						float ny = y + 0.045f * (float) Math.cos(ang), nz = z + 0.045f * (float) Math.sin(ang);
						float ua = off + k * 0.06f, ub = ua + 0.06f;
						quad2(vc, e, p(x0, y, z, ua, 0.1f), p(x0, ny, nz, ub, 0.1f), p(x1, ny, nz, ub, 0.9f), p(x1, y, z, ua, 0.9f), col, lt);
						y = ny;
						z = nz;
						x1 += s * 0.008f;
					}
				}
			});
		}
	}

	// ------------------------------------------------------------ Skin-Boxen (Overlay und Mini-Me)
	/** Fläche mit gewünschter Außenrichtung n (Reihenfolge wird automatisch passend gedreht). */
	private static void faceN(VertexConsumer vc, MatrixStack.Entry e, float[] a, float[] b, float[] c, float[] d, float nx, float ny, float nz, int col, int light) {
		float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], vx = c[0] - b[0], vy = c[1] - b[1], vz = c[2] - b[2];
		float cx = uy * vz - uz * vy, cy = uz * vx - ux * vz, cz = ux * vy - uy * vx;
		if (cx * nx + cy * ny + cz * nz >= 0) quad(vc, e, a, b, c, d, col, light);
		else quad(vc, e, d, c, b, a, col, light);
	}

	/** Box mit Minecraft-Skin-UVs (Pixel, Textur 64x64). */
	private static void skinBox(VertexConsumer vc, MatrixStack.Entry e, float x0, float y0, float z0, float w, float h, float d, float inf,
								int u, int v, int col, int light) {
		final float k = 1 / 16f, T = 64f;
		float X0 = (x0 - inf) * k, Y0 = (y0 - inf) * k, Z0 = (z0 - inf) * k, X1 = (x0 + w + inf) * k, Y1 = (y0 + h + inf) * k, Z1 = (z0 + d + inf) * k;
		float uA = u / T, uB = (u + d) / T, uC = (u + d + w) / T, uD = (u + 2 * d + w) / T, uE = (u + 2 * d + 2 * w) / T;
		float vA = v / T, vB = (v + d) / T, vC = (v + d + h) / T, uF = (u + d + 2 * w) / T;
		// vorne (-z)
		faceN(vc, e, p(X0, Y0, Z0, uB, vB), p(X1, Y0, Z0, uC, vB), p(X1, Y1, Z0, uC, vC), p(X0, Y1, Z0, uB, vC), 0, 0, -1, col, light);
		// hinten (+z)
		faceN(vc, e, p(X1, Y0, Z1, uD, vB), p(X0, Y0, Z1, uE, vB), p(X0, Y1, Z1, uE, vC), p(X1, Y1, Z1, uD, vC), 0, 0, 1, col, light);
		// rechte Seite (-x)
		faceN(vc, e, p(X0, Y0, Z1, uA, vB), p(X0, Y0, Z0, uB, vB), p(X0, Y1, Z0, uB, vC), p(X0, Y1, Z1, uA, vC), -1, 0, 0, col, light);
		// linke Seite (+x)
		faceN(vc, e, p(X1, Y0, Z0, uC, vB), p(X1, Y0, Z1, uD, vB), p(X1, Y1, Z1, uD, vC), p(X1, Y1, Z0, uC, vC), 1, 0, 0, col, light);
		// oben (-y)
		faceN(vc, e, p(X0, Y0, Z1, uB, vA), p(X1, Y0, Z1, uC, vA), p(X1, Y0, Z0, uC, vB), p(X0, Y0, Z0, uB, vB), 0, -1, 0, col, light);
		// unten (+y)
		faceN(vc, e, p(X0, Y1, Z0, uC, vA), p(X1, Y1, Z0, uF, vA), p(X1, Y1, Z1, uF, vB), p(X0, Y1, Z1, uC, vB), 0, 1, 0, col, light);
	}

	private static boolean slim(MinecraftClient mc) {
		try {
			return cur.getSkin().model() == net.minecraft.entity.player.PlayerSkinType.SLIM;
		} catch (Throwable ex) {
			return false;
		}
	}

	/** Glint-artiges Muster, das langsam über den ganzen Körper läuft (wie bei verzauberter Rüstung). */
	private static void overlay(OrderedRenderCommandQueue q, MatrixStack m, BipedEntityModel model, Cosmetics.Item it, double t, boolean slim, MinecraftClient mc,
								float speed, float strength) {
		// Rüstung liegt 0,5 (Hose) bzw. 1 Pixel (Rest) über dem Körper. Das Overlay muss weiter außen liegen,
		// sonst verdeckt es die Rüstung (z. B. verschwand die Hose).
		java.util.function.Predicate<net.minecraft.entity.EquipmentSlot> worn = sl -> !cur.getEquippedStack(sl).isEmpty();
		boolean helm = worn.test(net.minecraft.entity.EquipmentSlot.HEAD), chest = worn.test(net.minecraft.entity.EquipmentSlot.CHEST);
		boolean legs = worn.test(net.minecraft.entity.EquipmentSlot.LEGS), feet = worn.test(net.minecraft.entity.EquipmentSlot.FEET);
		float base = 0.6f, over = 1.15f;
		float[] inf = {helm ? over : base, chest || legs ? over : base, chest ? over : base, chest ? over : base,
			legs || feet ? over : base, legs || feet ? over : base};
		Identifier tx = tex(it.tex());
		double ts = t * Math.max(0.05f, speed);
		float su = (float) ((ts * 0.08) % 1.0), sv = (float) ((ts * 0.05) % 1.0);
		RenderLayer layer = RenderLayers.energySwirl(tx, su, sv);
		float k = (0.8f + 0.2f * (float) Math.sin(ts * 1.6)) * Math.max(0.05f, Math.min(1f, strength));
		int col = tint(0xFFFFFFFF, k);
		// über 100 %: zweite Schicht für extra Leuchten
		float extra = Math.max(0f, Math.min(1f, strength - 1f));
		float aw = slim ? 3 : 4;
		Object[][] parts = {
			{model.head, new float[]{-4, -8, -4, 8, 8, 8}, 0, 0},
			{model.body, new float[]{-4, 0, -2, 8, 12, 4}, 16, 16},
			{model.rightArm, new float[]{slim ? -2 : -3, -2, -2, aw, 12, 4}, 40, 16},
			{model.leftArm, new float[]{-1, -2, -2, aw, 12, 4}, 32, 48},
			{model.rightLeg, new float[]{-2, 0, -2, 4, 12, 4}, 0, 16},
			{model.leftLeg, new float[]{-2, 0, -2, 4, 12, 4}, 16, 48},
		};
		for (int pi = 0; pi < parts.length; pi++) {
			Object[] pt = parts[pi];
			final float fi = inf[pi];
			net.minecraft.client.model.ModelPart part = (net.minecraft.client.model.ModelPart) pt[0];
			float[] c = (float[]) pt[1];
			int u = (int) pt[2], v = (int) pt[3];
			m.push();
			part.applyTransform(m);
			// späte Reihenfolge: erst nach der Rüstung zeichnen, sonst blockiert das Overlay die Rüstung dahinter
			q.getBatchingQueue(OVERLAY_ORDER).submitCustom(m, layer, (e, vc) -> skinBox(vc, e, c[0], c[1], c[2], c[3], c[4], c[5], fi, u, v, col, FULL_LIGHT));
			if (extra > 0) {
				int col2 = tint(0xFFFFFFFF, extra);
				q.getBatchingQueue(OVERLAY_ORDER).submitCustom(m, layer, (e, vc) -> skinBox(vc, e, c[0], c[1], c[2], c[3], c[4], c[5], fi + 0.05f, u, v, col2, FULL_LIGHT));
			}
			m.pop();
		}
	}

	/** Ich-Ansicht: Overlay auf dem leeren Arm (wird von PlayerEntityRendererMixin aufgerufen). */
	public static void firstPersonArm(OrderedRenderCommandQueue q, MatrixStack m, net.minecraft.client.model.ModelPart arm, boolean right) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || !Config.on("cosmetics")) return;
		Cosmetics.Item it = Cosmetics.find(Cosmetics.OVERLAYS, Config.get().cosOverlay);
		if (it == null) return;
		cur = mc.player;
		boolean slim = slim(mc);
		Config cf = Config.get();
		double t = Util.getMeasuringTimeMs() / 1000.0 * Math.max(0.05f, cf.cosOvSpeed);
		float su = (float) ((t * 0.08) % 1.0), sv = (float) ((t * 0.05) % 1.0);
		RenderLayer layer = RenderLayers.energySwirl(tex(it.tex()), su, sv);
		int col = tint(0xFFFFFFFF, (0.8f + 0.2f * (float) Math.sin(t * 1.6)) * Math.max(0.05f, Math.min(1f, cf.cosOvStrength)));
		float aw = slim ? 3 : 4;
		float x0 = right ? (slim ? -2 : -3) : -1;
		int u = right ? 40 : 32, v = right ? 16 : 48;
		m.push();
		arm.applyTransform(m);
		q.getBatchingQueue(OVERLAY_ORDER).submitCustom(m, layer, (e, vc) -> skinBox(vc, e, x0, -2, -2, aw, 12, 4, 0.6f, u, v, col, FULL_LIGHT));
		m.pop();
	}

	// ------------------------------------------------------------ Mini-Me
	/** Kleine Kopie deines Skins: sitzt auf der Schulter, hängt als Anhänger am Gürtel oder reitet Huckepack. */
	private static void miniMe(OrderedRenderCommandQueue q, MatrixStack m, BipedEntityModel model, String id, double t, int light, MinecraftClient mc) {
		Identifier skin;
		try {
			skin = cur.getSkin().body().texturePath();
		} catch (Throwable ex) {
			return;
		}
		boolean slim = slim(mc);
		float aw = slim ? 3 : 4;
		// Posen in Grad: {kopfYaw, kopfPitch, rArmPitch, rArmRoll, lArmPitch, lArmRoll, rBeinPitch, lBeinPitch}
		float[] pose;
		float k;
		m.push();
		model.body.applyTransform(m);
		switch (id) {
			case "minime_charm" -> {
				k = 0.0085f;
				m.translate(0.16f, 0.66f, -0.15f);
				// kleine Kette vom Gürtel
				submit(q, m, RenderLayers.entityTranslucent(WHITE), (e, vc) -> {
					for (int i = 0; i < 4; i++) {
						Models.Box b = new Models.Box("c", -0.012f, i * 0.028f, -0.012f, 0.012f, i * 0.028f + 0.02f, 0.012f, 0, 0);
						modelBox(vc, e, b, i % 2 == 0 ? 0xFFB8BCC8 : 0xFF8A8E9A, light, true);
					}
				});
				m.translate(0f, 0.11f, 0f);
				m.multiply(new Quaternionf().rotationZ((float) Math.toRadians(Math.sin(t * 2.2) * 14)));
				m.multiply(new Quaternionf().rotationX((float) Math.toRadians(Math.sin(t * 1.7) * 8)));
				m.translate(0f, 10 * k, 0f); // Hände oben an der Kette
				float sw = (float) Math.sin(t * 3) * 10;
				pose = new float[]{(float) Math.sin(t * 0.8) * 20, 0, -170, 8, -170, -8, sw, -sw};
			}
			case "minime_back" -> {
				k = 0.0135f;
				m.translate(0.16f, 0.2f, 0.24f);
				m.multiply(new Quaternionf().rotationX((float) Math.toRadians(12)));
				float b = (float) Math.sin(t * 2) * 6;
				pose = new float[]{(float) Math.sin(t * 0.9) * 30, -10, -95 + b, 10, -95 - b, -10, -60, -60};
			}
			default -> { // auf der linken Schulter sitzen
				k = 0.011f;
				m.translate(0.36f, -0.005f, 0.02f);
				m.translate(0f, -12 * k, 0f);
				float wave = (float) Math.sin(t * 4) * 25;
				float legs = (float) Math.sin(t * 2.4) * 18;
				pose = new float[]{(float) Math.sin(t * 0.7) * 35, (float) Math.sin(t * 1.3) * 8, -150, 20 + wave * 0.6f, -25, -5, -80 + legs, -80 - legs};
			}
		}
		m.translate(0f, (float) Math.sin(t * 2.5) * 0.004f, 0f);
		m.scale(k * 16, k * 16, k * 16);
		final float[] ps = pose;
		// {pivotX, pivotY, pivotZ, yaw, pitch, roll, x0, y0, z0, w, h, d, u, v, oU, oV, inflOuter}
		Object[][] parts = {
			{new float[]{0, 0, 0}, new float[]{ps[0], ps[1], 0}, new float[]{-4, -8, -4, 8, 8, 8}, 0, 0, 32, 0, 0.5f},
			{new float[]{0, 0, 0}, new float[]{0, 0, 0}, new float[]{-4, 0, -2, 8, 12, 4}, 16, 16, 16, 32, 0.25f},
			{new float[]{-5, 2, 0}, new float[]{0, ps[2], ps[3]}, new float[]{slim ? -2 : -3, -2, -2, aw, 12, 4}, 40, 16, 40, 32, 0.25f},
			{new float[]{5, 2, 0}, new float[]{0, ps[4], ps[5]}, new float[]{-1, -2, -2, aw, 12, 4}, 32, 48, 48, 48, 0.25f},
			{new float[]{-1.9f, 12, 0}, new float[]{0, ps[6], 0}, new float[]{-2, 0, -2, 4, 12, 4}, 0, 16, 0, 32, 0.25f},
			{new float[]{1.9f, 12, 0}, new float[]{0, ps[7], 0}, new float[]{-2, 0, -2, 4, 12, 4}, 16, 48, 0, 48, 0.25f},
		};
		for (Object[] pt : parts) {
			float[] pv = (float[]) pt[0], rot = (float[]) pt[1], c = (float[]) pt[2];
			int u = (int) pt[3], v = (int) pt[4], ou = (int) pt[5], ovv = (int) pt[6];
			float inf = (float) pt[7];
			m.push();
			m.translate(pv[0] / 16f, pv[1] / 16f, pv[2] / 16f);
			m.multiply(new Quaternionf().rotationYXZ((float) Math.toRadians(rot[0]), (float) Math.toRadians(rot[1]), (float) Math.toRadians(rot[2])));
			submit(q, m, RenderLayers.entityTranslucent(skin), (e, vc) -> {
				skinBox(vc, e, c[0], c[1], c[2], c[3], c[4], c[5], 0f, u, v, 0xFFFFFFFF, light);
				skinBox(vc, e, c[0], c[1], c[2], c[3], c[4], c[5], inf, ou, ovv, 0xFFFFFFFF, light);
			});
			m.pop();
		}
		m.pop();
	}
}
