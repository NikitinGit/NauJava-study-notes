package ru.igornikitin.studynotes.service.audit;

import java.util.Optional;

import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;

/** Определяет автора операции для JPA и прямой SQL-вставки при регистрации. */
@Component
public class CurrentAuditActor implements AuditorAware<String> {

    /** Запрос гостя, в том числе самостоятельная регистрация. */
    private static final String ANONYMOUS_ACTOR = "anonymous";

    /** Служебная операция без контекста аутентификации. */
    private static final String SYSTEM_ACTOR = "system";

    /** Передаёт Spring Data автора записи. */
    @Override
    @NullMarked
    public Optional<String> getCurrentAuditor() {
        return Optional.of(getIdentifier());
    }

    /** Возвращает ID учётной записи или обозначение гостевого либо служебного вызова. */
    public String getIdentifier() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return SYSTEM_ACTOR;
        }
        if (!authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return ANONYMOUS_ACTOR;
        }
        if (authentication.getPrincipal() instanceof StudyNotesUserDetails currentUser) {
            return currentUser.getUserId().toString();
        }
        throw new IllegalStateException("У аутентифицированного пользователя нет идентификатора для аудита");
    }
}
