// eXtenT Options Script
(function() {
  'use strict';

  // Load saved settings
  chrome.storage.local.get([
    'hoverScaleEnabled', 
    'popoutEnabled', 
    'noVideoEnabled',
    'scaleFactor',
    'transitionSpeed'
  ], (result) => {
    updateToggle('hoverScaleEnabled', result.hoverScaleEnabled !== false);
    updateToggle('popoutEnabled', result.popoutEnabled !== false);
    updateToggle('noVideoEnabled', result.noVideoEnabled === true);
    
    const scaleFactor = result.scaleFactor || 2;
    const transitionSpeed = result.transitionSpeed || 0.2;
    
    document.getElementById('scaleFactor').value = scaleFactor;
    document.getElementById('scaleValue').textContent = scaleFactor.toFixed(1) + 'x';
    
    document.getElementById('transitionSpeed').value = transitionSpeed;
    document.getElementById('speedValue').textContent = transitionSpeed.toFixed(2) + 's';
  });

  function updateToggle(setting, enabled) {
    const toggle = document.querySelector(`[data-setting="${setting}"]`);
    if (toggle) {
      if (enabled) {
        toggle.classList.add('active');
      } else {
        toggle.classList.remove('active');
      }
    }
  }

  function showSavedNotification() {
    const notification = document.getElementById('savedNotification');
    notification.classList.add('show');
    setTimeout(() => {
      notification.classList.remove('show');
    }, 2000);
  }

  function saveSettings() {
    // Save to storage
    chrome.storage.local.set(settings).then(() => {
      showSavedNotification();
      
      // Notify active tabs
      chrome.tabs.query({}, (tabs) => {
        tabs.forEach(tab => {
          chrome.tabs.sendMessage(tab.id, {
            action: 'getSettings'
          }).catch(() => {}); // Ignore errors for tabs not ready
        });
      });
    });
  }

  let settings = {};

  // Toggle click handlers
  document.querySelectorAll('.toggle').forEach(toggle => {
    toggle.addEventListener('click', () => {
      const setting = toggle.dataset.setting;
      const isActive = toggle.classList.contains('active');
      const newState = !isActive;

      toggle.classList.toggle('active');
      settings[setting] = newState;
      
      chrome.storage.local.set({ [setting]: newState });
      showSavedNotification();
    });
  });

  // Scale factor slider
  const scaleFactorSlider = document.getElementById('scaleFactor');
  const scaleValue = document.getElementById('scaleValue');
  
  scaleFactorSlider.addEventListener('input', () => {
    const value = parseFloat(scaleFactorSlider.value);
    if (value >= 1.5 && value <= 3) {
      scaleValue.textContent = value.toFixed(1) + 'x';
      settings.scaleFactor = value;
    } else {
      scaleFactorSlider.value = 2;
      scaleValue.textContent = '2.0x';
      settings.scaleFactor = 2;
    }
  });

  scaleFactorSlider.addEventListener('change', () => {
    chrome.storage.local.set({ scaleFactor: settings.scaleFactor });
    showSavedNotification();
  });

  // Transition speed slider
  const transitionSpeedSlider = document.getElementById('transitionSpeed');
  const speedValue = document.getElementById('speedValue');
  
  transitionSpeedSlider.addEventListener('input', () => {
    const value = parseFloat(transitionSpeedSlider.value);
    if (value >= 0.1 && value <= 1) {
      speedValue.textContent = value.toFixed(2) + 's';
      settings.transitionSpeed = value;
    } else {
      transitionSpeedSlider.value = 0.2;
      speedValue.textContent = '0.20s';
      settings.transitionSpeed = 0.2;
    }
  });

  transitionSpeedSlider.addEventListener('change', () => {
    chrome.storage.local.set({ transitionSpeed: settings.transitionSpeed });
    showSavedNotification();
  });

  // Reset to defaults
  document.getElementById('resetDefaults').addEventListener('click', () => {
    const defaults = {
      hoverScaleEnabled: true,
      popoutEnabled: true,
      noVideoEnabled: false,
      scaleFactor: 2,
      transitionSpeed: 0.2
    };
    
    chrome.storage.local.set(defaults).then(() => {
      // Update UI
      updateToggle('hoverScaleEnabled', true);
      updateToggle('popoutEnabled', true);
      updateToggle('noVideoEnabled', false);
      
      scaleFactorSlider.value = 2;
      scaleValue.textContent = '2.0x';
      
      transitionSpeedSlider.value = 0.2;
      speedValue.textContent = '0.20s';
      
      showSavedNotification();
    });
  });

  // Clear all data
  document.getElementById('clearData').addEventListener('click', () => {
    if (confirm('Are you sure you want to clear all eXtenT settings? This cannot be undone.')) {
      chrome.storage.local.clear().then(() => {
        // Reset UI to defaults
        updateToggle('hoverScaleEnabled', true);
        updateToggle('popoutEnabled', true);
        updateToggle('noVideoEnabled', false);
        
        scaleFactorSlider.value = 2;
        scaleValue.textContent = '2.0x';
        
        transitionSpeedSlider.value = 0.2;
        speedValue.textContent = '0.20s';
        
        showSavedNotification();
      });
    }
  });
})();
