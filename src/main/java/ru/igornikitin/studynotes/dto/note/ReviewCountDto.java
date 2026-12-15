package ru.igornikitin.studynotes.dto.note;

/** Число заметок, доступных владельцу для повторения. */
public record ReviewCountDto(Long ownerId, long count) {
}
