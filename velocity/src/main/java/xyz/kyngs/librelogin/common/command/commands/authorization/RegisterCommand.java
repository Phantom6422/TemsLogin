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
            var emailRequired = mailEnabled && plugin.getConfiguration().get(ConfigurationKeys.REQUIRE_EMAIL);
            var address = email == null ? null : email.trim();

            if (emailRequired && (address == null || address.isEmpty())) {
                throw new InvalidCommandArgument(getMessage("error-email-required"));
            }

            if (mailEnabled && address != null && !address.isEmpty() && !GeneralUtil.isValidEmail(address)) {
                throw new InvalidCommandArgument(getMessage("error-invalid-email"));
            }

            var mailHandler = plugin.getEmailHandler();

            if (emailRequired) {
                // Do not set the password or authorize yet: the account is only registered after the
                // email token is verified. Disconnecting or letting the token expire discards the pending
                // registration, so /login cannot bypass the email requirement.
                sender.sendMessage(getMessage("info-registering"));

                var hash = createPasswordHash(password);
                var uuid = plugin.getPlatformHandle().getUUIDForPlayer(player);
                var token = GeneralUtil.generateAlphanumericText(16);

                if (mailHandler == null) {
                    throw new InvalidCommandArgument(getMessage("error-mail-not-sent"));
                }

                try {
                    mailHandler.sendVerificationMail(address, token, user.getLastNickname());
                    getAuthorizationProvider().getEmailConfirmCache().put(uuid,
                            new AuthenticAuthorizationProvider.EmailVerifyData(address, token, uuid, hash));
                } catch (Exception e) {
                    if (plugin.getConfiguration().get(ConfigurationKeys.DEBUG)) {
                        getLogger().debug("Cannot send verification mail to " + address + " for " + player);
                        e.printStackTrace();
                    }
                    throw new InvalidCommandArgument(getMessage("error-mail-not-sent"));
                }

                sender.sendMessage(getMessage("info-verification-mail-sent"));
                sender.sendMessage(getMessage("info-registration-pending"));
                return;
            }

            setPassword(sender, user, password, "info-registering");
            sender.sendMessage(getMessage("info-registered"));

            if (mailEnabled && address != null && !address.isEmpty()) {
                if (mailHandler == null) {
                    throw new InvalidCommandArgument(getMessage("error-mail-not-sent"));
                }

                var uuid = plugin.getPlatformHandle().getUUIDForPlayer(player);
                var token = GeneralUtil.generateAlphanumericText(16);

                try {
                    mailHandler.sendVerificationMail(address, token, user.getLastNickname());
                    getAuthorizationProvider().getEmailConfirmCache().put(uuid,
                            new AuthenticAuthorizationProvider.EmailVerifyData(address, token, uuid, null));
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
