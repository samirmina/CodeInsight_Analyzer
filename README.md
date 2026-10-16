# CodeInsight Analyzer

Intelligent Codebase Understanding Platform - Automated code analysis with quality metrics, dependency visualization, and AI-powered explanations.

## Quick Start

### Prerequisites
- JDK 21 or higher
- Node.js 18+ (for frontend)
- Gradle 8.0+ (included)

### Setup

1. **Set JAVA_HOME environment variable** to your JDK 21 installation

2. **Build the project:**
   ```bash
   ./gradlew build
   ```

3. **Start the backend:**
   ```bash
   ./gradlew :modules:api:run
   ```
   Or use the batch file: `start-backend.bat`
   
   Backend will run on: **http://localhost:8082**

4. **Start the frontend (in a new terminal):**
   ```bash
   cd frontend
   npm run dev
   ```
   Or use the batch file: `start-frontend.bat`
   
   Frontend will run on: **http://localhost:5173** (Vite default)

5. **Open browser:** http://localhost:5173

## Project Structure

```
CodeInsight_Analyzer/
├── modules/           # Core application modules
│   ├── core/         # Core analysis functionality
│   ├── model/        # Data models
│   ├── rules/        # Analysis rules engine
│   ├── api/          # REST API (Ktor)
│   ├── storage/      # Data persistence
│   └── ai/           # AI integration
├── shared/           # Shared utilities
├── frontend/         # React frontend
├── tests/            # Test suite
└── docs/            # Documentation
```

## Configuration

Edit `modules/api/src/main/resources/application.conf` to customize:
- Server port (default: 8082)
- Analysis settings
- Storage options
- AI/LLM integration

## API Endpoints

- `GET /health` - Health check
- `GET /api/v1/info` - API information
- `POST /api/v1/analysis/start` - Start analysis
- `GET /api/v1/analysis/status/{id}` - Get analysis status
- `GET /api/v1/analysis/results/{id}` - Get analysis results

## Documentation

- [Quick Start Guide](QUICKSTART.md)
- [Setup Node.js](SETUP_NODEJS.md)

## License

MIT License
