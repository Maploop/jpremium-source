package ir.mineheaven.caldrex.backend;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

public class PlaceholderHookRegistrar {
    public static void registerIfAvailable(Plugin plugin, SessionManager sessionManager) {
        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            (new Placeholder(plugin, sessionManager)).register();
        }

    }
}
