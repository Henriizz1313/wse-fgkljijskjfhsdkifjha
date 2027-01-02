package net.henrysmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Config {
	public static final float[] UI_SCALES = {0.8f, 0.9f, 1.0f, 1.1f, 1.25f};

	public boolean enabled = true;
	public Map<String, Boolean> modules = new HashMap<>();
	/** Ordner im Hauptmenü; ein Modul liegt höchstens in einem. */
	public static class Folder {
		public String name = "";
		public ArrayList<String> mods = new ArrayList<>();
		public boolean open;

		public Folder() {
		}

		public Folder(String name, String... mods) {
			this.name = name;
			this.mods.addAll(java.util.List.of(mods));
		}
	}

	public ArrayList<Folder> folders = new ArrayList<>(java.util.List.of(new Folder("Visuals", "shield", "weather", "filter", "hitbox", "glowarmor", "elytra", "tricks")));
	public boolean cleanAll = true;
	/** Clean Hit: Vorstoß, Schwung nach vorne, Abtauchen (je 1 = normal), Dauer in ms, Nachsinken ausblenden. */
	public float chPush = 1f, chSwing = 1f, chDip = 1f;
	public int chMs = 240;
	public boolean chNoSink = true;
	/** Styles: Karten pro Reihe (0 = automatisch). */
	public int stylesPerRow = 0;
	/** Styles: mit Herz gemerkte Looks. */
	public Set<String> stylesFav = new LinkedHashSet<>();
	/** Eigenes Minecraft-Namensschild in F5 einblenden (falls sonst keins zu sehen ist). */
	public boolean iconOwnTag = false;
	public String lang = "de";
	public int font = 0;
	public String cosCape = "";
	public String cosWings = "";
	public String cosHead = "";
	public String cosAura = "";
	public String cosPet = "";
	public String cosOverlay = "";
	public String cosAcc = "";
	public boolean cosHeadSpin = true;
	public String cosEyes = "";
	public boolean cosSwordSide = false;
	/** Design-Effekte (Sakura, Schnee ...) über den ganzen Bildschirm. */
	public boolean themeFx = true;
	/** Menge der Teilchen im Design. */
	public float themeAmount = 1f;
	/** Schriftart-Modul: gemerkte Schriften (Dateipfade). */
	public List<String> fontFavs = new ArrayList<>();
	public int cosAuraColor = 0, cosPetColor = 0;
	public float cosAuraSize = 1f, cosPetSize = 1f, cosOvSpeed = 1f, cosOvStrength = 1f;
	/** Alter Einzel-Key (wird nur noch übernommen); Keys stehen pro Account in henrysmod-keys.json (siehe License). */
	public String licenseKey = "";
	/** Emotes: die Auswahl im Rad, Kamera (0 = von vorne, 1 = von hinten, 2 = nicht ändern), beim Loslassen abspielen, Teilchen. */
	public List<String> emoSel = new ArrayList<>();
	/** Die Seiten vom Rad, je acht Emotes (emoSel ist die alte Auswahl ohne Seiten). */
	public List<List<String>> emoPages = new ArrayList<>();
	public int emoCam = 0;
	public boolean emoRelease = false, emoFx = true;
	/** Meine Cosmetics anderen mit der Mod zeigen und ihre sehen. */
	public boolean onlineCos = true, onlineSee = true;
	/** Modul Schriftart: Datei der gewählten Schrift ("" = Minecraft) und Größe. */
	public String gameFont = "";
	public float gameFontSize = 9f;
	/** Gespeicherte Avatare (Cosmetics-Zusammenstellungen). */
	public List<Cosmetics.Profile> avatars = new ArrayList<>();
	public boolean iconOn = true, iconOthers = true;
	public boolean iconGlow = true;
	public boolean iconF5 = true;
	/** Schriftart-Modul: Spielernamen in der Minecraft-Schrift lassen. */
	public boolean fontNames = true;
	public int iconColor = 0xFF9B5CFF;
	public Map<String, String> mix = new HashMap<>();
	/** Stand beim letzten „Anwenden“ (für „Angewendet“ im Styles-Menü). */
	public Map<String, String> mixApplied = new HashMap<>();
	/** Leuchten der End Crystals in Prozent. */
	public int crystalGlow = 60;
	public Set<String> customs = new LinkedHashSet<>();
	public float lockScale = 1.0f;
	public boolean lockHotbar = true;
	/** Kurzer Hinweis über der Hotbar, wenn ein Wegwerfen verhindert wurde. */
	public boolean lockHint = true;
	public boolean ipAuto = false;
	public int ipInterval = 30;
	public boolean ipLive = true;
	public int ipLiveSec = 2;
	public Set<String> ipItems = new LinkedHashSet<>(List.of("minecraft:totem_of_undying", "minecraft:end_crystal", "minecraft:enchanted_golden_apple",
		"minecraft:golden_apple", "minecraft:ender_pearl", "minecraft:experience_bottle", "minecraft:cobweb", "minecraft:obsidian",
		"minecraft:potion", "minecraft:firework_rocket", "minecraft:elytra"));
	public int ipX = 6;
	public int ipY = 40;
	public float ipScale = 1.0f;
	public boolean ipOpen = true;
	public float uiScale = 1.0f;
	public String stylesBg = "Sonnenuntergang am Meer";
	// Custom Backgrounds (Hauptmenü & Serverliste): "" = normales Minecraft-Panorama
	public String menuBg = "";
	public boolean menuBgBlur = false;
	// Custom Sky: "" = normaler Himmel
	public String sky = "";
	public boolean skySunMoon = true;
	public boolean skyDayNight = true;
	public boolean skySpin = false;
	public boolean skyBirds = true;
	// Item Pickup Animation: 0 = Minecraft (siehe PickupAnim.ALL)
	public int pickupStyle = 3;
	/** Grund-Flugdauer in Sekunden (jede Animation hat dazu ihren eigenen Faktor). */
	public float pickupTime = 0.55f;
	public boolean pickupTrail = true;
	/** Block Break Animation: 0 = Minecraft, sonst Bruchart aus BreakArt. */
	public int bbStyle = 1;
	/** Eigene Hintergrundbilder ganz zeigen (mit unscharfem Rand) statt zuschneiden. */
	/** 3D-Modelle: gewählte Figur ("" = normaler Skin) und bei eigenen Modellen Drehung in Grad und Größe. */
	public String figure = "";
	public boolean figArmor;
	public HashMap<String, float[]> figSet = new HashMap<>();
	/** Eigene Hintergrund-Bilder: 0 = automatisch passend, 1 = füllen, 2 = immer ganzes Bild. */
	public int bgMode;
	/** Eigene Aura sichtbar in F5 / in der Ich-Ansicht. */
	public boolean cosAuraF5 = true, cosAuraFP = true;
	public int theme = 0;
	/** Glas-Modus: alle Menüs der Mod durchsichtig wie Glas, bei jedem Design. Clear = wie klar, Blur = Spiel dahinter unscharf. */
	public boolean glassMode = false, glassBlur = false;
	public float glassClear = 0.6f;

	/** Crosshair Studio: Form (0 = Minecraft, siehe Crosshair.NAMES), Größe, Abstand, Länge, Dicke, Deckkraft, Farben. */
	public int xhStyle = 0, xhColor = 0xFFFFFF, xhEnemyColor = 0xFF2B3A;
	public float xhSize = 1f, xhGap = 2f, xhLen = 4f, xhThick = 1f, xhAlpha = 1f;
	/** Dunkler Rand; Farbe wechseln, wenn ein Spieler (oder auch ein Mob) in Schlag-Reichweite ist. */
	public boolean xhOutline = true, xhEnemy = true, xhMobs = false;
	/** Mauszeiger in Menüs: 0 = normal (siehe Cursors), Größe in Bildpunkten, Farbe 0 = Original. */
	public int curStyle = 0, curSize = 40, curColor = 0;

	/** Waffen-Tricks: Trick (siehe WeaponTricks.ALL), jedes Mal ein anderer, Tempo. */
	public int wtStyle = 0;
	public boolean wtRandom = false;
	public float wtSpeed = 1f;
	/** Elytra-Spuren: Art (siehe ElytraTrail.NAMES), Farbe 0 = Original, Länge in Sekunden, Breite, Deckkraft, Tempo-Linien am Rand. */
	public int etStyle = 0, etColor = 0;
	public float etLen = 1.4f, etWidth = 1f, etAlpha = 1f, etLineAmount = 0.7f;
	public boolean etLines = true, etOthers = false;
	/** Leuchtende Rüstung: 0 = aus (siehe GlowArmor.STYLES), eigene Farbe, Lichtschein, Pulsieren, auch bei anderen. */
	public int arStyle = 1, arColor = 0xFF5CC0;
	public float arGlow = 0.6f;
	public boolean arPulse = true, arOthers = false;
	/** Hitbox-Farbe: Form (siehe Hitbox.FORMS), Farben, Linienbreite, Füllung. */
	public int hbForm = 0, hbColor = 0x3DE0FF, hbTargetColor = 0xFF2B3A;
	public float hbWidth = 3f, hbFill = 0.25f;
	public boolean hbRainbow = false, hbTarget = true, hbEye = false, hbLook = false, hbPlayers = false, hbShow = false;
	/** Farbfilter: 0 = aus (siehe ColorFilter.STYLES), Stärke und Feineinstellung. */
	public int cfStyle = 0;
	public float cfStrength = 1f, cfSat = 1f, cfCon = 1f, cfBri = 1f, cfWarm = 0f;
	/** Arena-Wetter: 0 = aus (siehe ArenaWeather.NAMES), Menge, Größe, Tempo, Deckkraft, Farbe 0 = Original, nicht unter Dächern. */
	public int awStyle = 0, awColor = 0;
	public float awAmount = 1f, awSize = 1f, awSpeed = 1f, awAlpha = 1f;
	public boolean awOutside = true;

	/** Sprint-Nachbild: Art (siehe Afterimage.NAMES), Farbe 0 = Original, Länge in Sekunden, Abstand in Blöcken, Deckkraft. */
	public int aiStyle = 0, aiColor = 0;
	public float aiLen = 0.5f, aiGap = 0.45f, aiAlpha = 0.6f;
	public boolean aiAlways = false, aiSparks = true, aiOthers = false;
	/** Ladebildschirm: Bild (siehe Loading.all), Animation, Leiste, Abdunklung, jedes Mal ein anderes Bild, Tipps, auch beim Starten. */
	public String ldBg = "motif:Crystal-Sturm";
	public int ldAnim = 0, ldBar = 0;
	public float ldDark = 0.25f;
	public boolean ldRandom = false, ldTips = true, ldBoot = true;

	/** Umzug: Einstellungen für andere Launcher auf diesem PC sichern. */
	public boolean bkOn = true;
	/** Schild-Designs: "" = Minecraft, "d:id" = Design (siehe ShieldArt), "f:datei" = eigenes Bild; Farbe 0 = Original, Rand 0..1. */
	public String shStyle = "d:fire";
	public int shColor = 0;
	public float shRim = 0.7f;
	public boolean shGlow = false, shNoGlint = false, shOthers = false, shInside = true, shStatus = true;
	/** Wechsel-Animation: Bewegung und Form (siehe SlotGlide), Dauer in Sekunden; Chat und Listen auch weich scrollen. */
	public int swMove = 0, swForm = 0;
	public float swTime = 0.22f;
	public boolean swWrap = true, swHotbar = true, swChat = true, swLists = true;
	/** Soundboard: Tasten je Sound (Nummer, Maustasten ab 1000, Strg/Umschalt/Alt in den oberen Bits), Lautstärke, Tonhöhe. */
	public Map<String, Integer> sbKeys = new HashMap<>();
	public Map<String, Float> sbVol = new HashMap<>(), sbPitch = new HashMap<>();
	public List<String> sbFavs = new ArrayList<>();
	public float sbVolume = 0.8f;
	public boolean sbSolo = true, sbMenus = false;
	/** Twitch-Sounds: an, Einblendung, Lautstärke, Pause in Sekunden, wer darf (Bits wie Twitch.ROLES, dahinter „Alle“), Wörter. */
	public boolean sbTwitch = false, sbTwShow = true;
	public float sbTwVol = 0.8f, sbTwWait = 10;
	public int sbTwRoles = 0b11110;
	public List<TwitchSounds.Entry> sbTwList = TwitchSounds.defaults();
	/** Sub-Alarm: Design, Überschrift, Ton, Stelle (0 oben, 1 Mitte, 2 unten), Größe, Dauer, was gezeigt wird, eigene Farbe. */
	public String saStyle = "Goldregen", saTitle = "", saSound = SubAlarm.SOUND;
	public int saPos = 0, saColor = 0x9B5CFF;
	public float saSize = 1f, saTime = 6f, saVol = 0.8f;
	public boolean saAgain = true, saGift = true, saFx = true, saOwn = false;
	/** Dasselbe für Raids, Bits und Follower, jedes mit eigenem Design. */
	public List<SubAlarm.Extra> saMore = SubAlarm.defaults();
	/** Geld-Rechner: gemerkte Preise, Einkaufsliste, Befehl für die Suche, welcher Preis gilt (0 = günstigster, 1 = mittlerer, 2 = Durchschnitt). */
	public Map<String, Prices.Entry> gcPrices = new HashMap<>();
	public List<Prices.Line> gcCart = new ArrayList<>();
	public String gcCmd = "ah %s", gcName = "";
	public int gcMode = 0;

	/** Creamy Keys: Sound der Tastatur ("k:" = Tastatur aus KeySounds, "p:" = Sound Mixer, "f:" = eigene Datei). */
	public String ckSound = "k:creamy";
	public float ckVol = 0.7f, ckPitch = 1f, ckVary = 0.5f;
	/** Cremigkeit: 0 = klackig, 1 = so weich wie möglich. */
	public float ckCream = 0.6f;
	/** Ton beim Loslassen, Maustasten, Raumklang (linke Tasten links). */
	public boolean ckUp = true, ckMouse = false, ckPan = true;
	/** 0 = überall, 1 = nur in Menüs und Chat, 2 = nur im Spiel. */
	public int ckWhere = 0, ckLight = 1;
	/** Einstellungen einzelner Tasten (GLFW-Nummer, Maustasten ab 1000). */
	public Map<String, KeySet> ckKeys = new HashMap<>();

	public static class KeySet {
		public String sound = "";
		public float vol = 1f, pitch = 1f;
		public boolean mute;
	}

	public Set<String> lockedItems = new LinkedHashSet<>();
	public Set<String> cleanHit = new LinkedHashSet<>();

	/** Lage auf dem Boden (siehe LootRender.STYLES). */
	public int lootStyle = 1;
	/** Leuchten / Lichtstrahl: 0 = aus, 1 = besondere Items, 2 = alle. */
	public int lootGlow = 1;
	public int lootBeam = 1;
	/** Name: 0 = aus, 1 = beim Hinsehen, 2 = immer in der Nähe. */
	public int lootName = 1;
	public boolean lootPop = true;
	public float lootSpeed = 1f;
	/** Formen von Boden-Licht, Strahl und Teilchen (siehe LootRender.RINGS, BEAMS, PARTS). */
	public int lootRing = 0, lootBeamShape = 0, lootPartShape = 0;
	/** Teilchen: 0 = aus, 1 = besondere Items, 2 = alle. */
	public int lootParts = 0;
	/** Farbe: 0 = nach Seltenheit, 1 = wie das Mod-Design, 2 = Regenbogen, 3 = eigene. */
	public int lootColorMode = 0, lootColor = 0xFF4FE3FF;
	public float lootBeamHeight = 1f, lootLight = 1f;
	public float lootScaleAll = 1.0f;
	public Map<String, Float> lootScale = new HashMap<>();

	public float handMain = 1.0f;
	public float handOff = 1.0f;
	public float totemSize = 1.0f;
	/** Totem-Animation (siehe TotemAnim.STYLES), Dauer in Sekunden, Leuchten; totemSilent = eigener Pop ohne Ton. */
	public int totemStyle = 1;
	public float totemTime = 1.8f, totemGlow = 0.8f;
	public boolean totemSilent = true;

	/** Treffer-Effekte (siehe HitFx.DEFS, 0 = aus), Farbe 0 = Originalfarben. */
	public int fxMace = 3;
	public int fxHit = 1;
	public int fxKill = 18;
	/** Effekt, wenn bei jemandem (auch bei dir) ein Totem auslöst: durch Crystal, Schwert, Mace oder etwas anderes (fxTotem). */
	public int fxPopCrystal = 4, fxPopSword = 23, fxPopMace = 17, fxTotem = 14;
	public int fxColor = 0;
	public float fxSize = 1f, fxSpeed = 1f;
	/** Stand der Einstellungen, damit Umstellungen nur einmal passieren. */
	public int version = 0;
	public float fxAlpha = 1.0f;
	public float fxDensity = 1f;

	public String lastInvSee = "";
	public boolean autoUpdate = true;
	/** Holo-TV: letzte Seite, gemerkte Seiten, Bildformat (HoloWeb.SIZES), Platz (Holo.MODES), Maße in Blöcken, Fenster als Anteil am Bildschirm. */
	/** Handy-Modus: das Menü ist ein Handy, Module sind Apps. */
	public boolean phone;
	/** Hintergrund vom Handy (PhoneWall), leer = Standard; Ausschnitt bei eigenen Bildern und Helligkeit. */
	public String phWall = "";
	public float phWallPos = 0.5f, phBright = 0.9f;
	/** Reihenfolge der Apps auf dem Handy (nur was verschoben wurde). */
	public List<String> phOrder = new ArrayList<>();

	/** Gespeicherter Befehl in der App „Commands“. */
	public static class Cmd {
		public String name = "", cmd = "";

		public Cmd() {
		}

		public Cmd(String name, String cmd) {
			this.name = name;
			this.cmd = cmd;
		}
	}

	public List<Cmd> cmds = new ArrayList<>();
	/** Nachrichten: Ton, Lautstärke, Seite (0 = links, 1 = rechts), Sekunden. */
	public int msgTone = 0, msgSide = 1;
	public float msgVolume = 0.7f, msgTime = 7;
	public String hoUrl = "";
	/** Browser für Holo-TV (Kennung), leer = automatisch; in welchen außer Chrome das eigene Konto schon eingerichtet ist. */
	public String hoBrowser = "";
	public java.util.List<String> hoOwn = new java.util.ArrayList<>();
	public List<String> hoFavs = new ArrayList<>();
	public int hoFormat = 0, hoMode = 0, hoColor = 0x5CE1FF;
	public float hoVolume = 0.6f, hoSize = 1.7f, hoDist = 1.5f, hoSide = 0, hoUp = 0.05f, hoAlpha = 1, hoX = 0.98f, hoY = 0.06f, hoWin = 0.32f;
	public boolean hoFx = true, hoMine, hoAuto, hoHold, hoNoCross = true, hoInv, hoInvites = true;
	public List<Snap> snaps = new ArrayList<>();
	public int activeSnap = -1;
	public boolean showPreview = true;
	/** In der Vorschau zeigen, was schon richtig liegt und was dir fehlt. */
	public boolean pvCompare = true;
	public float previewScale = 1.0f;
	public boolean pvCustom = false;
	public int pvX = 0;
	public int pvY = 0;

	// Giveaways
	public String gaItem = "";
	public String gaJson = "";
	public int gaCount = 1;
	public int gaDuration = 120;
	public String gaFee = "1000";
	public int gaMin = 3;
	public int gaX = 10;
	public int gaY = 10;
	public boolean gaCopy = true;
	public boolean gaHud = true;
	/** Werbe-Nachrichten (leer = Vorlage aus Advert). */
	public String gaAd = "", auAd = "";
	/** Vom Giveaway gesperrte Spieler, gilt auch für die nächsten, bis man sie entsperrt. */
	public List<String> gaBanned = new ArrayList<>();
	/** Twitch-Glück: Kanal, Glück je Rolle (Twitch.ROLES), Twitch-Name -> Minecraft-Name, von Hand gesetzte Rollen. */
	public String gaTwitch = "";
	/** Gewinner der letzten Giveaways (neuester zuletzt); wer in den letzten gaRecent steht, hat nur halbes Glück (0 = aus). */
	public List<String> gaWinners = new ArrayList<>();
	public int gaRecent = 3;
	public float[] gaLuck = {1.5f, 3f, 2f, 2f, 2f};
	public Map<String, Twitch.Link> gaLinks = new java.util.LinkedHashMap<>();
	public Map<String, Integer> gaRoles = new HashMap<>();
	/** Gemerkte Rollen der Zuschauer und der Kanal, zu dem sie gehören. */
	public Map<String, Twitch.Seen> gaSeen = new java.util.LinkedHashMap<>();
	public String gaSeenIn = "";
	/** Ohne Timer: ausgelost wird, sobald gaMin Leute mitmachen. */
	public boolean gaNoTimer = false;
	public String gaRegex = "Du hast \\$?(?<amount>[\\d.,]+\\s*[kKmMbB]?) von (?<name>\\w{3,16}) erhalten";

	// Telefon
	public boolean telOn = true, telAll, telNoise = true, telScreen = true, telShareSound = true;
	/** Übertragung: 720, 1080, 1440 oder 2160 Zeilen. */
	public int telQuality = 1080;
	public int telRing = 0, telHang = 0;
	public float telRingVol = 0.7f;
	/** Eigene Lautstärke für einzelne Leute: Nummer und Wert. */
	public java.util.Map<String, Float> telVols = new java.util.HashMap<>();
	public String telMic = "", telOut = "";
	public float telVol = 1;
	public List<Tel.Contact> telContacts = new ArrayList<>();
	public List<Tel.Group> telGroups = new ArrayList<>();
	/** Kleines Fenster der Übertragung: Platz und Breite als Anteil am Bildschirm. */
	public float telPipX = 0.98f, telPipY = 0.12f, telPipW = 0.3f;
	public List<Tel.Past> telPast = new ArrayList<>();
	public List<String> telBlocked = new ArrayList<>();

	// Auktion
	/** Server für Geld-Nachrichten (Pay.IDS), leer = noch nicht gewählt. */
	public String auServer = "";
	public String auItem = "";
	public String auJson = "";
	public int auCount = 1;
	public int auDuration = 60;
	public String auMin = "";
	public boolean auSum = true;
	public boolean auGroup = false;
	/** Anti-Snipe: nach Ablauf der Zeit läuft noch ein Zusatz-Timer; ein neues Gebot startet ihn von vorn. */
	public boolean auAnti = true;
	public int auAntiSec = 10;
	public boolean auAntiReset = true;
	/** Gewinner-Fenster am Ende einer Auktion. */
	public boolean auWinner = true;
	/** Vor dem Gewinner schlägt der Auktions-Hammer dreimal. */
	public boolean auHammer = true;
	public boolean auHud = true;
	public boolean auSound = true;
	/** Position des kleinen Fensters; -1 = oben rechts. */
	public int auX = -1;
	public int auY = 6;
	public List<Auction.Sale> auHistory = new ArrayList<>();

	// Rounded UI
	/** Rundung der Knöpfe und (eigener Regler) der Hotbar. */
	public float roundRadius = 4f, roundHotRadius = 5f;
	public boolean roundMenu = true;
	public boolean roundAllButtons = false;
	public boolean roundHotbar = true;
	/** Jeden Slot einzeln runden, Auswahl-Rahmen runden, Regler und Textfelder runden. */
	public boolean roundSlots = false, roundSelect = true, roundFields = true;

	// Sound Mixer: Ereignis -> Auswahl ("" = Standard, "p:Name" = Preset, "f:datei.mp3" = eigene Datei)
	public Map<String, String> sounds = new HashMap<>();
	/** Lautstärke und Tonhöhe je Ereignis (fehlt = 1). */
	public Map<String, Float> soundVol = new HashMap<>(), soundPitch = new HashMap<>();

	private static Config instance;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("henrysmod.json");
	}

	public static Config get() {
		if (instance == null) load();
		return instance;
	}

	public static void load() {
		try {
			Path p = path();
			if (Files.exists(p)) instance = GSON.fromJson(Files.readString(p), Config.class);
		} catch (Exception ignored) {
		}
		if (instance == null) instance = new Config();
		if (instance.lockedItems == null) instance.lockedItems = new LinkedHashSet<>();
		if (instance.cleanHit == null) instance.cleanHit = new LinkedHashSet<>();
		if (instance.mixApplied == null) instance.mixApplied = new HashMap<>(instance.mix == null ? Map.of() : instance.mix);
		if (instance.lootScale == null) instance.lootScale = new HashMap<>();
		if (instance.snaps == null) instance.snaps = new ArrayList<>();
		if (instance.fontFavs == null) instance.fontFavs = new ArrayList<>();
		if (instance.soundVol == null) instance.soundVol = new HashMap<>();
		if (instance.soundPitch == null) instance.soundPitch = new HashMap<>();
		if (instance.sounds == null) instance.sounds = new HashMap<>();
		if (instance.gaTwitch == null) instance.gaTwitch = "";
		if (instance.gaLuck == null || instance.gaLuck.length != Twitch.ROLES.length) instance.gaLuck = new Config().gaLuck;
		if (instance.gaWinners == null) instance.gaWinners = new ArrayList<>();
		if (instance.gaLinks == null) instance.gaLinks = new java.util.LinkedHashMap<>();
		if (instance.gaSeen == null) instance.gaSeen = new java.util.LinkedHashMap<>();
		if (instance.gaSeenIn == null) instance.gaSeenIn = "";
		if (instance.gaRoles == null) instance.gaRoles = new HashMap<>();
		if (instance.gaBanned == null) instance.gaBanned = new ArrayList<>();
		if (instance.gaRegex == null || instance.gaRegex.isEmpty() || instance.gaRegex.contains("hat dir|sent you")) instance.gaRegex = new Config().gaRegex;
		if (instance.modules == null) instance.modules = new HashMap<>();
		if (instance.folders == null) instance.folders = new ArrayList<>();
		instance.folders.removeIf(f -> f == null || f.name == null || f.mods == null);
		if (instance.shStyle == null) instance.shStyle = "";
		if (instance.sbKeys == null) instance.sbKeys = new HashMap<>();
		if (instance.sbVol == null) instance.sbVol = new HashMap<>();
		if (instance.sbPitch == null) instance.sbPitch = new HashMap<>();
		if (instance.sbFavs == null) instance.sbFavs = new ArrayList<>();
		if (instance.sbTwList == null) instance.sbTwList = TwitchSounds.defaults();
		if (instance.saStyle == null) instance.saStyle = "Goldregen";
		if (instance.saTitle == null) instance.saTitle = "";
		if (instance.saSound == null) instance.saSound = SubAlarm.SOUND;
		SubAlarm.repair(instance);
		instance.sbTwList.removeIf(x -> x == null || x.word == null || x.key == null || x.key.length() < 2);
		if (instance.gcPrices == null) instance.gcPrices = new HashMap<>();
		instance.gcPrices.values().removeIf(java.util.Objects::isNull);
		if (instance.gcCart == null) instance.gcCart = new ArrayList<>();
		instance.gcCart.removeIf(l -> l == null || l.key == null);
		if (instance.gcCmd == null || !instance.gcCmd.contains("%s")) instance.gcCmd = "ah %s";
		if (instance.gcName == null) instance.gcName = "";
		if (instance.phWall == null) instance.phWall = "";
		if (instance.phOrder == null) instance.phOrder = new ArrayList<>();
		if (instance.cmds == null) instance.cmds = new ArrayList<>();
		instance.cmds.removeIf(c -> c == null || c.cmd == null || c.name == null);
		if (instance.hoUrl == null) instance.hoUrl = "";
		if (instance.hoFavs == null) instance.hoFavs = new ArrayList<>();
		instance.hoFavs.removeIf(java.util.Objects::isNull);
		instance.hoMode = Math.floorMod(instance.hoMode, 4);
		if (instance.ckKeys == null) instance.ckKeys = new HashMap<>();
		instance.ckKeys.values().removeIf(java.util.Objects::isNull);
		if (instance.ckSound == null) instance.ckSound = "k:creamy";
		instance.ckSound = CreamyKeys.renew(instance.ckSound);
		instance.ckKeys.values().forEach(k -> k.sound = CreamyKeys.renew(k.sound));
		if (instance.mix == null) instance.mix = new HashMap<>();
		if (instance.stylesFav == null) instance.stylesFav = new LinkedHashSet<>();
		if (instance.customs == null) instance.customs = new LinkedHashSet<>();
		if (instance.lang == null) instance.lang = "de";
		if (instance.cosPet == null) instance.cosPet = "";
		if (instance.cosOverlay == null) instance.cosOverlay = "";
		if (instance.cosAcc == null) instance.cosAcc = "";
		if (instance.gameFont == null) instance.gameFont = "";
		if (instance.gameFontSize < 6 || instance.gameFontSize > 14) instance.gameFontSize = 9f;
		if (instance.avatars == null) instance.avatars = new ArrayList<>();
		instance.avatars.removeIf(java.util.Objects::isNull);
		if (instance.cosEyes == null) instance.cosEyes = "";
		if (instance.licenseKey == null) instance.licenseKey = "";
		if (instance.telContacts == null) instance.telContacts = new ArrayList<>();
		if (instance.telPast == null) instance.telPast = new ArrayList<>();
		if (instance.telBlocked == null) instance.telBlocked = new ArrayList<>();
		if (instance.telVols == null) instance.telVols = new java.util.HashMap<>();
		if (instance.telGroups == null) instance.telGroups = new ArrayList<>();
		instance.telGroups.removeIf(x -> x == null || x.name == null || x.numbers == null);
		instance.telContacts.removeIf(x -> x == null || x.name == null || x.number == null);
		instance.telPast.removeIf(x -> x == null || x.name == null || x.number == null);
		if (instance.telMic == null) instance.telMic = "";
		if (instance.telOut == null) instance.telOut = "";
		if (instance.auServer == null) instance.auServer = "";
		if (instance.auItem == null) instance.auItem = "";
		if (instance.auJson == null) instance.auJson = "";
		if (instance.auMin == null) instance.auMin = "";
		if (instance.auHistory == null) instance.auHistory = new ArrayList<>();
		instance.auHistory.removeIf(s -> s == null || s.pays == null || s.winner == null || s.item == null);
		if (instance.ipItems == null) instance.ipItems = new LinkedHashSet<>();
		instance.upgrade();
		Textures.dropOld(instance);
		instance.stylesBg = net.henrysmod.gui.Backgrounds.known(instance.stylesBg);
		instance.ldBg = net.henrysmod.gui.Loading.known(instance.ldBg);
		if (instance.figure == null) instance.figure = "";
		if (instance.figSet == null) instance.figSet = new HashMap<>();
		instance.menuBg = instance.menuBg == null ? "" : net.henrysmod.gui.Backgrounds.known(instance.menuBg);
	}

	/** Drehung und Größe eines eigenen Modells. */
	public float[] figSet(String id) {
		float[] f = figSet == null || id == null ? null : figSet.get(id);
		return f == null || f.length < 2 || !Float.isFinite(f[0]) || !Float.isFinite(f[1]) ? new float[]{0, 1} : new float[]{f[0], Math.max(0.5f, Math.min(1.5f, f[1]))};
	}

	/** Einstellungen aus älteren Versionen einmalig umstellen. */
	private void upgrade() {
		if (version < 1) {
			// die alten Effekte gibt es nicht mehr: neue Auswahl, ausgeschaltete bleiben aus
			if (fxMace != 0) fxMace = 3;
			if (fxHit != 0) fxHit = 1;
			if (fxKill != 0) fxKill = 18;
			fxDensity = 1f;
			iconColor = 0xFF9B5CFF;
			sounds.replaceAll((ev, k) -> SoundMixer.renamed(k));
			version = 1;
		}
		if (version < 2) {
			// Leuchtende Rüstung stand auf „Aus“, obwohl das Modul an war
			if (arStyle == 0) arStyle = 1;
			version = 2;
		}
		if (version < 3) {
			// Schild-Designs gehören in den Ordner Visuals, auch wenn es ihn schon länger gibt
			if (folders.stream().noneMatch(f -> f.mods.contains("shield")))
				folders.stream().filter(f -> f.name.equals("Visuals")).findFirst().ifPresent(f -> f.mods.add(0, "shield"));
			version = 3;
		}
		if (version < 4) {
			// der Totem-Effekt ist jetzt je Ursache einstellbar; war er aus, bleibt er überall aus
			if (fxTotem == 0) fxPopCrystal = fxPopSword = fxPopMace = 0;
			version = 4;
		}
		if (version < 5) {
			// die Inventar-Taste öffnet wieder das Inventar; ins Hologramm kommt man per Klick aus dem Chat
			hoInv = false;
			version = 5;
		}
		if (version < 6) {
			// neues Icon: alle mit der Mod haben es neben dem Namen
			iconOn = true;
			version = 6;
		}
	}

	/** Effekt für einen Totem-Pop, cause siehe PopCause. */
	public int totemFx(int cause) {
		return cause == PopCause.CRYSTAL ? fxPopCrystal : cause == PopCause.SWORD ? fxPopSword : cause == PopCause.MACE ? fxPopMace : fxTotem;
	}

	/** Datei neu einlesen (nach dem Umzug aus einem anderen Launcher). */
	public static void reload() {
		instance = null;
		load();
	}

	public static void save() {
		// während ein anderer Stand geholt wird, darf der alte ihn nicht überschreiben
		if (Backup.busy()) return;
		try {
			Files.writeString(path(), GSON.toJson(get()));
			Backup.touch();
		} catch (Exception ignored) {
		}
	}

	/** Ist das Modul eingeschaltet (und die Mod insgesamt)? */
	public static boolean on(String id) {
		// entfernte Module
		if (id.equals("tracker") || id.equals("invsee")) return false;
		if (id.equals("stream") && !License.owner()) return false;
		Config c = get();
		Boolean b = c.modules.get(id);
		return c.enabled && (b == null || b) && License.ok();
	}

	public int accent() {
		return Themes.get(theme).accent();
	}

	private static String idOf(ItemStack s) {
		return Registries.ITEM.getId(s.getItem()).toString();
	}

	public static boolean isLocked(ItemStack stack) {
		Config c = get();
		return on("lock") && locks(stack);
	}

	/** Steht das Item auf der Sperrliste (egal ob das Modul an ist)? Als Seeherz getarnte Server-Totems zählen als Totem. */
	public static boolean locks(ItemStack stack) {
		Config c = get();
		if (c.lockedItems.isEmpty() || stack == null || stack.isEmpty()) return false;
		return c.lockedItems.contains(idOf(stack)) || stack.isOf(net.minecraft.item.Items.HEART_OF_THE_SEA) && c.lockedItems.contains("minecraft:totem_of_undying");
	}

	public static boolean isCleanHit(ItemStack stack) {
		Config c = get();
		if (!on("clean") || stack == null || stack.isEmpty()) return false;
		return c.cleanAll || c.cleanHit.contains(idOf(stack));
	}

	public float lootScaleFor(String id) {
		Float f = lootScale.get(id);
		return f != null ? f : lootScaleAll;
	}

	/** "2.5k" -> 2500, "1m" -> 1000000, "1.000" / "100.000" / "100000" -> Zahl (Punkt und Komma sind Tausendertrenner). */
	public static double parseAmount(String s) {
		try {
			s = s.trim().replace(" ", "");
			double mult = 1;
			char last = Character.toLowerCase(s.charAt(s.length() - 1));
			if (last == 'k') mult = 1e3;
			else if (last == 'm') mult = 1e6;
			else if (last == 'b') mult = 1e9;
			else if (last == 't') mult = 1e12;
			if (mult != 1) {
				s = s.substring(0, s.length() - 1).replace(",", ".");
				return Double.parseDouble(s) * mult;
			}
			// "1.234,50" oder "1,234.50": letzter Trenner mit 1-2 Stellen dahinter sind Cent
			int cut = Math.max(s.lastIndexOf('.'), s.lastIndexOf(','));
			int after = s.length() - cut - 1;
			if (cut >= 0 && after >= 1 && after <= 2)
				return Double.parseDouble(s.substring(0, cut).replace(".", "").replace(",", "") + "." + s.substring(cut + 1));
			return Double.parseDouble(s.replace(".", "").replace(",", ""));
		} catch (Exception e) {
			return 0;
		}
	}
}
