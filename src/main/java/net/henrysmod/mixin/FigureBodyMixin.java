package net.henrysmod.mixin;

import net.henrysmod.FigureFeature;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Trägt der Spieler eine 3D-Figur, wird der normale Skin nicht gezeichnet. */
@Mixin(LivingEntityRenderer.class)
public class FigureBodyMixin {
	@Inject(method = "getRenderLayer(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;ZZZ)Lnet/minecraft/client/render/RenderLayer;", at = @At("HEAD"), cancellable = true)
	private void henrys$figure(LivingEntityRenderState state, boolean visible, boolean translucent, boolean outline, CallbackInfoReturnable<RenderLayer> cir) {
		if (visible && FigureFeature.shown(state) != null) cir.setReturnValue(null);
	}
}
