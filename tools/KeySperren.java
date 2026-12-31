import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.*;

/**
 * Deaktiviert Keys und gibt sie wieder frei (im Ordner HenrysMod, danach sperren.json pushen; tools/sperren.sh macht beides).
 * java tools/KeySperren.java sperren Name   alle bisherigen Keys von diesem Namen deaktivieren
 * java tools/KeySperren.java frei Name      wieder freigeben
 * java tools/KeySperren.java liste          zeigen, wer gesperrt ist
 * Die Namen stehen nur in keys/gesperrt.txt (nie im Repo), in sperren.json stehen nur Prüfsummen.
 */
public class KeySperren {
	public static void main(String[] a) throws Exception {
		Path names = Path.of("keys", "gesperrt.txt"), out = Path.of("sperren.json");
		TreeMap<String, String> on = new TreeMap<>(); // Prüfsumme -> Name
		if (Files.exists(names)) for (String l : Files.readAllLines(names)) if (!l.isBlank()) on.put(l.split(" ")[0], l.split(" ")[1]);
		if (a[0].equals("liste")) {
			System.out.println(on.isEmpty() ? "Niemand ist gesperrt" : String.join("\n", new TreeSet<>(on.values())));
			return;
		}
		if (a[0].equals("sperren") || a[0].equals("frei")) {
			int n = 0;
			for (String l : Files.readAllLines(Path.of("keys", "keys.txt"))) {
				String[] p = l.strip().split("\\s+");
				if (p.length < 4 || !p[2].equalsIgnoreCase(a[1])) continue;
				String m = mark(p[2], p[3]);
				if (a[0].equals("sperren") ? on.put(m, p[2]) == null : on.remove(m) != null) n++;
			}
			if (n == 0) {
				System.out.println("Nichts zu tun: kein passender Key fuer " + a[1]);
				System.exit(1);
			}
			System.out.println(n + (a[0].equals("sperren") ? " Key(s) deaktiviert: " : " Key(s) wieder frei: ") + a[1]);
		} else if (!a[0].equals("neu")) throw new IllegalArgumentException("sperren, frei, liste oder neu");
		long stand = System.currentTimeMillis() / 1000;
		StringBuilder s = new StringBuilder("henriizz-mod-sperren\n" + stand), j = new StringBuilder(), t = new StringBuilder();
		for (var e : on.entrySet()) {
			s.append('\n').append(e.getKey());
			j.append(j.isEmpty() ? "" : ", ").append('"').append(e.getKey()).append('"');
			t.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
		}
		Signature g = Signature.getInstance("Ed25519");
		g.initSign(KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(Files.readString(Path.of("keys", "update.key")).strip()))));
		g.update(s.toString().getBytes(StandardCharsets.UTF_8));
		Files.writeString(out, "{\n\t\"stand\": " + stand + ",\n\t\"keys\": [" + j + "],\n\t\"sig\": \"" + Base64.getEncoder().encodeToString(g.sign()) + "\"\n}\n");
		Files.writeString(names, t.toString());
	}

	/** Muss zu Blocked.mark in der Mod passen. */
	static String mark(String name, String key) throws Exception {
		String serial = Base64.getUrlEncoder().withoutPadding().encodeToString(Arrays.copyOf(Base64.getUrlDecoder().decode(key.substring(3)), 4));
		return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(("HZSPERRE:" + name.strip().toLowerCase(Locale.ROOT) + ":" + serial).getBytes(StandardCharsets.UTF_8)), 0, 16);
	}
}
