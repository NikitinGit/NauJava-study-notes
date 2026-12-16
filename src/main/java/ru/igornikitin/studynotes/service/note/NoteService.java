package ru.igornikitin.studynotes.service.note;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.igornikitin.studynotes.domain.note.Note;
import ru.igornikitin.studynotes.domain.tag.NoteTag;
import ru.igornikitin.studynotes.domain.tag.Tag;
import ru.igornikitin.studynotes.dto.Pagination;
import ru.igornikitin.studynotes.dto.note.NoteForm;
import ru.igornikitin.studynotes.dto.note.NoteListItemDto;
import ru.igornikitin.studynotes.dto.note.NotePageDto;
import ru.igornikitin.studynotes.repository.NoteRepository;
import ru.igornikitin.studynotes.repository.NoteTagRepository;
import ru.igornikitin.studynotes.service.tag.TagService;

/** Операции с личными заметками пользователя. */
@Service
@RequiredArgsConstructor
public class NoteService {

    private final NoteRepository noteRepository;
    private final NoteTagRepository noteTagRepository;
    private final TagService tagService;

    /** Отличает пустой список заметок от временно пустой очереди повторений. */
    public boolean hasNotes(Long ownerId) {
        return noteRepository.existsByOwnerId(ownerId);
    }

    /** Возвращает страницу заметок владельца со всеми выбранными тегами, начиная с новых. */
    public NotePageDto findByOwnerAndTags(Long ownerId, Set<Long> tagIds, int page) {
        var pageable = Pagination.createPageRequest(page, NotePageDto.PAGE_SIZE);
        var notes = noteRepository.findByOwnerAndTags(ownerId, tagIds, tagIds.size(), pageable);
        return new NotePageDto(notes.getContent(), Pagination.from(notes));
    }

    /** Возвращает заметку с тегами, если она принадлежит пользователю. */
    public NoteListItemDto getById(Long noteId, Long ownerId) {
        return noteRepository.findWithTagsByIdAndOwnerId(noteId, ownerId).orElseThrow(NoteNotFoundException::new);
    }

    /** Сохраняет заметку с тегами в одной транзакции и возвращает её идентификатор. */
    @Transactional
    public Long create(Long ownerId, NoteForm form) {
        Note note = noteRepository.save(Note.create(ownerId, form.getTitle(), form.getContent()));
        updateTags(note, form, Set.of());
        return note.getId();
    }

    /** Заполняет форму редактирования значениями из заметки владельца. */
    public NoteForm getEditForm(Long noteId, Long ownerId) {
        NoteListItemDto note = getById(noteId, ownerId);
        NoteForm form = new NoteForm();
        form.setTitle(note.title());
        form.setContent(note.content());
        form.setTagIds(new LinkedHashSet<>(note.tagIds()));
        return form;
    }

    /** Проверяет доступ перед повторным показом формы с введёнными пользователем данными. */
    public void requireOwnership(Long noteId, Long ownerId) {
        if (!noteRepository.existsByIdAndOwnerId(noteId, ownerId)) {
            throw new NoteNotFoundException();
        }
    }

    /** Обновляет текст и набор тегов только у заметки владельца. */
    @Transactional
    public void update(Long noteId, Long ownerId, NoteForm form) {
        Note note = getOwnedNote(noteId, ownerId);
        note.edit(form.getTitle(), form.getContent());
        updateTags(note, form, noteTagRepository.findTagIdsByOwnerIdAndNoteId(ownerId, noteId));
    }

    /** Меняет только добавленные и снятые связи, сохраняя аудит остальных назначений. */
    private void updateTags(Note note, NoteForm form, Set<Long> currentTagIds) {
        Long ownerId = note.getOwnerId();
        List<Tag> selectedTags = tagService.resolveForNote(ownerId, form.getTagIds(), form.getNewTagNames());
        Set<Long> removedIds = new HashSet<>(currentTagIds);
        for (Tag tag : selectedTags) {
            if (currentTagIds.contains(tag.getId())) {
                removedIds.remove(tag.getId());
            } else {
                noteTagRepository.save(NoteTag.assign(note, tag));
            }
        }
        if (!removedIds.isEmpty()) {
            noteTagRepository.removeTagsFromNote(ownerId, note.getId(), removedIds);
        }
    }

    /** Возвращает заголовок личной заметки для страницы подтверждения. */
    public String getTitleForDeletion(Long noteId, Long ownerId) {
        return noteRepository.findTitleByIdAndOwnerId(noteId, ownerId).orElseThrow(NoteNotFoundException::new);
    }

    /** Удаляет заметку или сообщает, что у владельца нет записи с таким идентификатором. */
    @Transactional
    public void delete(Long noteId, Long ownerId) {
        if (noteRepository.deleteByIdAndOwnerId(noteId, ownerId) == 0) {
            throw new NoteNotFoundException();
        }
    }

    /** Возвращает заметку, доступную указанному владельцу. */
    private Note getOwnedNote(Long noteId, Long ownerId) {
        return noteRepository.findByIdAndOwnerId(noteId, ownerId).orElseThrow(NoteNotFoundException::new);
    }
}
