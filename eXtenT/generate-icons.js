// Simple icon generator using canvas (requires: npm install canvas)
// If you don't have canvas installed, use generate-icons.html instead

const fs = require('fs');
const path = require('path');

// Check if canvas is available
let Canvas;
try {
  Canvas = require('canvas');
} catch (e) {
  console.log('Canvas module not installed.');
  console.log('Please use generate-icons.html instead, or run: npm install canvas');
  process.exit(1);
}

const { createCanvas } = Canvas;

function drawIcon(size) {
  const canvas = createCanvas(size, size);
  const ctx = canvas.getContext('2d');
  
  const cx = size / 2;
  const cy = size / 2;
  const scale = size / 128;
  
  // Gradient background
  const gradient = ctx.createLinearGradient(0, 0, size, size);
  gradient.addColorStop(0, '#667eea');
  gradient.addColorStop(1, '#764ba2');
  
  // Circle background
  ctx.beginPath();
  ctx.arc(cx, cy, size * 0.47, 0, Math.PI * 2);
  ctx.fillStyle = gradient;
  ctx.fill();
  
  ctx.strokeStyle = 'white';
  ctx.lineWidth = 6 * scale;
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';
  
  // Magnifying glass circle
  ctx.beginPath();
  ctx.arc(cx - 10 * scale, cy - 10 * scale, 25 * scale, 0, Math.PI * 2);
  ctx.stroke();
  
  // Handle
  ctx.beginPath();
  ctx.moveTo(cx + 8 * scale, cy + 8 * scale);
  ctx.lineTo(cx + 35 * scale, cy + 35 * scale);
  ctx.stroke();
  
  // Plus sign
  ctx.lineWidth = 5 * scale;
  ctx.beginPath();
  ctx.moveTo(cx + 45 * scale, cy - 5 * scale);
  ctx.lineTo(cx + 45 * scale, cy + 25 * scale);
  ctx.stroke();
  
  ctx.beginPath();
  ctx.moveTo(cx + 30 * scale, cy + 10 * scale);
  ctx.lineTo(cx + 60 * scale, cy + 10 * scale);
  ctx.stroke();
  
  // Corner arrows
  ctx.lineWidth = 4 * scale;
  // Top-right corner
  ctx.beginPath();
  ctx.moveTo(cx + 31 * scale, cy - 31 * scale);
  ctx.lineTo(cx + 31 * scale, cy - 44 * scale);
  ctx.lineTo(cx + 18 * scale, cy - 44 * scale);
  ctx.stroke();
  
  // Bottom-left corner
  ctx.beginPath();
  ctx.moveTo(cx - 31 * scale, cy + 31 * scale);
  ctx.lineTo(cx - 31 * scale, cy + 44 * scale);
  ctx.lineTo(cx - 18 * scale, cy + 44 * scale);
  ctx.stroke();
  
  return canvas;
}

// Generate icons
const sizes = [16, 48, 128];
const iconsDir = path.join(__dirname, 'icons');

// Ensure icons directory exists
if (!fs.existsSync(iconsDir)) {
  fs.mkdirSync(iconsDir, { recursive: true });
}

sizes.forEach(size => {
  const canvas = drawIcon(size);
  const buffer = canvas.toBuffer('image/png');
  const filePath = path.join(iconsDir, `icon${size}.png`);
  fs.writeFileSync(filePath, buffer);
  console.log(`Generated: ${filePath}`);
});

console.log('\n✓ All icons generated successfully!');
