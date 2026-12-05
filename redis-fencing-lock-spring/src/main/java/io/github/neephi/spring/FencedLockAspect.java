package io.github.neephi.spring;

import io.github.neephi.FencedLockManager;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.spel.SpelEvaluationException;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.common.TemplateParserContext;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.lang.reflect.Method;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Applies {@link FencedLock} by acquiring the resource before invoking the annotated method. */
@Aspect
public final class FencedLockAspect {
    private final FencedLockManager lockManager;
    private final SpelExpressionParser expressionParser = new SpelExpressionParser();
    private final DefaultParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();
    private static final Pattern VARIABLE = Pattern.compile("#([A-Za-z_$][A-Za-z0-9_$]*)");

    /**
     * Creates the aspect with the manager used to acquire method locks.
     *
     * @param lockManager manager used to acquire and release locks
     */
    public FencedLockAspect(FencedLockManager lockManager) {
        this.lockManager = lockManager;
    }

    /**
     * Acquires the annotated resource, invokes the method, and releases the lock when invocation completes.
     *
     * @param joinPoint invocation being intercepted
     * @param fencedLock annotation that describes the resource expression
     * @return the intercepted method's result
     * @throws Throwable if the intercepted method or invocation chain throws
     */
    @Around("@annotation(fencedLock)")
    public Object acquireAndInvoke(ProceedingJoinPoint joinPoint, FencedLock fencedLock) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        int tokenParameterIndex = fencedLock.tokenParameterIndex();
        validateTokenParameter(method, tokenParameterIndex);
        String resource = evaluateResource(fencedLock.value(), method, joinPoint.getArgs());
        try (io.github.neephi.FencedLock ignored = lockManager.acquire(resource)) {
            if (tokenParameterIndex < 0) {
                return joinPoint.proceed();
            }
            Object[] arguments = joinPoint.getArgs().clone();
            arguments[tokenParameterIndex] = ignored.token();
            return joinPoint.proceed(arguments);
        }
    }

    private static void validateTokenParameter(Method method, int tokenParameterIndex) {
        if (tokenParameterIndex == -1) {
            return;
        }
        if (tokenParameterIndex < 0 || tokenParameterIndex >= method.getParameterCount()) {
            throw new IllegalArgumentException("Fenced lock token parameter index is outside the method parameters");
        }
        Class<?> parameterType = method.getParameterTypes()[tokenParameterIndex];
        if (parameterType != long.class && parameterType != Long.class) {
            throw new IllegalArgumentException("Fenced lock token parameter must have type long or Long");
        }
    }

    private String evaluateResource(String template, Method method, Object[] arguments) {
        EvaluationContext context = new StandardEvaluationContext();
        String[] parameterNames = parameterNameDiscoverer.getParameterNames(method);
        if (parameterNames != null) {
            for (int index = 0; index < parameterNames.length; index++) {
                context.setVariable(parameterNames[index], arguments[index]);
            }
        }
        try {
            Object value;
            if (template.contains("#{")) {
                Expression expression = expressionParser.parseExpression(template, new TemplateParserContext());
                value = expression.getValue(context);
            } else {
                value = replaceVariables(template, context);
            }
            if (value == null || value.toString().isBlank()) {
                throw new IllegalArgumentException("Fenced lock resource expression evaluated to a blank value");
            }
            return value.toString();
        } catch (SpelEvaluationException exception) {
            throw new IllegalArgumentException("Unable to evaluate fenced lock resource: " + template, exception);
        }
    }

    private static String replaceVariables(String template, EvaluationContext context) {
        Matcher matcher = VARIABLE.matcher(template);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            Object value = context.lookupVariable(matcher.group(1));
            if (value == null) {
                throw new IllegalArgumentException("Unknown fenced lock resource variable: " + matcher.group(1));
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(value.toString()));
        }
        matcher.appendTail(result);
        return result.toString();
    }
}