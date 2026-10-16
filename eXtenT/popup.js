// eXtenT Popup Script
(function() {
  'use strict';

  const toggles = document.querySelectorAll('.toggle');
  const scaleFactorSlider = document.getElementById('scaleFactorSlider');
  const scaleValue = document.getElementById('scaleValue');
  const noVideoBadge = document.getElementById('noVideoBadge');
  const statusEl = document.getElementById('status');

  // Load current settings
  chrome.storage.local.get(['hoverScaleEnabled', 'popoutEnabled', 'noVideoEnabled', 'scaleFactor'], (result) => {
    updateToggle('hoverScale', result.hoverScaleEnabled !== false);
    updateToggle('popout', result.popoutEnabled !== false);
    const noVideoActive = result.noVideoEnabled === true;
    updateToggle('noVideo', noVideoActive);
    updateNoVideoBadge(noVideoActive);

    const scaleFactor = result.scaleFactor || 2;
    scaleFactorSlider.value = scaleFactor;
    scaleValue.textContent = scaleFactor.toFixed(1) + 'x';
  });

  function updateToggle(feature, enabled) {
    const toggle = document.querySelector(`[data-feature="${feature}"]`);
    if (toggle) {
      toggle.classList.toggle('active', enabled);
      toggle.setAttribute('aria-pressed', enabled ? 'true' : 'false');
    }
  }

  function updateNoVideoBadge(enabled) {
    noVideoBadge.classList.toggle('visible', enabled);
  }

  function updateStatus(active) {
    statusEl.classList.toggle('inactive', !active);
    const textSpan = statusEl.querySelector('span:last-child');
    if (textSpan) {
      textSpan.textContent = active ? 'Active' : 'Inactive';
    }
  }

  // Toggle click handlers
  toggles.forEach(toggle => {
    const clickHandler = () => {
      const feature = toggle.dataset.feature;
      const isActive = toggle.classList.contains('active');
      const newState = !isActive;

      // Update UI immediately for snappy feel
      toggle.classList.toggle('active');
      toggle.setAttribute('aria-pressed', newState ? 'true' : 'false');

      if (feature === 'noVideo') {
        updateNoVideoBadge(newState);
      }

      // Save to storage
      const settingKey = feature === 'hoverScale' ? 'hoverScaleEnabled' :
                         feature === 'popout' ? 'popoutEnabled' : 'noVideoEnabled';

      chrome.storage.local.set({ [settingKey]: newState });

      // Notify content script
      chrome.tabs.query({ active: true, currentWindow: true }, (tabs) => {
        if (tabs[0]) {
          chrome.tabs.sendMessage(tabs[0].id, {
            action: feature === 'hoverScale' ? 'toggleHoverScale' :
                    feature === 'popout' ? 'togglePopout' : 'toggleNoVideo',
            enabled: newState
          }, () => {
            // Check if content script responded (tab might not be ready)
            if (chrome.runtime.lastError) {
              // Tab might need refresh - show subtle indicator
              updateStatus(false);
            } else {
              updateStatus(true);
            }
          });
        }
      });
    };

    toggle.addEventListener('click', clickHandler);
    
    // Keyboard support (Enter and Space)
    toggle.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        clickHandler();
      }
    });
  });

  // Scale factor slider
  scaleFactorSlider.addEventListener('input', () => {
    const value = parseFloat(scaleFactorSlider.value);
    scaleValue.textContent = value.toFixed(1) + 'x';
    
    chrome.storage.local.set({ scaleFactor: value });

    // Notify content script
    chrome.tabs.query({ active: true, currentWindow: true }, (tabs) => {
      if (tabs[0]) {
        chrome.tabs.sendMessage(tabs[0].id, {
          action: 'updateScaleFactor',
          scaleFactor: value
        });
      }
    });
  });

  // Open options page
  document.getElementById('open-options').addEventListener('click', () => {
    chrome.runtime.openOptionsPage();
  });

  // Check if extension is active on current tab
  chrome.tabs.query({ active: true, currentWindow: true }, (tabs) => {
    if (tabs[0]) {
      chrome.tabs.sendMessage(tabs[0].id, { action: 'getSettings' }, (response) => {
        updateStatus(!chrome.runtime.lastError && response);
      });
    }
  });

})();
