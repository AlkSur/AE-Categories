## AE Categories 0.5.0-beta

A performance-focused update for large networks.

- Category results are now cached separately from the search query, so searching no longer throws the cached categories away and clearing the search box reuses the cached categories. The cache has a fixed upper limit and is dropped wholesale when it overflows.
- Item tag or recipe reloads now invalidate stale results automatically and re-compile the filter conditions.
- Category layout rebuilds reuse existing collections instead of allocating new ones, and collapsed categories only keep their header row.
- List filters now match by index: plain items are looked up by item, strict matches compare data components, and nested filters keep their previous behaviour.
- Filter conditions resolve tags, namespaces, items and detail prefixes once instead of re-parsing strings on every match.
- The server only sends a sync packet when the controller configuration actually changes, and closing a terminal releases its record right away.

These are code-level changes. The actual gain depends on your setup and has not been measured across all configurations.
