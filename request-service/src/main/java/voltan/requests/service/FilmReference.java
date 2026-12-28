package voltan.requests.service;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/** The ways people point at a film: a Letterboxd page, a boxd.it short link, or simply its title. */
public sealed interface FilmReference {

    /** What to look for in a film database. */
    record Search(String title, @Nullable Integer year) {
    }

    /** Names the film in its address, sometimes with the year: "dune-2021". */
    record Page(String slug) implements FilmReference {

        private static final Pattern WITH_YEAR = Pattern.compile("(.+)-((?:18|19|20)\\d{2})(?:-\\d)?");

        /** In order of preference. "blade-runner-2049" shows that a number at the end need not be a year. */
        public List<Search> searches() {
            var asTitle = new Search(slug.replace('-', ' '), null);
            Matcher dated = WITH_YEAR.matcher(slug);
            return dated.matches()
                    ? List.of(new Search(dated.group(1).replace('-', ' '), Integer.valueOf(dated.group(2))), asTitle)
                    : List.of(asTitle);
        }
    }

    /** Says nothing about the film until it is followed. */
    record ShortLink(String code) implements FilmReference {
    }

    /** One short word, such as "Tenet" or "dGNE", which can be a title or the code of a short link. */
    record TitleOrCode(String text) implements FilmReference {
    }

    record Title(String text) implements FilmReference {
    }

    Pattern PAGE = Pattern.compile(
            "(?:https?://)?(?:www\\.)?letterboxd\\.com/(?:[\\w-]+/)?film/([a-z0-9-]+)(?:[/?#].*)?", Pattern.CASE_INSENSITIVE);
    Pattern SHORT_LINK = Pattern.compile(
            "(?:https?://)?(?:www\\.)?boxd\\.it/([a-z0-9]+)(?:[/?#].*)?", Pattern.CASE_INSENSITIVE);
    Pattern ANY_LINK = Pattern.compile("(?:https?://|www\\.|(?:letterboxd\\.com|boxd\\.it)/).*", Pattern.CASE_INSENSITIVE);
    Pattern BARE_SLUG = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)+");
    Pattern BARE_CODE = Pattern.compile("[A-Za-z0-9]{2,8}");

    /** @throws UnrecognisedLinkException for a link to anything but a film on Letterboxd */
    static FilmReference parse(String input) {
        String text = input.strip();
        Matcher page = PAGE.matcher(text);
        if (page.matches()) {
            return new Page(page.group(1).toLowerCase(Locale.ROOT));
        }
        Matcher shortLink = SHORT_LINK.matcher(text);
        if (shortLink.matches()) {
            return new ShortLink(shortLink.group(1));
        }
        if (ANY_LINK.matcher(text).matches()) {
            throw new UnrecognisedLinkException();
        }
        if (BARE_SLUG.matcher(text).matches()) {
            return new Page(text);
        }
        return BARE_CODE.matcher(text).matches() ? new TitleOrCode(text) : new Title(text);
    }
}
