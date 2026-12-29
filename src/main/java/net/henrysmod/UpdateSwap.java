package net.henrysmod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

/**
 * Kleines eigenes Programm (kein Minecraft-Code!): wartet, bis das Spiel zu ist, und tauscht dann die Mod-Datei.
 * Windows sperrt die Datei, solange das Spiel läuft. Getauscht wird in einem Schritt, es liegt also nie eine halbe Datei da.
 */
public final class UpdateSwap {
	private UpdateSwap() {
	}

	/** Prozess-Nummer des Spiels, neue Datei, Mod-Datei, SHA-256 */
	public static void main(String[] a) throws Exception {
		Path fresh = Path.of(a[1]), mod = Path.of(a[2]), part = mod.resolveSibling(".henriizz-update.part");
		try {
			Files.copy(fresh, part, StandardCopyOption.REPLACE_EXISTING);
			if (!sha256(part).equals(a[3])) throw new IllegalStateException("Kopie ist kaputt");
			var game = ProcessHandle.of(Long.parseLong(a[0]));
			if (game.isPresent()) game.get().onExit().get(10, TimeUnit.MINUTES);
			for (int i = 0; ; i++) {
				// Mod inzwischen entfernt oder ausgeschaltet: nicht wieder zurückbringen
				if (!Files.exists(mod)) throw new IllegalStateException("Mod-Datei ist weg");
				try {
					Files.move(part, mod, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
					System.out.println("getauscht: " + mod);
					return;
				} catch (java.io.IOException e) {
					if (i >= 150) throw e;
					Thread.sleep(200);
				}
			}
		} finally {
			Files.deleteIfExists(part);
		}
	}

	static String sha256(Path p) throws Exception {
		MessageDigest md = MessageDigest.getInstance("SHA-256");
		try (var in = Files.newInputStream(p)) {
			byte[] b = new byte[1 << 16];
			for (int n; (n = in.read(b)) > 0; ) md.update(b, 0, n);
		}
		return HexFormat.of().formatHex(md.digest());
	}
}
