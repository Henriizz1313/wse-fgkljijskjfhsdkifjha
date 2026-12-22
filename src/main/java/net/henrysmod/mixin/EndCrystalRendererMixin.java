package net.henrysmod.mixin;

import net.henrysmod.CrystalGlow;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EndCrystalEntityRenderer;
import net.minecraft.client.render.entity.state.EndCrystalEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crystal Glow aus dem Styles-Modul. */
@Mixin(EndCrystalEntityRenderer.class)
public abstract class EndCrystalRendererMixin {
	@Inject(method = "render(Lnet/minecraft/client/render/entity/state/EndCrystalEntityRenderState;"
		+ "Lnet/minecraft/client/util/math/MatrixStack;"
		+ "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;"
		+ "Lnet/minecraft/client/render/state/CameraRenderState;)V", at = @At("HEAD"))
	private void henrysmod$glow(EndCrystalEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
		float k = CrystalGlow.strength();
		if (k <= 0) return;
		state.light = CrystalGlow.light(state.light, k);
		CrystalGlow.halo(matrices, queue, camera, 2f + EndCrystalEntityRenderer.getYOffset(state.age), k);
	}
}
