package ir.mineheaven.caldrex.velocity.listener;

import ir.mineheaven.caldrex.common.SessionCache;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.player.PlayerChatEvent;

/** Restricts chat to players with a logged-in profile. */
public final class ChatListener {
    @Subscribe(order = PostOrder.LATE)
    public void onChat(PlayerChatEvent event) {
        if (event.getResult().isAllowed()
                && SessionCache.fromUUID(event.getPlayer().getUniqueId()).filter(profile -> profile.isLogged()).isEmpty()) {
            event.setResult(PlayerChatEvent.ChatResult.denied());
        }
    }
}
