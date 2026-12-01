package cc.fascinated.monitor.server.access;

import cc.fascinated.monitor.server.domain.ServerRow;
import cc.fascinated.monitor.server.ingest.ServerIngestService;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.NonNull;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Resolves the @AuthenticatedServer controller argument from the ingest token on the request. */
@Component
public class AuthenticatedServerArgumentResolver implements HandlerMethodArgumentResolver {
    private final ServerIngestService serverIngestService;

    public AuthenticatedServerArgumentResolver(ServerIngestService serverIngestService) {
        this.serverIngestService = serverIngestService;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(AuthenticatedServer.class) && ServerRow.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(@NonNull MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        String authorization = request != null ? request.getHeader("Authorization") : null;
        return this.serverIngestService.authenticateIngestRequest(authorization);
    }
}
