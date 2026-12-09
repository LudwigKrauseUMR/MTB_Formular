// MTB-114: a section's save button (action "save:<section>") keeps the page at the same scroll position.
// Before the form is sent, the position is remembered for this browser tab; the next page (the edit form
// after the save, or the form again with validation errors) scrolls back to it. Without JavaScript the
// redirect's #<section> fragment still brings the section into view.
(function () {
	var KEY = 'mtb-formular:scroll-y';

	document.addEventListener('submit', function (event) {
		var button = event.submitter;
		if (button && button.name === 'action' && button.value.indexOf('save:') === 0) {
			sessionStorage.setItem(KEY, String(window.scrollY));
		}
	});

	var stored = sessionStorage.getItem(KEY);
	if (stored === null) {
		return;
	}
	sessionStorage.removeItem(KEY);
	var y = parseInt(stored, 10);
	if (isNaN(y)) {
		return;
	}
	if ('scrollRestoration' in history) {
		history.scrollRestoration = 'manual';
	}
	// After "load", so the jump to the #section fragment does not override the restored position.
	window.addEventListener('load', function () {
		window.scrollTo(0, y);
	});
})();
