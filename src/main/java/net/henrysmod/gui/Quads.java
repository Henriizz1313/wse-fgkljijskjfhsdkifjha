package net.henrysmod.gui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

import java.util.Arrays;

/**
 * Viele Vierecke mit derselben Textur als EIN Menü-Element. Minecraft vergleicht jedes Element mit allen anderen;
 * eine Karte aus hundert Einzelteilen kostet deshalb sehr viel Zeit, als ein Element fast nichts.
 */
public final class Quads implements SimpleGuiElementRenderState {
	private final DrawContext ctx;
	private final Matrix3x2f pose;
	private final TextureSetup texture;
	private final ScreenRect scissor;
	private float[] pos = new float[16 * 9];
	private int[] col = new int[4 * 9];
	private int n;
	private float x0 = 1e9f, y0 = 1e9f, x1 = -1e9f, y1 = -1e9f;
	private ScreenRect bounds;

	public Quads(DrawContext c, Identifier tex) {
		var t = MinecraftClient.getInstance().getTextureManager().getTexture(tex);
		ctx = c;
		pose = new Matrix3x2f(c.getMatrices());
		texture = TextureSetup.of(t.getGlTextureView(), t.getSampler());
		scissor = c.scissorStack.peekLast();
	}

	private void vertex(int i, float x, float y, float u, float v, int c) {
		float px = pose.m00 * x + pose.m10 * y + pose.m20, py = pose.m01 * x + pose.m11 * y + pose.m21;
		int k = (n * 4 + i) * 4;
		pos[k] = px;
		pos[k + 1] = py;
		pos[k + 2] = u;
		pos[k + 3] = v;
		col[n * 4 + i] = c;
		x0 = Math.min(x0, px);
		y0 = Math.min(y0, py);
		x1 = Math.max(x1, px);
		y1 = Math.max(y1, py);
	}

	/** Beliebiges Viereck, Ecken der Reihe nach: je x, y, u, v (0..1) und eine Farbe. */
	public Quads free(float ax, float ay, float au, float av, int ac, float bx, float by, float bu, float bv, int bc,
					  float cx, float cy, float cu, float cv, int cc, float dx, float dy, float du, float dv, int dc) {
		if ((ac | bc | cc | dc) >>> 24 == 0) return this;
		if ((n + 1) * 16 > pos.length) {
			pos = Arrays.copyOf(pos, pos.length * 2);
			col = Arrays.copyOf(col, col.length * 2);
		}
		// Rückseiten werden nicht gezeichnet: Reihenfolge bei Bedarf umdrehen
		boolean flip = (cx - ax) * (dy - by) - (cy - ay) * (dx - bx) > 0;
		vertex(0, ax, ay, au, av, ac);
		if (flip) {
			vertex(1, dx, dy, du, dv, dc);
			vertex(2, cx, cy, cu, cv, cc);
			vertex(3, bx, by, bu, bv, bc);
		} else {
			vertex(1, bx, by, bu, bv, bc);
			vertex(2, cx, cy, cu, cv, cc);
			vertex(3, dx, dy, du, dv, dc);
		}
		n++;
		return this;
	}

	/** Rechteck; Farben: oben links, oben rechts, unten rechts, unten links. */
	public Quads rect(float x, float y, float w, float h, float u0, float v0, float u1, float v1, int tl, int tr, int br, int bl) {
		if (w <= 0 || h <= 0) return this;
		return free(x, y, u0, v0, tl, x, y + h, u0, v1, bl, x + w, y + h, u1, v1, br, x + w, y, u1, v0, tr);
	}

	/** Rechteck mit Verlauf von oben nach unten. */
	public Quads rect(float x, float y, float w, float h, float u0, float v0, float u1, float v1, int top, int bottom) {
		return rect(x, y, w, h, u0, v0, u1, v1, top, top, bottom, bottom);
	}

	public void draw() {
		if (n == 0) return;
		int bx = (int) Math.floor(x0), by = (int) Math.floor(y0);
		bounds = new ScreenRect(bx, by, Math.max(1, (int) Math.ceil(x1) - bx), Math.max(1, (int) Math.ceil(y1) - by));
		if (scissor != null) bounds = scissor.intersection(bounds);
		if (bounds != null) ctx.state.addSimpleElement(this);
	}

	@Override
	public void setupVertices(VertexConsumer vc) {
		for (int i = 0; i < n * 4; i++) vc.vertex(pos[i * 4], pos[i * 4 + 1], 0f).texture(pos[i * 4 + 2], pos[i * 4 + 3]).color(col[i]);
	}

	@Override
	public RenderPipeline pipeline() {
		return RenderPipelines.GUI_TEXTURED;
	}

	@Override
	public TextureSetup textureSetup() {
		return texture;
	}

	@Override
	public ScreenRect scissorArea() {
		return scissor;
	}

	@Override
	public ScreenRect bounds() {
		return bounds;
	}
}
