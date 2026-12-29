package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import net.minecraft.util.Util;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Handy-Kamera: setzt nur das Bild um, deine Figur bleibt stehen und der Server merkt davon nichts. */
public final class PhoneCam {
	/** Perspektive: Winkel um dich herum, Neigung, Abstand, Höhe am Körper (0 = Füße, 1 = Scheitel), Sichtfeld. */
	public record Shot(String name, float yaw, float pitch, float dist, float height, float fov) {}

	public static final Shot[] SHOTS = {
		new Shot("Selfie", 180, 6, 1.7f, 0.86f, 62), new Shot("Ich-Sicht", 0, 0, 0, 0, 70), new Shot("Von vorne", 180, 6, 3.8f, 0.52f, 62), new Shot("Porträt", 145, 3, 2.0f, 0.82f, 45),
		new Shot("Von hinten", 0, 12, 4, 0.6f, 65), new Shot("Links", 90, 4, 3.4f, 0.52f, 60), new Shot("Rechts", -90, 4, 3.4f, 0.52f, 60), new Shot("Schulter", 24, 8, 1.9f, 0.92f, 70),
		new Shot("Von oben", 180, 78, 5, 0.5f, 62), new Shot("Froschblick", 165, -24, 2.6f, 0.5f, 78), new Shot("Drohne", 35, 34, 15, 0.5f, 65), new Shot("Weitwinkel", 160, 10, 2.2f, 0.7f, 105),
		new Shot("Nahaufnahme", 168, 0, 1.25f, 0.9f, 45), new Shot("Satellit", 0, 88, 34, 0.5f, 60)};

	public static boolean active;
	public static int shot;
	/** Was du selbst dazu drehst: Winkel, Neigung, Abstand (mal), Zoom. */
	public static float addYaw, addPitch, mulDist = 1, zoom = 1;
	private static float base, yaw, pitch, dist, height, fov;
	private static long ms;
	private static Perspective before;
	private static boolean hudBefore;

	private PhoneCam() {
	}

	public static void start() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (active || mc.player == null) return;
		active = true;
		before = mc.options.getPerspective();
		hudBefore = mc.options.hudHidden;
		mc.options.hudHidden = true;
		base = mc.player.getYaw();
		ms = 0;
		set(shot);
	}

	public static void stop() {
		if (!active) return;
		active = false;
		MinecraftClient mc = MinecraftClient.getInstance();
		mc.options.setPerspective(before);
		mc.options.hudHidden = hudBefore;
	}

	public static void set(int i) {
		shot = Math.floorMod(i, SHOTS.length);
		addYaw = addPitch = 0;
		mulDist = zoom = 1;
		// wie F5: erst damit zeichnet Minecraft deine Figur
		MinecraftClient.getInstance().options.setPerspective(ego() ? Perspective.FIRST_PERSON : Perspective.THIRD_PERSON_BACK);
	}

	public static boolean ego() {
		return shot == 1;
	}

	/** {x, y, z, yaw, pitch} der Kamera, null = nicht eingreifen. */
	public static double[] camera(float td) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!active || ego() || mc.player == null || mc.world == null) return null;
		Shot s = SHOTS[shot];
		float ty = base + s.yaw + addYaw, tp = MathHelper.clamp(s.pitch + addPitch, -89, 89), tdist = s.dist * mulDist;
		long now = Util.getMeasuringTimeMs();
		float k = ms == 0 ? 1 : 1 - (float) Math.exp(-(now - ms) / 110f);
		ms = now;
		yaw += MathHelper.wrapDegrees(ty - yaw) * k;
		pitch += (tp - pitch) * k;
		dist += (tdist - dist) * k;
		height += (s.height - height) * k;
		Entity e = mc.player;
		Vec3d focus = e.getLerpedPos(td).add(0, e.getHeight() * height, 0), back = Vec3d.fromPolar(pitch, yaw).multiply(-dist);
		// nicht durch Wände: an der ersten Wand anhalten
		HitResult h = mc.world.raycast(new RaycastContext(focus, focus.add(back), RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, e));
		double d = dist;
		if (h.getType() != HitResult.Type.MISS) d = Math.max(0.4, h.getPos().distanceTo(focus) - 0.18);
		Vec3d p = focus.add(back.multiply(d / Math.max(0.01, dist)));
		return new double[]{p.x, p.y, p.z, yaw, pitch};
	}

	/** Sichtfeld mit Zoom, 0 = nicht eingreifen. */
	public static float fov() {
		if (!active) return 0;
		float t = (float) Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(SHOTS[shot].fov / 2)) / zoom));
		if (fov == 0) fov = t;
		return fov += (t - fov) * 0.2f;
	}
}
