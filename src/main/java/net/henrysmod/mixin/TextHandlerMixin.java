package net.henrysmod.mixin;

import net.henrysmod.Fonts;
import net.minecraft.client.font.TextHandler;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Style;
import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Schriftart-Modul: Breite mit derselben Wort-Entscheidung messen wie beim Zeichnen. */
@Mixin(TextHandler.class)
public abstract class TextHandlerMixin {
	@Shadow
	@Final
	TextHandler.WidthRetriever widthRetriever;

	@Unique
	private float henrys$sum(OrderedText t) {
		float[] w = {0};
		Fonts.words(t).accept((i, st, cp) -> {
			w[0] += widthRetriever.getWidth(cp, st);
			return true;
		});
		return w[0];
	}

	@Inject(method = "getWidth(Ljava/lang/String;)F", at = @At("HEAD"), cancellable = true)
	private void henrys$string(String text, CallbackInfoReturnable<Float> cir) {
		if (text != null && Fonts.active()) cir.setReturnValue(henrys$sum(v -> TextVisitFactory.visitFormatted(text, Style.EMPTY, v)));
	}

	@Inject(method = "getWidth(Lnet/minecraft/text/StringVisitable;)F", at = @At("HEAD"), cancellable = true)
	private void henrys$text(StringVisitable text, CallbackInfoReturnable<Float> cir) {
		if (Fonts.active()) cir.setReturnValue(henrys$sum(v -> TextVisitFactory.visitFormatted(text, Style.EMPTY, v)));
	}

	@Inject(method = "getWidth(Lnet/minecraft/text/OrderedText;)F", at = @At("HEAD"), cancellable = true)
	private void henrys$ordered(OrderedText text, CallbackInfoReturnable<Float> cir) {
		if (Fonts.active()) cir.setReturnValue(henrys$sum(text));
	}
}
