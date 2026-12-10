package babyshop.util;

import java.text.Normalizer;
import java.util.Locale;

public final class SlugUtils {

    private SlugUtils() {
    }

    public static String generate(String value) {

        String slug = value
                .trim()
                .toLowerCase(Locale.ROOT)
                .replace("ı", "i");

        slug = Normalizer.normalize(
                slug,
                Normalizer.Form.NFD
        );

        slug = slug.replaceAll("\\p{M}", "");

        slug = slug.replaceAll("[^a-z0-9]+", "-");

        slug = slug.replaceAll("^-+|-+$", "");

        return slug;
    }
}