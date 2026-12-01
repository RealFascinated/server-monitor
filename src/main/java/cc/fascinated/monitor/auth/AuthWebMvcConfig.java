package cc.fascinated.monitor.auth;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/** Registers the argument resolvers that inject the authenticated user and admin into controller methods. */
@Configuration
public class AuthWebMvcConfig implements WebMvcConfigurer {
    private final AuthenticatedUserArgumentResolver authenticatedUserArgumentResolver;
    private final AuthenticatedAdminArgumentResolver authenticatedAdminArgumentResolver;

    /**
     * Creates the configuration around the resolvers it registers.
     */
    public AuthWebMvcConfig(AuthenticatedUserArgumentResolver authenticatedUserArgumentResolver,
                            AuthenticatedAdminArgumentResolver authenticatedAdminArgumentResolver) {
        this.authenticatedUserArgumentResolver = authenticatedUserArgumentResolver;
        this.authenticatedAdminArgumentResolver = authenticatedAdminArgumentResolver;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(this.authenticatedUserArgumentResolver);
        resolvers.add(this.authenticatedAdminArgumentResolver);
    }
}
