package voltan.watchlist.service;

import java.text.Normalizer;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

final class FilmTitles {

    private FilmTitles() {
    }

    /** Ignores case, accents and punctuation, so "WALL·E" is the same as "Wall-E". */
    static boolean areSame(@Nullable String one, @Nullable String other) {
        return one != null && other != null && normalise(one).equals(normalise(other));
    }

    private static String normalise(String title) {
        String plain = Normalizer.normalize(title, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replace("&", " and ")
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .strip();
        // A title made only of symbols still has to be comparable
        return plain.isEmpty() ? title.strip() : plain;
    }
}
