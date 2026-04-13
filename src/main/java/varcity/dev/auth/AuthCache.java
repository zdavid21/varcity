package varcity.dev.auth;

import javax.crypto.SecretKey;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.File;
import java.nio.file.Path;
import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Paths;

public class AuthCache {
    private static final String CACHE_DIR = System.getProperty("user.home") + "/.varcity";
    private static final String CACHE_FILE = CACHE_DIR + "/auth.dat";
    private static final String ENCRYPTION_KEY = "VarcityPlusKey!!";
    
    public static void saveCredentials(String licenseKey) {
        try {
            Path dir = Paths.get(CACHE_DIR);
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
            String encrypted = encrypt(licenseKey);
            try (FileWriter writer = new FileWriter(CACHE_FILE)) {
                writer.write(encrypted);
            }
        } catch (Exception e) {
            System.err.println("Failed to save credentials: " + e.getMessage());
        }
    }
    
    public static String loadCredentials() {
        try {
            File file = new File(CACHE_FILE);
            if (!file.exists()) {
                return null;
            }
            StringBuilder content = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line);
                }
            }
            return decrypt(content.toString());
        } catch (Exception e) {
            System.err.println("Failed to load credentials: " + e.getMessage());
            return null;
        }
    }
    
    public static void clearCredentials() {
        try {
            File file = new File(CACHE_FILE);
            if (file.exists()) {
                file.delete();
            }
        } catch (Exception e) {
            System.err.println("Failed to clear credentials: " + e.getMessage());
        }
    }
    
    public static boolean hasStoredCredentials() {
        return new File(CACHE_FILE).exists();
    }
    
    private static String encrypt(String data) throws Exception {
        SecretKey key = new SecretKeySpec(ENCRYPTION_KEY.getBytes(StandardCharsets.UTF_8), "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] encrypted = cipher.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }
    
    private static String decrypt(String encryptedData) throws Exception {
        SecretKey key = new SecretKeySpec(ENCRYPTION_KEY.getBytes(StandardCharsets.UTF_8), "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, key);
        byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(encryptedData));
        return new String(decrypted, StandardCharsets.UTF_8);
    }
}
