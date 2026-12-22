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

	static List<Box> legs(float x, float zf, float zb, float h, int col) {
		List<Box> l = new ArrayList<>();
		for (float sx : new float[]{-x, x - 1.2f}) {
			l.add(new Box("body", sx, -h, zf, sx + 1.2f, 0f, zf + 1.2f, col));
			l.add(new Box("body", sx, -h, zb, sx + 1.2f, 0f, zb + 1.2f, col));
		}
		return l;
	}

	/** Augen im Stil von Models.eyes, umgewandelt in Pet-Boxen (Gruppe "head"). */
	static List<Box> eyes(String style, float gap, float top, float z, float size, int accent) {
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
		Pet fresh = PetsNew.get(id);
		if (fresh != null) return fresh;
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
			case "panda" -> {
				int w = 0xFFF2F2F0, k = 0xFF1E1E24;
				b.add(new Box("body", -2.5f, -6, -3, 2.5f, -2, 3.5f, w));
				b.add(new Box("body", -2.6f, -6.1f, -1, 2.6f, -3.5f, 1.5f, k));
				b.addAll(legs(2.5f, -2.5f, 2.3f, 2, k));
				b.add(new Box("head", -2.6f, -9.5f, -6.5f, 2.6f, -5, -2.5f, w));
				b.add(new Box("head", -2f, -8.4f, -6.6f, -0.6f, -7f, -6.4f, k));
				b.add(new Box("head", 0.6f, -8.4f, -6.6f, 2f, -7f, -6.4f, k));
				b.add(new Box("head", -1.5f, -8f, -6.75f, -1f, -7.4f, -6.55f, 0xFFFFFFFF));
				b.add(new Box("head", 1f, -8f, -6.75f, 1.5f, -7.4f, -6.55f, 0xFFFFFFFF));
				b.add(new Box("head", -1, -6.6f, -7.4f, 1, -5.2f, -6.4f, w));
				b.add(new Box("head", -0.4f, -6.6f, -7.6f, 0.4f, -6f, -7.3f, k));
				b.add(new Box("earL", -2.8f, -10.6f, -5, -1.4f, -9.2f, -4, k));
				b.add(new Box("earR", 1.4f, -10.6f, -5, 2.8f, -9.2f, -4, k));
				return new Pet(b, Map.of("head", new float[]{0, -6, -3}, "earL", new float[]{-2, -9.5f, -4.5f}, "earR", new float[]{2, -9.5f, -4.5f}), 2f);
			}
			case "red_panda" -> {
				int o = 0xFFC8502A, d = 0xFF3A1A14;
				b.add(new Box("body", -1.8f, -5.5f, -3, 1.8f, -2, 3.5f, o));
				b.addAll(legs(1.8f, -2.5f, 2.3f, 2, d));
				b.add(new Box("head", -2.4f, -9, -6.2f, 2.4f, -5, -2.6f, o));
				b.add(new Box("head", -2.4f, -7.4f, -6.3f, -1f, -6f, -6.1f, WHITE));
				b.add(new Box("head", 1f, -7.4f, -6.3f, 2.4f, -6f, -6.1f, WHITE));
				b.add(new Box("head", -1, -6.6f, -7.2f, 1, -5.2f, -6.2f, WHITE));
				b.add(new Box("head", -0.4f, -6.6f, -7.4f, 0.4f, -6.1f, -7.1f, BLACK));
				b.addAll(eyes("shiny", 1.2f, -8.1f, -6.2f, 1.1f, BLACK));
				b.add(new Box("earL", -2.4f, -10.4f, -4.8f, -1, -9, -3.8f, WHITE));
				b.add(new Box("earR", 1, -10.4f, -4.8f, 2.4f, -9, -3.8f, WHITE));
				for (int i = 0; i < 4; i++)
					b.add(new Box("tail", -1.3f, -5.6f, 3.5f + i * 1.6f, 1.3f, -3.2f, 5.1f + i * 1.6f, i % 2 == 0 ? o : 0xFF7A2A14));
				return new Pet(b, Map.of("head", new float[]{0, -6, -3}, "tail", new float[]{0, -4.5f, 3.5f},
					"earL", new float[]{-1.7f, -9, -4.3f}, "earR", new float[]{1.7f, -9, -4.3f}), 3f);
			}
			case "frog" -> {
				int g = 0xFF5AAE3A, l = 0xFFB8E07A;
				b.add(new Box("body", -2.5f, -4, -2.5f, 2.5f, -0.6f, 3, g));
				b.add(new Box("body", -2, -2, -2.6f, 2, -0.6f, 2, l));
				b.add(new Box("body", -3.2f, -1.2f, 1, -1.6f, 0, 3.5f, g));
				b.add(new Box("body", 1.6f, -1.2f, 1, 3.2f, 0, 3.5f, g));
				b.add(new Box("body", -2.6f, -0.6f, -3, -1.4f, 0, -1.5f, g));
				b.add(new Box("body", 1.4f, -0.6f, -3, 2.6f, 0, -1.5f, g));
				b.add(new Box("head", -2.6f, -6, -4.5f, 2.6f, -3.6f, -1, g));
				b.add(new Box("head", -2.6f, -7, -3.6f, -0.8f, -5.6f, -2, g));
				b.add(new Box("head", 0.8f, -7, -3.6f, 2.6f, -5.6f, -2, g));
				b.add(new Box("head", -2.3f, -6.8f, -3.7f, -1.1f, -5.8f, -3.5f, BLACK));
				b.add(new Box("head", 1.1f, -6.8f, -3.7f, 2.3f, -5.8f, -3.5f, BLACK));
				b.add(new Box("head", -2f, -6.6f, -3.75f, -1.6f, -6.2f, -3.65f, 0xFFFFFFFF));
				b.add(new Box("head", 1.4f, -6.6f, -3.75f, 1.8f, -6.2f, -3.65f, 0xFFFFFFFF));
				b.add(new Box("head", -1.6f, -4.1f, -4.6f, 1.6f, -3.8f, -4.4f, 0xFF2A4A1A));
				return new Pet(b, Map.of("head", new float[]{0, -4, -1}), 2f);
			}
			case "axolotl" -> {
				int p = 0xFFFF9EC8, d = 0xFFE0508A;
				b.add(new Box("body", -1.6f, -3.4f, -3, 1.6f, -0.8f, 3.5f, p));
				b.addAll(legs(2f, -2.2f, 2.2f, 1, p));
				b.add(new Box("head", -2.4f, -5, -6.2f, 2.4f, -1.4f, -2.6f, p));
				b.addAll(eyes("cute", 1.4f, -4.2f, -6.2f, 1.1f, BLACK));
				b.add(new Box("head", -0.8f, -2.4f, -6.3f, 0.8f, -2.1f, -6.1f, d));
				for (int sd = -1; sd <= 1; sd += 2)
					for (int k = 0; k < 3; k++)
						b.add(new Box("head", sd > 0 ? 2.4f : -3.8f, -5.2f + k * 1.4f, -4f, sd > 0 ? 3.8f : -2.4f, -4.6f + k * 1.4f, -3.4f, d));
				b.add(new Box("tail", -0.4f, -3.6f, 3.5f, 0.4f, -0.8f, 8.5f, p));
				b.add(new Box("tail", -0.15f, -4.2f, 4, 0.15f, -0.4f, 8.5f, d));
				return new Pet(b, Map.of("head", new float[]{0, -2.5f, -2.6f}, "tail", new float[]{0, -2, 3.5f}), 3f);
			}
			case "bee" -> {
				int y = 0xFFFFC21A, k = 0xFF2A1E14;
				b.add(new Box("body", -2.2f, -6.5f, -3.5f, 2.2f, -2.5f, 3.5f, y));
				b.add(new Box("body", -2.25f, -6.55f, -1, 2.25f, -2.45f, 0.4f, k));
				b.add(new Box("body", -2.25f, -6.55f, 1.6f, 2.25f, -2.45f, 3, k));
				b.add(new Box("body", -0.3f, -4.8f, 3.5f, 0.3f, -4.2f, 4.6f, k));
				b.add(new Box("head", -2.25f, -6.6f, -3.6f, 2.25f, -2.4f, -3.5f, y));
				b.addAll(eyes("big", 1.2f, -5.6f, -3.6f, 1.3f, k));
				b.add(new Box("head", -1.4f, -8.6f, -3.2f, -1f, -6.5f, -2.8f, k));
				b.add(new Box("head", 1f, -8.6f, -3.2f, 1.4f, -6.5f, -2.8f, k));
				b.add(new Box("wingL", -5.5f, -7, -1.5f, -1, -6.7f, 1.5f, 0xB0E8F4FF));
				b.add(new Box("wingR", 1, -7, -1.5f, 5.5f, -6.7f, 1.5f, 0xB0E8F4FF));
				return new Pet(b, Map.of("head", new float[]{0, -4.5f, -3.5f}, "wingL", new float[]{-1.2f, -6.8f, 0}, "wingR", new float[]{1.2f, -6.8f, 0}), 3f);
			}
			case "owl" -> {
				int br = 0xFF8A6440, l = 0xFFD8C098, or = 0xFFFFA21A;
				b.add(new Box("body", -2.2f, -7, -2, 2.2f, -0.6f, 2, br));
				b.add(new Box("body", -1.6f, -5.8f, -2.1f, 1.6f, -1, -1.9f, l));
				b.add(new Box("body", -1.4f, -0.6f, -2.2f, -0.4f, 0, 0, or));
				b.add(new Box("body", 0.4f, -0.6f, -2.2f, 1.4f, 0, 0, or));
				b.add(new Box("head", -2.4f, -10.5f, -2.2f, 2.4f, -7, 2.2f, br));
				b.add(new Box("head", -2.1f, -9.8f, -2.3f, -0.2f, -7.8f, -2.1f, l));
				b.add(new Box("head", 0.2f, -9.8f, -2.3f, 2.1f, -7.8f, -2.1f, l));
				b.add(new Box("head", -1.6f, -9.4f, -2.4f, -0.7f, -8.3f, -2.25f, 0xFFFFD21A));
				b.add(new Box("head", 0.7f, -9.4f, -2.4f, 1.6f, -8.3f, -2.25f, 0xFFFFD21A));
				b.add(new Box("head", -1.3f, -9.1f, -2.5f, -1f, -8.6f, -2.35f, BLACK));
				b.add(new Box("head", 1f, -9.1f, -2.5f, 1.3f, -8.6f, -2.35f, BLACK));
				b.add(new Box("head", -0.35f, -8.2f, -2.9f, 0.35f, -7.4f, -2.2f, or));
				b.add(new Box("head", -2.4f, -11.6f, -0.8f, -1.4f, -10.4f, 0.4f, br));
				b.add(new Box("head", 1.4f, -11.6f, -0.8f, 2.4f, -10.4f, 0.4f, br));
				b.add(new Box("wingL", -2.8f, -6.6f, -1.2f, -2.2f, -2, 1.6f, 0xFF6A4A2A));
				b.add(new Box("wingR", 2.2f, -6.6f, -1.2f, 2.8f, -2, 1.6f, 0xFF6A4A2A));
				return new Pet(b, Map.of("head", new float[]{0, -7, 0}, "wingL", new float[]{-2.5f, -6.5f, 0}, "wingR", new float[]{2.5f, -6.5f, 0}), 3f);
			}
			case "duck" -> {
				int y = 0xFFFFE04A, or = 0xFFFF8A1A;
				b.add(new Box("body", -2, -5, -2.5f, 2, -1, 3.5f, y));
				b.add(new Box("body", -0.8f, -4.5f, 3.5f, 0.8f, -3.2f, 4.6f, y));
				b.add(new Box("body", -1.4f, -1, -1, -0.4f, 0, 0.5f, or));
				b.add(new Box("body", 0.4f, -1, -1, 1.4f, 0, 0.5f, or));
				b.add(new Box("head", -1.6f, -8.2f, -3.6f, 1.6f, -5, -0.4f, y));
				b.add(new Box("head", -1.1f, -6.4f, -5.2f, 1.1f, -5.6f, -3.6f, or));
				b.addAll(eyes("happy", 1f, -7.4f, -3.6f, 1f, BLACK));
				b.add(new Box("wingL", -2.5f, -4.5f, -1.5f, -2, -2, 2.5f, 0xFFF0CC3A));
				b.add(new Box("wingR", 2, -4.5f, -1.5f, 2.5f, -2, 2.5f, 0xFFF0CC3A));
				return new Pet(b, Map.of("head", new float[]{0, -5, -2}, "wingL", new float[]{-2.2f, -4.4f, 0.5f}, "wingR", new float[]{2.2f, -4.4f, 0.5f}), 3f);
			}
			case "chick" -> {
				int y = 0xFFFFE87A, or = 0xFFFF9A1A;
				b.add(new Box("body", -2, -4.5f, -2, 2, -0.8f, 2, y));
				b.add(new Box("body", -1.2f, -0.8f, -0.8f, -0.6f, 0, 0.4f, or));
				b.add(new Box("body", 0.6f, -0.8f, -0.8f, 1.2f, 0, 0.4f, or));
				b.add(new Box("head", -1.7f, -7.4f, -1.7f, 1.7f, -4.2f, 1.7f, y));
				b.add(new Box("head", -0.5f, -5.9f, -2.6f, 0.5f, -5.2f, -1.7f, or));
				b.addAll(eyes("cute", 0.9f, -6.6f, -1.7f, 0.9f, BLACK));
				b.add(new Box("head", -0.2f, -8.4f, -0.5f, 0.2f, -7.4f, 0.5f, y));
				b.add(new Box("wingL", -2.4f, -4, -1, -2, -1.8f, 1.2f, 0xFFF0D860));
				b.add(new Box("wingR", 2, -4, -1, 2.4f, -1.8f, 1.2f, 0xFFF0D860));
				return new Pet(b, Map.of("head", new float[]{0, -4.5f, 0}, "wingL", new float[]{-2.2f, -4, 0}, "wingR", new float[]{2.2f, -4, 0}), 3f);
			}
			case "pig" -> {
				int p = 0xFFF2A8B4, d = 0xFFD8788A;
				b.add(new Box("body", -2.4f, -6, -3.5f, 2.4f, -2, 4, p));
				b.addAll(legs(2.4f, -3, 2.8f, 2, p));
				b.add(new Box("head", -2.4f, -8.8f, -7, 2.4f, -4.6f, -3, p));
				b.add(new Box("head", -1.2f, -7, -7.8f, 1.2f, -5.4f, -6.9f, d));
				b.add(new Box("head", -0.7f, -6.5f, -7.9f, -0.3f, -6, -7.75f, 0xFF8A3A4A));
				b.add(new Box("head", 0.3f, -6.5f, -7.9f, 0.7f, -6, -7.75f, 0xFF8A3A4A));
				b.addAll(eyes("cute", 1.4f, -8f, -7f, 1f, BLACK));
				b.add(new Box("earL", -2.4f, -9.6f, -5.4f, -1.2f, -8.6f, -4.4f, d));
				b.add(new Box("earR", 1.2f, -9.6f, -5.4f, 2.4f, -8.6f, -4.4f, d));
				b.add(new Box("tail", -0.3f, -5.4f, 4, 0.3f, -4.6f, 5, d));
				return new Pet(b, Map.of("head", new float[]{0, -6, -3}, "tail", new float[]{0, -5, 4},
					"earL", new float[]{-1.8f, -8.6f, -4.9f}, "earR", new float[]{1.8f, -8.6f, -4.9f}), 8f);
			}
			case "sheep" -> {
				int w = 0xFFF4F2EE, f = 0xFF4A3E36;
				b.add(new Box("body", -2.8f, -7, -3.5f, 2.8f, -2.4f, 4, w));
				b.addAll(legs(2.2f, -2.6f, 2.6f, 2.4f, f));
				b.add(new Box("head", -1.7f, -8.6f, -6.8f, 1.7f, -5, -3.2f, f));
				b.add(new Box("head", -2.1f, -9.2f, -5.6f, 2.1f, -7.6f, -3, w));
				b.addAll(eyes("cute", 1f, -7.4f, -6.8f, 1f, 0xFFFFFFFF));
				b.add(new Box("earL", -2.8f, -8, -5, -1.7f, -7.3f, -4.2f, f));
				b.add(new Box("earR", 1.7f, -8, -5, 2.8f, -7.3f, -4.2f, f));
				return new Pet(b, Map.of("head", new float[]{0, -6.5f, -3.2f}, "earL", new float[]{-1.8f, -7.6f, -4.6f}, "earR", new float[]{1.8f, -7.6f, -4.6f}), 2f);
			}
			case "turtle" -> {
				int s = 0xFF3A7A3A, sk = 0xFF8AC86A, l = 0xFF5AA04A;
				b.add(new Box("body", -3, -4.5f, -3, 3, -1.2f, 3.5f, s));
				b.add(new Box("body", -2.2f, -5.2f, -2.2f, 2.2f, -4.5f, 2.7f, l));
				b.add(new Box("body", -3.1f, -1.4f, -3.1f, 3.1f, -1, 3.6f, 0xFFCFC06A));
				b.addAll(legs(3.2f, -2.8f, 2.5f, 1.2f, sk));
				b.add(new Box("head", -1.3f, -3.6f, -5.8f, 1.3f, -1.2f, -3, sk));
				b.addAll(eyes("happy", 0.8f, -3f, -5.8f, 0.9f, BLACK));
				b.add(new Box("tail", -0.4f, -2, 3.5f, 0.4f, -1.4f, 4.8f, sk));
				return new Pet(b, Map.of("head", new float[]{0, -2.4f, -3}, "tail", new float[]{0, -1.7f, 3.5f}), 2f);
			}
			case "slime" -> {
				int g = 0xB06ADB4A, d = 0xFF3A8A2A;
				b.add(new Box("body", -1.6f, -3.6f, -1.6f, 1.6f, -0.4f, 1.6f, d));
				b.add(new Box("body", -3, -6, -3, 3, 0, 3, g));
				b.add(new Box("body", -1.8f, -4.4f, -3.1f, -0.6f, -3.2f, -2.9f, 0xFF1A3A12));
				b.add(new Box("body", 0.6f, -4.4f, -3.1f, 1.8f, -3.2f, -2.9f, 0xFF1A3A12));
				b.add(new Box("body", -0.4f, -2.2f, -3.1f, 0.6f, -1.6f, -2.9f, 0xFF1A3A12));
				return new Pet(b, Map.of(), 2f);
			}
			case "ghost" -> {
				int w = 0xC8F4F6FF;
				b.add(new Box("body", -2.4f, -9, -2.4f, 2.4f, -2.5f, 2.4f, w));
				for (int i = 0; i < 4; i++) b.add(new Box("body", -2.4f + i * 1.2f, -2.5f, -2.4f, -1.6f + i * 1.2f, -1.2f - (i % 2) * 0.6f, 2.4f, w));
				b.add(new Box("body", -1.6f, -7.4f, -2.5f, -0.6f, -6, -2.35f, BLACK));
				b.add(new Box("body", 0.6f, -7.4f, -2.5f, 1.6f, -6, -2.35f, BLACK));
				b.add(new Box("body", -0.6f, -5.4f, -2.5f, 0.6f, -4.4f, -2.35f, BLACK));
				b.add(new Box("wingL", -3.4f, -6, -0.6f, -2.4f, -4.6f, 0.6f, w));
				b.add(new Box("wingR", 2.4f, -6, -0.6f, 3.4f, -4.6f, 0.6f, w));
				return new Pet(b, Map.of("wingL", new float[]{-2.4f, -5.5f, 0}, "wingR", new float[]{2.4f, -5.5f, 0}), 2f);
			}
			case "unicorn" -> {
				int w = 0xFFF8F4FF, g = 0xFFFFD86A;
				int[] mane = {0xFFFF6AB4, 0xFFB46CFF, 0xFF6AC8FF, 0xFF6AFFB4};
				b.add(new Box("body", -2, -7, -3.5f, 2, -3, 4, w));
				b.addAll(legs(2, -3, 2.8f, 3, w));
				b.add(new Box("head", -1.6f, -11, -6, 1.6f, -7.4f, -2.6f, w));
				b.add(new Box("head", -1.2f, -9.2f, -7.6f, 1.2f, -7.4f, -6, w));
				b.addAll(eyes("cute", 1f, -10f, -6f, 1f, 0xFF3A1A4A));
				b.add(new Box("head", -0.35f, -13.6f, -5.6f, 0.35f, -11, -4.9f, g));
				for (int i = 0; i < 4; i++) b.add(new Box("head", -0.7f, -11.4f + i * 1.2f, -3 + i * 0.4f, 0.7f, -10.2f + i * 1.2f, -1.8f + i * 0.4f, mane[i]));
				for (int i = 0; i < 4; i++) b.add(new Box("tail", -0.6f, -6.8f + i * 0.9f, 4 + i * 0.9f, 0.6f, -5.8f + i * 0.9f, 5.2f + i * 0.9f, mane[i]));
				return new Pet(b, Map.of("head", new float[]{0, -7.4f, -3}, "tail", new float[]{0, -6.5f, 4}), 4f);
			}
			case "phoenix" -> {
				int r = 0xFFFF5A1A, o = 0xFFFFB03A, y = 0xFFFFE86A;
				b.add(new Box("body", -1.6f, -6, -2.5f, 1.6f, -2.5f, 3, r));
				b.add(new Box("body", -1.2f, -5, -2.6f, 1.2f, -2.8f, 1, o));
				b.add(new Box("head", -1.4f, -8.6f, -4, 1.4f, -5.6f, -1.2f, r));
				b.add(new Box("head", -0.4f, -7.4f, -5.2f, 0.4f, -6.6f, -4, y));
				b.addAll(eyes("slit", 0.8f, -7.8f, -4f, 0.9f, y));
				b.add(new Box("head", -0.3f, -10.4f, -2.6f, 0.3f, -8.6f, -1.6f, y));
				b.add(new Box("wingL", -7, -6, -1.5f, -1.6f, -5.6f, 2.5f, o));
				b.add(new Box("wingL", -7, -6.05f, 1.2f, -3, -5.55f, 2.8f, y));
				b.add(new Box("wingR", 1.6f, -6, -1.5f, 7, -5.6f, 2.5f, o));
				b.add(new Box("wingR", 3, -6.05f, 1.2f, 7, -5.55f, 2.8f, y));
				b.add(new Box("tail", -1, -4, 3, 1, -3.4f, 8, o));
				b.add(new Box("tail", -0.5f, -4.1f, 6, 0.5f, -3.3f, 9.5f, y));
				return new Pet(b, Map.of("head", new float[]{0, -5.6f, -2}, "tail", new float[]{0, -3.7f, 3},
					"wingL", new float[]{-1.5f, -5.8f, 0.5f}, "wingR", new float[]{1.5f, -5.8f, 0.5f}), 4f);
			}
			case "hamster" -> {
				int o = 0xFFE8B070, w = 0xFFFFF0DC;
				b.add(new Box("body", -2.4f, -4.8f, -2.5f, 2.4f, -0.5f, 3, o));
				b.add(new Box("body", -1.8f, -3.6f, -2.6f, 1.8f, -0.6f, 1, w));
				b.add(new Box("head", -2.4f, -7.4f, -4.4f, 2.4f, -3.8f, -1, o));
				b.add(new Box("head", -2.5f, -5.4f, -4.5f, -1, -3.9f, -2.5f, w));
				b.add(new Box("head", 1, -5.4f, -4.5f, 2.5f, -3.9f, -2.5f, w));
				b.add(new Box("head", -0.3f, -5.6f, -4.6f, 0.3f, -5.1f, -4.4f, 0xFFFF8FA8));
				b.addAll(eyes("cute", 1.1f, -6.6f, -4.4f, 1f, BLACK));
				b.add(new Box("earL", -2.3f, -8.2f, -3, -1.3f, -7.2f, -2.4f, 0xFFFFB0C0));
				b.add(new Box("earR", 1.3f, -8.2f, -3, 2.3f, -7.2f, -2.4f, 0xFFFFB0C0));
				return new Pet(b, Map.of("head", new float[]{0, -4.5f, -1}, "earL", new float[]{-1.8f, -7.2f, -2.7f}, "earR", new float[]{1.8f, -7.2f, -2.7f}), 2f);
			}
			case "bat" -> {
				int k = 0xFF3A2E3A, m2 = 0xFF5A4A5A;
				b.add(new Box("body", -1.4f, -6, -1.4f, 1.4f, -2, 1.4f, k));
				b.add(new Box("head", -1.6f, -8.6f, -1.6f, 1.6f, -5.8f, 1.6f, k));
				b.addAll(eyes("slit", 0.8f, -7.6f, -1.6f, 0.9f, 0xFFFF4A4A));
				b.add(new Box("head", -1.6f, -10, -0.4f, -0.6f, -8.6f, 0.4f, k));
				b.add(new Box("head", 0.6f, -10, -0.4f, 1.6f, -8.6f, 0.4f, k));
				b.add(new Box("wingL", -6.5f, -6.5f, -0.2f, -1.4f, -3, 0.2f, m2));
				b.add(new Box("wingR", 1.4f, -6.5f, -0.2f, 6.5f, -3, 0.2f, m2));
				return new Pet(b, Map.of("head", new float[]{0, -5.8f, 0}, "wingL", new float[]{-1.4f, -5, 0}, "wingR", new float[]{1.4f, -5, 0}), 3f);
			}
			case "koala" -> {
				int g = 0xFF9A9AA4, l = 0xFFDCDCE2;
				b.add(new Box("body", -2.2f, -6, -2.2f, 2.2f, -0.8f, 2.4f, g));
				b.add(new Box("body", -1.6f, -4.6f, -2.3f, 1.6f, -1, -2.1f, l));
				b.addAll(legs(2.2f, -2, 1.4f, 0.8f, g));
				b.add(new Box("head", -2.4f, -9.6f, -3, 2.4f, -5.6f, 1, g));
				b.add(new Box("head", -0.7f, -7.8f, -3.3f, 0.7f, -6.2f, -2.9f, 0xFF2A2A30));
				b.addAll(eyes("cute", 1.2f, -8.4f, -3f, 0.9f, BLACK));
				b.add(new Box("earL", -4, -10.4f, -1.6f, -2, -8, 0.2f, g));
				b.add(new Box("earL", -3.6f, -10, -1.7f, -2.4f, -8.4f, -1.5f, l));
				b.add(new Box("earR", 2, -10.4f, -1.6f, 4, -8, 0.2f, g));
				b.add(new Box("earR", 2.4f, -10, -1.7f, 3.6f, -8.4f, -1.5f, l));
				return new Pet(b, Map.of("head", new float[]{0, -6, -1}, "earL", new float[]{-2.4f, -9, -0.7f}, "earR", new float[]{2.4f, -9, -0.7f}), 2f);
			}
			case "hedgehog" -> {
				int c = 0xFF8A6A4A, sp = 0xFF4A3A2A, f = 0xFFE8D0B0;
				b.add(new Box("body", -2.5f, -4.5f, -2.5f, 2.5f, -1, 3.5f, c));
				for (int i = 0; i < 8; i++) {
					float x = -2.5f + (i % 4) * 1.5f, z = -1.5f + (i / 4) * 2.5f;
					b.add(new Box("body", x, -5.6f, z, x + 1f, -4.4f, z + 1.6f, sp));
				}
				b.addAll(legs(2, -1.8f, 2.4f, 1, f));
				b.add(new Box("head", -1.6f, -4f, -5f, 1.6f, -1.5f, -2.5f, f));
				b.add(new Box("head", -0.6f, -3.2f, -6.2f, 0.6f, -2.2f, -5f, f));
				b.add(new Box("head", -0.35f, -3f, -6.45f, 0.35f, -2.5f, -6.1f, BLACK));
				b.addAll(eyes("shiny", 1.0f, -3.6f, -5f, 1.0f, BLACK));
				return new Pet(b, Map.of("head", new float[]{0, -3, -2.5f}), 2f);
			}
			case "raccoon" -> {
				int c = 0xFF8A8A92, dk = 0xFF2A2A30, w = WHITE;
				b.add(new Box("body", -2, -6, -3, 2, -2, 4, c));
				b.addAll(legs(2, -2.5f, 2.5f, 2, dk));
				b.add(new Box("head", -2.5f, -9, -6.5f, 2.5f, -5, -2.5f, c));
				b.add(new Box("head", -2.6f, -7.8f, -6.6f, 2.6f, -6.6f, -6.4f, dk));
				b.add(new Box("head", -1, -6.8f, -8f, 1, -5.4f, -6.5f, w));
				b.add(new Box("head", -0.4f, -6.9f, -8.2f, 0.4f, -6.3f, -7.9f, BLACK));
				b.addAll(eyes("shiny", 1.4f, -7.8f, -6.6f, 1.1f, 0xFFF4F4F4));
				b.add(new Box("earL", -2.5f, -10.4f, -4.5f, -1, -9, -3.5f, c));
				b.add(new Box("earR", 1, -10.4f, -4.5f, 2.5f, -9, -3.5f, c));
				for (int i = 0; i < 5; i++) b.add(new Box("tail", -1.3f, -5.5f, 4 + i * 1.4f, 1.3f, -3f, 5.4f + i * 1.4f, i % 2 == 0 ? c : dk));
				return new Pet(b, Map.of("head", new float[]{0, -6, -3}, "tail", new float[]{0, -4.5f, 4},
					"earL", new float[]{-1.8f, -9, -4}, "earR", new float[]{1.8f, -9, -4}), 5f);
			}
			case "parrot" -> {
				int g = 0xFF2AB84A, r = 0xFFE0302A, y = 0xFFFFD04A, bl = 0xFF2A6AD8;
				b.add(new Box("body", -1.5f, -7, -1.5f, 1.5f, -2, 1.8f, g));
				b.add(new Box("body", -0.8f, -1, -0.4f, -0.2f, 0, 0.2f, 0xFF3A3A3A));
				b.add(new Box("body", 0.2f, -1, -0.4f, 0.8f, 0, 0.2f, 0xFF3A3A3A));
				b.add(new Box("body", -1.2f, -2, -1.2f, 1.2f, -1, 1.2f, g));
				b.add(new Box("head", -1.6f, -10, -2, 1.6f, -7, 1.2f, r));
				b.add(new Box("head", -0.6f, -8.8f, -3.2f, 0.6f, -7.4f, -2f, y));
				b.addAll(eyes("shiny", 0.9f, -9.2f, -2f, 0.9f, BLACK));
				b.add(new Box("wingL", -2.1f, -6.6f, -1.2f, -1.5f, -2.6f, 1.6f, bl));
				b.add(new Box("wingR", 1.5f, -6.6f, -1.2f, 2.1f, -2.6f, 1.6f, bl));
				b.add(new Box("tail", -0.8f, -3, 1.6f, 0.8f, 1.5f, 2.6f, r));
				return new Pet(b, Map.of("head", new float[]{0, -7, 0}, "wingL", new float[]{-1.8f, -6.4f, 0}, "wingR", new float[]{1.8f, -6.4f, 0},
					"tail", new float[]{0, -2.5f, 2}), 3f);
			}
			case "mouse" -> {
				int c = 0xFFB8B4B0, p = 0xFFF5A3B8;
				b.add(new Box("body", -1.5f, -3.5f, -2, 1.5f, -0.6f, 2.5f, c));
				b.addAll(legs(1.4f, -1.5f, 1.6f, 0.6f, p));
				b.add(new Box("head", -1.3f, -4f, -4.5f, 1.3f, -1.4f, -1.8f, c));
				b.add(new Box("head", -0.3f, -2.6f, -4.8f, 0.3f, -2.1f, -4.5f, p));
				b.addAll(eyes("shiny", 0.8f, -3.4f, -4.5f, 0.8f, BLACK));
				b.add(new Box("earL", -2.4f, -5.6f, -3.2f, -0.8f, -3.8f, -2.8f, c));
				b.add(new Box("earR", 0.8f, -5.6f, -3.2f, 2.4f, -3.8f, -2.8f, c));
				b.add(new Box("earL", -2f, -5.2f, -3.3f, -1.2f, -4.2f, -3.2f, p));
				b.add(new Box("earR", 1.2f, -5.2f, -3.3f, 2f, -4.2f, -3.2f, p));
				b.add(new Box("tail", -0.25f, -1.6f, 2.5f, 0.25f, -1.1f, 7f, p));
				return new Pet(b, Map.of("head", new float[]{0, -2.5f, -2}, "tail", new float[]{0, -1.4f, 2.5f},
					"earL", new float[]{-1.6f, -4f, -3}, "earR", new float[]{1.6f, -4f, -3}), 7f);
			}
			case "snail" -> {
				int sh = 0xFFC8843A, sh2 = 0xFF8A5A2A, bd = 0xFFE8D8A8;
				b.add(new Box("body", -1.2f, -1.4f, -4, 1.2f, 0, 3.5f, bd));
				b.add(new Box("body", -1.8f, -5.8f, -1.4f, 1.8f, -1.2f, 3f, sh));
				b.add(new Box("body", -1.9f, -4.6f, -0.4f, 1.9f, -2.4f, 2f, sh2));
				b.add(new Box("head", -0.9f, -2.6f, -5, 0.9f, -1, -3.6f, bd));
				b.add(new Box("head", -0.8f, -4.6f, -4.8f, -0.4f, -2.6f, -4.4f, bd));
				b.add(new Box("head", 0.4f, -4.6f, -4.8f, 0.8f, -2.6f, -4.4f, bd));
				b.add(new Box("head", -0.9f, -5.1f, -4.9f, -0.3f, -4.5f, -4.3f, BLACK));
				b.add(new Box("head", 0.3f, -5.1f, -4.9f, 0.9f, -4.5f, -4.3f, BLACK));
				return new Pet(b, Map.of("head", new float[]{0, -1.5f, -3.6f}), 1f);
			}
			case "crab" -> {
				int r = 0xFFE0502A, d = 0xFFB0381A;
				b.add(new Box("body", -3, -3, -2, 3, -1, 2, r));
				for (int i = 0; i < 3; i++) {
					b.add(new Box("body", -4.4f, -1.6f, -1.4f + i * 1.2f, -3, -0.2f, -1f + i * 1.2f, d));
					b.add(new Box("body", 3, -1.6f, -1.4f + i * 1.2f, 4.4f, -0.2f, -1f + i * 1.2f, d));
				}
				b.add(new Box("earL", -4.6f, -4.2f, -3.6f, -2.6f, -2.4f, -2f, r));
				b.add(new Box("earR", 2.6f, -4.2f, -3.6f, 4.6f, -2.4f, -2f, r));
				b.add(new Box("head", -1.2f, -4.6f, -2.1f, -0.6f, -3f, -1.5f, d));
				b.add(new Box("head", 0.6f, -4.6f, -2.1f, 1.2f, -3f, -1.5f, d));
				b.add(new Box("head", -1.3f, -5.2f, -2.2f, -0.5f, -4.4f, -1.4f, BLACK));
				b.add(new Box("head", 0.5f, -5.2f, -2.2f, 1.3f, -4.4f, -1.4f, BLACK));
				return new Pet(b, Map.of("head", new float[]{0, -3, -1.5f}, "earL", new float[]{-3.4f, -3, -2}, "earR", new float[]{3.4f, -3, -2}), 3f);
			}
			case "cow" -> {
				int w = 0xFFF4F2EE, bk = 0xFF2A2A2E, p = 0xFFF5A3B8;
				b.add(new Box("body", -2.2f, -6, -3.5f, 2.2f, -2.5f, 4, w));
				b.add(new Box("body", -2.25f, -5.6f, -1, 0.5f, -3.4f, 2.5f, bk));
				b.add(new Box("body", 0.8f, -5f, 1.6f, 2.25f, -3f, 3.6f, bk));
				b.addAll(legs(2.2f, -3, 2.6f, 2.5f, w));
				b.add(new Box("head", -2f, -9, -6.5f, 2f, -5.5f, -3, w));
				b.add(new Box("head", -1.6f, -7f, -7.2f, 1.6f, -5.4f, -6.4f, p));
				b.addAll(eyes("big", 1.2f, -8.4f, -6.5f, 1.2f, BLACK));
				b.add(new Box("head", -2.8f, -9.6f, -5, -2f, -8.8f, -4.2f, 0xFFE8E0C8));
				b.add(new Box("head", 2f, -9.6f, -5, 2.8f, -8.8f, -4.2f, 0xFFE8E0C8));
				b.add(new Box("tail", -0.3f, -6, 4, 0.3f, -2.5f, 4.6f, w));
				return new Pet(b, Map.of("head", new float[]{0, -6.5f, -3}, "tail", new float[]{0, -5.8f, 4}), 4f);
			}
			case "wolf_pup" -> {
				int c = 0xFFB8BCC4, l = 0xFFE8EAEE, d = 0xFF6A6E76;
				b.add(new Box("body", -2, -6, -3, 2, -2, 4, c));
				b.add(new Box("body", -1.5f, -5, -3.2f, 1.5f, -2.5f, -2.9f, l));
				b.addAll(legs(2, -2.5f, 2.5f, 2, c));
				b.add(new Box("head", -2.4f, -9.4f, -6.5f, 2.4f, -5.4f, -2.5f, c));
				b.add(new Box("head", -1.1f, -7.2f, -8.6f, 1.1f, -5.6f, -6.5f, l));
				b.add(new Box("head", -0.5f, -7.3f, -8.9f, 0.5f, -6.6f, -8.5f, BLACK));
				b.addAll(eyes("shiny", 1.4f, -8.4f, -6.5f, 1.1f, 0xFF3A8AD8));
				b.add(new Box("earL", -2.4f, -11.6f, -5, -0.9f, -9.4f, -4, d));
				b.add(new Box("earR", 0.9f, -11.6f, -5, 2.4f, -9.4f, -4, d));
				b.add(new Box("tail", -0.8f, -6.4f, 4, 0.8f, -4.6f, 8.6f, c));
				b.add(new Box("tail", -0.8f, -6.4f, 8.6f, 0.8f, -4.6f, 9.6f, l));
				return new Pet(b, Map.of("head", new float[]{0, -6.5f, -3}, "tail", new float[]{0, -5.5f, 4},
					"earL", new float[]{-1.6f, -9.4f, -4.5f}, "earR", new float[]{1.6f, -9.4f, -4.5f}), 8f);
			}
			case "seal" -> {
				int c = 0xFFC8CCD4, d = 0xFF8A8E96;
				b.add(new Box("body", -2.2f, -4, -3, 2.2f, 0, 4, c));
				b.add(new Box("body", -3.6f, -1, -2, -2.2f, 0, 0, d));
				b.add(new Box("body", 2.2f, -1, -2, 3.6f, 0, 0, d));
				b.add(new Box("head", -2f, -7, -5, 2f, -3.4f, -1.6f, c));
				b.add(new Box("head", -0.8f, -5f, -5.6f, 0.8f, -4f, -5f, 0xFFE8E8EC));
				b.add(new Box("head", -0.35f, -5.2f, -5.7f, 0.35f, -4.8f, -5.5f, BLACK));
				b.addAll(eyes("big", 1.1f, -6.4f, -5f, 1.3f, BLACK));
				b.add(new Box("tail", -2f, -1, 4, 2f, 0, 6, d));
				return new Pet(b, Map.of("head", new float[]{0, -4, -2}, "tail", new float[]{0, -0.5f, 4}), 3f);
			}
			case "octopus" -> {
				int c = 0xFFB86AE0, l = 0xFFD8A8F0;
				b.add(new Box("head", -2.6f, -8.4f, -2.6f, 2.6f, -3.4f, 2.6f, c));
				b.add(new Box("head", -2f, -9.2f, -2f, 2f, -8.4f, 2f, c));
				b.addAll(eyes("cute", 1.2f, -6.2f, -2.6f, 1.4f, BLACK));
				for (int i = 0; i < 8; i++) {
					double a = i * Math.PI / 4;
					float x = (float) Math.cos(a) * 2f, z = (float) Math.sin(a) * 2f;
					b.add(new Box("tail", x - 0.5f, -3.4f, z - 0.5f, x + 0.5f, 0, z + 0.5f, i % 2 == 0 ? c : l));
				}
				return new Pet(b, Map.of("head", new float[]{0, -4, 0}, "tail", new float[]{0, -3, 0}), 5f);
			}
			case "tiger" -> {
				int o = 0xFFF09A3A, w = 0xFFFFF4E6, k = 0xFF2A1E1A;
				b.add(new Box("body", -2.2f, -6.2f, -3, 2.2f, -2, 4, o));
				b.add(new Box("body", -1.6f, -4.6f, -3.15f, 1.6f, -2.1f, 3, w));
				for (int i = 0; i < 3; i++) b.add(new Box("body", -2.3f, -6.35f, -1.8f + i * 1.9f, 2.3f, -4f, -1.2f + i * 1.9f, k));
				b.addAll(legs(2.2f, -2.6f, 2.6f, 2.2f, o));
				b.add(new Box("head", -2.7f, -10, -6.4f, 2.7f, -5.4f, -2.4f, o));
				b.add(new Box("head", -1.6f, -7.4f, -7.2f, 1.6f, -5.5f, -6.1f, w));
				b.add(new Box("head", -0.6f, -7.7f, -7.45f, 0.6f, -7, -6.9f, 0xFFF08A9A));
				b.add(new Box("head", -0.35f, -10.1f, -6.55f, 0.35f, -8.6f, -3, k));
				b.add(new Box("head", -1.6f, -10.1f, -6, -1.1f, -9.2f, -3.4f, k));
				b.add(new Box("head", 1.1f, -10.1f, -6, 1.6f, -9.2f, -3.4f, k));
				b.add(new Box("head", -2.8f, -8.2f, -5.6f, -2.2f, -7.7f, -3.6f, k));
				b.add(new Box("head", 2.2f, -8.2f, -5.6f, 2.8f, -7.7f, -3.6f, k));
				b.addAll(eyes("big", 1.4f, -9f, -6.42f, 1.2f, 0xFF3AA04A));
				b.add(new Box("head", -2.8f, -11, -5, -1.3f, -9.5f, -4, o));
				b.add(new Box("head", 1.3f, -11, -5, 2.8f, -9.5f, -4, o));
				b.add(new Box("tail", -0.5f, -6, 4, 0.5f, -5, 8, o));
				b.add(new Box("tail", -0.55f, -6.05f, 8, 0.55f, -4.95f, 9.2f, k));
				b.add(new Box("tail", -0.55f, -6.05f, 5.6f, 0.55f, -4.95f, 6.3f, k));
				return new Pet(b, Map.of("head", new float[]{0, -6, -3}, "tail", new float[]{0, -5.5f, 4}), 5f);
			}
			case "elephant" -> {
				int c = 0xFF9AA4B4, l = 0xFFF0B8C4;
				b.add(new Box("body", -2.8f, -7, -3, 2.8f, -2.2f, 4, c));
				b.addAll(legs(2.6f, -2.6f, 2.4f, 2.4f, c));
				b.add(new Box("head", -2.6f, -10.4f, -6, 2.6f, -5.8f, -2, c));
				b.add(new Box("head", -0.8f, -7.6f, -7, 0.8f, -5.4f, -5.8f, c));
				b.add(new Box("head", -0.7f, -5.8f, -7.4f, 0.7f, -3.4f, -6.2f, c));
				b.add(new Box("head", -0.6f, -4, -8.6f, 0.6f, -3, -6.8f, c));
				b.add(new Box("head", -1.6f, -6.4f, -7, -1.1f, -5.4f, -5.6f, WHITE));
				b.add(new Box("head", 1.1f, -6.4f, -7, 1.6f, -5.4f, -5.6f, WHITE));
				b.addAll(eyes("shiny", 1.5f, -9.2f, -6.02f, 1f, BLACK));
				b.add(new Box("earL", -6.2f, -10.4f, -3.4f, -2.4f, -5.8f, -2.7f, c));
				b.add(new Box("earL", -5.6f, -9.8f, -3.55f, -2.8f, -6.4f, -3.3f, l));
				b.add(new Box("earR", 2.4f, -10.4f, -3.4f, 6.2f, -5.8f, -2.7f, c));
				b.add(new Box("earR", 2.8f, -9.8f, -3.55f, 5.6f, -6.4f, -3.3f, l));
				b.add(new Box("tail", -0.25f, -6, 4, 0.25f, -3.4f, 4.6f, c));
				return new Pet(b, Map.of("head", new float[]{0, -7, -2.5f}, "tail", new float[]{0, -5.8f, 4}, "earL", new float[]{-2.4f, -8, -3}, "earR", new float[]{2.4f, -8, -3}), 3f);
			}
			case "giraffe" -> {
				int y = 0xFFF4C860, d = 0xFFB0702A;
				b.add(new Box("body", -1.9f, -7.4f, -2.6f, 1.9f, -3.8f, 3.4f, y));
				b.addAll(legs(1.9f, -2.4f, 2.2f, 4f, y));
				b.add(new Box("body", -2, -6.8f, -1.4f, 0.2f, -5.2f, 0.4f, d));
				b.add(new Box("body", 0.6f, -7.5f, 0.6f, 2, -5.6f, 2.4f, d));
				b.add(new Box("body", -2, -7.5f, 1.6f, -0.8f, -6, 3, d));
				b.add(new Box("head", -1, -13, -3.6f, 1, -6.6f, -1.6f, y));
				b.add(new Box("head", -1.1f, -11.4f, -3.7f, 0.2f, -10.2f, -2.2f, d));
				b.add(new Box("head", 0, -9.4f, -3.2f, 1.1f, -8, -1.5f, d));
				b.add(new Box("head", -1.6f, -15.4f, -5.4f, 1.6f, -12.6f, -1.8f, y));
				b.add(new Box("head", -1.2f, -14, -7, 1.2f, -12.6f, -5.2f, 0xFFFFE0A0));
				b.addAll(eyes("big", 1f, -14.8f, -5.42f, 0.9f, BLACK));
				b.add(new Box("head", -1.1f, -17, -3.2f, -0.6f, -15.2f, -2.7f, y));
				b.add(new Box("head", 0.6f, -17, -3.2f, 1.1f, -15.2f, -2.7f, y));
				b.add(new Box("head", -1.3f, -17.6f, -3.4f, -0.4f, -16.8f, -2.5f, d));
				b.add(new Box("head", 0.4f, -17.6f, -3.4f, 1.3f, -16.8f, -2.5f, d));
				b.add(new Box("head", -2.8f, -14.9f, -3, -1.5f, -14.1f, -2.4f, y));
				b.add(new Box("head", 1.5f, -14.9f, -3, 2.8f, -14.1f, -2.4f, y));
				b.add(new Box("tail", -0.25f, -7, 3.4f, 0.25f, -4.6f, 3.9f, d));
				return new Pet(b, Map.of("head", new float[]{0, -7, -2.4f}, "tail", new float[]{0, -7, 3.4f}), 4f);
			}
			case "robot" -> {
				int c = 0xFFD8DEE8, d = 0xFF5A6478, g = 0xFF3AF0FF;
				b.add(new Box("body", -2.2f, -5.6f, -1.8f, 2.2f, -1.4f, 1.8f, c));
				b.add(new Box("body", -1.3f, -4.8f, -2, 1.3f, -2.8f, -1.7f, d));
				b.add(new Box("body", -0.8f, -4.2f, -2.15f, 0.8f, -3.4f, -1.9f, g));
				b.add(new Box("body", -3.2f, -5, -0.7f, -2.1f, -2.2f, 0.7f, d));
				b.add(new Box("body", 2.1f, -5, -0.7f, 3.2f, -2.2f, 0.7f, d));
				b.add(new Box("body", -1.8f, -1.5f, -1, -0.5f, 0, 1, d));
				b.add(new Box("body", 0.5f, -1.5f, -1, 1.8f, 0, 1, d));
				b.add(new Box("head", -2.8f, -10.2f, -2.2f, 2.8f, -5.9f, 2.2f, c));
				b.add(new Box("head", -2.2f, -9.4f, -2.4f, 2.2f, -6.8f, -2, 0xFF1A2030));
				b.add(new Box("head", -1.6f, -8.7f, -2.55f, -0.6f, -7.5f, -2.3f, g));
				b.add(new Box("head", 0.6f, -8.7f, -2.55f, 1.6f, -7.5f, -2.3f, g));
				b.add(new Box("head", -3.4f, -8.9f, -0.8f, -2.7f, -7.2f, 0.8f, d));
				b.add(new Box("head", 2.7f, -8.9f, -0.8f, 3.4f, -7.2f, 0.8f, d));
				b.add(new Box("head", -0.2f, -11.6f, -0.2f, 0.2f, -10, 0.2f, d));
				b.add(new Box("head", -0.6f, -12.5f, -0.6f, 0.6f, -11.4f, 0.6f, 0xFFFF5A5A));
				return new Pet(b, Map.of("head", new float[]{0, -6, 0}), 2f);
			}
			case "dino" -> {
				int g = 0xFF5CB85A, l = 0xFFD8F0A0, o = 0xFFFF9A3A;
				b.add(new Box("body", -2.2f, -6.6f, -2, 2.2f, -1.8f, 2.6f, g));
				b.add(new Box("body", -1.6f, -5.8f, -2.2f, 1.6f, -2, -1.8f, l));
				b.add(new Box("body", -2.1f, -2.2f, -1.4f, -0.6f, 0, 1.4f, g));
				b.add(new Box("body", 0.6f, -2.2f, -1.4f, 2.1f, 0, 1.4f, g));
				b.add(new Box("body", -2.6f, -5, -2.8f, -1.8f, -4, -1.4f, g));
				b.add(new Box("body", 1.8f, -5, -2.8f, 2.6f, -4, -1.4f, g));
				b.add(new Box("head", -2.5f, -11, -5, 2.5f, -6.4f, 0.6f, g));
				b.add(new Box("head", -2.1f, -8.2f, -6.4f, 2.1f, -6.4f, -4.6f, g));
				b.add(new Box("head", -1.9f, -7, -6.2f, 1.9f, -6.3f, -4, l));
				b.addAll(eyes("shiny", 1.5f, -10.2f, -5.02f, 1.2f, BLACK));
				for (int i = 0; i < 3; i++) b.add(new Box("head", -0.4f, -12f + i * 0.5f, -3f + i * 1.5f, 0.4f, -10.6f, -2f + i * 1.5f, o));
				for (int i = 0; i < 2; i++) b.add(new Box("body", -0.4f, -7f + i * 1.8f, 2.2f, 0.4f, -5.8f + i * 1.8f, 3.4f, o));
				b.add(new Box("tail", -1.4f, -3.6f, 2.4f, 1.4f, -1, 5, g));
				b.add(new Box("tail", -0.9f, -2.8f, 4.8f, 0.9f, -1, 7.4f, g));
				b.add(new Box("tail", -0.3f, -4.2f, 3.4f, 0.3f, -3.2f, 4.4f, o));
				return new Pet(b, Map.of("head", new float[]{0, -6.6f, -0.5f}, "tail", new float[]{0, -2.4f, 2.4f}), 4f);
			}
			case "monkey" -> {
				int c = 0xFF8A5432, l = 0xFFF0C89A;
				b.add(new Box("body", -1.9f, -6, -1.8f, 1.9f, -1.6f, 2, c));
				b.add(new Box("body", -1.3f, -5.2f, -2, 1.3f, -2, -1.6f, l));
				b.add(new Box("body", -2.8f, -5.6f, -1.2f, -1.7f, -1.8f, 0, c));
				b.add(new Box("body", 1.7f, -5.6f, -1.2f, 2.8f, -1.8f, 0, c));
				b.add(new Box("body", -1.9f, -1.8f, -2.4f, -0.6f, 0, 0.6f, c));
				b.add(new Box("body", 0.6f, -1.8f, -2.4f, 1.9f, 0, 0.6f, c));
				b.add(new Box("head", -2.6f, -10.8f, -2.6f, 2.6f, -6, 2.2f, c));
				b.add(new Box("head", -2, -9.6f, -2.85f, 2, -6.8f, -2.4f, l));
				b.add(new Box("head", -1.4f, -7.9f, -3.4f, 1.4f, -6.2f, -2.5f, l));
				b.add(new Box("head", -0.5f, -8, -3.55f, 0.5f, -7.4f, -3.2f, 0xFF5A3420));
				b.addAll(eyes("big", 1.1f, -9.3f, -2.88f, 1f, BLACK));
				b.add(new Box("head", -3.9f, -9.4f, -0.9f, -2.5f, -7.6f, 0.5f, c));
				b.add(new Box("head", 2.5f, -9.4f, -0.9f, 3.9f, -7.6f, 0.5f, c));
				b.add(new Box("head", -3.6f, -9.1f, -1.1f, -2.7f, -7.9f, -0.7f, l));
				b.add(new Box("head", 2.7f, -9.1f, -1.1f, 3.6f, -7.9f, -0.7f, l));
				b.add(new Box("tail", -0.4f, -2.6f, 2, 0.4f, -1.8f, 5, c));
				b.add(new Box("tail", -0.4f, -5.4f, 4.4f, 0.4f, -1.8f, 5.2f, c));
				b.add(new Box("tail", -0.4f, -5.6f, 3.4f, 0.4f, -4.8f, 5.2f, c));
				return new Pet(b, Map.of("head", new float[]{0, -6.4f, 0}, "tail", new float[]{0, -2.2f, 2}), 3f);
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
