package ru.igornikitin.studynotes.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.user.User;
import ru.igornikitin.studynotes.domain.user.UserRole;

/** Хранение и поиск учётных записей. */
public interface UserRepository extends CrudRepository<User, Long> {

    /** Находит учётную запись по логину для входа в приложение. */
    Optional<User> findByLogin(String login);

    /**
     * Сохраняет учётную запись с назначенной ролью и данными аудита.
     * Уникальность {@code login} предотвращает дубли при одновременной регистрации.
     *
     * @return 1, если запись создана, или 0, если логин уже занят
     */
    @Transactional
    @Modifying
    @NativeQuery("""
            INSERT INTO users (login, password_hash, role, created_by, modified_by, created_at, modified_at)
            VALUES (:login, :passwordHash, :#{#role.name()}, :actor, :actor, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT (login) DO NOTHING
            """)
    int insertIfLoginAvailable(@Param("login") String login, @Param("passwordHash") String passwordHash,
                               @Param("role") UserRole role, @Param("actor") String actor);
}
