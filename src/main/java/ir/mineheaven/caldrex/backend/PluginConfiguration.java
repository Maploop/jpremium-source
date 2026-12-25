package ir.mineheaven.caldrex.backend;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loads backend settings and installs the bundled defaults on first startup. */
public class PluginConfiguration {
    private static final Path RESOURCE_DIRECTORY = Path.of("resources/backend");
    private static final Path DATA_DIRECTORY = Path.of("plugins/Caldrex");
    private static final Path CONFIGURATION_FILE = Path.of("configuration.yml");
    private static final Path CAPTCHA_IMAGE_FILE = Path.of("image.png");

    private final BufferedImage captchaImage;
    private final String accessToken;
    private final String spawnLocation;
    private final String captchaMessage;
    private final String disconnectionMessage;
    private final boolean accessTokenDisabled;
    private final boolean movementRestricted;
    private final boolean interactionsRestricted;
    private final boolean blindnessEnabled;
    private final int captchaMapSlot;

    public PluginConfiguration() throws IOException {
        copyBundledDefaults();
        FileConfiguration yaml = YamlConfiguration.loadConfiguration(DATA_DIRECTORY.resolve(CONFIGURATION_FILE).toFile());
        this.captchaImage = ImageIO.read(DATA_DIRECTORY.resolve(CAPTCHA_IMAGE_FILE).toFile());
        this.accessToken = yaml.getString("accessToken", "");
        this.spawnLocation = yaml.getString("spawnLocation", "");
        this.captchaMessage = ChatColorUtil.sanitizeCaptchaText(yaml.getString("captchaMessage", "Your captcha is %captcha_code%"));
        this.disconnectionMessage = ChatColorUtil.translateColorCodes(yaml.getString(
                "disconnectionMessage", "&8[&c&l»&8] &7Please join to the server via &amc.example.com&7!"));
        this.accessTokenDisabled = yaml.getBoolean("accessTokenDisabled", false);
        this.movementRestricted = yaml.getBoolean("restrictedMovement", true);
        this.interactionsRestricted = yaml.getBoolean("restrictedInteractions", true);
        this.blindnessEnabled = yaml.getBoolean("blindnessEffect", true);
        this.captchaMapSlot = ChatColorUtil.toCaptchaSlotIndex(yaml.getInt("captchaMapSlot", 0));
    }

    public BufferedImage getCaptchaImage() {
        return this.captchaImage;
    }

    public String getAccessToken() {
        return this.accessToken;
    }

    public String getSpawnLocation() {
        return this.spawnLocation;
    }

    public String getCaptchaMessage() {
        return this.captchaMessage;
    }

    public String getDisconnectionMessage() {
        return this.disconnectionMessage;
    }

    public boolean isAccessTokenDisabled() {
        return this.accessTokenDisabled;
    }

    public boolean isMovementRestricted() {
        return this.movementRestricted;
    }

    public boolean areInteractionsRestricted() {
        return this.interactionsRestricted;
    }

    public boolean isBlindnessEnabled() {
        return this.blindnessEnabled;
    }

    public int getCaptchaMapSlot() {
        return this.captchaMapSlot;
    }

    private void copyBundledDefaults() throws IOException {
        Path configuration = DATA_DIRECTORY.resolve(CONFIGURATION_FILE);
        Path image = DATA_DIRECTORY.resolve(CAPTCHA_IMAGE_FILE);

        if (Files.notExists(DATA_DIRECTORY)) {
            Files.createDirectory(DATA_DIRECTORY);
        }
        if (Files.notExists(configuration)) {
            try (InputStream bundledConfiguration = openBundledResource(CONFIGURATION_FILE)) {
                Files.copy(bundledConfiguration, configuration);
            }
        }
        if (Files.notExists(image)) {
            try (InputStream bundledImage = openBundledResource(CAPTCHA_IMAGE_FILE)) {
                Files.copy(bundledImage, image);
            }
        }
    }

    private InputStream openBundledResource(Path resourceName) {
        String resourcePath = RESOURCE_DIRECTORY.resolve(resourceName).toString().replace('\\', '/');
        return this.getClass().getClassLoader().getResourceAsStream(resourcePath);
    }
}
