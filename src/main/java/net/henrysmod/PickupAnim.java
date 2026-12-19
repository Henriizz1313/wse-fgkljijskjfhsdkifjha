package net.henrysmod;

/** Item Pickup Animation: auf welchem Weg aufgehobene Items zu dir fliegen. */
public final class PickupAnim {
	public static final String[] NAMES = {"Standard", "Sanft", "Spirale", "Bogen", "Hüpfer", "Magnet", "Tornado", "Schleuder", "Welle", "Blitzschnell", "Bumerang"};
	public static final String[] INFO = {
		"Wie in Minecraft: kurz und schnell",
		"Gleitet weich an und bremst am Ende ab",
		"Dreht sich in einer Spirale zu dir",
		"Fliegt in einem hohen Bogen",
		"Hüpft mehrmals über den Boden zu dir",
		"Wird wie von einem Magneten angezogen",
		"Wirbelt hoch wie ein kleiner Tornado",
		"Holt erst Schwung nach hinten, dann zack",
		"Schlängelt sich in Wellen heran",
		"Sofort bei dir, fast ohne Flug",
		"Fliegt seitlich vorbei und kommt zurück"
	};

	/** Vom Render-Thread gesetzt (Instance.create), direkt danach gelesen. */
	public static boolean has;
	public static double ox, oy, oz;

	private PickupAnim() {
	}

	public static boolean active() {
		Config c = Config.get();
		return c.pickupAnim > 0 && c.pickupAnim < NAMES.length && Config.on("pickup");
	}

	/** Flugdauer in Ticks. */
	public static int life() {
		Config c = Config.get();
		if (c.pickupAnim == 9) return 2;
		return Math.max(2, Math.min(30, c.pickupTicks));
	}

	private static double smooth(double p) {
		return p * p * (3 - 2 * p);
	}

	/**
	 * Position auf dem Weg von (sx,sy,sz) nach (tx,ty,tz) bei Fortschritt p (0..1).
	 * Ergebnis landet in out[0..2].
	 */
	public static void pos(int anim, double p, double sx, double sy, double sz, double tx, double ty, double tz, double[] out) {
		p = Math.max(0, Math.min(1, p));
		double dx = tx - sx, dy = ty - sy, dz = tz - sz;
		double hl = Math.sqrt(dx * dx + dz * dz);
		double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		// waagerechte Richtung zum Spieler und Seitwärts-Richtung
		double fx = hl > 1e-4 ? dx / hl : 1, fz = hl > 1e-4 ? dz / hl : 0;
		double rx = -fz, rz = fx;
		double size = Math.max(0.6, Math.min(2.0, len));
		double e;
		double ux = 0, uy = 0, uz = 0;
		switch (anim) {
			case 1 -> e = smooth(smooth(p));
			case 2 -> {
				e = smooth(p);
				double r = 0.45 * size * Math.sin(Math.PI * p), a = p * Math.PI * 5;
				ux = rx * Math.cos(a) * r;
				uz = rz * Math.cos(a) * r;
				uy = Math.sin(a) * r;
			}
			case 3 -> {
				e = p;
				uy = Math.sin(Math.PI * p) * (0.55 + 0.35 * size);
			}
			case 4 -> {
				e = p;
				uy = Math.abs(Math.sin(3 * Math.PI * p)) * 0.75 * (1 - p * 0.7);
			}
			case 5 -> e = 1 - Math.pow(1 - p, 4);
			case 6 -> {
				e = p * p;
				double r = 0.55 * size * Math.sin(Math.PI * p), a = p * Math.PI * 8;
				ux = (rx * Math.cos(a) + fx * Math.sin(a)) * r;
				uz = (rz * Math.cos(a) + fz * Math.sin(a)) * r;
				uy = Math.sin(Math.PI * p) * 0.9;
			}
			case 7 -> {
				double c = 2.4;
				e = p * p * ((c + 1) * p - c);
				uy = Math.max(0, -e) * 1.2;
			}
			case 8 -> {
				e = p;
				double w = Math.sin(4 * Math.PI * p) * 0.45 * (1 - p);
				ux = rx * w;
				uz = rz * w;
			}
			case 10 -> {
				e = smooth(p);
				double w = Math.sin(Math.PI * p) * 1.1 * size;
				ux = rx * w;
				uz = rz * w;
				uy = Math.sin(Math.PI * p) * 0.3;
			}
			default -> e = p;
		}
		out[0] = sx + dx * e + ux;
		out[1] = sy + dy * e + uy;
		out[2] = sz + dz * e + uz;
	}
}
