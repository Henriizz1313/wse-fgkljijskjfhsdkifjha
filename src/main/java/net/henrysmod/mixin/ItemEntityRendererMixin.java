package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.HenrysItemState;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemEntityRenderer.class, priority = 100)
public class ItemEntityRendererMixin {
	@Unique
	private static final String HENRYS_RENDER =
		"render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;"
			+ "Lnet/minecraft/client/util/math/MatrixStack;"
			+ "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;"
			+ "Lnet/minecraft/client/render/state/CameraRenderState;)V";

	@Unique
	private boolean henrys$pushed;

	@Inject(method = HENRYS_RENDER, at = @At("HEAD"), cancellable = true)
	private void henrys$head(ItemEntityRenderState state, MatrixStack matrices,
							 OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
		Config cfg = Config.get();
		if (!cfg.enabled) return;
		String id = ((HenrysItemState) (Object) state).henrys$getId();
		float scale = cfg.lootScaleFor(id);
		int mode = cfg.lootMode;
		if (mode == 0 && Math.abs(scale - 1f) < 0.001f) return;

		if (mode == 0) {
			// Vanilla-Darstellung, nur andere Größe
			matrices.push();
			matrices.scale(scale, scale, scale);
			henrys$pushed = true;
			return;
		}

		// Eigene Darstellung (flach / statisch / nur drehen)
		matrices.push();
		matrices.scale(scale, scale, scale);
		if (mode == 1) {
			matrices.translate(0f, 0.03f, 0f);
			matrices.multiply(new Quaternionf().rotationX((float) Math.toRadians(-90)));
			matrices.multiply(new Quaternionf().rotationZ(state.uniqueOffset * 6.2831855f));
		} else if (mode == 2) {
			matrices.translate(0f, 0.25f, 0f);
			matrices.multiply(new Quaternionf().rotationY(state.uniqueOffset * 6.2831855f));
		} else {
			matrices.translate(0f, 0.25f, 0f);
			matrices.multiply(new Quaternionf().rotationY(state.age / 20f + state.uniqueOffset));
		}
		state.itemRenderState.render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, state.outlineColor);
		matrices.pop();
		ci.cancel();
	}

	@Inject(method = HENRYS_RENDER, at = @At("RETURN"))
	private void henrys$tail(ItemEntityRenderState state, MatrixStack matrices,
							 OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
		if (henrys$pushed) {
			matrices.pop();
			henrys$pushed = false;
		}
	}
}
