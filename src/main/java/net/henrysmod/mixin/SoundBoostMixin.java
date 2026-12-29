package net.henrysmod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.henrysmod.Soundboard;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Soundboard über 100 %: Minecraft begrenzt jeden Sound auf 1, die Verstärkung kommt deshalb erst danach. */
@Mixin(SoundSystem.class)
public class SoundBoostMixin {
	@ModifyExpressionValue(method = "play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sound/SoundSystem;getAdjustedVolume(FLnet/minecraft/sound/SoundCategory;)F"))
	private float henrys$start(float v, @Local(argsOnly = true) SoundInstance sound) {
		return v * Soundboard.boost(sound);
	}

	/** Wenn während des Abspielens an den Reglern gedreht wird. */
	@ModifyReturnValue(method = "getAdjustedVolume(Lnet/minecraft/client/sound/SoundInstance;)F", at = @At("RETURN"))
	private float henrys$change(float v, SoundInstance sound) {
		return v * Soundboard.boost(sound);
	}
}
