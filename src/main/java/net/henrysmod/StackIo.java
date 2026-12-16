package net.henrysmod;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;

/** Speichert komplette ItemStacks (mit Texturen-Modell, Verzauberungen, Namen) als JSON. */
public final class StackIo {
	private static DynamicOps<JsonElement> ops() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return null;
		return mc.world.getRegistryManager().getOps(JsonOps.INSTANCE);
	}

	public static String encode(ItemStack st) {
		try {
			DynamicOps<JsonElement> o = ops();
			if (o == null || st == null || st.isEmpty()) return "";
			return ItemStack.CODEC.encodeStart(o, st).result().map(JsonElement::toString).orElse("");
		} catch (Throwable t) {
			return "";
		}
	}

	public static ItemStack decode(String json) {
		try {
			DynamicOps<JsonElement> o = ops();
			if (o == null || json == null || json.isEmpty()) return ItemStack.EMPTY;
			return ItemStack.CODEC.parse(o, JsonParser.parseString(json)).result().orElse(ItemStack.EMPTY);
		} catch (Throwable t) {
			return ItemStack.EMPTY;
		}
	}
}
