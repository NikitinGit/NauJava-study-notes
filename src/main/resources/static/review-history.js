import { REVIEW_SAVED_EVENT } from './review-queue.js';

// Без JavaScript время остаётся в UTC. В браузере показываем его в часовом поясе пользователя.
const reviewTime = new Intl.DateTimeFormat(document.documentElement.lang, {
    dateStyle: 'short',
    timeStyle: 'short'
});

for (const time of document.querySelectorAll('#review-history time')) {
    time.textContent = reviewTime.format(new Date(time.dateTime));
}

const reviewQueue = document.getElementById('review-queue');

/** Обновляем сводку и историю один раз после закрытия очереди с новыми ответами. */
function reloadStatistics() {
    window.location.reload();
}

reviewQueue.addEventListener(REVIEW_SAVED_EVENT, () => {
    if (reviewQueue.open) {
        reviewQueue.addEventListener('close', reloadStatistics, { once: true });
    } else {
        reloadStatistics();
    }
});
