/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.common.command.commands.authorization;

import co.aikar.commands.annotation.*;
import net.kyori.adventure.audience.Audience;
import xyz.kyngs.librelogin.api.event.events.AuthenticatedEvent;
import xyz.kyngs.librelogin.common.AuthenticLibreLogin;
import xyz.kyngs.librelogin.common.authorization.AuthenticAuthorizationProvider;
import xyz.kyngs.librelogin.common.command.InvalidCommandArgument;
import xyz.kyngs.librelogin.common.config.ConfigurationKeys;
import xyz.kyngs.librelogin.common.util.GeneralUtil;

import java.util.concurrent.CompletionStage;

@CommandAlias("register|reg")
public class RegisterCommand<P> extends AuthorizationCommand<P> {
    public RegisterCommand(AuthenticLibreLogin<P, ?> premium) {
        super(premium);
    }

    @Default
    @Syntax("{@@syntax.register}")
    @CommandCompletion("%autocomplete.register")
    public CompletionStage<Void> onRegister(Audience sender, P player, @Single String password, @Single String passwordRepeat, @Optional String email) {
        return runAsync(() -> {
            checkUnauthorized(player);
            var user = getUser(player);

            if (user.isRegistered()) throw new InvalidCommandArgument(getMessage("error-already-registered"));
            if (!password.contentEquals(passwordRepeat))
                throw new InvalidCommandArgument(getMessage("error-password-not-match"));

            var mailEnabled = plugin.getConfiguration().get(ConfigurationKeys.MAIL_ENABLED);
            var address = email == null ? null : email.trim();

            if (mailEnabled && address != null && !address.isEmpty() && !GeneralUtil.isValidEmail(address)) {
                throw new InvalidCommandArgument(getMessage("error-invalid-email"));
            }

            setPassword(sender, user, password, "info-registering");
            sender.sendMessage(getMessage("info-registered"));

            if (mailEnabled && address != null && !address.isEmpty()) {
                var mailHandler = plugin.getEmailHandler();

                if (mailHandler == null) {
                    throw new InvalidCommandArgument(getMessage("error-mail-not-sent"));
                }

                var uuid = plugin.getPlatformHandle().getUUIDForPlayer(player);
                var token = GeneralUtil.generateAlphanumericText(16);

                try {
                    mailHandler.sendVerificationMail(address, token, user.getLastNickname());
                    getAuthorizationProvider().getEmailConfirmCache().put(uuid,
                            new AuthenticAuthorizationProvider.EmailVerifyData(address, token, uuid));
                } catch (Exception e) {
                    if (plugin.getConfiguration().get(ConfigurationKeys.DEBUG)) {
                        getLogger().debug("Cannot send verification mail to " + address + " for " + player);
                        e.printStackTrace();
                    }
                    throw new InvalidCommandArgument(getMessage("error-mail-not-sent"));
                }

                sender.sendMessage(getMessage("info-verification-mail-sent"));
            }

            getAuthorizationProvider().authorize(user, player, AuthenticatedEvent.AuthenticationReason.REGISTER);
        });
    }

}
