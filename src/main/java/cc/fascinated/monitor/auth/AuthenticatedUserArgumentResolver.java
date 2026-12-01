package cc.fascinated.monitor.auth;

import cc.fascinated.monitor.user.UserRow;
import cc.fascinated.monitor.user.session.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.NonNull;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Resolves the @AuthenticatedUser controller argument from the session token. */
@Component
public class AuthenticatedUserArgumentResolver implements HandlerMethodArgumentResolver {
    private final SessionService sessionService;

    public AuthenticatedUserArgumentResolver(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(AuthenticatedUser.class)
                && UserRow.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(@NonNull MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        String authorization = request != null ? request.getHeader("Authorization") : null;
        return this.sessionService.authenticate(authorization);
    }
}
