package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.DropLock;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {
	/** Im Inventar und in Kisten: Q auf einem gesperrten Item und Wegwerfen per Klick außerhalb blockieren. Umlagern bleibt erlaubt. */
	@Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
	private void henrys$noDrop(int syncId, int slotId, int button, SlotActionType actionType,
							   PlayerEntity player, CallbackInfo ci) {
		ScreenHandler handler = player.currentScreenHandler;
		ItemStack st = ItemStack.EMPTY;
		if (actionType == SlotActionType.THROW && slotId >= 0 && slotId < handler.slots.size()) st = handler.slots.get(slotId).getStack();
		else if (slotId == -999 && (actionType == SlotActionType.PICKUP || actionType == SlotActionType.THROW)) st = handler.getCursorStack();
		if (!Config.isLocked(st)) return;
		DropLock.blocked(st);
		ci.cancel();
	}
}
