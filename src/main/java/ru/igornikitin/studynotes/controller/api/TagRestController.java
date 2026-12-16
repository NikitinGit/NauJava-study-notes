package ru.igornikitin.studynotes.controller.api;

import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import ru.igornikitin.studynotes.dto.tag.TagDto;
import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;
import ru.igornikitin.studynotes.service.tag.TagService;

/** Личные теги для фильтрации и редактирования заметок через API. */
@RestController
@RequiredArgsConstructor
public class TagRestController {

    private final TagService tagService;

    /** Возвращает идентификаторы и названия тегов владельца в алфавитном порядке. */
    @GetMapping("/api/tags")
    public List<TagDto> listTags(@AuthenticationPrincipal StudyNotesUserDetails currentUser) {
        return tagService.findAllByOwnerId(currentUser.getUserId());
    }
}
