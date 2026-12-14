const form = document.getElementById('food-form');
const food = document.getElementById('food');
const calories = document.getElementById('calories');
const category = document.getElementById('category');
function validateFood(event) {
    const value = Number(calories.value);
    if (!food.value.trim() || calories.value === '' || !Number.isInteger(value) || value < 0) {
        event.preventDefault();
        document.getElementById('error').textContent = 'Enter a food name and a valid non-negative whole number.';
        food.focus();
    }
}
function editFood(button) {
    form.action = '/edit';
    document.getElementById('record-id').value = button.dataset.id;
    food.value = button.dataset.name;
    calories.value = button.dataset.calories;
    category.value = button.dataset.category;
    document.getElementById('entry-heading').textContent = 'Edit food';
    document.getElementById('save').textContent = 'Save changes';
    document.getElementById('cancel').hidden = false;
    food.focus();
}
function cancelEdit() {
    form.reset();
    form.action = '/add';
    document.getElementById('record-id').value = '';
    document.getElementById('entry-heading').textContent = 'Add food';
    document.getElementById('save').textContent = 'Add food';
    document.getElementById('cancel').hidden = true;
    food.focus();
}
function confirmDelete(event) {
    if (!window.confirm(event.currentTarget.dataset.message)) event.preventDefault();
}
form.addEventListener('submit', validateFood);
document.querySelectorAll('.edit').forEach(button => button.addEventListener('click', () => editFood(button)));
document.querySelectorAll('.confirm').forEach(item => item.addEventListener('submit', confirmDelete));
document.getElementById('cancel').addEventListener('click', cancelEdit);
