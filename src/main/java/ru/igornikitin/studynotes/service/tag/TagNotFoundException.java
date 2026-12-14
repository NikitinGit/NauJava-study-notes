package ru.igornikitin.studynotes.service.tag;

/** Один из выбранных тегов отсутствует у владельца заметки. */
public class TagNotFoundException extends RuntimeException {

    /** Сообщает об отсутствии тега без раскрытия данных другого пользователя. */
    public TagNotFoundException() {
        super("Тег не найден");
    }
}
