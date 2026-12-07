package be.imgn.inject;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Registers the annotated bean only when a property matches. Evaluated at container construction:
 *
 * <ul>
 *   <li>the property is absent — matches only if {@link #matchIfMissing()} is {@code true};
 *   <li>{@link #havingValue()} is empty — matches whenever the property is present, with any value;
 *   <li>{@link #havingValue()} is set — matches only when the property equals it.
 * </ul>
 *
 * <p>Properties come from the container's condition context: the injector's own properties first
 * ({@link Injector.Builder#property(String, String)}), then system properties.
 */
@ConditioningAnnotation
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface ConditionalOnProperty {

    /**
     * Returns the property name to test.
     *
     * @return the property name to test
     */
    String value();

    /**
     * Returns the required property value; empty means "present with any value".
     *
     * @return the required property value; empty means "present with any value"
     */
    String havingValue() default "";

    /**
     * Returns whether the bean is registered when the property is absent.
     *
     * @return whether the bean is registered when the property is absent
     */
    boolean matchIfMissing() default false;
}
