package net.henrysmod;

import net.minecraft.text.Text;

/** Zusatzdaten am Render-Zustand eines Items (siehe ItemStackEntityRenderStateMixin). */
public final class LootInfo {
	public interface Holder {
		LootInfo henrysmod$loot();
	}

	public String id = "";
	public Text name;
	public int count = 1;
	/** 0 gewöhnlich, 1 ungewöhnlich, 2 selten, 3 episch */
	public int rank;
	/** Liegt auf dem Boden / schwimmt; landed = Alter (Ticks) bei der Landung, -1 = in der Luft. */
	public boolean water;
	public float landed = -1;
	/** Wird gerade aufgehoben: Pose der Animation, sonst null. */
	public PickupAnim.Pose pickup;
	public float pickupP;
}
