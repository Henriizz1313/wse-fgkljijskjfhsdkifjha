package net.henrysmod.mixin;

import net.minecraft.client.sound.Source;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** OpenAL lässt eine Quelle sonst höchstens mit 1 spielen; nur für verstärkte Sounds wird die Grenze angehoben. */
@Mixin(Source.class)
public class SourceGainMixin {
	@Shadow
	@Final
	private int pointer;

	@Inject(method = "setVolume", at = @At("HEAD"))
	private void henrys$limit(float volume, CallbackInfo ci) {
		if (volume <= 1f) return;
		AL10.alSourcef(pointer, AL10.AL_MAX_GAIN, volume);
		// ältere Treiber erlauben das nicht: dann bleibt es bei 100 %, ohne Fehler im Log
		AL10.alGetError();
	}
}
