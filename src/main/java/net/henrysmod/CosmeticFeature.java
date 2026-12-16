package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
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

/** Zeichnet Cape, animierte Flügel, Heiligenschein und Krone an deinem eigenen Spieler (nur für dich sichtbar). */
@SuppressWarnings({"rawtypes", "unchecked"})
public class CosmeticFeature extends FeatureRenderer {
	private static final int FULL_LIGHT = 0xF000F0;

	public CosmeticFeature(FeatureRendererContext ctx) {
		super(ctx);
	}

	// Weich nachgezogene Bewegungswerte (Grad bzw. Bogenmaß), damit nichts springt oder zittert.
	private static float capeSwing, capeSide, wingSpeed = 2f;
	private static double wingPhase, lastT = -1;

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

		// Cape: vorwärts laufen hebt das Cape nach hinten, fallen hebt es etwas, rückwärts legt es an.
		float targetSwing = (float) (Math.max(0, fwd) * 190 + Math.max(0, -vy) * 35 + (mc.player.isSneaking() ? 12 : 0));
		targetSwing = Math.max(0f, Math.min(70f, targetSwing));
		float targetSide = (float) Math.max(-8, Math.min(8, side * 45));
		float k = (float) (1 - Math.exp(-dt * 6));
		capeSwing += (targetSwing - capeSwing) * k;
		capeSide += (targetSide - capeSide) * k;

		// Flügel: ruhiger Schlag, beim Laufen etwas schneller. Die Phase läuft durch, deshalb keine Sprünge.
		float targetSpeed = (float) (2.0 + Math.min(1.0, horiz / 0.28) * 1.6);
		wingSpeed += (targetSpeed - wingSpeed) * (float) (1 - Math.exp(-dt * 2));
		wingPhase = (wingPhase + dt * wingSpeed) % (Math.PI * 2);
	}

	private static Identifier tex(String name) {
		return Identifier.of("henrysmod", "textures/cosmetic/" + name + ".png");
	}

	@Override
	public void render(MatrixStack m, OrderedRenderCommandQueue queue, int light, EntityRenderState state, float limbAngle, float limbDistance) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!(state instanceof PlayerEntityRenderState ps) || mc.player == null || ps.id != mc.player.getId()) return;
		if (!Config.on("cosmetics")) return;
		Config cfg = Config.get();
		BipedEntityModel model = (BipedEntityModel) this.getContextModel();
		double t = Util.getMeasuringTimeMs() / 1000.0;
		// Hinweis: die letzten beiden Parameter von render() sind Kopf-Drehung und Blickwinkel, NICHT die Laufgeschwindigkeit.
		// Bewegung daher direkt aus der Geschwindigkeit des Spielers berechnen und weich nachziehen.
		updateMotion(mc, t);

		String cape = Cosmetics.tex(Cosmetics.CAPES, cfg.cosCape);
		if (cape != null) {
			m.push();
			model.body.applyTransform(m);
			boolean chest = !mc.player.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST).isEmpty();
			m.translate(0f, 0f, chest ? 0.19f : 0.135f);
			m.multiply(new Quaternionf().rotationZ((float) Math.toRadians(capeSide)));
			wavyCape(queue, m, tex(cape), t, light);
			m.pop();
		}

		String wings = Cosmetics.tex(Cosmetics.WINGS, cfg.cosWings);
		if (wings != null) {
			float flap = (float) Math.toRadians(24 + Math.sin(wingPhase) * 16);
			for (int side = -1; side <= 1; side += 2) {
				m.push();
				model.body.applyTransform(m);
				m.translate(side * 0.05f, 0.18f, 0.16f);
				m.multiply(new Quaternionf().rotationY(side * flap));
				m.multiply(new Quaternionf().rotationZ(side * (float) Math.toRadians(-8)));
				if (side > 0) quad(queue, m, tex(wings), 0f, -0.65f, 1.15f, 0.5f, 0f, 0xFFFFFFFF, light, false);
				else quad(queue, m, tex(wings), -1.15f, -0.65f, 0f, 0.5f, 0f, 0xFFFFFFFF, light, true);
				m.pop();
			}
		}

		if (!cfg.cosHead.isEmpty()) {
			m.push();
			ModelPart head = model.head;
			head.applyTransform(m);
			if (cfg.cosHead.equals("halo")) {
				float bob = (float) Math.sin(t * 2) * 0.02f;
				ring(queue, m, -0.72f + bob, 0.30f, 0.065f, 0xFFFFE066, FULL_LIGHT, 0f);
			} else if (cfg.cosHead.equals("crown")) {
				ring(queue, m, -0.5f, 0.27f, 0f, 0xFFFFC21A, light, 0.12f);
				spikes(queue, m, -0.62f, 0.27f, 0xFFFFD84A, light);
			}
			m.pop();
		}
	}

	private static void vtx(VertexConsumer vc, MatrixStack.Entry e, float x, float y, float z, float u, float v, int col, int light) {
		vc.vertex(e, x, y, z).color(col).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light & 0xFFFF, (light >> 16) & 0xFFFF).normal(0f, 1f, 0f);
	}

	/**
	 * Cape wie bei "Wavy Capes": 16 Streifen, die oben am Rücken hängen. Jeder Streifen knickt etwas weiter ab
	 * und eine Welle läuft verzögert von oben nach unten durch den Stoff. Beim Laufen wird die Welle stärker.
	 */
	private static void wavyCape(OrderedRenderCommandQueue q, MatrixStack m, Identifier tex, double t, int light) {
		final int n = 16;
		final float seg = 1f / n, hw = 0.3125f;
		float move = Math.min(1f, capeSwing / 45f);
		float amp = 2.5f + move * 7f;              // Wellenhöhe in Grad
		double speed = 2.4 + move * 4.0;           // Wellentempo
		float[] ys = new float[n + 1], zs = new float[n + 1];
		float base = 5f + capeSwing;
		for (int i = 0; i < n; i++) {
			float f = (float) i / n;
			// unten hängt das Cape etwas mehr nach hinten (Luftwiderstand), dazu die laufende Welle
			float a = base * (0.75f + 0.5f * f) + (float) Math.sin(t * speed - i * 0.55) * amp * (0.25f + f);
			a = Math.max(0f, Math.min(95f, a));
			double r = Math.toRadians(a);
			ys[i + 1] = ys[i] + seg * (float) Math.cos(r);
			zs[i + 1] = zs[i] + seg * (float) Math.sin(r);
		}
		q.getBatchingQueue(0).submitCustom(m, RenderLayers.entityTranslucent(tex), (e, vc) -> {
			for (int i = 0; i < n; i++) {
				float v0 = (float) i / n, v1 = (float) (i + 1) / n;
				float y0 = ys[i], z0 = zs[i], y1 = ys[i + 1], z1 = zs[i + 1];
				// Außenseite
				vtx(vc, e, -hw, y0, z0, 0f, v0, 0xFFFFFFFF, light);
				vtx(vc, e, -hw, y1, z1, 0f, v1, 0xFFFFFFFF, light);
				vtx(vc, e, hw, y1, z1, 1f, v1, 0xFFFFFFFF, light);
				vtx(vc, e, hw, y0, z0, 1f, v0, 0xFFFFFFFF, light);
				// Innenseite
				vtx(vc, e, hw, y0, z0, 1f, v0, 0xFFFFFFFF, light);
				vtx(vc, e, hw, y1, z1, 1f, v1, 0xFFFFFFFF, light);
				vtx(vc, e, -hw, y1, z1, 0f, v1, 0xFFFFFFFF, light);
				vtx(vc, e, -hw, y0, z0, 0f, v0, 0xFFFFFFFF, light);
			}
		});
	}

	/** Senkrechtes Rechteck (x0..x1, y0..y1) auf Höhe z, beidseitig. flipU spiegelt die Textur. */
	private static void quad(OrderedRenderCommandQueue q, MatrixStack m, Identifier tex, float x0, float y0, float x1, float y1, float z, int col, int light, boolean flipU) {
		float ua = flipU ? 1f : 0f, ub = flipU ? 0f : 1f;
		q.getBatchingQueue(0).submitCustom(m, RenderLayers.entityTranslucent(tex), (e, vc) -> {
			vtx(vc, e, x0, y0, z, ua, 0f, col, light);
			vtx(vc, e, x0, y1, z, ua, 1f, col, light);
			vtx(vc, e, x1, y1, z, ub, 1f, col, light);
			vtx(vc, e, x1, y0, z, ub, 0f, col, light);
			vtx(vc, e, x1, y0, z, ub, 0f, col, light);
			vtx(vc, e, x1, y1, z, ub, 1f, col, light);
			vtx(vc, e, x0, y1, z, ua, 1f, col, light);
			vtx(vc, e, x0, y0, z, ua, 0f, col, light);
		});
	}

	/** Ring über dem Kopf: flach (Heiligenschein, width) oder als senkrechtes Band (Krone, height). */
	private static void ring(OrderedRenderCommandQueue q, MatrixStack m, float y, float r, float width, int col, int light, float height) {
		Identifier white = tex("white");
		q.getBatchingQueue(0).submitCustom(m, RenderLayers.entityTranslucent(white), (e, vc) -> {
			int seg = 24;
			for (int i = 0; i < seg; i++) {
				double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
				float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
				if (height <= 0f) {
					float ri = r - width, ro = r;
					vtx(vc, e, c0 * ri, y, s0 * ri, 0, 0, col, light);
					vtx(vc, e, c0 * ro, y, s0 * ro, 0, 1, col, light);
					vtx(vc, e, c1 * ro, y, s1 * ro, 1, 1, col, light);
					vtx(vc, e, c1 * ri, y, s1 * ri, 1, 0, col, light);
					vtx(vc, e, c1 * ri, y, s1 * ri, 1, 0, col, light);
					vtx(vc, e, c1 * ro, y, s1 * ro, 1, 1, col, light);
					vtx(vc, e, c0 * ro, y, s0 * ro, 0, 1, col, light);
					vtx(vc, e, c0 * ri, y, s0 * ri, 0, 0, col, light);
				} else {
					vtx(vc, e, c0 * r, y, s0 * r, 0, 0, col, light);
					vtx(vc, e, c0 * r, y - height, s0 * r, 0, 1, col, light);
					vtx(vc, e, c1 * r, y - height, s1 * r, 1, 1, col, light);
					vtx(vc, e, c1 * r, y, s1 * r, 1, 0, col, light);
					vtx(vc, e, c1 * r, y, s1 * r, 1, 0, col, light);
					vtx(vc, e, c1 * r, y - height, s1 * r, 1, 1, col, light);
					vtx(vc, e, c0 * r, y - height, s0 * r, 0, 1, col, light);
					vtx(vc, e, c0 * r, y, s0 * r, 0, 0, col, light);
				}
			}
		});
	}

	/** Zacken der Krone. */
	private static void spikes(OrderedRenderCommandQueue q, MatrixStack m, float y, float r, int col, int light) {
		Identifier white = tex("white");
		q.getBatchingQueue(0).submitCustom(m, RenderLayers.entityTranslucent(white), (e, vc) -> {
			int n = 8;
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2 * i / n, aw = Math.PI / n * 0.6;
				float cl = (float) Math.cos(a - aw), sl = (float) Math.sin(a - aw), cr = (float) Math.cos(a + aw), sr = (float) Math.sin(a + aw);
				float ct = (float) Math.cos(a), st = (float) Math.sin(a);
				float tip = y - 0.12f;
				vtx(vc, e, cl * r, y, sl * r, 0, 1, col, light);
				vtx(vc, e, cr * r, y, sr * r, 1, 1, col, light);
				vtx(vc, e, ct * r, tip, st * r, 0.5f, 0, col, light);
				vtx(vc, e, ct * r, tip, st * r, 0.5f, 0, col, light);
				vtx(vc, e, ct * r, tip, st * r, 0.5f, 0, col, light);
				vtx(vc, e, cr * r, y, sr * r, 1, 1, col, light);
				vtx(vc, e, cl * r, y, sl * r, 0, 1, col, light);
				vtx(vc, e, ct * r, tip, st * r, 0.5f, 0, col, light);
			}
		});
	}
}
