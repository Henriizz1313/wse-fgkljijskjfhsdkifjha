package net.henrysmod.mixin;

import net.henrysmod.HandyFeature;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.state.ArmedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Solange das Handy in der Hand ist oder ein Emote läuft, steckt das normale Item nicht mitten darin. */
@Mixin(HeldItemFeatureRenderer.class)
public class HandyItemMixin {
	@Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/ArmedEntityRenderState;FF)V", at = @At("HEAD"), cancellable = true)
	private void henrys$handy(MatrixStack m, OrderedRenderCommandQueue q, int light, ArmedEntityRenderState state, float a, float b, CallbackInfo ci) {
		if (net.henrysmod.Emotes.active(state) || HandyFeature.amount(state) > 0.2f) ci.cancel();
	}
}
