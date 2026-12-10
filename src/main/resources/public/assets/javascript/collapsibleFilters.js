'use strict';

// Adds a "Hide filters" / "Show filters" toggle above the results of a search page with filters (tablet and
// up). The state is kept for the browser tab in sessionStorage, as the accordion's remembered sections are,
// so the filters stay hidden when coming back to the page. Supports both FDS search layouts: quarter /
// three-quarters (the default) and third / two-thirds.
(function () {
  const filtersColumnSelector =
    ':scope > .govuk-grid-row > :is(.govuk-grid-column-one-quarter, .govuk-grid-column-one-third)';
  const resultsColumnSelector =
    ':scope > .govuk-grid-row > :is(.govuk-grid-column-three-quarters, .govuk-grid-column-two-thirds)';

  function initCollapsibleFilters() {
    document.querySelectorAll('.lms-collapsible-filters').forEach(function (wrapper, index) {
      const panel = wrapper.querySelector(filtersColumnSelector + ' .fds-search-filters');
      const resultsColumn = wrapper.querySelector(resultsColumnSelector);

      if (!panel || !resultsColumn) {
        return;
      }

      const collapsedClass = 'lms-collapsible-filters--collapsed';
      const storageKey = 'lms-collapsible-filters-collapsed:' + window.location.pathname + ':' + index;

      if (!panel.id) {
        panel.id = 'lms-collapsible-filters-panel-' + index;
      }

      const toggleButton = document.createElement('button');
      toggleButton.type = 'button';
      toggleButton.className = 'govuk-button govuk-button--secondary lms-collapsible-filters__toggle-button';
      toggleButton.setAttribute('aria-controls', panel.id);
      resultsColumn.insertBefore(toggleButton, resultsColumn.firstChild);

      function setCollapsed(collapsed) {
        wrapper.classList.toggle(collapsedClass, collapsed);
        toggleButton.textContent = collapsed ? 'Show filters' : 'Hide filters';
        toggleButton.setAttribute('aria-expanded', String(!collapsed));
      }

      function storeCollapsed(collapsed) {
        try {
          if (collapsed) {
            window.sessionStorage.setItem(storageKey, 'true');
          } else {
            window.sessionStorage.removeItem(storageKey);
          }
        } catch (e) {
          // Storage can be unavailable (e.g. blocked by browser settings); the toggle still works for this page view.
        }
      }

      function isStoredAsCollapsed() {
        try {
          return window.sessionStorage.getItem(storageKey) === 'true';
        } catch (e) {
          return false;
        }
      }

      toggleButton.addEventListener('click', function () {
        const collapsed = !wrapper.classList.contains(collapsedClass);
        setCollapsed(collapsed);
        storeCollapsed(collapsed);
      });

      setCollapsed(isStoredAsCollapsed());
    });
  }

  // Include this script after the filters markup: it runs straight away rather than on DOMContentLoaded, so the
  // remembered state is applied before the page is first drawn and the filters don't show briefly then vanish.
  initCollapsibleFilters();
})();
