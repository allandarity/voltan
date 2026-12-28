package voltan.common.library;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import voltan.common.library.api.LibraryApi;

/** Import this to ask library-service. The calls themselves are generated from api/library.yaml. */
@Configuration
@EnableConfigurationProperties(LibraryClientProperties.class)
public class LibraryClientConfig {

    @Bean
    LibraryClient libraryClient(RestClient.Builder builder, LibraryClientProperties properties) {
        RestClient client = builder.baseUrl(properties.url())
                .requestInterceptor(LibraryClientConfig::passTokenAlong)
                .build();
        return new LibraryClient(HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client)).build()
                .createClient(LibraryApi.class));
    }

    private static ClientHttpResponse passTokenAlong(HttpRequest request, byte[] body,
                                                     ClientHttpRequestExecution execution) throws java.io.IOException {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken user) {
            request.getHeaders().setBearerAuth(user.getToken().getTokenValue());
        }
        return execution.execute(request, body);
    }
}
