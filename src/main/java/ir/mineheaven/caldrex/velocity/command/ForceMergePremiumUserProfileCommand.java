package ir.mineheaven.caldrex.velocity.command;

import ir.mineheaven.caldrex.common.CaldrexUserImpl;
import ir.mineheaven.caldrex.velocity.CaldrexVelocity;
import com.velocitypowered.api.command.CommandSource;

public class ForceMergePremiumUserProfileCommand extends AbstractVelocityForceCommand {
    public ForceMergePremiumUserProfileCommand(CaldrexVelocity plugin) {
        super(plugin, "forceMergePremiumUserProfile");
    }

    public void executeForTarget(CommandSource source, CaldrexUserImpl user, String... arguments) {
        if (arguments.length != 2) {
            this.messageHandler.sendMessage(source, "forceMergePremiumUserProfileErrorUsage");
        } else if (user == null) {
            this.messageHandler.sendMessage(source, "forceMergePremiumUserProfileErrorUserNotExist");
        } else if (!user.isPremium()) {
            this.messageHandler.sendMessage(source, "forceMergePremiumUserProfileErrorUserNotPremium");
        } else {
            CaldrexUserImpl mergedUser = this.database.fetchUserProfileByNickname(arguments[1]).orElse(null);
            if (mergedUser == null) {
                this.messageHandler.sendMessage(source, "forceMergePremiumUserProfileErrorMergedWithUserNotExist");
            } else if (source != null && this.isNonConsoleSource(source) && this.isProtectedAccount(mergedUser)) {
                this.messageHandler.sendMessage(source, "forceForbiddenProtectedAccount");
            } else if (mergedUser.isBedrock()) {
                this.messageHandler.sendMessage(source, "forceMergePremiumUserProfileErrorMergedWithUserBedrock");
            } else if (mergedUser.isPremium()) {
                this.messageHandler.sendMessage(source, "forceMergePremiumUserProfileErrorMergedWithUserPremium");
            } else {
                mergedUser.setPremiumId(user.getPremiumId());
                mergedUser.setLastNickname(user.getLastNickname());
                this.messageHandler.disconnect(user, "forceMergePremiumUserProfileSuccessKickedMessage");
                this.messageHandler.disconnect(mergedUser, "forceMergePremiumUserProfileSuccessKickedMessage");
                this.database.deleteUser(user);
                this.database.updateUser(mergedUser);
                this.messageHandler.sendMessage(source, "forceMergePremiumUserProfileSuccessMerged");
            }
        }

    }
}
