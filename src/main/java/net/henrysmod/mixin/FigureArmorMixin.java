package net.henrysmod.mixin;

import net.henrysmod.FigureFeature;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rüstung über einer 3D-Figur nur, wenn es im Menü eingeschaltet ist. */
@Mixin(ArmorFeatureRenderer.class)
public class FigureArmorMixin {
	@Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V", at = @At("HEAD"), cancellable = true)
	private void henrys$figure(MatrixStack m, OrderedRenderCommandQueue q, int light, BipedEntityRenderState state, float a, float b, CallbackInfo ci) {
		if (FigureFeature.hidesArmor(state)) ci.cancel();
	}
}
