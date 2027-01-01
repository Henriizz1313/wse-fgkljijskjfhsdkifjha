package net.henrysmod.mixin;

import net.henrysmod.NameIcon;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Viele Server zeigen Namen als schwebenden Text statt als Namensschild: auch dort das Icon rechts neben den Namen setzen. */
@Mixin(targets = "net.minecraft.client.render.entity.DisplayEntityRenderer$TextDisplayEntityRenderer")
public class TextDisplayMixin {
	@ModifyVariable(method = "getLines", at = @At("HEAD"), argsOnly = true)
	private Text henrys$icon(Text text) {
		Text t = NameIcon.tag(text);
		return t != null && net.henrysmod.Fonts.active() && net.henrysmod.Fonts.hasName(t.getString()) ? net.henrysmod.Fonts.name(t) : t;
	}
}
