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
	public enum Shape { BURST, RING, COLUMN, SPIRAL, SHOCK }

	/** Zwei Partikel-Ebenen pro Effekt. */
	public record Def(String name, ParticleEffect e1, Shape s1, int n1, ParticleEffect e2, Shape s2, int n2, int c1, int c2) {}

	public static final Def[] DEFS = {
		new Def("Herz-Explosion", ParticleTypes.HEART, Shape.BURST, 26, ParticleTypes.HEART, Shape.COLUMN, 16, 0xFFFF5A8A, 0xFFFF9EBB),
		new Def("Flammen-Inferno", ParticleTypes.FLAME, Shape.RING, 60, ParticleTypes.LAVA, Shape.COLUMN, 14, 0xFFFF8A1F, 0xFFFFD23F),
		new Def("Seelen-Wirbel", ParticleTypes.SOUL_FIRE_FLAME, Shape.SPIRAL, 70, ParticleTypes.SOUL, Shape.COLUMN, 20, 0xFF3FD8FF, 0xFF9AF0FF),
		new Def("Krit-Nova", ParticleTypes.CRIT, Shape.BURST, 70, ParticleTypes.ENCHANTED_HIT, Shape.SHOCK, 50, 0xFFFFE066, 0xFFFFFFFF),
		new Def("Zauber-Blitz", ParticleTypes.ENCHANTED_HIT, Shape.BURST, 60, ParticleTypes.END_ROD, Shape.SPIRAL, 40, 0xFF5CE1E6, 0xFFB8F5F7),
		new Def("Totem-Fontäne", ParticleTypes.TOTEM_OF_UNDYING, Shape.COLUMN, 60, ParticleTypes.TOTEM_OF_UNDYING, Shape.BURST, 40, 0xFF7BE35A, 0xFFE9D85A),
		new Def("Funkenregen", ParticleTypes.ELECTRIC_SPARK, Shape.BURST, 70, ParticleTypes.ELECTRIC_SPARK, Shape.SHOCK, 50, 0xFF8FD0FF, 0xFFFFFFFF),
		new Def("Mega-Feuerwerk", ParticleTypes.FIREWORK, Shape.BURST, 100, ParticleTypes.FIREWORK, Shape.SHOCK, 50, 0xFFFF4D6D, 0xFFFFD166),
		new Def("Endstab-Galaxie", ParticleTypes.END_ROD, Shape.SPIRAL, 80, ParticleTypes.END_ROD, Shape.RING, 40, 0xFFFFFFFF, 0xFFD9C8FF),
		new Def("Schneesturm", ParticleTypes.SNOWFLAKE, Shape.BURST, 80, ParticleTypes.SNOWFLAKE, Shape.COLUMN, 40, 0xFFE8F6FF, 0xFFA9D6FF),
		new Def("Seelenaufstieg", ParticleTypes.SOUL, Shape.COLUMN, 36, ParticleTypes.SOUL_FIRE_FLAME, Shape.SPIRAL, 36, 0xFF7FA8FF, 0xFFBFD4FF),
		new Def("Hexenzauber", ParticleTypes.WITCH, Shape.SPIRAL, 70, ParticleTypes.WITCH, Shape.BURST, 36, 0xFFB45CFF, 0xFFE0A8FF),
		new Def("Wutwolke", ParticleTypes.ANGRY_VILLAGER, Shape.RING, 16, ParticleTypes.LARGE_SMOKE, Shape.BURST, 30, 0xFFFF4040, 0xFF999999),
		new Def("Explosion", ParticleTypes.EXPLOSION, Shape.BURST, 10, ParticleTypes.FLAME, Shape.BURST, 60, 0xFFFFB347, 0xFFFF5A1F),
	};

	private static final Random R = new Random();

	public static String nameOf(int idx) {
		return idx <= 0 || idx > DEFS.length ? "Aus" : DEFS[idx - 1].name();
	}

	public static void spawnWorld(Def d, Entity e, float mult) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ParticleManager pm = mc.particleManager;
		if (pm == null || mc.world == null || e == null) return;
		double h = Math.max(1.0, e.getHeight());
		layer(pm, d.e1(), d.s1(), Math.round(d.n1() * mult), e.getX(), e.getY(), e.getZ(), h);
		layer(pm, d.e2(), d.s2(), Math.round(d.n2() * mult), e.getX(), e.getY(), e.getZ(), h);
	}

	private static void layer(ParticleManager pm, ParticleEffect eff, Shape shape, int n, double x, double y, double z, double h) {
		for (int i = 0; i < n; i++) {
			double a = R.nextDouble() * Math.PI * 2;
			double px = x, py = y, pz = z, vx = 0, vy = 0, vz = 0;
			switch (shape) {
				case BURST -> {
					double sp = 0.30 + R.nextDouble() * 0.22;
					double b = R.nextDouble() * Math.PI - Math.PI / 2;
					py = y + h * 0.55;
					vx = Math.cos(a) * Math.cos(b) * sp;
					vy = Math.sin(b) * sp + 0.06;
					vz = Math.sin(a) * Math.cos(b) * sp;
				}
				case RING -> {
					px = x + Math.cos(a) * 1.5;
					pz = z + Math.sin(a) * 1.5;
					py = y + h * 0.5;
					vx = Math.cos(a) * 0.07;
					vz = Math.sin(a) * 0.07;
					vy = 0.03;
				}
				case COLUMN -> {
					px = x + (R.nextDouble() - 0.5) * 0.9;
					pz = z + (R.nextDouble() - 0.5) * 0.9;
					py = y + R.nextDouble() * h * 0.3;
					vy = 0.18 + R.nextDouble() * 0.15;
				}
				case SPIRAL -> {
					double t = (double) i / Math.max(1, n);
					double ang = t * Math.PI * 8;
					px = x + Math.cos(ang) * 1.3;
					pz = z + Math.sin(ang) * 1.3;
					py = y + t * h * 1.6;
					vx = -Math.sin(ang) * 0.05;
					vz = Math.cos(ang) * 0.05;
					vy = 0.03;
				}
				case SHOCK -> {
					px = x + Math.cos(a) * 0.4;
					pz = z + Math.sin(a) * 0.4;
					py = y + 0.15;
					vx = Math.cos(a) * 0.30;
					vz = Math.sin(a) * 0.30;
					vy = 0.02;
				}
			}
			pm.addParticle(eff, px, py, pz, vx, vy, vz);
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
		pLayer(d.s1(), Math.max(8, Math.round(d.n1() * mult / 2)), cx, feetY, h, d.c1());
		pLayer(d.s2(), Math.max(8, Math.round(d.n2() * mult / 2)), cx, feetY, h, d.c2());
	}

	private static void pLayer(Shape shape, int n, float cx, float feetY, float h, int color) {
		for (int i = 0; i < n; i++) {
			PP p = new PP();
			double a = R.nextDouble() * Math.PI * 2;
			double t = (double) i / n;
			p.x = cx;
			p.y = feetY - h * 0.55f;
			switch (shape) {
				case BURST -> {
					double sp = 3.0 + R.nextDouble() * 2.0;
					p.vx = (float) (Math.cos(a) * sp);
					p.vy = (float) (Math.sin(a) * sp);
				}
				case RING -> {
					p.x = cx + (float) Math.cos(a) * 36f;
					p.y = feetY - h * 0.5f + (float) Math.sin(a) * 8f;
					p.vx = (float) Math.cos(a) * 0.7f;
					p.vy = -0.3f;
				}
				case COLUMN -> {
					p.x = cx + (float) (R.nextDouble() - 0.5) * 30f;
					p.y = feetY - (float) R.nextDouble() * h * 0.3f;
					p.vy = -(1.8f + (float) R.nextDouble() * 1.6f);
				}
				case SPIRAL -> {
					double ang = t * Math.PI * 8;
					p.x = cx + (float) Math.cos(ang) * 30f;
					p.y = feetY - (float) t * h * 1.2f;
					p.vx = (float) -Math.sin(ang) * 0.6f;
					p.vy = -0.6f;
				}
				case SHOCK -> {
					p.y = feetY - 4f;
					p.vx = (float) Math.cos(a) * 3.6f;
					p.vy = (float) Math.sin(a) * 0.6f;
				}
			}
			p.max = 24 + R.nextInt(20);
			p.color = color;
			p.size = 2 + R.nextInt(3);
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
