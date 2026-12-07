package be.imgn.inject;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class InjectorBuilderTest {
    @Test
    void builderBindsInstanceByType() {
        Injector injector = Injector.builder().bind(String.class, "fake").build();
        assertThat(injector.getInstance(String.class)).isEqualTo("fake");
        assertThat(injector.getInstance(Key.of(String.class))).isEqualTo("fake");
    }

    @Test
    void builderBindsInstanceByKey() {
        Injector injector = Injector.builder()
                .bind(Key.of(String.class, Names.named("db")), "jdbc")
                .build();
        assertThat(injector.getInstance(Key.of(String.class, Names.named("db"))))
                .isEqualTo("jdbc");
    }

    @Test
    void laterBindWinsForSameKey() {
        Injector injector = Injector.builder()
                .bind(String.class, "first")
                .bind(String.class, "second")
                .build();
        assertThat(injector.getInstance(String.class)).isEqualTo("second");
    }

    @Test
    @SuppressWarnings("NullAway")
    void builderRejectsNulls() {
        assertThatNullPointerException().isThrownBy(() -> Injector.builder().bind(String.class, null));
    }

    @Test
    @SuppressWarnings("NullAway")
    void propertyRejectsNulls() {
        assertThatNullPointerException()
                .isThrownBy(() -> Injector.builder().property(null, "value"))
                .withMessage("name");
        assertThatNullPointerException()
                .isThrownBy(() -> Injector.builder().property("name", null))
                .withMessage("value");
    }

    @Test
    @SuppressWarnings("NullAway")
    void propertiesRejectsNulls() {
        var nullName = new HashMap<String, String>();
        nullName.put(null, "value");
        var nullValue = new HashMap<String, String>();
        nullValue.put("name", null);
        assertThatNullPointerException()
                .isThrownBy(() -> Injector.builder().properties(null))
                .withMessage("entries");
        assertThatNullPointerException()
                .isThrownBy(() -> Injector.builder().properties(nullName))
                .withMessage("property name");
        assertThatNullPointerException()
                .isThrownBy(() -> Injector.builder().properties(nullValue))
                .withMessage("property value");
    }

    @Test
    void propertiesReturnTheBuilder() {
        Injector.Builder builder = Injector.builder();
        assertThat(builder.property("a", "1")).isSameAs(builder);
        assertThat(builder.properties(Map.of("b", "2"))).isSameAs(builder);
    }
}
