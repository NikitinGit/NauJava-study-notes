package ru.igornikitin.studynotes.dto.note;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

/** Поля заметки, которые заполняет пользователь. */
@Getter
@Setter
public class NoteForm {

    @NotBlank(message = "{note.title.required}")
    private String title;

    private String content;
}
