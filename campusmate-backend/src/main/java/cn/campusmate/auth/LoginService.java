package cn.campusmate.auth;

import cn.campusmate.auth.LoginController.Credentials;
import cn.campusmate.auth.LoginController.LoginResult;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LoginService {
    private final TokenService tokens;
    private final AccountMapper accounts;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
    private final String dummyHash = encoder.encode("unused-placeholder");

    public LoginService(TokenService tokens, AccountMapper accounts) {
        this.tokens = tokens;
        this.accounts = accounts;
    }

    public LoginResult login(Credentials input) {
        Account account = accounts.findByName(input.username());
        String hash = account == null ? dummyHash : account.passwordHash;
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(input.password(), hash) || account == null || !account.enabled) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "账号或密码错误，或账号不可用");
        }
        return new LoginResult(tokens.issue(account.id), account.id, account.username, account.roleCode);
    }
}
