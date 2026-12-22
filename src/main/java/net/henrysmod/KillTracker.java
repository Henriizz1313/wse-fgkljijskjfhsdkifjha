package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Util;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Erkennt Kills auf jedem Server. Viele Server lassen Spieler nicht wirklich sterben, sondern teleportieren sie oder setzen sie auf
 * Zuschauer. Darum werden mehrere Zeichen ausgewertet: Tod, Zuschauermodus, Verschwinden, volle Leben an anderer Stelle,
 * Nachrichten (Chat, Titel, über der Hotbar) und der Kill-Zähler am Rand. Jeder Kill zählt trotzdem nur einmal.
 */
public final class KillTracker {
	private static final class Victim {
		PlayerEntity e;
		String name;
		/** Letzter Schaden von mir / von einem anderen Spieler. */
		long mine, other;
		double x, y, z;
		float height, health = 1f;
		boolean spectator;
	}

	private static final Map<UUID, Victim> VICTIMS = new HashMap<>();
	private static final Map<UUID, Long> DONE = new HashMap<>();
	private static final Pattern COUNT = Pattern.compile("\\bkills?\\b\\D{0,12}?(\\d[\\d.,]*)", Pattern.CASE_INSENSITIVE);
	private static ClientWorld world;
	private static long boomMs = -100000, lastKill = -100000;
	private static Vec3d boom = Vec3d.ZERO, self = Vec3d.ZERO;
	private static long kills = -1;
	/** Erkannte Kills, die der Zähler am Rand noch nicht mitgezählt hat. */
	private static int uncounted;
	private static int ticks;

	private KillTracker() {
	}

	private static boolean active() {
		return Config.on("effects") || Config.on("sound");
	}

	/** Du hast etwas geschlagen: Spieler merken, bei einem Crystal die Explosion. */
	public static void attacked(Entity e) {
		if (!active()) return;
		if (e instanceof PlayerEntity p) mark(p);
		else if (e instanceof EndCrystalEntity) exploded(e.getEntityPos());
	}

	/** Du hast eine Explosion ausgelöst (Crystal, Anker, Bett). */
	public static void exploded(Vec3d at) {
		boom = at;
		boomMs = Util.getMeasuringTimeMs();
	}

	private static void mark(PlayerEntity p) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (p == mc.player) return;
		long now = Util.getMeasuringTimeMs();
		if (now - DONE.getOrDefault(p.getUuid(), -100000L) < 1500) return;
		Victim v = VICTIMS.computeIfAbsent(p.getUuid(), k -> new Victim());
		if (v.e != p) {
			v.e = p;
			v.name = p.getGameProfile().name();
			remember(v);
		}
		v.mine = now;
		v.spectator = spectator(mc, p.getUuid());
	}

	private static void remember(Victim v) {
		v.x = v.e.getX();
		v.y = v.e.getY();
		v.z = v.e.getZ();
		v.height = v.e.getHeight();
		v.health = v.e.getHealth() / Math.max(1f, v.e.getMaxHealth());
	}

	/** Schaden-Meldung vom Server: sie sagt, wer den Schaden verursacht hat (auch bei Crystals, Pfeilen und Mace). */
	public static void damage(EntityDamageS2CPacket p) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!active() || mc.world == null || mc.player == null) return;
		if (!(mc.world.getEntityById(p.entityId()) instanceof PlayerEntity e) || e == mc.player) return;
		Entity cause = mc.world.getEntityById(p.sourceCauseId());
		if (cause == mc.player || p.sourceCauseId() == mc.player.getId()) mark(e);
		else if (cause instanceof PlayerEntity) {
			Victim v = VICTIMS.get(e.getUuid());
			if (v != null) v.other = Util.getMeasuringTimeMs();
		} else if (nearBoom(e) && p.sourceType().isIn(DamageTypeTags.IS_EXPLOSION)) mark(e);
	}

	private static boolean nearBoom(PlayerEntity e) {
		return Util.getMeasuringTimeMs() - boomMs < 700 && e.squaredDistanceTo(boom) < 13 * 13;
	}

	/** Todes-Meldung des Servers für einen Spieler (kommt manchmal, ohne dass das Leben auf 0 fällt). */
	public static void died(Entity e) {
		Victim v = e == null ? null : VICTIMS.get(e.getUuid());
		if (v != null && v.e == e) death(v);
	}

	private static boolean spectator(MinecraftClient mc, UUID id) {
		PlayerListEntry t = mc.getNetworkHandler() == null ? null : mc.getNetworkHandler().getPlayerListEntry(id);
		return t != null && t.getGameMode() == GameMode.SPECTATOR;
	}

	/** Der Spieler ist sicher tot. Zählt für dich, wenn dein Schaden der letzte war. */
	private static void death(Victim v) {
		long now = Util.getMeasuringTimeMs();
		if (now - v.mine < 10000 && !(v.other > v.mine && now - v.mine > 1500)) fire(v);
		else VICTIMS.values().remove(v);
	}

	public static void tick(MinecraftClient mc) {
		if (mc.world != world || mc.player == null) {
			world = mc.world;
			VICTIMS.clear();
			kills = -1;
			if (mc.player == null) return;
		}
		if (!active()) return;
		long now = Util.getMeasuringTimeMs();
		// ohne Schaden-Meldung (ältere Server): wer nach deiner Explosion rot blinkt, wurde von dir getroffen
		if (now - boomMs < 700)
			for (PlayerEntity p : mc.world.getPlayers()) if (p != mc.player && p.hurtTime > 7 && nearBoom(p) && !VICTIMS.containsKey(p.getUuid())) mark(p);
		// wurdest du selbst teleportiert, sagt das Verschwinden der anderen nichts aus
		boolean moved = mc.player.getEntityPos().squaredDistanceTo(self) > 12 * 12;
		self = mc.player.getEntityPos();
		for (Victim v : new ArrayList<>(VICTIMS.values())) {
			PlayerEntity e = v.e;
			long ago = now - v.mine;
			if (ago > 15000) {
				VICTIMS.values().remove(v);
				continue;
			}
			if (e.isDead() || e.getHealth() <= 0f || e.isInPose(EntityPose.DYING)) {
				death(v);
				continue;
			}
			boolean listed = mc.getNetworkHandler() != null && mc.getNetworkHandler().getPlayerListEntry(e.getUuid()) != null;
			if (!v.spectator && ago < 4000 && spectator(mc, e.getUuid())) {
				death(v);
				continue;
			}
			if (e.isRemoved()) {
				// weg, aber noch auf dem Server: Server hat ihn nach dem Tod versetzt (nur mit wenig Leben, sonst auf eine Nachricht warten)
				if (!moved && listed && ago < 1500 && v.health <= 0.5f && self.squaredDistanceTo(v.x, v.y, v.z) < 24 * 24) {
					death(v);
					continue;
				}
				PlayerEntity again = mc.world.getPlayerByUuid(e.getUuid());
				if (again != null) v.e = again;
				else continue;
			} else if (e.squaredDistanceTo(v.x, v.y, v.z) > 16 * 16 && ago < 2500 && v.health <= 0.6f && e.getHealth() >= e.getMaxHealth() * 0.9f) {
				// in einem Augenblick weit weg und wieder voll geheilt: so sieht ein abgefangener Tod aus
				death(v);
				continue;
			}
			remember(v);
		}
		if (++ticks % 4 == 0) sidebar(mc, now);
	}

	/** Kill-Zähler am rechten Rand: geht er kurz nach deinem Treffer um eins hoch, war es dein Kill. */
	private static void sidebar(MinecraftClient mc, long now) {
		Scoreboard sb = mc.world.getScoreboard();
		ScoreboardObjective o = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
		if (o == null) return;
		long found = -1;
		for (ScoreboardEntry en : sb.getScoreboardEntries(o)) {
			String line = Team.decorateName(sb.getScoreHolderTeam(en.owner()), en.name()).getString().replaceAll("§.", "");
			Matcher m = COUNT.matcher(line);
			try {
				if (m.find()) found = Long.parseLong(m.group(1).replaceAll("[.,]", ""));
				else if (line.trim().matches("(?i)[^a-z]*kills?[^a-z0-9]*")) found = en.value();
			} catch (NumberFormatException ignored) {
			}
			if (found >= 0) break;
		}
		if (found < 0) return;
		if (kills < 0) uncounted = 0;
		if (kills >= 0 && found == kills + 1) {
			// den Kill schon anders erkannt? Dann gehört der Zähler dazu
			if (uncounted > 0 && now - lastKill < 4000) uncounted--;
			else {
				uncounted = 0;
				latest(now, 8000);
				uncounted = 0;
			}
		}
		kills = found;
	}

	private static void nameless(long now, long max) {
		if (now - lastKill >= 4000) latest(now, max);
	}

	private static void latest(long now, long max) {
		Victim best = null;
		for (Victim v : VICTIMS.values()) if (now - v.mine < max && (best == null || v.mine > best.mine)) best = v;
		if (best != null) fire(best);
	}

	/** Nachricht vom Server; title = als Titel oder über der Hotbar. */
	public static void message(Text text, boolean title) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (VICTIMS.isEmpty() || mc.player == null || !active()) return;
		long now = Util.getMeasuringTimeMs();
		String me = mc.player.getGameProfile().name();
		// normale Todesnachricht von Minecraft: Opfer und Sieger stehen fest an ihrer Stelle, egal in welcher Sprache
		if (text.getContent() instanceof TranslatableTextContent t && t.getKey().startsWith("death.")) {
			Object[] a = t.getArgs();
			if (a.length < 1) return;
			Victim v = byName(str(a[0]));
			if (v == null) return;
			if (a.length > 1 && KillText.find(str(a[1]), me) >= 0) fire(v);
			else if (a.length < 2) death(v);
			else VICTIMS.values().remove(v);
			return;
		}
		Map<String, Victim> names = new HashMap<>();
		for (Victim v : VICTIMS.values()) names.put(v.name, v);
		List<String> others = new ArrayList<>();
		if (mc.getNetworkHandler() != null) for (PlayerListEntry p : mc.getNetworkHandler().getPlayerList()) {
			String n = p.getProfile().name();
			if (!n.equals(me) && !names.containsKey(n)) others.add(n);
		}
		String who = KillText.victim(text.getString(), me, names.keySet(), others, title);
		if (who == null) return;
		if (who.equals(KillText.NAMELESS)) nameless(now, 5000);
		else fire(names.get(who));
	}

	private static String str(Object o) {
		return o instanceof Text t ? t.getString() : String.valueOf(o);
	}

	private static Victim byName(String s) {
		for (Victim v : VICTIMS.values()) if (KillText.find(s, v.name) >= 0) return v;
		return null;
	}

	/** Zum Testen: so oft wurde der Kill-Effekt ausgelöst. */
	public static int fired;

	private static void fire(Victim v) {
		long now = Util.getMeasuringTimeMs();
		for (Iterator<Long> it = DONE.values().iterator(); it.hasNext(); ) if (now - it.next() > 10000) it.remove();
		VICTIMS.values().remove(v);
		if (now - DONE.getOrDefault(v.e.getUuid(), -100000L) < 1500) return;
		DONE.put(v.e.getUuid(), now);
		lastKill = now;
		fired++;
		if (kills >= 0) uncounted++;
		if (Config.on("effects")) HitFx.spawnAt(Config.get().fxKill, v.x, v.y, v.z, v.height, 1.35f);
		SoundMixer.playEvent("kill");
	}
}
