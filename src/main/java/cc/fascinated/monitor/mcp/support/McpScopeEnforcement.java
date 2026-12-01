package cc.fascinated.monitor.mcp.support;

import io.modelcontextprotocol.common.McpTransportContext;
import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;
import org.springframework.ai.mcp.annotation.McpTool;

import java.util.Arrays;

/**
 * Enforces {@link RequiresScope} for every bean with an {@link McpTool} method by wrapping it in a proxy that checks
 * the caller's token before the method runs, so a tool cannot forget the check and the annotation is the only source
 * of truth.
 */
@Component
public class McpScopeEnforcement implements BeanPostProcessor {
    private final ObjectProvider<McpAuth> auth;

    public McpScopeEnforcement(ObjectProvider<McpAuth> auth) {
        this.auth = auth;
    }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (!hasToolMethod(bean.getClass())) {
            return bean;
        }
        ProxyFactory proxyFactory = new ProxyFactory(bean);
        proxyFactory.setProxyTargetClass(true);
        proxyFactory.addAdvice((MethodInterceptor) invocation -> {
            RequiresScope scope = AnnotatedElementUtils.findMergedAnnotation(invocation.getMethod(), RequiresScope.class);
            if (scope != null) {
                McpTransportContext context = Arrays.stream(invocation.getArguments())
                        .filter(McpTransportContext.class::isInstance)
                        .map(McpTransportContext.class::cast)
                        .findFirst()
                        .orElse(null);
                this.auth.getObject().requireScope(context, scope.value());
            }
            return invocation.proceed();
        });
        return proxyFactory.getProxy();
    }

    private static boolean hasToolMethod(Class<?> type) {
        boolean[] found = {false};
        ReflectionUtils.doWithMethods(type, method -> found[0] = true,
                method -> AnnotatedElementUtils.hasAnnotation(method, McpTool.class));
        return found[0];
    }
}
