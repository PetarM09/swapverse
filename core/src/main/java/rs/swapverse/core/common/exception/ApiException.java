package rs.swapverse.core.common.exception;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** An error the person or the web app can do something about. The title is shown, the code is for the program. */
public class ApiException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final ProblemDetail problem;
    private final HttpHeaders headers = new HttpHeaders();

    public ApiException(HttpStatus status, String code, String title) {
        super(code);
        problem = ProblemDetail.forStatus(status);
        problem.setTitle(title);
        problem.setProperty("code", code);
    }

    public ApiException with(String property, Object value) {
        problem.setProperty(property, value);
        return this;
    }

    public ApiException withHeader(String name, String value) {
        headers.set(name, value);
        return this;
    }

    public ProblemDetail problem() {
        return problem;
    }

    public HttpHeaders headers() {
        return headers;
    }
}
