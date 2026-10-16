import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { analysisAPI } from '../services/api';
import './Analysis.css';

function Analysis() {
  const [projectPath, setProjectPath] = useState('');
  const [projectName, setProjectName] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [analysisId, setAnalysisId] = useState(null);
  const [status, setStatus] = useState(null);
  const [progress, setProgress] = useState(null);
  const [statusMessage, setStatusMessage] = useState(null);
  const sseRef = useRef(null);
  const pollIntervalRef = useRef(null);
  const navigate = useNavigate();

  // Cleanup function to close SSE and clear polling interval on unmount
  useEffect(() => {
    return () => {
      // Close SSE connection
      if (sseRef.current) {
        sseRef.current.close();
        sseRef.current = null;
      }
      // Clear polling interval
      if (pollIntervalRef.current) {
        clearInterval(pollIntervalRef.current);
        pollIntervalRef.current = null;
      }
    };
  }, []);

  const handleStartAnalysis = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError(null);
    setProgress(null);
    setStatusMessage(null);

    // Close any existing SSE connection before starting new one
    if (sseRef.current) {
      sseRef.current.close();
      sseRef.current = null;
    }
    // Clear any existing polling interval
    if (pollIntervalRef.current) {
      clearInterval(pollIntervalRef.current);
      pollIntervalRef.current = null;
    }

    try {
      const response = await analysisAPI.startAnalysis(projectPath, projectName || 'My Project');
      const id = response.data.analysisId;
      setAnalysisId(id);
      setStatus('RUNNING');

      // SSE for status updates (preferred)
      try {
        const es = new EventSource(`/api/v1/analysis/stream/${id}`);
        sseRef.current = es;

        es.addEventListener('status', (evt) => {
          try {
            const data = JSON.parse(evt.data);
            setStatus(data.status);
            setProgress(data.progress);
            setStatusMessage(data.message || null);
            if (data.status === 'COMPLETED') {
              es.close();
              sseRef.current = null;
              setLoading(false);
              navigate(`/results/${id}`);
            }
            if (data.status === 'FAILED') {
              es.close();
              sseRef.current = null;
              setError('Analysis failed: ' + (data.message || 'Unknown error'));
              setLoading(false);
            }
          } catch {
            // ignore malformed event
          }
        });

        es.onerror = () => {
          console.warn('[Analysis] SSE connection error, falling back to polling');
          // Fallback to polling if SSE fails
          if (sseRef.current) {
            sseRef.current.close();
            sseRef.current = null;
          }
          pollStatus(id);
        };
      } catch (err) {
        console.warn('[Analysis] Failed to establish SSE connection, using polling:', err.message);
        // Fallback to polling
        pollStatus(id);
      }
    } catch (err) {
      setError('Failed to start analysis: ' + (err.response?.data?.message || err.message));
      setLoading(false);
    }
  };

  const pollStatus = async (id) => {
    // Clear any existing interval first
    if (pollIntervalRef.current) {
      clearInterval(pollIntervalRef.current);
    }
    
    pollIntervalRef.current = setInterval(async () => {
      try {
        const response = await analysisAPI.getStatus(id);
        setStatus(response.data.status);
        setProgress(response.data.progress);
        setStatusMessage(response.data.message || null);

        if (response.data.status === 'COMPLETED') {
          clearInterval(pollIntervalRef.current);
          pollIntervalRef.current = null;
          setLoading(false);
          // Navigate to results
          navigate(`/results/${id}`);
        } else if (response.data.status === 'FAILED') {
          clearInterval(pollIntervalRef.current);
          pollIntervalRef.current = null;
          setError('Analysis failed: ' + response.data.message);
          setLoading(false);
        }
      } catch (err) {
        clearInterval(pollIntervalRef.current);
        pollIntervalRef.current = null;
        setError('Error checking status: ' + err.message);
        setLoading(false);
      }
    }, 3000); // Increased from 2000ms to 3000ms for large projects
  };

  return (
    <div className="analysis">
      <h1>Start New Analysis</h1>
      
      <div className="analysis-form-container">
        <form onSubmit={handleStartAnalysis} className="analysis-form">
          <div className="form-group">
            <label htmlFor="projectPath">Project Path:</label>
            <input
              type="text"
              id="projectPath"
              value={projectPath}
              onChange={(e) => setProjectPath(e.target.value)}
              placeholder="E:\MyProject"
              required
            />
          </div>

          <div className="form-group">
            <label htmlFor="projectName">Project Name (optional):</label>
            <input
              type="text"
              id="projectName"
              value={projectName}
              onChange={(e) => setProjectName(e.target.value)}
              placeholder="My Awesome Project"
            />
          </div>

          <button type="submit" className="submit-button" disabled={loading}>
            {loading ? 'Analyzing...' : 'Start Analysis'}
          </button>
        </form>

        {error && (
          <div className="error-message">
            ❌ {error}
          </div>
        )}

        {analysisId && (
          <div className="status-container">
            <h3>Analysis Status</h3>
            <p>Analysis ID: <code>{analysisId}</code></p>
            <p>Status: <strong>{status}</strong></p>
            {progress !== null && <p>Progress: <strong>{progress}%</strong></p>}
            {statusMessage && (
          <div className={`status-message ${statusMessage.includes('Large project') ? 'warning' : 'info'}`}>
            {statusMessage.includes('Large project') ? '⚠️ ' : 'ℹ️ '}{statusMessage}
          </div>
        )}
            {loading && (
              <div className="loading-spinner">
                <div className="spinner"></div>
                <p>Analyzing your codebase...</p>
              </div>
            )}
          </div>
        )}
      </div>

      <div className="analysis-info">
        <h2>What will be analyzed?</h2>
        <ul>
          <li>📁 File structure and code organization</li>
          <li>📊 Code metrics (complexity, lines of code, etc.)</li>
          <li>🔍 Code smells and anti-patterns</li>
          <li>📐 SOLID principle violations</li>
          <li>🔗 Dependency relationships</li>
          <li>⚡ Cyclomatic complexity</li>
        </ul>
      </div>
    </div>
  );
}

export default Analysis;
