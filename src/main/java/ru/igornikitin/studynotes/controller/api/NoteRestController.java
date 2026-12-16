package ru.igornikitin.studynotes.controller.api;

import java.net.URI;
import java.util.Set;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import ru.igornikitin.studynotes.dto.note.NoteForm;
import ru.igornikitin.studynotes.dto.note.NoteListItemDto;
import ru.igornikitin.studynotes.dto.note.NotePageDto;
import ru.igornikitin.studynotes.service.auth.StudyNotesUserDetails;
import ru.igornikitin.studynotes.service.note.NoteService;
import ru.igornikitin.studynotes.service.tag.TagService;

/** REST API личных заметок. Владельца определяет Spring Security по сессии. */
@RestController
@RequestMapping("/api/notes")
@RequiredArgsConstructor
public class NoteRestController {

    /** Путь отдельной заметки относительно списка. */
    private static final String NOTE_PATH = "/{noteId}";

    private final NoteService noteService;
    private final TagService tagService;

    /** Возвращает страницу заметок, содержащих все выбранные теги. */
    @GetMapping
    public NotePageDto listNotes(@AuthenticationPrincipal StudyNotesUserDetails currentUser,
                                 @RequestParam(defaultValue = "") Set<Long> tagIds,
                                 @RequestParam(defaultValue = "1") @Min(1) @Max(NotePageDto.MAX_PAGE) int page) {
        Long ownerId = currentUser.getUserId();
        tagService.requireOwnership(ownerId, tagIds);
        return noteService.findByOwnerAndTags(ownerId, tagIds, page);
    }

    /** Возвращает заметку владельца с идентификаторами её тегов. */
    @GetMapping(NOTE_PATH)
    public NoteListItemDto getNote(@PathVariable Long noteId,
                                   @AuthenticationPrincipal StudyNotesUserDetails currentUser) {
        return noteService.getById(noteId, currentUser.getUserId());
    }

    /** Создаёт заметку и возвращает её адрес в заголовке Location. */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> create(@Valid @RequestBody NoteForm form,
                                       @AuthenticationPrincipal StudyNotesUserDetails currentUser) {
        Long noteId = noteService.create(currentUser.getUserId(), form);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path(NOTE_PATH)
                .buildAndExpand(noteId).toUri();
        return ResponseEntity.created(location).build();
    }

    /** Полностью заменяет заголовок, текст и набор тегов заметки владельца. */
    @PutMapping(path = NOTE_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long noteId, @Valid @RequestBody NoteForm form,
                       @AuthenticationPrincipal StudyNotesUserDetails currentUser) {
        noteService.update(noteId, currentUser.getUserId(), form);
    }

    /** Удаляет заметку текущего пользователя. */
    @DeleteMapping(NOTE_PATH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long noteId, @AuthenticationPrincipal StudyNotesUserDetails currentUser) {
        noteService.delete(noteId, currentUser.getUserId());
    }
}
