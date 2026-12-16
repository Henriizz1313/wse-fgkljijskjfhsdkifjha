package net.henrysmod.mixin;

import net.henrysmod.SoundMixer;
import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSoundInstance.class)
public class AbstractSoundInstanceMixin {
	@Shadow
	protected Identifier id;

	/** Schaltet Vanilla-Sounds stumm, wenn im Sound Mixer ein eigener Sound gewählt ist. */
	@Inject(method = "getVolume", at = @At("RETURN"), cancellable = true)
	private void henrys$mute(CallbackInfoReturnable<Float> cir) {
		if (!SoundMixer.isMine(this) && SoundMixer.muted(id)) {
			SoundMixer.onGenericMuted(this, id);
			cir.setReturnValue(0f);
		}
	}
}
