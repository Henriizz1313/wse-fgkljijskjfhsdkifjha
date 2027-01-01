package net.henrysmod;

import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Die eingebauten 3D-Figuren. Modelliert werden sie in tools/figuren, hier liegen nur Name und Thema. */
public final class Figures {
	public static final String[] PARTS = {"head", "body", "rarm", "larm", "rleg", "lleg"};

	public record Theme(String id, String name) {}

	public static final Theme[] THEMES = {new Theme("krieger", "Krieger"), new Theme("zukunft", "Zukunft"), new Theme("monster", "Monster"), new Theme("mythen", "Mythen"), new Theme("tiere", "Tiere"), new Theme("welt", "Echte Welt"), new Theme("lustig", "Lustig")};

	public static final class Figure {
		public final String id, name, theme;
		private volatile FigMesh mesh;
		private volatile boolean asked;

		private Figure(String id, String name, String theme) {
			this.id = id;
			this.name = name;
			this.theme = theme;
		}

		/** Das Modell oder null, solange es noch im Hintergrund geladen wird. */
		public FigMesh mesh() {
			if (mesh == null && !asked) {
				asked = true;
				Util.getMainWorkerExecutor().execute(() -> {
					try (var in = Figures.class.getResourceAsStream("/assets/henrysmod/figuren/" + id + ".fig")) {
						mesh = FigMesh.read(in);
					} catch (Exception e) {
						System.err.println("[HenriizzMod] 3D-Figur " + id + ": " + e);
					}
				});
			}
			return mesh;
		}

		/** Fertiges Bild fürs Menü. */
		public Identifier picture() {
			return Identifier.of("henrysmod", "figuren/" + id + ".png");
		}
	}

	private static final Map<String, Figure> ALL = new LinkedHashMap<>();

	private Figures() {
	}

	public static List<Figure> all() {
		return new ArrayList<>(ALL.values());
	}

	public static Figure find(String id) {
		return id == null ? null : ALL.get(id);
	}

	private static void add(String theme, String... idName) {
		for (int i = 0; i < idName.length; i += 2) ALL.put(idName[i], new Figure(idName[i], idName[i + 1], theme));
	}

	static {
		add("krieger", "ritter", "Ritter", "samurai", "Samurai", "ninja", "Schattenninja", "soldat", "Elite-Soldat", "wikinger", "Wikinger", "spartaner", "Spartaner", "pirat", "Piratenkapitän", "gladiator", "Gladiator", "waldlaeufer", "Waldläufer", "revolverheld", "Revolverheld");
		add("zukunft", "astronaut", "Astronaut", "android", "Android", "mech", "Kampfroboter", "hacker", "Neon-Hacker", "alien", "Alien", "cyborg", "Cyborg", "raumkommando", "Raumkommando", "plasma", "Plasmawesen", "cybersamurai", "Cyber-Samurai", "kristall", "Kristallwesen");
		add("monster", "werwolf", "Werwolf", "skelett", "Skelett", "sensenmann", "Sensenmann", "daemon", "Lavadämon", "zombie", "Zombie", "vampir", "Vampirgraf", "mumie", "Mumie", "kuerbis", "Kürbisschreck", "golem", "Steingolem", "pestdoktor", "Pestdoktor", "silbon", "El Silbón");
		add("mythen", "drache", "Drachenkrieger", "pharao", "Schakalwächter", "eis", "Eiskönig", "engel", "Kriegsengel", "phoenix", "Phönix", "zauberer", "Erzmagier", "baum", "Waldwächter", "minotaurus", "Minotaurus");
		add("tiere", "tiger", "Tigerkrieger", "hai", "Haimensch", "falke", "Falkenkrieger", "kobra", "Kobrapriester", "fuchs", "Fuchsgeist");
		add("welt", "agent", "Geheimagent", "biker", "Motorradfahrer", "taucher", "Tiefseetaucher", "gorilla", "Silberrücken", "feuerwehr", "Feuerwehrmann", "boxer", "Boxer", "spezialeinheit", "Spezialeinheit");
		add("lustig", "banane", "Banane", "ente", "Gummiente", "doener", "Döner", "hotdog", "Hotdog", "kaktus", "Kaktus Pedro", "klorolle", "Klorolle", "burger", "Burger-Koch", "dino", "Dino-Kostüm", "zwerg", "Gartenzwerg", "huhn", "Verrücktes Huhn");
		add("lustig", "pommes", "Pommes", "donut", "Donut-Polizist", "schneemann", "Schneemann", "gummibaer", "Gummibär", "frosch", "Froschkönig", "ananas", "Ananas", "toast", "Toast", "avocado", "Avocado", "pinguin", "Pinguin", "einhorn", "Einhorn-Kostüm");
	}
}
