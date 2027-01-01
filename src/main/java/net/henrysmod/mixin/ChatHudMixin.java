package net.henrysmod.mixin;

import net.henrysmod.NameIcon;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChatHud.class)
public class ChatHudMixin {
	/** Icon in Chat-Nachrichten rechts neben den Namen setzen. */
	@ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
		at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Text henrys$nameIcon(Text message) {
		return NameIcon.decorate(message);
	}
}
