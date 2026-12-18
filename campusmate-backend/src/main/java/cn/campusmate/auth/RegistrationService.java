package cn.campusmate.auth;

import java.nio.charset.StandardCharsets;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationService {
    private final AccountMapper accounts;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);

    public RegistrationService(AccountMapper accounts) {
        this.accounts = accounts;
    }

    @Transactional
    public long register(String username, String password, String nickname) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码不能超过 72 个 UTF-8 字节");
        }
        Account account = new Account();
        account.username = username;
        account.passwordHash = encoder.encode(password);
        try {
            accounts.insert(account);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已被注册");
        }
        accounts.addProfile(account.id, nickname.strip());
        return account.id;
    }
}
