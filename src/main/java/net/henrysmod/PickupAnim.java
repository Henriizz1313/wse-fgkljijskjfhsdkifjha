package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/**
 * Item Pickup Animation: Weg, Größe und Drehung aufgehobener Items auf dem Flug zu dir.
 * Jede Animation liefert für den Fortschritt p (0..1): Position, Größe, Stauchung und Drehung.
 */
public final class PickupAnim {
	public record Anim(String name, String info, float time, ParticleEffect trail) {}

	public static final Anim[] ALL = {
		new Anim("Minecraft", "Wie immer: kurz und schnell", 0.15f, null),
		new Anim("Magnet", "Zittert kurz, dann reißt es zu dir", 1f, null),
		new Anim("Strudel", "Wirbelt in einem engen Strudel zu dir und wird kleiner", 1.35f, null),
		new Anim("Komet", "Hoher Bogen mit leuchtendem Schweif", 1.25f, ParticleTypes.END_ROD),
		new Anim("Feder", "Schwebt sanft hin und her wie eine Feder", 1.6f, null),
		new Anim("Gummiband", "Zieht sich lang nach hinten und schnalzt los", 1.1f, null),
		new Anim("Portal", "Verschwindet im Boden und taucht vor dir wieder auf", 1.2f, ParticleTypes.PORTAL),
		new Anim("Springball", "Hüpft zu dir und staucht sich bei jedem Aufprall", 1.4f, null),
		new Anim("Satellit", "Fliegt zu dir und umkreist dich einmal", 1.8f, ParticleTypes.GLOW),
		new Anim("Blitz", "Zuckt im Zickzack durch die Luft", 0.8f, ParticleTypes.ELECTRIC_SPARK),
		new Anim("Looping", "Dreht einen Looping, bevor es ankommt", 1.35f, ParticleTypes.CLOUD),
		new Anim("Schwerelos", "Steigt langsam auf, dreht sich und saust dann zu dir", 1.5f, ParticleTypes.ENCHANT),
	};

	/** Ergebnis von {@link #at}. */
	public static final class Pose {
		public double x, y, z;
		/** Größe, Höhen-Stauchung (1 = normal) und Drehung um die Hochachse (Bogenmaß). */
		public float scale = 1f, squash = 1f, spin;
	}

	private PickupAnim() {
	}

	public static int selected() {
		return Math.max(0, Math.min(ALL.length - 1, Config.get().pickupStyle));
	}

	public static boolean active() {
		return Config.on("pickup") && selected() > 0;
	}

	/** Flugdauer in Ticks. */
	public static float life(int anim) {
		return anim == 0 ? 3f : Math.max(3f, Config.get().pickupTime * 20f * ALL[anim].time());
	}

	private static double clamp(double v) {
		return Math.max(0, Math.min(1, v));
	}

	private static double smooth(double p) {
		p = clamp(p);
		return p * p * (3 - 2 * p);
	}

	private static double outBack(double p) {
		double q = clamp(p) - 1;
		return 1 + 2.1 * q * q * q + 1.1 * q * q;
	}

	/** Pose auf dem Weg von s nach t bei Fortschritt p (0..1). */
	public static void at(int anim, double p, double sx, double sy, double sz, double tx, double ty, double tz, Pose o) {
		p = clamp(p);
		double dx = tx - sx, dy = ty - sy, dz = tz - sz;
		double hl = Math.sqrt(dx * dx + dz * dz), len = Math.sqrt(hl * hl + dy * dy);
		// f = waagerecht zum Spieler, r = seitwärts
		double fx = hl > 1e-4 ? dx / hl : 1, fz = hl > 1e-4 ? dz / hl : 0, rx = -fz, rz = fx;
		double size = Math.max(0.6, Math.min(1.8, len));
		// e = Fortschritt auf der Strecke, side/fwd/up = Abweichung davon
		double e = p, side = 0, fwd = 0, up = 0;
		double scale = 1 - 0.55 * smooth((p - 0.75) / 0.25), squash = 1, spin = 0;
		switch (anim) {
			case 0 -> {
				e = p * p;
				scale = 1;
			}
			case 1 -> {
				double w = clamp(p / 0.32), g = clamp((p - 0.32) / 0.68);
				e = g * g * g;
				double shake = w * (1 - g);
				side = Math.sin(p * 95) * 0.05 * shake;
				up = 0.12 * smooth(w) * (1 - e) + Math.cos(p * 80) * 0.02 * shake;
				squash = 1 + 0.5 * g * g * (1 - g) * 4;
				spin = g * g * 2.5;
			}
			case 2 -> {
				e = smooth(p);
				double r = 0.62 * size * Math.sin(Math.PI * Math.pow(p, 0.7)) * (1 - 0.35 * p), a = p * p * Math.PI * 7;
				side = Math.cos(a) * r;
				fwd = Math.sin(a) * r * 0.8;
				up = 0.55 * Math.sin(Math.PI * p);
				scale = 1 - 0.75 * p * p;
				spin = a * 1.4;
			}
			case 3 -> {
				e = p * p * (1.6 - 0.6 * p);
				up = Math.sin(Math.PI * Math.pow(p, 0.8)) * (0.7 + 0.45 * size);
				spin = p * 9;
				scale = 1 + 0.25 * Math.sin(Math.PI * p) - 0.55 * smooth((p - 0.8) / 0.2);
			}
			case 4 -> {
				e = smooth(p);
				double fade = Math.sin(Math.PI * p);
				side = Math.sin(p * Math.PI * 4) * 0.42 * fade;
				up = fade * 0.55 + Math.abs(Math.cos(p * Math.PI * 4)) * 0.14 * fade;
				spin = Math.sin(p * Math.PI * 4) * 0.9;
			}
			case 5 -> {
				if (p < 0.45) {
					double g = p / 0.45;
					e = -0.34 * Math.sin(g * Math.PI / 2);
					squash = 1 - 0.3 * g;
				} else {
					double g = (p - 0.45) / 0.55;
					e = -0.34 + 1.34 * outBack(g);
					squash = 1 + 0.55 * Math.sin(Math.PI * g) * (1 - g);
					up = Math.sin(Math.PI * g) * 0.12;
				}
			}
			case 6 -> {
				if (p < 0.4) {
					double g = p / 0.4;
					e = 0;
					up = -0.28 * g * g;
					scale = 1 - smooth(g);
					spin = g * g * 9;
				} else {
					double g = (p - 0.4) / 0.6;
					e = 0.62 + 0.38 * g * g;
					up = 0.5 * (1 - g) * (1 - g) + 0.25 * Math.sin(Math.PI * g);
					scale = g < 0.5 ? outBack(g / 0.5) : 1 - 0.6 * smooth((g - 0.6) / 0.4);
					spin = 9 + (1 - (1 - g) * (1 - g)) * 6;
				}
			}
			case 7 -> {
				// drei Sprünge, jeder flacher und kürzer
				double[] end = {0, 0.44, 0.76, 1};
				int k = p < end[1] ? 0 : p < end[2] ? 1 : 2;
				double g = (p - end[k]) / (end[k + 1] - end[k]);
				up = 4 * g * (1 - g) * (0.85 - 0.24 * k);
				// Aufprall: kurz platt, sonst leicht gestreckt
				double hit = Math.max(0, 1 - Math.min(g, 1 - g) / 0.14);
				squash = (k == 0 && g < 0.5) || (k == 2 && g > 0.5) ? 1 : 1 - 0.45 * hit + 0.12 * (1 - hit);
				spin = p * 3;
			}
			case 8 -> {
				if (p < 0.35) {
					double g = smooth(p / 0.35);
					e = g;
					// Kreis beginnt hinter dem Ziel (von der Startseite aus gesehen: davor)
					fwd = -0.95 * g;
					up = 0.25 * Math.sin(Math.PI * g);
				} else {
					double g = (p - 0.35) / 0.65, a = smooth(g) * Math.PI * 2;
					e = 1;
					double r = 0.95 * (1 - smooth((g - 0.7) / 0.3));
					fwd = -Math.cos(a) * r;
					side = Math.sin(a) * r;
					up = 0.18 * Math.sin(a);
				}
				spin = p * 8;
				scale = 1 - 0.65 * smooth((p - 0.8) / 0.2);
			}
			case 9 -> {
				double seg = p * 6;
				int k = (int) seg;
				double g = Math.min(1, (seg - k) / 0.45);
				double[] zig = {0, 0.5, -0.45, 0.38, -0.3, 0.18, 0};
				double[] hop = {0, 0.2, 0.5, 0.15, 0.4, 0.1, 0};
				int n = Math.min(6, k + 1);
				k = Math.min(6, k);
				e = (k + g) / 6;
				side = zig[k] + (zig[n] - zig[k]) * g;
				up = hop[k] + (hop[n] - hop[k]) * g;
				squash = 1 + 0.35 * Math.sin(Math.PI * g);
			}
			case 10 -> {
				double g = clamp((p - 0.3) / 0.45), a = g * Math.PI * 2, r = 0.42;
				e = p < 0.3 ? 0.45 * smooth(p / 0.3) : p < 0.75 ? 0.45 + 0.15 * g : 0.6 + 0.4 * smooth((p - 0.75) / 0.25);
				fwd = Math.sin(a) * r;
				up = (1 - Math.cos(a)) * r + 0.12 * Math.sin(Math.PI * p);
				spin = a;
			}
			default -> {
				double w = smooth(p / 0.6), g = clamp((p - 0.6) / 0.4);
				e = g * g * g;
				up = 0.75 * w * (1 - e);
				spin = p * 7;
				squash = 1 + 0.4 * g * (1 - g) * 4 * 0.6;
				scale = 1 + 0.15 * w - 0.65 * smooth((p - 0.85) / 0.15);
			}
		}
		o.x = sx + dx * e + rx * side + fx * fwd;
		o.y = sy + dy * e + up;
		o.z = sz + dz * e + rz * side + fz * fwd;
		o.scale = (float) Math.max(0.02, scale);
		o.squash = (float) squash;
		o.spin = (float) spin;
	}

	/** Teilchen-Schweif an der aktuellen Stelle (einmal pro Tick). */
	public static void trail(int anim, Pose o) {
		ParticleEffect fx = ALL[anim].trail();
		MinecraftClient mc = MinecraftClient.getInstance();
		if (fx == null || !Config.get().pickupTrail || mc.particleManager == null || mc.world == null) return;
		var r = mc.world.random;
		// direkt vor den Augen keine Teilchen, sonst verdecken sie die Sicht
		if (mc.player != null && mc.player.getEyePos().squaredDistanceTo(o.x, o.y, o.z) < 1.3 * 1.3) return;
		double j = 0.07;
		var p = mc.particleManager.addParticle(fx, o.x + (r.nextDouble() - 0.5) * j, o.y + 0.15 + (r.nextDouble() - 0.5) * j, o.z + (r.nextDouble() - 0.5) * j,
			(r.nextDouble() - 0.5) * 0.02, (r.nextDouble() - 0.5) * 0.02, (r.nextDouble() - 0.5) * 0.02);
		if (p != null) {
			p.scale(0.35f);
			p.setMaxAge(6 + r.nextInt(5));
		}
	}

	/** Pose der gewählten Animation für ein fliegendes Item berechnen; liefert den Fortschritt 0..1. */
	public static float pose(net.henrysmod.mixin.ItemPickupParticleAccessor a, float tickDelta, Pose o) {
		var st = a.henrysmod$state();
		int anim = selected();
		float p = Math.min(1f, (a.henrysmod$ticks() + tickDelta) / life(anim));
		at(anim, p, st.x, st.y, st.z, lerp(tickDelta, a.henrysmod$ltx(), a.henrysmod$tx()),
			lerp(tickDelta, a.henrysmod$lty(), a.henrysmod$ty()), lerp(tickDelta, a.henrysmod$ltz(), a.henrysmod$tz()), o);
		return p;
	}

	private static double lerp(float t, double a, double b) {
		return a + (b - a) * t;
	}
}
