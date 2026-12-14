package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.Entity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public final class Fx {
	public enum Shape { BURST, RING, COLUMN, SPIRAL, BIG }

	public record Def(String name, ParticleEffect effect, Shape shape, int count, int c1, int c2) {}

	public static final Def[] DEFS = {
		new Def("Herzregen", ParticleTypes.HEART, Shape.COLUMN, 14, 0xFFFF5A8A, 0xFFFF9EBB),
		new Def("Flammenring", ParticleTypes.FLAME, Shape.RING, 36, 0xFFFF8A1F, 0xFFFFD23F),
		new Def("Seelenspirale", ParticleTypes.SOUL_FIRE_FLAME, Shape.SPIRAL, 40, 0xFF3FD8FF, 0xFF9AF0FF),
		new Def("Krit-Explosion", ParticleTypes.CRIT, Shape.BURST, 30, 0xFFFFE066, 0xFFFFFFFF),
		new Def("Zauberblitz", ParticleTypes.ENCHANTED_HIT, Shape.BURST, 30, 0xFF5CE1E6, 0xFFB8F5F7),
		new Def("Totem-Fontäne", ParticleTypes.TOTEM_OF_UNDYING, Shape.COLUMN, 26, 0xFF7BE35A, 0xFFE9D85A),
		new Def("Funkenregen", ParticleTypes.ELECTRIC_SPARK, Shape.BURST, 32, 0xFF8FD0FF, 0xFFFFFFFF),
		new Def("Feuerwerk", ParticleTypes.FIREWORK, Shape.BIG, 50, 0xFFFF4D6D, 0xFFFFD166),
		new Def("Endstab-Wirbel", ParticleTypes.END_ROD, Shape.SPIRAL, 40, 0xFFFFFFFF, 0xFFD9C8FF),
		new Def("Schneesturm", ParticleTypes.SNOWFLAKE, Shape.BURST, 40, 0xFFE8F6FF, 0xFFA9D6FF),
		new Def("Seelenaufstieg", ParticleTypes.SOUL, Shape.COLUMN, 16, 0xFF7FA8FF, 0xFFBFD4FF),
		new Def("Hexenzauber", ParticleTypes.WITCH, Shape.SPIRAL, 36, 0xFFB45CFF, 0xFFE0A8FF),
		new Def("Wutwolke", ParticleTypes.ANGRY_VILLAGER, Shape.RING, 8, 0xFFFF4040, 0xFFFF9090),
	};

	private static final Random R = new Random();

	public static String nameOf(int idx) {
		return idx <= 0 || idx > DEFS.length ? "Aus" : DEFS[idx - 1].name();
	}

	/** Spielt den Effekt mit echten Partikeln an der Position der Entity. */
	public static void spawnWorld(Def d, Entity e, float mult) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ParticleManager pm = mc.particleManager;
		if (pm == null || mc.world == null || e == null) return;
		double x = e.getX(), y = e.getY(), z = e.getZ();
		double h = Math.max(1.0, e.getHeight());
		int n = Math.max(1, Math.round(d.count() * mult));
		for (int i = 0; i < n; i++) {
			double a = R.nextDouble() * Math.PI * 2;
			double px = x, py = y, pz = z, vx = 0, vy = 0, vz = 0;
			switch (d.shape()) {
				case BURST, BIG -> {
					double sp = d.shape() == Shape.BIG ? 0.35 : 0.22;
					double b = R.nextDouble() * Math.PI - Math.PI / 2;
					py = y + h * 0.55;
					vx = Math.cos(a) * Math.cos(b) * sp;
					vy = Math.sin(b) * sp + 0.05;
					vz = Math.sin(a) * Math.cos(b) * sp;
				}
				case RING -> {
					px = x + Math.cos(a) * 0.9;
					pz = z + Math.sin(a) * 0.9;
					py = y + h * 0.5;
					vx = Math.cos(a) * 0.04;
					vz = Math.sin(a) * 0.04;
					vy = 0.02;
				}
				case COLUMN -> {
					px = x + (R.nextDouble() - 0.5) * 0.6;
					pz = z + (R.nextDouble() - 0.5) * 0.6;
					py = y + R.nextDouble() * h * 0.3;
					vy = 0.12 + R.nextDouble() * 0.1;
				}
				case SPIRAL -> {
					double t = (double) i / n;
					double ang = t * Math.PI * 6;
					px = x + Math.cos(ang) * 0.7;
					pz = z + Math.sin(ang) * 0.7;
					py = y + t * h * 1.2;
					vx = -Math.sin(ang) * 0.03;
					vz = Math.cos(ang) * 0.03;
					vy = 0.02;
				}
			}
			pm.addParticle(d.effect(), px, py, pz, vx, vy, vz);
		}
	}

	// ---- 2D-Vorschau im Menü ----
	public static final class PP {
		float x, y, vx, vy, size;
		int life, max, color;
	}

	public static final List<PP> PREVIEW = new ArrayList<>();
	private static long lastStep;

	public static void spawnPreview(Def d, float cx, float feetY, float h, float mult) {
		int n = Math.max(1, Math.round(d.count() * mult));
		for (int i = 0; i < n; i++) {
			PP p = new PP();
			double a = R.nextDouble() * Math.PI * 2;
			double t = (double) i / n;
			p.x = cx;
			p.y = feetY - h * 0.55f;
			switch (d.shape()) {
				case BURST, BIG -> {
					double sp = d.shape() == Shape.BIG ? 3.4 : 2.4;
					double r = 0.4 + R.nextDouble() * 0.6;
					p.vx = (float) (Math.cos(a) * sp * r);
					p.vy = (float) (Math.sin(a) * sp * r);
				}
				case RING -> {
					p.x = cx + (float) Math.cos(a) * 30f;
					p.y = feetY - h * 0.5f + (float) Math.sin(a) * 7f;
					p.vx = (float) Math.cos(a) * 0.5f;
					p.vy = -0.2f;
				}
				case COLUMN -> {
					p.x = cx + (float) (R.nextDouble() - 0.5) * 26f;
					p.y = feetY - (float) R.nextDouble() * h * 0.3f;
					p.vy = -(1.4f + (float) R.nextDouble() * 1.2f);
				}
				case SPIRAL -> {
					double ang = t * Math.PI * 6;
					p.x = cx + (float) Math.cos(ang) * 26f;
					p.y = feetY - (float) t * h * 1.1f;
					p.vx = (float) -Math.sin(ang) * 0.5f;
					p.vy = -0.5f;
				}
			}
			p.max = 22 + R.nextInt(18);
			p.color = (i % 2 == 0) ? d.c1() : d.c2();
			p.size = 2 + R.nextInt(2);
			PREVIEW.add(p);
		}
	}

	public static void drawPreview(DrawContext c) {
		long now = Util.getMeasuringTimeMs();
		if (now - lastStep >= 50) {
			lastStep = now;
			Iterator<PP> it = PREVIEW.iterator();
			while (it.hasNext()) {
				PP p = it.next();
				p.x += p.vx;
				p.y += p.vy;
				p.vx *= 0.95f;
				p.vy *= 0.95f;
				if (++p.life >= p.max) it.remove();
			}
		}
		for (PP p : PREVIEW) {
			int a = (int) (255 * (1f - (float) p.life / p.max));
			int col = (Math.max(0, Math.min(255, a)) << 24) | (p.color & 0xFFFFFF);
			int s = (int) p.size;
			c.fill((int) p.x, (int) p.y, (int) p.x + s, (int) p.y + s, col);
		}
	}
}
