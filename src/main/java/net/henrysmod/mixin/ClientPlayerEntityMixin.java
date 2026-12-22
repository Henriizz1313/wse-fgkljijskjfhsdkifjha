package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.DropLock;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerEntity.class)
public class ClientPlayerEntityMixin {
	/** Q-Taste: gesperrte Items im Hotbar-Slot nicht droppen. */
	@Inject(method = "dropSelectedItem", at = @At("HEAD"), cancellable = true)
	private void henrys$noDrop(boolean entireStack, CallbackInfoReturnable<Boolean> cir) {
		ClientPlayerEntity self = (ClientPlayerEntity) (Object) this;
		if (Config.isLocked(self.getMainHandStack())) {
			DropLock.blocked(self.getMainHandStack());
			cir.setReturnValue(false);
		}
	}
}
