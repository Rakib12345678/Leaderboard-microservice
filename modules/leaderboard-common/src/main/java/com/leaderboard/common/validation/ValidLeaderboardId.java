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
 * Composite validation annotation for leaderboard IDs.
 *
 * <p>Valid leaderboard IDs must be 3-100 characters, alphanumeric with hyphens only.</p>
 */
@NotBlank(message = "Leaderboard ID must not be blank")
@Size(min = 3, max = 100, message = "Leaderboard ID must be between 3 and 100 characters")
@Pattern(
        regexp = "^[a-zA-Z0-9][a-zA-Z0-9-]*[a-zA-Z0-9]$",
        message = "Leaderboard ID must be alphanumeric with hyphens, and cannot start or end with a hyphen"
)
@Documented
@Constraint(validatedBy = {})
@Target({FIELD, METHOD, PARAMETER})
@Retention(RUNTIME)
public @interface ValidLeaderboardId {

    String message() default "Invalid leaderboard ID";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}