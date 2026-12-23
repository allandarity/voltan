package voltan.watchlist.infrastructure.letterboxd;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import voltan.watchlist.application.UnreadableWatchlistException;
import voltan.watchlist.application.WatchlistFileReader;
import voltan.watchlist.domain.FilmTitle;
import voltan.watchlist.domain.LetterboxdUri;
import voltan.watchlist.domain.ListedFilm;

/** Reads the watchlist.csv from a Letterboxd export: Date, Name, Year, Letterboxd URI. */
@Component
class LetterboxdCsvReader implements WatchlistFileReader {

    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setHeader().setSkipHeaderRecord(true).setTrim(true).setIgnoreEmptyLines(true).get();

    @Override
    public List<ListedFilm> read(byte[] file) {
        String text = new String(file, StandardCharsets.UTF_8);
        if (text.startsWith(BYTE_ORDER_MARK)) {
            text = text.substring(BYTE_ORDER_MARK.length());
        }
        try (CSVParser parser = CSVParser.parse(text, FORMAT)) {
            return read(parser);
        } catch (UncheckedIOException | IOException | IllegalArgumentException | IllegalStateException e) {
            throw new UnreadableWatchlistException("This file could not be read as a CSV.");
        }
    }

    private static List<ListedFilm> read(CSVParser parser) {
        if (!parser.getHeaderNames().containsAll(List.of("Name", "Year", "Letterboxd URI"))) {
            throw new UnreadableWatchlistException(
                    "This doesn't look like a Letterboxd watchlist. Upload the watchlist.csv from your export.");
        }
        var films = new LinkedHashMap<LetterboxdUri, ListedFilm>();
        for (CSVRecord record : parser) {
            String title = field(record, "Name");
            String link = field(record, "Letterboxd URI");
            if (title != null && link != null) {
                var uri = new LetterboxdUri(link);
                films.putIfAbsent(uri, new ListedFilm(uri, new FilmTitle(title), year(record), addedOn(record)));
            }
        }
        if (films.isEmpty()) {
            throw new UnreadableWatchlistException("There are no films in this file.");
        }
        return List.copyOf(films.values());
    }

    private static @Nullable String field(CSVRecord record, String name) {
        String value = record.isSet(name) ? record.get(name) : null;
        return value == null || value.isBlank() ? null : value;
    }

    private static @Nullable Integer year(CSVRecord record) {
        String year = field(record, "Year");
        return year != null && year.matches("\\d{4}") ? Integer.valueOf(year) : null;
    }

    private static @Nullable LocalDate addedOn(CSVRecord record) {
        String date = field(record, "Date");
        try {
            return date == null ? null : LocalDate.parse(date);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
