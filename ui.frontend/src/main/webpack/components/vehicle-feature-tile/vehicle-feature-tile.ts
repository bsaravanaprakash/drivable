'use strict';

const SELECTOR = '[data-component="vehicle-feature-tile"][data-analytics-id]';
const VISIBILITY_THRESHOLD = 0.5;

function emitViewedEvent(tile: Element, analyticsId: string): void {
  const detail = {
    analyticsId,
    themeClass: tile.className,
    timestamp: Date.now(),
  };

  const event = new CustomEvent('tile:viewed', {
    bubbles: true,
    composed: true,
    detail,
  });

  tile.dispatchEvent(event);
}

function initTileObserver(): void {
  if (typeof IntersectionObserver === 'undefined') {
    return;
  }

  const tiles = document.querySelectorAll<HTMLElement>(SELECTOR);
  if (tiles.length === 0) {
    return;
  }

  const observer = new IntersectionObserver((entries: IntersectionObserverEntry[]) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) {
        return;
      }

      const tile = entry.target as HTMLElement;
      const analyticsId = tile.dataset.analyticsId;

      if (!analyticsId) {
        return;
      }

      emitViewedEvent(tile, analyticsId);
      observer.unobserve(tile);
    });
  }, { threshold: VISIBILITY_THRESHOLD });

  tiles.forEach((tile) => observer.observe(tile));
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', initTileObserver, { once: true });
} else {
  initTileObserver();
}

export { initTileObserver };
