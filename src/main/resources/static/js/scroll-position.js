// MTB-114: a section's save button (action "save:<section>") keeps the page at the same scroll position.
// MTB-115: so do the add buttons (actions "add-<list>[:i]"), which show the form again with a new row.
// Before the form is sent, the position is remembered for this browser tab; the next page (the edit form
// after the save, the form with the added row, or the form again with validation errors) scrolls back to
// it. Without JavaScript the redirect's #<section> fragment still brings a saved section into view.
(function () {
	var KEY = 'mtb-formular:scroll-y';

	/** Actions whose page keeps the scroll position: section save (MTB-114) and add row (MTB-115). */
	var KEEP_POSITION = ['save:', 'add-'];

	function keepsPosition(action) {
		return KEEP_POSITION.some(function (prefix) {
			return action.indexOf(prefix) === 0;
		});
	}

	document.addEventListener('submit', function (event) {
		var button = event.submitter;
		if (button && button.name === 'action' && keepsPosition(button.value)) {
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
