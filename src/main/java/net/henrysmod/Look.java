package net.henrysmod;

/** Schild-Design und leuchtende Rüstung, wie sie andere Spieler mit der Mod sehen (Online). */
public record Look(String shield, int shColor, float shRim, boolean shInside, boolean shGlow, boolean shNoGlint, int armor, int arColor, float arGlow, boolean arPulse) {
	/** Eigene Einstellungen; ein selbst hochgeladenes Schild-Bild wird nie verschickt. */
	static Look of(Config c, boolean shield, boolean armor) {
		return new Look(shield && c.shStyle.startsWith("d:") ? c.shStyle : "", c.shColor, c.shRim, c.shInside, c.shGlow, c.shNoGlint,
			armor ? c.arStyle : 0, c.arColor, c.arGlow, c.arPulse).clean();
	}

	private static float in(float v, float max, float std) {
		return Float.isFinite(v) ? Math.round(Math.max(0, Math.min(max, v)) * 10) / 10f : std;
	}

	/** Nur Bekanntes in normalen Größen. */
	Look clean() {
		return new Look(shield != null && Shields.known(shield) ? shield : "", shColor & 0xFFFFFF, in(shRim, 1.5f, 0.7f), shInside, shGlow, shNoGlint,
			armor > 0 && armor < GlowArmor.STYLES.length ? armor : 0, arColor & 0xFFFFFF, in(arGlow, 1, 0.6f), arPulse);
	}
}
