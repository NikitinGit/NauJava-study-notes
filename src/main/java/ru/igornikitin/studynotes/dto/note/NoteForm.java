package ru.igornikitin.studynotes.dto.note;

import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** Поля заметки, которые заполняет пользователь. */
@Getter
@Setter
public class NoteForm {

    /** Сообщение об ошибке в списке тегов или одном из его элементов. */
    private static final String INVALID_TAGS_MESSAGE = "{note.tags.invalid}";

    @NotBlank(message = "{note.title.required}")
    private String title;

    private String content;

    @NotNull(message = INVALID_TAGS_MESSAGE)
    private Set<@NotNull(message = INVALID_TAGS_MESSAGE) Long> tagIds = new LinkedHashSet<>();

    @NotNull(message = INVALID_TAGS_MESSAGE)
    private Set<@NotNull(message = INVALID_TAGS_MESSAGE) String> newTagNames = new LinkedHashSet<>();
}
