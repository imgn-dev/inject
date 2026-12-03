package be.imgn.inject.processor;

import static be.imgn.gaia.processing.testing.CompilationAssert.assertThat;
import static be.imgn.gaia.processing.testing.TestCompiler.javac;

import be.imgn.gaia.processing.testing.Compilation;
import be.imgn.gaia.processing.testing.TestCompiler;
import be.imgn.inject.Injector;
import be.imgn.inject.Key;
import be.imgn.inject.Types;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import javax.tools.JavaFileObject;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A {@code @Provides} method returning a parameterized type gets a factory of that type, which compiles without
 * warnings under {@code -Xlint:all -Werror}; see {@link OverloadedInjectionTest} for why {@code processing} is left
 * out.
 */
class ParameterizedProvidesTest {
    private static final JavaFileObject DESCRIPTOR = TestCompiler.source("example.Descriptor", """
            package example;

            public record Descriptor(String name) {}
            """);

    private static final JavaFileObject DEFAULTS = TestCompiler.source("example.Defaults", """
            package example;

            import be.imgn.inject.Default;
            import be.imgn.inject.Provides;
            import java.util.Set;

            public class Defaults {
                @Provides
                @Default
                static Set<Descriptor> descriptors() {
                    return Set.of();
                }
            }
            """);

    private static Compilation compile(List<JavaFileObject> sources) {
        return javac().withProcessors(new InjectProcessor())
                .withOptions("-Xlint:all,-processing", "-Werror")
                .compile(sources);
    }

    @Test
    void staticDefaultSetHasAParameterizedFactory() {
        Compilation compilation = compile(List.of(DESCRIPTOR, DEFAULTS));

        assertThat(compilation)
                .succeeded()
                .hadNoWarnings()
                .generatedSourceFile("example.$Defaults$$descriptors$$Factory")
                .contains("extends Factory<Set<Descriptor>>")
                .contains("protected Set<Descriptor> createInstance(Context context)")
                .contains("Key.of(Types.setOf(Descriptor.class))");
    }

    @Test
    void instanceMethodReturningAMapHasAParameterizedFactory() {
        JavaFileObject catalog = TestCompiler.source("example.Catalog", """
                package example;

                import be.imgn.inject.Inject;
                import be.imgn.inject.Provides;
                import be.imgn.inject.Singleton;
                import java.util.Map;

                public class Catalog {
                    @Inject
                    public Catalog() {}

                    @Provides
                    @Singleton
                    Map<String, Descriptor> byName() {
                        return Map.of();
                    }
                }
                """);

        Compilation compilation = compile(List.of(DESCRIPTOR, catalog));

        assertThat(compilation)
                .succeeded()
                .hadNoWarnings()
                .generatedSourceFile("example.$Catalog$$byName$$Factory")
                .contains("extends Factory<Map<String, Descriptor>>")
                .contains("protected Map<String, Descriptor> createInstance(Context context)");
    }

    @Test
    void qualifiedWildcardAndArrayResultsHaveParameterizedFactories() {
        JavaFileObject wiring = TestCompiler.source("example.Wiring", """
                package example;

                import be.imgn.inject.Named;
                import be.imgn.inject.Provides;
                import java.util.List;
                import java.util.function.Supplier;

                public class Wiring {
                    @Provides
                    @Named("names")
                    static List<String> names() {
                        return List.of();
                    }

                    @Provides
                    static Supplier<? extends Descriptor> supplier() {
                        return () -> new Descriptor("supplied");
                    }

                    @Provides
                    static List<String>[] lists() {
                        return null;
                    }
                }
                """);

        Compilation compilation = compile(List.of(DESCRIPTOR, wiring));

        assertThat(compilation).succeeded().hadNoWarnings();
        assertThat(compilation)
                .generatedSourceFile("example.$Wiring$$names$$Factory")
                .contains("extends Factory<List<String>>")
                .contains("Key.of(List.class, Names.named(\"names\"))");
        assertThat(compilation)
                .generatedSourceFile("example.$Wiring$$supplier$$Factory")
                .contains("extends Factory<Supplier<? extends Descriptor>>");
        assertThat(compilation)
                .generatedSourceFile("example.$Wiring$$lists$$Factory")
                .contains("extends Factory<List<String>[]>");
    }

    @Test
    void theDefaultSetResolvesEmpty(@TempDir Path classes) throws Exception {
        withClasses(classes, List.of(DESCRIPTOR, DEFAULTS), loader -> {
            Object descriptors = Injector.create().getInstance(descriptorsKey(loader));

            Assertions.assertThat(descriptors).isEqualTo(Set.of());
        });
    }

    @Test
    void contributionsWinOverTheDefaultSet(@TempDir Path classes) throws Exception {
        JavaFileObject contributions = TestCompiler.source("example.Contributions", """
                package example;

                import be.imgn.inject.IntoSet;
                import be.imgn.inject.Provides;

                public class Contributions {
                    @Provides
                    @IntoSet(Descriptor.class)
                    static Descriptor position() {
                        return new Descriptor("position");
                    }

                    @Provides
                    @IntoSet(Descriptor.class)
                    static Descriptor velocity() {
                        return new Descriptor("velocity");
                    }
                }
                """);

        withClasses(classes, List.of(DESCRIPTOR, DEFAULTS, contributions), loader -> {
            Object descriptors = Injector.create().getInstance(descriptorsKey(loader));

            Assertions.assertThat(descriptors)
                    .asInstanceOf(InstanceOfAssertFactories.collection(Object.class))
                    .extracting(Object::toString)
                    .containsExactlyInAnyOrder("Descriptor[name=position]", "Descriptor[name=velocity]");
        });
    }

    /** {@return the key of {@code Set<example.Descriptor>}} */
    private static Key<?> descriptorsKey(ClassLoader loader) throws ClassNotFoundException {
        return Key.of(Types.setOf(loader.loadClass("example.Descriptor")));
    }

    /** Compiles {@code sources} into {@code classes}, then runs {@code action} with them as the context loader. */
    private void withClasses(Path classes, List<JavaFileObject> sources, LoaderAction action) throws Exception {
        Compilation compilation = compile(sources);
        assertThat(compilation).succeeded().hadNoWarnings();
        writeClasses(compilation, classes);
        try (URLClassLoader loader = new URLClassLoader(
                new URL[] {classes.toUri().toURL()}, getClass().getClassLoader())) {
            ClassLoader previous = Thread.currentThread().getContextClassLoader();
            Thread.currentThread().setContextClassLoader(loader);
            try {
                action.run(loader);
            } finally {
                Thread.currentThread().setContextClassLoader(previous);
            }
        }
    }

    private static void writeClasses(Compilation compilation, Path directory) throws Exception {
        String marker = "CLASS_OUTPUT/";
        for (JavaFileObject file : compilation.generatedFiles()) {
            String name = file.getName();
            int index = name.indexOf(marker);
            if (index < 0) {
                continue;
            }
            Path target = directory.resolve(name.substring(index + marker.length()));
            Files.createDirectories(target.getParent());
            try (InputStream in = file.openInputStream()) {
                Files.write(target, in.readAllBytes());
            }
        }
    }

    @FunctionalInterface
    private interface LoaderAction {
        void run(ClassLoader loader) throws Exception;
    }
}
