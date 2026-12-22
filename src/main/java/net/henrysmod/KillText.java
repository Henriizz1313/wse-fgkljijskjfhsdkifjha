package net.henrysmod;

import java.util.Collection;
import java.util.Locale;
import java.util.regex.Pattern;

/** Liest aus Server-Nachrichten, ob der Spieler gerade jemanden besiegt hat (deutsch und englisch, mit beliebigem Prefix). */
public final class KillText {
	/** Ergebnis, wenn ein Kill gemeldet wird, der Name des Opfers aber nicht dabei steht. */
	public static final String NAMELESS = "";
	private static final int F = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
	private static final Pattern KILL = Pattern.compile("getötet|gekillt|killt\\b|tötet|besiegt|eliminiert|ermordet|erledigt|vernichtet|umgebracht|niedergestreckt|erschlagen|erschossen|gesprengt|in die luft|"
		+ "killed|slain|eliminated|murdered|defeated|destroyed|blown up|blew up|\\bshot\\b|smashed|\\bkills?\\b|\\bkill\\+|[☠⚔🗡💀✞†]", F);
	private static final Pattern PASSIVE = Pattern.compile("\\bwurde\\b|\\bwas\\b|\\bvon\\b|\\bby\\b|\\bdurch\\b|\\bstarb\\b|\\bdied\\b|gestorben|verloren|\\blost\\b|whilst|while|trying to escape|flucht vor", F);
	private static final Pattern ACTIVE = Pattern.compile("\\bhat\\b|\\bhas\\b|\\bkilled\\b|\\bslew\\b|\\beliminated\\b|\\bdefeated\\b|\\btötet\\b|\\bbesiegt\\b", F);
	private static final Pattern BY = Pattern.compile("\\bwurde\\b|\\bwas\\b|\\bbeen\\b|\\bworden\\b|\\bstarb\\b|\\bdied\\b|gestorben|verloren", F);
	private static final Pattern MINE = Pattern.compile("\\bdu hast\\b|\\bhast du\\b|\\byou( have|'ve)? (killed|slain|eliminated|defeated|murdered)|\\+ ?\\d+ ?kills?\\b|\\bkills? ?\\+ ?\\d|\\bfür (den|deinen) kill\\b|\\bfor (killing|the kill)\\b", F);
	private static final Pattern MY_DEATH = Pattern.compile("\\bdu wurdest\\b|\\bdu bist\\b|\\bhat dich\\b|\\bhaben dich\\b|\\byou were\\b|\\byou died\\b|\\bkilled you\\b|\\bdu starbst\\b|\\byou have been\\b", F);
	private static final Pattern DIED = Pattern.compile("gestorben|\\bstarb\\b|\\bdied\\b|\\bist tot\\b|\\bdeath\\b", F);

	private KillText() {
	}

	/** Stelle des Namens als ganzes Wort, sonst -1. */
	static int find(String text, String name) {
		if (name == null || name.length() < 2) return -1;
		String t = text.toLowerCase(Locale.ROOT), n = name.toLowerCase(Locale.ROOT);
		for (int i = t.indexOf(n); i >= 0; i = t.indexOf(n, i + 1)) {
			int e = i + n.length();
			if ((i == 0 || !word(t.charAt(i - 1))) && (e == t.length() || !word(t.charAt(e)))) return i;
		}
		return -1;
	}

	private static boolean word(char c) {
		return c == '_' || Character.isLetterOrDigit(c);
	}

	/** Chat eines Spielers ("Steve: ...", "<Steve> ...", "[VIP] Steve » ...")? So kann niemand den Effekt mit einem Satz auslösen. */
	private static boolean chat(String t, String me, Collection<String> victims, Collection<String> others) {
		int cut = -1;
		for (int i = 0; i < t.length() && cut < 0; i++) {
			char c = t.charAt(i);
			if (c == ':' || c == '»' || c == '>' && t.startsWith("<")) cut = i;
		}
		if (cut <= 0) return false;
		String head = t.substring(0, cut);
		if (find(head, me) >= 0) return true;
		for (String s : victims) if (find(head, s) >= 0) return true;
		for (String s : others) if (find(head, s) >= 0) return true;
		return false;
	}

	/**
	 * @param victims Spieler, die du gerade getroffen hast
	 * @param others  alle anderen Spieler auf dem Server
	 * @param title   kam als Titel oder über der Hotbar (nur für dich sichtbar)
	 * @return Name des Opfers, {@link #NAMELESS} oder null (kein Kill von dir)
	 */
	public static String victim(String raw, String me, Collection<String> victims, Collection<String> others, boolean title) {
		String t = raw.replaceAll("§.", "").trim();
		if (t.isEmpty() || t.length() > 240 || MY_DEATH.matcher(t).find()) return null;
		if (!title && chat(t, me, victims, others)) return null;
		boolean kill = KILL.matcher(t).find(), mine = MINE.matcher(t).find(), died = DIED.matcher(t).find();
		int own = find(t, me);
		for (String v : victims) {
			int at = find(t, v);
			if (at < 0) continue;
			if (own >= 0) {
				if (!kill && !died) return null;
				// "A wurde von B getötet": erst das Opfer. "B hat A getötet" und "B ⚔ A": erst der Sieger.
				boolean passive = BY.matcher(t).find() || !ACTIVE.matcher(t).find() && PASSIVE.matcher(t).find();
				return passive == at < own ? v : null;
			}
			for (String o : others) if (find(t, o) >= 0) return null;
			if (kill && (mine || title)) return v;
			// "A ist gestorben" ohne Sieger
			return died ? v : null;
		}
		return mine && kill && own < 0 ? NAMELESS : null;
	}
}
