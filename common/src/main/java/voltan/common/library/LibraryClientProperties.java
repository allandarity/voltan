package voltan.common.library;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("voltan.library")
record LibraryClientProperties(String url) {
}
