package ru.igornikitin.studynotes.service.auth;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import ru.igornikitin.studynotes.repository.UserRepository;

/** Предоставляет Spring Security учётные данные из таблицы пользователей. */
@Service
@RequiredArgsConstructor
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /** Загружает логин и сохранённый хеш для проверки пароля. */
    @Override
    @NullMarked
    public UserDetails loadUserByUsername(String login) {
        var account = userRepository.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return new User(account.getLogin(), account.getPasswordHash(), List.of());
    }
}
