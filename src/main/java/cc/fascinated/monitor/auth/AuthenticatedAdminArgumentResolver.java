package cc.fascinated.monitor.auth;

import cc.fascinated.monitor.common.exception.impl.ForbiddenException;
import cc.fascinated.monitor.user.UserRole;
import cc.fascinated.monitor.user.UserRow;
import org.jspecify.annotations.NonNull;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/** Resolves the @AuthenticatedAdmin controller argument, requiring the admin role. */
@Component
public class AuthenticatedAdminArgumentResolver implements HandlerMethodArgumentResolver {
    private final AuthenticatedUserArgumentResolver userArgumentResolver;

    public AuthenticatedAdminArgumentResolver(AuthenticatedUserArgumentResolver userArgumentResolver) {
        this.userArgumentResolver = userArgumentResolver;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(AuthenticatedAdmin.class)
                && UserRow.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(@NonNull MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        UserRow user = (UserRow) this.userArgumentResolver.resolveArgument(
                parameter, mavContainer, webRequest, binderFactory);
        if (user.getRole() != UserRole.ADMIN) {
            throw new ForbiddenException("Admin access required");
        }
        return user;
    }
}
