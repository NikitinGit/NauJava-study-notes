const language = document.documentElement.lang;
const dateFormat = new Intl.DateTimeFormat(language, { day: 'numeric', month: 'long' });
const cardForms = new Intl.PluralRules(language);
const counter = document.querySelector('[data-review-count-stream]');
const cardCount = document.getElementById('card-count');
const defaultTitle = cardCount.textContent;
const firstNote = document.getElementById('first-note');
const newNote = document.getElementById('new-note');
const dueCards = document.getElementById('due-cards');
const reviewComplete = document.getElementById('review-complete');

/** Показывает доступные повторения или предлагает перейти к статистике. */
function updateDashboard(count) {
    // Первая заметка могла появиться в другой вкладке после открытия главной.
    if (count > 0) {
        firstNote.hidden = true;
        newNote.hidden = false;
    }
    if (!firstNote.hidden) {
        return;
    }

    // При обрыве SSE оставляем доступ к очереди без предположений о её размере.
    dueCards.hidden = count === 0;
    reviewComplete.hidden = count !== 0;
    if (count === null) {
        cardCount.textContent = defaultTitle;
    } else {
        const noun = cardCount.dataset[cardForms.select(count)] ?? cardCount.dataset.other;
        cardCount.textContent = count + ' ' + noun;
    }
}

counter.addEventListener('review-count', event => updateDashboard(event.detail));
window.addEventListener('pageshow', () => {
    document.getElementById('study-date').textContent = dateFormat.format(new Date());
});
