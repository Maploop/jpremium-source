package ir.mineheaven.caldrex.backend;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;

import java.util.Objects;

public class ChatColorUtil {
    private ChatColorUtil() {
        throw new AssertionError();
    }

    public static int toCaptchaSlotIndex(int slot) {
        return (slot >= 0 && slot <= 9 ? slot : 0) - 1;
    }

    public static String translateColorCodes(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public static String sanitizeCaptchaText(String text) {
        return text.replaceAll("[^a-zA-Z0-9 %_]", "?");
    }

    public static Location parseSpawnLocation(String spec) {
        String[] parts = spec.split("/");
        if (Objects.equals(parts.length, 6)) {
            double x = Double.parseDouble(parts[1]);
            double y = Double.parseDouble(parts[2]);
            double z = Double.parseDouble(parts[3]);
            float yaw = Float.parseFloat(parts[4]);
            float pitch = Float.parseFloat(parts[5]);
            return new Location(Bukkit.getWorld(parts[0]), x, y, z, yaw, pitch);
        } else {
            return null;
        }
    }
}
