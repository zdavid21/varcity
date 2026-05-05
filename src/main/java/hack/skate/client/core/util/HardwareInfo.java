package hack.skate.client.core.util;

import com.sun.management.OperatingSystemMXBean;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.net.URL;
import java.net.UnknownHostException;
import java.util.Scanner;
import org.apache.commons.codec.digest.DigestUtils;

public class HardwareInfo {
    public static String getWindowsHwid() {
        try {
            // Primary: use wmic + env vars (standard Windows)
            String result = getWindowsHwidWmic();
            if (result != null) return result;
        } catch (Exception ignored) {}

        try {
            // Fallback: pure Java fingerprint — works on Atlas OS and stripped Windows
            return getWindowsHwidFallback();
        } catch (Exception ignored) {}

        return null;
    }

    private static String getWindowsHwidWmic() {
        try {
            String device = InetAddress.getLocalHost().getHostName();
            String gpu = "";
            try {
                Process process = Runtime.getRuntime().exec("wmic path win32_VideoController get name");
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                String line;
                while ((line = reader.readLine()) != null) {
                    String t = line.trim();
                    if (!t.isEmpty() && !t.equalsIgnoreCase("Name")) {
                        gpu = t;
                    }
                }
                process.waitFor();
            } catch (Exception ignored) {}

            // If wmic gave us nothing useful, fall through to fallback
            String processorId = System.getenv("PROCESSOR_IDENTIFIER");
            if (processorId == null || processorId.isBlank()) return null;

            String part = System.getProperty("user.name")
                    + System.getenv("os")
                    + System.getProperty("os.name")
                    + System.getProperty("os.arch")
                    + System.getenv("SystemRoot")
                    + System.getenv("HOMEDRIVE")
                    + System.getenv("PROCESSOR_LEVEL")
                    + System.getenv("PROCESSOR_REVISION")
                    + processorId
                    + System.getenv("PROCESSOR_ARCHITECTURE")
                    + System.getenv("PROCESSOR_ARCHITEW6432")
                    + System.getenv("NUMBER_OF_PROCESSORS")
                    + "sfght2@" + device
                    + ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class).getName()
                    + gpu;
            return DigestUtils.sha256Hex(part);
        } catch (Exception e) {
            return null;
        }
    }

    private static String getWindowsHwidFallback() throws Exception {
        // Pure Java fingerprint — no wmic, no env vars required.
        // Uses JVM + hardware properties available on all Windows variants including Atlas OS.
        String userName    = System.getProperty("user.name", "");
        String osName      = System.getProperty("os.name", "");
        String osArch      = System.getProperty("os.arch", "");
        String osVersion   = System.getProperty("os.version", "");
        String javaVendor  = System.getProperty("java.vendor", "");
        String userHome    = System.getProperty("user.home", "");
        int    cpuCount    = Runtime.getRuntime().availableProcessors();
        long   maxMem      = Runtime.getRuntime().maxMemory();

        String hostname = "";
        try { hostname = InetAddress.getLocalHost().getHostName(); } catch (Exception ignored) {}

        // Try to get CPU info via a lightweight registry query (no wmic)
        String cpuInfo = "";
        try {
            Process p = Runtime.getRuntime().exec(
                new String[]{"reg", "query",
                    "HKLM\\HARDWARE\\DESCRIPTION\\System\\CentralProcessor\\0",
                    "/v", "ProcessorNameString"});
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            while ((line = r.readLine()) != null) {
                if (line.contains("ProcessorNameString")) {
                    cpuInfo = line.trim();
                    break;
                }
            }
            p.waitFor();
        } catch (Exception ignored) {}

        String part = userName + osName + osArch + osVersion + javaVendor
                + userHome + cpuCount + maxMem + hostname + cpuInfo + "skate@fb2";
        return DigestUtils.sha256Hex(part);
    }

    public static String getNetworkAdress() {
        try {
            Scanner scanner = new Scanner(new URL("https://checkip.amazonaws.com").openStream(), "UTF-8");
            return scanner.nextLine();
        }
        catch (IOException ignored) {
            return "Failed";
        }
    }

    public static String getMacOSHwid() {
        try {
            String serialNumber = HardwareInfo.getMacSerialNumber();
            String hardwareUUID = HardwareInfo.getHardwareUUID();
            String part = System.getProperty("user.name") + System.getProperty("os.name") + System.getProperty("os.version") + System.getProperty("os.arch") + ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class).getSystemCpuLoad() + serialNumber + hardwareUUID + "@macUnique";
            return DigestUtils.sha256Hex((String)part);
        }
        catch (Exception e) {
            return null;
        }
    }

    private static String getMacSerialNumber() throws Exception {
        String command = "system_profiler SPHardwareDataType | awk '/Serial/ {print $4}'";
        return HardwareInfo.executeCommand(command);
    }

    private static String getHardwareUUID() throws Exception {
        String command = "system_profiler SPHardwareDataType | awk '/UUID/ {print $3}'";
        return HardwareInfo.executeCommand(command);
    }

    private static String executeCommand(String command) throws Exception {
        Process process = Runtime.getRuntime().exec(new String[]{"/bin/sh", "-c", command});
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        String output = reader.readLine();
        process.waitFor();
        reader.close();
        return output != null ? output.trim() : "";
    }

    public static String getLinuxHwid() {
        try {
            String hwidString = System.getProperty("os.name") + System.getProperty("os.version") + System.getProperty("os.arch") + HardwareInfo.getCommandOutput("hostname") + HardwareInfo.getCommandOutput("lscpu | grep 'Model name'") + HardwareInfo.getCommandOutput("cat /proc/meminfo | grep 'MemTotal'");
            return DigestUtils.sha256Hex((String)hwidString);
        }
        catch (Exception e) {
            return null;
        }
    }

    private static String getCommandOutput(String command) {
        StringBuilder output = new StringBuilder();
        try {
            String line;
            Process process = Runtime.getRuntime().exec(new String[]{"/bin/sh", "-c", command});
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            while ((line = reader.readLine()) != null) {
                output.append(line);
            }
            process.waitFor();
        }
        catch (IOException | InterruptedException e) {
        }
        return output.toString();
    }
}
