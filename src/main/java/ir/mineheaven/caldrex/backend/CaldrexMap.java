package ir.mineheaven.caldrex.backend;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.map.MinecraftFont;

import java.awt.*;
import java.awt.image.BufferedImage;

public class CaldrexMap extends MapRenderer {
    private final SessionManager sessionManager;
    private final PluginConfiguration configuration;
    private final Material mapMaterial;
    private final ItemStack captchaItem;
    private final boolean legacyMapApi;

    public CaldrexMap(SessionManager sessionManager, PluginConfiguration configuration) {
        super(true);
        this.sessionManager = sessionManager;
        this.configuration = configuration;
        this.legacyMapApi = this.usesLegacyMapApi();
        this.mapMaterial = this.getMapMaterial();
        this.captchaItem = this.createCaptchaItem();
    }

    public ItemStack getCaptchaItem() {
        return this.captchaItem;
    }

    public void render(MapView mapView, MapCanvas canvas, Player player) {
        SessionManager.PlayerSessionData session = this.sessionManager.find(player.getUniqueId()).orElseThrow(() -> new NullPointerException("A user object is not exist!"));
        if (session.hasCaptchaCode() && !session.isCaptchaRendered()) {
            BufferedImage image = this.configuration.getCaptchaImage();
            String text = this.configuration.getCaptchaMessage().replace("%captcha_code%", session.getCaptchaCode());
            int imageX = (128 - image.getWidth()) / 2;
            int imageY = (100 - image.getHeight()) / 2 + 23;
            int textX = (128 - MinecraftFont.Font.getWidth(text)) / 2;

            for (int x = 0; x < 128; ++x) {
                for (int y = 0; y < 128; ++y) {
                    canvas.setPixelColor(x, y, null);
                }
            }

            canvas.drawText(textX, 8, MinecraftFont.Font, text);
            canvas.drawImage(imageX, imageY, image);
            session.setCaptchaRendered(true);
        }

    }

    public void registerRenderer() {
        try {
            MapView mapView = (MapView) Bukkit.getServer().getClass().getMethod("getMap", this.legacyMapApi ? Short.TYPE : Integer.TYPE).invoke(Bukkit.getServer(), 0);
            if (mapView == null) {
                mapView = Bukkit.createMap(Bukkit.getWorlds().get(0));
            }
            mapView.getRenderers().forEach(mapView::removeRenderer);
            mapView.addRenderer(this);
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException(exception);
        }
    }

    private ItemStack createCaptchaItem() {
        try {
            ItemStack item = new ItemStack(this.mapMaterial);
            MapMeta meta = (MapMeta) item.getItemMeta();
            if (this.legacyMapApi) {
                ItemStack.class.getMethod("setDurability", Short.TYPE).invoke(item, 0);
            } else {
                MapMeta.class.getMethod("setMapId", Integer.TYPE).invoke(meta, 0);
            }

            item.setItemMeta(meta);
            return item;
        } catch (ReflectiveOperationException exception) {
            throw new RuntimeException(exception);
        }
    }

    private Material getMapMaterial() {
        return this.legacyMapApi ? Material.MAP : Material.FILLED_MAP;
    }

    private boolean usesLegacyMapApi() {
        return Integer.parseInt(Bukkit.getServer().getBukkitVersion().split("\\.")[1].split("\\.")[0].split("-")[0]) < 13;
    }
}
