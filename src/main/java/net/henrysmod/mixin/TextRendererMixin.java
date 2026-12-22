package net.henrysmod.mixin;

import net.henrysmod.Fonts;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.TextVisitFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Schriftart-Modul: jedes Wort bekommt ganz die eigene oder ganz die Minecraft-Schrift; Spielernamen bleiben original. */
@Mixin(TextRenderer.class)
public abstract class TextRendererMixin {
	@Shadow
	public abstract TextRenderer.GlyphDrawable prepare(OrderedText text, float x, float y, int color, boolean shadow, boolean trackEmpty, int backgroundColor);

	@Shadow
	public abstract boolean isRightToLeft();

	@Shadow
	public abstract String mirror(String text);

	@ModifyVariable(method = "prepare(Lnet/minecraft/text/OrderedText;FFIZZI)Lnet/minecraft/client/font/TextRenderer$GlyphDrawable;", at = @At("HEAD"), argsOnly = true)
	private OrderedText henrys$words(OrderedText text) {
		return Fonts.active() ? Fonts.words(text) : text;
	}

	@Inject(method = "prepare(Ljava/lang/String;FFIZI)Lnet/minecraft/client/font/TextRenderer$GlyphDrawable;", at = @At("HEAD"), cancellable = true)
	private void henrys$string(String text, float x, float y, int color, boolean shadow, int backgroundColor, CallbackInfoReturnable<TextRenderer.GlyphDrawable> cir) {
		if (!Fonts.active()) return;
		String t = isRightToLeft() ? mirror(text) : text;
		cir.setReturnValue(prepare(v -> TextVisitFactory.visitFormatted(t, Style.EMPTY, v), x, y, color, shadow, false, backgroundColor));
	}

	@ModifyVariable(method = "getGlyphs", at = @At("HEAD"), argsOnly = true)
	private StyleSpriteSource henrys$source(StyleSpriteSource source) {
		return Fonts.redirect(source);
	}
}
