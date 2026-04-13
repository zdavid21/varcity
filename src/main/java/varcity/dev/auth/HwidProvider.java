package varcity.dev.auth;

import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.ComputerSystem;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.hardware.NetworkIF;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class HwidProvider {
    public String computeHwid() {
        String rawFingerprint = buildRawFingerprint();
        return sha256Hex(rawFingerprint);
    }

    private String buildRawFingerprint() {
        SystemInfo info = new SystemInfo();
        HardwareAbstractionLayer hardware = info.getHardware();
        ComputerSystem computerSystem = hardware.getComputerSystem();
        CentralProcessor processor = hardware.getProcessor();

        String hwUuid = normalizeNullable(computerSystem.getHardwareUUID());
        String systemSerial = normalizeNullable(computerSystem.getSerialNumber());
        String cpuId = normalizeNullable(processor.getProcessorIdentifier().getProcessorID());

        List<String> macs = new ArrayList<>();
        for (NetworkIF networkIF : hardware.getNetworkIFs()) {
            String mac = normalizeNullable(networkIF.getMacaddr());
            if (!mac.isBlank()) {
                macs.add(mac);
            }
        }
        macs.sort(Comparator.naturalOrder());

        String fallback = normalizeNullable(System.getProperty("os.name"))
                + "|" + normalizeNullable(System.getProperty("os.arch"))
                + "|" + normalizeNullable(System.getProperty("user.name"));

        StringBuilder sb = new StringBuilder();
        sb.append("v1").append("|");
        sb.append(hwUuid).append("|");
        sb.append(systemSerial).append("|");
        sb.append(cpuId).append("|");
        sb.append(String.join(",", macs)).append("|");
        sb.append(fallback);
        return sb.toString();
    }

    static String normalizeNullable(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().toUpperCase(Locale.ROOT);
    }

    static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] out = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(out.length * 2);
            for (byte b : out) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to hash HWID", e);
        }
    }
}
