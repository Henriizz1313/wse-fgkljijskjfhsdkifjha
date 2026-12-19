package net.henrysmod.mixin;

import net.minecraft.client.particle.ItemPickupParticle;
import net.minecraft.client.render.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemPickupParticle.class)
public interface ItemPickupParticleAccessor {
	@Accessor("ticksExisted")
	int henrysmod$ticks();

	@Accessor("renderState")
	EntityRenderState henrysmod$state();

	@Accessor("targetX")
	double henrysmod$tx();

	@Accessor("targetY")
	double henrysmod$ty();

	@Accessor("targetZ")
	double henrysmod$tz();

	@Accessor("lastTargetX")
	double henrysmod$ltx();

	@Accessor("lastTargetY")
	double henrysmod$lty();

	@Accessor("lastTargetZ")
	double henrysmod$ltz();
}
