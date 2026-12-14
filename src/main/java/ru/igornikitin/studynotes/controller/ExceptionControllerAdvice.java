package ru.igornikitin.studynotes.controller;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import ru.igornikitin.studynotes.service.note.NoteNotFoundException;
import ru.igornikitin.studynotes.service.tag.TagNotFoundException;

/** Передаёт ошибки запроса и работы с БД на общую страницу ошибок Spring Boot. */
@Slf4j
@ControllerAdvice
public class ExceptionControllerAdvice {

    /** Возвращает 404, если у пользователя нет запрошенной заметки или тега. */
    @ExceptionHandler({NoteNotFoundException.class, TagNotFoundException.class})
    public void handleNotFound(HttpServletResponse response) throws IOException {
        response.sendError(HttpStatus.NOT_FOUND.value());
    }

    /** Сообщает о конфликте, если операция нарушает ограничение целостности БД. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public void handleDataConflict(DataIntegrityViolationException exception, HttpServletResponse response)
            throws IOException {
        log.warn("Операция нарушила ограничение целостности БД", exception);
        response.sendError(HttpStatus.CONFLICT.value());
    }

    /** Сообщает о временной недоступности БД при подключении или начале транзакции. */
    @ExceptionHandler({DataAccessResourceFailureException.class, CannotCreateTransactionException.class})
    public void handleDatabaseUnavailable(Exception exception, HttpServletResponse response) throws IOException {
        log.error("Не удалось обратиться к БД", exception);
        response.sendError(HttpStatus.SERVICE_UNAVAILABLE.value());
    }
}
