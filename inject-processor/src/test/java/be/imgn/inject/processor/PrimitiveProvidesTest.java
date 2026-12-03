package be.imgn.inject.processor;

import static be.imgn.gaia.processing.testing.CompilationAssert.assertThat;
import static be.imgn.gaia.processing.testing.TestCompiler.javac;

import be.imgn.gaia.processing.testing.Compilation;
import be.imgn.gaia.processing.testing.TestCompiler;
import be.imgn.inject.Injector;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.tools.JavaFileObject;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A {@code @Provides} method returning a primitive binds the primitive's key, which a parameter of that primitive type
 * resolves; one returning {@code void} binds nothing and is an error. See {@link OverloadedInjectionTest} for why
 * {@code processing} is left out of {@code -Xlint:all -Werror}.
 */
class PrimitiveProvidesTest {
    private static final JavaFileObject SETTINGS = TestCompiler.source("example.Settings", """
            package example;

            import be.imgn.inject.Named;
            import be.imgn.inject.Provides;

            public class Settings {
                @Provides
                @Named("port")
                static int port() {
                    return 8080;
                }

                @Provides
                static long seed() {
                    return 42L;
                }
            }
            """);

    private static final JavaFileObject SERVER = TestCompiler.source("example.Server", """
            package example;

            import be.imgn.inject.Inject;
            import be.imgn.inject.Named;

            public class Server {
                public final int port;
                public final long seed;

                @Inject
                public Server(@Named("port") int port, long seed) {
                    this.port = port;
                    this.seed = seed;
                }
            }
            """);

    private static Compilation compile(List<JavaFileObject> sources) {
        return javac().withProcessors(new InjectProcessor())
                .withOptions("-Xlint:all,-processing", "-Werror")
                .compile(sources);
    }

    @Test
    void primitiveResultHasAFactoryOfItsWrapperKeyedByThePrimitive() {
        Compilation compilation = compile(List.of(SETTINGS));

        assertThat(compilation)
                .succeeded()
                .hadNoWarnings()
                .generatedSourceFile("example.$Settings$$seed$$Factory")
                .contains("extends Factory<Long>")
                .contains("super(long.class)")
                .contains("protected Long createInstance(Context context)");
        assertThat(compilation)
                .generatedSourceFile("example.$Settings$$port$$Factory")
                .contains("Key.of(int.class, Names.named(\"port\"))");
    }

    @Test
    void primitiveParametersResolveThePrimitiveBindings(@TempDir Path classes) throws Exception {
        Compilation compilation = compile(List.of(SETTINGS, SERVER));
        assertThat(compilation).succeeded().hadNoWarnings();
        writeClasses(compilation, classes);
        try (URLClassLoader loader = new URLClassLoader(
                new URL[] {classes.toUri().toURL()}, getClass().getClassLoader())) {
            ClassLoader previous = Thread.currentThread().getContextClassLoader();
            Thread.currentThread().setContextClassLoader(loader);
            try {
                Class<?> serverType = loader.loadClass("example.Server");
                Object server = Injector.create().getInstance(serverType);

                Assertions.assertThat(server).extracting("port", "seed").containsExactly(8080, 42L);
            } finally {
                Thread.currentThread().setContextClassLoader(previous);
            }
        }
    }

    @Test
    void voidResultIsAnError() {
        Compilation compilation =
                javac().withProcessors(new InjectProcessor()).compile(TestCompiler.source("example.Setup", """
                        package example;

                        import be.imgn.inject.Provides;

                        public class Setup {
                            @Provides
                            static void configure() {}
                        }
                        """));

        assertThat(compilation)
                .failed()
                .hadErrorContaining("@Provides configure() returns void: it must return the value it binds.");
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
}
