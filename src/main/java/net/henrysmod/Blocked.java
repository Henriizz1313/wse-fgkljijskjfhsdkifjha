package net.henrysmod;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.henrysmod.gui.ActivationScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;

/**
 * Deaktivierte Keys (sperren.json im Repo, geschrieben von tools/KeySperren.java). Die Liste gilt nur mit Unterschrift und enthält keine Namen,
 * nur Prüfsummen. Die letzte Liste wird gespeichert, damit eine Sperre auch ohne Internet bleibt.
 */
public final class Blocked {
	private static final String LIST = "https://raw.githubusercontent.com/Henriizz1313/wse-fgkljijskjfhsdkifjha/main/sperren.json";
	private static final long EVERY = 5 * 60_000L;
	private static volatile Set<String> keys = Set.of();
	private static volatile long stand;

	private Blocked() {
	}

	/** Prüfsumme aus Name und Seriennummer: beides ist unterschrieben, der Key lässt sich also nicht einfach anders schreiben. */
	static String mark(String name, String key) {
		try {
			String serial = Base64.getUrlEncoder().withoutPadding().encodeToString(java.util.Arrays.copyOf(Base64.getUrlDecoder().decode(key.trim().substring(3)), 4));
			byte[] h = MessageDigest.getInstance("SHA-256").digest(("HZSPERRE:" + name.trim().toLowerCase(Locale.ROOT) + ":" + serial).getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(h, 0, 16);
		} catch (Exception e) {
			return "";
		}
	}

	static long stand() {
		return stand;
	}

	public static boolean has(String name, String key) {
		Set<String> k = keys;
		return !k.isEmpty() && key != null && k.contains(mark(name, key));
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("henrysmod-sperren.json");
	}

	/** Übernimmt eine Liste, wenn die Unterschrift stimmt und sie neuer ist als die bekannte. */
	private static boolean read(String json) throws Exception {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		long n = o.get("stand").getAsLong();
		StringBuilder s = new StringBuilder("henriizz-mod-sperren\n" + n);
		Set<String> all = new HashSet<>();
		for (JsonElement e : o.getAsJsonArray("keys")) {
			all.add(e.getAsString());
			s.append('\n').append(e.getAsString());
		}
		Signature v = Signature.getInstance("Ed25519");
		v.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(UpdateInfo.PUBLIC_KEY))));
		v.update(s.toString().getBytes(StandardCharsets.UTF_8));
		if (!v.verify(Base64.getDecoder().decode(o.get("sig").getAsString()))) throw new SecurityException("Unterschrift stimmt nicht");
		if (n <= stand) return false;
		keys = Set.copyOf(all);
		stand = n;
		return true;
	}

	public static void start() {
		try {
			if (Files.exists(file())) read(Files.readString(file()));
		} catch (Exception ignored) {
			// kaputte Datei: gleich kommt die Liste aus dem Internet
		}
		Thread t = new Thread(Blocked::loop, "Henriizz-Sperren");
		t.setDaemon(true);
		t.start();
	}

	private static void loop() {
		try (HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build()) {
			while (true) {
				try {
					var r = http.send(HttpRequest.newBuilder(URI.create(LIST)).timeout(Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofString());
					if (r.statusCode() == 200 && read(r.body())) {
						Files.writeString(file(), r.body());
						MinecraftClient.getInstance().execute(Blocked::changed);
					}
				} catch (InterruptedException e) {
					throw e;
				} catch (Exception e) {
					LoggerFactory.getLogger("henrysmod").info("Sperrliste: {}", e.toString());
				}
				Thread.sleep(EVERY);
			}
		} catch (InterruptedException ignored) {
		}
	}

	/** Wurde der eigene Key gerade deaktiviert, offene Menüs der Mod schließen und Bescheid sagen. */
	private static void changed() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!License.blocked()) return;
		if (mc.currentScreen != null && mc.currentScreen.getClass().getName().startsWith("net.henrysmod.") && !(mc.currentScreen instanceof ActivationScreen)) mc.setScreen(new ActivationScreen(null));
		SystemToast.add(mc.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION, Text.literal("Henriizz Mod"), Text.literal(Lang.t("Dein Key wurde deaktiviert.")));
	}
}
