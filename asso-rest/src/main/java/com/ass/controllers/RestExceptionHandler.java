package com.ass.controllers;

import com.ass.exceptions.ActivityNameAlreadyTakenException;
import com.ass.exceptions.InvalidActivityException;
import com.ass.exceptions.InvalidCredentialsException;
import com.ass.exceptions.InvalidPasswordException;
import com.ass.exceptions.InvalidTokenException;
import com.ass.exceptions.InvalidUsernameException;
import com.ass.exceptions.NotFoundException;
import com.ass.exceptions.QueueActionNotAllowedException;
import com.ass.exceptions.UsernameAlreadyTakenException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Maps domain exceptions to RFC 9457 problem details. Spring MVC's own errors (validation, malformed
 * JSON) are rendered as problem details by spring.mvc.problemdetails.enabled. Security exceptions are
 * deliberately not handled here, so they still reach Spring Security's entry point.
 */
@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler({InvalidUsernameException.class, InvalidPasswordException.class, InvalidActivityException.class})
    public ProblemDetail handleInvalidInput(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler({InvalidCredentialsException.class, InvalidTokenException.class})
    public ProblemDetail handleUnauthenticated(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler({
        UsernameAlreadyTakenException.class,
        ActivityNameAlreadyTakenException.class,
        QueueActionNotAllowedException.class
    })
    public ProblemDetail handleConflict(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }
}
