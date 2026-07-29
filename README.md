# Drivable — Multi-Brand AEM Vehicle Feature Tile

AEM as a Cloud Service project demonstrating a reusable multi-brand component.

---

## Features covered

- Single component `vehile-feature-tile` backed by `VehicleFeatureTile` sling modal
- Granite UI dialog with three tabs (content, link, accessibility)
- TypeScript analytics observer using `IntersectionObserver` and `CustomEvent`
- Brand-specific CSS overrides via SCSS and CSS custom properties
- Content Fragment Model + GraphQL queries for headless consumption
- Dispatcher caching and invalidation for both page and headless endpoints
---

## Part 1: Component Implementation

### Sling Model (`VehicleFeatureTile.java`)

**Adaptable:** `SlingHttpServletRequest` — chosen over plain `Resource` because
the model needs access to the current page context (`@ScriptVariable Page
currentPage`) to derive brand from the template path. A pure Resource adaptable
cannot reach the enclosing page without an extra `ResourceResolver` + path walk.

**Injector strategy:** `defaultInjectionStrategy = OPTIONAL` everywhere. Fields
the model exposes have null-safe getters (`StringUtils.trimToEmpty`, `trimToNull`).
This makes the component render-safe in author preview even when an editor has
not yet filled in every field.

**Brand resolution:** Brand is read from `jcr:content/cq:template` on the current
page, **not** from an authored property. Template paths follow the convention
`/conf/drivable/settings/wcm/templates/{brand}-*`. Deriving brand from the
template path means:

- Brand cannot be spoofed by an author accidentally or deliberately.
- Adding a new brand requires only a new template and a new clientlib/SCSS file — no Java changes.
- Brand A is the safe default if the path is absent or malformed.

**`isCTAValid()`:** Returns `true` only when both `ctaLabel` and `ctaUrl` are
non-blank. The HTL template is gated on this method, so a half-filled link slot
produces no DOM anchor at all — no broken empty `<a href="">` elements.

### HTL Template (`vehicle-feature-tile.html`)

**Wrapper element — `<article>`:**  
Each tile is an independently meaningful piece of content. `<article>` signals
to screen-reader users and search crawlers that the region can stand alone. A
`<section>` would require an accessible name (WCAG 4.1.2); a `<div>` has no
semantic value. `<article>` is the correct landmark for a self-contained, named
vehicle feature.

**Icon — `aria-hidden="true"` by default:**  
Feature icons restate the headline visually. Exposing them to the accessibility
tree causes double-announcement: a screen reader would say "All-Wheel Drive
[image] All-Wheel Drive". `aria-hidden` on the `<img>` with `alt=""` removes it
entirely. When `iconAltOverride` is non-empty the author signals the icon conveys
distinct information (e.g. a safety badge), so a meaningful `alt` attribute is
rendered instead.

**External links:**  
`rel="noopener noreferrer"` is added only when `ctaNewWindow` is true.

- `noopener` prevents the new tab from accessing `window.opener` (security).
- `noreferrer` suppresses the Referer header (privacy) and implies `noopener`
  in modern browsers, but both are explicit here for older browser safety.
  A visually-hidden `(opens in a new tab)` span informs screen-reader users of
  the behaviour without cluttering sighted rendering.

### Dialog (3-tab Granite UI)

| Tab           | Fields                         | Rationale                                                                                                          |
| ------------- | ------------------------------ | ------------------------------------------------------------------------------------------------------------------ |
| Content       | title, description, iconPath   | Primary editorial fields; shown first                                                                              |
| Link          | ctaLabel, ctaUrl, ctaNewWindow | Isolated to avoid cluttering content tab                                                                           |
| Accessibility | iconAltOverride                | Separate tab prevents accessibility fields being overlooked or accidentally overwritten during quick content edits |

`ctaLabel` and `ctaUrl` have an inline info note: _both must be filled in for
the link to appear_. This prevents author confusion when one field is filled
and the link mysteriously disappears.

### TypeScript (`vehicle-feature-tile.ts`)

`IntersectionObserver` fires the `tile:viewed` CustomEvent when ≥ 50% of the
tile enters the viewport. Key design decisions:

- **No-op guard at the top:** `typeof IntersectionObserver === 'undefined'`
  returns immediately in environments where the API is absent (IE 11, server-side
  rendering, some test runners). No polyfill assumption is baked in.
- **Once-per-page-load:** `observer.unobserve(tile)` after the first 50%
  crossing. Re-entries (e.g. scroll back) do not re-fire, preventing duplicate
  analytics events for a single page view.
- **Event bubbles to `document`:** One analytics handler at `document` level
  catches all tiles — no per-tile listener registration needed by the analytics layer.
- **`detail.timestamp`:** Consumers receive `Date.now()` in the event detail so
  the analytics layer can log dwell time without a separate timer.
- **`DOMContentLoaded` vs. `readyState` guard:** Handles both AEM editor frame
  reloads (where the script may run after DOM is ready) and normal page loads.

---

## Part 2: Reusability — Four Brands, One Component

### How four brands share one component without per-brand forks

Brand identity is a **CSS concern only**. The Java model, HTL template, and
Granite dialog are identical for all four brands. The only brand-specific output
is the CSS modifier class on the `<article>` element:

```html
<article class="vehicle-feature-tile feature-tile--brand-a" …></article>
```

This class is derived automatically from the page template path in
`getThemeClass()`. Brand-specific CSS overrides target only that class.

### Where brand-specific CSS lives

```
ui.frontend/src/main/webpack/
├── components/vehicle-feature-tile/
│   └── _vehicle-feature-tile.scss   ← structural rules, CSS custom properties
└── brands/
    ├── brand-a/
    │   ├── index.ts                 ← webpack entry: imports core + brand SCSS
    │   └── _vehicle-feature-tile.scss  ← override: .feature-tile--brand-a { --tile-bg: … }
    ├── brand-b/ …
    ├── brand-c/ …
    └── brand-d/ …
```

Each brand entry point produces its own webpack bundle, deployed to a separate
AEM clientlib category (`drivable.brand-a.components`, etc.). The page template
or `customheaderlibs.html` includes **only its brand's** clientlib category,
so no brand ever loads another brand's CSS.

Brand overrides use **CSS custom properties** scoped to the modifier class
(e.g. `--tile-bg`, `--tile-title-color`). The core SCSS reads these variables
in structural rules. This means brand overrides are a small list of property
reassignments — they never re-declare layout rules, so drift between brands is
structurally impossible.

### Shared core module vs. brand ui.apps

| Lives in `core` (shared OSGi bundle) | Lives in brand `ui.apps`                   |
| ------------------------------------ | ------------------------------------------ |
| `VehicleFeatureTile.java`            | Clientlib definitions (category per brand) |
| `VehicleFeatureTileTest.java`        | Template definitions under `/conf/{brand}` |
| HTL template                         | Policy configurations                      |
| Dialog definition                    | Brand-specific page structures             |
| TypeScript analytics observer        | Brand-specific content (DAM, pages)        |
| Core SCSS structural styles          | Brand SCSS overrides                       |

The OSGi bundle is a single shared artifact. Each brand project depends on it
at the Maven level but never forks it. The brand-specific webpack entry points
live in `ui.frontend` and produce separate output artifacts.

---

## Bonus Deliverables

### Headless: Content Fragment Model

`ui.content/…/vehicle-feature/.content.xml` defines a CF model mirroring the
component dialog fields plus a `brand` enumeration and a `vehicleModel` slug.
GraphQL queries are in `graphql-queries.graphql` (same directory).

**Query design:**

- `vehicleFeaturesByModel($vehicleModel, $brand)` — list all features for a
  vehicle model, optionally filtered by brand. The `$brand` filter uses
  `AT_LEAST_ONCE` to make it optional when null.
- `vehicleFeatureByPath($path)` — single-fragment fetch for direct CF path
  references from page components or preview endpoints.
- **Persisted queries** are the deployment target (not ad-hoc). AEM Cloud only
  allows allowlisted persisted queries by default, which also allows CDN caching
  at the query level.

### Dispatcher Caching: TTL and Invalidation

Feature tile pages are largely editorial — their content changes infrequently.
An appropriate TTL is **1 hour** (`Cache-Control: max-age=3600`), set via a
Dispatcher `mod_headers` rule on `/content/drivable/*/features/*`.

When a feature description changes (author publishes the page), AEM's replication
agent sends a `CacheInvalidator` flush request to Dispatcher, which deletes the
cached `.html` file for that URL. The next request misses the cache and fetches
fresh content from publish.

For the headless variant (persisted GraphQL queries returning CF data),
invalidation is event-driven: configure an AEM Eventing listener on
`com/adobe/cq/dam/cfm/contentFragment/modified` to purge the relevant CDN
surrogate key (`Surrogate-Key: cf-vehicle-feature-{id}`) via the CDN API.
This avoids a full-page cache purge when only CF data changed.

### Cloud Manager Quality Gates

Two likely failures for this component:

**1. Code coverage below threshold (typically 85%)**  
`VehicleFeatureTile.java` has branching in `resolveBrand()` (null page, missing
template property, malformed template path, valid path). Without tests for each
branch, JaCoCo will flag line/branch coverage below the CM threshold.  
Fix: `VehicleFeatureTileTest.java` covers all branches using AEM Mocks'
`MockPage` with controlled `cq:template` values. Run `mvn clean verify` locally
before pushing; the `analyse` module reports coverage in the build log.

**2. SonarQube: cognitive complexity or null dereference warning**  
`resolveBrand()` chains string operations after a null check; SonarQube may flag
the `substring`/`indexOf` chain as a potential NPE if the null-guard isn't
recognized. It may also flag complexity if additional brand-resolution logic is
added later.  
Fix: extract `resolveBrand()` to a package-private static helper, add a
`@SuppressWarnings` only if the rule is a false positive after review, and
ensure the CM custom rule set (if any) for null-safety is satisfied by the
existing `StringUtils.isBlank` guard. For complexity, keep the method under the
project's cyclomatic complexity threshold (typically 10) by not adding conditional
chains inline.
