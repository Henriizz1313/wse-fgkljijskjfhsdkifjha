package net.henrysmod.gui;

import net.henrysmod.Skins;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Util;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Bühne für Gewinner: Lichtstrahlen, Scheinwerfer, Podest, Konfetti und die sich drehende 3D-Figur mit dem Skin. */
final class WinScene {
	private static final int[] CONFETTI = {0xFFFFD24A, 0xFFFF5C7A, 0xFF5CD8FF, 0xFF7CF08C, 0xFFC890FF, 0xFFFFFFFF};

	private WinScene() {
	}

	/** Ganze Figur nur aus dem Spielernamen (Spieler muss nicht in der Nähe sein). Echte Bildschirm-Koordinaten. */
	static void figure(DrawContext c, String name, int x1, int y1, int x2, int y2, int size, float yaw, float pitchDeg) {
		PlayerEntityRenderState st = new PlayerEntityRenderState();
		st.entityType = EntityType.PLAYER;
		st.id = -1;
		st.skinTextures = Skins.get(name);
		st.width = 0.6f;
		st.height = 1.8f;
		st.standingEyeHeight = 1.62f;
		st.baseScale = 1f;
		st.ageScale = 1f;
		st.pose = EntityPose.STANDING;
		st.mainArm = Arm.RIGHT;
		st.age = Util.getMeasuringTimeMs() / 50f;
		st.bodyYaw = 180f + yaw;
		st.hatVisible = st.jacketVisible = st.leftSleeveVisible = st.rightSleeveVisible = st.leftPantsLegVisible = st.rightPantsLegVisible = true;
		st.equippedHeadStack = st.equippedChestStack = st.equippedLegsStack = st.equippedFeetStack = ItemStack.EMPTY;
		st.light = 0xF000F0;
		Quaternionf q = new Quaternionf().rotateZ((float) Math.PI), cam = new Quaternionf().rotateX((float) Math.toRadians(pitchDeg));
		q.mul(cam);
		c.addEntity(st, size, new Vector3f(0f, st.height / 2f + 0.0625f, 0f), q, cam, x1, y1, x2, y2);
	}

	/** Hintergrund der Bühne; feet = Höhe, auf der die Figur steht. */
	static void back(DrawContext c, int x, int y, int w, int h, int feet, int a, int b) {
		double t = Util.getMeasuringTimeMs() / 1000.0;
		int cx = x + w / 2, cy = y + h * 45 / 100, d = Math.max(w, h) * 3 / 2;
		c.enableScissor(x, y, x + w, y + h);
		Ui.glowDot(c, cx, cy, d, Ui.alpha(a, 0x70));
		for (int k = 0; k < 2; k++) {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, cy);
			c.getMatrices().rotate((float) (k == 0 ? t * 0.16 : -t * 0.11 + 0.3));
			Ui.tex(c, Ui.RAYS, -d / 2, -d / 2, d, d, 256, 256, Ui.alpha(k == 0 ? a : b, k == 0 ? 0x78 : 0x58));
			c.getMatrices().popMatrix();
		}
		// drei Scheinwerfer von oben, die langsam schwenken
		for (int k = -1; k <= 1; k++) {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx + k * w * 0.36f, y - 6);
			c.getMatrices().rotate((float) (k * 0.42 + Math.sin(t * 0.8 + k * 2) * 0.10));
			int bw = k == 0 ? 120 : 84, bh = feet - y + 30;
			Ui.tex(c, Ui.BEAM, -bw / 2, 0, bw, bh, 128, 128, Ui.alpha(k == 0 ? 0xFFFFFF : Ui.lerp(k < 0 ? a : b, 0xFFFFFFFF, 0.4f), k == 0 ? 0x68 : 0x58));
			c.getMatrices().popMatrix();
		}
		// Podest
		int pw = Math.min(w - 20, 128);
		Ui.tex(c, Ui.GLOW, cx - pw * 3 / 4, feet - 20, pw * 3 / 2, 44, 64, 64, Ui.alpha(a, 0xB0));
		oval(c, cx, feet + 7, pw, 26, Ui.lerp(a, 0xFF000000, 0.72f));
		oval(c, cx, feet + 2, pw, 26, Ui.lerp(a, 0xFF000000, 0.45f));
		oval(c, cx, feet + 1, pw - 6, 23, Ui.lerp(a, 0xFFFFFFFF, 0.35f));
		oval(c, cx, feet + 1, pw - 12, 20, Ui.lerp(a, 0xFF14141E, 0.55f));
		Ui.tex(c, Ui.GLOW, cx - 34, feet - 8, 68, 20, 64, 64, 0x90FFFFFF);
		c.disableScissor();
	}

	private static void oval(DrawContext c, int cx, int cy, int w, int h, int col) {
		Ui.tex(c, Ui.CIRCLE, cx - w / 2, cy - h / 2, w, h, 128, 128, col);
	}

	/** Konfetti und Funkeln vor der Figur; age = Sekunden seit dem Gewinn. */
	static void front(DrawContext c, int x, int y, int w, int h, float age) {
		c.enableScissor(x, y, x + w, y + h);
		for (int i = 0; i < 46; i++) {
			float a = r(i, 1), b = r(i, 2), sp = 0.16f + 0.16f * r(i, 3);
			float f = age * sp + b;
			if (age * sp < b - 0.02f && age < 1.2f) continue;
			f -= (int) f;
			float px = x + (a + 0.04f * (float) Math.sin(age * 2 + i)) * w, py = y - 6 + f * (h + 12);
			float k = Math.min(1f, (1 - f) * 4);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(px, py);
			c.getMatrices().rotate(age * (1.5f + 3 * r(i, 4)) + i);
			c.getMatrices().scale(1f, (float) Math.cos(age * (3 + 3 * r(i, 5)) + i));
			int col = Ui.alpha(CONFETTI[i % CONFETTI.length], Math.round(0xE0 * k));
			if (i % 3 == 0) Ui.dot(c, 0, 0, 4, col);
			else c.fill(-2, -1, 2, 2, col);
			c.getMatrices().popMatrix();
		}
		for (int i = 0; i < 9; i++) {
			float ph = (age * 0.7f + r(i, 7)) % 1f, k = (float) Math.sin(ph * Math.PI);
			int sx = x + Math.round(w * (0.12f + 0.76f * r(i + (int) (age * 0.7f + r(i, 7)) * 17, 8))), sy = y + Math.round(h * (0.08f + 0.7f * r(i + (int) (age * 0.7f + r(i, 7)) * 13, 9)));
			sparkle(c, sx, sy, 7 * k, Ui.alpha(0xFFFFFF, Math.round(0xF0 * k)));
		}
		c.disableScissor();
	}

	/** Kleiner vierzackiger Glanzpunkt. */
	static void sparkle(DrawContext c, int x, int y, float s, int col) {
		int n = Math.round(s);
		if (n < 1) return;
		Ui.glowDot(c, x, y, n * 2 + 2, col);
		Ui.tex(c, Ui.GLOW, x - n * 2, y - 1, n * 4, 2, 64, 64, col);
		Ui.tex(c, Ui.GLOW, x - 1, y - n * 2, 2, n * 4, 64, 64, col);
	}

	private static float r(int i, int s) {
		int n = i * 374761393 + s * 668265263;
		n = (n ^ (n >>> 13)) * 1274126177;
		return ((n ^ (n >>> 16)) & 0xFFFF) / 65535f;
	}
}
