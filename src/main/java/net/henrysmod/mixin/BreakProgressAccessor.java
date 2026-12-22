package net.henrysmod.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Genauer Abbau-Fortschritt (0..1) des Blocks, den du gerade abbaust. */
@Mixin(ClientPlayerInteractionManager.class)
public interface BreakProgressAccessor {
	@Accessor("currentBreakingProgress")
	float henrys$progress();
}
