package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.SoundMixer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.AbstractSoundInstance;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSoundInstance.class)
public class AbstractSoundInstanceMixin {
	@Shadow
	protected Identifier id;
	@Shadow
	protected double x, y, z;

	/** Schaltet Vanilla-Sounds stumm, wenn im Sound Mixer ein eigener Sound gewählt ist, und den eigenen Totem-Pop auf Wunsch. */
	@Inject(method = "getVolume", at = @At("RETURN"), cancellable = true)
	private void henrys$mute(CallbackInfoReturnable<Float> cir) {
		if (SoundMixer.isMine(this)) return;
		if (henrys$ownTotem()) cir.setReturnValue(0f);
		else if (SoundMixer.muted(id)) {
			SoundMixer.onGenericMuted(this, id);
			cir.setReturnValue(0f);
		} else if (SoundMixer.plainClick(id)) cir.setReturnValue(cir.getReturnValueF() * SoundMixer.volume("mcclick"));
	}

	/** Tonhöhe des normalen Minecraft-Klicks. */
	@Inject(method = "getPitch", at = @At("RETURN"), cancellable = true)
	private void henrys$pitch(CallbackInfoReturnable<Float> cir) {
		if (!SoundMixer.isMine(this) && SoundMixer.plainClick(id)) cir.setReturnValue(cir.getReturnValueF() * SoundMixer.pitch("mcclick"));
	}

	@Unique
	private boolean henrys$ownTotem() {
		if (id == null || !id.getPath().equals("item.totem.use") || !Config.on("totem") || !Config.get().totemSilent) return false;
		var p = MinecraftClient.getInstance().player;
		return p != null && p.squaredDistanceTo(x, y, z) < 0.25;
	}
}
