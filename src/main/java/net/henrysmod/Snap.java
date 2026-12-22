package net.henrysmod;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gespeichertes Inventar ("Foto"). layout: "player" oder "grid". */
public class Snap {
	public String name = "Inventar";
	public String layout = "player";
	public int cols = 9;
	/** Zeitpunkt des Speicherns (0 = unbekannt). */
	public long time;
	public List<String> ids = new ArrayList<>();
	public List<Integer> counts = new ArrayList<>();
	/** Kompletter Stack als JSON (damit Totems, Verzauberungen und eigene Modelle richtig angezeigt werden). */
	public List<String> json = new ArrayList<>();

	private transient List<ItemStack> live;
	private transient Map<Integer, ItemStack> decoded;

	public static Snap fromPlayer(PlayerInventory inv, String name) {
		Snap s = new Snap();
		s.name = name;
		s.time = System.currentTimeMillis();
		s.live = new ArrayList<>();
		for (int i = 0; i < 41 && i < inv.size(); i++) s.add(inv.getStack(i));
		return s;
	}

	public static Snap fromSlots(List<Slot> slots, String name) {
		Snap s = new Snap();
		s.name = name;
		s.layout = "grid";
		s.live = new ArrayList<>();
		for (Slot sl : slots) s.add(sl.getStack());
		return s;
	}

	/** Auf diesem Server sind Totems als Seeherz markiert: immer als normales Totem anzeigen. */
	public static ItemStack fix(ItemStack st) {
		if (st != null && !st.isEmpty() && st.getItem() == Items.HEART_OF_THE_SEA) return new ItemStack(Items.TOTEM_OF_UNDYING, st.getCount());
		return st;
	}

	private void add(ItemStack st) {
		st = fix(st);
		ids.add(st.isEmpty() ? "" : Registries.ITEM.getId(st.getItem()).toString());
		counts.add(st.isEmpty() ? 0 : st.getCount());
		json.add(StackIo.encode(st));
		if (live != null) live.add(st.copy());
	}

	public ItemStack stack(int i) {
		if (i < 0 || i >= ids.size()) return ItemStack.EMPTY;
		if (live != null && i < live.size()) return live.get(i);
		if (decoded == null) decoded = new HashMap<>();
		ItemStack c = decoded.get(i);
		if (c != null) return c;
		ItemStack res = ItemStack.EMPTY;
		String id = ids.get(i);
		if ("minecraft:heart_of_the_sea".equals(id)) {
			res = new ItemStack(Items.TOTEM_OF_UNDYING, Math.max(1, counts.get(i)));
			decoded.put(i, res);
			return res;
		}
		if (id != null && !id.isEmpty()) {
			if (json != null && i < json.size()) res = StackIo.decode(json.get(i));
			if (res.isEmpty()) {
				Item it = Registries.ITEM.get(Identifier.of(id));
				res = new ItemStack(it, Math.max(1, counts.get(i)));
			}
		}
		res = fix(res);
		decoded.put(i, res);
		return res;
	}
}
