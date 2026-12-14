// Без JavaScript время остаётся в UTC. В браузере показываем его в часовом поясе пользователя.
const reviewTime = new Intl.DateTimeFormat(document.documentElement.lang, {
    dateStyle: 'short',
    timeStyle: 'short'
});

for (const time of document.querySelectorAll('#review-history time')) {
    time.textContent = reviewTime.format(new Date(time.dateTime));
}
