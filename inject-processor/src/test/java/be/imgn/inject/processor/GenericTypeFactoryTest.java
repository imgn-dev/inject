package be.imgn.inject.processor;

import static be.imgn.gaia.processing.testing.CompilationAssert.assertThat;
import static be.imgn.gaia.processing.testing.TestCompiler.javac;

import be.imgn.gaia.processing.testing.Compilation;
import be.imgn.gaia.processing.testing.TestCompiler;
import java.util.List;
import javax.tools.JavaFileObject;
import org.junit.jupiter.api.Test;

/**
 * Generated code names a generic bean, host or assisted type by its parameterization with the bounds of its type
 * parameters, so that it compiles without warnings under {@code -Xlint:all -Werror}; see
 * {@link OverloadedInjectionTest} for why {@code processing} is left out.
 */
class GenericTypeFactoryTest {

    private static Compilation compile(JavaFileObject... sources) {
        return javac().withProcessors(new InjectProcessor())
                .withOptions("-Xlint:all,-processing", "-Werror")
                .compile(List.of(sources));
    }

    @Test
    void genericBeanIsParameterizedByItsBounds() {
        Compilation compilation = compile(TestCompiler.source("example.Box", """
                package example;

                import be.imgn.inject.Inject;
                import be.imgn.inject.PostConstruct;

                public class Box<T extends Number> {
                    @Inject
                    T field;

                    @Inject
                    public Box(T first) {}

                    @Inject
                    void set(T value) {}

                    @PostConstruct
                    void ready() {}
                }
                """));

        assertThat(compilation)
                .succeeded()
                .hadNoWarnings()
                .generatedSourceFile("example.$Box$$Factory")
                .contains("extends Factory<Box<Number>>")
                .contains("protected Box<Number> createInstance(Context context)")
                .contains("return new Box<>(this.<Number>getInstanceForConstructor(0, Number.class, context))")
                .contains("protected void injectFields(Box<Number> instance, Context context)");
    }

    @Test
    void unboundedTypeParameterIsObject() {
        Compilation compilation = compile(TestCompiler.source("example.Registry", """
                package example;

                import be.imgn.inject.Inject;

                public class Registry<K, V> {
                    @Inject
                    public Registry(String name) {}
                }
                """));

        assertThat(compilation)
                .succeeded()
                .hadNoWarnings()
                .generatedSourceFile("example.$Registry$$Factory")
                .contains("extends Factory<Registry<Object, Object>>");
    }

    @Test
    void genericHostOfAnInstanceProvidesMethodIsParameterized() {
        Compilation compilation = compile(TestCompiler.source("example.Host", """
                package example;

                import be.imgn.inject.Inject;
                import be.imgn.inject.Provides;

                public class Host<T> {
                    @Inject
                    public Host() {}

                    @Provides
                    Integer size(T unused) {
                        return 0;
                    }
                }
                """));

        assertThat(compilation)
                .succeeded()
                .hadNoWarnings()
                .generatedSourceFile("example.$Host$$size$$Factory")
                .contains("Host<Object> host = this.<Host<Object>>getInstanceForConstructor(0, Host.class, context)");
    }

    @Test
    void genericAssistedFactoryInterfaceIsParameterized() {
        JavaFileObject thing = TestCompiler.source("example.Thing", """
                package example;

                import be.imgn.inject.Assisted;
                import be.imgn.inject.Inject;

                public class Thing {
                    @Inject
                    public Thing(@Assisted String name) {}
                }
                """);
        JavaFileObject maker = TestCompiler.source("example.Maker", """
                package example;

                import be.imgn.inject.AssistedFactory;

                public interface Maker<T> {
                    @AssistedFactory
                    Thing create(String name);
                }
                """);

        Compilation compilation = compile(thing, maker);

        assertThat(compilation).succeeded().hadNoWarnings();
        assertThat(compilation).generatedSourceFile("example.$Maker$$Impl").contains("implements Maker<Object>");
        assertThat(compilation)
                .generatedSourceFile("example.$Maker$$Factory")
                .contains("extends Factory<Maker<Object>>");
    }

    @Test
    void genericAssistedProductIsParameterized() {
        JavaFileObject gen = TestCompiler.source("example.Gen", """
                package example;

                import be.imgn.inject.Assisted;
                import be.imgn.inject.Inject;

                public class Gen<T> {
                    @Inject
                    public Gen(@Assisted String name, Integer count) {}
                }
                """);
        JavaFileObject factory = TestCompiler.source("example.GenFactory", """
                package example;

                import be.imgn.inject.AssistedFactory;

                public interface GenFactory {
                    @AssistedFactory
                    Gen<?> create(String name);
                }
                """);

        Compilation compilation = compile(gen, factory);

        assertThat(compilation)
                .succeeded()
                .hadNoWarnings()
                .generatedSourceFile("example.$GenFactory$$Impl")
                .contains("Gen<Object> instance = new Gen<>(name, ");
    }

    @Test
    void assistedProductTakesTheReturnedParameterization() {
        JavaFileObject gen = TestCompiler.source("example.Gen", """
                package example;

                import be.imgn.inject.Assisted;
                import be.imgn.inject.Inject;

                public class Gen<T> {
                    @Inject
                    Integer count;

                    @Inject
                    public Gen(@Assisted String value, Integer count) {}
                }
                """);
        JavaFileObject factory = TestCompiler.source("example.GenFactory", """
                package example;

                import be.imgn.inject.AssistedFactory;

                public interface GenFactory {
                    @AssistedFactory
                    Gen<String> create(String value);
                }
                """);

        Compilation compilation = compile(gen, factory);

        assertThat(compilation)
                .succeeded()
                .hadNoWarnings()
                .generatedSourceFile("example.$GenFactory$$Impl")
                .contains("Gen<String> instance = new Gen<>(value, ");
    }
}
