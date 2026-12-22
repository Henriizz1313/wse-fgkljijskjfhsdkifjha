package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Rückmeldung, wenn Drop Protection ein Wegwerfen verhindert hat. */
public final class DropLock {
	private DropLock() {
	}

	public static void blocked(ItemStack st) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!Config.get().lockHint || mc.player == null) return;
		mc.player.sendMessage(Text.literal("Drop Protection: ").formatted(Formatting.RED).append(st.getName().copy().formatted(Formatting.WHITE))
			.append(Text.literal(" ist gesperrt").formatted(Formatting.GRAY)), true);
	}
}
