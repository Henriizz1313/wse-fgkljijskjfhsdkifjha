package net.henrysmod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Kleine Block-Modelle für die Schulter-Pets. Einheit = 1 Pixel, y negativ = oben, Blickrichtung = -z,
 * Füße bei y = 0. Jede Box gehört zu einer Gruppe, die eigene Bewegungen hat (Kopf, Schwanz, Ohren, Flügel).
 */
public final class PetModels {
	public record Box(String group, float x0, float y0, float z0, float x1, float y1, float z1, int color) {}

	/** Drehpunkte der Gruppen pro Pet: {x, y, z}. */
	public record Pet(List<Box> boxes, Map<String, float[]> pivots, float tailSpeed) {}

	private static final int BLACK = 0xFF141418, WHITE = 0xFFF4EEE6;

	private static List<Box> legs(float x, float zf, float zb, float h, int col) {
		List<Box> l = new ArrayList<>();
		for (float sx : new float[]{-x, x - 1.2f}) {
			l.add(new Box("body", sx, -h, zf, sx + 1.2f, 0f, zf + 1.2f, col));
			l.add(new Box("body", sx, -h, zb, sx + 1.2f, 0f, zb + 1.2f, col));
		}
		return l;
	}

	/** Augen im Stil von Models.eyes, umgewandelt in Pet-Boxen (Gruppe "head"). */
	private static List<Box> eyes(String style, float gap, float top, float z, float size, int accent) {
		List<net.henrysmod.Models.Box> tmp = new ArrayList<>();
		net.henrysmod.Models.eyes(tmp, "head", style, gap, top, z, size, accent);
		List<Box> out = new ArrayList<>();
		for (net.henrysmod.Models.Box b : tmp) out.add(new Box("head", b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), b.color()));
		return out;
	}

	private static List<Box> eyesOld(float y, float z, float dx, int col) {
		return List.of(new Box("head", -dx - 1f, y, z - 0.15f, -dx, y + 1f, z + 0.05f, col),
			new Box("head", dx, y, z - 0.15f, dx + 1f, y + 1f, z + 0.05f, col));
	}

	public static Pet get(String id) {
		List<Box> b = new ArrayList<>();
		switch (id) {
			case "fox" -> {
				int o = 0xFFE37C30, d = 0xFF3A2A22;
				b.add(new Box("body", -2, -6, -3, 2, -2, 4, o));
				b.add(new Box("body", -1.5f, -5, -3.2f, 1.5f, -2.5f, -2.9f, WHITE));
				b.addAll(legs(2, -2.5f, 2.5f, 2, d));
				b.add(new Box("head", -2.5f, -9, -6.5f, 2.5f, -5, -2.5f, o));
				b.add(new Box("head", -2.6f, -6.5f, -6.6f, 2.6f, -5, -4.5f, WHITE));
				b.add(new Box("head", -1, -7, -8.5f, 1, -5.5f, -6.5f, WHITE));
				b.add(new Box("head", -0.5f, -7.1f, -8.8f, 0.5f, -6.4f, -8.4f, BLACK));
				b.addAll(eyes("shiny", 1.5f, -8.2f, -6.5f, 1.2f, BLACK));
				b.add(new Box("head", -2.5f, -11, -5, -1, -9, -4, o));
				b.add(new Box("head", 1, -11, -5, 2.5f, -9, -4, o));
				b.add(new Box("head", -2.5f, -11, -5.05f, -1, -10.2f, -3.95f, d));
				b.add(new Box("head", 1, -11, -5.05f, 2.5f, -10.2f, -3.95f, d));
				b.add(new Box("tail", -1.5f, -6, 4, 1.5f, -3, 9, o));
				b.add(new Box("tail", -1.5f, -6, 9, 1.5f, -3, 11, WHITE));
				return new Pet(b, Map.of("head", new float[]{0, -6, -3}, "tail", new float[]{0, -5, 4}), 6f);
			}
			case "dog" -> {
				int c = 0xFFD9D4CC, dk = 0xFF8A8276;
				b.add(new Box("body", -2, -6.5f, -3.5f, 2, -2.5f, 4, c));
				b.add(new Box("body", -2.6f, -7, -3.6f, 2.6f, -6, -2.4f, 0xFFD02A2A));
				b.add(new Box("body", -0.5f, -6.2f, -3.9f, 0.5f, -5.4f, -3.6f, 0xFFFFC21A));
				b.addAll(legs(2, -3, 2.5f, 2.5f, c));
				b.add(new Box("head", -2.5f, -10, -7, 2.5f, -6, -3, c));
				b.add(new Box("head", -1.2f, -8, -9.5f, 1.2f, -6, -7, 0xFFC8BFB2));
				b.add(new Box("head", -0.6f, -8.2f, -9.8f, 0.6f, -7.4f, -9.4f, BLACK));
				b.addAll(eyes("big", 1.4f, -9.4f, -7f, 1.6f, 0xFF6A4A2A));
				b.add(new Box("earL", -2.6f, -11.5f, -5, -1, -10, -4, dk));
				b.add(new Box("earR", 1, -11.5f, -5, 2.6f, -10, -4, dk));
				b.add(new Box("tail", -0.8f, -7.5f, 4, 0.8f, -6, 8.5f, c));
				return new Pet(b, Map.of("head", new float[]{0, -7, -3.5f}, "tail", new float[]{0, -6.5f, 4},
					"earL", new float[]{-1.8f, -10, -4.5f}, "earR", new float[]{1.8f, -10, -4.5f}), 9f);
			}
			case "cat" -> {
				int c = 0xFF3A3A44, l = 0xFF55555F;
				b.add(new Box("body", -1.5f, -5, -3, 1.5f, -2, 4, c));
				b.addAll(legs(1.5f, -2.5f, 2.5f, 2, c));
				b.add(new Box("head", -2, -8, -6, 2, -4.5f, -2.5f, c));
				b.add(new Box("head", -1, -6, -6.6f, 1, -4.8f, -5.9f, l));
				b.add(new Box("head", -0.4f, -6.3f, -6.8f, 0.4f, -5.8f, -6.5f, 0xFFFF8FB0));
				b.addAll(eyes("slit", 1.1f, -7.6f, -6f, 1.4f, 0xFF6BE36B));
				b.add(new Box("earL", -2, -9.5f, -4.5f, -0.8f, -8, -3.5f, c));
				b.add(new Box("earR", 0.8f, -9.5f, -4.5f, 2, -8, -3.5f, c));
				b.add(new Box("tail", -0.5f, -5, 4, 0.5f, -4, 10.5f, c));
				return new Pet(b, Map.of("head", new float[]{0, -5, -2.8f}, "tail", new float[]{0, -4.5f, 4},
					"earL", new float[]{-1.4f, -8, -4}, "earR", new float[]{1.4f, -8, -4}), 2.5f);
			}
			case "bunny" -> {
				int c = 0xFFF2F0F0, p = 0xFFFFB3C6;
				b.add(new Box("body", -2, -5, -2, 2, -1, 3, c));
				b.add(new Box("body", -2, -1, -2.5f, -0.8f, 0, 1, c));
				b.add(new Box("body", 0.8f, -1, -2.5f, 2, 0, 1, c));
				b.add(new Box("body", -1, -4, 3, 1, -2, 4.5f, 0xFFFFFFFF));
				b.add(new Box("head", -1.8f, -8, -4.5f, 1.8f, -4.5f, -1, c));
				b.add(new Box("head", -0.4f, -6, -4.8f, 0.4f, -5.4f, -4.4f, p));
				b.addAll(eyes("cute", 1.1f, -7.4f, -4.5f, 1.3f, 0xFF3A1A20));
				b.add(new Box("earL", -1.5f, -13, -3, -0.5f, -8, -2.2f, c));
				b.add(new Box("earL", -1.3f, -12.5f, -3.1f, -0.7f, -8.5f, -2.9f, p));
				b.add(new Box("earR", 0.5f, -13, -3, 1.5f, -8, -2.2f, c));
				b.add(new Box("earR", 0.7f, -12.5f, -3.1f, 1.3f, -8.5f, -2.9f, p));
				return new Pet(b, Map.of("head", new float[]{0, -5, -2}, "tail", new float[]{0, -3, 3},
					"earL", new float[]{-1, -8, -2.6f}, "earR", new float[]{1, -8, -2.6f}), 3f);
			}
			case "penguin" -> {
				int c = 0xFF2A2A38, or = 0xFFFFA21A;
				b.add(new Box("body", -2, -8, -2, 2, -0.6f, 2, c));
				b.add(new Box("body", -1.6f, -7, -2.15f, 1.6f, -1, -1.9f, WHITE));
				b.add(new Box("body", -1.6f, -0.6f, -2.6f, -0.3f, 0, 0.5f, or));
				b.add(new Box("body", 0.3f, -0.6f, -2.6f, 1.6f, 0, 0.5f, or));
				b.add(new Box("head", -1.8f, -11, -1.8f, 1.8f, -8, 1.8f, c));
				b.add(new Box("head", -1.2f, -10.4f, -1.9f, 1.2f, -8.6f, -1.7f, WHITE));
				b.add(new Box("head", -0.6f, -9.6f, -2.9f, 0.6f, -9, -1.8f, or));
				b.addAll(eyes("happy", 0.9f, -10.3f, -1.9f, 1f, BLACK));
				b.add(new Box("wingL", -2.6f, -7, -1, -2, -3, 1, c));
				b.add(new Box("wingR", 2, -7, -1, 2.6f, -3, 1, c));
				return new Pet(b, Map.of("head", new float[]{0, -8, 0}, "wingL", new float[]{-2.3f, -7, 0},
					"wingR", new float[]{2.3f, -7, 0}), 3f);
			}
			default -> { // Mini-Drache
				int c = 0xFF7A3CE0, l = 0xFFB98CFF, y = 0xFFFFE066;
				b.add(new Box("body", -1.5f, -5, -3, 1.5f, -2, 3, c));
				b.add(new Box("body", -1.2f, -3, -3.1f, 1.2f, -2.1f, 2.5f, l));
				b.addAll(legs(1.5f, -2.5f, 1.8f, 2, c));
				b.add(new Box("head", -1.8f, -8, -6.5f, 1.8f, -5, -3, c));
				b.add(new Box("head", -1, -6.4f, -8, 1, -5, -6.5f, c));
				b.add(new Box("head", -1.5f, -9.5f, -4, -0.8f, -8, -3.2f, y));
				b.add(new Box("head", 0.8f, -9.5f, -4, 1.5f, -8, -3.2f, y));
				b.addAll(eyes("slit", 1.1f, -7.8f, -6.5f, 1.4f, y));
				b.add(new Box("tail", -0.8f, -4.5f, 3, 0.8f, -3, 8, c));
				b.add(new Box("tail", -1.2f, -4.8f, 8, 1.2f, -3.8f, 9.5f, l));
				b.add(new Box("wingL", -6, -6, -1, -1.6f, -5.6f, 2.5f, l));
				b.add(new Box("wingR", 1.6f, -6, -1, 6, -5.6f, 2.5f, l));
				return new Pet(b, Map.of("head", new float[]{0, -5.5f, -3}, "tail", new float[]{0, -3.8f, 3},
					"wingL", new float[]{-1.5f, -5.8f, 0.5f}, "wingR", new float[]{1.5f, -5.8f, 0.5f}), 4f);
			}
		}
	}

	/** Bewegung einer Gruppe: {yaw, pitch, roll} in Grad. */
	public static float[] pose(String group, Pet pet, double t) {
		return switch (group) {
			case "head" -> new float[]{(float) (Math.sin(t * 0.6) * 25), (float) (Math.sin(t * 1.1) * 6), 0};
			case "tail" -> new float[]{(float) (Math.sin(t * pet.tailSpeed()) * 28), 0, 0};
			case "earL" -> new float[]{0, (float) (Math.sin(t * 3) * 10), (float) (-6 + Math.sin(t * 2) * 6)};
			case "earR" -> new float[]{0, (float) (Math.sin(t * 3 + 1) * 10), (float) (6 - Math.sin(t * 2) * 6)};
			case "wingL" -> new float[]{0, 0, (float) (20 + Math.sin(t * 7) * 30)};
			case "wingR" -> new float[]{0, 0, (float) (-20 - Math.sin(t * 7) * 30)};
			default -> new float[]{0, 0, 0};
		};
	}
}
