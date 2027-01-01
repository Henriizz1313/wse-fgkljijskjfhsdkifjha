package net.henrysmod;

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

/** Zeichnet die Gegenstände der Emotes: Gitarre, Ball, Lagerfeuer und so weiter. */
@SuppressWarnings({"rawtypes", "unchecked"})
public class EmoteFeature extends FeatureRenderer {
	public EmoteFeature(FeatureRendererContext ctx) {
		super(ctx);
	}

	@Override
	public void render(MatrixStack m, OrderedRenderCommandQueue q, int light, EntityRenderState state, float yaw, float pitch) {
		if (!(state instanceof PlayerEntityRenderState ps) || ps.invisible) return;
		EmotePose o = Emotes.poseOf(state);
		if (o == null || o.props.isEmpty()) return;
		BipedEntityModel b = (BipedEntityModel) getContextModel();
		double t = Util.getMeasuringTimeMs() / 1000.0;
		boolean menu = light == 0xF000F0;
		for (EmotePose.Prop p : o.props) {
			m.push();
			switch (p.at()) {
				case RIGHT -> {
					if (!FigureFeature.hand(state, b, 0, m)) b.rightArm.applyTransform(m);
				}
				case LEFT -> {
					if (!FigureFeature.hand(state, b, 1, m)) b.leftArm.applyTransform(m);
				}
				case BODY -> b.body.applyTransform(m);
				case HEAD -> {
					if (!FigureFeature.head(state, b, m)) b.head.applyTransform(m);
				}
				case GROUND -> Emotes.ground(m, o);
				default -> {
				}
			}
			// am Boden zählt die Höhe ab den Füßen, sonst ab dem Hals
			m.translate(p.x() / 16, p.y() / 16, p.z() / 16);
			m.multiply(new Quaternionf().rotationYXZ(p.ry(), p.rx(), p.rz()));
			float s = p.s() / 16;
			m.scale(s, s, s);
			for (Baked.Part part : Baked.of(p.model())) FigureFeature.part(q, m, part, t, 0, light, OverlayTexture.DEFAULT_UV, menu, false);
			m.pop();
		}
	}
}
