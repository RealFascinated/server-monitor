package cc.fascinated.monitor.server.access;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/** Registers the argument resolver that injects the authenticated server into ingest controller methods. */
@Configuration
public class ServerAccessWebMvcConfig implements WebMvcConfigurer {
    private final AuthenticatedServerArgumentResolver authenticatedServerArgumentResolver;

    /**
     * Creates the configuration around the resolver it registers.
     */
    public ServerAccessWebMvcConfig(AuthenticatedServerArgumentResolver authenticatedServerArgumentResolver) {
        this.authenticatedServerArgumentResolver = authenticatedServerArgumentResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(this.authenticatedServerArgumentResolver);
    }
}
