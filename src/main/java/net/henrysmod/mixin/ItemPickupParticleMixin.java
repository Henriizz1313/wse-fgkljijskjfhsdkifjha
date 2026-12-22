package net.henrysmod.mixin;

import net.henrysmod.PickupAnim;
import net.minecraft.client.particle.ItemPickupParticle;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Längere Flugzeit für die eigenen Aufheb-Animationen. */
@Mixin(ItemPickupParticle.class)
public abstract class ItemPickupParticleMixin {
	@Shadow
	protected int ticksExisted;

	@Shadow
	private void updateTargetPos() {
	}

	@Shadow
	private void updateLastTargetPos() {
	}

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void henrysmod$tick(CallbackInfo ci) {
		if (!PickupAnim.active()) return;
		ci.cancel();
		ticksExisted++;
		if (ticksExisted >= PickupAnim.life(PickupAnim.selected())) ((Particle) (Object) this).markDead();
		updateLastTargetPos();
		updateTargetPos();
		PickupAnim.Pose o = new PickupAnim.Pose();
		PickupAnim.pose((ItemPickupParticleAccessor) this, 0f, o);
		PickupAnim.trail(PickupAnim.selected(), o);
	}
}
