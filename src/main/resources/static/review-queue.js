/** Сервер принял ответ из очереди. */
export const REVIEW_SAVED_EVENT = 'review-saved';

/** Загружает актуальную очередь при открытии окна и принимает ответы внутри него. */
export function setupReviewQueue(queueButtons, updateReviewCount, dialog) {
    const cards = dialog.querySelector('.review-queue-cards');
    const message = dialog.querySelector('.review-queue-message');
    let pendingLoad;

    function updateQueueSize() {
        const remaining = cards.childElementCount;
        updateReviewCount(remaining);
        message.textContent = remaining === 0 ? message.dataset.empty : '';
    }

    async function openQueue() {
        message.textContent = message.dataset.loading;
        dialog.showModal();
        pendingLoad = new AbortController();
        const { signal } = pendingLoad;
        try {
            const response = await fetch(dialog.dataset.cardsUrl, { signal, redirect: 'error' });
            if (!response.ok) {
                throw new Error(response.statusText);
            }
            cards.innerHTML = await response.text();
            updateQueueSize();
        } catch {
            if (!signal.aborted) {
                message.textContent = message.dataset.loadError;
            }
        }
    }

    async function submitReview(event) {
        event.preventDefault();
        const form = event.target;
        const card = form.closest('.review-card');
        const body = new FormData(form, event.submitter);
        const buttons = form.querySelectorAll('button');
        buttons.forEach(button => button.disabled = true);
        message.textContent = '';

        try {
            const response = await fetch(form.action, { method: 'POST', body, redirect: 'error' });
            if (!response.ok) {
                throw new Error(response.statusText);
            }
            dialog.dispatchEvent(new Event(REVIEW_SAVED_EVENT));
            if (cards.contains(card)) {
                const next = card.nextElementSibling ?? card.previousElementSibling;
                card.remove();
                updateQueueSize();
                (next?.querySelector('summary') ?? dialog.querySelector('.review-queue-close')).focus();
            }
        } catch {
            if (cards.contains(card)) {
                message.textContent = message.dataset.saveError;
                buttons.forEach(button => button.disabled = false);
            }
        }
    }

    for (const button of queueButtons) {
        button.addEventListener('click', openQueue);
        button.hidden = false;
    }
    cards.addEventListener('submit', submitReview);
    dialog.addEventListener('close', () => {
        pendingLoad.abort();
        cards.replaceChildren();
    });
}
