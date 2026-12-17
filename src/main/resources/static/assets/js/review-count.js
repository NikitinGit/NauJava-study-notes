import { setupReviewQueue } from './review-queue.js';

const counter = document.querySelector('[data-review-count-stream]');
const countValue = counter.querySelector('.review-count-value');
const unavailableCount = countValue.textContent;
const reviewQueue = document.getElementById(counter.getAttribute('aria-controls'));
const queueButtons = document.querySelectorAll(`button[aria-controls="${reviewQueue.id}"]`);

/** Обновляет колокольчик и уведомляет главную страницу после рассылки или ответа в очереди. */
function updateReviewCount(count) {
    const value = count === null ? unavailableCount : String(count);
    if (countValue.textContent !== value) {
        countValue.textContent = value;
        counter.dispatchEvent(new CustomEvent('review-count', { detail: count }));
    }
}

setupReviewQueue(queueButtons, updateReviewCount, reviewQueue);

/** Открывает поток при показе страницы, в том числе при возврате из кеша браузера. */
function subscribeToReviewCount() {
    const stream = new EventSource(counter.dataset.reviewCountStream);

    function closeStream() {
        stream.close();
        updateReviewCount(null);
    }

    stream.addEventListener('review-count', event => {
        updateReviewCount(Number(event.data));
    });
    stream.addEventListener('error', () => updateReviewCount(null));
    stream.addEventListener('session-ended', () => {
        closeStream();
        reviewQueue.close();
        queueButtons.forEach(button => button.disabled = true);
    });
    window.addEventListener('pagehide', closeStream, { once: true });
}

if ('EventSource' in window) {
    window.addEventListener('pageshow', subscribeToReviewCount);
}
