package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Wodurch ist ein Totem ausgelöst worden? Der Server schickt den Schaden mit Ursache direkt vor dem Pop, den Mace-Sound direkt
 * danach. Trifft ein Schlag kurz nach einem anderen, fehlt die Schaden-Meldung; dann zählen Mace-Sound und verschwundener Crystal.
 */
public final class PopCause {
	public static final int CRYSTAL = 0, SWORD = 1, MACE = 2, OTHER = 3;
	/** So lange gehören Meldungen zum selben Treffer. */
	private static final long SAME = 60, WAIT = 70;

	private record Hit(int cause, long ms) {
	}

	private record Spot(Vec3d at, long ms) {
	}

	private record Pop(Entity e, long ms) {
	}

	private static final Map<Integer, Hit> HITS = new HashMap<>();
	/** Crystals nach Nummer: der Schaden kommt oft erst an, wenn der Crystal schon weg ist. ms = 0, solange er steht. */
	private static final Map<Integer, Spot> CRYSTALS = new HashMap<>();
	private static final List<Pop> POPS = new ArrayList<>();
	private static Spot smash = new Spot(Vec3d.ZERO, -100000);
	private static ClientWorld world;

	private PopCause() {
	}

	public static void loaded(Entity e) {
		if (e instanceof EndCrystalEntity) CRYSTALS.put(e.getId(), new Spot(e.getEntityPos(), 0));
	}

	public static void unloaded(Entity e) {
		if (e instanceof EndCrystalEntity) CRYSTALS.put(e.getId(), new Spot(e.getEntityPos(), Util.getMeasuringTimeMs()));
	}

	public static void damage(EntityDamageS2CPacket p) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;
		Entity e = mc.world.getEntityById(p.entityId());
		if (e == null) return;
		var type = p.sourceType();
		int cause = OTHER;
		if (type.matchesKey(DamageTypes.MACE_SMASH)) cause = MACE;
		else if (type.matchesKey(DamageTypes.PLAYER_ATTACK) || type.matchesKey(DamageTypes.SPEAR)) cause = SWORD;
		else if (type.isIn(DamageTypeTags.IS_EXPLOSION) && !type.matchesKey(DamageTypes.BAD_RESPAWN_POINT)
			&& (CRYSTALS.containsKey(p.sourceDirectId()) || mc.world.getEntityById(p.sourceDirectId()) == null && crystalGone(e, 0))) cause = CRYSTAL;
		HITS.put(p.entityId(), new Hit(cause, Util.getMeasuringTimeMs()));
		if (cause == SWORD && p.sourceCauseId() == mc.player.getId()) HenrysMod.plainHit(e);
	}

	public static void sound(PlaySoundS2CPacket p) {
		if (!SoundMixer.smash(p.getSound().value().id())) return;
		smash = new Spot(new Vec3d(p.getX(), p.getY(), p.getZ()), Util.getMeasuringTimeMs());
		HenrysMod.smashed(smash.at);
	}

	public static void pop(Entity e) {
		if (e == null || !Config.on("effects")) return;
		long now = Util.getMeasuringTimeMs();
		Hit h = HITS.get(e.getId());
		// Mace und Crystal stehen sofort fest, sonst noch kurz auf den Mace-Sound warten
		if (h != null && now - h.ms < SAME && (h.cause == MACE || h.cause == CRYSTAL)) show(e, h.cause);
		else POPS.add(new Pop(e, now));
	}

	/** Ist ganz in der Nähe eben ein Crystal verschwunden (nach dem Zeitpunkt after)? */
	private static boolean crystalGone(Entity e, long after) {
		long now = Util.getMeasuringTimeMs();
		for (Spot s : CRYSTALS.values()) if (s.ms > after && now - s.ms < 200 && e.squaredDistanceTo(s.at) < 12 * 12) return true;
		return false;
	}

	private static int find(Pop p) {
		if (Math.abs(smash.ms - p.ms) < WAIT + 60 && p.e.squaredDistanceTo(smash.at) < 7 * 7) return MACE;
		Hit h = HITS.get(p.e.getId());
		if (h != null && Math.abs(p.ms - h.ms) < SAME) return h.cause;
		return crystalGone(p.e, 0) ? CRYSTAL : OTHER;
	}

	private static void show(Entity e, int cause) {
		HitFx.spawn(Config.get().totemFx(cause), e, 1.15f);
	}

	public static void tick(MinecraftClient mc) {
		if (mc.world != world) {
			world = mc.world;
			HITS.clear();
			POPS.clear();
			// Crystals der neuen Welt können schon gemeldet sein
			CRYSTALS.keySet().removeIf(id -> world == null || !(world.getEntityById(id) instanceof EndCrystalEntity));
		}
		if (world == null) return;
		long now = Util.getMeasuringTimeMs();
		for (Iterator<Pop> it = POPS.iterator(); it.hasNext(); ) {
			Pop p = it.next();
			if (now - p.ms < WAIT) continue;
			it.remove();
			show(p.e, find(p));
		}
		HITS.values().removeIf(h -> now - h.ms > 1000);
		CRYSTALS.values().removeIf(s -> s.ms != 0 && now - s.ms > 2000);
	}
}
