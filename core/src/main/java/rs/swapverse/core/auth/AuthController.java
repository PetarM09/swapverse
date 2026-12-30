package rs.swapverse.core.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.auth.security.AccountSessions;
import rs.swapverse.core.auth.web.AccountResponse;
import rs.swapverse.core.auth.web.SignInRequest;
import rs.swapverse.core.auth.web.SignUpRequest;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;
    private final AccountSessions sessions;

    @PostMapping("/sign-up")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse signUp(@Valid @RequestBody SignUpRequest person, HttpServletRequest request, HttpServletResponse response) {
        AccountResponse account = auth.signUp(person);
        sessions.open(account.id(), false, request, response);
        return account;
    }

    @PostMapping("/sign-in")
    public AccountResponse signIn(@Valid @RequestBody SignInRequest who, HttpServletRequest request, HttpServletResponse response) {
        AccountResponse account = auth.signIn(who.email(), who.password());
        sessions.open(account.id(), who.remember(), request, response);
        return account;
    }

    @PostMapping("/sign-out")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void signOut(HttpServletRequest request) {
        sessions.close(request);
    }
}
