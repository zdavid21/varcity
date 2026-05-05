package hack.skate.client.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import hack.skate.client.core.ClientProfile;
import hack.skate.client.core.util.HardwareInfo;
import hack.skate.client.core.guard.RuntimeGuard;
import hack.skate.client.security.config.ConfigWrapper;
import hack.skate.client.security.config.JsonUtils;
import hack.skate.client.security.crypto.AESUtil;
import hack.skate.client.security.settings.SettingsManager;
import hack.skate.client.security.theme.Theme;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

public class ConnectionManager {
    /**
     * Shown on {@link AuthScreen} when HTTP login fails — no need to dig through Feather launch logs unless debugging.
     */
    private static volatile String lastLoginFeedbackForUi = "";

    /** Looks like a normal desktop Chrome request (some hosts only allow browser UA). */
    private static final String BROWSER_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    /**
     * Shared jar so warm-up GET + POST see the same cookies (when the host sets them without JS).
     */
    private static final CookieManager SITE_LOGIN_COOKIE_JAR = new CookieManager(null, CookiePolicy.ACCEPT_ALL);

    /**
     * Set from {@code config/skate/auth.properties} during {@link #buildLoginSiteBases()} (default {@code false}).
     * When {@code true}, HTTPS to login endpoints skips certificate/hostname verification — use only if PKIX fails
     * and you cannot fix the server chain.
     */
    private static boolean SITE_LOGIN_RELAXED_TLS = false;

    /**
     * Tried in order until one returns JSON {@code ok:true}. HTTPS then matching HTTP — some hosts differ by scheme.
     */
    private static final String[] LOGIN_SITE_BASES = buildLoginSiteBases();

    private static Properties loadSkateAuthProperties() {
        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("skate").resolve("auth.properties");
            if (!Files.isRegularFile(file)) {
                return null;
            }
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(file)) {
                p.load(in);
            }
            return p;
        } catch (Exception e) {
            return null;
        }
    }

    private static String[] buildLoginSiteBases() {
        /*
         Never use /auth/ on InfinityFree-style hosts — it often returns HTML+JS antibot (HTTP 200, not JSON).
         Default: domain root + www. Override via config/skate/auth.properties.
         */
        LinkedHashSet<String> origins = new LinkedHashSet<>(8);
        SITE_LOGIN_RELAXED_TLS = false;
        Properties authProps = loadSkateAuthProperties();
        boolean replaceDefaults = false;
        if (authProps != null) {
            replaceDefaults = Boolean.parseBoolean(authProps.getProperty("replace_defaults", "false").trim());
            SITE_LOGIN_RELAXED_TLS = Boolean.parseBoolean(authProps.getProperty("relaxed_site_tls", "false").trim());
            String raw = authProps.getProperty("login_origins", "").trim();
            if (!raw.isEmpty()) {
                for (String piece : raw.split(",")) {
                    String o = piece.trim().replaceAll("/+$", "");
                    if (!o.isEmpty()) {
                        origins.add(o);
                    }
                }
            }
        }
        if (replaceDefaults && origins.isEmpty()) {
            replaceDefaults = false;
        }
        if (!replaceDefaults) {
            origins.add("https://varcity.lol");
            origins.add("https://www.varcity.lol");
        }
        List<String> out = new ArrayList<>(origins.size() * 2);
        for (String o : origins) {
            String base = o.trim().replaceAll("/+$", "");
            if (base.isEmpty()) {
                continue;
            }
            out.add(base);
            if (base.startsWith("https://")) {
                out.add("http://" + base.substring(8));
            }
        }
        return out.toArray(new String[0]);
    }

    /**
     * {@code .minecraft/config/skate/auth.properties} — optional overrides.
     * <pre>
     * login_origins=https://auth-proxy.example.com
     * replace_defaults=false
     * # Default false: use JVM PKIX. Set true only if HTTPS fails with PKIX path errors and you cannot fix the chain:
     * relaxed_site_tls=false
     * </pre>
     */
    private static final HttpClient SITE_LOGIN_HTTP = createSiteLoginHttpClient();

    private static HttpClient createSiteLoginHttpClient() {
        HttpClient.Builder builder = HttpClient.newBuilder()
            .cookieHandler(SITE_LOGIN_COOKIE_JAR)
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL);
        if (!SITE_LOGIN_RELAXED_TLS) {
            return builder.build();
        }
        try {
            TrustManager[] trustAll = new TrustManager[]{new X509TrustManager() {
                @Override
                public void checkClientTrusted(X509Certificate[] chain, String authType) {
                }

                @Override
                public void checkServerTrusted(X509Certificate[] chain, String authType) {
                }

                @Override
                public X509Certificate[] getAcceptedIssuers() {
                    return new X509Certificate[0];
                }
            }};
            SSLContext ssl = SSLContext.getInstance("TLS");
            ssl.init(null, trustAll, new SecureRandom());
            SSLParameters sslParams = ssl.getDefaultSSLParameters();
            sslParams.setEndpointIdentificationAlgorithm(null);
            return builder.sslContext(ssl).sslParameters(sslParams).build();
        } catch (GeneralSecurityException e) {
            return HttpClient.newBuilder()
                .cookieHandler(SITE_LOGIN_COOKIE_JAR)
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        }
    }

    private static String originFromLoginUrl(String loginPhpAbsoluteUrl) {
        URI u = URI.create(loginPhpAbsoluteUrl);
        String host = u.getHost();
        if (host == null) {
            return "";
        }
        int port = u.getPort();
        String scheme = u.getScheme();
        if (scheme == null) {
            scheme = "https";
        }
        if (port != -1) {
            return scheme + "://" + host + ":" + port;
        }
        return scheme + "://" + host;
    }

    /**
     * GET home + GET login script; reads bodies so we can answer InfinityFree-style slowAES pages and store {@code __test}.
     */
    private static void warmSiteLoginSession(String loginPhpAbsoluteUrl) {
        String origin = ConnectionManager.originFromLoginUrl(loginPhpAbsoluteUrl);
        if (origin.isEmpty()) {
            return;
        }
        try {
            HttpRequest home = HttpRequest.newBuilder()
                .uri(URI.create(origin + "/"))
                .timeout(Duration.ofSeconds(12))
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .GET()
                .build();
            HttpResponse<String> homeResp = SITE_LOGIN_HTTP.send(home, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            tryInfinityFreeCookieChallenge(homeResp.body(), URI.create(origin + "/"));
        } catch (Exception ignored) {
        }
        try {
            HttpRequest probe = HttpRequest.newBuilder()
                .uri(URI.create(loginPhpAbsoluteUrl))
                .timeout(Duration.ofSeconds(12))
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("Referer", origin + "/")
                .GET()
                .build();
            HttpResponse<String> probeResp = SITE_LOGIN_HTTP.send(probe, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            tryInfinityFreeCookieChallenge(probeResp.body(), URI.create(loginPhpAbsoluteUrl));
        } catch (Exception ignored) {
        }
    }

    /**
     * InfinityFree (and clones) embed AES constants in HTML; browsers run JS to set {@code __test}. We reproduce that
     * so the following POST can receive JSON.
     */
    private static boolean looksLikeInfinityFreeSlowAesHtml(String html) {
        if (html == null || html.length() < 120) {
            return false;
        }
        String h = html.toLowerCase(Locale.ROOT);
        return h.contains("tonumbers")
            && (h.contains("__test") || h.contains("slowaes") || h.contains("security check") || h.contains("document.cookie"));
    }

    private static String firstNonNullHex(String html, String... markers) {
        for (String m : markers) {
            String h = extractInfinityFreeHexQuoted(html, m);
            if (h != null) {
                return h;
            }
        }
        return null;
    }

    private static String extractInfinityFreeHexQuoted(String html, String marker) {
        int idx = html.toLowerCase(Locale.ROOT).indexOf(marker.toLowerCase(Locale.ROOT));
        if (idx == -1) {
            return null;
        }
        int searchStart = idx + marker.length();
        while (searchStart < html.length()) {
            char ch = html.charAt(searchStart);
            if (ch == ' ' || ch == '\t' || ch == '\r' || ch == '\n' || ch == '(') {
                searchStart++;
                continue;
            }
            break;
        }
        int quoteStart = -1;
        for (int i = searchStart; i < html.length(); i++) {
            char c = html.charAt(i);
            if (c == '\\' && i + 1 < html.length() && html.charAt(i + 1) == '"') {
                quoteStart = i + 1;
                break;
            }
            if (c == '"') {
                quoteStart = i;
                break;
            }
        }
        if (quoteStart == -1 || quoteStart >= html.length() - 1) {
            return null;
        }
        int quoteEnd = -1;
        for (int i = quoteStart + 1; i < html.length(); i++) {
            char c = html.charAt(i);
            if (c == '"' && html.charAt(i - 1) != '\\') {
                quoteEnd = i;
                break;
            }
        }
        if (quoteEnd == -1) {
            return null;
        }
        String value = html.substring(quoteStart + 1, quoteEnd).replace("\\", "");
        if (!value.matches("[0-9a-fA-F]+")) {
            return null;
        }
        return value.toLowerCase(Locale.ROOT);
    }

    private static byte[] infinityFreeHexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte)((Character.digit(hex.charAt(i), 16) << 4) + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    private static String infinityFreeBytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        }
        return sb.toString();
    }

    private static String infinityFreeDecryptSlowAesCookieHex(byte[] ciphertext, byte[] key, byte[] iv) throws Exception {
        try {
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
            byte[] decrypted = cipher.doFinal(ciphertext);
            return infinityFreeBytesToHex(decrypted);
        } catch (Exception e) {
            Cipher cipher = Cipher.getInstance("AES/CBC/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
            byte[] decrypted = cipher.doFinal(ciphertext);
            int paddingLen = decrypted[decrypted.length - 1] & 0xff;
            if (paddingLen > 0 && paddingLen <= 16 && decrypted.length > paddingLen) {
                byte[] unpadded = new byte[decrypted.length - paddingLen];
                System.arraycopy(decrypted, 0, unpadded, 0, unpadded.length);
                return infinityFreeBytesToHex(unpadded);
            }
            return infinityFreeBytesToHex(decrypted);
        }
    }

    private static boolean tryInfinityFreeCookieChallenge(String html, URI cookieUri) {
        if (!looksLikeInfinityFreeSlowAesHtml(html)) {
            return false;
        }
        try {
            String aHex = firstNonNullHex(html, "a=toNumbers", "a = toNumbers");
            String bHex = firstNonNullHex(html, "b=toNumbers", "b = toNumbers");
            String cHex = firstNonNullHex(html, "c=toNumbers", "c = toNumbers");
            if (aHex == null || bHex == null || cHex == null) {
                return false;
            }
            byte[] key = infinityFreeHexToBytes(aHex);
            byte[] iv = infinityFreeHexToBytes(bHex);
            byte[] ciphertext = infinityFreeHexToBytes(cHex);
            String cookieHex = infinityFreeDecryptSlowAesCookieHex(ciphertext, key, iv);
            String host = cookieUri.getHost();
            if (host == null || host.isEmpty()) {
                return false;
            }
            HttpCookie cookie = new HttpCookie("__test", cookieHex);
            cookie.setDomain(host);
            cookie.setPath("/");
            cookie.setVersion(0);
            SITE_LOGIN_COOKIE_JAR.getCookieStore().add(cookieUri, cookie);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean looksLikeAntibotHtml(String body) {
        if (body == null || body.isBlank()) {
            return false;
        }
        String head = body.stripLeading();
        String lower = head.length() > 400 ? head.substring(0, 400).toLowerCase(Locale.ROOT) : head.toLowerCase(Locale.ROOT);
        return lower.startsWith("<html") || lower.startsWith("<!doctype html") || lower.contains("<script");
    }

    private static final String HOST = "185.27.134.111";
    private static final int PORT = 21;
    public static ConnectionManager instance = new ConnectionManager();
    private RuntimeGuard sm = new RuntimeGuard();
    private volatile Socket socket;
    private volatile DataInputStream in;
    private volatile DataOutputStream out;
    private volatile boolean running;
    private Thread connectThread;
    private Thread listenThread;
    private Thread sendThread;
    private final BlockingQueue<String> sendQueue = new LinkedBlockingQueue<String>();

    public void start() {
        this.startConnectThread();
        this.startListenThread();
        this.startSendThread();
    }

    public boolean isConnectedTo(String ip, int port) {
        return this.socket != null && this.socket.isConnected() && !this.socket.isClosed() && this.socket.getPort() == port && (this.socket.getInetAddress().getHostAddress().equals(ip) || this.socket.getInetAddress().getHostName().equalsIgnoreCase(ip));
    }

    public void startConnectThread() {
        this.connectThread = new Thread(() -> {
            while (!this.running) {
                try {
                    this.socket = new Socket(HOST, 2098);
                    this.socket.setKeepAlive(true);
                    this.in = new DataInputStream(this.socket.getInputStream());
                    this.out = new DataOutputStream(this.socket.getOutputStream());
                    this.running = true;
                    break;
                }
                catch (Exception e) {
                    ConnectionManager.sleep(3000L);
                }
            }
        }, "Connect-Thread");
        this.connectThread.setDaemon(true);
        this.connectThread.start();
    }

    private void startListenThread() {
        this.listenThread = new Thread(() -> {
            while (true) {
                if (!this.running || this.socket == null || this.socket.isClosed()) {
                    ConnectionManager.sleep(1000L);
                    continue;
                }
                try {
                    int length = this.in.readInt();
                    if (length <= 0) continue;
                    String encrypted = this.in.readUTF();
                    String json = new AESUtil(this.generateKey()).decrypt(encrypted);
                    if (json == null || json.isBlank()) continue;
                    this.handleServerMessage(json);
                    continue;
                }
                catch (Exception e) {
                    this.resetConnection();
                    continue;
                }
            }
        }, "Listen-Thread");
        this.listenThread.setDaemon(true);
        this.listenThread.start();
    }

    private void startSendThread() {
        this.sendThread = new Thread(() -> {
            while (true) {
                try {
                    while (true) {
                        String plain = this.sendQueue.take();
                        if (!this.running || this.socket == null || this.socket.isClosed() || this.out == null) {
                            this.sendQueue.offer(plain);
                            this.resetConnection();
                            ConnectionManager.sleep(1000L);
                            continue;
                        }
                        this.sm.blockPrint();
                        AESUtil aes = new AESUtil(this.generateKey());
                        String encrypted = aes.encrypt(plain);
                        this.out.writeInt(encrypted.length());
                        this.out.writeUTF(encrypted);
                        this.out.flush();
                        this.sm.unblockPrint();
                    }
                }
                catch (InterruptedException ie) {
                }
                catch (Exception e) {
                    this.resetConnection();
                    continue;
                }
            }
        }, "Send-Thread");
        this.sendThread.setDaemon(true);
        this.sendThread.start();
    }

    public void sendPacket(Object packet) {
        String json = JsonUtils.gson.toJson(packet);
        this.sendQueue.offer(json);
    }

    private void resetConnection() {
        this.running = false;
        this.close();
        ConnectionManager.sleep(1000L);
        this.startConnectThread();
    }

    public void close() {
        try {
            if (this.socket != null) {
                this.socket.close();
            }
            if (this.in != null) {
                this.in.close();
            }
            if (this.out != null) {
                this.out.close();
            }
        }
        catch (Exception e) {
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        }
        catch (InterruptedException interruptedException) {
            // empty catch block
        }
    }

    private String generateKey() throws Exception {
        long segment = Instant.now().getEpochSecond() / 1800L;
        String input = HardwareInfo.getNetworkAdress() + "a@jfa" + segment;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("a@jfa".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }

    private void handleServerMessage(String json) {
        JsonObject resp = JsonParser.parseString(json).getAsJsonObject();
        String type = resp.has("id") && resp.has("sessionId") ? "auth" : (resp.has("settings") ? "settings" : (resp.has("theme") ? "theme" : (resp.has("status") && "error".equalsIgnoreCase(resp.get("status").getAsString()) ? "error" : (resp.has("config") && resp.get("config").isJsonObject() ? "config" : (resp.has("list") && resp.get("list").isJsonArray() ? "configlist" : (resp.has("message") && resp.get("message").isJsonPrimitive() ? "irc" : "unknown"))))));
        switch (type) {
            case "auth": {
                String uid = resp.get("id").getAsString();
                String sid = resp.get("sessionId").getAsString();
                TokenStore.createInstance((String)ClientProfile.USERNAME.getValue(), uid, HardwareInfo.getWindowsHwid(), sid);
                RuntimeGuard.e = true;
                ClientProfile.PLAN.setValue(resp.has("plan") ? resp.get("plan").getAsString() : "");
                ClientProfile.USERID.setValue(uid);
                ClientProfile.GUIKEY.setValue(345);
                ConnectionManager.sleep(3000L);
                this.sendGetTheme();
                this.sendGetSettings();
                this.sm.unblockPrint();
                break;
            }
            case "configlist": {
                JsonArray list = resp.getAsJsonArray("list");
                ArrayList<ConfigWrapper> wrappers = new ArrayList<ConfigWrapper>();
                for (JsonElement el : list) {
                    JsonObject item = el.getAsJsonObject();
                    String user = item.get("user").getAsString();
                    String name = item.get("name").getAsString();
                    String id = item.get("id").getAsString();
                    String description = item.get("description").getAsString();
                    wrappers.add(new ConfigWrapper(user, name, description, id, "", new JsonObject()));
                    ClientProfile.configs.put(name, (ConfigWrapper)wrappers.get(wrappers.size() - 1));
                }
                break;
            }
            case "settings": {
                JsonElement raw = resp.get("settings");
                JsonObject settingsJson = raw.isJsonObject() ? raw.getAsJsonObject() : JsonParser.parseString(raw.getAsString()).getAsJsonObject();
                SettingsManager.loadsettings(settingsJson.toString());
                break;
            }
            case "theme": {
                JsonElement raw = resp.get("theme");
                JsonObject themeJson = raw.isJsonObject() ? raw.getAsJsonObject() : JsonParser.parseString(raw.getAsString()).getAsJsonObject();
                Theme.loadTheme(themeJson.toString());
                break;
            }
            case "irc": {
                String msg = resp.get("message").getAsString();
                ClientProfile.ircMessages.computeIfAbsent("IRC", k -> new ArrayList()).add(msg);
                break;
            }
            case "config": {
                JsonObject outerObj;
                JsonElement innerConfig;
                JsonElement outerConfig = resp.get("config");
                if (outerConfig == null || !outerConfig.isJsonObject() || (innerConfig = (outerObj = outerConfig.getAsJsonObject()).get("config")) == null || !innerConfig.isJsonObject()) break;
                JsonObject settingsOnly = innerConfig.getAsJsonObject();
                SettingsManager.loadsettings(settingsOnly.toString());
                break;
            }
            case "error": {
                break;
            }
        }
    }

    public static String getLoginFeedbackHint() {
        String s = lastLoginFeedbackForUi;
        return s == null ? "" : s;
    }

    private static void setLoginFeedbackUi(String message) {
        if (message == null || message.isBlank()) {
            lastLoginFeedbackForUi = "";
            return;
        }
        lastLoginFeedbackForUi =
            message.length() <= 420 ? message : message.substring(0, 417) + "\u2026";
    }

    private static String shortPublicUrl(String fullUrl) {
        if (fullUrl == null) {
            return "";
        }
        return fullUrl.replaceFirst("^https?://", "");
    }

    /**
     * @return true only if session was applied and {@link RuntimeGuard#e} is set inside {@link #applyLoginResponse}.
     */
    public boolean sendLoginRequest(String username) {
        ConnectionManager.setLoginFeedbackUi("");
        String trimmed = username == null ? "" : username.trim();
        if (trimmed.isEmpty()) {
            ConnectionManager.setLoginFeedbackUi("Enter your site username or license key.");
            return false;
        }
        try {
            String hwid = HardwareInfo.getWindowsHwid();
            if (hwid == null || hwid.isBlank()) {
                ConnectionManager.setLoginFeedbackUi("Could not read hardware ID. Windows is required.");
                return false;
            }
            JsonObject common = new JsonObject();
            common.addProperty("hwid", hwid);
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc != null && mc.getSession() != null) {
                common.addProperty("uuid", mc.getSession().getUuidOrNull() != null ? mc.getSession().getUuidOrNull().toString() : "");
                common.addProperty("mcname", mc.getSession().getUsername());
            } else {
                common.addProperty("uuid", "");
                common.addProperty("mcname", "");
            }
            common.addProperty("clientbrand", "fabric");

            JsonObject loginBody = common.deepCopy();
            loginBody.addProperty("username", trimmed);
            if (this.looksLikeLicenseKey(trimmed)) {
                loginBody.addProperty("license", trimmed);
                loginBody.addProperty("key", trimmed);
            }

            if (!this.postLoginTryingAllBases(loginBody)) {
                String fb = ConnectionManager.getLoginFeedbackHint();
                if (fb.isBlank()) {
                    ConnectionManager.setLoginFeedbackUi(
                        "No JSON from any URL (often InfinityFree HTML antibot). Try epizy direct URL or paid host for /api/client/login.php."
                    );
                } else {
                    ConnectionManager.setLoginFeedbackUi(fb);
                }
                return false;
            }
            return true;
        }
        catch (Exception e) {
            ConnectionManager.setLoginFeedbackUi("Error: " + e.getMessage());
            return false;
        }
    }

    private boolean looksLikeLicenseKey(String value) {
        if (value == null) {
            return false;
        }
        String t = value.trim();
        if (t.matches("(?i)[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}")) {
            return true;
        }
        String compact = t.replaceAll("[\\s\\-]", "").toUpperCase(Locale.ROOT);
        return compact.length() == 16 && compact.matches("[0-9A-F]+");
    }

    private static String clipBody(String s, int max) {
        if (s == null) {
            return "";
        }
        String t = s.replace("\r\n", " ").replace("\n", " ");
        return t.length() <= max ? t : t.substring(0, max) + "...";
    }

    private static String loginApiUrl(String siteBase) {
        String b = siteBase.trim().replaceAll("/+$", "");
        return b + "/api/client/login.php";
    }

    private boolean postLoginTryingAllBases(JsonObject loginBody) {
        for (String base : LOGIN_SITE_BASES) {
            String url = ConnectionManager.loginApiUrl(base);
            if (this.postSiteAuthExpectOk(url, loginBody)) {
                return true;
            }
        }
        return false;
    }

    private void logAuthAttemptFailure(String requestUrl, int status, String body) {
        String clip = clipBody(body, 520);
        JsonObject j = this.tryParseOkJson(body != null ? body : "");
        String serverMsg = "";
        try {
            if (j != null && j.has("msg") && !j.get("msg").isJsonNull()) {
                serverMsg = j.get("msg").getAsString();
            }
        } catch (RuntimeException ignored) {
        }
        // Translate server error codes into readable messages for the login screen.
        String readable = switch (serverMsg) {
            case "hwid_limit_reached" -> "This account is already locked to another PC.\nContact support for an HWID reset.";
            case "hwid_not_allowed"   -> "This PC is not authorised for this account.";
            case "hwid_required"      -> "Could not read hardware ID. Windows is required.";
            case "hwid_rejected"      -> "Hardware ID check failed.";
            case "user_not_found"     -> "Username not found.";
            case "no_active_license"  -> "No active license on this account.";
            case "bad_key_or_unredeemed" -> "Key not found or not redeemed.";
            default -> "";
        };
        String head = shortPublicUrl(requestUrl) + " — HTTP " + status;
        if (!readable.isEmpty()) {
            ConnectionManager.setLoginFeedbackUi(readable);
        } else if (!serverMsg.isBlank()) {
            ConnectionManager.setLoginFeedbackUi(head + " — " + serverMsg);
        } else if (looksLikeAntibotHtml(body)) {
            ConnectionManager.setLoginFeedbackUi(
                head + ".\nGot HTML instead of JSON (host security page).\nconfig/skate/auth.properties → login_origins=https://mirror\n(or fix SSL PKIX → relaxed_site_tls=true)"
            );
        } else {
            ConnectionManager.setLoginFeedbackUi(head + ". First bytes: " + clipBody(body, 160));
        }
    }

    private boolean postSiteAuthExpectOk(String absoluteUrl, JsonObject bodyJson) {
        try {
            ConnectionManager.warmSiteLoginSession(absoluteUrl);
            String origin = ConnectionManager.originFromLoginUrl(absoluteUrl);
            for (int attempt = 0; attempt < 2; attempt++) {
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(absoluteUrl))
                    .timeout(Duration.ofSeconds(25))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .header("Accept", "application/json, text/plain, */*")
                    .header("Accept-Language", "en-US,en;q=0.9");
                if (!origin.isEmpty()) {
                    builder.header("Origin", origin);
                    builder.header("Referer", origin + "/");
                }
                HttpRequest req = builder
                    .POST(HttpRequest.BodyPublishers.ofString(bodyJson.toString(), StandardCharsets.UTF_8))
                    .build();
                HttpResponse<String> resp = SITE_LOGIN_HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                String raw = resp.body() != null ? resp.body() : "";
                if (resp.statusCode() != 200) {
                    this.logAuthAttemptFailure(absoluteUrl, resp.statusCode(), raw);
                    return false;
                }
                JsonObject json = this.tryParseOkJson(raw);
                if (json != null && this.hasOkSuccess(json)) {
                    return this.applyLoginResponse(json, bodyJson.has("username") ? bodyJson.get("username").getAsString().trim() : "");
                }
                if (json != null) {
                    this.logAuthAttemptFailure(absoluteUrl, resp.statusCode(), raw);
                    return false;
                }
                if (attempt == 0 && tryInfinityFreeCookieChallenge(raw, URI.create(absoluteUrl))) {
                    continue;
                }
                this.logAuthAttemptFailure(absoluteUrl, resp.statusCode(), raw);
                return false;
            }
            return false;
        } catch (Exception e) {
            ConnectionManager.setLoginFeedbackUi(shortPublicUrl(absoluteUrl) + " — " + e.getClass().getSimpleName() + ": " + e.getMessage());
            return false;
        }
    }

    private JsonObject tryParseOkJson(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        String trimmed = body.stripLeading();
        // Reject HTML, plain text, JSON arrays, etc. — only a top-level object is a valid login API payload.
        if (!trimmed.startsWith("{")) {
            return null;
        }
        try {
            JsonElement root = JsonParser.parseString(body.strip());
            return root.isJsonObject() ? root.getAsJsonObject() : null;
        } catch (JsonParseException e) {
            return null;
        }
    }

    private boolean hasOkSuccess(JsonObject json) {
        return json.has("ok") && !json.get("ok").isJsonNull() && json.get("ok").getAsBoolean();
    }

    private static String jsonStringOrId(JsonObject json, String key) {
        if (!json.has(key) || json.get(key).isJsonNull()) {
            return "";
        }
        JsonElement el = json.get(key);
        try {
            if (el.isJsonPrimitive()) {
                var p = el.getAsJsonPrimitive();
                if (p.isNumber()) {
                    return Long.toString(p.getAsLong());
                }
                return p.getAsString().trim();
            }
        } catch (RuntimeException ignored) {
        }
        return "";
    }

    private boolean applyLoginResponse(JsonObject json, String displayFallback) {
        String userId = jsonStringOrId(json, "userId");
        if (userId.isEmpty()) {
            userId = jsonStringOrId(json, "id");
        }

        String token = jsonStringOrId(json, "token");

        if (userId.isEmpty() || token.isEmpty()) {
            ConnectionManager.setLoginFeedbackUi("Login response missing id or token. Update server login.php.");
            return false;
        }

        String plan = "basic";
        try {
            if (json.has("plan")) {
                plan = json.get("plan").getAsString().trim();
            }
        } catch (Exception ignored) {}

        String name = displayFallback;
        try {
            if (json.has("username")) {
                String n = json.get("username").getAsString().trim();
                if (!n.isEmpty()) {
                    name = n;
                }
            }
        } catch (Exception ignored) {}

        String hwid = "";
        try {
            hwid = HardwareInfo.getWindowsHwid();
        } catch (Exception ignored) {}
        if (hwid == null || hwid.isBlank()) {
            ConnectionManager.setLoginFeedbackUi("Could not read hardware ID. Windows is required.");
            return false;
        }

        TokenStore.createInstance(name, userId, hwid, token);
        RuntimeGuard.e = true;
        ClientProfile.USERNAME.setValue(name);
        ClientProfile.PLAN.setValue(plan);
        ClientProfile.USERID.setValue(userId);
        ClientProfile.GUIKEY.setValue(345);
        ConnectionManager.setLoginFeedbackUi("");
        return true;
    }

    public void sendIRC(String message) {
        JsonObject p = new JsonObject();
        p.addProperty("type", "403");
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        p.addProperty("message", message);
        this.sendPacket(p);
    }

    public void sendGetConfig(String id) {
        JsonObject p = new JsonObject();
        p.addProperty("type", "220");
        p.addProperty("action", "get");
        p.addProperty("id", id);
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        this.sendPacket(p);
    }

    public void sendKeepAlive() {
        if (!this.running || this.socket == null || this.socket.isClosed() || this.out == null) {
            return;
        }
        String hwid = HardwareInfo.getWindowsHwid();
        if (hwid == null || hwid.isBlank()) {
            // No valid HWID — kill the session rather than send a heartbeat with no identity.
            RuntimeGuard.e = false;
            return;
        }
        JsonObject p = new JsonObject();
        p.addProperty("type", "366");
        p.addProperty("timestamp", System.currentTimeMillis());
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        p.addProperty("hwid", hwid);
        this.sendPacket(p);
    }

    public void sendGetSettings() {
        JsonObject p = new JsonObject();
        p.addProperty("type", "309");
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        p.addProperty("action", "get");
        this.sendPacket(p);
    }

    public void sendSettings(JsonObject settings) {
        JsonObject p = new JsonObject();
        p.addProperty("type", "309");
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        p.addProperty("action", "put");
        p.add("settings", settings);
        this.sendPacket(p);
    }

    public void sendGetTheme() {
        JsonObject p = new JsonObject();
        p.addProperty("type", "103");
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        p.addProperty("action", "get");
        this.sendPacket(p);
    }

    public void sendTheme(JsonObject theme) {
        JsonObject p = new JsonObject();
        p.addProperty("type", "103");
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        p.addProperty("action", "put");
        p.add("theme", theme);
        this.sendPacket(p);
    }

    public void sendConfig(JsonObject config, String name, String description, boolean isPublic) {
        JsonObject p = new JsonObject();
        p.addProperty("type", "220");
        p.addProperty("name", name);
        p.addProperty("description", description);
        p.addProperty("public", isPublic);
        p.addProperty("user", ClientProfile.USERNAME.getValue().toString());
        p.addProperty("action", "post");
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        p.add("config", config);
        this.sendPacket(p);
    }

    public void sendGetAllConfigs() {
        JsonObject p = new JsonObject();
        p.addProperty("type", "220");
        p.addProperty("action", "GETALL");
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        this.sendPacket(p);
    }

    public void sendDeleteConfig(String id) {
        JsonObject p = new JsonObject();
        p.addProperty("type", "220");
        p.addProperty("action", "delete");
        p.addProperty("id", id);
        p.addProperty("sessionId", TokenStore.getInstance().getSessionID());
        this.sendPacket(p);
    }
}
