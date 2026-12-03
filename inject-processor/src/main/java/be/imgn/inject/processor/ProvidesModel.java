package be.imgn.inject.processor;

import be.imgn.gaia.processing.source.ClassName;
import be.imgn.gaia.processing.source.CodeBlock;
import be.imgn.gaia.processing.source.TypeName;
import java.util.List;
import javax.lang.model.element.ExecutableElement;
import org.jspecify.annotations.Nullable;

/**
 * The data needed to generate one {@code @Provides} factory.
 *
 * @param packageName the package the factory is emitted into (the host's package)
 * @param factorySimpleName the generated factory's simple name
 * @param producedType the type the method produces, as the factory's type argument: its return type, boxed, or the
 *     erasure of a return type that mentions a type variable, which the factory cannot name
 * @param producedErasure the erasure of the method's return type, named by class literals
 * @param hostType the type declaring the {@code @Provides} method, as its class
 * @param hostInstanceType the host type as generated code names its instance; see {@code ModelFactory.instanceType}
 * @param methodName the {@code @Provides} method name
 * @param isStatic whether the method is static
 * @param methodParameters the method's parameters, in order
 * @param metadata an {@code AnnotationMetadata} expression for the provision's framework-related annotations, including
 *     those on the declaring type
 * @param definitionMetadata an {@code AnnotationMetadata} expression for the framework-related annotations declared on
 *     the {@code @Provides} method itself, exposed through {@code BeanDefinition}
 * @param scopeAnnotation the method's scoping annotation type, or {@code null} for prototype scope
 * @param qualifier the rendered qualifier applied to every exposed key, or {@code null}
 * @param exposedTypes the types the result is exposed as; empty means "use the factory's default single key"
 * @param contribution the collection contribution, or {@code null} when the bean binds under its own keys
 * @param producedKeyType the parameterized collection key type expression for a Set/Map-returning method, or
 *     {@code null}
 * @param isDefault whether the method is a {@code @Default} fallback recipe
 * @param isEager whether the method is {@code @Eager}: its singleton is built when the root injector is created
 * @param origin the {@code @Provides} method, which the factory is generated from
 */
record ProvidesModel(
        String packageName,
        String factorySimpleName,
        TypeName producedType,
        TypeName producedErasure,
        ClassName hostType,
        TypeName hostInstanceType,
        String methodName,
        boolean isStatic,
        List<ParameterModel> methodParameters,
        CodeBlock metadata,
        CodeBlock definitionMetadata,
        @Nullable ClassName scopeAnnotation,
        @Nullable RenderedQualifier qualifier,
        List<TypeName> exposedTypes,
        @Nullable ContributionModel contribution,
        @Nullable CodeBlock producedKeyType,
        boolean isDefault,
        boolean isEager,
        ExecutableElement origin) {}
