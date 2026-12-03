package be.imgn.inject.processor;

import static be.imgn.gaia.processing.testing.CompilationAssert.assertThat;
import static be.imgn.gaia.processing.testing.TestCompiler.javac;

import be.imgn.gaia.processing.testing.Compilation;
import be.imgn.gaia.processing.testing.TestCompiler;
import javax.tools.JavaFileObject;
import org.assertj.core.api.AbstractStringAssert;
import org.junit.jupiter.api.Test;

class ProvidesTest {

    @Test
    void generatesFactoryForStaticProvidesMethod() {
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.Provides;

                public class Config {
                    @Provides
                    public static String provideName() {
                        return "hi";
                    }
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(config);

        assertThat(compilation).succeeded();
        AbstractStringAssert<?> source =
                assertThat(compilation).generatedSourceFile("example.$Config$$provideName$$Factory");
        source.contains("extends Factory<String>");
        source.contains("super(String.class)");
        source.contains("return Config.provideName()");
    }

    @Test
    void generatesFactoryForInstanceProvidesMethodResolvingHostFirst() {
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.Provides;

                public class Config {
                    @Provides
                    public String provideName() {
                        return "hi";
                    }
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(config);

        assertThat(compilation).succeeded();
        AbstractStringAssert<?> source =
                assertThat(compilation).generatedSourceFile("example.$Config$$provideName$$Factory");
        source.contains("new Parameter(\"host\", Config.class)");
        source.contains("Config host = this.<Config>getInstanceForConstructor(0, Config.class, context)");
        source.contains("return host.provideName()");
        // the host itself gets a default factory
        assertThat(compilation).generatedSourceFile("example.$Config$$Factory");
    }

    @Test
    void resolvesProvidesMethodParameters() {
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.Provides;

                public class Config {
                    @Provides
                    public static String greeting(Integer count) {
                        return "";
                    }
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(config);

        assertThat(compilation).succeeded();
        AbstractStringAssert<?> source =
                assertThat(compilation).generatedSourceFile("example.$Config$$greeting$$Factory");
        source.contains("new Parameter(\"count\", Integer.class,");
        source.contains("return Config.greeting(this.<Integer>getInstanceForConstructor(0, Integer.class, context))");
    }

    @Test
    void appliesQualifierAndScopeFromProvidesMethod() {
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.Named;
                import be.imgn.inject.Provides;
                import be.imgn.inject.Singleton;

                public class Config {
                    @Provides
                    @Named("db")
                    @Singleton
                    public static String url() {
                        return "";
                    }
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(config);

        assertThat(compilation).succeeded();
        AbstractStringAssert<?> source = assertThat(compilation).generatedSourceFile("example.$Config$$url$$Factory");
        source.contains("Key.of(String.class,");
        source.contains("Names.named(\"db\")");
        source.contains("return Optional.of(Singleton.class)");
    }

    @Test
    void exposeAsNarrowsTheProvidesResult() {
        JavaFileObject engine =
                TestCompiler.source("example.Engine", "package example;\n\npublic interface Engine {}\n");
        JavaFileObject v8 = TestCompiler.source(
                "example.V8Engine", "package example;\n\npublic class V8Engine implements Engine {}\n");
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.ExposeAs;
                import be.imgn.inject.Provides;

                public class Config {
                    @Provides
                    @ExposeAs(Engine.class)
                    public static V8Engine engine() {
                        return new V8Engine();
                    }
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(engine, v8, config);

        assertThat(compilation).succeeded();
        AbstractStringAssert<?> source =
                assertThat(compilation).generatedSourceFile("example.$Config$$engine$$Factory");
        source.contains("Key.of(Engine.class)");
        source.doesNotContain("Key.of(V8Engine.class)");
    }

    @Test
    void exposeAsOnProvidesAppliesTheMethodQualifier() {
        JavaFileObject engine =
                TestCompiler.source("example.Engine", "package example;\n\npublic interface Engine {}\n");
        JavaFileObject v8 = TestCompiler.source(
                "example.V8Engine", "package example;\n\npublic class V8Engine implements Engine {}\n");
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.ExposeAs;
                import be.imgn.inject.Named;
                import be.imgn.inject.Provides;

                public class Config {
                    @Provides
                    @Named("fast")
                    @ExposeAs(Engine.class)
                    public static V8Engine engine() {
                        return new V8Engine();
                    }
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(engine, v8, config);

        assertThat(compilation).succeeded();
        AbstractStringAssert<?> source =
                assertThat(compilation).generatedSourceFile("example.$Config$$engine$$Factory");
        source.contains("Key.of(Engine.class,");
        source.contains("Names.named(\"fast\")");
    }

    @Test
    void disambiguatesOverloadedProvidesMethods() {
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.Provides;

                public class Config {
                    @Provides
                    public static String make() {
                        return "a";
                    }

                    @Provides
                    public static Integer make(String seed) {
                        return 1;
                    }
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(config);

        assertThat(compilation).succeeded();
        assertThat(compilation).generatedSourceFile("example.$Config$$make$1$$Factory");
        assertThat(compilation).generatedSourceFile("example.$Config$$make$2$$Factory");
    }

    @Test
    void aNestedBeanNamedLikeAProvidesMethodGetsItsOwnFactory() {
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.Inject;
                import be.imgn.inject.Provides;

                public class Config {
                    @Provides
                    public static String engine() {
                        return "v8";
                    }

                    public static class engine {
                        @Inject
                        public engine() {}
                    }
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(config);

        assertThat(compilation)
                .succeeded()
                .generatedSourceFile("example.$Config$$engine$$Factory")
                .contains("return Config.engine()");
        assertThat(compilation)
                .generatedSourceFile("example.$Config$engine$$Factory")
                .contains("new Config.engine()");
    }

    @Test
    void privateProvidesMethodIsAnError() {
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.Provides;

                public class Config {
                    @Provides
                    private static String hidden() {
                        return "";
                    }
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(config);

        assertThat(compilation).failed().hadErrorCount(1).hadErrorContaining("@Provides hidden() must not be private.");
    }

    @Test
    void privateAssistedProvidesMethodIsAnError() {
        JavaFileObject config = TestCompiler.source("example.Config", """
                package example;

                import be.imgn.inject.Assisted;
                import be.imgn.inject.Provides;

                public class Config {
                    @Provides
                    private static Long legacy(@Assisted int id) {
                        return (long) id;
                    }
                }
                """);
        JavaFileObject factory = TestCompiler.source("example.ConfigFactory", """
                package example;

                import be.imgn.inject.AssistedFactory;

                public interface ConfigFactory {
                    @AssistedFactory(value = Config.class, method = "legacy")
                    Long create(int id);
                }
                """);

        Compilation compilation = javac().withProcessors(new InjectProcessor()).compile(config, factory);

        assertThat(compilation).failed().hadErrorCount(1).hadErrorContaining("@Provides legacy() must not be private.");
    }
}
