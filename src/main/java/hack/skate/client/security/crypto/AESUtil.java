package hack.skate.client.security.crypto;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

/**
 * Minimal AES helper to replace decompiled external dependency.
 * Uses AES/ECB/PKCS5Padding with a key derived from the provided string.
 */
public final class AESUtil {
    private final SecretKeySpec key;

    public AESUtil(String keyMaterial) throws Exception {
        this.key = new SecretKeySpec(deriveKey(keyMaterial), "AES");
    }

    public String encrypt(String plain) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] out = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(out);
    }

    public String decrypt(String encrypted) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, key);
        byte[] in = Base64.getDecoder().decode(encrypted);
        byte[] out = cipher.doFinal(in);
        return new String(out, StandardCharsets.UTF_8);
    }

    private static byte[] deriveKey(String material) throws Exception {
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        byte[] hash = sha.digest(material.getBytes(StandardCharsets.UTF_8));
        byte[] key16 = new byte[16];
        System.arraycopy(hash, 0, key16, 0, 16);
        return key16;
    }
}

