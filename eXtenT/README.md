# eXtenT - Microsoft Edge Extension

Enhance your browsing experience with three powerful features.

## Features

### 1. 🔍 Hover Scale
Scale any element to 2x its size when you hover over it. Perfect for reading small text or examining details without zooming the entire page.

### 2. ⤢ Popout Frame
Extract any content section (chat, comments, text areas) into a movable popout window. The popout window:
- Can be moved anywhere on your screen
- Works independently from the browser tab
- Has a stay-on-top toggle
- Can be resized

### 3. 🚫📹 No-Video Mode
Block video content while keeping audio only. Useful for:
- YouTube (listen to music/podcasts without video)
- TikTok (audio only mode)
- Saving bandwidth
- Reducing distractions

## Installation

### Step 1: Generate Icons
1. Open `generate-icons.html` in your browser
2. Click "Generate & Download Icons"
3. Move the downloaded `icon16.png`, `icon48.png`, `icon128.png` files to the `icons/` folder

### Step 2: Load in Microsoft Edge
1. Open Microsoft Edge
2. Navigate to `edge://extensions/`
3. Enable **Developer mode** (toggle on the left sidebar)
4. Click **Load unpacked**
5. Select the `eXtenT` folder
6. The extension is now installed!

## Usage

### Popup Controls
Click the eXtenT icon in your toolbar to:
- Toggle Hover Scale on/off
- Toggle Popout Frame on/off
- Toggle No-Video mode on/off
- Access Settings

### Settings Page
Right-click the extension icon → **Options** or click the ⚙️ Settings button in the popup to:
- Adjust scale factor (1.5x - 3x)
- Adjust transition speed
- Reset to defaults
- Clear all data

## Keyboard Shortcuts
- **Escape** - Close popout window

## Files Structure
```
eXtenT/
├── manifest.json       # Extension configuration
├── background.js       # Service worker
├── content.js          # Content script (features)
├── content.css         # Content styles
├── popup.html          # Popup UI
├── popup.js            # Popup logic
├── options.html        # Settings page
├── options.js          # Settings logic
├── popout.html         # Popout window
├── generate-icons.html # Icon generator
├── icons/
│   ├── icon.svg        # Source SVG
│   ├── icon16.png      # Generated
│   ├── icon48.png      # Generated
│   └── icon128.png     # Generated
└── README.md           # This file
```

## Troubleshooting

### Extension not working?
1. Refresh the page after installing
2. Check `edge://extensions/` to ensure it's enabled
3. Check the browser console for errors

### Popout window not appearing?
1. Ensure popups are not blocked for the site
2. Check that Popout Frame is enabled in settings

### No-Video not blocking videos?
1. Enable No-Video mode in the popup
2. Refresh the page after enabling
3. Note: Some sites may use different video players

## Privacy
This extension:
- Does not collect any personal data
- Does not track browsing history
- Stores settings locally only
- Works entirely on your device

## Version
1.0.0
