package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.entity.player.SkinTextures;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Skin-Köpfe nach Spielername – auch wenn der Spieler auf einem anderen Server-Teil oder schon offline ist. */
public final class Skins {
	private static final Map<String, SkinTextures> KNOWN = new HashMap<>();
	private static final Map<String, ProfileComponent> ASKED = new HashMap<>();

	private Skins() {
	}

	public static void clear() {
		KNOWN.clear();
		ASKED.clear();
	}

	public static SkinTextures get(String name) {
		String key = name.toLowerCase(Locale.ROOT);
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.getNetworkHandler() != null) {
			PlayerListEntry e = mc.getNetworkHandler().getCaseInsensitivePlayerInfo(name);
			if (e != null) {
				SkinTextures t = e.getSkinTextures();
				KNOWN.put(key, t);
				return t;
			}
		}
		SkinTextures k = KNOWN.get(key);
		if (k != null) return k;
		try {
			// wie bei Spielerköpfen in Minecraft: Skin zum Namen nachladen (bis dahin Standard-Skin)
			return mc.getPlayerSkinCache().get(ASKED.computeIfAbsent(key, x -> ProfileComponent.ofDynamic(name))).getTextures();
		} catch (Throwable t) {
			return net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(net.minecraft.util.Uuids.getOfflinePlayerUuid(name));
		}
	}

	public static void head(DrawContext c, String name, int x, int y, int size) {
		PlayerSkinDrawer.draw(c, get(name), x, y, size);
	}
}
