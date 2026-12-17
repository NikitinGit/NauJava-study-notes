const examples = document.querySelectorAll('.prompt article');
const position = document.querySelector('.pager');
const revealButton = document.querySelector('.show-answer');
let currentIndex = 0;

/** Раскрывает ответ на текущий вопрос или скрывает его. */
function showAnswer(visible) {
    const answer = examples[currentIndex].querySelector('p');
    answer.hidden = !visible;
    revealButton.setAttribute('aria-controls', answer.id);
    revealButton.setAttribute('aria-expanded', String(visible));
}

/** Листает примеры по кругу. После перехода пользователь сначала видит только вопрос. */
function showExample(index) {
    examples[currentIndex].hidden = true;
    currentIndex = (index + examples.length) % examples.length;
    const example = examples[currentIndex];
    position.textContent = example.dataset.position;
    showAnswer(false);
    example.hidden = false;
}

document.getElementById('previous-example').addEventListener('click', () => showExample(currentIndex - 1));
document.getElementById('next-example').addEventListener('click', () => showExample(currentIndex + 1));
revealButton.addEventListener('click', () => showAnswer(revealButton.getAttribute('aria-expanded') === 'false'));

showExample(0);
document.querySelector('.controls').hidden = false;
