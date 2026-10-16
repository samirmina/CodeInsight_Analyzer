import { BrowserRouter as Router, Routes, Route, Link } from 'react-router-dom';
import Home from './components/Home';
import Analysis from './components/Analysis';
import Results from './components/Results';
import './App.css';

/**
 * Main application component.
 * Sets up routing and the global layout.
 */
function App() {
  return (
    <Router>
      <div className="app flex flex-col min-h-screen bg-gray-50 text-gray-900">
        <header className="navbar bg-white shadow-sm border-b border-gray-200">
          <div className="container mx-auto px-4 py-3 flex justify-between items-center">
            <div className="nav-brand font-bold text-xl text-blue-600">
              <Link to="/" className="flex items-center gap-2">
                <span>🔍</span> CodeInsight Analyzer
              </Link>
            </div>
            <nav className="nav-links flex gap-6 font-medium text-gray-600">
              <Link to="/" className="hover:text-blue-600 transition-colors">Home</Link>
              <Link to="/analysis" className="hover:text-blue-600 transition-colors">Start Analysis</Link>
              <Link to="/history" className="hover:text-blue-600 transition-colors">History</Link>
            </nav>
          </div>
        </header>

        <main className="main-content flex-grow container mx-auto px-4 py-8">
          <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/analysis" element={<Analysis />} />
            {/* Redirect /results to history or home if no ID is provided */}
            <Route path="/results" element={<Home />} /> 
            <Route path="/results/:id" element={<Results />} />
            {/* Add a history route if you implement a history page */}
            <Route path="/history" element={<Home />} /> 
          </Routes>
        </main>

        <footer className="footer bg-gray-800 text-gray-300 py-6 mt-auto">
          <div className="container mx-auto px-4 text-center">
            <p>CodeInsight Analyzer v1.1.0 - Intelligent Codebase Understanding Platform</p>
            <p className="text-sm mt-2 text-gray-500">&copy; {new Date().getFullYear()} CodeInsight Team</p>
          </div>
        </footer>
      </div>
    </Router>
  );
}

export default App;
