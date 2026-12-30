package rs.swapverse.core.common.web;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import rs.swapverse.core.common.exception.ApiException;
import rs.swapverse.core.common.exception.FieldProblem;
import rs.swapverse.core.common.exception.ValidationException;

/** Turns every error into application/problem+json with a code. */
@Slf4j
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler
    ResponseEntity<Object> handle(ApiException e) {
        return ResponseEntity.status(e.problem().getStatus()).headers(e.headers()).body(e.problem());
    }

    @ExceptionHandler
    ResponseEntity<Object> handleUnexpected(Exception e) {
        log.error("Request failed", e);
        return handle(new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL", "Nešto nije u redu kod nas"));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        return handle(new ValidationException(e.getFieldErrors().stream().map(GlobalExceptionHandler::problem).toList()));
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldProblem> errors = e.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream().map(error -> error instanceof FieldError field
                        ? problem(field)
                        : new FieldProblem(result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
                .toList();
        return handle(new ValidationException(errors));
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handle(new ApiException(HttpStatus.CONTENT_TOO_LARGE, "PHOTO_TOO_LARGE", "Slika može da ima najviše 10 MB"));
    }

    /** Everything Spring itself refuses, e.g. a body that is not JSON; it has no code of its own. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        ResponseEntity<Object> answer = super.handleExceptionInternal(e, body, headers, status, request);
        if (answer != null && answer.getBody() instanceof ProblemDetail problem) {
            HttpStatus known = HttpStatus.resolve(status.value());
            problem.setProperty("code", known == null ? "ERROR" : known.name());
        }
        return answer;
    }

    private static FieldProblem problem(FieldError error) {
        return new FieldProblem(error.getField(),
                error.isBindingFailure() ? "Vrednost nije ispravna" : error.getDefaultMessage());
    }
}
