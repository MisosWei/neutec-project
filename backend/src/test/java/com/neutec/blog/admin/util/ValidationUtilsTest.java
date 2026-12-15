package com.neutec.blog.admin.util;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;
import lombok.Value;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ValidationUtilsTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void simpleProperty() {
        assertThat(singlePath(validator.validate(new Article("", List.of(), new Inner("ok")))))
                .isEqualTo("title");
    }

    @Test
    void listElementKeepsIndex() {
        assertThat(
                        singlePath(
                                validator.validate(
                                        new Article("t", List.of("ok", ""), new Inner("ok")))))
                .isEqualTo("tags[1]");
    }

    @Test
    void nestedPropertyKeepsPrefix() {
        assertThat(singlePath(validator.validate(new Article("t", List.of(), new Inner("")))))
                .isEqualTo("inner.name");
    }

    @Test
    void methodParameterBeanSkipsMethodAndParameterNodes() throws Exception {
        Method method = Service.class.getDeclaredMethod("create", Article.class);
        Set<ConstraintViolation<Service>> violations =
                validator
                        .forExecutables()
                        .validateParameters(
                                new Service(),
                                method,
                                new Object[] {new Article("t", List.of(""), new Inner("ok"))});

        assertThat(singlePath(violations)).isEqualTo("tags[0]");
    }

    @Test
    void methodParameterItselfUsesParameterName() throws Exception {
        Method method = Service.class.getDeclaredMethod("page", int.class);
        Set<ConstraintViolation<Service>> violations =
                validator
                        .forExecutables()
                        .validateParameters(new Service(), method, new Object[] {0});

        assertThat(singlePath(violations)).isEqualTo(method.getParameters()[0].getName());
    }

    private static <T> String singlePath(Set<ConstraintViolation<T>> violations) {
        assertThat(violations).hasSize(1);
        return ValidationUtils.toFieldPath(violations.iterator().next().getPropertyPath());
    }

    @Value
    static class Inner {
        @NotBlank String name;
    }

    @Value
    static class Article {
        @NotBlank String title;

        List<@NotBlank String> tags;

        @Valid Inner inner;
    }

    static class Service {
        void create(@Valid Article article) {}

        void page(@Min(1) int page) {}
    }
}
