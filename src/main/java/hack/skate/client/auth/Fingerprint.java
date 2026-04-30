package hack.skate.client.auth;

import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;

public final class Fingerprint {
    private Fingerprint() {
    }

    public static String create() {
        try {
            StringBuilder raw = new StringBuilder(256);
            raw.append(System.getProperty("os.name", "unknown"));
            raw.append('|').append(System.getProperty("os.arch", "unknown"));
            raw.append('|').append(System.getenv().getOrDefault("COMPUTERNAME", "unknown"));
            raw.append('|').append(System.getProperty("user.name", "unknown"));

            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                byte[] mac = ni.getHardwareAddress();
                if (mac == null) {
                    continue;
                }
                for (byte b : mac) {
                    raw.append(String.format("%02X", b));
                }
            }

            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] digest = sha256.digest(raw.toString().getBytes(StandardCharsets.UTF_8));

            StringBuilder out = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                out.append(String.format("%02x", b));
            }
            return out.toString();
        } catch (Exception ignored) {
            return "unknown";
        }
    }
}
