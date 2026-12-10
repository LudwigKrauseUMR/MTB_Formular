// MTB-114: a section's save button (action "save:<section>") keeps the page at the same scroll position.
// MTB-115: so do the add buttons (actions "add-<list>[:i]"), which show the form again with a new row.
// MTB-117: so do the remove buttons (actions "remove-<list>:i[:j]"), which show the form again without the row.
// MTB-116: the position is restored before the page is shown and without the smooth-scroll animation, so the
// page does not move at all. The script is therefore loaded in <head> without "defer".
// Before the form is sent, the position is remembered for this browser tab; the next page (the edit form
// after the save, the form with the added or removed row, or the form again with validation errors) scrolls back to
// it. Without JavaScript the redirect's #<section> fragment still brings a saved section into view.
(function () {
	var KEY = 'mtb-formular:scroll-y';

	/** Actions whose page keeps the scroll position: section save (MTB-114), add row (MTB-115), remove row (MTB-117). */
	var KEEP_POSITION = ['save:', 'add-', 'remove-'];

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
	// MTB-116: the new page must not show the top of the form first. Two causes are handled:
	// - app.css sets "scroll-behavior: smooth" for the section navigation (MTB-108), which made the restore an
	//   animation from the top down to the position. Smooth scrolling is off until the restore is done.
	// - the browser shows the form while it is still being parsed, at the top. This script runs in <head>
	//   (not deferred) and keeps the page invisible until the position is restored; while the new page shows
	//   nothing, the browser keeps showing the previous one, so the page does not move at all.
	// It scrolls again after "load", so the jump to the #section fragment does not override the position.
	// If anything goes wrong, the page becomes visible after at most 1 s anyway.
	var root = document.documentElement;
	root.style.scrollBehavior = 'auto';
	root.style.visibility = 'hidden';
	var shown = false;
	function restoreAndShow() {
		window.scrollTo(0, y);
		if (!shown) {
			shown = true;
			root.style.visibility = '';
		}
	}
	setTimeout(restoreAndShow, 1000);
	document.addEventListener('DOMContentLoaded', restoreAndShow);
	window.addEventListener('load', function () {
		restoreAndShow();
		root.style.scrollBehavior = '';
	});
})();
