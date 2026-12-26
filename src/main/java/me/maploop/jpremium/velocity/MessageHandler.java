package me.maploop.jpremium.velocity;

import me.maploop.jpremium.common.SecondFactorUri;
import me.maploop.jpremium.common.SessionCache;
import me.maploop.jpremium.common.CaldrexUserImpl;
import me.maploop.jpremium.proxy.api.event.velocity.UserEvent;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.network.ProtocolVersion;
import com.velocitypowered.api.proxy.Player;
import jakarta.activation.CommandMap;
import jakarta.activation.MailcapCommandMap;
import jakarta.mail.Message.RecipientType;
import jakarta.mail.Provider;
import jakarta.mail.Provider.Type;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.bossbar.BossBar.Color;
import net.kyori.adventure.bossbar.BossBar.Overlay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import net.kyori.adventure.util.Ticks;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class MessageHandler {
    private static final Provider SMTP_PROVIDER;

    static {
        SMTP_PROVIDER = new Provider(Type.TRANSPORT, "smtp", "com.sun.mail.smtp.SMTPTransport", "Oracle", "2.0.1");
    }

    private final CaldrexVelocity plugin;
    private final VelocityConfiguration configuration;
    private final VelocityConfiguration messages;
    private final Map<UUID, BossBar> bossBars = new ConcurrentHashMap();

    public MessageHandler(CaldrexVelocity plugin) {
        this.plugin = plugin;
        this.configuration = plugin.getConfiguration();
        this.messages = plugin.getMessages();
        plugin.scheduleRepeatingTask(this::processAuthenticationTimers, 1L, TimeUnit.SECONDS);
    }

    public Component buildComponent(String key, String nickname, String... replacements) {
        String text = this.messages.getString(key);
        if (text == null) {
            return Component.text("<undefined path: " + key + ">");
        } else if (text.isEmpty()) {
            return null;
        } else {
            for (int index = 0; index < replacements.length; index += 2) {
                text = text.replace(replacements[index], replacements[index + 1]);
            }

            if (nickname != null) {
                text = text.replace("%nickname%", nickname);
            }

            return text.startsWith("<") ? MiniMessage.miniMessage().deserialize(text) : LegacyComponentSerializer.legacyAmpersand().deserialize(text);
        }
    }

    /** Manual-secret line of the 2FA enrollment (null when the server owner disabled it with an empty message). */
    public Component buildManualSecretComponent(String secret) {
        String text = SecondFactorUri.manualSecretText(this.messages.getString("requestSecondFactorManualSecret"), secret);
        if (text == null) {
            return null;
        }

        return text.startsWith("<") ? MiniMessage.miniMessage().deserialize(text) : LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }

    public void sendMessage(CommandSource receiver, String key) {
        if (receiver != null) {
            Component component = this.buildComponent(key, "");
            if (component != null) {
                receiver.sendMessage(component);
            }
        }

    }

    public void sendMessage(CommandSource receiver, String nickname, String key, String... replacements) {
        if (Objects.nonNull(receiver)) {
            Component component = this.buildComponent(key, nickname, replacements);
            if (component != null) {
                receiver.sendMessage(component);
            }
        }

    }

    public void sendMessage(CommandSource receiver, CaldrexUserImpl user, String key, String... replacements) {
        if (Objects.nonNull(receiver)) {
            String nickname = user.getLastNickname();
            Component component = this.buildComponent(key, nickname, replacements);
            if (component != null) {
                receiver.sendMessage(component);
            }
        }

    }

    public void sendMessage(CaldrexUserImpl user, String key, String... replacements) {
        Player player = this.plugin.findPlayer(user);
        if (Objects.nonNull(player)) {
            String nickname = player.getUsername();
            Component component = this.buildComponent(key, nickname, replacements);
            if (component != null) {
                player.sendMessage(component);
            }
        }

    }

    public void disconnect(CaldrexUserImpl user, String key, String... replacements) {
        Player player = this.plugin.findPlayer(user);
        if (Objects.nonNull(player)) {
            String nickname = player.getUsername();
            Component component = this.buildComponent(key, nickname, replacements);
            player.disconnect(component);
        }

    }

    public void sendActionBar(CaldrexUserImpl user, String key, String... replacements) {
        Player player = this.plugin.findPlayer(user);
        if (Objects.nonNull(player)) {
            String nickname = player.getUsername();
            ProtocolVersion protocolVersion = player.getProtocolVersion();
            Component component = this.buildComponent(key, nickname, replacements);
            if (component != null && protocolVersion.getProtocol() >= 47) {
                player.sendActionBar(component);
            }
        }

    }

    public void clearActionBar(CaldrexUserImpl user) {
        Player player = this.plugin.findPlayer(user);
        if (Objects.nonNull(player)) {
            ProtocolVersion protocolVersion = player.getProtocolVersion();
            if (protocolVersion.getProtocol() >= 47) {
                player.sendActionBar(Component.empty());
            }
        }

    }

    public void sendTitle(CaldrexUserImpl user, String key, String... replacements) {
        Player player = this.plugin.findPlayer(user);
        if (!Objects.isNull(player)) {
            ProtocolVersion protocolVersion = player.getProtocolVersion();
            String nickname = player.getUsername();
            Component title = this.buildComponent(key.concat("Title"), nickname, replacements);
            Component subtitle = this.buildComponent(key.concat("SubTitle"), nickname, replacements);
            Component chat = this.buildComponent(key.concat("Chat"), nickname, replacements);
            int fadeIn = this.messages.getInt(key.concat("FadeIn"));
            int stay = this.messages.getInt(key.concat("Stay"));
            int fadeOut = this.messages.getInt(key.concat("FadeOut"));
            int protocol = protocolVersion.getProtocol();
            if (title != null && subtitle != null && protocol >= 47) {
                player.showTitle(Title.title(title, subtitle, Times.times(Ticks.duration(fadeIn), Ticks.duration(stay), Ticks.duration(fadeOut))));
            }

            if (chat != null) {
                player.sendMessage(chat);
            }
        }

    }

    public void sendBossBar(CaldrexUserImpl user, String key, float progress, String... replacements) {
        Player player = this.plugin.findPlayer(user);
        if (!Objects.isNull(player)) {
            String nickname = player.getUsername();
            ProtocolVersion protocolVersion = player.getProtocolVersion();
            Component title = this.buildComponent(key.concat("Title"), nickname, replacements);
            String color = this.messages.getString(key.concat("Color")).toLowerCase(Locale.ROOT);
            String division = this.messages.getString(key.concat("Division")).toLowerCase(Locale.ROOT);
            int protocol = protocolVersion.getProtocol();
            if (title != null && protocol >= 107) {
                if (this.bossBars.containsKey(user.getUniqueId())) {
                    BossBar existingBar = this.bossBars.get(user.getUniqueId());
                    existingBar.progress(progress);
                    existingBar.name(title);
                } else {
                    BossBar newBar = BossBar.bossBar(title, progress, Color.NAMES.valueOr(color, Color.YELLOW), Overlay.NAMES.valueOr(division, Overlay.NOTCHED_6));
                    player.showBossBar(newBar);
                    this.bossBars.put(user.getUniqueId(), newBar);
                }
            }
        }

    }

    public void removeBossBar(CaldrexUserImpl user) {
        Player player = this.plugin.findPlayer(user);
        BossBar bossBar = this.bossBars.remove(user.getUniqueId());
        if (!Objects.isNull(player)) {
            ProtocolVersion protocolVersion = player.getProtocolVersion();
            int protocol = protocolVersion.getProtocol();
            if (protocol >= 107 && bossBar != null) {
                player.hideBossBar(bossBar);
            }
        }

    }

    public void sendEmail(CaldrexUserImpl user, String subject, String template, Map<String, String> placeholders) {
        if (user.hasEmailAddress()) {
            String mailUser = this.configuration.getString("mailUser");
            String mailPassword = this.configuration.getString("mailPassword");
            String mailHost = this.configuration.getString("mailHost");
            String mailName = this.configuration.getString("mailName");
            int mailPort = this.configuration.getInt("mailPort");
            boolean useTls = this.configuration.getBoolean("mailUseTLS");

            for (Map.Entry placeholder : placeholders.entrySet()) {
                template = template.replace((CharSequence) placeholder.getKey(), (CharSequence) placeholder.getValue());
            }

            Properties properties = new Properties();
            properties.setProperty("mail.smtp.host", mailHost);
            properties.setProperty("mail.smtp.port", String.valueOf(mailPort));
            if (!mailPassword.isEmpty()) {
                properties.setProperty("mail.smtp.auth", "true");
            }

            if (mailPort == 465) {
                properties.setProperty("mail.smtp.ssl.enable", "true");
            } else {
                properties.setProperty("mail.smtp.starttls.enable", String.valueOf(useTls));
            }

            try {
                Session session = Session.getInstance(properties, null);
                session.setProvider(SMTP_PROVIDER);
                MimeMessage message = new MimeMessage(session);
                InternetAddress sender = new InternetAddress(mailUser, mailName);
                InternetAddress recipient = new InternetAddress(user.getEmailAddress());
                Thread.currentThread().setContextClassLoader(this.getClass().getClassLoader());
                ((MailcapCommandMap) CommandMap.getDefaultCommandMap()).addMailcap("text/html;; x-java-content-handler=com.sun.mail.handlers.text_html");
                message.setFrom(sender);
                message.addRecipient(RecipientType.TO, recipient);
                message.setSubject(subject, "UTF-8");
                message.setContent(template, "text/html; charset=UTF-8");
                if (mailPassword.isEmpty()) {
                    Transport.send(message);
                } else {
                    Transport.send(message, mailUser, mailPassword);
                }
            } catch (Exception error) {
                error.printStackTrace();
            }
        }

    }

    private void processAuthenticationTimers() {
        float timeoutMillis = (float) (this.configuration.getInt("maximumAuthorisationTime") * 1000);
        this.plugin.getSessionCache();

        for (CaldrexUserImpl user : SessionCache.getConnectedProfiles()) {
            if (!user.isLogged()) {
                long deadline = user.getAuthenticationDeadline();
                if (deadline > 0L) {
                    long remainingMillis = deadline - System.currentTimeMillis();
                    float progress = (float) remainingMillis / timeoutMillis;
                    long remainingSeconds = remainingMillis / 1000L;
                    String timeoutKey = user.isRegistered() ? "loginErrorTimeElapsed" : "registerErrorTimeElapsed";
                    String bossBarKey = user.isRegistered() ? "loginBossBarTimer" : "registerBossBarTimer";
                    String actionBarKey = user.isRegistered() ? "loginActionBarTimer" : "registerActionBarTimer";
                    String[] timerArguments = new String[]{"%time%", String.valueOf(remainingSeconds), "%captcha_code%", user.getCaptchaCode()};
                    if (remainingMillis <= 0L) {
                        this.plugin.fireEventAsync((Object) (new UserEvent.FailedLogin(user, null, UserEvent.FailedLogin.Reason.TIMEOUT)));
                        this.disconnect(user, timeoutKey);
                    } else {
                        this.sendBossBar(user, bossBarKey, progress, timerArguments);
                        this.sendActionBar(user, actionBarKey, timerArguments);
                    }
                }
            }
        }

    }
}
