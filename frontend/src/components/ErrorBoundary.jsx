import React from 'react';

/**
 * Error Boundary component to catch and display React rendering errors.
 * Prevents white screen of death and provides helpful error information.
 */
class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false, message: '' };
  }

  static getDerivedStateFromError(error) {
    return { hasError: true, message: error?.message || 'Unknown UI error' };
  }

  componentDidCatch(error, info) {
    // Keep this log for debugging runtime UI crashes.
    console.error('UI crash caught by ErrorBoundary:', error, info);
  }

  render() {
    if (this.state.hasError) {
      return (
        <div style={{ padding: '24px', fontFamily: 'sans-serif', maxWidth: '800px', margin: '0 auto' }}>
          <h2 style={{ color: '#d32f2f' }}>⚠️ Results Interface Error</h2>
          <p style={{ fontSize: '16px', color: '#666' }}>
            Something went wrong while displaying the results. The error has been logged.
          </p>
          <div style={{ 
            backgroundColor: '#f5f5f5', 
            padding: '16px', 
            borderRadius: '4px',
            marginTop: '16px'
          }}>
            <strong>Error Details:</strong>
            <pre style={{ 
              whiteSpace: 'pre-wrap', 
              wordBreak: 'break-word',
              marginTop: '8px',
              fontSize: '14px',
              color: '#333'
            }}>{this.state.message}</pre>
          </div>
          <div style={{ marginTop: '24px' }}>
            <h3>Next Steps:</h3>
            <ol style={{ lineHeight: '1.8' }}>
              <li>Try refreshing the page</li>
              <li>If the error persists, please share the error details above with the development team</li>
              <li>Check the browser console for additional error information</li>
            </ol>
            <button 
              onClick={() => window.location.reload()}
              style={{
                marginTop: '16px',
                padding: '12px 24px',
                backgroundColor: '#1976d2',
                color: 'white',
                border: 'none',
                borderRadius: '4px',
                cursor: 'pointer',
                fontSize: '16px'
              }}
            >
              🔄 Refresh Page
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}

export default ErrorBoundary;

