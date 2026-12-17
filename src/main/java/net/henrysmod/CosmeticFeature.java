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

	public CosmeticFeature(FeatureRendererContext ctx) {
		super(ctx);
	}

	// Weich nachgezogene Bewegungswerte, damit nichts springt oder zittert.
	private static float capeSwing, capeSide, wingSpeed = 2f;
	private static double wingPhase, lastT = -1;

	private static Identifier tex(String name) {
		return Identifier.of("henrysmod", "textures/cosmetic/" + name + ".png");
	}

	private static void updateMotion(MinecraftClient mc, double t) {
		double dt = lastT < 0 ? 0 : Math.max(0, Math.min(0.1, t - lastT));
		lastT = t;
		if (dt <= 0) return;
		net.minecraft.util.math.Vec3d v = mc.player.getVelocity();
		double yaw = Math.toRadians(mc.player.bodyYaw);
		double fwd = -v.x * Math.sin(yaw) + v.z * Math.cos(yaw);
		double side = v.x * Math.cos(yaw) + v.z * Math.sin(yaw);
		double horiz = Math.sqrt(v.x * v.x + v.z * v.z);
		double vy = mc.player.isOnGround() ? 0 : v.y;
		float targetSwing = (float) (Math.max(0, fwd) * 190 + Math.max(0, -vy) * 35 + (mc.player.isSneaking() ? 12 : 0));
		targetSwing = Math.max(0f, Math.min(70f, targetSwing));
		float targetSide = (float) Math.max(-8, Math.min(8, side * 45));
		float k = (float) (1 - Math.exp(-dt * 6));
		capeSwing += (targetSwing - capeSwing) * k;
		capeSide += (targetSide - capeSide) * k;
		float targetSpeed = (float) (2.0 + Math.min(1.0, horiz / 0.28) * 1.6);
		wingSpeed += (targetSpeed - wingSpeed) * (float) (1 - Math.exp(-dt * 2));
		wingPhase = (wingPhase + dt * wingSpeed) % (Math.PI * 2);
	}

	/** Helligkeit 0..1 als Graustufen-Farbe für die Leucht-Ebene. */
	private static int glowColor(float k) {
		int a = Math.max(0, Math.min(255, Math.round(k * 255)));
		return (a << 24) | 0xFFFFFF;
	}

	private static int tint(int col, float k) {
		int r = Math.min(255, Math.round(((col >> 16) & 255) * k));
		int g = Math.min(255, Math.round(((col >> 8) & 255) * k));
		int b = Math.min(255, Math.round((col & 255) * k));
		return (col & 0xFF000000) | (r << 16) | (g << 8) | b;
	}

	@Override
	public void render(MatrixStack m, OrderedRenderCommandQueue queue, int light, EntityRenderState state, float yawUnused, float pitchUnused) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!(state instanceof PlayerEntityRenderState ps) || mc.player == null || ps.id != mc.player.getId()) return;
		if (!Config.on("cosmetics")) return;
		Config cfg = Config.get();
		BipedEntityModel model = (BipedEntityModel) this.getContextModel();
		double t = Util.getMeasuringTimeMs() / 1000.0;
		// Die letzten beiden Parameter von render() sind Kopf-Drehung und Blickwinkel, NICHT die Laufgeschwindigkeit.
		updateMotion(mc, t);
		boolean chest = !mc.player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isEmpty();

		Cosmetics.Item cape = Cosmetics.find(Cosmetics.CAPES, cfg.cosCape);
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
			float flap = (float) Math.toRadians(32 + Math.sin(wingPhase) * 14);
			float pulse = 0.75f + 0.25f * (float) Math.sin(t * 2.2);
			for (int side = -1; side <= 1; side += 2) {
				m.push();
				model.body.applyTransform(m);
				m.translate(side * 0.05f, 0.2f, chest ? 0.2f : 0.15f);
				// Flügel zeigen schräg nach hinten (+z) und leicht nach oben
				m.multiply(new Quaternionf().rotationY(-side * flap));
				m.multiply(new Quaternionf().rotationZ(-side * (float) Math.toRadians(8)));
				wing(queue, m, tex(wings.tex()), side, 0xFFFFFFFF, light, false);
				wing(queue, m, tex(wings.tex() + "_glow"), side, glowColor(pulse), FULL_LIGHT, true);
				m.pop();
			}
		}

		Cosmetics.Item head = Cosmetics.find(Cosmetics.HEAD, cfg.cosHead);
		if (head != null) {
			m.push();
			model.head.applyTransform(m);
			head(queue, m, head, t, light);
			m.pop();
		}

		Cosmetics.Item pet = Cosmetics.find(Cosmetics.PETS, cfg.cosPet);
		if (pet != null) {
			m.push();
			model.body.applyTransform(m);
			// rechte Schulter (Spieler-rechts = -x)
			m.translate(-0.36f, -0.005f, 0.02f);
			pet(queue, m, PetModels.get(pet.id()), t, light);
			m.pop();
		}
	}

	// ------------------------------------------------------------ Grundformen
	private static void vtx(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float u, float v, int col, int light) {
		vc.vertex(e, x, y, z).color(col).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light & 0xFFFF, (light >> 16) & 0xFFFF).normal(0f, -1f, 0f);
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

	private static void submit(OrderedRenderCommandQueue q, MatrixStack m, RenderLayer layer, java.util.function.BiConsumer<MatrixStack.Entry, VertexConsumer> draw) {
		q.getBatchingQueue(0).submitCustom(m, layer, (e, vc) -> draw.accept(e, vc));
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
			double r = Math.toRadians(a);
			ys[i + 1] = ys[i] + seg * (float) Math.cos(r);
			zs[i + 1] = zs[i] + seg * (float) Math.sin(r);
		}
		int frame = Cosmetics.capeFrame(t);
		float fv = 1f / Cosmetics.CAPE_FRAMES, v0f = frame * fv;
		float pulse = 0.75f + 0.25f * (float) Math.sin(t * 2.6);
		Identifier base0 = tex(cape.tex()), glow = tex(cape.tex() + "_glow");

		submit(q, m, RenderLayers.entityTranslucent(base0), (e, vc) -> {
			for (int i = 0; i < n; i++) {
				float va = v0f + fv * i / n, vb = v0f + fv * (i + 1) / n;
				float y0 = ys[i], y1 = ys[i + 1], zo0 = zs[i] + th, zo1 = zs[i + 1] + th, zi0 = zs[i], zi1 = zs[i + 1];
				// Außenseite (von hinten sichtbar)
				quad2(vc, e, p(-hw, y0, zo0, 0, va), p(-hw, y1, zo1, 0, vb), p(hw, y1, zo1, 1, vb), p(hw, y0, zo0, 1, va), 0xFFFFFFFF, light);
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
		int gc = glowColor(pulse);
		submit(q, m, RenderLayers.entityTranslucentEmissive(glow), (e, vc) -> {
			for (int i = 0; i < n; i++) {
				float va = v0f + fv * i / n, vb = v0f + fv * (i + 1) / n;
				float y0 = ys[i], y1 = ys[i + 1], z0 = zs[i] + th + 0.003f, z1 = zs[i + 1] + th + 0.003f;
				quad(vc, e, p(-hw, y0, z0, 0, va), p(-hw, y1, z1, 0, vb), p(hw, y1, z1, 1, vb), p(hw, y0, z0, 1, va), gc, FULL_LIGHT);
			}
		});
	}

	// ------------------------------------------------------------ Flügel
	/** Ein Flügel: Bild 128x128, Ansatz links bei (2, 80). side = +1 links, -1 rechts (gespiegelt). */
	private static void wing(OrderedRenderCommandQueue q, MatrixStack m, Identifier tex, int side, int col, int light, boolean glow) {
		final float s = 1.15f, top = -s * 0.625f, bot = s * 0.375f, rootU = 2f / 128f;
		float xa = -rootU * s * side, xb = (1f - rootU) * s * side;
		RenderLayer layer = glow ? RenderLayers.entityTranslucentEmissive(tex) : RenderLayers.entityTranslucent(tex);
		submit(q, m, layer, (e, vc) -> {
			float zo = glow ? 0.004f : 0f;
			quad2(vc, e, p(xa, top, zo, 0, 0), p(xa, bot, zo, 0, 1), p(xb, bot, zo, 1, 1), p(xb, top, zo, 1, 0), col, light);
		});
	}

	// ------------------------------------------------------------ Kopf
	private static void head(OrderedRenderCommandQueue q, MatrixStack m, Cosmetics.Item it, double t, int light) {
		float pulse = 0.6f + 0.4f * (float) Math.sin(t * 3);
		int col = it.color();
		switch (it.id()) {
			case "halo" -> {
				m.translate(0f, -0.74f + (float) Math.sin(t * 2) * 0.025f, 0f);
				m.multiply(new Quaternionf().rotationX((float) Math.toRadians(8 * Math.sin(t * 1.3))));
				m.multiply(new Quaternionf().rotationY((float) (t * 1.4)));
				ring(q, m, 0.30f, 0.06f, col, light, false);
				ring(q, m, 0.30f, 0.06f, tint(col, pulse), FULL_LIGHT, true);
				for (int i = 0; i < 4; i++) {
					double a = i * Math.PI / 2;
					float x = (float) Math.cos(a) * 0.27f, z = (float) Math.sin(a) * 0.27f;
					glowBox(q, m, x - 0.02f, -0.02f, z - 0.02f, x + 0.02f, 0.02f, z + 0.02f, 0xFFFFFFFF, pulse);
				}
			}
			case "crown" -> {
				m.translate(0f, -0.5f, 0f);
				m.multiply(new Quaternionf().rotationY((float) (t * 0.7)));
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
				m.multiply(new Quaternionf().rotationY((float) (t * 0.5)));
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
				quad2(vc, e, p(a[0], 0, a[2], 0, 1), p(b[0], 0, b[2], 1, 1), p(0, -h, 0, 0.5f, 0), p(0, -h, 0, 0.5f, 0), c, light);
				quad2(vc, e, p(a[0], 0, a[2], 0, 0), p(b[0], 0, b[2], 1, 0), p(0, h * 0.8f, 0, 0.5f, 1), p(0, h * 0.8f, 0, 0.5f, 1), tint(c, 0.75f), light);
			}
		});
	}

	// ------------------------------------------------------------ Pet
	private static void pet(OrderedRenderCommandQueue q, MatrixStack m, PetModels.Pet pet, double t, int light) {
		final float px = 0.03f;
		m.translate(0f, (float) Math.sin(t * 2.5) * 0.006f, 0f);
		m.scale(px, px, px);
		java.util.Map<String, java.util.List<PetModels.Box>> groups = new java.util.LinkedHashMap<>();
		for (PetModels.Box b : pet.boxes()) groups.computeIfAbsent(b.group(), k -> new java.util.ArrayList<>()).add(b);
		for (var en : groups.entrySet()) {
			String g = en.getKey();
			m.push();
			float[] pv = pet.pivots().get(g);
			if (pv != null) {
				float[] pose = PetModels.pose(g, pet, t);
				m.translate(pv[0], pv[1], pv[2]);
				m.multiply(new Quaternionf().rotationYXZ((float) Math.toRadians(pose[0]), (float) Math.toRadians(pose[1]), (float) Math.toRadians(pose[2])));
				m.translate(-pv[0], -pv[1], -pv[2]);
			}
			var list = en.getValue();
			submit(q, m, RenderLayers.entityTranslucent(WHITE), (e, vc) -> {
				for (PetModels.Box b : list) box(vc, e, b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), b.color(), light);
			});
			m.pop();
		}
	}
}
