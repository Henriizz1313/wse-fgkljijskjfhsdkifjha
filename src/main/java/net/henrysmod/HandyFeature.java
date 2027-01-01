package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** Andere Spieler mit offenem Mod-Menü: Sie ziehen ein Handy aus der Tasche, halten es mit beiden Händen und tippen darauf. */
@SuppressWarnings({"rawtypes", "unchecked"})
public class HandyFeature extends FeatureRenderer {
	private static final int FULL = 0xF000F0;
	private static final float IN = 850, OUT = 550;

	/** Wie weit das Handy schon herausgeholt ist (0 bis 1), je Spieler. */
	private static final class Hold {
		private float p;
		private long ms;
	}

	private static final Map<Integer, Hold> HOLDS = new HashMap<>();
	private static final Models.Model CASE = body();
	private static final Models.Model[] PAGES = {home(), chat(), video()};

	public HandyFeature(FeatureRendererContext ctx) {
		super(ctx);
	}

	// ------------------------------------------------------------ Modell: x -2.3..2.3, y -4.4..4.4 (oben = -y), Display bei +z

	private static Models.Model body() {
		int f = 0xFFB9B9C6, b = 0xFF2B2B34;
		Models.B m = new Models.B();
		m.flat(-2.3f, -4.1f, -0.3f, 2.3f, 4.1f, 0.3f, f).flat(-2f, -4.4f, -0.3f, 2f, 4.4f, 0.3f, f);
		m.flat(-2.1f, -4f, -0.36f, 2.1f, 4f, -0.3f, b).flat(-1.9f, -4.2f, -0.36f, 1.9f, 4.2f, -0.3f, b);
		// Kameras auf der Rückseite
		m.flat(0.1f, -3.9f, -0.62f, 1.9f, -2.1f, -0.36f, 0xFF3D3D49);
		for (float[] c : new float[][]{{0.65f, -3.35f}, {1.4f, -3.35f}, {0.65f, -2.6f}}) {
			m.flat(c[0] - 0.33f, c[1] - 0.33f, -0.78f, c[0] + 0.33f, c[1] + 0.33f, -0.62f, 0xFF0C0C12);
			m.flat(c[0] - 0.14f, c[1] - 0.14f, -0.82f, c[0] + 0.14f, c[1] + 0.14f, -0.78f, 0xFF3C5C9C);
		}
		m.gl(1.25f, -2.75f, -0.70f, 1.55f, -2.45f, -0.62f, 0xFFFFF3D0);
		// Tasten an der Seite, schwarzer Rand vorne
		m.flat(2.3f, -2.4f, -0.12f, 2.42f, -1f, 0.12f, 0xFF8E8E9A).flat(-2.42f, -2.8f, -0.12f, -2.3f, -2f, 0.12f, 0xFF8E8E9A).flat(-2.42f, -1.7f, -0.12f, -2.3f, -0.9f, 0.12f, 0xFF8E8E9A);
		m.flat(-2.1f, -4f, 0.3f, 2.1f, 4f, 0.36f, 0xFF050507).flat(-1.9f, -4.2f, 0.3f, 1.9f, 4.2f, 0.36f, 0xFF050507);
		return m.done();
	}

	private static Models.B page(int top, int bottom) {
		Models.B m = new Models.B();
		for (int i = 0; i < 6; i++) m.flat(-1.85f, -3.85f + i * 7.7f / 6, 0.36f, 1.85f, -3.85f + (i + 1) * 7.7f / 6, 0.39f, 0xFF000000 | net.henrysmod.gui.Ui.lerp(top, bottom, i / 5f));
		m.flat(-0.6f, -3.7f, 0.39f, 0.6f, -3.35f, 0.42f, 0xFF050507);
		return m;
	}

	/** Startbildschirm mit Apps. */
	private static Models.Model home() {
		Models.B m = page(0xFF6A5BD8, 0xFFE07AB0);
		int[] col = {0xFFFF5E57, 0xFFFF9F0A, 0xFFFFCC00, 0xFF34C759, 0xFF32ADE6, 0xFF3478F6, 0xFFBF5AF2, 0xFFFF2D78, 0xFFF2F2F7};
		for (int r = 0; r < 4; r++) for (int c = 0; c < 4; c++) icon(m, -1.6f + c * 0.86f, -2.9f + r * 1.15f, col[(r * 4 + c * 5) % 9]);
		m.flat(-1.7f, 2.45f, 0.39f, 1.7f, 3.5f, 0.41f, 0xFFB9A6E8);
		for (int c = 0; c < 4; c++) icon(m, -1.6f + c * 0.86f, 2.66f, col[(c * 2 + 3) % 9]);
		return m.done();
	}

	private static void icon(Models.B m, float x, float y, int c) {
		m.flat(x, y, 0.41f, x + 0.62f, y + 0.62f, 0.45f, c);
	}

	/** Nachrichten mit Tastatur. */
	private static Models.Model chat() {
		Models.B m = page(0xFFF4F4FA, 0xFFE6E6F0);
		float[][] l = {{-1.6f, -2.9f, 0.5f}, {-0.4f, -2.1f, 1.6f}, {-1.6f, -1.3f, 0.1f}, {0.1f, -0.5f, 1.6f}};
		for (int i = 0; i < l.length; i++) m.flat(l[i][0], l[i][1], 0.39f, l[i][2], l[i][1] + 0.55f, 0.43f, i % 2 == 0 ? 0xFFC9C9D4 : 0xFF34C759);
		m.flat(-1.85f, 0.9f, 0.39f, 1.85f, 3.85f, 0.41f, 0xFFB4B6C4);
		for (int r = 0; r < 3; r++) for (int c = 0; c < 6; c++) m.flat(-1.72f + c * 0.58f, 1.1f + r * 0.66f, 0.41f, -1.26f + c * 0.58f, 1.6f + r * 0.66f, 0.45f, 0xFFFFFFFF);
		m.flat(-0.9f, 3.1f, 0.41f, 0.9f, 3.55f, 0.45f, 0xFFFFFFFF);
		return m.done();
	}

	/** Video mit Knöpfen. */
	private static Models.Model video() {
		Models.B m = page(0xFF16161F, 0xFF23233A);
		m.flat(-1.85f, -2.9f, 0.39f, 1.85f, -0.7f, 0.41f, 0xFF4FB3F0).flat(-1.85f, -1.4f, 0.41f, 1.85f, -0.7f, 0.43f, 0xFF5BC25B).flat(0.7f, -2.6f, 0.41f, 1.3f, -2f, 0.43f, 0xFFFFE27A);
		m.flat(-1.85f, -0.7f, 0.41f, 0.3f, -0.55f, 0.44f, 0xFFFF3B4E);
		for (int r = 0; r < 3; r++) m.flat(-1.6f, -0.1f + r * 1.2f, 0.39f, -0.4f, 0.75f + r * 1.2f, 0.42f, new int[]{0xFFE58A3C, 0xFF9A6BE0, 0xFF3CC0A8}[r])
			.flat(-0.2f, 0.05f + r * 1.2f, 0.39f, 1.5f, 0.25f + r * 1.2f, 0.42f, 0xFFD8D8E4).flat(-0.2f, 0.42f + r * 1.2f, 0.39f, 0.9f, 0.58f + r * 1.2f, 0.42f, 0xFF80808E);
		return m.done();
	}

	// ------------------------------------------------------------ Ablauf

	/** 0 = kein Handy, 1 = Handy ganz oben. Nur bei anderen Spielern, nie bei einem selbst. */
	public static float amount(Object state) {
		if (!(state instanceof PlayerEntityRenderState ps)) return 0;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null || ps.id == mc.player.getId() || FigureFeature.PREVIEW.containsKey(ps) || Emotes.active(state)) return 0;
		boolean on = mc.world.getEntityById(ps.id) instanceof AbstractClientPlayerEntity p && Online.phone(p) && !p.isSleeping() && !p.isGliding() && !p.isInSwimmingPose() && !p.isUsingItem() && p.isAlive();
		Hold h = HOLDS.get(ps.id);
		if (h == null) {
			if (!on) return 0;
			if (HOLDS.size() > 200) HOLDS.clear();
			HOLDS.put(ps.id, h = new Hold());
			h.ms = Util.getMeasuringTimeMs();
		}
		long now = Util.getMeasuringTimeMs();
		float d = Math.min(100, now - h.ms);
		h.ms = now;
		h.p = Math.max(0, Math.min(1, h.p + (on ? d / IN : -d / OUT)));
		if (h.p == 0 && !on) HOLDS.remove(ps.id);
		return h.p;
	}

	private static float smooth(float a, float b, float x) {
		float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
		return t * t * (3 - 2 * t);
	}

	private static float mix(float a, float b, float k) {
		return a + (b - a) * k;
	}

	/** Tipp-Bewegung eines Daumens: kurze Stöße in lebendigem, nie gleichem Takt; zwischendurch kleine Pausen. */
	private static float tap(double t, int hand) {
		double s = t * 3.1 + hand * 0.5;
		int n = (int) Math.floor(s);
		int r = (n * 73856093 ^ hand * 19349663) >>> 7 & 255;
		if (r < 90 || Math.floorMod(n, 17) > 13) return 0;
		return (float) Math.pow(Math.sin((s - n) * Math.PI), 3);
	}

	/** Arme und Kopf stellen; läuft nach der normalen Bewegung. */
	public static void pose(BipedEntityModel<?> m, Object state) {
		float p = amount(state);
		if (p <= 0) return;
		double t = Util.getMeasuringTimeMs() / 1000.0 + ((PlayerEntityRenderState) state).id % 13;
		float pocket = smooth(0, 0.3f, p) * (1 - smooth(0.3f, 0.75f, p)), up = smooth(0.3f, 0.85f, p), left = smooth(0.5f, 0.95f, p);
		// beim Hochholen ein kleines Stück zu weit und wieder zurück
		float over = (float) Math.sin(smooth(0.6f, 1, p) * Math.PI) * 0.16f, breath = (float) Math.sin(t * 1.7) * 0.02f;
		ModelPart r = m.rightArm, l = m.leftArm;
		r.pitch = mix(mix(r.pitch, 0.42f, pocket), -0.86f - over + breath - tap(t, 0) * 0.17f, up);
		r.yaw = mix(mix(r.yaw, 0.25f, pocket), -0.38f - tap(t, 0) * 0.10f, up);
		r.roll = mix(mix(r.roll, -0.05f, pocket), 0, up);
		l.pitch = mix(l.pitch, -0.86f - over + breath - tap(t, 1) * 0.17f, left);
		l.yaw = mix(l.yaw, 0.38f + tap(t, 1) * 0.10f, left);
		l.roll = mix(l.roll, 0, left);
		// Blick aufs Display, ab und zu kurz hochschauen
		float look = (float) Math.max(0, Math.sin(t * 0.55) - 0.93) * 6;
		m.head.pitch = mix(m.head.pitch, 0.62f - look, smooth(0.35f, 0.9f, p));
		m.head.yaw = mix(m.head.yaw, m.head.yaw * 0.25f, smooth(0.35f, 0.9f, p));
	}

	private static Vector3f hand(ModelPart a, float side) {
		return new Vector3f(side, 9.6f, -1.2f).rotate(new Quaternionf().rotationZYX(a.roll, a.yaw, a.pitch)).add(a.originX, a.originY, a.originZ);
	}

	@Override
	public void render(MatrixStack m, OrderedRenderCommandQueue q, int light, EntityRenderState state, float yaw, float pitch) {
		float p = amount(state);
		if (p < 0.24f || ((PlayerEntityRenderState) state).invisible) return;
		BipedEntityModel model = (BipedEntityModel) getContextModel();
		double t = Util.getMeasuringTimeMs() / 1000.0 + ((PlayerEntityRenderState) state).id % 13;
		float both = smooth(0.5f, 0.95f, p), up = smooth(0.3f, 0.85f, p), size = smooth(0.24f, 0.4f, p);
		// das Handy bleibt beim Tippen fast ruhig, nur die Hände stoßen an
		Vector3f right = hand(model.rightArm, 0.5f), at = new Vector3f(right).lerp(hand(model.leftArm, -0.5f), both * 0.5f);
		m.push();
		m.translate(at.x / 16, (at.y - 1.2f * up + (tap(t, 0) + tap(t, 1)) * 0.55f * both) / 16, (at.z - 0.9f * up) / 16);
		// beim Rausholen einmal um die eigene Achse wirbeln, danach zeigt das Display zum Gesicht
		m.multiply(new Quaternionf().rotationY((1 - up) * 6.2832f).rotateX(mix(-1.3f, 0.58f, up)));
		m.multiply(new Quaternionf().rotationZ((tap(t, 0) - tap(t, 1)) * 0.05f));
		float s = size * 0.98f / 16;
		m.scale(s, s, s);
		for (Baked.Part part : Baked.of(CASE)) FigureFeature.part(q, m, part, t, 0, light, OverlayTexture.DEFAULT_UV, false, false);
		// Display geht erst oben an; danach wechselt es zwischen Apps, Chat und Video
		if (p > 0.72f) {
			Models.Model page = PAGES[p < 0.99f ? 0 : new int[]{0, 1, 1, 2, 0, 1, 2, 2}[(int) (t / 2.6) & 7]];
			for (Baked.Part part : Baked.of(page)) FigureFeature.part(q, m, part, t, 0, FULL, OverlayTexture.DEFAULT_UV, false, false);
		}
		m.pop();
	}
}
