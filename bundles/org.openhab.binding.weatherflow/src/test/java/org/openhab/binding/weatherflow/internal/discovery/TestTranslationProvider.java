/*
 * Copyright (c) 2010-2026 Contributors to the openHAB project
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information.
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 */
package org.openhab.binding.weatherflow.internal.discovery;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;
import org.openhab.core.i18n.TranslationProvider;
import org.osgi.framework.Bundle;

/**
 * Translates with the English texts of the binding.
 *
 * @author Dave J Schoepel - Initial contribution
 */
@NonNullByDefault
class TestTranslationProvider implements TranslationProvider {
    private final ResourceBundle texts = ResourceBundle.getBundle("OH-INF.i18n.weatherflow", Locale.ROOT);

    @Override
    public @Nullable String getText(@Nullable Bundle bundle, @Nullable String key, @Nullable String defaultText,
            @Nullable Locale locale) {
        return getText(bundle, key, defaultText, locale, new Object[0]);
    }

    @Override
    public @Nullable String getText(@Nullable Bundle bundle, @Nullable String key, @Nullable String defaultText,
            @Nullable Locale locale, @Nullable Object @Nullable... arguments) {
        if (key == null) {
            return defaultText;
        }
        try {
            return MessageFormat.format(texts.getString(key), arguments);
        } catch (MissingResourceException e) {
            return defaultText;
        }
    }
}
