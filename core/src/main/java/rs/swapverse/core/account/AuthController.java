package rs.swapverse.core.account;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import rs.swapverse.core.security.AccountSessions;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    private final AccountService accounts;
    private final AccountSessions sessions;

    AuthController(AccountService accounts, AccountSessions sessions) {
        this.accounts = accounts;
        this.sessions = sessions;
    }

    @PostMapping("/sign-up")
    @ResponseStatus(HttpStatus.CREATED)
    Account signUp(@Valid @RequestBody SignUpRequest person, HttpServletRequest request, HttpServletResponse response) {
        Account account = accounts.signUp(person);
        sessions.open(account.id(), false, request, response);
        return account;
    }

    @PostMapping("/sign-in")
    Account signIn(@Valid @RequestBody SignInRequest who, HttpServletRequest request, HttpServletResponse response) {
        Account account = accounts.signIn(who.email(), who.password());
        sessions.open(account.id(), who.remember(), request, response);
        return account;
    }

    @PostMapping("/sign-out")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void signOut(HttpServletRequest request) {
        sessions.close(request);
    }
}
