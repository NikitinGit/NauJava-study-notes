package ru.igornikitin.studynotes.service.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import ru.igornikitin.studynotes.domain.user.User;
import ru.igornikitin.studynotes.repository.UserRepository;

/** Регистрирует учётные записи пользователей. */
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditorAware<String> auditActorProvider;

    /** Сохраняет пользователя с BCrypt-хешем пароля. Занятый логин приводит к LoginAlreadyTakenException. */
    public void register(String login, String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password must not be blank");
        }

        User user = User.register(login, passwordEncoder.encode(password));
        String actor = auditActorProvider.getCurrentAuditor()
                .orElseThrow(() -> new IllegalStateException("Не удалось определить автора регистрации"));
        int insertedRows = userRepository.insertIfLoginAvailable(
                user.getLogin(), user.getPasswordHash(), user.getRole(), actor);
        if (insertedRows == 0) {
            throw new LoginAlreadyTakenException();
        }
    }
}
