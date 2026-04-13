package varcity.dev.auth;

import org.slf4j.Logger;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.cert.X509Certificate;
import java.time.Duration;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.spec.IvParameterSpec;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SimpleLicenseGuard {
    private static final Gson GSON = new Gson();
    private static final String API_ENDPOINT = "https://varcity.lol/api/simple-verify.php";
    
    private final Logger logger;
    private final HwidProvider hwidProvider;
    private final HttpClient httpClient;
    private final Path licenseFile;
    private String sessionKey = null; // For "Remember Me: OFF" option
    
    public SimpleLicenseGuard(Logger logger) {
        this.logger = logger;
        this.hwidProvider = new HwidProvider();
        this.httpClient = createInsecureHttpClient();
        this.licenseFile = resolveLicensePath();
    }
    
    private static HttpClient createInsecureHttpClient() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[] {
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                    public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                }
            };
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            return HttpClient.newBuilder()
                .sslContext(sslContext)
                .connectTimeout(Duration.ofSeconds(10))
                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        } catch (Exception e) {
            throw new RuntimeException("Failed to create insecure HTTP client", e);
        }
    }
    
    public void setSessionKey(String key) {
        this.sessionKey = key != null ? key.toUpperCase().trim() : null;
    }
    
    // Bypass JavaScript challenge
    private void bypassJavaScriptChallenge() throws Exception {
        // Step 1: Get challenge page
        HttpRequest challengeRequest = HttpRequest.newBuilder()
            .uri(URI.create(API_ENDPOINT))
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .GET()
            .build();
        
        HttpResponse<String> challengeResponse = httpClient.send(challengeRequest, HttpResponse.BodyHandlers.ofString());
        String html = challengeResponse.body();
        
        // DEBUG: Log first 300 chars of HTML
        logger.info("Challenge HTML (first 300 chars): {}", html.substring(0, Math.min(300, html.length())));
        
        // If it's JSON already (no challenge), return
        if (html.trim().startsWith("{") || html.trim().startsWith("[")) {
            logger.info("No challenge - got JSON directly");
            return;
        }
        
        // Step 2: Extract hex values from JavaScript - handle various quote formats
        String aHex = extractHexFromHtml(html, "a=toNumbers");
        String bHex = extractHexFromHtml(html, "b=toNumbers");
        String cHex = extractHexFromHtml(html, "c=toNumbers");
        
        if (aHex == null || bHex == null || cHex == null) {
            logger.warn("Could not extract challenge values, continuing without bypass");
            return;
        }
        
        logger.info("Challenge extracted: a={}, b={}, c={}", aHex.substring(0, 8) + "...", bHex.substring(0, 8) + "...", cHex.substring(0, 8) + "...");
        
        // Step 3: Decrypt using AES-128-CBC (slowAES mode 2)
        byte[] key = hexToBytes(aHex);
        byte[] iv = hexToBytes(bHex);
        byte[] ciphertext = hexToBytes(cHex);
        
        String cookieValue = decryptAes(ciphertext, key, iv);
        logger.info("Decrypted cookie value: {}", cookieValue.substring(0, Math.min(16, cookieValue.length())) + "...");
        
        // Step 4: Set cookie
        CookieManager cookieManager = (CookieManager) httpClient.cookieHandler().orElseThrow();
        URL url = new URL(API_ENDPOINT);
        HttpCookie cookie = new HttpCookie("__test", cookieValue);
        cookie.setDomain(url.getHost());
        cookie.setPath("/");
        cookie.setVersion(0);
        cookieManager.getCookieStore().add(url.toURI(), cookie);
        
        logger.info("Challenge bypassed - cookie set for domain: {}", url.getHost());
    }
    
    private String extractHex(String html, Pattern pattern) {
        Matcher m = pattern.matcher(html);
        return m.find() ? m.group(1) : null;
    }
    
    private String extractHexFromHtml(String html, String marker) {
        // Find the marker
        int idx = html.indexOf(marker);
        if (idx == -1) return null;
        
        // Look for opening quote after marker (handles both \" and regular ")
        int searchStart = idx + marker.length();
        int quoteStart = -1;
        
        for (int i = searchStart; i < html.length() - 1; i++) {
            char c = html.charAt(i);
            if (c == '"' || c == '\\') {
                // Check if it's an escaped quote \\\"
                if (c == '\\' && i + 1 < html.length() && html.charAt(i + 1) == '"') {
                    quoteStart = i + 1;
                    break;
                } else if (c == '"') {
                    quoteStart = i;
                    break;
                }
            }
        }
        
        if (quoteStart == -1 || quoteStart >= html.length() - 1) return null;
        
        // Find closing quote
        int quoteEnd = -1;
        for (int i = quoteStart + 1; i < html.length(); i++) {
            char c = html.charAt(i);
            if (c == '"') {
                // Check if it's escaped
                if (i > 0 && html.charAt(i - 1) == '\\') {
                    continue; // Escaped quote, skip
                }
                quoteEnd = i;
                break;
            }
        }
        
        if (quoteEnd == -1) return null;
        
        String value = html.substring(quoteStart + 1, quoteEnd);
        // Clean up any escaped quotes in the value
        value = value.replace("\\", "");
        
        // Validate it's hex
        if (!value.matches("[0-9a-fA-F]+")) {
            return null;
        }
        
        return value.toLowerCase();
    }
    
    private byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                                 + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }
    
    private String decryptAes(byte[] ciphertext, byte[] key, byte[] iv) throws Exception {
        try {
            // Try PKCS5Padding first
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            SecretKeySpec keySpec = new SecretKeySpec(key, "AES");
            IvParameterSpec ivSpec = new IvParameterSpec(iv);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec);
            byte[] decrypted = cipher.doFinal(ciphertext);
            return bytesToHex(decrypted);
        } catch (Exception e) {
            // Try NoPadding and handle manually (slowAES might not pad)
            Cipher cipher = Cipher.getInstance("AES/CBC/NoPadding");
            SecretKeySpec keySpec = new SecretKeySpec(key, "AES");
            IvParameterSpec ivSpec = new IvParameterSpec(iv);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, ivSpec);
            byte[] decrypted = cipher.doFinal(ciphertext);
            // Remove PKCS7 padding manually
            int paddingLen = decrypted[decrypted.length - 1] & 0xFF;
            if (paddingLen > 0 && paddingLen <= 16) {
                byte[] unpadded = new byte[decrypted.length - paddingLen];
                System.arraycopy(decrypted, 0, unpadded, 0, unpadded.length);
                return bytesToHex(unpadded);
            }
            return bytesToHex(decrypted);
        }
    }
    
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }
    
    public GuardResult enforce() {
        try {
            // Check session key first (for "Remember Me: OFF"), then fall back to file
            String licenseKey = sessionKey != null ? sessionKey : loadLicenseKey();
            if (licenseKey == null) {
                return GuardResult.denied("NO_LICENSE_KEY", "License key not found. Add it to: " + licenseFile);
            }
            
            // Get HWID
            String hwid = hwidProvider.computeHwid();
            
            // Bypass JavaScript challenge first
            bypassJavaScriptChallenge();
            
            // Call API
            JsonObject payload = new JsonObject();
            payload.addProperty("license_key", licenseKey);
            payload.addProperty("hwid", hwid);
            
            String jsonBody = GSON.toJson(payload);
            
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_ENDPOINT))
                .header("Content-Type", "application/json")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
            
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() != 200) {
                logger.error("License server error: HTTP " + response.statusCode());
                return GuardResult.denied("SERVER_ERROR", "License server unavailable");
            }
            
            String responseBody = response.body();
            
            // DEBUG: Log what we got
            logger.info("License API response: {}" , responseBody.substring(0, Math.min(200, responseBody.length())));
            logger.info("Using license key: {}", licenseKey.substring(0, Math.min(4, licenseKey.length())) + "****");
            
            // Try lenient parsing first
            JsonObject result = null;
            try {
                com.google.gson.stream.JsonReader reader = new com.google.gson.stream.JsonReader(new java.io.StringReader(responseBody));
                reader.setLenient(true);
                JsonElement element = GSON.fromJson(reader, JsonElement.class);
                if (element != null && element.isJsonObject()) {
                    result = element.getAsJsonObject();
                }
            } catch (Exception e) {
                logger.warn("Failed to parse JSON: " + e.getMessage());
            }
            
            // Check validity - handle both JSON object and plain text responses
            boolean valid = false;
            if (result != null) {
                valid = result.has("valid") && result.get("valid").getAsBoolean();
            } else {
                // Fallback: check if response contains "valid" or "true"
                String lower = responseBody.toLowerCase().trim();
                valid = lower.contains("\"valid\":true") || lower.contains("\"valid\": true") || 
                        lower.equals("true") || lower.equals("1") || lower.equals("valid");
            }
            
            if (!valid) {
                String reason = (result != null && result.has("reason")) ? result.get("reason").getAsString() : "INVALID_KEY";
                logger.warn("License denied: {}", reason);
                return GuardResult.denied(reason, getFriendlyMessage(reason));
            }
            
            boolean firstBind = (result != null && result.has("first_bind")) && result.get("first_bind").getAsBoolean();
            if (firstBind) {
                logger.info("License bound to this PC successfully");
            }
            
            return GuardResult.allowed("VALID", "License valid");
            
        } catch (Exception e) {
            logger.error("License validation failed", e);
            return GuardResult.denied("ERROR", e.getMessage());
        }
    }
    
    public void saveLicenseKey(String key) throws IOException {
        Files.createDirectories(licenseFile.getParent());
        Files.writeString(licenseFile, key.trim().toUpperCase(), StandardCharsets.UTF_8);
    }
    
    public boolean hasLicenseKey() {
        return Files.exists(licenseFile);
    }
    
    public Path getLicenseFilePath() {
        return licenseFile;
    }
    
    private String loadLicenseKey() throws IOException {
        if (!Files.exists(licenseFile)) {
            return null;
        }
        String key = Files.readString(licenseFile, StandardCharsets.UTF_8).trim();
        return key.isEmpty() ? null : key.toUpperCase();
    }
    
    private String getFriendlyMessage(String reason) {
        return switch (reason) {
            case "INVALID_KEY" -> "Invalid license key";
            case "KEY_NOT_REDEEMED" -> "License key not activated. Redeem it on the website first.";
            case "HWID_MISMATCH" -> "This license is bound to another PC. Contact support for HWID reset.";
            default -> "License validation failed: " + reason;
        };
    }
    
    private static Path resolveLicensePath() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isBlank()) {
            appData = System.getProperty("user.home");
        }
        return Path.of(appData, "varcity", "license.key");
    }
    
    public record GuardResult(boolean allowed, String code, String message) {
        public static GuardResult allowed(String code, String message) {
            return new GuardResult(true, code, message);
        }
        
        public static GuardResult denied(String code, String message) {
            return new GuardResult(false, code, message);
        }
    }
}
