package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.SkyBox;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.world.MoonPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom Skies: statt des blauen Himmels eine echte Skybox (6 Seiten rundherum). */
@Mixin(SkyRendering.class)
public abstract class SkyRenderingMixin {
	@Inject(method = "renderTopSky", at = @At("HEAD"), cancellable = true)
	private void henrysmod$top(int color, CallbackInfo ci) {
		if (SkyBox.render()) ci.cancel();
	}

	@Inject(method = "renderGlowingSky", at = @At("HEAD"), cancellable = true)
	private void henrysmod$glow(MatrixStack m, float angle, int color, CallbackInfo ci) {
		if (SkyBox.drawn()) ci.cancel();
	}

	@Inject(method = "renderSkyDark", at = @At("HEAD"), cancellable = true)
	private void henrysmod$dark(CallbackInfo ci) {
		if (SkyBox.drawn()) ci.cancel();
	}

	@Inject(method = "renderCelestialBodies", at = @At("HEAD"), cancellable = true)
	private void henrysmod$bodies(MatrixStack m, float a, float b, float c, MoonPhase phase, float d, float e, CallbackInfo ci) {
		if (SkyBox.drawn() && !Config.get().skySunMoon) ci.cancel();
	}
}
