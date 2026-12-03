package ru.igornikitin.studynotes.repository;

import java.util.Optional;

import org.springframework.data.repository.CrudRepository;

import ru.igornikitin.studynotes.domain.user.User;

/** Хранение и поиск учётных записей. */
public interface UserRepository extends CrudRepository<User, Long> {

    /** Находит учётную запись по логину для входа в приложение. */
    Optional<User> findByLogin(String login);

    /** Проверяет, занят ли логин при регистрации. */
    boolean existsByLogin(String login);
}
