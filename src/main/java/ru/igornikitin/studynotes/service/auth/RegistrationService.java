package ru.igornikitin.studynotes.service.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import ru.igornikitin.studynotes.domain.user.User;
import ru.igornikitin.studynotes.repository.UserRepository;
import ru.igornikitin.studynotes.service.audit.CurrentAuditActor;

/** Регистрирует учётные записи пользователей. */
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentAuditActor currentAuditActor;

    /** Сохраняет пользователя с BCrypt-хешем пароля. Занятый логин приводит к LoginAlreadyTakenException. */
    public void register(String login, String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password must not be blank");
        }

        User user = User.register(login, passwordEncoder.encode(password));
        String actor = currentAuditActor.getIdentifier();
        if (userRepository.insertIfLoginAvailable(user.getLogin(), user.getPasswordHash(), actor) == 0) {
            throw new LoginAlreadyTakenException();
        }
    }
}
