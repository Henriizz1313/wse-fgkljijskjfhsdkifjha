package net.henrysmod.mixin;

import net.henrysmod.Emotes;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emotes, die die ganze Figur bewegen: hüpfen, liegen, drehen, fliegen. */
@Mixin(PlayerEntityRenderer.class)
public class EmoteRootMixin {
	@Inject(method = "setupTransforms(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;FF)V", at = @At("RETURN"))
	private void henrys$emote(PlayerEntityRenderState st, MatrixStack m, float yaw, float scale, CallbackInfo ci) {
		Emotes.root(st, m);
	}
}
