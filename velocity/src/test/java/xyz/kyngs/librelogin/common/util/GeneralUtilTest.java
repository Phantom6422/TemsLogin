/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeneralUtilTest {

    @Test
    void acceptsValidEmailAddresses() {
        assertTrue(GeneralUtil.isValidEmail("player@example.com"));
        assertTrue(GeneralUtil.isValidEmail("a.b+tag@sub.example.co.uk"));
        assertTrue(GeneralUtil.isValidEmail("  player@example.com  "));
    }

    @Test
    void rejectsInvalidEmailAddresses() {
        assertFalse(GeneralUtil.isValidEmail(null));
        assertFalse(GeneralUtil.isValidEmail(""));
        assertFalse(GeneralUtil.isValidEmail("player"));
        assertFalse(GeneralUtil.isValidEmail("player@example"));
        assertFalse(GeneralUtil.isValidEmail("@example.com"));
        assertFalse(GeneralUtil.isValidEmail("player@.com"));
        assertFalse(GeneralUtil.isValidEmail("player@example."));
        assertFalse(GeneralUtil.isValidEmail("player name@example.com"));
        assertFalse(GeneralUtil.isValidEmail("a@@example.com"));
    }
}
