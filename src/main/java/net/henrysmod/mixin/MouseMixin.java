package net.henrysmod.mixin;

import net.henrysmod.CreamyKeys;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Creamy Keys: auf Wunsch auch ein Ton für die Maustasten. */
@Mixin(Mouse.class)
public class MouseMixin {
	@Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
	private void henrys$button(long window, MouseInput input, int action, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (window == mc.getWindow().getHandle()) {
			// Hologramm wird getragen: links hinstellen, rechts abbrechen
			if (action == 1 && input.button() < 2 && net.henrysmod.Holo.carry && mc.currentScreen == null) {
				net.henrysmod.Holo.put(input.button() == 0);
				ci.cancel();
				return;
			}
			CreamyKeys.event(CreamyKeys.MOUSE + input.button(), action);
			net.henrysmod.Soundboard.event(CreamyKeys.MOUSE + input.button(), action, input.modifiers());
			if (action == 1 && input.button() == 2 && mc.getOverlay() == null && net.henrysmod.Holo.scrolling()) {
				net.henrysmod.HoloWeb.like();
				ci.cancel();
			}
		}
	}

	/** Holo-TV: im Scroll-Modus geht das Mausrad an die Seite, laufen und umsehen bleiben normal. */
	@Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
	private void henrys$scroll(long window, double h, double v, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (window != mc.getWindow().getHandle() || mc.getOverlay() != null) return;
		if (net.henrysmod.Holo.carry && mc.currentScreen == null) {
			net.henrysmod.Holo.reach(v);
			ci.cancel();
			return;
		}
		if (!net.henrysmod.Holo.scrolling()) return;
		net.henrysmod.Holo.wheel(v);
		ci.cancel();
	}
}
