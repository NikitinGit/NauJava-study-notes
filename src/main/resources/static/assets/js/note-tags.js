const tagInput = document.getElementById('tag-name');
const addTagButton = document.getElementById('add-tag');
const tagOptions = document.querySelector('.tag-options');

function filterTags() {
    const query = tagInput.value.trim().toLowerCase();
    addTagButton.disabled = !query;
    for (const option of tagOptions.children) {
        const selected = option.querySelector('input').checked;
        option.hidden = !selected && !option.querySelector('span').textContent.toLowerCase().includes(query);
    }
}

function addNewOption(name) {
    const option = document.createElement('label');
    const checkbox = document.createElement('input');
    checkbox.type = 'checkbox';
    checkbox.name = tagInput.name;
    checkbox.value = name;
    const text = document.createElement('span');
    text.textContent = name;
    option.append(checkbox, text);
    tagOptions.append(option);
    return option;
}

function addTag() {
    const name = tagInput.value.trim();
    if (!name) {
        return;
    }
    const normalizedName = name.toLowerCase();
    const existing = Array.from(tagOptions.children).find(option =>
        option.querySelector('span').textContent.toLowerCase() === normalizedName);
    const option = existing ?? addNewOption(name);
    option.querySelector('input').checked = true;
    tagInput.value = '';
    filterTags();
    option.scrollIntoView({ block: 'nearest' });
}

tagOptions.addEventListener('change', event => {
    const checkbox = event.target;
    if (checkbox.name === tagInput.name && !checkbox.checked) {
        checkbox.closest('label').remove();
        tagInput.focus();
    }
    tagInput.value = '';
    filterTags();
});

tagInput.addEventListener('input', filterTags);
tagInput.addEventListener('keydown', event => {
    if (event.key === 'Enter' && !event.isComposing) {
        event.preventDefault();
        addTag();
    }
});
addTagButton.addEventListener('click', () => {
    addTag();
    tagInput.focus();
});
tagInput.form.addEventListener('submit', addTag);
addTagButton.hidden = false;
filterTags();
