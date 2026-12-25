package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.common.SessionCache;
import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.common.CaldrexUtils;
import ir.mineheaven.caldrex.velocity.VelocityConfiguration;
import ir.mineheaven.caldrex.velocity.MessageHandler;
import ir.mineheaven.caldrex.common.DatabaseDAO;

import ir.mineheaven.caldrex.proxy.api.event.velocity.UserEvent;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.Player;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/** Restores or starts the player'previousAddress authentication state after a successful proxy login. */
public class PostLoginListener {

    private final CaldrexVelocity plugin;
    private final VelocityConfiguration configuration;
    private final DatabaseDAO database;
    private final MessageHandler messages;

    public PostLoginListener(CaldrexVelocity plugin) {
        this.plugin = plugin;
        this.configuration = plugin.getConfiguration();
        this.database = plugin.getDatabase();
        this.messages = plugin.getMessageHandler();
    }

    @Subscribe
    public void onPostLogin(PostLoginEvent event) {
        Player player = event.getPlayer();
        CaldrexUserImpl profile = SessionCache.fromUUID(player.getUniqueId()).orElse(null);

        if (!Objects.isNull(profile)) {
            Instant now = Instant.now();
            Instant sessionExpiry = profile.getSessionExpires();
            String previousAddress = profile.getLastAddress();
            String remoteAddress = player.getRemoteAddress().getAddress().getHostAddress();

            profile.setLogged(profile.isPremium() || profile.isBedrock());
            if (profile.hasSession()) {
                if (now.isBefore(sessionExpiry) && remoteAddress.equals(previousAddress)) {
                    profile.setLogged(true);
                } else {
                    profile.setSessionExpires(null);
                    this.plugin.runAsync(() -> {
                        this.database.updateUser(profile);
                    });
                }
            }

            if (profile.isLogged()) {
                String sessionMessage = profile.isBedrock() ? "joinSessionBedrock" : (profile.isPremium() ? "joinSessionPremium" : "joinSessionCracked");

                profile.setLastAddress(remoteAddress);
                profile.setLastSeen(now);
                if (!profile.hasFirstAddress()) {
                    profile.setFirstAddress(remoteAddress);
                }

                if (!profile.hasFirstSeen()) {
                    profile.setFirstSeen(now);
                }

                int titleDelay = this.configuration.getInt("delayTitlesAfterJoinTime");

                this.plugin.runAsync(() -> {
                    this.database.updateUser(profile);
                });
                this.plugin.fireEventAsync(new UserEvent.Login(profile, (CommandSource) null));
                if (titleDelay > 0) {
                    this.plugin.scheduleDelayedTask(() -> {
                        this.messages.sendTitle(profile, sessionMessage);
                        if (!profile.isPremium() && !profile.isBedrock()) {
                            if (!profile.hasEmailAddress()) {
                                this.messages.sendMessage(profile, "loginReminderEmail");
                            }

                            if (!profile.hasVerificationToken()) {
                                this.messages.sendMessage(profile, "loginReminderSecondFactor");
                            }
                        }

                    }, (long) titleDelay, TimeUnit.MILLISECONDS);
                } else {
                    this.messages.sendTitle(profile, sessionMessage);
                    if (!profile.isPremium() && !profile.isBedrock()) {
                        if (!profile.hasEmailAddress()) {
                            this.messages.sendMessage(profile, "loginReminderEmail");
                        }

                        if (!profile.hasVerificationToken()) {
                            this.messages.sendMessage(profile, "loginReminderSecondFactor");
                        }
                    }
                }
            } else {
                int authTimeout = this.configuration.getInt("maximumAuthorisationTime");
                int titleDelay = this.configuration.getInt("delayTitlesAfterJoinTime");
                long authDeadline = authTimeout > 0 ? System.currentTimeMillis() + (long) authTimeout * 1000L : 0L;
                String captchaCode = CaldrexUtils.generateCaptchaCode();
                String loginPrompt = profile.isRegistered() ? (profile.hasVerificationToken() ? "joinRequireSecurityLogin" : "joinRequireLogin") : "joinRequireRegister";
                String[] placeholders = profile.isRegistered() ? new String[0] : new String[]{"%captcha_code%", captchaCode};

                profile.setCaptchaCode(captchaCode);
                profile.setAuthenticationDeadline(authDeadline);
                if (titleDelay > 0) {
                    this.plugin.scheduleDelayedTask(() -> {
                        this.messages.sendTitle(profile, loginPrompt, placeholders);
                    }, (long) titleDelay, TimeUnit.MILLISECONDS);
                } else {
                    this.messages.sendTitle(profile, loginPrompt, placeholders);
                }
            }

        }
    }
}
