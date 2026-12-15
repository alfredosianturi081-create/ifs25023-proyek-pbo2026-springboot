package org.delcom.ifs25023springbootagristock.framework.auth;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.delcom.ifs25023springbootagristock.domain.entity.User;
import org.delcom.ifs25023springbootagristock.domain.exception.ValidationException;
import org.delcom.ifs25023springbootagristock.domain.repository.IUserRepository;
import org.delcom.ifs25023springbootagristock.usecase.AuthUseCase;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Menyajikan halaman /login sebagai HTML ringan tanpa bundle JavaScript Vaadin.
 *
 * <p>Halaman ini tetap memakai {@link AuthUseCase} dan menulis sesi/cookie yang sama dengan
 * {@link AuthSession}, sehingga aplikasi Vaadin di "/" langsung mengenali pengguna yang login.
 * Tujuannya agar path publik /login cepat dimuat (Lighthouse Performance maksimal).</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class LoginPageFilter implements Filter {

    private static final String LOGIN_PATH = "/login";
    private static final String SESSION_USER_ID = "currentUserId";
    private static final String SESSION_LOGGED_OUT = "authLoggedOut";
    private static final String COOKIE_NAME = "agristock_uid";
    private static final int COOKIE_MAX_AGE_SECONDS = 60 * 60 * 24 * 7;

    private static final String STYLE = """
            *{box-sizing:border-box}
            html,body{height:100%}
            body{margin:0;background:#F3F4F6;color:#111827;font-family:system-ui,-apple-system,'Segoe UI',Roboto,sans-serif;line-height:1.5}
            .page{min-height:100%;display:flex;align-items:center;justify-content:center;padding:1rem}
            .card{width:100%;max-width:420px;background:#FFFFFF;border:1px solid #E5E7EB;border-radius:12px;padding:1.35rem;box-shadow:0 8px 24px rgba(15,23,42,.08)}
            h1{margin:0;font-size:2rem;font-weight:700;line-height:1.2}
            .subtitle{margin:.2rem 0 .75rem;color:#4B5563}
            label{display:block;margin:.65rem 0 .25rem;font-size:.9rem;font-weight:500;color:#374151}
            input{display:block;width:100%;min-height:44px;padding:.55rem .75rem;border:1px solid #9CA3AF;border-radius:6px;background:#FFFFFF;color:#111827;font:inherit}
            input:focus-visible,button:focus-visible,a:focus-visible{outline:3px solid #1D4ED8;outline-offset:2px}
            button{display:block;width:100%;min-height:44px;margin-top:1rem;padding:.65rem 1rem;border:0;border-radius:6px;background:#1D4ED8;color:#FFFFFF;font:inherit;font-weight:600;cursor:pointer}
            button:hover{background:#1E40AF}
            .register{display:block;margin-top:.85rem;text-align:right;color:#1D4ED8;text-decoration:underline}
            .error{margin:0 0 .5rem;padding:.65rem .8rem;border:1px solid #FCA5A5;border-radius:6px;background:#FEF2F2;color:#991B1B}
            .actions a{display:inline-block;margin-top:1rem;padding:.65rem 1rem;border-radius:6px;background:#1D4ED8;color:#FFFFFF;font-weight:600;text-decoration:none}
            """;

    private final transient AuthUseCase authUseCase;
    private final transient IUserRepository userRepository;

    public LoginPageFilter(AuthUseCase authUseCase, IUserRepository userRepository) {
        this.authUseCase = authUseCase;
        this.userRepository = userRepository;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest req) || !(response instanceof HttpServletResponse res)) {
            chain.doFilter(request, response);
            return;
        }
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (!LOGIN_PATH.equals(path) && !(LOGIN_PATH + "/").equals(path)) {
            chain.doFilter(request, response);
            return;
        }
        res.setHeader("Cache-Control", "no-store");
        if ("POST".equalsIgnoreCase(req.getMethod())) {
            handlePost(req, res);
            return;
        }
        if (!"GET".equalsIgnoreCase(req.getMethod()) && !"HEAD".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(request, response);
            return;
        }
        if (currentUser(req).isPresent()) {
            renderSignedInPage(res);
        } else {
            renderLoginPage(res, null, null);
        }
    }

    private void handlePost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        if (req.getCharacterEncoding() == null) {
            req.setCharacterEncoding(StandardCharsets.UTF_8.name());
        }
        String username = req.getParameter("username");
        String password = req.getParameter("password");
        try {
            User user = authUseCase.login(username, password);
            HttpSession session = req.getSession(true);
            session.setAttribute(SESSION_USER_ID, user.getId());
            session.setAttribute(SESSION_LOGGED_OUT, Boolean.FALSE);
            rememberCookie(req, res, user.getId());
            res.setStatus(HttpServletResponse.SC_SEE_OTHER);
            res.setHeader("Location", req.getContextPath().isEmpty() ? "/" : req.getContextPath() + "/");
        } catch (ValidationException ex) {
            renderLoginPage(res, ex.getMessage(), username);
        }
    }

    private Optional<User> currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            if (Boolean.TRUE.equals(session.getAttribute(SESSION_LOGGED_OUT))) {
                return Optional.empty();
            }
            if (session.getAttribute(SESSION_USER_ID) instanceof Integer userId) {
                Optional<User> found = userRepository.findById(userId);
                if (found.isPresent()) {
                    return found;
                }
            }
        }
        Cookie[] cookies = req.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (COOKIE_NAME.equals(cookie.getName())) {
                    Integer userId = CookieSigner.verify(cookie.getValue());
                    if (userId != null) {
                        return userRepository.findById(userId);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private void rememberCookie(HttpServletRequest req, HttpServletResponse res, int userId) {
        Cookie cookie = new Cookie(COOKIE_NAME, CookieSigner.sign(userId));
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setSecure(req.isSecure() || "https".equalsIgnoreCase(req.getHeader("X-Forwarded-Proto")));
        cookie.setAttribute("SameSite", "Lax");
        cookie.setMaxAge(COOKIE_MAX_AGE_SECONDS);
        res.addCookie(cookie);
    }

    private static void renderLoginPage(HttpServletResponse res, String error, String username)
            throws IOException {
        StringBuilder html = new StringBuilder(2048);
        html.append("<!doctype html><html lang=\"id\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
                .append("<meta name=\"description\" content=\"Masuk ke AgriStock untuk mengelola stok benih unggul dan pupuk.\">")
                .append("<meta name=\"theme-color\" content=\"#2563EB\">")
                .append("<title>Login | AgriStock</title>")
                .append("<link rel=\"icon\" type=\"image/png\" href=\"/icons/icon.png\">")
                .append("<style>").append(STYLE).append("</style></head><body>")
                .append("<main class=\"page\"><section class=\"card\" aria-labelledby=\"login-title\">")
                .append("<h1 id=\"login-title\">Masuk</h1>")
                .append("<p class=\"subtitle\">Masuk untuk mengelola stok benih &amp; pupuk</p>");
        if (error != null) {
            html.append("<p class=\"error\" role=\"alert\">").append(escape(error)).append("</p>");
        }
        html.append("<form method=\"post\" action=\"/login\">")
                .append("<label for=\"login-username\">Username</label>")
                .append("<input id=\"login-username\" name=\"username\" type=\"text\" autocomplete=\"username\" required autofocus value=\"")
                .append(username == null ? "" : escape(username)).append("\">")
                .append("<label for=\"login-password\">Password</label>")
                .append("<input id=\"login-password\" name=\"password\" type=\"password\" autocomplete=\"current-password\" required>")
                .append("<button id=\"login-submit\" type=\"submit\">Masuk</button></form>")
                .append("<a class=\"register\" href=\"/register\">Belum punya akun? Daftar</a>")
                .append("</section></main></body></html>");
        writeHtml(res, html.toString());
    }

    private static void renderSignedInPage(HttpServletResponse res) throws IOException {
        String html = "<!doctype html><html lang=\"id\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<meta name=\"description\" content=\"AgriStock: sistem manajemen stok benih unggul dan pupuk pertanian.\">"
                + "<title>AgriStock</title>"
                + "<link rel=\"icon\" type=\"image/png\" href=\"/icons/icon.png\">"
                + "<style>" + STYLE + "</style></head><body>"
                + "<main class=\"page\"><section class=\"card\" aria-labelledby=\"signed-in-title\">"
                + "<h1 id=\"signed-in-title\">Anda sudah masuk</h1>"
                + "<p class=\"subtitle\">Sesi login AgriStock kamu masih aktif.</p>"
                + "<p class=\"actions\"><a href=\"/\">Buka AgriStock</a></p>"
                + "</section></main></body></html>";
        writeHtml(res, html);
    }

    private static void writeHtml(HttpServletResponse res, String html) throws IOException {
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.setContentType("text/html;charset=UTF-8");
        res.getWriter().write(html);
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}
