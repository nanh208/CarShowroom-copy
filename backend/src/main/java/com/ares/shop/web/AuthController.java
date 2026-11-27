package com.ares.shop.web;

import com.ares.shop.model.PasswordResetToken;
import com.ares.shop.model.User;
import com.ares.shop.repo.PasswordResetTokenRepo;
import com.ares.shop.repo.UserRepo;
import com.ares.shop.security.JwtService;
import com.ares.shop.service.MailService;
import com.ares.shop.service.OAuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;

@RestController @RequestMapping("/api/auth")
public class AuthController {
    private static final SecureRandom RNG = new SecureRandom();
    private final UserRepo users; private final PasswordEncoder enc; private final JwtService jwt; private final OAuthService oauth;
    private final PasswordResetTokenRepo resetTokens; private final MailService mail;

    public AuthController(UserRepo users, PasswordEncoder enc, JwtService jwt, OAuthService oauth,
                          PasswordResetTokenRepo resetTokens, MailService mail) {
        this.users = users; this.enc = enc; this.jwt = jwt; this.oauth = oauth;
        this.resetTokens = resetTokens; this.mail = mail;
    }

    public record RegisterReq(@NotBlank @Email String email, @NotBlank @Size(min = 6, message = "tối thiểu 6 ký tự") String password,
                              @NotBlank String fullName, String phone) {}
    public record LoginReq(@NotBlank String email, @NotBlank String password, String totp) {}

    @PostMapping("/register")
    public Map<String, Object> register(@Valid @RequestBody RegisterReq r) {
        if (users.existsByEmailIgnoreCase(r.email())) throw ApiException.bad("Email đã được sử dụng");
        User u = new User();
        u.email = r.email().trim().toLowerCase(); u.password = enc.encode(r.password());
        u.fullName = r.fullName(); u.phone = r.phone();
        users.save(u);
        return Map.of("token", jwt.generate(u), "user", u);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody LoginReq r) {
        User u = users.findByEmailIgnoreCase(r.email().trim())
                .filter(x -> x.password != null && enc.matches(r.password(), x.password))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng"));
        if (u.locked) throw new ApiException(HttpStatus.FORBIDDEN, "Tài khoản đã bị khoá");
        if (Boolean.TRUE.equals(u.totpEnabled)) {
            if (r.totp() == null || r.totp().isBlank()) return Map.of("totpRequired", true);
            if (!com.ares.shop.service.Totp.verify(u.totpSecret, r.totp())) throw new ApiException(HttpStatus.UNAUTHORIZED, "Mã xác thực 2 bước không đúng");
        }
        return Map.of("token", jwt.generate(u), "user", u);
    }

    @GetMapping("/me")
    public User me() { return Current.user(); }

    @GetMapping("/oauth/providers")
    public Map<String, Boolean> oauthProviders() {
        return Map.of("google", oauth.configured("google"), "facebook", oauth.configured("facebook"));
    }

    /** Kiểm tra cấu hình và trả URL bắt đầu đăng nhập (backend) ; 501 nếu chưa cấu hình client id/secret. */
    @GetMapping("/oauth/{provider}/url")
    public Map<String, String> oauthUrl(@PathVariable String provider, @RequestParam(required = false) String frontend) {
        oauth.checkProvider(provider);
        return Map.of("url", oauth.startUrl(provider, frontend));
    }

    /** Bắt đầu: sinh state (+PKCE), đặt cookie HttpOnly gắn trình duyệt rồi chuyển tới Google/Facebook. */
    @GetMapping("/oauth/{provider}/start")
    public ResponseEntity<Void> start(@PathVariable String provider, @RequestParam(required = false) String frontend) {
        String target;
        ResponseCookie cookie = null;
        try {
            String[] r = oauth.begin(provider, frontend);
            cookie = ResponseCookie.from(OAuthService.STATE_COOKIE, r[0]).httpOnly(true).secure(oauth.secureCookie())
                    .sameSite("Lax").path("/api/auth/oauth").maxAge(600).build();
            target = r[1];
        } catch (ApiException e) {
            target = oauth.frontend() + "/login?error=" + java.net.URLEncoder.encode(e.getMessage(), java.nio.charset.StandardCharsets.UTF_8);
        }
        var b = ResponseEntity.status(HttpStatus.FOUND).location(URI.create(target));
        if (cookie != null) b.header(HttpHeaders.SET_COOKIE, cookie.toString());
        return b.build();
    }

    /** Callback từ Google/Facebook: kiểm state, đổi code phía server, rồi chuyển về FRONTEND_URL/oauth-callback?ticket=... */
    @GetMapping("/oauth/{provider}/callback")
    public ResponseEntity<Void> callback(@PathVariable String provider, @RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state, @RequestParam(required = false) String error,
                                         @CookieValue(name = OAuthService.STATE_COOKIE, required = false) String cookieState) {
        String target = oauth.handleCallback(provider, code, state, cookieState, error);
        ResponseCookie clear = ResponseCookie.from(OAuthService.STATE_COOKIE, "").httpOnly(true).secure(oauth.secureCookie())
                .sameSite("Lax").path("/api/auth/oauth").maxAge(0).build();
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(target)).header(HttpHeaders.SET_COOKIE, clear.toString()).build();
    }

    public record TicketReq(String ticket) {}
    public record CompleteReq(String pending, String email) {}

    /** Đổi ticket dùng 1 lần lấy JWT (không để JWT trên URL). */
    @PostMapping("/oauth/exchange")
    public Map<String, Object> exchange(@RequestBody TicketReq r) { return oauth.exchange(r.ticket()); }

    /** Facebook không trả email: người dùng nhập email để tạo tài khoản. */
    @PostMapping("/oauth/complete")
    public Map<String, Object> complete(@RequestBody CompleteReq r) { return oauth.completeSignup(r.pending(), r.email()); }

    public record ForgotReq(@NotBlank @Email String email) {}
    public record ResetReq(@NotBlank @Email String email, @NotBlank String code,
                           @NotBlank @Size(min = 6, message = "Mật khẩu mới tối thiểu 6 ký tự") String newPassword) {}

    /** Gửi mã OTP 6 chữ số đặt lại mật khẩu qua email (lưu EmailLog / gửi SMTP nếu đã cấu hình). */
    @PostMapping("/forgot-password")
    public Map<String, Object> forgotPassword(@Valid @RequestBody ForgotReq r) {
        String email = r.email().trim().toLowerCase();
        users.findByEmailIgnoreCase(email).ifPresent(u -> {
            if (u.locked) return;
            var old = resetTokens.findByEmailIgnoreCaseAndUsedFalse(email);
            if (!old.isEmpty()) {
                old.forEach(t -> t.used = true);
                resetTokens.saveAll(old);
            }
            PasswordResetToken tok = new PasswordResetToken();
            tok.email = email;
            tok.code = String.format("%06d", RNG.nextInt(1_000_000));
            tok.expiresAt = LocalDateTime.now().plusMinutes(15);
            resetTokens.save(tok);
            mail.send(u.email, "Mã xác nhận đặt lại mật khẩu ARES Toys", "PASSWORD_RESET",
                    "Xin chào " + (u.fullName != null ? u.fullName : "bạn") + ",\n\n"
                            + "Mã OTP đặt lại mật khẩu tài khoản ARES Toys của bạn là: " + tok.code + "\n"
                            + "Mã có hiệu lực trong 15 phút. Nếu bạn không yêu cầu thao tác này, vui lòng bỏ qua email.");
        });
        return Map.of("ok", true, "message", "Nếu email tồn tại trong hệ thống, mã OTP 6 chữ số đã được gửi (hiệu lực 15 phút).");
    }

    /** Xác nhận OTP và cập nhật mật khẩu mới. */
    @PostMapping("/reset-password")
    public Map<String, Object> resetPassword(@Valid @RequestBody ResetReq r) {
        String email = r.email().trim().toLowerCase();
        String code = r.code().trim();
        PasswordResetToken tok = resetTokens.findTopByEmailIgnoreCaseAndCodeAndUsedFalseOrderByCreatedAtDesc(email, code)
                .filter(t -> t.expiresAt != null && t.expiresAt.isAfter(LocalDateTime.now()))
                .orElseThrow(() -> ApiException.bad("Mã xác nhận không đúng hoặc đã hết hạn"));
        User u = users.findByEmailIgnoreCase(email).orElseThrow(() -> ApiException.notFound("Không tìm thấy tài khoản"));
        u.password = enc.encode(r.newPassword());
        users.save(u);
        tok.used = true;
        resetTokens.save(tok);
        return Map.of("ok", true, "message", "Đặt lại mật khẩu thành công. Bạn có thể đăng nhập bằng mật khẩu mới.");
    }
}
