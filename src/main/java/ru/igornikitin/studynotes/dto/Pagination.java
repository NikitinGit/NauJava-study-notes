package ru.igornikitin.studynotes.dto;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

/** Диапазон записей и номера страниц для общей панели навигации. Нумерация начинается с единицы. */
public record Pagination(int currentPage, int totalPages, long firstItem, long lastItem, long totalItems) {

    /** Число соседних страниц с каждой стороны от текущей. */
    private static final int NEIGHBOR_COUNT = 1;

    /** Многоточие заменяет как минимум два пропущенных номера. */
    private static final int MIN_HIDDEN_PAGES = 2;

    /** Переводит номер страницы из адресной строки в индекс Spring Data с учётом ограничения JPA на смещение. */
    public static PageRequest createPageRequest(int requestedPage, int pageSize) {
        if (pageSize <= 0) {
            throw new IllegalArgumentException("Размер страницы должен быть положительным");
        }
        int maxPageNumber = Integer.MAX_VALUE / pageSize;
        int pageNumber = Math.clamp(requestedPage, 1, maxPageNumber);
        return PageRequest.of(pageNumber - 1, pageSize);
    }

    /** Переводит номер страницы и смещение Spring Data в значения для пользователя. */
    public static Pagination from(Page<?> page) {
        long offset = page.getPageable().getOffset();
        long firstItem = page.isEmpty() ? 0 : offset + 1;
        long lastItem = page.isEmpty() ? 0 : offset + page.getNumberOfElements();
        return new Pagination(page.getNumber() + 1, page.getTotalPages(), firstItem, lastItem, page.getTotalElements());
    }

    /** Проверяет, выходит ли запрошенный номер за границы списка. */
    public boolean isPageOutOfBounds(int requestedPage) {
        return requestedPage != normalizePageNumber(requestedPage);
    }

    /** Возвращает ближайший допустимый номер страницы. Для пустого списка доступна только первая страница. */
    public int normalizePageNumber(int requestedPage) {
        int lastPage = Math.max(1, totalPages);
        return Math.clamp(requestedPage, 1, lastPage);
    }

    /** Показывает первую, последнюю и соседние страницы, не пропуская одиночные номера между ними. */
    public List<Integer> pageNumbers() {
        if (totalPages == 0) {
            return List.of();
        }
        int start = currentPage - NEIGHBOR_COUNT;
        int end = currentPage + NEIGHBOR_COUNT;
        int firstInnerPage = 2;
        int lastInnerPage = totalPages - 1;
        if (start - firstInnerPage < MIN_HIDDEN_PAGES) {
            start = firstInnerPage;
        }
        if (lastInnerPage - end < MIN_HIDDEN_PAGES) {
            end = lastInnerPage;
        }

        List<Integer> numbers = new ArrayList<>();
        numbers.add(1);
        for (int number = start; number <= end; number++) {
            numbers.add(number);
        }
        if (totalPages > 1) {
            numbers.add(totalPages);
        }
        return numbers;
    }
}
