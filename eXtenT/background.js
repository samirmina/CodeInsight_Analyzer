// eXtenT Background Service Worker
(function() {
  'use strict';

  let popoutWindowId = null;
  let popoutTabId = null;
  let pendingContent = null;

  // Initialize default settings on install
  chrome.runtime.onInstalled.addListener((details) => {
    if (details.reason === 'install') {
      chrome.storage.local.set({
        hoverScaleEnabled: true,
        popoutEnabled: true,
        noVideoEnabled: false,
        scaleFactor: 2,
        transitionSpeed: 0.2
      });
    }
  });

  // Create context menu for quick popout
  chrome.runtime.onInstalled.addListener(() => {
    chrome.contextMenus.create({
      id: 'extent-popout',
      title: 'Pop out with eXtenT',
      contexts: ['selection', 'image', 'link']
    });
  });

  // Handle context menu clicks
  chrome.contextMenus.onClicked.addListener((info, tab) => {
    if (info.menuItemId === 'extent-popout') {
      chrome.tabs.sendMessage(tab.id, {
        action: 'triggerPopout',
        selection: info.selectionText
      });
    }
  });

  // Listen for window close to cleanup
  chrome.windows.onRemoved.addListener((windowId) => {
    if (windowId === popoutWindowId) {
      popoutWindowId = null;
      popoutTabId = null;
      pendingContent = null;
      console.log('eXtenT: Popout window cleanup completed');
    }
  });

  // Listen for tab close to cleanup
  chrome.tabs.onRemoved.addListener((tabId) => {
    if (tabId === popoutTabId) {
      popoutWindowId = null;
      popoutTabId = null;
      pendingContent = null;
      console.log('eXtenT: Popout tab cleanup completed');
    }
  });

  // Handle messages from content scripts
  chrome.runtime.onMessage.addListener((request, sender, sendResponse) => {
    try {
      if (request.action === 'getSettings') {
        chrome.storage.local.get([
          'hoverScaleEnabled',
          'popoutEnabled',
          'noVideoEnabled',
          'scaleFactor',
          'transitionSpeed'
        ], (result) => {
          if (chrome.runtime.lastError) {
            console.error('eXtenT: Error retrieving settings', chrome.runtime.lastError);
            sendResponse({ error: 'Failed to retrieve settings' });
          } else {
            sendResponse(result);
          }
        });
        return true;
      }

      // Handle popout request from content script
      if (request.action === 'openPopout' && request.html) {
        console.log('eXtenT Background: Received popout request, HTML length:', request.html.length);

        // Store content for later
        pendingContent = request.html;

        const popoutUrl = chrome.runtime.getURL('popout.html');

        // Close existing popout if any
        if (popoutWindowId) {
          try {
            chrome.windows.remove(popoutWindowId);
          } catch (error) {
            console.error('eXtenT: Error closing existing popout window', error);
          }
          popoutWindowId = null;
          popoutTabId = null;
        }

        // Create new popout window
        chrome.windows.create({
          url: popoutUrl,
          type: 'popup',
          width: 650,
          height: 500,
          left: window.screen.width - 700,
          top: 100
        }, (newWindow) => {
          if (chrome.runtime.lastError) {
            console.error('eXtenT: Error creating popout window', chrome.runtime.lastError);
            sendResponse({ success: false, error: chrome.runtime.lastError.message });
            return;
          }

          console.log('eXtenT Background: Popout window created', newWindow?.id);

          if (newWindow && newWindow.tabs && newWindow.tabs[0]) {
            const tabId = newWindow.tabs[0].id;
            popoutWindowId = newWindow.id;
            popoutTabId = tabId;

            // Wait for tab to load then send content
            const sendContent = () => {
              console.log('eXtenT: Sending content to popout tab', tabId);
              
              chrome.tabs.sendMessage(tabId, {
                action: 'popoutContent',
                html: pendingContent
              }, (response) => {
                if (chrome.runtime.lastError) {
                  console.error('eXtenT: Failed to send content, retrying...', chrome.runtime.lastError);
                  // Retry once after short delay
                  setTimeout(() => {
                    chrome.tabs.sendMessage(tabId, {
                      action: 'popoutContent',
                      html: pendingContent
                    }, (retryResponse) => {
                      if (chrome.runtime.lastError) {
                        console.error('eXtenT: Failed to send content after retry');
                        sendResponse({ success: false, error: 'Failed to send content to popout' });
                      } else {
                        console.log('eXtenT: Popout content sent successfully on retry');
                        sendResponse({ success: true });
                      }
                    });
                  }, 300);
                } else {
                  console.log('eXtenT: Popout content sent successfully');
                  sendResponse({ success: true });
                }
              });
            };

            // Wait for tab to be ready
            setTimeout(sendContent, 200);
          } else {
            console.error('eXtenT: Popout window or tab not found');
            sendResponse({ success: false, error: 'Popout window or tab not found' });
          }
        });

        return true; // Keep message channel open for async response
      }

      // Handle sync request from content script
      if (request.action === 'syncPopoutContent' && popoutTabId && request.html) {
        chrome.tabs.sendMessage(popoutTabId, {
          action: 'syncContent',
          html: request.html
        }, (response) => {
          if (chrome.runtime.lastError) {
            console.error('eXtenT: Error syncing popout content', chrome.runtime.lastError);
          }
        });
      }
    } catch (error) {
      console.error('eXtenT: Error handling message', error);
    }
  });

  console.log('eXtenT background service worker loaded');
})();
