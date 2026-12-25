package ir.mineheaven.caldrex;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** Supplies the platform-specific scheduling and classpath operations used by the plugin. */
public interface LoginEventListener {
    void runAsync(Runnable task);

    void scheduleRepeatingTask(Runnable task, long delay, TimeUnit unit);

    void scheduleDelayedTask(Runnable task, long delay, TimeUnit unit);

    String[] getCommandAliases(String command);

    void addToPluginClasspath(Path jar);
}
