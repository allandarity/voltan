package voltan.watchlist.infrastructure.library;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("voltan.library")
record LibraryProperties(String url) {
}
