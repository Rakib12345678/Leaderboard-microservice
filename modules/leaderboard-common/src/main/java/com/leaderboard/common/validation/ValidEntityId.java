package com.leaderboard.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Composite validation annotation for entity IDs.
 *
 * <p>Valid entity IDs must be 1-100 characters, alphanumeric with hyphens and underscores.</p>
 */
@NotBlank(message = "Entity ID must not be blank")
@Size(min = 1, max = 100, message = "Entity ID must be between 1 and 100 characters")
@Pattern(
        regexp = "^[a-zA-Z0-9][a-zA-Z0-9_-]*[a-zA-Z0-9]$|^[a-zA-Z0-9]$",
        message = "Entity ID must be alphanumeric with hyphens and underscores, and cannot start or end with a hyphen or underscore"
)
@Documented
@Constraint(validatedBy = {})
@Target({FIELD, METHOD, PARAMETER})
@Retention(RUNTIME)
public @interface ValidEntityId {

    String message() default "Invalid entity ID";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}