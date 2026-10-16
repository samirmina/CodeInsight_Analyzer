# CodeInsight Analyzer - Frontend

React + Vite frontend for the CodeInsight Analyzer API.

## Features

- 🏠 **Home Page**: Displays API information and health status
- 🔍 **Analysis Page**: Start new codebase analysis with project path
- 📊 **Results Page**: View analysis results with:
  - Summary statistics
  - Findings list with severity levels
  - Interactive dependency graph (React Flow)

## Tech Stack

- **React 18** - UI framework
- **Vite** - Build tool and dev server
- **React Router DOM** - Client-side routing
- **Axios** - HTTP client for API calls
- **React Flow** - Graph visualization

## Getting Started

### Prerequisites

- Node.js 18+ 
- npm or yarn

### Installation

```bash
cd frontend
npm install
```

### Development

Start the development server:

```bash
npm run dev
```

The app will be available at `http://localhost:3000`

The dev server is configured to proxy `/api` requests to the backend at `http://localhost:8081`

### Build

```bash
npm run build
```

### Preview Production Build

```bash
npm run preview
```

## Project Structure

```
frontend/
├── src/
│   ├── components/
│   │   ├── Home.jsx          # Landing page
│   │   ├── Home.css
│   │   ├── Analysis.jsx      # Analysis form page
│   │   ├── Analysis.css
│   │   ├── Results.jsx       # Results display page
│   │   ├── Results.css
│   │   ├── GraphViewer.jsx   # Dependency graph component
│   │   └── GraphViewer.css
│   ├── services/
│   │   └── api.js            # API integration
│   ├── App.jsx               # Main app component
│   ├── App.css
│   ├── main.jsx              # Entry point
│   └── index.css             # Global styles
├── index.html
├── package.json
└── vite.config.js
```

## API Integration

The frontend connects to the backend API at `/api/v1`. Available endpoints:

- `GET /api/v1/info` - Get API information
- `GET /api/v1/health` - Health check
- `POST /api/v1/analysis/start` - Start new analysis
- `GET /api/v1/analysis/status/:id` - Get analysis status
- `GET /api/v1/analysis/results/:id` - Get analysis results

## Features

### Home Page
- Displays API status (healthy/unhealthy)
- Shows feature cards
- API information display
- Call-to-action button to start analysis

### Analysis Page
- Form to input project path and name
- Real-time status polling
- Automatic navigation to results on completion
- Error handling and display

### Results Page
- Tabbed interface:
  - **Summary**: Statistics and issue counts
  - **Findings**: Detailed list of code issues
  - **Graph**: Interactive dependency visualization
- Color-coded severity levels
- Node details panel for graph

### Graph Viewer
- Interactive node-edge diagram
- Zoom and pan controls
- Mini-map for navigation
- Node type color coding:
  - 🔵 Controller
  - 🟢 Service
  - 🟡 Repository
  - 🔴 Database
- Click nodes to see details
