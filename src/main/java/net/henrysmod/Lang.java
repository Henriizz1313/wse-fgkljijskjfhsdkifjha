package net.henrysmod;

import java.util.HashMap;
import java.util.Map;

/** Einfache Übersetzung: deutsche Texte werden per Wörterbuch in die gewählte Sprache übersetzt. */
public final class Lang {
	public static final String[] CODES = {"de", "en", "fr", "es"};
	public static final String[] NAMES = {"Deutsch", "English", "Français", "Español"};
	private static final Map<String, String[]> D = new HashMap<>();

	private static void a(String de, String en, String fr, String es) {
		D.put(de, new String[]{en, fr, es});
	}

	static {
		a("Zurück", "Back", "Retour", "Atrás");
		a("‹ Zurück", "‹ Back", "‹ Retour", "‹ Atrás");
		a("Schließen", "Close", "Fermer", "Cerrar");
		a("Speichern", "Save", "Enregistrer", "Guardar");
		a("Umbenennen", "Rename", "Renommer", "Renombrar");
		a("Ändern", "Change", "Changer", "Cambiar");
		a("Testen", "Test", "Tester", "Probar");
		a("Anwenden", "Apply", "Appliquer", "Aplicar");
		a("Alles anwenden", "Apply all", "Tout appliquer", "Aplicar todo");
		a("Zurücksetzen", "Reset", "Réinitialiser", "Restablecer");
		a("Fertig", "Done", "Terminé", "Hecho");
		a("Abbrechen", "Cancel", "Annuler", "Cancelar");
		a("Module", "Modules", "Modules", "Módulos");
		a("an", "on", "actifs", "activos");
		a("Module bleiben erhalten", "Modules are kept", "Les modules restent", "Los módulos se conservan");
		a("Kein Modul gefunden", "No module found", "Aucun module trouvé", "Ningún módulo");
		a("Zieh Module mit der Maus hier rein", "Drag modules in here with the mouse", "Glisse des modules ici", "Arrastra módulos aquí");
		a("Zuklappen", "Close", "Fermer", "Cerrar");
		a("Aufklappen", "Open", "Ouvrir", "Abrir");
		a("Ordnername", "Folder name", "Nom du dossier", "Nombre");
		a("Ordner löschen", "Delete folder", "Supprimer", "Eliminar");
		a("Ordner bearbeiten", "Edit folder", "Modifier le dossier", "Editar carpeta");
		a("Neuer Ordner", "New folder", "Nouveau dossier", "Carpeta nueva");
		a("+ Ordner", "+ Folder", "+ Dossier", "+ Carpeta");
		a("Modul suchen ...", "Search modules ...", "Rechercher ...", "Buscar módulo ...");
		a("AN", "ON", "ON", "ON");
		a("AUS", "OFF", "OFF", "OFF");
		a("Aus", "Off", "Désactivé", "Apagado");
		a("Standard", "Default", "Par défaut", "Predeterminado");
		a("Einstellungen", "Settings", "Paramètres", "Ajustes");
		a("Sprache", "Language", "Langue", "Idioma");
		a("Design", "Design", "Thème", "Diseño");
		a("Größe der Mod", "Mod size", "Taille du mod", "Tamaño del mod");
		a("Größe", "Size", "Taille", "Tamaño");
		a("Vorschau", "Preview", "Aperçu", "Vista previa");
		a("Vorschau anzeigen", "Show preview", "Afficher l'aperçu", "Mostrar vista previa");
		a("Vorschau-Größe", "Preview size", "Taille de l'aperçu", "Tamaño de vista previa");
		a("Alle Items", "All items", "Tous les objets", "Todos los objetos");
		a("Item suchen …", "Search item …", "Chercher un objet …", "Buscar objeto …");
		a("Info-Fenster", "Information Window", "Fenêtre d'info", "Ventana de info");
		a("Texturen", "Textures", "Textures", "Texturas");
		a("Linksklick = an/aus · Rechtsklick = Einstellungen · Mausrad = mehr Module", "Left click = on/off · Right click = settings · Mouse wheel = more modules",
			"Clic gauche = on/off · Clic droit = réglages · Molette = plus de modules", "Clic izq. = on/off · Clic der. = ajustes · Rueda = más módulos");
		a("Wie sollen Items auf dem Boden aussehen?", "How should items look on the ground?", "Comment les objets doivent-ils apparaître au sol ?", "¿Cómo deben verse los objetos en el suelo?");
		a("Flach (2D)", "Flat (2D)", "Plat (2D)", "Plano (2D)");
		a("Statisch", "Static", "Statique", "Estático");
		a("Nur drehen", "Spin only", "Rotation seule", "Solo girar");
		a("Fast Items (schräg)", "Fast Items (tilted)", "Fast Items (incliné)", "Fast Items (inclinado)");
		a("Auf 100% zurück", "Back to 100%", "Retour à 100%", "Volver al 100%");
		a("Mace im Fall", "Mace smash", "Masse en chute", "Maza al caer");
		a("Schwert", "Sword", "Épée", "Espada");
		a("Sonstiges", "Other", "Autre", "Otros");
		a("Totem-Pop durch einen Endkristall", "Totem pop from an end crystal", "Totem activé par un cristal", "Tótem activado por un cristal");
		a("Totem-Pop durch einen Spieler mit Schwert, Axt oder Faust", "Totem pop from a player with sword, axe or fist", "Totem activé par un joueur (épée, hache, poing)", "Tótem activado por un jugador (espada, hacha, puño)");
		a("Totem-Pop durch einen Mace-Schlag", "Totem pop from a mace smash", "Totem activé par un coup de masse", "Tótem activado por un golpe de maza");
		a("Alles andere: Anker, TNT, Pfeile, Sturz, Feuer", "Everything else: anchors, TNT, arrows, falls, fire", "Tout le reste : ancres, TNT, flèches, chutes, feu", "Todo lo demás: anclas, TNT, flechas, caídas, fuego");
		a("Klicken = Hologramm steuern", "Click = control hologram", "Clic = contrôler l'hologramme", "Clic = controlar el holograma");
		a("Mace-Schlag", "Mace hit", "Coup de masse", "Golpe de maza");
		a("Schlag (Hand/Schwert)", "Hit (hand/sword)", "Coup (main/épée)", "Golpe (mano/espada)");
		a("Effekt zeigen", "Show effect", "Montrer l'effet", "Mostrar efecto");
		a("Transparenz (alle Effekte)", "Transparency (all effects)", "Transparence (tous les effets)", "Transparencia (todos los efectos)");
		a("Rundung", "Roundness", "Arrondi", "Redondez");
		a("ESC-Menü Buttons", "ESC menu buttons", "Boutons du menu Échap", "Botones del menú ESC");
		a("Alle Menü-Buttons", "All menu buttons", "Tous les boutons", "Todos los botones");
		a("Hotbar-Slots", "Hotbar slots", "Barre rapide", "Barra rápida");
		a("Gebühr zum Mitmachen", "Entry fee", "Frais de participation", "Cuota de entrada");
		a("Zeit zum Bezahlen", "Time to pay", "Temps pour payer", "Tiempo para pagar");
		a("Name bei Klick kopieren", "Copy name on click", "Copier le nom au clic", "Copiar nombre al hacer clic");
		a("Overlay anzeigen", "Show overlay", "Afficher l'overlay", "Mostrar overlay");
		a("Overlay-Position  ✎", "Overlay position  ✎", "Position de l'overlay  ✎", "Posición del overlay  ✎");
		a("Giveaway starten", "Start giveaway", "Lancer le giveaway", "Iniciar sorteo");
		a("Giveaway stoppen", "Stop giveaway", "Arrêter le giveaway", "Detener sorteo");
		a("Giveaway simulieren", "Simulate giveaway", "Simuler le giveaway", "Simular sorteo");
		a("Zum laufenden Giveaway", "To running giveaway", "Vers le giveaway en cours", "Al sorteo en curso");
		a("Teilnehmer (Klick = Name kopieren)", "Participants (click = copy name)", "Participants (clic = copier)", "Participantes (clic = copiar)");
		a("Name kopieren", "Copy name", "Copier le nom", "Copiar nombre");
		a("Stats laden", "Load stats", "Charger les stats", "Cargar estadísticas");
		a("EC ansehen", "View EC", "Voir l'EC", "Ver EC");
		a("Inventar öffnen", "Open inventory", "Ouvrir l'inventaire", "Abrir inventario");
		a("Schloss-Größe", "Lock size", "Taille du cadenas", "Tamaño del candado");
		a("Schloss in der Hotbar anzeigen", "Show lock in hotbar", "Cadenas dans la barre", "Candado en la barra");
		a("Items hinzufügen", "Add items", "Ajouter des objets", "Añadir objetos");
		a("Selber pixeln", "Draw your own", "Dessiner soi-même", "Dibujar tú mismo");
		a("Alles leeren", "Clear all", "Tout effacer", "Borrar todo");
		a("Radierer", "Eraser", "Gomme", "Borrador");
		a("Einstellungen", "Settings", "Paramètres", "Ajustes");
		a("Mod-Größe", "Mod scale", "Taille du mod", "Escala del mod");
		a("Weitere Sprachen folgen", "More languages coming", "D'autres langues suivront", "Más idiomas próximamente");
	}

	public static String t(String s) {
		if (s == null) return null;
		String l = Config.get().lang;
		if (l == null || l.equals("de")) return s;
		String[] v = D.get(s);
		if (v == null) return s;
		for (int i = 1; i < CODES.length; i++) if (CODES[i].equals(l)) return v[i - 1];
		return s;
	}
}
