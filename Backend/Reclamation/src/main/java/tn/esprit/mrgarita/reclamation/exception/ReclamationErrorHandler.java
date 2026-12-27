package tn.esprit.mrgarita.reclamation.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class ReclamationErrorHandler {
    private static final Logger LOG = LoggerFactory.getLogger(ReclamationErrorHandler.class);

    @ExceptionHandler(ReclamationIntrouvableException.class)
    ResponseEntity<ApiError> introuvable(ReclamationIntrouvableException exception, HttpServletRequest request) {
        return erreur(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(RegleReclamationException.class)
    ResponseEntity<ApiError> conflit(RegleReclamationException exception, HttpServletRequest request) {
        return erreur(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> interdit(AccessDeniedException exception, HttpServletRequest request) {
        return erreur(HttpStatus.FORBIDDEN, exception.getMessage(), request);
    }

    @ExceptionHandler(BindException.class)
    ResponseEntity<ApiError> validation(BindException exception, HttpServletRequest request) {
        var champ = exception.getBindingResult().getFieldError();
        String message = champ == null ? "Les données saisies sont invalides."
                : champ.getField() + " : " + champ.getDefaultMessage();
        return erreur(HttpStatus.BAD_REQUEST, message, request);
    }

    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            HandlerMethodValidationException.class })
    ResponseEntity<ApiError> requeteInvalide(HttpServletRequest request) {
        return erreur(HttpStatus.BAD_REQUEST, "Corps ou paramètres de requête invalides.", request);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiError> statut(ResponseStatusException exception, HttpServletRequest request) {
        return erreur(HttpStatus.valueOf(exception.getStatusCode().value()), exception.getReason(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiError> routeIntrouvable(HttpServletRequest request) {
        return erreur(HttpStatus.NOT_FOUND, "Route introuvable.", request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> interne(Exception exception, HttpServletRequest request) {
        if (exception instanceof ErrorResponse erreurMvc) {
            var status = erreurMvc.getStatusCode();
            var httpStatus = HttpStatus.resolve(status.value());
            var body = new ApiError(Instant.now(), status.value(),
                    httpStatus == null ? "Erreur HTTP" : httpStatus.getReasonPhrase(),
                    erreurMvc.getBody().getDetail(), request.getRequestURI());
            return ResponseEntity.status(status).headers(erreurMvc.getHeaders()).body(body);
        }
        LOG.error("Le traitement de la requête a échoué", exception);
        return erreur(HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.", request);
    }

    private ResponseEntity<ApiError> erreur(HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(ApiError.creer(status, message, request));
    }

    public record ApiError(Instant timestamp, int status, String error, String message, String path) {
        public static ApiError creer(HttpStatus status, String message, HttpServletRequest request) {
            return new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message, request.getRequestURI());
        }
    }
}
