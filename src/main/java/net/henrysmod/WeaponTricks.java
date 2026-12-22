package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;
import org.joml.Quaternionf;

/**
 * Waffen-Tricks: auf Tastendruck dreht sich das Item in der Hand. Nur Optik in der eigenen Ansicht; ein Schlag, ein Rechtsklick
 * oder ein Item-Wechsel bricht den Trick sofort weich ab.
 */
public final class WeaponTricks {
	public record Trick(String name, String info, float time) {}

	public static final Trick[] ALL = {
		new Trick("Wirbeln", "Zwei schnelle Umdrehungen um den Griff", 0.80f),
		new Trick("Hochwerfen", "Fliegt sich drehend hoch und landet in der Hand", 1.05f),
		new Trick("Klinge zeigen", "Zeigt die Waffe groß vor dir", 2.1f),
		new Trick("Rücken-Dreh", "Hinter dem Rücken durch und auf der anderen Seite zurück", 1.25f),
	};

	private static int cur = -1, last = -1;
	private static long start, cancel;
	private static Item item;

	private WeaponTricks() {
	}

	private static float speed() {
		return Math.max(0.4f, Math.min(2.5f, Config.get().wtSpeed));
	}

	public static void tick(MinecraftClient mc) {
		boolean pressed = false;
		while (HenrysMod.trickKey.wasPressed()) pressed = true;
		if (mc.player == null) {
			cur = -1;
			return;
		}
		if (cur >= 0) {
			long now = Util.getMeasuringTimeMs();
			if (cancel == 0 && (mc.player.handSwinging || mc.player.isUsingItem() || mc.player.getMainHandStack().getItem() != item)) cancel = now;
			if ((now - start) / 1000f * speed() > ALL[cur].time() || cancel != 0 && now - cancel > 90) cur = -1;
		}
		if (pressed && mc.currentScreen == null && Config.on("tricks")) play(mc);
	}

	public static boolean play(MinecraftClient mc) {
		ItemStack st = mc.player.getMainHandStack();
		if (cur >= 0 || st.isEmpty() || st.isOf(Items.FILLED_MAP) || mc.player.isUsingItem() || mc.player.handSwinging) return false;
		cur = next(last);
		last = cur;
		item = st.getItem();
		start = Util.getMeasuringTimeMs();
		cancel = 0;
		return true;
	}

	/** Welcher Trick als Nächstes dran ist. */
	public static int next(int before) {
		Config c = Config.get();
		if (!c.wtRandom) return Math.max(0, Math.min(ALL.length - 1, c.wtStyle));
		int k = (int) (Math.random() * (before < 0 ? ALL.length : ALL.length - 1));
		return before >= 0 && k >= before ? k + 1 : k;
	}

	public static boolean active(ItemStack st) {
		return cur >= 0 && st.getItem() == item && Config.on("tricks");
	}

	/** k = Größe des Items in der Hand. */
	public static void apply(MatrixStack m, boolean right, float k) {
		long now = Util.getMeasuringTimeMs();
		float p = (now - start) / 1000f * speed() / ALL[cur].time(), keep = cancel == 0 ? 1 : 1 - (now - cancel) / 90f;
		if (p <= 0 || p >= 1 || keep <= 0) return;
		float[] h = move(cur, p);
		m.translate((right ? 1 : -1) * h[0] * keep, h[1] * keep, h[2] * keep);
		item(m, cur, p, right, k, keep);
	}

	/** Weg der Hand (für die Vorschau mit Arm). */
	public static void hand(MatrixStack m, int trick, float p, boolean right) {
		if (p <= 0 || p >= 1) return;
		float[] h = move(trick, p);
		m.translate((right ? 1 : -1) * h[0], h[1], h[2]);
	}

	private static float s(float a, float b, float p) {
		float k = Math.max(0, Math.min(1, (p - a) / (b - a)));
		return k * k * (3 - 2 * k);
	}

	private static float bell(float p) {
		return s(0, 0.25f, p) * (1 - s(0.75f, 1, p));
	}

	private static float lerp(float a, float b, float k) {
		return a + (b - a) * k;
	}

	private static float[] move(int trick, float p) {
		float b = bell(p);
		return switch (trick) {
			case 0 -> new float[]{-0.16f * b, 0.12f * b, -0.22f * b};
			case 1 -> {
				// kurz Schwung holen, beim Fangen etwas nachgeben
				float dip = (float) Math.sin(Math.PI * s(0, 0.16f, p)) + (float) Math.sin(Math.PI * s(0.84f, 1, p));
				yield new float[]{-0.18f * b, -0.10f * dip, -0.20f * b};
			}
			case 2 -> new float[]{-0.40f * b, 0.24f * b, -0.12f * b};
			default -> {
				if (p < 0.38f) {
					float a = s(0, 0.36f, p);
					yield new float[]{0.95f * a, 0.14f * (float) Math.sin(Math.PI * a) - 0.55f * a * a, 0.10f * a};
				}
				float a = s(0.38f, 0.94f, p);
				yield new float[]{lerp(-1.6f, 0, a), 0.42f * (float) Math.sin(Math.PI * a) - 0.35f * (1 - a), -0.18f * (float) Math.sin(Math.PI * a)};
			}
		};
	}

	/** Drehung des Items; keep = Rest des Ausschlags beim Abbrechen (1 = voll). */
	public static void item(MatrixStack m, int trick, float p, boolean right, float k, float keep) {
		if (p <= 0 || p >= 1) return;
		float b = bell(p), up = 0, spin, yaw, roll = 0;
		boolean center = false;
		switch (trick) {
			case 0 -> {
				spin = -720 * s(0.06f, 0.94f, p);
				yaw = 48 * b;
			}
			case 1 -> {
				float q = Math.max(0, Math.min(1, (p - 0.14f) / 0.72f));
				up = 4 * q * (1 - q) * 0.62f;
				spin = -720 * q;
				yaw = 42 * b;
				center = true;
			}
			case 2 -> {
				spin = -48 * b + 6 * b * (float) Math.sin(p * 9);
				yaw = (78 + 24 * (float) Math.sin((p - 0.5f) * 7)) * b;
				roll = 0;
				center = true;
			}
			default -> {
				spin = p < 0.38f ? -330 * s(0, 0.38f, p) : -720 + 540 * (1 - s(0.38f, 0.96f, p));
				yaw = 40 * b;
			}
		}
		if (keep < 1) spin = (spin % 360 + 540) % 360 - 180;
		float side = right ? 1 : -1;
		// Griff (bzw. Mitte) des Items in der Hand
		float px = side * 0.07f * k, py = (center ? 0.20f : -0.10f) * k, pz = (center ? 0.07f : -0.04f) * k;
		m.translate(px, py + up * keep, pz);
		m.multiply(new Quaternionf().rotateY((float) Math.toRadians(side * yaw * keep)).rotateZ((float) Math.toRadians(roll * keep)).rotateX((float) Math.toRadians(spin * keep)));
		m.translate(-px, -py, -pz);
	}
}
