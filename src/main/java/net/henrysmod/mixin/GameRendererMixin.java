package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.TotemAnim;
import net.henrysmod.gui.Loading;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	/** Ersetzt die Vanilla-Totem-Animation durch die Version mit einstellbarer Größe. */
	@Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true)
	private void henrys$totem(ItemStack stack, CallbackInfo ci) {
		if (Config.on("totem") && stack.isOf(Items.TOTEM_OF_UNDYING)) {
			if (!Config.get().totemSilent) net.henrysmod.SoundMixer.playEvent("totem");
			// "Minecraft normal": das Spiel zeichnet seinen eigenen Pop
			if (TotemAnim.normal()) return;
			TotemAnim.start(stack);
			ci.cancel();
		}
	}

	/** Handy-Kamera: Zoom und Weitwinkel. */
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void henrys$zoom(net.minecraft.client.render.Camera camera, float td, boolean changing, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> ci) {
		float f = changing ? net.henrysmod.PhoneCam.fov() : 0;
		if (f > 0) ci.setReturnValue(f);
	}

	/** Andere Mod versteckt den Ladebildschirm: unseren über das fertige Bild legen. */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/InGameHud;renderDeferredSubtitles()V", shift = At.Shift.AFTER))
	private void henrys$loading(net.minecraft.client.render.RenderTickCounter t, boolean tick, CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local net.minecraft.client.gui.DrawContext c) {
		if (!Loading.hidden) return;
		Loading.hidden = false;
		try {
			Loading.start(c, c.getScaledWindowWidth(), c.getScaledWindowHeight(), Loading.hiddenProgress, Loading.hiddenDone);
		} catch (RuntimeException e) {
			Loading.fail(e);
		}
	}
}
