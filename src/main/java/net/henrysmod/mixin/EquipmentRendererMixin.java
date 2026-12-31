package net.henrysmod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.henrysmod.GlowArmor;
import net.minecraft.client.model.Model;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.client.render.command.RenderCommandQueue;
import net.minecraft.client.render.entity.equipment.EquipmentRenderer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Leuchtende Rüstung: Grundschicht mit eingefärbtem Bild und vollem Licht; Verzauberungs-Glanz und Besätze bleiben. */
@Mixin(EquipmentRenderer.class)
public class EquipmentRendererMixin {
	@Unique
	private static final String HENRYS_RENDER = "render(Lnet/minecraft/client/render/entity/equipment/EquipmentModel$LayerType;Lnet/minecraft/registry/RegistryKey;"
		+ "Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/util/math/MatrixStack;"
		+ "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/util/Identifier;II)V";

	@Unique
	private Identifier henrys$tex;

	@WrapOperation(method = HENRYS_RENDER, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/RenderLayers;armorCutoutNoCull(Lnet/minecraft/util/Identifier;)Lnet/minecraft/client/render/RenderLayer;"))
	private RenderLayer henrys$layer(Identifier tex, Operation<RenderLayer> op) {
		henrys$tex = tex;
		return op.call(tex);
	}

	@WrapOperation(method = HENRYS_RENDER, at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/client/render/command/RenderCommandQueue;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IIILnet/minecraft/client/texture/Sprite;ILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)V"))
	private void henrys$glow(RenderCommandQueue queue, Model<?> model, Object state, MatrixStack m, RenderLayer layer, int light, int overlay, int color, Sprite sprite, int outline,
							 ModelCommandRenderer.CrumblingOverlayCommand crumbling, Operation<Void> op) {
		// nur getragene Rüstung, keine Elytra
		boolean armor = henrys$tex != null && henrys$tex.getPath().contains("/humanoid");
		GlowArmor.Wear wear = armor ? GlowArmor.wearOf(state) : null;
		Identifier tex = wear == null ? null : GlowArmor.texture(henrys$tex, wear.style(), false);
		if (tex == null) {
			op.call(queue, model, state, m, layer, light, overlay, color, sprite, outline, crumbling);
			return;
		}
		op.call(queue, model, state, m, RenderLayers.armorCutoutNoCull(tex), 0xF000F0, overlay, GlowArmor.tint(wear), sprite, outline, crumbling);
		Identifier solid = GlowArmor.texture(henrys$tex, wear.style(), true);
		if (solid == null) return;
		for (int i = 0; i < 3; i++) {
			int shell = GlowArmor.shell(wear, i);
			if (shell >>> 24 < 6) return;
			float w = 1.10f + 0.12f * i, h = 1.04f + 0.045f * i;
			m.push();
			m.translate(0f, 0.5f, 0f);
			m.scale(w, h, w);
			m.translate(0f, -0.5f, 0f);
			op.call(queue, model, state, m, RenderLayers.eyes(solid), 0xF000F0, overlay, shell, null, 0, null);
			m.pop();
		}
	}
}
