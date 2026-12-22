package net.henrysmod.mixin;

import net.henrysmod.Synth;
import net.henrysmod.SynthSound;
import net.minecraft.client.sound.SoundLoader;
import net.minecraft.client.sound.StaticSound;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Die berechneten Sounds des Sound Mixers liegen in keiner Datei: hier werden sie eingereicht. */
@Mixin(SoundLoader.class)
public class SoundLoaderMixin {
	@Shadow
	@Final
	private Map<Identifier, CompletableFuture<StaticSound>> loadedSounds;

	@Inject(method = "loadStatic(Lnet/minecraft/util/Identifier;)Ljava/util/concurrent/CompletableFuture;", at = @At("HEAD"), cancellable = true)
	private void henrys$synth(Identifier id, CallbackInfoReturnable<CompletableFuture<StaticSound>> cir) {
		if (!id.getNamespace().equals("henrysmod") || !id.getPath().startsWith(SynthSound.PATH)) return;
		String name = id.getPath().substring(SynthSound.PATH.length()).replace(".ogg", "");
		cir.setReturnValue(loadedSounds.computeIfAbsent(id, k -> CompletableFuture.supplyAsync(() -> Synth.sound(name), Util.getMainWorkerExecutor())));
	}
}
