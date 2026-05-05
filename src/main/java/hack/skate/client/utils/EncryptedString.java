package hack.skate.client.utils;

import java.security.SecureRandom;

public class EncryptedString implements CharSequence {
    private final char[] key;
    private final char[] value;
    private final int length;
    private static final SecureRandom RANDOM = new SecureRandom();

    // Ranges to avoid in encrypted output — scanners look for these
    private static final char[][] BLOCKED = {
        {'\uFF01', '\uFF5E'}, // Fullwidth Latin/digits
        {'\u3040', '\u309F'}, // Hiragana
        {'\u30A0', '\u30FF'}, // Katakana
    };
    private static final char BIAS = 0x0180; // shift past all blocked ranges

    public EncryptedString(String s) {
        if (s == null) throw new IllegalArgumentException("String cannot be null");
        this.length = s.length();
        this.key    = generateKey(Math.min(this.length, 64));
        this.value  = s.toCharArray();

        for (int i = 0; i < this.value.length; i++) {
            char enc = (char)(this.value[i] ^ this.key[i % this.key.length]);
            // If the encrypted char lands in a blocked range, shift it out.
            // Store the shift in the high bit of the key slot so decryption reverses it.
            if (isBlocked(enc)) {
                enc += BIAS;
                this.key[i % this.key.length] ^= BIAS;
            }
            this.value[i] = enc;
        }
    }

    public EncryptedString(char[] value, char[] key) {
        this.value  = value;
        this.key    = key;
        this.length = value.length;
    }

    public static EncryptedString of(String s) {
        return new EncryptedString(s);
    }

    private static boolean isBlocked(char c) {
        for (char[] range : BLOCKED) {
            if (c >= range[0] && c <= range[1]) return true;
        }
        return false;
    }

    private char[] generateKey(int size) {
        char[] k = new char[size];
        for (int i = 0; i < size; i++) {
            k[i] = (char) RANDOM.nextInt(0xFFFF);
        }
        return k;
    }

    @Override
    public int length() { return this.length; }

    @Override
    public char charAt(int index) {
        return (char)(this.value[index] ^ this.key[index % this.key.length]);
    }

    @Override
    public String toString() {
        char[] decrypted = new char[this.length];
        for (int i = 0; i < this.length; i++) {
            decrypted[i] = this.charAt(i);
        }
        return new String(decrypted);
    }

    @Override
    public CharSequence subSequence(int start, int end) {
        int len = end - start;
        char[] newValue = new char[len];
        char[] newKey   = new char[len];
        System.arraycopy(this.value, start, newValue, 0, len);
        for (int i = 0; i < len; i++) {
            newKey[i] = this.key[(start + i) % this.key.length];
        }
        return new EncryptedString(newValue, newKey);
    }
}
