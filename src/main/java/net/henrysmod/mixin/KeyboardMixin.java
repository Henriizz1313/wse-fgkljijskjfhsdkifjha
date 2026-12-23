package net.henrysmod.mixin;

import net.henrysmod.CreamyKeys;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Creamy Keys: Ton bei jedem Tastendruck. Es wird nichts gespeichert, nur der Sound abgespielt. */
@Mixin(Keyboard.class)
public class KeyboardMixin {
	@Inject(method = "onKey", at = @At("HEAD"))
	private void henrys$key(long window, int action, KeyInput input, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (window == mc.getWindow().getHandle()) {
			CreamyKeys.event(input.key(), action);
			net.henrysmod.Soundboard.event(input.key(), action, input.modifiers());
		}
	}
}
