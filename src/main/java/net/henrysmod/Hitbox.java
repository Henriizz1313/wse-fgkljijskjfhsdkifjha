package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Util;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Hitbox-Farbe: dieselben Hitboxen wie bei F3 + B, aber in eigener Farbe und Form. Unsichtbare Spieler bleiben unsichtbar. */
public final class Hitbox {
	public static final String[] FORMS = {"Rahmen", "Nur Ecken", "Gefüllt", "Boden-Kreis"};

	private Hitbox() {
	}

	public static int color(boolean target) {
		Config c = Config.get();
		if (target && c.hbTarget) return 0xFF000000 | c.hbTargetColor;
		if (c.hbRainbow) return 0xFF000000 | java.awt.Color.HSBtoRGB(Util.getMeasuringTimeMs() % 5000 / 5000f, 0.75f, 1f);
		return 0xFF000000 | c.hbColor;
	}

	public static void draw(Entity e, float td) {
		Config c = Config.get();
		if (c.hbPlayers && !(e instanceof PlayerEntity)) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		int col = color(mc.targetedEntity == e), fill = Math.round(255 * Math.max(0, Math.min(1, c.hbFill))) << 24 | col & 0xFFFFFF;
		float w = Math.max(1, Math.min(8, c.hbWidth));
		Vec3d pos = e.getLerpedPos(td);
		Box b = e.getBoundingBox().offset(pos.subtract(e.getEntityPos()));
		switch (c.hbForm) {
			case 1 -> corners(b, col, w);
			case 2 -> GizmoDrawing.box(b, DrawStyle.filledAndStroked(col, w, fill));
			case 3 -> {
				Vec3d m = new Vec3d((b.minX + b.maxX) / 2, b.minY + 0.03, (b.minZ + b.maxZ) / 2);
				float r = (float) Math.max(0.2, b.getLengthX() * 0.72);
				ring(m, r, col, w);
				ring(m, r * 0.72f, fill, Math.max(1, w * 0.6f));
				double a = Util.getMeasuringTimeMs() % 4000 / 4000.0 * Math.PI * 2;
				for (int i = 0; i < 4; i++) {
					double k = a + i * Math.PI / 2, x = Math.cos(k), z = Math.sin(k);
					GizmoDrawing.line(m.add(x * r, 0, z * r), m.add(x * r * 1.28, 0, z * r * 1.28), col, w);
				}
			}
			default -> GizmoDrawing.box(b, DrawStyle.stroked(col, w));
		}
		if (c.hbEye && e instanceof LivingEntity) {
			double y = pos.y + e.getStandingEyeHeight();
			GizmoDrawing.box(new Box(b.minX, y - 0.01, b.minZ, b.maxX, y + 0.01, b.maxZ), DrawStyle.stroked(HitFx.mix(col, 0xFFFFFFFF, 0.5f), Math.max(1, w * 0.7f)));
		}
		if (c.hbLook) {
			Vec3d eye = pos.add(0, e.getStandingEyeHeight(), 0);
			GizmoDrawing.arrow(eye, eye.add(e.getRotationVec(td).multiply(2)), HitFx.mix(col, 0xFFFFFFFF, 0.3f), Math.max(1, w * 0.7f));
		}
	}

	private static void ring(Vec3d m, float r, int col, float w) {
		int n = 40;
		Vec3d a = m.add(r, 0, 0);
		for (int i = 1; i <= n; i++) {
			double k = Math.PI * 2 * i / n;
			Vec3d b = m.add(Math.cos(k) * r, 0, Math.sin(k) * r);
			GizmoDrawing.line(a, b, col, w);
			a = b;
		}
	}

	private static void corners(Box b, int col, float w) {
		double l = Math.min(Math.min(b.getLengthX(), b.getLengthZ()) * 0.34, b.getLengthY() * 0.3);
		for (int i = 0; i < 8; i++) {
			double x = (i & 1) == 0 ? b.minX : b.maxX, y = (i & 2) == 0 ? b.minY : b.maxY, z = (i & 4) == 0 ? b.minZ : b.maxZ;
			Vec3d p = new Vec3d(x, y, z);
			GizmoDrawing.line(p, p.add((i & 1) == 0 ? l : -l, 0, 0), col, w);
			GizmoDrawing.line(p, p.add(0, (i & 2) == 0 ? l : -l, 0), col, w);
			GizmoDrawing.line(p, p.add(0, 0, (i & 4) == 0 ? l : -l), col, w);
		}
	}
}
