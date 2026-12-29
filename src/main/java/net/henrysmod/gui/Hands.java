package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.util.Util;
import org.joml.Vector3f;

/** Hände am Handy wie in Minecraft beim Halten einer Karte: zwei einfache Blockarme mit deinem Skin, hinter dem Handy. */
final class Hands {
	/** Abstand des Auges vor dem Handy; kleiner = stärkere Perspektive. */
	private static final float EYE = 640;
	/** Größe eines Skin-Pixels. */
	private static final float PIXEL = 13.5f;

	private Hands() {
	}

	/** hole = durch das Display darf man die Arme nicht sehen (Kamera). k = 0 bis 1 beim Herausholen. */
	static void draw(DrawContext c, float[] r, float k, boolean hole) {
		var st = Phone.skin();
		int w = st.model() == PlayerSkinType.SLIM ? 3 : 4;
		for (int side = -1; side <= 1; side += 2) {
			boolean right = side > 0;
			if (hole) c.enableScissor(right ? Math.round(r[0] + r[2]) + 2 : -400, -400, right ? Math.round(r[0] + r[2]) + 800 : Math.round(r[0]) - 2, 4000);
			float edge = right ? r[0] + r[2] + Phone.BEZEL : r[0] - Phone.BEZEL;
			float y = r[1] + r[3] * 0.60f + (float) Math.sin(Util.getMeasuringTimeMs() / 950.0 + side * 0.35) * 1.3f + (1 - k) * 160;
			Vector3f hand = new Vector3f(edge + side * 14, y, -12), elbow = new Vector3f(edge + side * 62, y + 205, 95);
			Quads q = new Quads(c, st.body().texturePath());
			arm(q, r[0] + r[2] / 2, r[1] + r[3] / 2, elbow, hand, w, 0, right ? 44 : 36, right ? 20 : 52);
			// zweite Hautschicht (Ärmel) ein kleines Stück größer, wie im Spiel
			arm(q, r[0] + r[2] / 2, r[1] + r[3] / 2, elbow, hand, w, 0.25f, right ? 44 : 52, right ? 36 : 52);
			q.draw();
			if (hole) c.disableScissor();
		}
	}

	/** Ein Arm als Block von der Schulter a zur Hand b, jeder Skin-Pixel ein Viereck; u, v = Vorderseite auf dem Skin. */
	private static void arm(Quads q, float cx, float cy, Vector3f a, Vector3f b, int w, float grow, int u, int v) {
		Vector3f dir = new Vector3f(b).sub(a).normalize(), right = new Vector3f(0, 0, 1).cross(dir).normalize(), front = new Vector3f(dir).cross(right);
		Vector3f eye = new Vector3f(cx, cy, EYE), top = new Vector3f(dir).mul(grow * PIXEL).add(b);
		float hw = (w / 2f + grow) * PIXEL, hd = (2 + grow) * PIXEL;
		for (int s = 0; s < 4; s++) {
			// 0 vorn, 1 rechts, 2 hinten, 3 links; feste Helligkeit je Seite wie bei Blöcken
			boolean wide = s % 2 == 0;
			Vector3f n = new Vector3f(wide ? front : right).mul(s < 2 ? 1 : -1), t = new Vector3f(wide ? right : front).mul(s == 0 || s == 3 ? 1 : -1);
			float d = wide ? hd : hw, e = wide ? hw : hd;
			if (n.dot(new Vector3f(eye).sub(at(a, top, 0.5f, n, d, t, 0))) <= 0) continue;
			int cols = wide ? w : 4, first = s == 0 ? 0 : s == 1 ? -4 : s == 2 ? w + 4 : w, col = wide ? 0xFFFFFFFF : 0xFFB8B8B8;
			for (int i = 0; i < cols; i++) for (int j = 0; j < 12; j++) {
				float e0 = e * (1 - 2f * i / cols), e1 = e * (1 - 2f * (i + 1) / cols), t0 = j / 12f, t1 = (j + 1) / 12f;
				quad(q, cx, cy, at(a, top, t0, n, d, t, e0), at(a, top, t0, n, d, t, e1), at(a, top, t1, n, d, t, e1), at(a, top, t1, n, d, t, e0), u + first + i, v + j, col);
			}
		}
	}

	private static Vector3f at(Vector3f a, Vector3f b, float t, Vector3f n, float d, Vector3f s, float e) {
		return new Vector3f(b).sub(a).mul(t).add(a).add(n.x * d + s.x * e, n.y * d + s.y * e, n.z * d + s.z * e);
	}

	private static void quad(Quads q, float cx, float cy, Vector3f a, Vector3f b, Vector3f c, Vector3f d, int tu, int tv, int col) {
		float u = (tu + 0.5f) / 64, v = (tv + 0.5f) / 64, ka = EYE / (EYE - a.z), kb = EYE / (EYE - b.z), kc = EYE / (EYE - c.z), kd = EYE / (EYE - d.z);
		q.free(cx + (a.x - cx) * ka, cy + (a.y - cy) * ka, u, v, col, cx + (b.x - cx) * kb, cy + (b.y - cy) * kb, u, v, col,
			cx + (c.x - cx) * kc, cy + (c.y - cy) * kc, u, v, col, cx + (d.x - cx) * kd, cy + (d.y - cy) * kd, u, v, col);
	}
}
