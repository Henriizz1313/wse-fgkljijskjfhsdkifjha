package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.util.Util;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Kino-Kamera: auf Tastendruck fährt die Kamera um dich herum. Geht nie durch Wände und nie weiter weg als 8 Blöcke. */
public final class Cinema {
	public record Move(String name, String info) {}

	public static final Move[] MOVES = {
		new Move("Umkreisen", "Fliegt langsam um dich herum"),
		new Move("Vorbeiflug", "Gleitet vor dir vorbei und zurück"),
		new Move("Spirale", "Kreist und steigt dabei auf und ab"),
		new Move("Heranfahrt", "Fährt langsam auf dein Gesicht zu"),
		new Move("Vogelblick", "Dreht sich hoch über dir"),
		new Move("Heldenblick", "Tief am Boden, schaut zu dir hoch"),
		new Move("Begleitfahrt", "Läuft seitlich neben dir mit"),
		new Move("Zufall", "Alle paar Sekunden ein neuer Schnitt"),
	};
	public static final int RANDOM = 7;

	private static boolean on;
	private static long start;
	private static double last;
	private static float base, follow, far;
	private static Vec3d focus;
	private static Perspective before;
	private static int hurt;

	private Cinema() {
	}

	/** Winkel um dich herum (0 = vor dir), Abstand (1 = eingestellt) und Höhenwinkel, alles in Bogenmaß. */
	public static float[] shot(int move, double t) {
		return switch (move) {
			case 1 -> {
				double x = -1.6 * Math.cos(t * 0.35), z = 0.75;
				yield new float[]{(float) Math.atan2(x, z), (float) Math.hypot(x, z), 0.12f};
			}
			case 2 -> new float[]{(float) (Math.PI + t * 0.6), (float) (1 + 0.2 * Math.sin(t * 0.3)), (float) (0.08 + 0.7 * (0.5 - 0.5 * Math.cos(t * 0.32)))};
			case 3 -> new float[]{(float) (0.4 * Math.sin(t * 0.2)), (float) (0.42 + 0.85 * (0.5 + 0.5 * Math.cos(t * 0.4))), 0.09f};
			case 4 -> new float[]{(float) (Math.PI + t * 0.25), 1.3f, 1.12f};
			case 5 -> new float[]{(float) (0.65 * Math.sin(t * 0.3)), 0.7f, -0.2f};
			case 6 -> new float[]{(float) (Math.PI / 2 + 0.3 * Math.sin(t * 0.3)), 0.95f, 0.08f};
			case RANDOM -> {
				int cut = (int) (t / 6);
				yield shot(Math.floorMod(cut * 5 + cut / 7, RANDOM), t % 6 + 2 + cut * 3 % 11);
			}
			default -> new float[]{(float) (Math.PI + t * 0.45), 1, 0.26f};
		};
	}

	/** Dreht sich der Blickwinkel mit dir mit? */
	private static boolean follows(int move, double t) {
		int m = move == RANDOM ? Math.floorMod((int) (t / 6) * 5 + (int) (t / 6) / 7, RANDOM) : move;
		return m == 1 || m == 3 || m == 5 || m == 6;
	}

	public static boolean active() {
		return on;
	}

	public static void tick(MinecraftClient mc) {
		boolean press = false;
		while (HenrysMod.cinemaKey.wasPressed()) press = !press;
		ClientPlayerEntity p = mc.player;
		if (!on) {
			if (press && p != null && mc.currentScreen == null && Config.on("cinema") && !p.isSpectator() && mc.getCameraEntity() == p) begin(mc, p);
			return;
		}
		Config c = Config.get();
		boolean hit = p != null && c.kiStop && p.hurtTime > hurt;
		if (p != null) hurt = p.hurtTime;
		if (p == null || p.isDead() || press || hit || !Config.on("cinema") || mc.getCameraEntity() != p || mc.options.getPerspective() != Perspective.THIRD_PERSON_BACK
			|| c.kiTime > 0 && seconds() > c.kiTime) stop();
	}

	private static double seconds() {
		return (Util.getMeasuringTimeMs() - start) / 1000.0;
	}

	private static void begin(MinecraftClient mc, ClientPlayerEntity p) {
		on = true;
		start = Util.getMeasuringTimeMs();
		last = 0;
		base = follow = p.getYaw();
		far = 0.4f;
		focus = null;
		hurt = p.hurtTime;
		before = mc.options.getPerspective();
		mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
	}

	/** Zurück zur normalen Ansicht; hast du selbst mit F5 gewechselt, bleibt deine Wahl. */
	public static void stop() {
		if (!on) return;
		on = false;
		var o = MinecraftClient.getInstance().options;
		if (o.getPerspective() == Perspective.THIRD_PERSON_BACK && before != null) o.setPerspective(before);
	}

	/** Platz und Blick der Kamera: x, y, z, Drehung, Neigung. null = normale Kamera. */
	public static double[] camera(float td) {
		MinecraftClient mc = MinecraftClient.getInstance();
		ClientPlayerEntity p = mc.player;
		if (!on || p == null || mc.world == null) return null;
		Config c = Config.get();
		double real = seconds(), dt = Math.max(0, Math.min(0.1, real - last)), t = real * Math.max(0.1f, c.kiSpeed);
		last = real;
		Vec3d want = p.getLerpedPos(td).add(0, p.getHeight() * 0.62, 0);
		focus = focus == null || focus.squaredDistanceTo(want) > 36 ? want : focus.lerp(want, 1 - Math.exp(-dt * 14));
		follow += MathHelper.wrapDegrees(p.getYaw(td) - follow) * (float) (1 - Math.exp(-dt * 1.8));
		float[] s = shot(c.kiStyle, t);
		double yaw = Math.toRadians(follows(c.kiStyle, t) ? follow : base) + s[0], ease = 1 - Math.pow(1 - Math.min(1, real / 1.1), 3);
		double dist = Math.min(8, c.kiDist * s[1]) * (0.35 + 0.65 * ease);
		Vec3d dir = new Vec3d(-Math.sin(yaw) * Math.cos(s[2]), Math.sin(s[2]), Math.cos(yaw) * Math.cos(s[2]));
		// an Wänden sofort heran, danach weich wieder zurück
		var hit = mc.world.raycast(new RaycastContext(focus, focus.add(dir.multiply(dist + 0.3)), RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
		float free = hit.getType() == HitResult.Type.MISS ? 1 : (float) Math.max(0.05, Math.min(1, (hit.getPos().distanceTo(focus) - 0.3) / dist));
		far = free < far ? free : far + (free - far) * (float) (1 - Math.exp(-dt * 4));
		Vec3d pos = focus.add(dir.multiply(dist * far));
		return new double[]{pos.x, pos.y, pos.z, Math.toDegrees(yaw) + 180, Math.toDegrees(s[2])};
	}

	/** Zeichnet Balken und Aufnahme-Zeichen; true = das normale HUD weglassen. */
	public static boolean hud(DrawContext c) {
		if (!on) return false;
		double t = seconds();
		bars(c, 0, 0, c.getScaledWindowWidth(), c.getScaledWindowHeight(), (float) Math.min(1, t / 0.6), t);
		return Config.get().kiHud;
	}

	public static void bars(DrawContext c, int x, int y, int w, int h, float k, double t) {
		Config cfg = Config.get();
		int b = Math.round(h * cfg.kiBars * (1 - (1 - k) * (1 - k)));
		if (b > 0) {
			c.fill(x, y, x + w, y + b, 0xFF000000);
			c.fill(x, y + h - b, x + w, y + h, 0xFF000000);
		}
		if (!cfg.kiRec) return;
		var tr = MinecraftClient.getInstance().textRenderer;
		int ty = y + b + 7, s = (int) t;
		if (t % 1 < 0.6) c.fill(x + 9, ty + 1, x + 15, ty + 7, 0xFFFF2B3A);
		c.drawTextWithShadow(tr, String.format("REC  %02d:%02d", s / 60 % 60, s % 60), x + 20, ty, 0xFFFFFFFF);
	}
}
