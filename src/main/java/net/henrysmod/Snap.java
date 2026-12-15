package net.henrysmod;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Gespeichertes Inventar ("Foto"). layout: "player" oder "grid". */
public class Snap {
	public String name = "Inventar";
	public String layout = "player";
	public int cols = 9;
	public List<String> ids = new ArrayList<>();
	public List<Integer> counts = new ArrayList<>();

	public static Snap fromPlayer(PlayerInventory inv, String name) {
		Snap s = new Snap();
		s.name = name;
		for (int i = 0; i < 41 && i < inv.size(); i++) s.add(inv.getStack(i));
		return s;
	}

	public static Snap fromSlots(List<Slot> slots, String name) {
		Snap s = new Snap();
		s.name = name;
		s.layout = "grid";
		for (Slot sl : slots) s.add(sl.getStack());
		return s;
	}

	private void add(ItemStack st) {
		ids.add(st.isEmpty() ? "" : Registries.ITEM.getId(st.getItem()).toString());
		counts.add(st.isEmpty() ? 0 : st.getCount());
	}

	public ItemStack stack(int i) {
		if (i < 0 || i >= ids.size()) return ItemStack.EMPTY;
		String id = ids.get(i);
		if (id == null || id.isEmpty()) return ItemStack.EMPTY;
		Item it = Registries.ITEM.get(Identifier.of(id));
		return new ItemStack(it, Math.max(1, counts.get(i)));
	}
}
