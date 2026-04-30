package hack.skate.client.auth;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

public final class ResponseSignatureVerifier {
    // Replace with your own RSA public key (base64 X.509 DER, no PEM header/footer).
    private static final String PUBLIC_KEY_B64 = "REPLACE_WITH_YOUR_BASE64_RSA_PUBLIC_KEY";

    private ResponseSignatureVerifier() {
    }

    public static boolean verify(String canonicalPayload, String signatureB64) {
        try {
            if (PUBLIC_KEY_B64.startsWith("REPLACE_") || signatureB64 == null || signatureB64.isEmpty()) {
                return false;
            }

            byte[] pubBytes = Base64.getDecoder().decode(PUBLIC_KEY_B64);
            X509EncodedKeySpec spec = new X509EncodedKeySpec(pubBytes);
            PublicKey publicKey = KeyFactory.getInstance("RSA").generatePublic(spec);

            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(publicKey);
            signature.update(canonicalPayload.getBytes(StandardCharsets.UTF_8));

            byte[] sigBytes = Base64.getDecoder().decode(signatureB64);
            return signature.verify(sigBytes);
        } catch (Exception ignored) {
            return false;
        }
    }
}
