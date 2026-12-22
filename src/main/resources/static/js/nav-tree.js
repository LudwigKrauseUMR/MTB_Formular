// MTB-141: the left navigation tree (navigation.html, <nav class="toc tree">) opens one level at a time.
// The server renders every node collapsed, so opening a node shows only its direct children. A browser keeps the
// open state of nested <details> when their parent is closed; this script closes them with it, so opening the node
// again shows only its direct children, with their own sub-levels collapsed. A page restored from the back/forward
// cache is collapsed again, like a newly loaded page. Without JavaScript the tree still starts collapsed.
(function () {
	var TREE = 'nav.toc.tree';

	function closeAll(root) {
		Array.prototype.forEach.call(root.querySelectorAll('details[open]'), function (details) {
			details.open = false;
		});
	}

	// "toggle" does not bubble, so listen in the capture phase.
	document.addEventListener('toggle', function (event) {
		var details = event.target;
		if (!(details instanceof HTMLDetailsElement) || details.open || !details.closest(TREE)) {
			return;
		}
		closeAll(details);
	}, true);

	window.addEventListener('pageshow', function (event) {
		if (!event.persisted) {
			return;
		}
		Array.prototype.forEach.call(document.querySelectorAll(TREE), closeAll);
	});
})();
