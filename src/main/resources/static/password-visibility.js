for (const button of document.querySelectorAll('.password-visibility')) {
    const input = document.getElementById(button.getAttribute('aria-controls'));

    function setPasswordVisible(visible) {
        input.type = visible ? 'text' : 'password';
        const label = visible ? button.dataset.hideLabel : button.dataset.showLabel;
        button.setAttribute('aria-label', label);
        button.title = label;
    }

    setPasswordVisible(false);
    button.hidden = false;
    button.addEventListener('mousedown', event => event.preventDefault());
    button.addEventListener('click', () => setPasswordVisible(input.type === 'password'));
}
