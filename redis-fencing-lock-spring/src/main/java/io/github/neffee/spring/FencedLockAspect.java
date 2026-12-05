package io.github.neffee.spring;

import io.github.neffee.FencedLockManager;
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

@Aspect
public final class FencedLockAspect {
    private final FencedLockManager lockManager;
    private final SpelExpressionParser expressionParser = new SpelExpressionParser();
    private final DefaultParameterNameDiscoverer parameterNameDiscoverer = new DefaultParameterNameDiscoverer();
    private static final Pattern VARIABLE = Pattern.compile("#([A-Za-z_$][A-Za-z0-9_$]*)");

    public FencedLockAspect(FencedLockManager lockManager) {
        this.lockManager = lockManager;
    }

    @Around("@annotation(fencedLock)")
    public Object acquireAndInvoke(ProceedingJoinPoint joinPoint, FencedLock fencedLock) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();
        String resource = evaluateResource(fencedLock.value(), method, joinPoint.getArgs());
        try (io.github.neffee.FencedLock ignored = lockManager.acquire(resource)) {
            return joinPoint.proceed();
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