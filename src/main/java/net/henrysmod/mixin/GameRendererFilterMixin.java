package net.henrysmod.mixin;

import net.henrysmod.ColorFilter;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Farbfilter: liegt über der fertigen Welt (mit Hand), aber unter Hotbar und Menüs. */
@Mixin(GameRenderer.class)
public class GameRendererFilterMixin {
	@Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER, target = "Lnet/minecraft/client/render/WorldRenderer;drawEntityOutlinesFramebuffer()V"))
	private void henrys$filter(RenderTickCounter counter, boolean tick, CallbackInfo ci) {
		ColorFilter.world();
	}
}
