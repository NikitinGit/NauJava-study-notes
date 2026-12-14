const tagSearch = document.getElementById('tag-search');
const tagOptions = document.querySelectorAll('#tag-options .tag-link');
const noTagsFound = document.getElementById('tag-search-empty');

/** Ищет по названию среди тегов владельца, оставляя выбранные теги доступными для снятия. */
function searchTags() {
    const query = tagSearch.value.trim().toLowerCase();
    const matches = [];
    for (const link of tagOptions) {
        const matchesQuery = link.textContent.toLowerCase().includes(query);
        link.closest('li').hidden = !matchesQuery && !link.classList.contains('selected');
        if (matchesQuery) {
            matches.push(link);
        }
    }
    noTagsFound.hidden = matches.length > 0;
    return matches;
}

if (tagSearch) {
    tagSearch.hidden = false;
    tagSearch.addEventListener('input', searchTags);
    tagSearch.addEventListener('keydown', event => {
        const query = tagSearch.value.trim().toLowerCase();
        if (event.key === 'Enter' && !event.isComposing && query) {
            const matches = searchTags();
            const exact = matches.find(link => link.textContent.toLowerCase() === query);
            const match = exact ?? (matches.length === 1 ? matches[0] : null);
            match?.click();
        }
    });
    window.addEventListener('pageshow', searchTags);
}
