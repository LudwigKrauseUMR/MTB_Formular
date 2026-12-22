# 0030 The navigation tree is collapsed on load and opens one level at a time

Status: accepted (2026-12-22, MTB-141). Replaces the "open" rules of MTB-122, MTB-131, MTB-134 and MTB-136 in
`navigation.html`; amends decisions 0023 and 0028 for the navigation only.

## Context

Issue #81 asks for a shorter left navigation: no sub-levels below DNA_Fusion, RNA_Fusion (their 5'/3' partners) and
Einfache_Variante (Gen_Kodierung, Positionsbereich), every collapsible node collapsed when a page loads, opening a node
shows only its direct children, and closing and opening it again shows it the same way, in the whole tree.

Until now the server rendered some `<details>` open: the patient, the episode shown with Allgemein and Diagnose, the
current diagnosis, the part shown (MTB-131), the model groups with forms (KomplexeBiomarker, MTB-134) and each NGS-Bericht
subtree (MTB-136). A browser also keeps the open state of nested `<details>` when their parent is closed, so reopening a
node showed the sub-levels that were open before.

## Decision

- `navigation.html` renders no `<details>` open. The `episodeNode` parameter `open` is renamed `shown`: it still marks the
  current entry and the "New diagnosis" entry of the episode shown, but opens nothing.
- `static/js/nav-tree.js` (loaded with `defer` from the shared head) listens to `toggle` in the capture phase. When a
  `<details>` inside `nav.toc.tree` is closed, it closes every `<details>` below it. On `pageshow` with `persisted`
  (back/forward cache) it closes the whole tree, so a page restored with "Back" also starts collapsed.
- The NGS_BERICHT subtree in `EpisodePartType` lists Einfache_Variante, DNA_Fusion and RNA_Fusion as plain nodes
  (`ModelNode.of`); their links (`<page>#<prefix><slug>`) are unchanged. `ModelNode.withChild`/`withChildren` are removed.
  The forms keep the partner, Gen and Positionsbereich boxes (`NgsPartType`); data, tables and FHIR export are unchanged.

## Rejected alternatives

- Closing the descendants when a node is opened (instead of when it is closed): the same result for the user, but a
  node opened by the browser itself (find in page opens a closed `<details>` in Chromium) would then lose the sub-level
  that holds the match.
- Remembering the open nodes across pages (sessionStorage): the issue asks for every node collapsed when a page loads.
- Keeping the part shown open on its own page (MTB-131): contradicts "every collapsible node is collapsed".

## Consequences

- The current page is still marked (`class="current"`), but its entry is only visible after opening its ancestors.
- Without JavaScript the tree still starts collapsed; only the closing of sub-levels needs the script.
- Tests that asserted open nodes now assert the collapsed tree; a Playwright check (report MTB-141) covers the script.
