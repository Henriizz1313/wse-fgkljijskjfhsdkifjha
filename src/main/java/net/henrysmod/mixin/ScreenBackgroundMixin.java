package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.gui.Backgrounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom Backgrounds: eigenes Bild statt Minecraft-Panorama im Hauptmenü, in der Serverliste usw. */
@Mixin(Screen.class)
public abstract class ScreenBackgroundMixin {
	@Shadow
	public int width;
	@Shadow
	public int height;

	@Unique
	private static boolean henrysmod$menuBg() {
		Config c = Config.get();
		return c.menuBg != null && !c.menuBg.isEmpty() && MinecraftClient.getInstance().world == null && Config.on("menubg");
	}

	@Inject(method = "renderPanoramaBackground", at = @At("HEAD"), cancellable = true)
	private void henrysmod$panorama(DrawContext c, float delta, CallbackInfo ci) {
		if (!henrysmod$menuBg()) return;
		Backgrounds.drawBg(c, Config.get().menuBg, 0, 0, width, height, Util.getMeasuringTimeMs() / 1000.0);
		ci.cancel();
	}

	@Inject(method = "applyBlur", at = @At("HEAD"), cancellable = true)
	private void henrysmod$blur(DrawContext c, CallbackInfo ci) {
		if (henrysmod$menuBg() && !Config.get().menuBgBlur) ci.cancel();
	}
}
