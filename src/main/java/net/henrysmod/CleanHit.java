package net.henrysmod;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;
import org.joml.Quaternionf;

/**
 * Clean Hit: ersetzt den Schwung-Bogen beim Schlagen. Das Item wird schnell nach vorne geschlagen,
 * taucht dabei ganz kurz nach unten ab und gleitet weich zurück. Läuft auf eigener Zeit, unabhängig vom Minecraft-Schwung.
 */
public final class CleanHit {
	/** Fertige Einstellungen: Name, Vorstoß, Schwung, Abtauchen, Dauer in ms. */
	public record Preset(String name, float push, float swing, float dip, int ms) {}

	public static final Preset[] PRESETS = {
		new Preset("Clean", 1.0f, 1.0f, 1.0f, 240),
		new Preset("Stoß", 1.7f, 0.25f, 0.5f, 220),
		new Preset("Hieb", 0.8f, 1.7f, 1.2f, 280),
		new Preset("Kurz", 0.55f, 0.5f, 0.8f, 150),
		new Preset("Nur ab", 0.15f, 0.0f, 1.7f, 170),
	};
	/** Anteil der Zeit bis zum weitesten Punkt. */
	private static final float OUT = 0.30f;

	private static long startMs = -100000, swapMs;
	private static float lastSwing, from;
	private static Item lastItem;

	private CleanHit() {
	}

	/** Ausschlag nach vorne (0 bis 1) zum Zeitpunkt p (0 bis 1); begin = Ausschlag, bei dem der Schlag anfing. */
	public static float reach(float p, float begin) {
		if (p <= 0 || p >= 1) return 0;
		if (p < OUT) {
			float k = p / OUT, e = 1 - (1 - k) * (1 - k) * (1 - k);
			return begin + (1 - begin) * e;
		}
		float k = (p - OUT) / (1 - OUT);
		return 1 - k * k * (3 - 2 * k);
	}

	/** Kurzes Abtauchen: nur in der ersten Hälfte, danach ein winziges Nachfedern nach oben. */
	public static float dip(float p) {
		if (p <= 0 || p >= 1) return 0;
		if (p < 0.55f) return (float) Math.sin(p / 0.55f * Math.PI);
		return -0.12f * (float) Math.sin((p - 0.55f) / 0.45f * Math.PI);
	}

	private static float progress(long now) {
		return (now - startMs) / (float) Math.max(60, Config.get().chMs);
	}

	/** Pro Bild aufrufen; erkennt neue Schläge am Schwung-Wert von Minecraft. */
	public static void update(float swing, ItemStack st) {
		long now = Util.getMeasuringTimeMs();
		if (st.getItem() != lastItem) {
			lastItem = st.getItem();
			swapMs = now;
		}
		if (swing > 0 && (lastSwing <= 0 || swing < lastSwing - 0.02f)) {
			from = reach(progress(now), from);
			startMs = now;
		}
		lastSwing = swing;
	}

	/** Nachsinken nach dem Schlag (Angriffs-Abklingzeit) ausblenden; beim Wechseln des Items bleibt die normale Bewegung. */
	public static float equip(float equip) {
		if (!Config.get().chNoSink) return equip;
		long now = Util.getMeasuringTimeMs();
		float k = Math.max(0f, Math.min(1f, (now - swapMs - 220) / 260f));
		return equip * (1 - k);
	}

	/** Bewegt die Hand; right = Item liegt rechts. */
	public static void apply(MatrixStack m, ItemStack st, boolean right) {
		float p = progress(Util.getMeasuringTimeMs());
		if (p >= 1f) return;
		pose(m, st, right, p, from);
	}

	/** Haltung der Hand zum Zeitpunkt p (0 bis 1); auch für die Vorschau im Menü. */
	public static void pose(MatrixStack m, ItemStack st, boolean right, float p, float begin) {
		Config c = Config.get();
		float r = reach(p, begin), d = dip(p), side = right ? 1 : -1;
		boolean block = st.getItem() instanceof BlockItem;
		float turn = r * c.chSwing * (block ? 0.35f : 1f);
		m.translate(-side * 0.10f * r * c.chPush, -0.085f * d * c.chDip + 0.05f * turn, -0.30f * r * c.chPush);
		// um das Handgelenk nach vorne kippen
		float px = side * 0.56f, py = -0.62f, pz = -0.62f;
		m.translate(px, py, pz);
		m.multiply(new Quaternionf().rotationYXZ((float) Math.toRadians(side * 9 * turn), (float) Math.toRadians(-46 * turn), (float) Math.toRadians(side * 7 * turn)));
		m.translate(-px, -py, -pz);
	}
}
