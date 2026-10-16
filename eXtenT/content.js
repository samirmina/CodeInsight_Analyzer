// eXtenT Content Script
// Features: Hover Scale, Popout Frame, No-Video

(function () {
  'use strict';

  // State management
  let hoverScaleEnabled = true;
  let popoutEnabled = true;
  let noVideoEnabled = false;
  let SCALE_FACTOR = 2;
  let TRANSITION_SPEED = 0.2;

  // Cache DOM elements for performance
  let cachedElements = new Map();

  // Highlight element reference
  let highlightEl = null;

  // Track if mouse is over popout button to prevent flicker
  let isOverPopoutButton = false;

  // Load settings from storage
  chrome.storage.local.get(['hoverScaleEnabled', 'popoutEnabled', 'noVideoEnabled', 'scaleFactor', 'transitionSpeed'], (result) => {
    hoverScaleEnabled = result.hoverScaleEnabled !== false;
    popoutEnabled = result.popoutEnabled !== false;
    noVideoEnabled = result.noVideoEnabled === true;
    SCALE_FACTOR = result.scaleFactor || 2;
    TRANSITION_SPEED = result.transitionSpeed || 0.2;

    if (noVideoEnabled) {
      applyNoVideo();
    }
  });

  // Listen for settings changes
  chrome.storage.onChanged.addListener((changes, namespace) => {
    if (namespace === 'local') {
      if (changes.hoverScaleEnabled) hoverScaleEnabled = changes.hoverScaleEnabled.newValue;
      if (changes.popoutEnabled) popoutEnabled = changes.popoutEnabled.newValue;
      if (changes.noVideoEnabled) {
        noVideoEnabled = changes.noVideoEnabled.newValue;
        noVideoEnabled ? applyNoVideo() : removeNoVideo();
      }
      if (changes.scaleFactor) {
        SCALE_FACTOR = changes.scaleFactor.newValue;
      }
      if (changes.transitionSpeed) {
        TRANSITION_SPEED = changes.transitionSpeed.newValue;
      }
    }
  });

  // ============================================
  // Element Selection Logic
  // ============================================

  const BLOCKED_TAGS = ['HTML', 'BODY', 'HEAD', 'SCRIPT', 'STYLE', 'META', 'LINK',
                        'SVG', 'CANVAS', 'VIDEO', 'AUDIO', 'IFRAME', 'OBJECT', 'EMBED'];

  // Tags that should NOT be scaled independently (they belong to parent containers)
  const CHILD_ELEMENT_TAGS = ['INPUT', 'BUTTON', 'LABEL', 'PROGRESS', 'METER', 'SLIDER',
                               'INPUT-TYPE-RANGE', '.slider', '.progress', '.control', '.btn'];

  // Tags that are good candidates for scaling
  const PREFERRED_TAGS = ['P', 'SPAN', 'A', 'IMG', 'H1', 'H2', 'H3', 'H4', 'H5', 'H6', 
                          'BLOCKQUOTE', 'PRE', 'CODE', 'LI', 'TD', 'TH', 'LABEL', 
                          'FIGCAPTION', 'CITE', 'Q', 'TIME', 'ARTICLE', 'SECTION'];

  const CONTENT_PATTERNS = [
    'chat', 'comment', 'text', 'content', 'message', 'post', 'article', 'card',
    'bubble', 'reply', 'tweet', 'status', 'update', 'note', 'memo', 'entry',
    'description', 'caption', 'summary', 'excerpt', 'snippet', 'quote', 'review',
    'bio', 'about', 'profile', 'name', 'title', 'heading', 'paragraph', 'body'
  ];

  const LAYOUT_PATTERNS = [
    'navbar', 'menu', 'toolbar', 'sidebar', 'footer', 'header-fixed',
    'modal', 'dialog', 'popup', 'tooltip', 'dropdown', 'select',
    'scrollbar', 'resize', 'gutter', 'separator', 'divider', 'spacer'
  ];

  // Patterns that indicate a container that should be scaled as a whole
  const CONTAINER_PATTERNS = [
    'player', 'video-player', 'youtube-player', 'video-container',
    'controls', 'control-bar', 'playback', 'timeline', 'progress-bar',
    'seek-bar', 'volume-control', 'player-controls'
  ];

  function hasContentPattern(element) {
    const combined = (element.className || '').toString().toLowerCase() + ' ' + (element.id || '').toLowerCase();
    return CONTENT_PATTERNS.some(pattern => combined.includes(pattern));
  }

  function hasLayoutPattern(element) {
    const combined = (element.className || '').toString().toLowerCase() + ' ' + (element.id || '').toLowerCase();
    return LAYOUT_PATTERNS.some(pattern => combined.includes(pattern));
  }

  function hasContainerPattern(element) {
    const combined = (element.className || '').toString().toLowerCase() + ' ' + (element.id || '').toLowerCase();
    return CONTAINER_PATTERNS.some(pattern => combined.includes(pattern));
  }

  function hasMeaningfulContent(element) {
    const textContent = element.textContent?.trim();
    if (textContent && textContent.length > 5) return true;
    if (element.tagName === 'IMG' || element.querySelector('img')) return true;

    const children = element.children;
    if (children.length > 0 && children.length < 50) {
      for (const child of children) {
        if (hasMeaningfulContent(child)) return true;
      }
    }
    return false;
  }

  function isElementVisible(element) {
    const style = window.getComputedStyle(element);
    if (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0') return false;
    const rect = element.getBoundingClientRect();
    return !(rect.width === 0 && rect.height === 0);
  }

  /**
   * Check if element is a child control that should NOT be scaled independently
   * (e.g., video controls, progress bars, buttons that belong to a player)
   */
  function isChildControlElement(element) {
    const tagName = element.tagName;
    const className = (element.className || '').toString().toLowerCase();
    const id = (element.id || '').toLowerCase();
    const role = element.getAttribute('role') || '';
    
    // Check for control-related tags
    if (['INPUT', 'PROGRESS', 'METER'].includes(tagName)) return true;
    
    // Check for control-related classes/IDs
    const controlIndicators = ['control', 'slider', 'progress', 'seek', 'timeline', 
                               'volume', 'mute', 'play', 'pause', 'fullscreen',
                               'playback', 'duration', 'time-display', 'buffer'];
    
    for (const indicator of controlIndicators) {
      if (className.includes(indicator) || id.includes(indicator)) return true;
    }
    
    // Check for button roles that are part of controls
    if (role === 'slider' || role === 'progressbar') return true;
    
    // Check if element is inside a video player container
    const playerParent = element.closest('[class*="player"], [id*="player"], video, [class*="controls"], [id*="controls"]');
    if (playerParent && element !== playerParent) {
      // This is a child of a player/controls container - don't scale independently
      return true;
    }
    
    return false;
  }

  /**
   * Find the logical container for an element
   * For video players, this would be the player container
   * For chat, this would be the chat container
   */
  function findLogicalContainer(element) {
    // Check if element is inside a video player
    const playerContainer = element.closest(
      '[class*="player"], [id*="player"], ' +
      '[class*="video-container"], [id*="video-container"], ' +
      'video, [class*="controls"], [id*="controls"]'
    );
    
    if (playerContainer) {
      return playerContainer;
    }
    
    // Check for other common containers
    const contentContainer = element.closest(
      '[class*="chat"], [id*="chat"], ' +
      '[class*="comment"], [id*="comment"], ' +
      '[class*="message"], [id*="message"], ' +
      'article, section'
    );
    
    if (contentContainer) {
      return contentContainer;
    }
    
    return null;
  }

  function getScaleScore(element) {
    let score = 0;

    // Preferred tags get high score
    if (PREFERRED_TAGS.includes(element.tagName)) score += 100;

    // Content patterns boost score
    if (hasContentPattern(element)) score += 80;

    // Layout patterns reduce score heavily
    if (hasLayoutPattern(element)) score -= 100;

    // Has meaningful content
    if (hasMeaningfulContent(element)) score += 30;

    // Penalize elements that are too large (container-sized)
    const rect = element.getBoundingClientRect();
    const area = rect.width * rect.height;
    const viewportArea = window.innerWidth * window.innerHeight;

    // Strong penalty for elements covering more than 25% of viewport
    if (area > viewportArea * 0.25) score -= 200;
    // Moderate penalty for elements covering 10-25% of viewport
    else if (area > viewportArea * 0.10) score -= 100;
    // Bonus for reasonable-sized elements (1-10% of viewport)
    else if (area >= viewportArea * 0.01 && area <= viewportArea * 0.10) score += 20;

    // Prefer elements with ARIA roles indicating content
    const role = element.getAttribute('role');
    if (role && ['article', 'document', 'region', 'listitem'].includes(role)) score += 40;

    // Prefer elements with data attributes indicating content
    if (element.hasAttribute('data-content') || element.hasAttribute('data-text')) score += 30;

    // Bonus for elements with direct text content (not just nested containers)
    const directText = element.textContent?.trim();
    if (directText && directText.length > 10 && directText.length < 500) score += 25;

    // Penalize elements with too many children (likely a container)
    if (element.children.length > 10) score -= 50;
    if (element.children.length > 20) score -= 100;

    return score;
  }

  function getScaleableElement(target) {
    if (BLOCKED_TAGS.includes(target.tagName)) return null;

    // Don't scale child control elements (video controls, progress bars, etc.)
    if (isChildControlElement(target)) {
      // Instead, try to find the logical container
      const container = findLogicalContainer(target);
      if (container && container !== target) {
        // Return the container instead of the control
        return isElementVisible(container) ? container : null;
      }
      return null;
    }

    const candidates = [];
    let element = target;

    while (element && element !== document.body && element !== document.documentElement) {
      // Skip child control elements in the traversal
      if (isChildControlElement(element)) {
        element = element.parentElement;
        continue;
      }
      
      if (!BLOCKED_TAGS.includes(element.tagName) && isElementVisible(element)) {
        const score = getScaleScore(element);
        // Only consider elements with positive score
        if (score > 0) {
          candidates.push({ element, score, depth: candidates.length });
        }
      }
      element = element.parentElement;
    }

    if (candidates.length === 0) return null;

    // Sort by score (highest first), then by depth (deepest first for ties)
    candidates.sort((a, b) => {
      if (b.score !== a.score) return b.score - a.score;
      return b.depth - a.depth; // Prefer deeper (more specific) elements
    });

    return candidates[0].element;
  }

  // ============================================
  // Hover Scale - With Visual Highlight
  // ============================================

  let scaledElement = null;
  let scaleTimer = null;
  let highlightTimer = null;

  function createHighlight() {
    if (highlightEl) return highlightEl;
    
    highlightEl = document.createElement('div');
    highlightEl.className = 'extent-scale-highlight';
    document.body.appendChild(highlightEl);
    return highlightEl;
  }

  function updateHighlight(element) {
    const highlight = createHighlight();
    const rect = element.getBoundingClientRect();
    
    highlight.style.left = (rect.left - 4) + 'px';
    highlight.style.top = (rect.top - 4) + 'px';
    highlight.style.width = (rect.width + 8) + 'px';
    highlight.style.height = (rect.height + 8) + 'px';
    highlight.classList.add('active');
  }

  function hideHighlight() {
    if (highlightEl) {
      highlightEl.classList.remove('active');
    }
  }

  function applyScaleTransform(element) {
    if (!element) return;

    // Cache the element for future reference
    cachedElements.set(element, true);

    // Store original styles for restoration
    element.dataset.extentOriginalTransform = element.style.transform || '';
    element.dataset.extentOriginalZIndex = element.style.zIndex || '';
    element.dataset.extentOriginalPosition = element.style.position || '';
    element.dataset.extentOriginalDisplay = element.style.display || '';
    element.dataset.extentOriginalOverflow = element.style.overflow || '';
    element.dataset.extentOriginalWidth = element.style.width || '';
    element.dataset.extentOriginalHeight = element.style.height || '';
    element.dataset.extentScaled = 'true';

    // Handle inline elements - must be block/inline-block for transform
    const computedStyle = window.getComputedStyle(element);
    if (computedStyle.display === 'inline') {
      element.dataset.extentNeedsDisplayFix = 'true';
      element.style.display = 'inline-block';
    }

    // Scale transform - enlarges the element from its center and breaks out of borders
    element.style.transformOrigin = 'center center';
    element.style.transform = `scale(${SCALE_FACTOR})`;
    element.style.zIndex = '9999';
    element.style.position = 'fixed';
    element.style.transition = `transform ${TRANSITION_SPEED}s ease`;
    element.style.overflow = 'visible';
    element.style.boxShadow = '0 10px 40px rgba(0,0,0,0.4)';

    // Position the scaled element at the center of the viewport
    const rect = element.getBoundingClientRect();
    element.style.left = `${window.innerWidth / 2 - rect.width / 2}px`;
    element.style.top = `${window.innerHeight / 2 - rect.height / 2}px`;

    // Ensure the element can expand without being clipped by parents
    let parent = element.parentElement;
    let parentChain = [];
    while (parent && parent !== document.body) {
      const parentStyle = window.getComputedStyle(parent);
      if (parentStyle.overflow === 'hidden' || parentStyle.overflow === 'auto' || parentStyle.overflow === 'scroll') {
        parent.dataset.extentOriginalOverflow = parent.style.overflow || '';
        parent.style.overflow = 'visible';
        parentChain.push(parent);
      }
      parent = parent.parentElement;
    }
    element.dataset.extentParentChain = JSON.stringify(parentChain.map(p => p.tagName));
  }

  function removeScaleTransform(element) {
    if (!element) return;

    // Restore original styles
    element.style.transform = element.dataset.extentOriginalTransform || '';
    element.style.transformOrigin = '';
    element.style.zIndex = element.dataset.extentOriginalZIndex || '';
    element.style.position = element.dataset.extentOriginalPosition || '';
    element.style.display = element.dataset.extentOriginalDisplay || '';
    element.style.transition = '';
    element.style.overflow = element.dataset.extentOriginalOverflow || '';
    element.style.width = element.dataset.extentOriginalWidth || '';
    element.style.height = element.dataset.extentOriginalHeight || '';
    delete element.dataset.extentScaled;

    if (element.dataset.extentNeedsDisplayFix === 'true') {
      element.style.display = '';
      delete element.dataset.extentNeedsDisplayFix;
    }

    // Restore parent overflow styles
    try {
      const parentChain = JSON.parse(element.dataset.extentParentChain || '[]');
      parentChain.forEach(tagName => {
        const parent = element.closest(tagName);
        if (parent && parent.dataset.hasOwnProperty('extentOriginalOverflow')) {
          parent.style.overflow = parent.dataset.extentOriginalOverflow || '';
          delete parent.dataset.extentOriginalOverflow;
        }
      });
    } catch (e) {
      // Ignore parsing errors
    }
    delete element.dataset.extentParentChain;

    // Clean up data attributes
    delete element.dataset.extentOriginalTransform;
    delete element.dataset.extentOriginalZIndex;
    delete element.dataset.extentOriginalPosition;
    delete element.dataset.extentOriginalDisplay;
    delete element.dataset.extentOriginalOverflow;
    delete element.dataset.extentOriginalWidth;
    delete element.dataset.extentOriginalHeight;
  }

  function scaleElement(element) {
    if (!hoverScaleEnabled || !element) return;
    if (scaledElement === element) return;

    if (scaledElement) removeScaleTransform(scaledElement);

    scaledElement = element;
    applyScaleTransform(element);
    updateHighlight(element);
  }

  function unscaleElement() {
    if (scaleTimer) {
      clearTimeout(scaleTimer);
      scaleTimer = null;
    }
    if (scaledElement) {
      removeScaleTransform(scaledElement);
      scaledElement = null;
    }
    hideHighlight();
  }

  // Debounced mouse event handlers
  let debounceTimer = null;
  const DEBOUNCE_DELAY = 50;

  function debounceMouseEvent(e, handler) {
    if (debounceTimer) clearTimeout(debounceTimer);
    debounceTimer = setTimeout(() => handler(e), DEBOUNCE_DELAY);
  }

  document.addEventListener('mouseover', (e) => {
    if (!hoverScaleEnabled) return;
    
    // Skip if over popout button
    if (e.target.classList.contains('extent-popout-btn')) {
      isOverPopoutButton = true;
      return;
    }

    debounceMouseEvent(e, (event) => {
      if (scaleTimer) clearTimeout(scaleTimer);
      if (highlightTimer) clearTimeout(highlightTimer);

      const el = getScaleableElement(event.target);
      if (el && el !== scaledElement) {
        unscaleElement();
        // Show highlight first, then scale after short delay
        updateHighlight(el);
        scaleTimer = setTimeout(() => scaleElement(el), 100);
      } else if (el) {
        // Just update highlight position if already scaled
        updateHighlight(el);
      }
    });
  });

  document.addEventListener('mouseout', (e) => {
    if (!hoverScaleEnabled) return;
    
    // Skip if moving to/from popout button
    if (e.target.classList.contains('extent-popout-btn')) {
      isOverPopoutButton = false;
      return;
    }

    debounceMouseEvent(e, (event) => {
      if (scaleTimer) clearTimeout(scaleTimer);

      const el = getScaleableElement(event.target);
      if (el === scaledElement) {
        scaleTimer = setTimeout(unscaleElement, 100);
      } else if (!el) {
        hideHighlight();
      }
    });
  });

  window.addEventListener('mouseleave', () => {
    if (scaleTimer) clearTimeout(scaleTimer);
    unscaleElement();
  });

  document.addEventListener('visibilitychange', () => {
    if (document.hidden) {
      if (scaleTimer) clearTimeout(scaleTimer);
      unscaleElement();
    }
  });

  // ============================================
  // Popout Frame - Fixed UX
  // ============================================

  let popoutButton = null;
  let popoutHideTimeout = null;
  let currentPopoutElement = null;
  let popoutObserver = null;
  let popoutContainer = null;
  let popoutButtonContainer = null;
  let popoutButtonVisible = false;

  function createPopoutButton(targetElement, containerElement) {
    const button = document.createElement('button');
    button.className = 'extent-popout-btn';
    button.innerHTML = '⤢';
    button.title = 'Pop out this section';
    button.setAttribute('aria-label', 'Pop out this section');
    button.setAttribute('role', 'button');

    // Prevent event bubbling that causes flicker
    button.addEventListener('mouseenter', (e) => {
      e.stopPropagation();
      e.preventDefault();
      isOverPopoutButton = true;
      if (popoutHideTimeout) {
        clearTimeout(popoutHideTimeout);
        popoutHideTimeout = null;
      }
    }, true);

    button.addEventListener('mouseleave', (e) => {
      e.stopPropagation();
      e.preventDefault();
      isOverPopoutButton = false;
      popoutHideTimeout = setTimeout(() => {
        hidePopoutButton();
      }, 400);
    }, true);

    button.addEventListener('mouseover', (e) => {
      e.stopPropagation();
      e.preventDefault();
    }, true);

    button.addEventListener('mouseout', (e) => {
      e.stopPropagation();
      e.preventDefault();
    }, true);

    button.addEventListener('click', (e) => {
      e.preventDefault();
      e.stopPropagation();
      if (popoutHideTimeout) {
        clearTimeout(popoutHideTimeout);
        popoutHideTimeout = null;
      }
      showToast('⤢ Opening popout...', 'info');
      openPopoutWindow(containerElement);
    });

    return button;
  }

  function showPopoutButton(element, container) {
    if (!popoutEnabled || !element) return;
    if (currentPopoutElement === element && popoutButtonVisible) return;

    hidePopoutButton();

    if (popoutHideTimeout) {
      clearTimeout(popoutHideTimeout);
      popoutHideTimeout = null;
    }

    // Use the container for proper button positioning
    const positioningContainer = container || element;
    const rect = positioningContainer.getBoundingClientRect();

    // Create a container for the button positioned relative to the chat container
    popoutButtonContainer = document.createElement('div');
    popoutButtonContainer.className = 'extent-popout-container';
    popoutButtonContainer.style.cssText = 'position: fixed; z-index: 10001; pointer-events: none;';
    popoutButtonContainer.style.top = rect.top + 'px';
    popoutButtonContainer.style.left = rect.left + 'px';
    popoutButtonContainer.style.width = rect.width + 'px';
    popoutButtonContainer.style.height = rect.height + 'px';

    popoutButton = createPopoutButton(element, positioningContainer);
    popoutButton.style.pointerEvents = 'auto';
    // Position button at top-right corner inside the container
    popoutButton.style.top = '12px';
    popoutButton.style.right = '12px';

    currentPopoutElement = element;
    popoutContainer = positioningContainer;
    popoutButtonContainer.appendChild(popoutButton);
    document.body.appendChild(popoutButtonContainer);

    popoutButtonVisible = true;

    // Animate button in
    requestAnimationFrame(() => {
      if (popoutButton) {
        popoutButton.classList.add('visible');
      }
    });
  }

  function hidePopoutButton() {
    if (popoutHideTimeout) {
      clearTimeout(popoutHideTimeout);
      popoutHideTimeout = null;
    }
    
    if (!popoutButtonVisible) return;

    if (popoutButtonContainer) {
      if (popoutButton) {
        popoutButton.classList.remove('visible');
      }
      setTimeout(() => {
        if (popoutButtonContainer) {
          popoutButtonContainer.remove();
        }
      }, 200);
      popoutButtonContainer = null;
      popoutButton = null;
      currentPopoutElement = null;
      popoutContainer = null;
      popoutButtonVisible = false;
    }
  }

  // Cleanup popout sync when closing
  function cleanupPopoutSync() {
    if (popoutObserver) {
      popoutObserver.disconnect();
      popoutObserver = null;
    }
    popoutContainer = null;
  }

  // Popout button mouse handlers - attached to document
  document.addEventListener('mouseover', (e) => {
    if (!popoutEnabled) return;
    if (e.target.classList.contains('extent-popout-btn')) return;
    
    const scaleableElement = getScaleableElement(e.target);
    if (scaleableElement) {
      // Find the container for proper button positioning
      const container = findChatContainer(scaleableElement);
      showPopoutButton(scaleableElement, container);
    }
  });

  document.addEventListener('mouseout', (e) => {
    if (!popoutEnabled) return;
    if (e.target.classList.contains('extent-popout-btn')) return;
    
    const scaleableElement = getScaleableElement(e.target);
    if (scaleableElement === currentPopoutElement) {
      popoutHideTimeout = setTimeout(hidePopoutButton, 300);
    }
  });

  function openPopoutWindow(element, container) {
    if (!element) return;

    console.log('eXtenT: Opening popout for', element);

    // Cleanup existing sync
    cleanupPopoutSync();

    // Use provided container or find it
    const chatContainer = container || findChatContainer(element);
    popoutContainer = chatContainer;

    console.log('eXtenT: Found container', chatContainer);

    // Clone everything
    const cloned = chatContainer.cloneNode(true);
    cloned.setAttribute('data-extent-popout', 'true');

    // Wrap the cloned content in a container to ensure it is properly displayed
    const wrapper = document.createElement('div');
    wrapper.style.padding = '10px';
    wrapper.style.backgroundColor = 'white';
    wrapper.style.borderRadius = '5px';
    wrapper.style.boxShadow = '0 0 10px rgba(0,0,0,0.2)';
    wrapper.appendChild(cloned);

    const contentHTML = wrapper.outerHTML;
    console.log('eXtenT: Content HTML length', contentHTML.length);

    // Prevent sending massive content (over 500KB)
    if (contentHTML.length > 500000) {
      console.error('eXtenT: Content too large, aborting popout');
      showToast('⚠️ Content too large for popout', 'info');
      return;
    }

    // Send to background
    chrome.runtime.sendMessage({
      action: 'openPopout',
      html: contentHTML
    }, (response) => {
      console.log('eXtenT: Background response', response);
      if (chrome.runtime.lastError) {
        console.error('eXtenT: Error sending popout request:', chrome.runtime.lastError);
        showToast('⚠️ Failed to open popout', 'info');
      }
    });

    // Setup live sync
    setupPopoutSync(chatContainer);
  }

  function findChatContainer(element) {
    let current = element;
    let foundContainer = null;
    let bestContainer = null;
    let bestScore = 0;

    // Scoring function to find the best container
    function scoreContainer(el) {
      let score = 0;
      const className = (el.className || '').toString().toLowerCase();
      const id = (el.id || '').toLowerCase();
      const dataE2e = (el.getAttribute('data-e2e') || '').toLowerCase();
      const role = el.getAttribute('role') || '';
      const ariaLabel = (el.getAttribute('aria-label') || '').toLowerCase();

      // TikTok specific
      if (dataE2e.includes('chat') || dataE2e.includes('comment')) score += 50;
      if (className.includes('chat')) score += 30;
      if (className.includes('comment')) score += 30;
      if (className.includes('live-')) score += 20;

      // YouTube specific
      if (className.includes('yt-live-chat')) score += 50;
      if (role === 'log') score += 40;

      // Twitch specific
      if (className.includes('chat-list') || className.includes('chat-line')) score += 50;

      // Generic content indicators
      if (ariaLabel.includes('chat') || ariaLabel.includes('comment')) score += 30;
      if (id.includes('chat') || id.includes('comment')) score += 30;

      // Check for scrollable content area (common in chat/comment sections)
      const style = window.getComputedStyle(el);
      if (style.overflowY === 'auto' || style.overflowY === 'scroll') score += 20;

      // Prefer elements with multiple children (likely a container)
      if (el.children.length > 3 && el.children.length < 100) score += 10;

      return score;
    }

    // First pass: look for exact chat container matches
    while (current && current !== document.body) {
      const tagName = current.tagName.toLowerCase();
      const className = (current.className || '').toString().toLowerCase();
      const id = (current.id || '').toLowerCase();
      const dataE2e = (current.getAttribute('data-e2e') || '').toLowerCase();

      // TikTok Live Chat specific selectors
      if (
        dataE2e === 'live-chat-container' ||
        dataE2e === 'chat-message' ||
        dataE2e === 'live-chat-input-container' ||
        className.includes('live-chat') ||
        className.includes('chat-message') ||
        className.includes('chat-container')
      ) {
        foundContainer = current;
        break;
      }

      // YouTube Live Chat specific selectors
      if (
        tagName === 'ytd-live-chat-frame' ||
        tagName === 'yt-live-chat-app' ||
        tagName === 'yt-live-chat-renderer' ||
        id === 'chat' ||
        id === 'chat-messages' ||
        id.includes('live-chat') ||
        className.includes('yt-live-chat') ||
        className.includes('live-chat-renderer') ||
        current.getAttribute('role') === 'log'
      ) {
        foundContainer = current;
        break;
      }

      // Twitch specific selectors
      if (
        className.includes('chat-list') ||
        className.includes('chat-line')
      ) {
        foundContainer = current;
        break;
      }

      // Track best scored container as fallback
      const score = scoreContainer(current);
      if (score > bestScore) {
        bestScore = score;
        bestContainer = current;
      }

      current = current.parentElement;
    }

    if (foundContainer) {
      // Walk up to find the full chat wrapper (includes messages + input)
      let container = foundContainer;
      while (container.parentElement && container !== document.body) {
        const parent = container.parentElement;
        const parentDataE2e = (parent.getAttribute('data-e2e') || '').toLowerCase();
        const parentClass = (parent.className || '').toString().toLowerCase();

        // Check if parent is the full chat wrapper
        if (
          parentDataE2e === 'live-chat-container' ||
          parentClass.includes('live-chat') ||
          parent.querySelector('[data-e2e="live-chat-input-container"]')
        ) {
          container = parent;
        } else {
          break;
        }
      }

      // Verify it's a reasonable size for a chat (not the whole page)
      const rect = container.getBoundingClientRect();
      if (rect.width < 2000 && rect.height < 2000 && rect.width > 100 && rect.height > 200) {
        console.log('eXtenT: Found chat container', container);
        return container;
      }
      console.log('eXtenT: Container too large or small, using fallback');
    }

    // Second choice: use best scored container
    if (bestContainer && bestScore > 0) {
      const rect = bestContainer.getBoundingClientRect();
      if (rect.width > 100 && rect.height > 200 && rect.width < 2000 && rect.height < 2000) {
        console.log('eXtenT: Using best scored container (score:', bestScore + ')', bestContainer);
        return bestContainer;
      }
    }

    // Fallback: find a reasonable parent container
    let fallback = element;
    let depth = 0;
    while (fallback.parentElement && fallback !== document.body && depth < 10) {
      const rect = fallback.getBoundingClientRect();
      // Look for a container that's at least chat-sized
      if (rect.width >= 200 && rect.height >= 300) {
        console.log('eXtenT: Using fallback container at depth', depth, fallback);
        return fallback;
      }
      fallback = fallback.parentElement;
      depth++;
    }

    // Last resort: use the element's parent
    console.log('eXtenT: Using last resort fallback');
    return element.parentElement || element;
  }

  function setupPopoutSync(container) {
    if (popoutObserver) {
      popoutObserver.disconnect();
    }

    let syncTimeout = null;
    const debouncedSync = () => {
      if (syncTimeout) clearTimeout(syncTimeout);
      syncTimeout = setTimeout(() => {
        if (popoutContainer) {
          const cloned = popoutContainer.cloneNode(true);
          chrome.runtime.sendMessage({
            action: 'syncPopoutContent',
            html: cloned.outerHTML
          });
        }
      }, 300);
    };

    popoutObserver = new MutationObserver((mutations) => {
      for (const mutation of mutations) {
        if (mutation.addedNodes.length > 0 || mutation.removedNodes.length > 0) {
          debouncedSync();
          break;
        }
      }
    });

    popoutObserver.observe(container, {
      childList: true,
      subtree: true
    });
  }

  // ============================================
  // No-Video (Block video, keep audio) - With Indicator
  // ============================================

  let noVideoIndicator = null;
  let noVideoIndicatorTimeout = null;

  function createNoVideoIndicator() {
    if (noVideoIndicator) return noVideoIndicator;

    noVideoIndicator = document.createElement('div');
    noVideoIndicator.className = 'extent-no-video-indicator';
    noVideoIndicator.innerHTML = '<span>No-Video Mode Active</span>';
    noVideoIndicator.title = 'Videos are blocked, audio is still playing';
    document.body.appendChild(noVideoIndicator);
    return noVideoIndicator;
  }

  function showNoVideoIndicator() {
    const indicator = createNoVideoIndicator();
    indicator.classList.add('visible');
    
    // Fade out after 5 seconds but keep small indicator
    if (noVideoIndicatorTimeout) clearTimeout(noVideoIndicatorTimeout);
    noVideoIndicatorTimeout = setTimeout(() => {
      indicator.classList.add('fading');
    }, 5000);
  }

  function hideNoVideoIndicator() {
    if (noVideoIndicator) {
      noVideoIndicator.classList.remove('visible', 'fading');
    }
    if (noVideoIndicatorTimeout) clearTimeout(noVideoIndicatorTimeout);
  }

  function applyNoVideo() {
    // Hide video elements
    document.querySelectorAll('video').forEach(video => {
      if (!video.dataset.extentNoVideo) {
        video.dataset.originalDisplay = video.style.display || '';
        video.style.display = 'none';
        video.dataset.extentNoVideo = 'true';
      }
    });

    // Hide elements with video-related classes or IDs
    document.querySelectorAll('[class*="video"], [id*="video"], .player, .video-player, .youtube-player, .tiktok-video').forEach(el => {
      if (!el.dataset.extentNoVideo) {
        el.dataset.originalDisplay = el.style.display || '';
        el.style.display = 'none';
        el.dataset.extentNoVideo = 'true';
      }
    });

    // Hide iframe elements that might contain videos
    document.querySelectorAll('iframe[src*="youtube.com"], iframe[src*="vimeo.com"], iframe[src*="tiktok.com"]').forEach(iframe => {
      if (!iframe.dataset.extentNoVideo) {
        iframe.dataset.originalDisplay = iframe.style.display || '';
        iframe.style.display = 'none';
        iframe.dataset.extentNoVideo = 'true';
      }
    });

    // Show indicator
    showNoVideoIndicator();

    // Observe for dynamically added video elements
    const observer = new MutationObserver((mutations) => {
      mutations.forEach((mutation) => {
        mutation.addedNodes.forEach((node) => {
          if (node.nodeType === 1) {
            if (node.tagName === 'VIDEO') {
              node.dataset.originalDisplay = node.style.display || '';
              node.style.display = 'none';
              node.dataset.extentNoVideo = 'true';
            }
            if (node.querySelectorAll) {
              node.querySelectorAll('video').forEach(video => {
                video.dataset.originalDisplay = video.style.display || '';
                video.style.display = 'none';
                video.dataset.extentNoVideo = 'true';
              });
            }
          }
        });
      });
    });

    observer.observe(document.body, { childList: true, subtree: true });
    window.extentVideoObserver = observer;
  }

  function removeNoVideo() {
    document.querySelectorAll('[data-extent-no-video="true"]').forEach(el => {
      el.style.display = el.dataset.originalDisplay || '';
      delete el.dataset.originalDisplay;
      delete el.dataset.extentNoVideo;
    });

    if (window.extentVideoObserver) {
      window.extentVideoObserver.disconnect();
      delete window.extentVideoObserver;
    }

    hideNoVideoIndicator();
  }

  if (noVideoEnabled) {
    if (document.readyState === 'loading') {
      document.addEventListener('DOMContentLoaded', applyNoVideo);
    } else {
      applyNoVideo();
    }
  }

  // ============================================
  // Toast Notifications
  // ============================================

  let toastTimeout = null;

  function showToast(message, type = 'info') {
    // Remove existing toast if any
    const existingToast = document.querySelector('.extent-toast');
    if (existingToast) {
      existingToast.remove();
    }

    const toast = document.createElement('div');
    toast.className = `extent-toast ${type}`;
    toast.innerHTML = `
      <span class="extent-toast-icon">${type === 'success' ? '✓' : 'ℹ'}</span>
      <span>${message}</span>
    `;
    document.body.appendChild(toast);

    // Animate in
    requestAnimationFrame(() => {
      toast.classList.add('visible');
    });

    // Auto remove
    if (toastTimeout) clearTimeout(toastTimeout);
    toastTimeout = setTimeout(() => {
      toast.classList.remove('visible');
      setTimeout(() => toast.remove(), 300);
    }, 2500);
  }

  // ============================================
  // Message Listener
  // ============================================

  chrome.runtime.onMessage.addListener((request, sender, sendResponse) => {
    if (request.action === 'toggleHoverScale') {
      hoverScaleEnabled = request.enabled;
      if (!hoverScaleEnabled) {
        unscaleElement();
      }
      showToast(hoverScaleEnabled ? 'Hover Scale enabled' : 'Hover Scale disabled', 'info');
    } else if (request.action === 'togglePopout') {
      popoutEnabled = request.enabled;
      if (!popoutEnabled) {
        hidePopoutButton();
      }
      showToast(popoutEnabled ? 'Popout Frame enabled' : 'Popout Frame disabled', 'info');
    } else if (request.action === 'toggleNoVideo') {
      noVideoEnabled = request.enabled;
      noVideoEnabled ? applyNoVideo() : removeNoVideo();
      showToast(noVideoEnabled ? 'No-Video mode enabled' : 'No-Video mode disabled', 'info');
    } else if (request.action === 'updateScaleFactor') {
      SCALE_FACTOR = request.scaleFactor;
      showToast(`Scale factor: ${SCALE_FACTOR.toFixed(1)}x`, 'info');
    } else if (request.action === 'getSettings') {
      sendResponse({ hoverScaleEnabled, popoutEnabled, noVideoEnabled, scaleFactor: SCALE_FACTOR });
      return true;
    }
    return true;
  });

  // Keyboard shortcuts - Using Alt+Shift to avoid browser conflicts
  document.addEventListener('keydown', (e) => {
    if (e.altKey && e.shiftKey && e.key === '1') {
      hoverScaleEnabled = !hoverScaleEnabled;
      chrome.storage.local.set({ hoverScaleEnabled });
      showToast(hoverScaleEnabled ? '🔍 Hover Scale enabled' : '🔍 Hover Scale disabled', 'info');
    } else if (e.altKey && e.shiftKey && e.key === '2') {
      popoutEnabled = !popoutEnabled;
      chrome.storage.local.set({ popoutEnabled });
      showToast(popoutEnabled ? '⤢ Popout enabled' : '⤢ Popout disabled', 'info');
    } else if (e.altKey && e.shiftKey && e.key === '3') {
      noVideoEnabled = !noVideoEnabled;
      chrome.storage.local.set({ noVideoEnabled });
      noVideoEnabled ? applyNoVideo() : removeNoVideo();
      showToast(noVideoEnabled ? '🚫📹 No-Video enabled' : '🚫📹 No-Video disabled', 'info');
    } else if (e.key === 'Escape') {
      // Escape key to close popout or cancel scale
      if (scaledElement) {
        unscaleElement();
      }
    }
  });

  console.log('🚀 eXtenT extension loaded - Enhance your browsing experience!');
})();
