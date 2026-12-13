import { setupReviewQueue } from './review-queue.js';

const counter = document.querySelector('[data-review-count-stream]');
const countValue = counter.querySelector('.review-count-value');
const unavailableCount = countValue.textContent;
const reviewQueue = document.getElementById(counter.getAttribute('aria-controls'));

setupReviewQueue(counter, countValue, reviewQueue);

/** Открывает поток при показе страницы, в том числе при возврате из кеша браузера. */
function subscribeToReviewCount() {
    const stream = new EventSource(counter.dataset.reviewCountStream);

    function closeStream() {
        stream.close();
        countValue.textContent = unavailableCount;
    }

    stream.addEventListener('review-count', event => {
        if (countValue.textContent !== event.data) {
            countValue.textContent = event.data;
        }
    });
    stream.addEventListener('error', () => {
        countValue.textContent = unavailableCount;
    });
    stream.addEventListener('session-ended', () => {
        closeStream();
        reviewQueue.close();
        counter.disabled = true;
    });
    window.addEventListener('pagehide', closeStream, { once: true });
}

if ('EventSource' in window) {
    window.addEventListener('pageshow', subscribeToReviewCount);
}
