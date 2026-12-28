package voltan.watchlist.config;

import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.relational.core.mapping.event.BeforeConvertCallback;
import voltan.watchlist.entity.WatchlistItem;

@Configuration
class PersistenceConfig {

    /** Rather than letting the database do it, because reading IDs back stops a long list from being saved in batches. */
    @Bean
    BeforeConvertCallback<WatchlistItem> itemIds() {
        return item -> item.id() == null ? item.withId(UUID.randomUUID()) : item;
    }
}
