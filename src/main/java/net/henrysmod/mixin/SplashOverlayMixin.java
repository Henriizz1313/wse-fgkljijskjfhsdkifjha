package net.henrysmod.mixin;

import net.henrysmod.gui.Loading;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.resource.ResourceReload;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ladebildschirm beim Starten von Minecraft; geht etwas schief, zeichnet Minecraft seinen eigenen. */
@Mixin(SplashOverlay.class)
public class SplashOverlayMixin {
	@Shadow
	@Final
	private MinecraftClient client;
	@Shadow
	@Final
	private ResourceReload reload;
	@Shadow
	@Final
	private boolean reloading;
	@Shadow
	private float progress;
	@Shadow
	private long reloadCompleteTime;
	@Shadow
	private long reloadStartTime;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void henrys$loading(DrawContext c, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		if (!Loading.splash()) return;
		if (c.state == null) {
			// Mod wie „Remove Reloading Screen“: ruft das hier nur zum Schein auf. Ablauf ihr überlassen, Bild kommt später (GameRendererMixin)
			// beim Texturen-Laden mitten im Spiel bleibt der Bildschirm frei
			if (client.world == null) {
				Loading.hidden = true;
				Loading.hiddenProgress = Math.max(0, Math.min(1, progress * 0.95f + reload.getProgress() * 0.05f));
				Loading.hiddenDone = reloadCompleteTime > -1L ? (Util.getMeasuringTimeMs() - reloadCompleteTime) / 380f : 0;
			}
			return;
		}
		int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
		long now = Util.getMeasuringTimeMs();
		if (reloading && reloadStartTime == -1L) reloadStartTime = now;
		progress = Math.max(0, Math.min(1, progress * 0.95f + reload.getProgress() * 0.05f));
		// erst dunkel werden, dann das fertige Menü einblenden
		float done = reloadCompleteTime > -1L ? (now - reloadCompleteTime) / 380f : 0;
		if (done >= 1) {
			if (client.currentScreen != null) client.currentScreen.renderWithTooltip(c, 0, 0, delta);
			else client.inGameHud.renderDeferredSubtitles();
			c.createNewRootLayer();
			c.fill(0, 0, w, h, Math.round(255 * Math.max(0, 2 - done)) << 24);
			if (done >= 2) client.setOverlay(null);
			ci.cancel();
			return;
		}
		try {
			Loading.start(c, w, h, progress, done);
			ci.cancel();
		} catch (RuntimeException e) {
			Loading.fail(e);
		}
	}
}
