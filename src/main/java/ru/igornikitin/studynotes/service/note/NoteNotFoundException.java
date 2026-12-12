package ru.igornikitin.studynotes.service.note;

/** У пользователя нет заметки с запрошенным идентификатором. */
public class NoteNotFoundException extends RuntimeException {

    /** Сообщает, что заметка не найдена среди заметок владельца. */
    public NoteNotFoundException() {
        super("Заметка не найдена");
    }
}
