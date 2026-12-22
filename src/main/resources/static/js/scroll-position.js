// MTB-114: a section's save button (action "save:<section>") keeps the page at the same scroll position.
// MTB-115: so do the add buttons (actions "add-<list>[:i]"), which show the form again with a new row.
// MTB-117: so do the remove buttons (actions "remove-<list>:i[:j]"), which show the form again without the row.
// MTB-116: the position is restored before the page is shown and without the smooth-scroll animation, so the
// page does not move at all. The script is therefore loaded in <head> without "defer".
// MTB-132: so does every other save button when the next page shows its form again. The clicked button itself is
// kept at the same place in the window, because messages above it can make the page longer.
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

	/** MTB-132: the save button of a form: action "save" or "save:<section>", or a submit button without a name. */
	function isSave(button) {
		return button.name === '' || button.name === 'action' && /^save(:|$)/.test(button.value);
	}

	/** The form's target without the session id that the server may add to a link. */
	function target(form) {
		return (form.getAttribute('action') || '').replace(/;jsessionid=[^?#]*/i, '');
	}

	/** The submit buttons of a form with the same name and value (Enter uses a hidden one). */
	function sameButtons(form, name, value) {
		return Array.prototype.filter.call(form.elements, function (element) {
			return element.type === 'submit' && element.name === name && element.value === value;
		});
	}

	document.addEventListener('submit', function (event) {
		var button = event.submitter;
		var form = event.target;
		if (!button || event.defaultPrevented || form.method !== 'post') {
			return;
		}
		var always = button.name === 'action' && keepsPosition(button.value);
		if (!always && !isSave(button)) {
			return;
		}
		sessionStorage.setItem(KEY, JSON.stringify({
			y: window.scrollY,
			always: always,
			button: isSave(button) ? {
				form: target(form),
				name: button.name,
				value: button.value,
				index: sameButtons(form, button.name, button.value).indexOf(button),
				top: button.getBoundingClientRect().top
			} : null
		}));
	});

	var stored = sessionStorage.getItem(KEY);
	if (stored === null) {
		return;
	}
	sessionStorage.removeItem(KEY);
	try {
		stored = JSON.parse(stored);
	}
	catch (e) {
		return;
	}
	if (!stored || typeof stored.y !== 'number') {
		return;
	}

	/** MTB-132: the clicked save button on this page, or null when the page does not have its form. */
	function savedButton() {
		var clicked = stored.button;
		if (!clicked) {
			return null;
		}
		var form = Array.prototype.filter.call(document.forms, function (candidate) {
			return target(candidate) === clicked.form;
		})[0];
		return form && sameButtons(form, clicked.name, clicked.value)[clicked.index] || null;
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
	function restorePosition() {
		var button = savedButton();
		if (!button && !stored.always) {
			return; // Another page (for example the details after "Save diagnosis"): it starts as usual.
		}
		if ('scrollRestoration' in history) {
			history.scrollRestoration = 'manual';
		}
		root.classList.add('position-kept'); // app.css: the "saved" message takes no space at the top of the page.
		window.scrollTo(0, button ? window.scrollY + button.getBoundingClientRect().top - stored.button.top : stored.y);
	}
	function restoreAndShow() {
		restorePosition();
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
