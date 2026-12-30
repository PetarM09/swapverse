package rs.swapverse.core.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpRequestResponseHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.security.web.authentication.SpringSessionRememberMeServices;
import org.springframework.stereotype.Component;

/**
 * Sessions of signed-in people, kept in the database by Spring Session. A session holds only the account
 * id; role and status are read with every request, so a suspended account loses access at once.
 */
@Component
public class AccountSessions implements SecurityContextRepository {
    private static final String ACCOUNT_ID = FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME;
    private static final Duration REMEMBERED = Duration.ofDays(30);
    private static final Duration NOT_REMEMBERED = Duration.ofHours(12);

    private final JdbcClient db;
    private final CsrfTokenRepository csrfTokens;

    AccountSessions(JdbcClient db, CsrfTokenRepository csrfTokens) {
        this.db = db;
        this.csrfTokens = csrfTokens;
    }

    /** Always a new session and a new CSRF token, so nothing from before the sign-in stays valid. */
    public void open(long accountId, boolean remember, HttpServletRequest request, HttpServletResponse response) {
        close(request);
        if (remember) { // without it the cookie disappears with the browser
            request.setAttribute(SpringSessionRememberMeServices.REMEMBER_ME_LOGIN_ATTR, true);
        }
        HttpSession session = request.getSession();
        session.setMaxInactiveInterval((int) (remember ? REMEMBERED : NOT_REMEMBERED).toSeconds());
        session.setAttribute(ACCOUNT_ID, Long.toString(accountId));
        csrfTokens.saveToken(csrfTokens.generateToken(request), request, response);
    }

    public void close(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    @Override
    @SuppressWarnings("deprecation") // the interface still asks for it
    public SecurityContext loadContext(HttpRequestResponseHolder holder) {
        HttpSession session = holder.getRequest().getSession(false);
        if (session == null || !(session.getAttribute(ACCOUNT_ID) instanceof String id)) {
            return null;
        }
        return db.sql("SELECT id AS account_id, role FROM app_user WHERE id = ? AND status = 'ACTIVE'")
                .param(Long.valueOf(id)).query(SignedIn.class).optional()
                .map(who -> new SecurityContextImpl(UsernamePasswordAuthenticationToken.authenticated(
                        who, null, List.of(new SimpleGrantedAuthority("ROLE_" + who.role())))))
                .orElse(null);
    }

    @Override
    public void saveContext(SecurityContext context, HttpServletRequest request, HttpServletResponse response) {
        // a session is opened only by signing in
    }

    @Override
    public boolean containsContext(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(ACCOUNT_ID) != null;
    }
}
