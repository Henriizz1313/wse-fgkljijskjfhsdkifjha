package net.henrysmod;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.henrysmod.gui.SmoothTexture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Holo-TV, der Browser dahinter: startet den ausgesuchten Browser vom PC (von allein: Google Chrome) unsichtbar mit eigenem Profil und steuert ihn über die
 * eingebaute Entwickler-Schnittstelle (nur auf diesem PC erreichbar). Die Seite kommt als Bilder ins Spiel, der Ton direkt vom Browser.
 */
public final class HoloWeb {
	private static final Logger LOG = LoggerFactory.getLogger("henrysmod");
	public enum State {OFF, STARTING, ON, LOGIN, FAILED}

	/** Seitengrößen: Breitbild scharf, Breitbild flüssig, hochkant. */
	public static final int[][] SIZES = {{1280, 720}, {960, 540}, {540, 900}};
	private static final Identifier TEX = Identifier.of("henrysmod", "holo_tv");
	/** So lange nach dem letzten Zeichnen gilt die Seite noch als sichtbar. */
	private static final long SEEN = 1500, IDLE = 10 * 60_000L;

	/**
	 * Läuft in jeder Seite mit: Lautstärke, Pause, Links im selben Fenster. Der unsichtbare Browser kann kein echtes Vollbild,
	 * darum füllt der Vollbild-Knopf der Seite hier das ganze Hologramm (auch bei eingebetteten Playern). Meldet sich das Spiel nicht mehr (Absturz),
	 * hält die Seite von selbst an, damit kein unsichtbarer Browser weiterspielt.
	 */
	private static final String SCRIPT = """
		(()=>{if(window.__holo)return;const all=()=>[...document.querySelectorAll('video,audio')];
		const h=window.__holo={v:-1,t:Date.now(),off:false,held:[],
		vol(v){h.v=v;h.apply()},apply(){if(h.v>=0)all().forEach(m=>{if(m.__hv!==h.v){m.__hv=h.v;m.volume=h.v}})},
		big(){return all().filter(m=>m.tagName==='VIDEO').map(m=>[m,m.getBoundingClientRect()]).map(([m,r])=>[m,Math.max(0,Math.min(innerWidth,r.right)-Math.max(0,r.left))*Math.max(0,Math.min(innerHeight,r.bottom)-Math.max(0,r.top))]).sort((a,b)=>b[1]-a[1]).map(x=>x[0])[0]},
		toggle(){const p=all().filter(m=>!m.paused);if(p.length)p.forEach(m=>m.pause());else{const b=h.big()||all()[0];if(b)b.play()}},
		sleep(){if(h.off)return;h.off=true;h.held=all().filter(m=>!m.paused);h.held.forEach(m=>m.pause())},
		wake(){if(!h.off)return;h.off=false;h.held.forEach(m=>{if(m.isConnected)m.play()});h.held=[]},
		clear(){const o=(h.marked||[]).length;(h.marked||[]).forEach(e=>e.removeAttribute('data-holo'));h.marked=[];return o>0},
		full(){if(h.fs){h.exit();return}if(h.clear())return;
		const b=h.big()||(window===top?[...document.querySelectorAll('iframe')].sort((a,b)=>b.offsetWidth*b.offsetHeight-a.offsetWidth*a.offsetHeight)[0]:null);if(b)h.fill(b)},
		fill(b){if(b===document.documentElement)return;
		if(!h.css){h.css=new CSSStyleSheet();h.css.replaceSync('html:has([data-holo]){overflow:hidden!important}[data-holo=u]>:not([data-holo]){visibility:hidden!important}[data-holo]{transform:none!important;filter:none!important;backdrop-filter:none!important;perspective:none!important;contain:none!important;container-type:normal!important;will-change:auto!important;clip-path:none!important;overflow:visible!important;opacity:1!important;z-index:2147483647!important}[data-holo=v]{position:fixed!important;inset:0!important;margin:0!important;width:100vw!important;height:100vh!important;max-width:none!important;max-height:none!important;object-fit:contain!important;background:#000!important}');}
		h.marked=[];for(let e=b;e&&e!==document.documentElement;e=e.parentElement||e.getRootNode().host){const q=e.getRootNode();if(q.adoptedStyleSheets&&!q.adoptedStyleSheets.includes(h.css))q.adoptedStyleSheets=[...q.adoptedStyleSheets,h.css];e.setAttribute('data-holo',e===b?'v':'u');h.marked.push(e)}},
		tell(e){setTimeout(()=>{for(const n of ['fullscreenchange','webkitfullscreenchange'])(e.isConnected?e:document).dispatchEvent(new Event(n,{bubbles:true,composed:true}));dispatchEvent(new Event('resize'))},0)},
		enter(e){if(h.fs===e)return;h.clear();h.fs=e;h.fill(e);if(window!==top)parent.postMessage('__holo_an','*');h.tell(e)},
		exit(){const e=h.fs;if(!e)return;h.fs=null;h.clear();if(e.tagName==='IFRAME')e.contentWindow.postMessage('__holo_ende','*');if(window!==top)parent.postMessage('__holo_aus','*');h.tell(e)},
		yt(){if(!/^(www\\.|m\\.)?youtube\\.com$/.test(location.hostname))return '';const v=location.pathname==='/watch'?new URLSearchParams(location.search).get('v'):(location.pathname.match(/^\\/(?:shorts|live)\\/([^/]+)/)||[])[1];return /^[\\w-]{11}$/.test(v||'')?v:''},
		spot(){const b=h.big();if(!b||b.readyState<2)return '';const W=innerWidth,H=innerHeight,r=b.getBoundingClientRect(),vw=b.videoWidth,vh=b.videoHeight;if(!vw||!vh)return '';
		const k=Math.min(r.width/vw,r.height/vh),w=vw*k,g=vh*k,x=Math.max(0,r.left+(r.width-w)/2),y=Math.max(0,r.top+(r.height-g)/2),x1=Math.min(W,r.left+(r.width+w)/2),y1=Math.min(H,r.top+(r.height+g)/2);if((x1-x)*(y1-y)<W*H*.1)return '';
		const yp=b.closest('.html5-video-player');let c=yp||b;if(!yp)for(let p=b.parentElement;p&&p!==document.body;p=p.parentElement){const q=p.getBoundingClientRect();if(q.width*q.height>r.width*r.height*1.3||p.querySelector('header,nav,ytd-masthead,[role=banner],[role=dialog]'))break;c=p}
		for(let i=0;i<9;i++)for(let j=0;j<6;j++){const e=document.elementFromPoint(x+(x1-x)*(i+.5)/9,y+(y1-y)*(j+.5)/6);if(!e||!(c.contains(e)||e.contains(b)))return ''}
		return [x/W,y/H,(x1-x)/W,(y1-y)/H].map(n=>n.toFixed(4)).join('|')},
		share(){const v=h.yt(),b=h.big();if(!v||!b)return '';const ad=!!document.querySelector('.ad-showing');if(!ad){h.sv=v;h.st=b.currentTime}if(b.readyState>=3)h.sb=Date.now();
		return [v,(ad?h.sv===v?h.st:0:b.currentTime).toFixed(2),ad||b.paused||b.readyState<3&&Date.now()-(h.sb||0)>2500?1:0,b.playbackRate,ad?1:0].join('|')},
		follow(v,t,p,r){const show=e=>{let k=h.tg===e;for(let x=e;k&&x&&x!==document.documentElement;x=x.parentElement||x.getRootNode().host)k=x.getAttribute('data-holo')===(x===e?'v':'u');if(k)return;h.fs=null;h.clear();h.tg=e;if(e)h.fill(e);dispatchEvent(new Event('resize'))};
		const q=document.querySelector('ytd-consent-bump-v2-lightbox tp-yt-paper-dialog');if(/^consent\\./.test(location.hostname)||q&&q.offsetHeight>0){show(null);return 'klick'}
		if(h.yt()!==v)return document.readyState==='complete'?'falsch':'laden';const b=h.big()||document.querySelector('video.html5-main-video'),e=document.querySelector('#movie_player .ytp-error');if(e&&e.offsetHeight>0)return 'fehler';if(!b)return 'warten';
		const pl=b.closest('.html5-video-player'),ad=!!pl&&pl.classList.contains('ad-showing');show(ad?pl:b);const n=Date.now();
		if(h.fv!==v){h.fv=v;h.sa=h.bw=h.by=h.sc=0;h.lag=.6;h.base=null;h.first=true}
		if(ad){h.sa=h.bw=h.by=0;if(b.paused&&!h.off)b.play();const k=[...pl.querySelectorAll('.ytp-skip-ad-button,.ytp-ad-skip-button,.ytp-ad-skip-button-modern')].map(x=>x.getBoundingClientRect()).find(x=>x.width>4&&x.height>4);return 'werbung'+(k?'|'+((k.left+k.width/2)/innerWidth).toFixed(4)+'|'+((k.top+k.height/2)/innerHeight).toFixed(4):'')}
		if(h.off)return 'ok';if(b.readyState<1)return 'warten';if(!isFinite(b.duration)){if(p&&!b.paused)b.pause();if(!p&&b.paused)b.play();return 'ok'}
		if(t>=b.duration-.3){if(!b.paused)b.pause();return 'ok'}
		const base=p?t:n/1000*r-t;if(h.base!==null&&(h.bp!==p||Math.abs(base-h.base)>2))h.sc=h.sa=0;h.base=base;h.bp=p;
		if(p&&!b.paused)b.pause();if(!p&&b.paused)b.play();
		const d=t-b.currentTime,A=Math.abs(d),speed=x=>{if(Math.abs(b.playbackRate-x)>.01)b.playbackRate=x},hop=()=>{h.sc++;h.first=false;h.sa=n;h.by=p?0:n;h.bw=0;h.seeks=(h.seeks||0)+1;speed(r);const z=Math.min(b.duration-.5,p?t:t+h.lag*r);if(pl&&pl.seekTo)pl.seekTo(z,true);else b.currentTime=z};
		const z=p?t:t+.4*r,near=()=>{for(let i=0;i<b.buffered.length;i++)if(z>=b.buffered.start(i)&&z<b.buffered.end(i)-1)return true;return false},may=!h.sa||n-h.sa>Math.min(30000,4000*2**Math.max(0,h.sc-1));
		if(b.seeking||b.readyState<3){h.bw=h.bw||n;if(may&&n-h.bw>1500&&A>1&&near())hop();return 'puffert'}
		h.bw=0;if(h.by){h.lag=Math.max(.2,Math.min(6,h.lag*.4+(n-h.by)/1000*.6));h.by=0}
		if(may&&A>1&&(p||A>3||h.first)&&(p||A>45||d<-3||near())){hop();return 'ok'}
		if(p){h.cat=false;return 'ok'}h.first=false;if(d>3){h.cat=true;speed(d>6?2:1.5);return 'holt'}
		if(A>.25)h.cat=true;else if(A<.08)h.cat=false;speed(h.cat?r*(1+Math.sign(d)*Math.min(.25,Math.max(.05,Math.round(A*3)/20))):r);return 'ok'},
		id(){const b=h.big();return location.pathname+'|'+(b?b.currentSrc:'')},
		typing(){const a=document.activeElement;return !!a&&(a.isContentEditable||/^(INPUT|TEXTAREA)$/.test(a.tagName))},
		pre(){if(h.typing())document.activeElement.blur();if(h.fs||(h.marked||[]).length){h.f=true;h.full()}h.end=false;h.idle=0;return h.id()},
		post(){if(h.f){h.f=false;h.full()}},
		seen(q){const m=innerHeight/2;return [...document.querySelectorAll(q)].map(e=>[e,e.getBoundingClientRect()]).filter(([e,r])=>r.width>0&&r.height>0&&r.top<innerHeight&&r.bottom>0&&r.left<innerWidth).sort((a,b)=>Math.abs(a[1].top-m)-Math.abs(b[1].top-m)).map(x=>x[0])[0]},
		heart(){const e=h.seen('[data-e2e=like-icon],[data-e2e=browse-like-icon],like-button-view-model button,#like-button button');return e&&(e.closest('button,[role=button]')||e)},
		liked(){const e=h.heart();return e?String(e.getAttribute('aria-pressed')):''},
		like(){const e=h.heart();if(!e)return 'kein';const o=h.liked();e.click();return o},
		press(d){const y=document.querySelector(d>0?'#navigation-button-down button':'#navigation-button-up button');const t=[...document.querySelectorAll('button.action-item')].slice(-2);const e=y||(t.length===2?t[d>0?1:0]:null);if(e&&!e.disabled)e.click()},
		next(){const n=Date.now();if(n-(h.a||0)>2000){h.end=false;h.idle=0}h.a=n;if(h.idle>=15){h.idle=0;h.end=true}const r=h.end&&!h.typing();if(r)h.end=false;return r?'1':''}};
		document.addEventListener('ended',e=>{if(e.target===h.big())h.end=true},true);
		document.addEventListener('timeupdate',e=>{const m=e.target,c=m.currentTime,d=m.duration;if(m.loop&&d>2&&m.__ls===m.currentSrc&&m.__lt>d-1&&c<1&&m===h.big())h.end=true;m.__ls=m.currentSrc;m.__lt=c},true);
		setInterval(()=>{const b=h.big();if(h.off||b&&isFinite(b.duration)||Date.now()-(h.a||0)>2000)h.idle=0;else h.idle=(h.idle||0)+1},1000);
		document.addEventListener('play',e=>{h.apply();if(h.off)e.target.pause()},true);
		setInterval(()=>{h.apply();const d=Date.now()-h.t;if(d>25000)h.sleep();if(d>90000&&window===top)location.href='about:blank'},1000);
		document.addEventListener('click',e=>{const a=e.target.closest&&e.target.closest('a[target]');if(a&&a.target!=='_self'&&a.target!=='_top')a.target='_top'},true);
		const E=Element.prototype,D=Document.prototype,V=HTMLVideoElement.prototype,get=(o,n,f)=>Object.defineProperty(o,n,{get:f,configurable:true}),fn=(o,n,f)=>n.forEach(x=>Object.defineProperty(o,x,{value:f,writable:true,configurable:true}));
		fn(E,['requestFullscreen','webkitRequestFullscreen','webkitRequestFullScreen'],function(){h.enter(this);return Promise.resolve()});fn(V,['webkitEnterFullscreen','webkitEnterFullScreen'],function(){h.enter(this)});
		fn(D,['exitFullscreen','webkitExitFullscreen','webkitCancelFullScreen'],()=>{h.exit();return Promise.resolve()});fn(V,['webkitExitFullscreen','webkitExitFullScreen'],()=>h.exit());
		['fullscreenElement','webkitFullscreenElement','webkitCurrentFullScreenElement'].forEach(n=>get(D,n,()=>h.fs||null));['fullscreenEnabled','webkitFullscreenEnabled'].forEach(n=>get(D,n,()=>true));['fullscreen','webkitIsFullScreen'].forEach(n=>get(D,n,()=>!!h.fs));get(V,'webkitDisplayingFullscreen',function(){return h.fs===this});
		const M=E.matches;fn(E,['matches'],function(q){return /^:(fullscreen|-webkit-full-screen)$/.test(q)?this===h.fs:M.call(this,q)});
		addEventListener('message',e=>{if(e.data==='__holo_ende')h.exit();else if(e.data==='__holo_an'||e.data==='__holo_aus'){const f=[...document.querySelectorAll('iframe')].find(x=>x.contentWindow===e.source);if(!f)return;if(e.data==='__holo_an')h.enter(f);else if(h.fs===f)h.exit()}});
		setInterval(()=>{if(h.fs&&!h.fs.isConnected)h.exit()},1000);
		window.open=u=>{if(u)setTimeout(()=>{location.href=u},0);return null}})()""";

	public static volatile State state = State.OFF;
	/** Letzte Meldung für die Anzeige, z. B. warum es nicht klappt. */
	public static volatile String note = "";
	public static volatile String url = "", title = "";
	/** Bilder der letzten Sekunde. */
	public static int fps;

	private static int run;
	private static Process proc;
	private static volatile WebSocket ws;
	private static CompletableFuture<?> queue = CompletableFuture.completedFuture(null);
	private static int nextId;
	private static final Map<Integer, CompletableFuture<JsonObject>> ANSWERS = new ConcurrentHashMap<>();
	/** Eingebettete Seiten (fremde Player), die in einem eigenen Prozess laufen. */
	private static final Set<String> FRAMES = ConcurrentHashMap.newKeySet();
	private static final ExecutorService STARTER = Executors.newSingleThreadExecutor(r -> daemon(r, "Holo-TV"));
	private static final ExecutorService DECODER = Executors.newSingleThreadExecutor(r -> daemon(r, "Holo-TV-Bild"));

	private record Pic(ByteBuffer px, int w, int h) {}

	private static final AtomicReference<String> RAW = new AtomicReference<>();
	private static final AtomicReference<Pic> READY = new AtomicReference<>();
	private static SmoothTexture tex;
	private static int count;
	private static long countMs, seen, beat;
	private static boolean asleep, hasPic;
	private static volatile boolean fresh;
	private static int w = 1280, h = 720;
	/** Vollbild: die Seite bekommt genau die Form des Monitors. */
	private static boolean full;

	private HoloWeb() {
	}

	private static Thread daemon(Runnable r, String name) {
		Thread t = new Thread(r, name);
		t.setDaemon(true);
		return t;
	}

	// ------------------------------------------------------------ Starten und Beenden

	/** Jeder Browser bekommt sein eigenes Profil, sie vertragen sich nicht im selben Ordner. */
	private static Path profile(String exe) {
		String id = Browsers.id(exe);
		return FabricLoader.getInstance().getConfigDir().resolve("henrysmod-browser").resolve(id.isEmpty() ? "chrome" : id).toAbsolutePath();
	}

	/** Anderer Browser ausgesucht: den alten schließen; lief gerade etwas, geht es im neuen weiter. */
	public static void changed() {
		if (state == State.LOGIN || state == State.STARTING) return;
		boolean on = state == State.ON && !Together.locked();
		String u = url;
		stop();
		note = "";
		if (on && !u.isEmpty()) start(u);
	}

	private static List<String> base(String exe) {
		List<String> l = new ArrayList<>(List.of(exe, "--user-data-dir=" + profile(exe), "--no-first-run", "--no-default-browser-check", "--disable-background-mode", "--disk-cache-size=150000000"));
		// Chrome darf abgleichen: so holt es nach der Anmeldung selbst Passwörter und Lesezeichen aus dem Google-Konto.
		// Edge würde sich dagegen ungefragt mit dem Windows-Konto verbinden, darum dort nur, wenn der Spieler es übernehmen will.
		if (Browsers.id(exe).equals("edge") && !Browsers.mine("edge")) l.add("--disable-sync");
		return l;
	}

	/** Adresse öffnen; startet den Browser, falls er noch aus ist. */
	public static void open(String address) {
		if (Together.locked()) return;
		start(address);
	}

	/** Wie open, aber auch für das Video beim gemeinsamen Gucken. */
	static void start(String address) {
		url = address;
		seen = Util.getMeasuringTimeMs();
		if (state == State.ON) {
			go(address);
			return;
		}
		if (state == State.STARTING || state == State.LOGIN) return;
		state = State.STARTING;
		note = "";
		int me = ++run;
		STARTER.execute(() -> {
			try {
				start(me);
			} catch (Exception e) {
				LOG.warn("Holo-TV: Browser startet nicht", e);
				kill();
				if (me == run) {
					if (note.isEmpty()) note = "Der Browser ist nicht gestartet. Nimm am besten einen anderen.";
					state = State.FAILED;
				}
			}
		});
	}

	private static void start(int me) throws Exception {
		String exe = Browsers.chosen();
		if (exe == null) {
			note = "Kein passender Browser gefunden";
			throw new IllegalStateException(note);
		}
		Path dir = profile(exe), port = dir.resolve("DevToolsActivePort");
		Files.createDirectories(dir);
		closeOld(port);
		int[] size = size();
		List<String> cmd = base(exe);
		cmd.addAll(List.of("--headless=new", "--remote-debugging-port=0", "--window-size=" + size[0] + "," + size[1], "--autoplay-policy=no-user-gesture-required", "--disable-extensions",
			"--disable-features=CalculateNativeWinOcclusion,Translate,msImplicitSignin", "--disable-backgrounding-occluded-windows", "--disable-renderer-backgrounding", "--disable-background-timer-throttling"));
		// für Testläufe ohne Ton
		if (Boolean.getBoolean("henrysmod.stumm")) cmd.add("--mute-audio");
		// falls einer „unsichtbar“ nicht kennt, liegt sein Fenster wenigstens außerhalb vom Bildschirm
		if (!List.of("chrome", "edge", "brave", "chromium").contains(Browsers.id(exe))) cmd.add("--window-position=-32000,-32000");
		cmd.add("about:blank");
		Process p = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
		proc = p;
		long end = System.currentTimeMillis() + 20_000;
		List<String> lines = List.of();
		while (lines.size() < 2) {
			if (System.currentTimeMillis() > end) throw new java.io.IOException("keine Antwort vom Browser");
			if (me != run) throw new InterruptedException("abgebrochen");
			Thread.sleep(40);
			if (Files.exists(port)) lines = Files.readAllLines(port);
		}
		HttpClient http = HttpClient.newHttpClient();
		String target = null;
		while (target == null) {
			if (System.currentTimeMillis() > end) throw new java.io.IOException("keine Seite im Browser");
			String list = http.send(java.net.http.HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + lines.get(0).strip() + "/json/list")).build(), java.net.http.HttpResponse.BodyHandlers.ofString()).body();
			for (var e : JsonParser.parseString(list).getAsJsonArray()) if (e.getAsJsonObject().get("type").getAsString().equals("page") && e.getAsJsonObject().get("url").getAsString().equals("about:blank")) target = e.getAsJsonObject().get("webSocketDebuggerUrl").getAsString();
			if (target == null) Thread.sleep(50);
		}
		FRAMES.clear();
		ANSWERS.clear();
		queue = CompletableFuture.completedFuture(null);
		ws = http.newWebSocketBuilder().buildAsync(URI.create(target), new Ears(me)).get(10, TimeUnit.SECONDS);
		send("Page.enable", null);
		send("Page.setDownloadBehavior", obj("behavior", "deny"));
		send("Page.addScriptToEvaluateOnNewDocument", obj("source", SCRIPT));
		send("Target.setAutoAttach", obj("autoAttach", true, "waitForDebuggerOnStart", false, "flatten", true));
		send("Emulation.setFocusEmulationEnabled", obj("enabled", true));
		resize();
		asleep = false;
		fresh = true;
		if (me != run) throw new InterruptedException("abgebrochen");
		state = State.ON;
		go(url);
	}

	/** Reste vom letzten Mal (Spiel abgestürzt) freundlich schließen, sonst ist das Profil gesperrt. */
	static void closeOld(Path port) {
		try {
			if (!Files.exists(port)) return;
			List<String> l = Files.readAllLines(port);
			HttpClient http = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(1)).build();
			WebSocket old = http.newWebSocketBuilder().buildAsync(URI.create("ws://127.0.0.1:" + l.get(0).strip() + l.get(1).strip()), new WebSocket.Listener() {
			}).get(2, TimeUnit.SECONDS);
			old.sendText("{\"id\":1,\"method\":\"Browser.close\"}", true).get(1, TimeUnit.SECONDS);
			Thread.sleep(1200);
		} catch (Exception ignored) {
			// läuft nicht mehr: genau richtig
		}
		try {
			Files.deleteIfExists(port);
		} catch (Exception ignored) {
		}
	}

	/** Browser schließen (Anmeldungen bleiben im Profil gespeichert). */
	public static void stop() {
		run++;
		if (state == State.LOGIN) {
			state = State.OFF;
			return;
		}
		state = State.OFF;
		Process p = proc;
		quit();
		if (p != null) CompletableFuture.delayedExecutor(4, TimeUnit.SECONDS).execute(() -> end(p));
	}

	private static void quit() {
		if (ws != null) send("Browser.close", null);
		ws = null;
		proc = null;
		hasPic = false;
	}

	private static void kill() {
		Process p = proc;
		quit();
		if (p != null) end(p);
	}

	static void end(Process p) {
		if (!p.isAlive()) return;
		p.descendants().forEach(ProcessHandle::destroyForcibly);
		p.destroyForcibly();
	}

	/**
	 * Zum Anmelden dasselbe Profil als ganz normales Fenster öffnen: Passwörter gehen so nie durch die Mod.
	 * Sobald das Fenster zu ist, geht es im Spiel angemeldet weiter.
	 */
	public static void login() {
		window(url.isEmpty() ? "about:blank" : url);
	}

	/** Eigenen Browser übernehmen: erst bei Google anmelden (Chrome fragt dann, ob es das Konto nutzen soll), daneben warten schon die Anmeldeseiten. */
	public static void account() {
		window("https://accounts.google.com/", "https://www.twitch.tv/login", "https://www.tiktok.com/login");
	}

	private static void window(String... pages) {
		String exe = Browsers.chosen();
		if (exe == null || state == State.LOGIN || state == State.STARTING) return;
		int me = ++run;
		Process old = proc;
		quit();
		state = State.LOGIN;
		note = "";
		STARTER.execute(() -> {
			try {
				if (old != null && !old.waitFor(5, TimeUnit.SECONDS)) end(old);
				List<String> cmd = base(exe);
				if (Boolean.getBoolean("henrysmod.stumm")) cmd.addAll(List.of("--mute-audio", "--window-position=-4000,-4000"));
				cmd.add("--new-window");
				cmd.addAll(List.of(pages));
				Process p = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
				proc = p;
				p.waitFor();
				proc = null;
				if (me != run) return;
				state = State.OFF;
				if (!url.isEmpty()) MinecraftClient.getInstance().execute(() -> start(url));
			} catch (Exception e) {
				note = "Das Fenster ging nicht auf";
				if (me == run) state = State.FAILED;
			}
		});
	}

	// ------------------------------------------------------------ Nachrichten

	private static JsonObject obj(Object... kv) {
		JsonObject o = new JsonObject();
		for (int i = 0; i < kv.length; i += 2) {
			String k = (String) kv[i];
			switch (kv[i + 1]) {
				case Number n -> o.addProperty(k, n);
				case Boolean b -> o.addProperty(k, b);
				case com.google.gson.JsonElement e -> o.add(k, e);
				default -> o.addProperty(k, String.valueOf(kv[i + 1]));
			}
		}
		return o;
	}

	private static CompletableFuture<JsonObject> send(String method, JsonObject params) {
		return send(method, params, null);
	}

	private static synchronized CompletableFuture<JsonObject> send(String method, JsonObject params, String session) {
		WebSocket s = ws;
		CompletableFuture<JsonObject> f = new CompletableFuture<>();
		if (s == null) return f;
		int id = ++nextId;
		JsonObject o = obj("id", id, "method", method);
		if (params != null) o.add("params", params);
		if (session != null) o.addProperty("sessionId", session);
		ANSWERS.put(id, f);
		String text = o.toString();
		// immer nur eine Nachricht gleichzeitig, sonst wirft die Verbindung einen Fehler
		queue = queue.handle((x, e) -> null).thenCompose(x -> s.sendText(text, true));
		return f;
	}

	/** JavaScript in der Seite und in eingebetteten Playern ausführen. */
	private static void js(String code) {
		JsonObject p = obj("expression", "try{" + code + "}catch(e){}", "userGesture", true);
		send("Runtime.evaluate", p);
		for (String f : FRAMES) send("Runtime.evaluate", p, f);
	}

	private static final class Ears implements WebSocket.Listener {
		private final StringBuilder buf = new StringBuilder();
		private final int me;

		Ears(int me) {
			this.me = me;
		}

		@Override
		public CompletionStage<?> onText(WebSocket s, CharSequence d, boolean last) {
			buf.append(d);
			if (last) {
				String m = buf.toString();
				buf.setLength(0);
				try {
					if (me == run) message(m);
				} catch (Exception e) {
					LOG.debug("Holo-TV: Nachricht nicht verstanden", e);
				}
			}
			s.request(1);
			return null;
		}
	}

	private static void message(String m) {
		if (m.startsWith("{\"method\":\"Page.screencastFrame\"")) {
			// Bild: sofort bestätigen, damit das nächste kommt; ein noch nicht ausgepacktes altes entfällt
			int a = m.lastIndexOf("\"sessionId\":") + 12, b = a;
			while (Character.isDigit(m.charAt(b))) b++;
			send("Page.screencastFrameAck", obj("sessionId", Integer.parseInt(m.substring(a, b))));
			if (RAW.getAndSet(m) == null) DECODER.execute(HoloWeb::decode);
			return;
		}
		JsonObject o = JsonParser.parseString(m).getAsJsonObject();
		if (o.has("id")) {
			var f = ANSWERS.remove(o.get("id").getAsInt());
			if (f != null) f.complete(o);
			return;
		}
		JsonObject p = o.getAsJsonObject("params");
		switch (o.get("method").getAsString()) {
			case "Page.frameNavigated" -> {
				JsonObject f = p.getAsJsonObject("frame");
				if (f.has("parentId") || o.has("sessionId")) return;
				String u = f.get("url").getAsString();
				address(u);
				// die leere Startseite aus dem Verlauf nehmen, damit „zurück“ nicht dort landet
				if (fresh && u.startsWith("http")) {
					fresh = false;
					send("Page.resetNavigationHistory", null);
				}
				// nach dem Wechsel auf eine andere Seite muss die Übertragung neu beginnen
				cast(true);
				js("__holo.vol(" + volume() + ")");
			}
			case "Page.navigatedWithinDocument" -> {
				if (!o.has("sessionId")) send("Runtime.evaluate", obj("expression", "location.href", "returnByValue", true)).thenAccept(r -> address(value(r)));
			}
			case "Page.loadEventFired" -> cast(true);
			case "Page.javascriptDialogOpening" -> send("Page.handleJavaScriptDialog", obj("accept", p.get("type").getAsString().equals("beforeunload")));
			case "Target.attachedToTarget" -> {
				if (!p.getAsJsonObject("targetInfo").get("type").getAsString().equals("iframe")) return;
				String s = p.get("sessionId").getAsString();
				FRAMES.add(s);
				send("Page.enable", null, s);
				send("Page.addScriptToEvaluateOnNewDocument", obj("source", SCRIPT), s);
				send("Runtime.evaluate", obj("expression", SCRIPT + ";__holo.vol(" + volume() + ")"), s);
			}
			case "Target.detachedFromTarget" -> FRAMES.remove(p.get("sessionId").getAsString());
			case "Inspector.targetCrashed" -> {
				note = "Die Seite ist abgestürzt";
				kill();
				state = State.FAILED;
			}
			default -> {
			}
		}
	}

	private static String value(JsonObject r) {
		try {
			return r.getAsJsonObject("result").getAsJsonObject("result").get("value").getAsString();
		} catch (Exception e) {
			return "";
		}
	}

	private static void address(String u) {
		if (u.startsWith("http") && !Together.guest()) {
			url = u;
			Config.get().hoUrl = u;
		}
	}

	private static void cast(boolean on) {
		send("Page.stopScreencast", null);
		if (on && !asleep) send("Page.startScreencast", obj("format", "jpeg", "quality", 72, "maxWidth", w, "maxHeight", h, "everyNthFrame", 1));
	}

	// ------------------------------------------------------------ Bild

	private static void decode() {
		String m = RAW.getAndSet(null);
		if (m == null) return;
		ByteBuffer in = null;
		try {
			int a = m.indexOf("\"data\":\"") + 8, b = m.indexOf('"', a);
			byte[] jpg = Base64.getDecoder().decode(m.substring(a, b).getBytes(StandardCharsets.ISO_8859_1));
			in = MemoryUtil.memAlloc(jpg.length).put(jpg).flip();
			try (MemoryStack st = MemoryStack.stackPush()) {
				var iw = st.mallocInt(1);
				var ih = st.mallocInt(1);
				ByteBuffer px = STBImage.stbi_load_from_memory(in, iw, ih, st.mallocInt(1), 4);
				if (px != null) Together.frame(px, iw.get(0), ih.get(0));
				if (px != null) free(READY.getAndSet(new Pic(px, iw.get(0), ih.get(0))));
			}
		} catch (Exception e) {
			LOG.debug("Holo-TV: Bild kaputt", e);
		} finally {
			if (in != null) MemoryUtil.memFree(in);
		}
	}

	private static void free(Pic p) {
		if (p != null) STBImage.stbi_image_free(p.px);
	}

	/** Aktuelles Bild als Textur; null, solange noch nichts da ist. Hält die Seite wach, also nur aufrufen, wenn sie zu sehen ist. */
	public static Identifier texture() {
		Identifier o = Together.picture();
		if (o != null) return o;
		long now = Util.getMeasuringTimeMs();
		seen = now;
		Pic p = READY.getAndSet(null);
		if (p != null) {
			if (tex == null || tex.getImage() == null || tex.getImage().getWidth() != p.w || tex.getImage().getHeight() != p.h) {
				tex = new SmoothTexture("henrysmod holo-tv", new NativeImage(p.w, p.h, false));
				MinecraftClient.getInstance().getTextureManager().registerTexture(TEX, tex);
			}
			MemoryUtil.memCopy(MemoryUtil.memAddress(p.px), tex.getImage().imageId(), (long) p.w * p.h * 4);
			tex.upload();
			free(p);
			hasPic = state == State.ON;
			count++;
		}
		if (now - countMs >= 1000) {
			fps = count;
			count = 0;
			countMs = now;
		}
		return hasPic && state == State.ON && !Together.cover() ? TEX : null;
	}

	public static float ratio() {
		if (Together.picture() != null) return Together.ratio();
		int[] s = size();
		return s[0] / (float) s[1];
	}

	/** Vollbild an oder aus. */
	public static void full(boolean on) {
		full = on;
		resize();
	}

	private static int[] size() {
		if (full) {
			var win = MinecraftClient.getInstance().getWindow();
			int fw = Math.max(1, win.getFramebufferWidth()), fh = Math.max(1, win.getFramebufferHeight());
			int y = Config.get().hoFormat == 1 ? 720 : Math.max(720, Math.min(1080, fh));
			return new int[]{Math.max(320, Math.min(2560, Math.round(y * fw / (float) fh))) / 2 * 2, y};
		}
		return SIZES[Math.floorMod(Config.get().hoFormat, SIZES.length)];
	}

	/** Seitengröße aus den Einstellungen übernehmen. */
	public static void resize() {
		int[] s = size();
		w = s[0];
		h = s[1];
		send("Emulation.setDeviceMetricsOverride", obj("width", w, "height", h, "deviceScaleFactor", 1, "mobile", false));
		cast(true);
	}

	// ------------------------------------------------------------ Bedienen

	private static String volume() {
		return String.format(Locale.ROOT, "%.3f", Math.max(0, Math.min(1, Config.get().hoVolume)));
	}

	/** Prozess vom Browser, 0 = aus. */
	static long pid() {
		Process p = proc;
		return p == null ? 0 : p.pid();
	}

	public static void applyVolume() {
		Together.volume();
		js("__holo.vol(" + volume() + ")");
	}

	private static void go(String address) {
		if (address.startsWith("https://") || address.startsWith("http://")) send("Page.navigate", obj("url", address));
	}

	public static void back() {
		if (Together.locked()) return;
		js("history.back()");
	}

	public static void forward() {
		if (Together.locked()) return;
		js("history.forward()");
	}

	public static void reload() {
		if (Together.locked()) return;
		if (state == State.ON) send("Page.reload", null);
		else open(url);
	}

	/** Video anhalten oder weiterlaufen lassen. */
	public static void pause() {
		if (Together.locked()) return;
		js("__holo.toggle()");
	}

	/** Im Video vor- oder zurückspulen. */
	public static void seek(int sec) {
		if (Together.locked()) return;
		if (state != State.ON) return;
		ask("(()=>{const v=[...document.querySelectorAll('video')].sort((a,b)=>b.clientWidth*b.clientHeight-a.clientWidth*a.clientHeight)[0];if(!v||!isFinite(v.duration))return 'kein';v.currentTime=Math.max(0,Math.min(v.duration-.1,v.currentTime+" + sec + "));return 'ok'})()")
			.thenAccept(r -> {
				if (!r.equals("ok")) Holo.say("Hier läuft kein Video zum Spulen");
			});
	}

	/** Nächstes oder voriges Video; ohne Endlos-Liste der Weiter-Knopf der Seite oder eine Seite zurück. */
	public static void skip(int dir) {
		if (Together.locked()) return;
		if (state != State.ON) return;
		if (feed()) step(dir);
		else if (dir < 0) back();
		else ask("(()=>{const e=document.querySelector('.ytp-next-button');if(!e||!e.offsetParent)return 'kein';e.click();return 'ok'})()").thenAccept(r -> {
			if (!r.equals("ok")) Holo.say("Hier gibt es kein nächstes Video");
		});
	}

	/** Steht der Cursor auf der Seite gerade in einem Textfeld? */
	public static void typing(java.util.function.Consumer<Boolean> then) {
		if (state != State.ON) return;
		ask("(()=>{let e=document.activeElement;while(e&&e.shadowRoot&&e.shadowRoot.activeElement)e=e.shadowRoot.activeElement;return String(!!e&&(e.isContentEditable||/^(INPUT|TEXTAREA|SELECT|IFRAME)$/.test(e.tagName)))})()").thenAccept(r -> then.accept(r.equals("true")));
	}

	/** Nur das Video zeigen, noch mal = wieder die ganze Seite. */
	public static void onlyVideo() {
		if (Together.locked()) return;
		js("__holo.full()");
	}

	/** Zeigt Google gerade die Frage „Ich bin kein Roboter“? Das muss der Spieler selbst anklicken. */
	public static boolean robot() {
		return url.matches("https://www\\.google\\.[a-z.]+/sorry/.*");
	}

	/** Text aus dem Adressfeld: Adresse oder Suche. */
	public static String parse(String s) {
		s = s.strip();
		if (s.isEmpty()) return "";
		if (s.matches("(?i)https?://\\S+")) return s;
		if (s.matches("(?i)[a-z0-9-]+(\\.[a-z0-9-]+)+(:\\d+)?([/?#]\\S*)?")) return "https://" + s;
		return "https://www.google.com/search?q=" + java.net.URLEncoder.encode(s, StandardCharsets.UTF_8);
	}

	private static int buttons;

	/** Maus; u und v von 0 bis 1 auf der Seite. */
	public static void mouse(String type, float u, float v, int button, int clicks, int mods) {
		if (Together.blocked()) return;
		int bit = button == 0 ? 1 : button == 1 ? 2 : 4;
		if (type.equals("mousePressed")) buttons |= bit;
		if (type.equals("mouseReleased")) buttons &= ~bit;
		String name = type.equals("mouseMoved") ? (buttons & 1) != 0 ? "left" : "none" : button == 0 ? "left" : button == 1 ? "right" : "middle";
		send("Input.dispatchMouseEvent", obj("type", type, "x", u * w, "y", v * h, "button", name, "buttons", buttons, "clickCount", clicks, "modifiers", mods(mods)));
	}

	public static void wheel(float u, float v, double dx, double dy) {
		if (Together.blocked()) return;
		send("Input.dispatchMouseEvent", obj("type", "mouseWheel", "x", u * w, "y", v * h, "deltaX", -dx * 110, "deltaY", -dy * 110));
	}

	// ------------------------------------------------------------ Weiterscrollen, Liken, Autoscroller

	private static long stepMs, pollMs;
	private static int stepNo;
	private static boolean asking;

	/** Seiten, auf denen ein Video nach dem anderen kommt: TikTok und YouTube Shorts. */
	public static boolean feed() {
		String u = url.replaceFirst("[?#].*$", "").replaceFirst("^https?://(www\\.|m\\.)?", "");
		return u.startsWith("youtube.com/shorts") || u.matches("tiktok\\.com(/[a-z]{2}(-[A-Za-z]+)?)?(/(foryou|following|friends))?/?") || u.matches("tiktok\\.com/@[^/]+/(video|photo)/.*");
	}

	static CompletableFuture<String> ask(String code) {
		return send("Runtime.evaluate", obj("expression", code, "returnByValue", true, "userGesture", true)).thenApply(HoloWeb::value);
	}

	private static void later(int ms, Runnable r) {
		CompletableFuture.delayedExecutor(ms, TimeUnit.MILLISECONDS).execute(r);
	}

	private static void tap(int key) {
		key(true, key, 0, 0);
		key(false, key, 0, 0);
	}

	/** Mausrad beim Laufen: auf TikTok und Shorts genau ein Video weiter, sonst normal scrollen. */
	public static void scroll(float u, float v, double amount) {
		if (state != State.ON || amount == 0) return;
		if (feed()) step(amount < 0 ? 1 : -1);
		else wheel(u, v, 0, amount);
	}

	/** Nächstes (1) oder voriges (-1) Video. Klappt die Pfeiltaste nicht, dann der Knopf der Seite, dann das Mausrad. */
	public static void step(int dir) {
		if (Together.locked()) return;
		long now = Util.getMeasuringTimeMs();
		if (state != State.ON || now - stepMs < 450) return;
		stepMs = now;
		int me = ++stepNo;
		ask("__holo.pre()").thenAccept(old -> {
			tap(dir > 0 ? 264 : 265);
			later(900, () -> check(me, old, () -> {
				js("__holo.press(" + dir + ")");
				later(900, () -> check(me, old, () -> {
					wheel(0.5f, 0.5f, 0, -6 * dir);
					later(900, () -> {
						if (me == stepNo) js("__holo.post()");
					});
				}));
			}));
		});
	}

	private static void check(int me, String old, Runnable still) {
		if (me != stepNo || state != State.ON) return;
		ask("__holo.id()").thenAccept(id -> {
			if (me != stepNo) return;
			if (id.equals(old)) still.run();
			else js("__holo.post()");
		});
	}

	/** Herz drücken; noch mal = wieder wegnehmen. */
	public static void like() {
		if (Together.locked()) return;
		if (state != State.ON) return;
		ask("__holo.like()").thenAccept(old -> {
			if (old.equals("kein") || old.isEmpty()) {
				Holo.say("Hier gibt es kein Herz");
				return;
			}
			later(900, () -> ask("__holo.liked()").thenAccept(v -> Holo.say(v.equals("true") ? "♥ Geliked" : old.equals("true") ? "Like weggenommen" : "Zum Liken musst du dort angemeldet sein")));
		});
	}

	private static void auto(long now) {
		if (!Config.get().hoAuto || Together.guest() || asleep || asking || now - pollMs < 250 || !feed()) return;
		pollMs = now;
		asking = true;
		ask("__holo.next()").orTimeout(3, TimeUnit.SECONDS).whenComplete((r, e) -> {
			asking = false;
			if ("1".equals(r)) step(1);
		});
	}

	/** GLFW: Umschalt 1, Strg 2, Alt 4 -> Browser: Alt 1, Strg 2, Umschalt 8. */
	private static int mods(int g) {
		return ((g & 1) != 0 ? 8 : 0) | (g & 2) | ((g & 4) != 0 ? 1 : 0);
	}

	/** GLFW-Taste, Windows-Code, Name im Browser. */
	private static final Object[][] KEYS = {{257, 13, "Enter"}, {335, 13, "Enter"}, {259, 8, "Backspace"}, {258, 9, "Tab"}, {261, 46, "Delete"}, {262, 39, "ArrowRight"}, {263, 37, "ArrowLeft"}, {264, 40, "ArrowDown"}, {265, 38, "ArrowUp"},
		{266, 33, "PageUp"}, {267, 34, "PageDown"}, {268, 36, "Home"}, {269, 35, "End"}, {32, 32, " "}};

	public static void key(boolean down, int key, int scan, int mods) {
		if (Together.blocked()) return;
		boolean ctrl = (mods & 2) != 0 && (mods & 4) == 0;
		int vk = 0;
		String name = "";
		for (Object[] k : KEYS) if ((int) k[0] == key) {
			vk = (int) k[1];
			name = (String) k[2];
		}
		if (vk == 0) {
			// Buchstabe nach dem eigenen Tastaturlayout, damit Z und Y stimmen
			String n = org.lwjgl.glfw.GLFW.glfwGetKeyName(key, scan);
			if (n == null || n.length() != 1 || !Character.isLetterOrDigit(n.charAt(0)) || n.charAt(0) > 'z') return;
			name = n;
			vk = Character.toUpperCase(n.charAt(0));
		}
		if (ctrl && down) {
			var kb = MinecraftClient.getInstance().keyboard;
			switch (vk) {
				case 'V' -> {
					send("Input.insertText", obj("text", kb.getClipboard()));
					return;
				}
				case 'C', 'X' -> {
					send("Runtime.evaluate", obj("expression", "(()=>{const a=document.activeElement;return a&&typeof a.selectionStart==='number'&&a.type!=='password'?a.value.slice(a.selectionStart,a.selectionEnd):String(getSelection())})()", "returnByValue", true)).thenAccept(r -> {
						String t = value(r);
						if (!t.isEmpty()) MinecraftClient.getInstance().execute(() -> kb.setClipboard(t));
					});
					if (vk == 'C') return;
				}
				default -> {
				}
			}
		}
		JsonObject o = obj("type", down ? "rawKeyDown" : "keyUp", "windowsVirtualKeyCode", vk, "key", name, "code", code(vk, name), "modifiers", mods(mods));
		if (ctrl && down && (vk == 'A' || vk == 'X' || vk == 'Z')) {
			JsonArray c = new JsonArray();
			c.add(vk == 'A' ? "selectAll" : vk == 'X' ? "cut" : "undo");
			o.add("commands", c);
		}
		send("Input.dispatchKeyEvent", o);
		if (down && vk == 13) send("Input.dispatchKeyEvent", obj("type", "char", "text", "\r", "key", "Enter", "windowsVirtualKeyCode", 13, "modifiers", mods(mods)));
	}

	private static String code(int vk, String name) {
		return vk == 32 ? "Space" : vk >= 'A' && vk <= 'Z' ? "Key" + (char) vk : vk >= '0' && vk <= '9' ? "Digit" + (char) vk : name;
	}

	public static void type(String text) {
		if (Together.blocked()) return;
		send("Input.dispatchKeyEvent", obj("type", "char", "text", text));
	}

	// ------------------------------------------------------------ Jeden Tick

	public static void tick() {
		if (state != State.ON) return;
		long now = Util.getMeasuringTimeMs();
		Process p = proc;
		WebSocket s = ws;
		// manche Browser starten sich selbst neu und der erste Prozess endet: erst wenn auch die Verbindung weg ist, ist er wirklich aus
		if (p != null && !p.isAlive() && (s == null || s.isInputClosed())) {
			quit();
			run++;
			note = "Der Browser wurde beendet";
			state = State.FAILED;
			return;
		}
		if (!Config.on("holo") || now - seen > IDLE) {
			stop();
			return;
		}
		boolean hide = now - seen > SEEN;
		if (hide != asleep) {
			asleep = hide;
			js(hide ? "__holo.sleep()" : "__holo.wake()");
			cast(!hide);
		}
		auto(now);
		if (now - beat > 3000) {
			beat = now;
			js("__holo.t=Date.now()");
			send("Runtime.evaluate", obj("expression", "document.title", "returnByValue", true)).thenAccept(r -> title = value(r));
		}
	}

	/** Spiel wird beendet. */
	public static void shutdown() {
		Together.shutdown();
		Process p = state == State.LOGIN ? null : proc;
		run++;
		state = State.OFF;
		quit();
		try {
			if (p != null && !p.waitFor(2500, TimeUnit.MILLISECONDS)) end(p);
		} catch (Exception ignored) {
		}
	}
}
