package net.henrysmod.mixin;

import net.henrysmod.FigureFeature;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Schwert und Co. liegen in der Hand der 3D-Figur, auch wenn sie den Ellbogen beugt. */
@Mixin(PlayerEntityModel.class)
public class FigureHandMixin {
	@Inject(method = "setArmAngle(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;Lnet/minecraft/util/Arm;Lnet/minecraft/client/util/math/MatrixStack;)V", at = @At("HEAD"), cancellable = true)
	private void henrys$hand(PlayerEntityRenderState state, Arm arm, MatrixStack m, CallbackInfo ci) {
		if (FigureFeature.hand(state, (BipedEntityModel<?>) (Object) this, arm == Arm.RIGHT ? 0 : 1, m)) ci.cancel();
	}
}
