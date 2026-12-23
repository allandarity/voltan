package voltan.watchlist.domain;

import java.text.Normalizer;
import java.util.Locale;

public record FilmTitle(String value) {

    public FilmTitle {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("A film needs a title");
        }
    }

    /** Ignores case, accents and punctuation, so "WALL·E" is the same as "Wall-E". */
    public boolean isSameAs(FilmTitle other) {
        return normalised().equals(other.normalised());
    }

    private String normalised() {
        String plain = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replace("&", " and ")
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .strip();
        // A title made only of symbols still has to be comparable
        return plain.isEmpty() ? value.strip() : plain;
    }

    @Override
    public String toString() {
        return value;
    }
}
