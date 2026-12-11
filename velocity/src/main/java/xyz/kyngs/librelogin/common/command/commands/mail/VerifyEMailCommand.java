/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.common.command.commands.mail;

import co.aikar.commands.annotation.CommandAlias;
import co.aikar.commands.annotation.CommandCompletion;
import co.aikar.commands.annotation.Default;
import co.aikar.commands.annotation.Syntax;
import net.kyori.adventure.audience.Audience;
import xyz.kyngs.librelogin.api.event.events.AuthenticatedEvent;
import xyz.kyngs.librelogin.common.AuthenticLibreLogin;
import xyz.kyngs.librelogin.common.command.InvalidCommandArgument;
import xyz.kyngs.librelogin.common.util.GeneralUtil;

import java.util.concurrent.CompletionStage;

@CommandAlias("verifyemail")
public class VerifyEMailCommand<P> extends EMailCommand<P> {

    public VerifyEMailCommand(AuthenticLibreLogin<P, ?> plugin) {
        super(plugin);
    }

    @Default
    @Syntax("{@@syntax.verify-email}")
    @CommandCompletion("%autocomplete.verify-email")
    public CompletionStage<Void> onVerifyMail(P player, Audience sender, String token) {
        return runAsync(() -> {
            var user = getUser(player);
            var uuid = plugin.getPlatformHandle().getUUIDForPlayer(player);

            var cached = plugin.getAuthorizationProvider().getEmailConfirmCache().getIfPresent(uuid);
            if (cached == null) {
                throw new InvalidCommandArgument(getMessage("error-no-mail-confirm"));
            }
            if (!GeneralUtil.constantTimeEquals(cached.token(), token)) {
                throw new InvalidCommandArgument(getMessage("error-wrong-mail-verify"));
            }
            plugin.getAuthorizationProvider().getEmailConfirmCache().invalidate(uuid);

            user.setEmail(cached.email());

            if (cached.pendingPassword() != null) {
                user.setHashedPassword(cached.pendingPassword());
            }

            getDatabaseProvider().updateUser(user);

            // Tokens sent to the old address must not remain usable after the email changes.
            plugin.getAuthorizationProvider().getPasswordResetCache().invalidate(uuid);

            if (cached.pendingPassword() != null) {
                sender.sendMessage(getMessage("info-registered"));
                if (!plugin.getAuthorizationProvider().isAuthorized(player)) {
                    plugin.getAuthorizationProvider().authorize(user, player, AuthenticatedEvent.AuthenticationReason.REGISTER);
                }
            }

            sender.sendMessage(getMessage("info-mail-verified"));
        });
    }
}
