package com.ass.controllers;

import com.ass.exceptions.AchievementAlreadyUnlockedException;
import com.ass.exceptions.AchievementNotGivableException;
import com.ass.exceptions.ActivityNameAlreadyTakenException;
import com.ass.exceptions.AdminNotBannableException;
import com.ass.exceptions.AdminPasswordNotChangeableException;
import com.ass.exceptions.CannotAffordPullsException;
import com.ass.exceptions.DinnerActionNotAllowedException;
import com.ass.exceptions.GachaItemNameAlreadyTakenException;
import com.ass.exceptions.GiftNotAllowedException;
import com.ass.exceptions.ImageTooLargeException;
import com.ass.exceptions.InvalidAchievementRuleException;
import com.ass.exceptions.InvalidAchievementSettingsException;
import com.ass.exceptions.InvalidActivityException;
import com.ass.exceptions.InvalidActivityOrderException;
import com.ass.exceptions.InvalidBrandingException;
import com.ass.exceptions.InvalidCoinGiftException;
import com.ass.exceptions.InvalidCredentialsException;
import com.ass.exceptions.InvalidDinnerInputException;
import com.ass.exceptions.InvalidDiscordUserIdException;
import com.ass.exceptions.InvalidGachaItemException;
import com.ass.exceptions.InvalidGachaSettingsException;
import com.ass.exceptions.InvalidImageException;
import com.ass.exceptions.InvalidPasswordException;
import com.ass.exceptions.InvalidPasswordResetCodeException;
import com.ass.exceptions.InvalidPullException;
import com.ass.exceptions.InvalidQueueSettingsException;
import com.ass.exceptions.InvalidRarityException;
import com.ass.exceptions.InvalidTokenException;
import com.ass.exceptions.InvalidUsernameException;
import com.ass.exceptions.MetaGameOffException;
import com.ass.exceptions.NoCreationWaitingException;
import com.ass.exceptions.NotFoundException;
import com.ass.exceptions.PrestigeNotAvailableException;
import com.ass.exceptions.QueueActionNotAllowedException;
import com.ass.exceptions.RarityNotEmptyException;
import com.ass.exceptions.RestaurantNameAlreadyTakenException;
import com.ass.exceptions.TooManyCreationsWaitingException;
import com.ass.exceptions.UserBannedException;
import com.ass.exceptions.UsernameAlreadyTakenException;
import com.ass.exceptions.WrongCurrentPasswordException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Maps domain exceptions to RFC 9457 problem details. Spring MVC's own errors (validation, malformed
 * JSON) are rendered as problem details by spring.mvc.problemdetails.enabled. Security exceptions are
 * deliberately not handled here, so they still reach Spring Security's entry point.
 */
@RestControllerAdvice
public class RestExceptionHandler {

    @ExceptionHandler({
        InvalidUsernameException.class,
        InvalidPasswordException.class,
        InvalidPasswordResetCodeException.class,
        InvalidAchievementRuleException.class,
        InvalidAchievementSettingsException.class,
        InvalidActivityException.class,
        InvalidActivityOrderException.class,
        InvalidBrandingException.class,
        InvalidDinnerInputException.class,
        InvalidDiscordUserIdException.class,
        InvalidCoinGiftException.class,
        InvalidGachaItemException.class,
        InvalidGachaSettingsException.class,
        InvalidPullException.class,
        InvalidRarityException.class,
        InvalidQueueSettingsException.class,
        InvalidImageException.class,
        WrongCurrentPasswordException.class
    })
    public ProblemDetail handleInvalidInput(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler({InvalidCredentialsException.class, InvalidTokenException.class})
    public ProblemDetail handleUnauthenticated(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, exception.getMessage());
    }

    @ExceptionHandler({
        UsernameAlreadyTakenException.class,
        AchievementAlreadyUnlockedException.class,
        AchievementNotGivableException.class,
        ActivityNameAlreadyTakenException.class,
        AdminNotBannableException.class,
        AdminPasswordNotChangeableException.class,
        DinnerActionNotAllowedException.class,
        GachaItemNameAlreadyTakenException.class,
        RarityNotEmptyException.class,
        CannotAffordPullsException.class,
        TooManyCreationsWaitingException.class,
        NoCreationWaitingException.class,
        GiftNotAllowedException.class,
        MetaGameOffException.class,
        PrestigeNotAvailableException.class,
        QueueActionNotAllowedException.class,
        RestaurantNameAlreadyTakenException.class,
        UserBannedException.class
    })
    public ProblemDetail handleConflict(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(ImageTooLargeException.class)
    public ProblemDetail handleImageTooLarge(ImageTooLargeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, exception.getMessage());
    }

    // An upload over the multipart limit (spring.servlet.multipart.max-file-size) is rejected before it
    // reaches a controller.
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail handleUploadTooLarge(MaxUploadSizeExceededException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, "The file is too large");
    }

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }
}
