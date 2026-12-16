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

		String cape = Cosmetics.tex(Cosmetics.CAPES, cfg.cosCape);
		if (cape != null) {
			m.push();
			model.body.applyTransform(m);
			m.translate(0f, 0f, 0.14f);
			float ang = (float) Math.toRadians(8 + Math.min(1f, limbDistance) * 55 + Math.sin(t * 1.5) * 2);
			m.multiply(new Quaternionf().rotationX(ang));
			quad(queue, m, tex(cape), -0.3125f, 0f, 0.3125f, 1.0f, 0f, 0xFFFFFFFF, light, false);
			m.pop();
		}

		String wings = Cosmetics.tex(Cosmetics.WINGS, cfg.cosWings);
		if (wings != null) {
			float speed = 2.2f + Math.min(1f, limbDistance) * 5f;
			float flap = (float) Math.toRadians(22 + Math.sin(t * speed) * 22);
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
