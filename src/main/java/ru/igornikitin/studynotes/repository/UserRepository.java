package ru.igornikitin.studynotes.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.user.User;

/** Хранение и поиск учётных записей. */
public interface UserRepository extends CrudRepository<User, Long> {

    /** Находит учётную запись по логину для входа в приложение. */
    Optional<User> findByLogin(String login);

    /**
     * Создаёт учётную запись вместе с данными аудита. Ограничение уникальности на {@code login} предотвращает
     * создание двух записей с одним логином даже при одновременной регистрации.
     *
     * @return 1, если запись создана, или 0, если логин уже занят
     */
    @Transactional
    @Modifying
    @NativeQuery("""
            INSERT INTO users (login, password_hash, created_by, modified_by, created_at, modified_at)
            VALUES (:login, :passwordHash, :actor, :actor, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (login) DO NOTHING
            """)
    int insertIfLoginAvailable(@Param("login") String login, @Param("passwordHash") String passwordHash,
                               @Param("actor") String actor);
}
