package net.henrysmod.mixin;

import net.henrysmod.gui.StylesScreen;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Im Styles-Menü verdeckt der Hintergrund die ganze Welt: dann muss sie auch nicht gezeichnet werden (mehr FPS). */
@Mixin(GameRenderer.class)
public class GameRendererWorldMixin {
	@Inject(method = "renderWorld", at = @At("HEAD"), cancellable = true)
	private void henrys$skip(RenderTickCounter counter, CallbackInfo ci) {
		if (StylesScreen.hidesWorld()) ci.cancel();
	}
}
