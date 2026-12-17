package com.smartfood.presentation.fx;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.geometry.NodeOrientation;

/** Application language (English / Arabic) and string lookup for the JavaFX UI. */
public final class I18n {
    public static final Locale ENGLISH = Locale.ENGLISH;
    public static final Locale ARABIC = Locale.forLanguageTag("ar");

    private static final ObjectProperty<Locale> LOCALE = new SimpleObjectProperty<Locale>(ENGLISH);
    private static ResourceBundle bundle = load(ENGLISH);

    private I18n() {
    }

    public static ObjectProperty<Locale> localeProperty() {
        return LOCALE;
    }

    public static Locale getLocale() {
        return LOCALE.get();
    }

    public static boolean isArabic() {
        return "ar".equals(getLocale().getLanguage());
    }

    public static NodeOrientation orientation() {
        return isArabic() ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT;
    }

    public static void setLocale(Locale locale) {
        Locale next = locale != null && "ar".equals(locale.getLanguage()) ? ARABIC : ENGLISH;
        if (next.equals(getLocale()) && bundle != null) {
            return;
        }
        bundle = load(next);
        LOCALE.set(next);
    }

    public static String t(String key) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException | NullPointerException e) {
            return key;
        }
    }

    public static String t(String key, Object... args) {
        return MessageFormat.format(t(key), args);
    }

    private static ResourceBundle load(Locale locale) {
        String file = isArabicLocale(locale) ? "messages_ar.properties" : "messages.properties";
        InputStream in = I18n.class.getResourceAsStream(file);
        if (in == null) {
            throw new IllegalStateException("Missing translation file: " + file);
        }
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return new PropertyResourceBundle(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean isArabicLocale(Locale locale) {
        return locale != null && "ar".equals(locale.getLanguage());
    }
}
