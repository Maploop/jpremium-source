package ir.mineheaven.caldrex.velocity;

import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;
import java.util.ArrayList;
import java.io.IOException;
import java.util.List;

/** Represents a proxy YAML file with the configuration semantics of the host platform. */
public class VelocityConfiguration {
    private final CaldrexVelocity plugin;
    private final String fileName;
    private ConfigurationNode values;

    public VelocityConfiguration(CaldrexVelocity plugin, String fileName) {
        this.plugin = plugin;
        this.fileName = fileName;
    }

    /** Loads the file, installing its bundled default if it is missing. */
    public void load() throws IOException {
        this.values = YamlConfigurationLoader.builder().path(plugin.getOrCopyBundledFile(fileName)).build().load();
    }

    public int getInt(String key) {
        return values.node(key).getInt();
    }

    public boolean getBoolean(String key) {
        return values.node(key).getBoolean();
    }

    public String getString(String key) {
        return values.node(key).getString();
    }

    public List<String> getStringList(String key) {
        ConfigurationNode entry = values.node(key);
        if (!entry.isList() || entry.empty()) {
            return new ArrayList<>();
        }
        try {
            return new ArrayList<>(entry.getList(String.class));
        } catch (SerializationException exception) {
            throw new RuntimeException(exception);
        }
    }

    public <T extends Enum<T>> T getEnum(Class<T> enumType, String key, T defaultValue) {
        return Enum.valueOf(enumType, values.node(key).getString(defaultValue.name()));
    }

    public <T extends Enum<T>> T getEnum(Class<T> enumType, String key) {
        return Enum.valueOf(enumType, getString(key));
    }
}
