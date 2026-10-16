import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { analysisAPI } from '../services/api';
import './Home.css';

function Home() {
  const [apiInfo, setApiInfo] = useState(null);
  const [healthStatus, setHealthStatus] = useState('unknown');

  useEffect(() => {
    // Fetch API info
    analysisAPI.getInfo()
      .then(response => setApiInfo(response.data))
      .catch(err => console.error('Error fetching API info:', err));

    // Check health
    analysisAPI.health()
      .then(() => setHealthStatus('healthy'))
      .catch(() => setHealthStatus('unhealthy'));
  }, []);

  return (
    <div className="home">
      <div className="hero">
        <h1>Welcome to CodeInsight Analyzer</h1>
        <p>Intelligent Codebase Understanding Platform</p>
        <div className={`status-badge ${healthStatus}`}>
          API Status: {healthStatus === 'healthy' ? '🟢 Online' : '🔴 Offline'}
        </div>
      </div>

      <div className="features">
        <div className="feature-card">
          <h3>📊 Code Analysis</h3>
          <p>Analyze your codebase for complexity, code smells, and SOLID violations</p>
        </div>
        <div className="feature-card">
          <h3>🔗 Dependency Graph</h3>
          <p>Visualize dependencies and relationships between your code elements</p>
        </div>
        <div className="feature-card">
          <h3>🤖 AI Insights</h3>
          <p>Get AI-powered explanations and recommendations for improvements</p>
        </div>
        <div className="feature-card">
          <h3>📋 Quality Rules</h3>
          <p>Apply best practices and detect issues automatically</p>
        </div>
      </div>

      <div className="api-info-section">
        <h2>API Information</h2>
        {apiInfo ? (
          <div className="api-info-card">
            <p><strong>Name:</strong> {apiInfo.name}</p>
            <p><strong>Version:</strong> {apiInfo.version}</p>
            <p><strong>Description:</strong> {apiInfo.description}</p>
          </div>
        ) : (
          <p>Loading API info...</p>
        )}
      </div>

      <div className="cta-section">
        <Link to="/analysis" className="cta-button">
          Start Analysis →
        </Link>
      </div>
    </div>
  );
}

export default Home;
