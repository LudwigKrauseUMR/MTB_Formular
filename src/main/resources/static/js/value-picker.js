// MTB-112: a picker (<select class="value-picker">) copies the chosen suggestion into the text field of
// the same .picker-field. The field stays free text; the picker only fills it in.
document.addEventListener('change', function (event) {
	var picker = event.target;
	if (!picker.matches || !picker.matches('select.value-picker') || !picker.value) {
		return;
	}
	var input = picker.closest('.picker-field').querySelector('input[type="text"]');
	input.value = picker.value;
	input.dispatchEvent(new Event('input', { bubbles: true }));
	picker.selectedIndex = 0;
	input.focus();
});
