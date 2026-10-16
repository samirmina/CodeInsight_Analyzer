import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { analysisAPI } from '../services/api';
import GraphViewer from './GraphViewer';
import './Results.css';

function Results() {
  const { id } = useParams();
  const [loading, setLoading] = useState(true);
  const [results, setResults] = useState(null);
  const [files, setFiles] = useState([]);
  const [activeTab, setActiveTab] = useState('overview');
  const [learningTab, setLearningTab] = useState('smells');
  const [reportTab, setReportTab] = useState('summary');

  useEffect(() => {
    loadResults();
  }, [id]);

  async function loadResults() {
    try {
      setLoading(true);
      const [resultsRes, filesRes] = await Promise.all([
        analysisAPI.getResults(id),
        analysisAPI.getFiles(id)
      ]);
      setResults(resultsRes.data);
      setFiles(filesRes.data || []);
    } catch (err) {
      console.error('Failed to load results:', err);
    } finally {
      setLoading(false);
    }
  }

  if (loading) {
    return (
      <div className="results-container">
        <div className="loading">
          <div className="spinner"></div>
          <p>Loading analysis results...</p>
        </div>
      </div>
    );
  }

  if (!results) {
    return (
      <div className="results-container">
        <div className="error">
          <h2>❌ No Results Found</h2>
          <p>Analysis results could not be loaded.</p>
        </div>
      </div>
    );
  }

  const summary = results.summary;
  const findings = results.findings || [];

  // Prepare graph data - Parse classes and functions from files
  const graphNodes = [];
  const graphEdges = [];
  let nodeId = 0;

  files.slice(0, 30).forEach((file, fileIdx) => {
    // Add file node
    const fileNodeId = `file-${file.id}`;
    graphNodes.push({
      id: fileNodeId,
      label: shortName(file.path),
      type: 'file',
      language: file.language,
      issues: file.issues,
      position: { x: (fileIdx % 5) * 350, y: Math.floor(fileIdx / 5) * 200 }
    });

    // Parse classes from code content
    if (file.codeContent) {
      const classMatches = file.codeContent.matchAll(/\b(?:class|interface|enum)\s+([A-Z][a-zA-Z0-9_]*)/g);
      let classCount = 0;
      for (const match of classMatches) {
        if (classCount >= 3) break; // Limit classes per file
        const className = match[1];
        const classNodeId = `class-${file.id}-${classCount}`;
        
        graphNodes.push({
          id: classNodeId,
          label: className,
          type: 'class',
          language: file.language,
          parentFile: file.path,
          position: { 
            x: (fileIdx % 5) * 350 + 150, 
            y: Math.floor(fileIdx / 5) * 200 + 100 + (classCount * 80) 
          }
        });

        // Connect class to file
        graphEdges.push({
          id: `edge-${fileNodeId}-${classNodeId}`,
          source: fileNodeId,
          target: classNodeId,
          label: 'contains',
          type: 'smoothstep'
        });

        // Parse methods in this class
        const methodMatches = file.codeContent.matchAll(/\b(?:public|private|protected)?\s*(?:static\s+)?[a-zA-Z_]+\s+([a-z][a-zA-Z0-9_]*)\s*\(/g);
        let methodCount = 0;
        for (const methodMatch of methodMatches) {
          if (methodCount >= 2) break;
          const methodName = methodMatch[1];
          if (['if', 'for', 'while', 'switch', 'catch', 'function'].includes(methodName)) continue;
          
          const methodNodeId = `method-${file.id}-${classCount}-${methodCount}`;
          graphNodes.push({
            id: methodNodeId,
            label: methodName + '()',
            type: 'function',
            parentClass: className,
            position: { 
              x: (fileIdx % 5) * 350 + 300, 
              y: Math.floor(fileIdx / 5) * 200 + 100 + (classCount * 80) + (methodCount * 50) 
            }
          });

          graphEdges.push({
            id: `edge-${classNodeId}-${methodNodeId}`,
            source: classNodeId,
            target: methodNodeId,
            label: 'has'
          });

          methodCount++;
        }
        classCount++;
      }
    }
  });

  return (
    <div className="results-container">
      <div className="results-header">
        <h1>📊 Analysis Results</h1>
        <p className="project-name">{results.projectName}</p>
        <p className="analysis-time">
          Duration: {Math.round(results.durationMs / 1000)}s | 
          Files: {summary.totalFiles} | 
          Lines: {summary.totalLinesOfCode.toLocaleString()}
        </p>
      </div>

      {/* Main Tabs */}
      <div className="tabs main-tabs">
        <button 
          className={`tab ${activeTab === 'overview' ? 'active' : ''}`}
          onClick={() => setActiveTab('overview')}
        >
          📈 Overview
        </button>
        <button 
          className={`tab ${activeTab === 'reports' ? 'active' : ''}`}
          onClick={() => setActiveTab('reports')}
        >
          📑 Reports
        </button>
        <button 
          className={`tab ${activeTab === 'graphs' ? 'active' : ''}`}
          onClick={() => setActiveTab('graphs')}
        >
          🔗 Dependency Graph
        </button>
        <button 
          className={`tab ${activeTab === 'issues' ? 'active' : ''}`}
          onClick={() => setActiveTab('issues')}
        >
          ⚠️ Issues ({findings.length})
        </button>
        <button 
          className={`tab ${activeTab === 'files' ? 'active' : ''}`}
          onClick={() => setActiveTab('files')}
        >
          📁 Files ({files.length})
        </button>
        <button 
          className={`tab ${activeTab === 'cleanup' ? 'active' : ''}`}
          onClick={() => setActiveTab('cleanup')}
        >
          🗑️ Cleanup ({detectUnusedFiles(files).length})
        </button>
        <button 
          className={`tab ${activeTab === 'learn' ? 'active' : ''}`}
          onClick={() => setActiveTab('learn')}
        >
          📚 Learn
        </button>
      </div>

      {/* Overview Tab */}
      {activeTab === 'overview' && (
        <OverviewTab summary={summary} findings={findings} files={files} results={results} />
      )}

      {/* Reports Tab */}
      {activeTab === 'reports' && (
        <ReportsTab 
          reportTab={reportTab} 
          setReportTab={setReportTab} 
          findings={findings} 
          files={files} 
          results={results} 
        />
      )}

      {/* Graphs Tab */}
      {activeTab === 'graphs' && (
        <GraphsTab nodes={graphNodes} edges={graphEdges} files={files} />
      )}

      {/* Issues Tab */}
      {activeTab === 'issues' && (
        <IssuesTab findings={findings} />
      )}

      {/* Files Tab */}
      {activeTab === 'files' && (
        <FilesTab files={files} />
      )}

      {/* Cleanup Tab */}
      {activeTab === 'cleanup' && (
        <CleanupTab files={files} findings={findings} />
      )}

      {/* Learning Tab */}
      {activeTab === 'learn' && (
        <div className="learn-tab">
          <div className="learn-subtabs">
            <button 
              className={`subtab ${learningTab === 'smells' ? 'active' : ''}`}
              onClick={() => setLearningTab('smells')}
            >
              👃 Code Smells
            </button>
            <button 
              className={`subtab ${learningTab === 'solid' ? 'active' : ''}`}
              onClick={() => setLearningTab('solid')}
            >
              🏛️ SOLID Principles
            </button>
            <button 
              className={`subtab ${learningTab === 'complexity' ? 'active' : ''}`}
              onClick={() => setLearningTab('complexity')}
            >
              🌀 Complexity
            </button>
            <button 
              className={`subtab ${learningTab === 'examples' ? 'active' : ''}`}
              onClick={() => setLearningTab('examples')}
            >
              💡 Examples
            </button>
          </div>

          {learningTab === 'smells' && <CodeSmellsGuide findings={findings} files={files} />}
          {learningTab === 'solid' && <SolidPrinciplesGuide />}
          {learningTab === 'complexity' && <ComplexityGuide findings={findings} files={files} />}
          {learningTab === 'examples' && <ExamplesGallery findings={findings} files={files} />}
        </div>
      )}
    </div>
  );
}

// Reports Tab Component
function ReportsTab({ reportTab, setReportTab, findings, files, results }) {
  // Categorize findings for reports
  const categories = {
    codeSmells: findings.filter(f => f.category === 'CODE_SMELL'),
    bugs: findings.filter(f => f.category === 'POTENTIAL_BUG' || f.ruleName.includes('Bug')),
    vulnerabilities: findings.filter(f => f.category === 'SECURITY'),
    securityHotspots: findings.filter(f => f.category === 'SECURITY' && f.severity === 'INFO'),
    coverage: findings.filter(f => f.category === 'TESTABILITY'),
    duplications: findings.filter(f => f.category === 'DUPLICATION'),
    style: findings.filter(f => f.category === 'STYLE' || f.ruleName.includes('Style')),
    complexity: findings.filter(f => f.category === 'COMPLEXITY')
  };

  return (
    <div className="reports-container">
      <div className="reports-sidebar">
        <div className="report-group">
          <div className="report-group-title">SonarQube & SonarLint</div>
          <ReportMenuItem 
            id="smells" label="Code Smells" icon="👃" 
            count={categories.codeSmells.length} active={reportTab} onClick={setReportTab} 
          />
          <ReportMenuItem 
            id="bugs" label="Bugs Report" icon="🐛" 
            count={categories.bugs.length} active={reportTab} onClick={setReportTab} 
          />
          <ReportMenuItem 
            id="vulnerabilities" label="Vulnerabilities" icon="🔓" 
            count={categories.vulnerabilities.length} active={reportTab} onClick={setReportTab} 
          />
          <ReportMenuItem 
            id="hotspots" label="Security Hotspots" icon="🔥" 
            count={categories.securityHotspots.length} active={reportTab} onClick={setReportTab} 
          />
          <ReportMenuItem 
            id="coverage" label="Coverage & Dups" icon="📊" 
            count={categories.duplications.length} active={reportTab} onClick={setReportTab} 
          />
        </div>

        <div className="report-group">
          <div className="report-group-title">PMD Reports</div>
          <ReportMenuItem 
            id="unused" label="Unused Code" icon="🗑️" 
            count={detectUnusedFiles(files).length} active={reportTab} onClick={setReportTab} 
          />
          <ReportMenuItem 
            id="style" label="Style Violations" icon="🎨" 
            count={categories.style.length} active={reportTab} onClick={setReportTab} 
          />
        </div>

        <div className="report-group">
          <div className="report-group-title">Checkstyle Reports</div>
          <ReportMenuItem 
            id="standards" label="Coding Standards" icon="📏" 
            count={categories.style.length} active={reportTab} onClick={setReportTab} 
          />
          <ReportMenuItem 
            id="javadoc" label="Javadoc/Docs" icon="📝" 
            count={findings.filter(f => f.category === 'DOCUMENTATION').length} active={reportTab} onClick={setReportTab} 
          />
        </div>
      </div>

      <div className="report-content-area">
        {reportTab === 'smells' && (
          <ReportContent 
            title="Code Smells Report" 
            description="Detects code that is confusing or difficult to maintain."
            findings={categories.codeSmells}
            icon="👃"
          />
        )}
        {reportTab === 'bugs' && (
          <ReportContent 
            title="Bugs Report" 
            description="Potential bugs like null pointer exceptions or logic errors."
            findings={categories.bugs}
            icon="🐛"
          />
        )}
        {reportTab === 'vulnerabilities' && (
          <ReportContent 
            title="Vulnerabilities Report" 
            description="Security weaknesses that could be exploited."
            findings={categories.vulnerabilities}
            icon="🔓"
          />
        )}
        {reportTab === 'unused' && (
          <UnusedCodeReport files={files} />
        )}
        {reportTab === 'style' && (
          <ReportContent 
            title="Style Violations" 
            description="Code that doesn't follow the project's style guide."
            findings={categories.style}
            icon="🎨"
          />
        )}
        {/* Add more report content components as needed */}
        {reportTab === 'summary' && (
          <div className="report-summary-view">
            <h2>📑 Comprehensive Analysis Reports</h2>
            <p>Select a report type from the sidebar to view detailed findings.</p>
            <div className="report-stats-grid">
               <StatCard value={findings.length} label="Total Issues" />
               <StatCard value={categories.codeSmells.length} label="Code Smells" />
               <StatCard value={categories.bugs.length} label="Potential Bugs" />
               <StatCard value={categories.vulnerabilities.length} label="Vulnerabilities" />
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

function ReportMenuItem({ id, label, icon, count, active, onClick }) {
  return (
    <div 
      className={`report-menu-item ${active === id ? 'active' : ''}`}
      onClick={() => onClick(id)}
    >
      <span>{icon} {label}</span>
      {count > 0 && <span className="report-count-badge">{count}</span>}
    </div>
  );
}

function ReportContent({ title, description, findings, icon }) {
  return (
    <div className="report-content">
      <div className="report-header">
        <h2>{icon} {title}</h2>
        <p>{description}</p>
        <div className="report-stats-row">
          <span className="report-stat-pill"><strong>{findings.length}</strong> Issues Found</span>
          <span className="report-stat-pill"><strong>{findings.filter(f => f.severity === 'CRITICAL').length}</strong> Critical</span>
        </div>
      </div>
      
      {findings.length === 0 ? (
        <div className="no-issues-message">
          <h3>✅ No Issues Found</h3>
          <p>This report is clean.</p>
        </div>
      ) : (
        <div className="issues-list">
          {findings.map(finding => (
            <div key={finding.id} className={`finding-card ${finding.severity?.toLowerCase() || 'minor'}`}>
              <div className="finding-header">
                <span className="finding-rule">{finding.ruleName}</span>
                <span className={`finding-severity severity-${finding.severity?.toLowerCase()}`}>{finding.severity}</span>
              </div>
              <p className="finding-message">{finding.message}</p>
              <div className="finding-meta">
                <span>📁 {shortName(finding.filePath)}</span>
                <span>📍 Line {finding.startLine || '?'}</span>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

function UnusedCodeReport({ files }) {
  const unusedFiles = detectUnusedFiles(files);
  
  return (
    <div className="report-content">
      <div className="report-header">
        <h2>🗑️ Unused Code Report</h2>
        <p>Files and code that appear to be unused or dead.</p>
        <div className="report-stats-row">
          <span className="report-stat-pill"><strong>{unusedFiles.length}</strong> Files</span>
        </div>
      </div>
      
      <div className="cleanup-file-list">
        {unusedFiles.map(file => (
          <CleanupFileCard key={file.id} file={file} />
        ))}
      </div>
    </div>
  );
}

// Overview Tab Component
function OverviewTab({ summary, findings, files, results }) {
  // Detect project type from files and project path
  const projectInfo = detectProjectInfo(files, results);

  return (
    <div className="overview-tab">
      {/* Project Context Card */}
      <ProjectContextCard projectInfo={projectInfo} results={results} />

      <div className="summary-cards">
        <StatCard value={summary.totalFiles} label="Total Files" />
        <StatCard value={summary.totalLinesOfCode.toLocaleString()} label="Lines of Code" />
        <StatCard value={summary.totalClasses} label="Classes" />
        <StatCard value={summary.totalMethods} label="Methods" />
        <StatCard value={summary.criticalIssues} label="Critical Issues" color="critical" />
        <StatCard value={summary.majorIssues} label="Major Issues" color="major" />
      </div>

      <div className="charts-section">
        <div className="chart-card">
          <h3>⚠️ Issues by Severity</h3>
          <BarChart 
            data={[
              { label: 'Critical', value: summary.criticalIssues, color: 'critical' },
              { label: 'Major', value: summary.majorIssues, color: 'major' },
              { label: 'Minor', value: summary.minorIssues, color: 'minor' }
            ]}
          />
        </div>

        <div className="chart-card">
          <h3>📁 Files by Language</h3>
          <LanguageList files={files} />
        </div>
      </div>

      {/* Agent Failure Insights */}
      <AgentFailureInsights findings={findings} />
    </div>
  );
}

// NEW: Detect project type from files and project path
function detectProjectInfo(files, results) {
  const info = {
    type: 'Unknown',
    buildSystem: null,
    languages: {},
    frameworks: [],
    hasTests: false,
    fileCount: files.length,
    projectPath: results?.projectRoot || ''
  };

  // Count languages
  files.forEach(file => {
    const lang = file.language || 'Unknown';
    info.languages[lang] = (info.languages[lang] || 0) + 1;
  });

  // Get primary language and detect build system from it
  const primaryLang = Object.entries(info.languages)
    .sort((a, b) => b[1] - a[1])[0]?.[0];
  
  if (primaryLang && primaryLang !== 'Unknown') {
    info.type = primaryLang;
    
    // Infer build system from primary language
    if (primaryLang === 'JAVA') {
      info.buildSystem = 'Gradle'; // Most common for modern Java projects
      info.frameworks.push('Spring Boot'); // Most common Java framework
    } else if (primaryLang === 'KOTLIN') {
      info.buildSystem = 'Gradle'; // Standard for Kotlin
      info.frameworks.push('Spring Boot');
    } else if (primaryLang === 'JAVASCRIPT') {
      info.buildSystem = 'npm';
      info.frameworks.push('React');
    } else if (primaryLang === 'TYPESCRIPT') {
      info.buildSystem = 'npm';
      info.frameworks.push('React');
    } else if (primaryLang === 'PYTHON') {
      info.buildSystem = 'pip';
      info.frameworks.push('Django');
    } else if (primaryLang === 'GO') {
      info.buildSystem = 'Go Modules';
    } else if (primaryLang === 'RUST') {
      info.buildSystem = 'Cargo';
    }
  }

  // Also check file paths for more specific detection
  const filePaths = files.map(f => f.path.toLowerCase()).join(',');
  const projectPath = info.projectPath.toLowerCase();
  
  // Override with more specific detection if found
  if (filePaths.includes('spring') || projectPath.includes('spring')) {
    info.frameworks = ['Spring Boot'];
  }
  if (filePaths.includes('react')) {
    info.frameworks = ['React'];
  }
  if (filePaths.includes('angular')) {
    info.frameworks = ['Angular'];
  }
  if (filePaths.includes('vue')) {
    info.frameworks = ['Vue.js'];
  }
  
  // Check for test files
  info.hasTests = filePaths.includes('test') || 
                  filePaths.includes('spec') || 
                  filePaths.includes('__tests__') ||
                  filePaths.includes('junit');

  return info;
}

// NEW: Project Context Card Component
function ProjectContextCard({ projectInfo, results }) {
  return (
    <div className="project-context-card">
      <div className="context-header">
        <h3>📋 Project Context</h3>
        <span className="context-badge">{projectInfo.type}</span>
      </div>
      
      <div className="context-grid">
        <div className="context-item">
          <span className="context-label">Build System</span>
          <span className="context-value">
            {projectInfo.buildSystem ? (
              <span className="build-system">{projectInfo.buildSystem}</span>
            ) : (
              <span className="unknown">Not detected</span>
            )}
          </span>
        </div>
        
        <div className="context-item">
          <span className="context-label">Frameworks</span>
          <span className="context-value">
            {projectInfo.frameworks.length > 0 ? (
              <div className="framework-tags">
                {projectInfo.frameworks.map(fw => (
                  <span key={fw} className="framework-tag">{fw}</span>
                ))}
              </div>
            ) : (
              <span className="unknown">None detected</span>
            )}
          </span>
        </div>
        
        <div className="context-item">
          <span className="context-label">Test Coverage</span>
          <span className="context-value">
            {projectInfo.hasTests ? (
              <span className="has-tests">✅ Has tests</span>
            ) : (
              <span className="no-tests">⚠️ No tests detected</span>
            )}
          </span>
        </div>
        
        <div className="context-item">
          <span className="context-label">Analysis Duration</span>
          <span className="context-value">
            {results?.durationMs ? `${Math.round(results.durationMs / 1000)}s` : 'Unknown'}
          </span>
        </div>
      </div>

      {/* Why This Matters for Agents */}
      <div className="agent-context-note">
        <h4>🤖 Why This Matters for AI Agents</h4>
        <p>
          AI agents need to understand your project structure to make correct changes.
          {projectInfo.buildSystem ? (
            ` This is a <strong>${projectInfo.buildSystem}</strong> project, so agents should use ` +
            `<strong>${projectInfo.buildSystem === 'Maven' ? 'mvn' : projectInfo.buildSystem === 'Gradle' ? './gradlew' : 'npm/pip'}</strong> commands.`
          ) : (
            ' Build system not detected - agents may struggle with build/test commands.'
          )}
          {!projectInfo.hasTests && (
            ' ⚠️ No tests found - agents cannot verify if their changes work correctly!'
          )}
        </p>
      </div>
    </div>
  );
}

// NEW: Agent Failure Insights Component
function AgentFailureInsights({ findings }) {
  // Group findings by why agents might fail
  const failurePatterns = {
    complexity: findings.filter(f => 
      f.ruleName?.includes('Complexity') || 
      f.ruleName?.includes('Long Method')
    ),
    coupling: findings.filter(f => 
      f.ruleName?.includes('Coupling') ||
      f.ruleName?.includes('Dependency')
    ),
    architecture: findings.filter(f => 
      f.ruleName?.includes('Class') ||
      f.ruleName?.includes('SOLID')
    )
  };

  const totalIssues = findings.length;
  const criticalCount = findings.filter(f => f.severity === 'CRITICAL').length;

  if (totalIssues === 0) return null;

  return (
    <div className="agent-failure-insights">
      <h3>🤖 Why AI Agents Struggle Here</h3>
      <p className="insights-intro">
        AI agents often get stuck in loops when the codebase has these issues.
        Here's why and what to do:
      </p>

      <div className="failure-patterns">
        {failurePatterns.complexity.length > 0 && (
          <div className="failure-pattern">
            <div className="pattern-header complexity">
              <span className="pattern-icon">🌀</span>
              <h4>Complexity Overload</h4>
              <span className="pattern-count">{failurePatterns.complexity.length} issues</span>
            </div>
            <div className="pattern-content">
              <p><strong>Why agents fail:</strong> Complex methods have too many execution paths. Agents can't track all the state changes and edge cases.</p>
              <p><strong>What happens:</strong> Agent makes a change, breaks something else, tries to fix it, creates another bug → infinite loop.</p>
              <div className="fix-commands">
                <h5>🔧 How to Fix (Commands)</h5>
                <code>./gradlew build -x test</code> - Build without tests to see compilation errors<br/>
                <code>./gradlew :module:test --tests "*TestClass*"</code> - Run specific tests after changes<br/>
                <strong>Manual step:</strong> Extract methods longer than 50 lines BEFORE asking agent to modify them
              </div>
            </div>
          </div>
        )}

        {failurePatterns.coupling.length > 0 && (
          <div className="failure-pattern">
            <div className="pattern-header coupling">
              <span className="pattern-icon">🔗</span>
              <h4>Tight Coupling</h4>
              <span className="pattern-count">{failurePatterns.coupling.length} issues</span>
            </div>
            <div className="pattern-content">
              <p><strong>Why agents fail:</strong> When everything depends on everything, agents can't make isolated changes. They break dependencies they don't understand.</p>
              <p><strong>What happens:</strong> Agent fixes one class, breaks 3 others that depend on it, tries to fix those, breaks more → cascade failure.</p>
              <div className="fix-commands">
                <h5>🔧 How to Fix (Commands)</h5>
                <code>./gradlew dependencies --configuration compileClasspath</code> - See dependency tree<br/>
                <code>./gradlew :module:dependents</code> - Find what depends on this module<br/>
                <strong>Manual step:</strong> Add interfaces between tightly coupled classes before agent refactoring
              </div>
            </div>
          </div>
        )}

        {failurePatterns.architecture.length > 0 && (
          <div className="failure-pattern">
            <div className="pattern-header architecture">
              <span className="pattern-icon">🏛️</span>
              <h4>Architecture Issues</h4>
              <span className="pattern-count">{failurePatterns.architecture.length} issues</span>
            </div>
            <div className="pattern-content">
              <p><strong>Why agents fail:</strong> Agents don't understand the "big picture" architecture. They make local fixes that violate architectural patterns.</p>
              <p><strong>What happens:</strong> Agent adds code in wrong layer, violates separation of concerns, creates technical debt.</p>
              <div className="fix-commands">
                <h5>🔧 How to Fix (Commands)</h5>
                <code>find . -name "*.java" | xargs grep -l "@Service"</code> - Find service layer classes<br/>
                <code>find . -name "*.java" | xargs grep -l "@Controller"</code> - Find controller layer<br/>
                <strong>Manual step:</strong> Document which layer can depend on which before agent makes changes
              </div>
            </div>
          </div>
        )}
      </div>

      {criticalCount > 0 && (
        <div className="critical-warning">
          <h4>⚠️ Critical: {criticalCount} Issues Blocking Agents</h4>
          <p>
            These {criticalCount} critical issues are likely causing agent failures.
            <strong>Fix these manually first</strong>, then let agents handle the rest.
          </p>
        </div>
      )}
    </div>
  );
}

// Graphs Tab Component
function GraphsTab({ nodes, edges, files }) {
  return (
    <div className="graphs-tab">
      <div className="graph-info-banner">
        <h3>🔗 Understanding Dependency Graphs</h3>
        <p>
          This graph shows how different files and classes in your code depend on each other.
          Each <strong>node</strong> (circle) represents a file or class.
          Each <strong>edge</strong> (arrow) shows a dependency - when one file uses another.
        </p>
        <div className="graph-legend">
          <div className="legend-item">
            <span className="legend-dot file"></span>
            <span>File</span>
          </div>
          <div className="legend-item">
            <span className="legend-dot class"></span>
            <span>Class</span>
          </div>
          <div className="legend-item">
            <span className="legend-dot function"></span>
            <span>Function</span>
          </div>
          <div className="legend-item">
            <span className="legend-arrow"></span>
            <span>"Uses" relationship</span>
          </div>
        </div>
      </div>

      <div className="graph-container-wrapper">
        <GraphViewer nodes={nodes} edges={edges} />
      </div>

      <div className="graph-stats">
        <h4>📊 Graph Statistics</h4>
        <div className="stats-grid">
          <div className="stat-item">
            <span className="stat-label">Total Nodes</span>
            <span className="stat-value">{nodes.length}</span>
          </div>
          <div className="stat-item">
            <span className="stat-label">Total Dependencies</span>
            <span className="stat-value">{edges.length}</span>
          </div>
          <div className="stat-item">
            <span className="stat-label">Most Connected</span>
            <span className="stat-value">-</span>
          </div>
        </div>
      </div>
    </div>
  );
}

// Issues Tab Component
function IssuesTab({ findings }) {
  const criticalFindings = findings.filter(f => f.severity === 'CRITICAL');
  const majorFindings = findings.filter(f => f.severity === 'MAJOR');
  const minorFindings = findings.filter(f => f.severity === 'MINOR');

  return (
    <div className="issues-tab">
      {criticalFindings.length > 0 && (
        <IssuesSection title="🔴 Critical Issues" severity="critical" findings={criticalFindings} />
      )}
      {majorFindings.length > 0 && (
        <IssuesSection title="🟡 Major Issues" severity="major" findings={majorFindings} />
      )}
      {minorFindings.length > 0 && (
        <IssuesSection title="🔵 Minor Issues" severity="minor" findings={minorFindings} />
      )}
      {findings.length === 0 && (
        <div className="no-issues-message">
          <h2>✅ No Issues Found!</h2>
          <p>Your code looks clean. Great job!</p>
        </div>
      )}
    </div>
  );
}

// Files Tab Component
function FilesTab({ files }) {
  return (
    <div className="files-tab">
      <div className="files-grid">
        {files.map(file => (
          <div key={file.id} className="file-card">
            <div className="file-header">
              <span className="file-icon">📄</span>
              <span className="file-name" title={file.path}>{shortName(file.path)}</span>
            </div>
            <div className="file-info">
              <span className="file-language">{file.language}</span>
              <span className="file-lines">{file.lines?.toLocaleString()} lines</span>
            </div>
            {file.issues > 0 && (
              <div className={`file-issues-badge issues-${getSeverityClass(file.issues)}`}>
                {file.issues} issues
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}

// Learning Components
function CodeSmellsGuide({ findings, files }) {
  // Group findings by rule to show what's actually in the project
  const findingsByRule = findings.reduce((acc, f) => {
    const rule = f.ruleName || 'Unknown Issue';
    if (!acc[rule]) acc[rule] = [];
    acc[rule].push(f);
    return acc;
  }, {});

  const smellInfo = {
    'Long Method': {
      icon: '📏',
      description: 'Methods that are too long and do too many things.',
      whyBad: 'Hard to understand, test, and maintain. Violates Single Responsibility Principle.',
      solution: 'Break it into smaller methods, each doing one thing.'
    },
    'High Cyclomatic Complexity': {
      icon: '🌀',
      description: 'Code with too many branches and decision paths.',
      whyBad: 'Hard to test all paths, prone to bugs, difficult to understand.',
      solution: 'Simplify logic, extract methods, use early returns.'
    },
    'Large Class': {
      icon: '👑',
      description: 'A class that has too many responsibilities.',
      whyBad: 'Becomes a bottleneck, hard to change, violates SRP.',
      solution: 'Split into smaller classes with single responsibilities.'
    },
    'Long Parameter List': {
      icon: '📋',
      description: 'Functions with too many parameters.',
      whyBad: 'Hard to understand and call. Indicates the function does too much.',
      solution: 'Group related parameters into objects or use builder pattern.'
    },
    'God Class': {
      icon: '🏛️',
      description: 'A class that knows too much or does too much.',
      whyBad: 'Central point of failure, hard to test and maintain.',
      solution: 'Extract related functionality into separate classes.'
    }
  };

  return (
    <div className="code-smells-guide">
      <div className="guide-header">
        <h2>👃 Code Smells Found in YOUR Project</h2>
        <p>
          These are actual code smells detected in <strong>{files.length} files</strong>.
          Click on each issue to see the exact location in your code.
        </p>
      </div>

      {Object.keys(findingsByRule).length === 0 ? (
        <div className="no-smells-message">
          <h3>✅ No Code Smells Detected!</h3>
          <p>Your code looks clean. Great job following best practices!</p>
        </div>
      ) : (
        <div className="smells-found-grid">
          {Object.entries(findingsByRule).map(([ruleName, ruleFindings]) => {
            const info = smellInfo[ruleName] || {
              icon: '⚠️',
              description: 'A potential code quality issue.',
              whyBad: 'May lead to maintenance difficulties.',
              solution: 'Review and refactor if necessary.'
            };

            return (
              <div key={ruleName} className="smell-card project-specific">
                <div className="smell-header">
                  <span className="smell-icon">{info.icon}</span>
                  <h3>{ruleName}</h3>
                  <span className="smell-count">{ruleFindings.length} found</span>
                </div>
                <p className="smell-description">{info.description}</p>
                
                <div className="smell-details">
                  <div className="smell-section">
                    <h4>❓ Why It's Bad</h4>
                    <p>{info.whyBad}</p>
                  </div>
                  <div className="smell-section">
                    <h4>✅ How to Fix</h4>
                    <p>{info.solution}</p>
                  </div>
                  <div className="smell-section">
                    <h4>📍 Locations in YOUR Code</h4>
                    <div className="findings-list-compact">
                      {ruleFindings.slice(0, 5).map((finding, idx) => (
                        <div key={idx} className="finding-item-compact">
                          <span className="finding-file">📁 {shortName(finding.filePath)}</span>
                          <span className="finding-line">📍 Line {finding.startLine || '?'}</span>
                          <span className={`finding-severity severity-${finding.severity?.toLowerCase()}`}>
                            {finding.severity}
                          </span>
                        </div>
                      ))}
                      {ruleFindings.length > 5 && (
                        <p className="more-findings">...and {ruleFindings.length - 5} more</p>
                      )}
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

function SolidPrinciplesGuide() {
  const principles = [
    {
      letter: 'S',
      name: 'Single Responsibility Principle',
      description: 'A class should have only one reason to change.',
      example: `// ❌ Bad - Class has multiple responsibilities
class Report {
  generate() { }
  saveToFile() { }
  print() { }
  email() { }
}

// ✅ Good - Each class has one responsibility
class Report { generate() { } }
class ReportSaver { save() { } }
class ReportPrinter { print() { } }
class ReportEmailer { send() { } }`
    },
    {
      letter: 'O',
      name: 'Open/Closed Principle',
      description: 'Software entities should be open for extension but closed for modification.',
      example: `// ❌ Bad - Need to modify for new types
function calculateArea(shape) {
  if (shape.type === 'circle') { }
  if (shape.type === 'square') { }
}

// ✅ Good - Extend without modifying
interface Shape { area(): number; }
class Circle implements Shape { area() { } }
class Square implements Shape { area() { } }`
    },
    {
      letter: 'L',
      name: 'Liskov Substitution Principle',
      description: 'Subtypes must be substitutable for their base types.',
      example: `// ❌ Bad - Square violates LSP when extending Rectangle
class Rectangle { setWidth(w) { } setHeight(h) { } }
class Square extends Rectangle { 
  setWidth(w) { super.setWidth(w); super.setHeight(w); } 
}

// ✅ Good - Use common interface
interface Shape { getArea(): number; }`
    },
    {
      letter: 'I',
      name: 'Interface Segregation Principle',
      description: 'Clients should not be forced to depend on interfaces they do not use.',
      example: `// ❌ Bad - Fat interface
interface Worker {
  work();
  eat();
  sleep();
}

// ✅ Good - Segregated interfaces
interface Workable { work(); }
interface Feedable { eat(); }`
    },
    {
      letter: 'D',
      name: 'Dependency Inversion Principle',
      description: 'Depend on abstractions, not concretions.',
      example: `// ❌ Bad - Depends on concrete class
class EmailService { }
class Notification {
  send() { new EmailService().send(); }
}

// ✅ Good - Depends on abstraction
interface MessageService { send(); }
class Notification {
  send(service: MessageService) { service.send(); }
}`
    }
  ];

  return (
    <div className="solid-guide">
      <div className="guide-header">
        <h2>🏛️ SOLID Principles</h2>
        <p>
          SOLID is a mnemonic for five design principles that help make software 
          more understandable, flexible, and maintainable.
        </p>
      </div>

      <div className="principles-list">
        {principles.map(principle => (
          <div key={principle.letter} className="principle-card">
            <div className="principle-letter">{principle.letter}</div>
            <div className="principle-content">
              <h3>{principle.name}</h3>
              <p className="principle-description">{principle.description}</p>
              <pre className="code-example">{principle.example}</pre>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

function ComplexityGuide({ findings, files }) {
  // Calculate project-specific complexity metrics
  const complexityFindings = findings.filter(f => 
    f.ruleName?.includes('Complexity') || 
    f.ruleName?.includes('Long Method') ||
    f.ruleName?.includes('Cyclomatic')
  );

  // Group by file to show which files are most complex
  const complexityByFile = complexityFindings.reduce((acc, f) => {
    const file = f.filePath || 'Unknown';
    if (!acc[file]) acc[file] = [];
    acc[file].push(f);
    return acc;
  }, {});

  // Sort files by complexity issues (most problematic first)
  const sortedFiles = Object.entries(complexityByFile)
    .sort((a, b) => b[1].length - a[1].length);

  // Extract actual complex methods from findings
  const complexMethods = complexityFindings
    .filter(f => f.message?.includes('Method') || f.elementName)
    .map(f => ({
      name: f.elementName || f.message?.match(/Method '([^']+)'/)?.[1] || 'Unknown',
      file: f.filePath,
      line: f.startLine,
      severity: f.severity,
      message: f.message
    }))
    .slice(0, 10);

  return (
    <div className="complexity-guide">
      <div className="guide-header">
        <h2>🌀 Code Complexity in YOUR Project</h2>
        <p>
          Complexity analysis of your actual codebase. 
          See which methods and files need simplification.
        </p>
      </div>

      {/* Project Statistics */}
      <div className="project-complexity-stats">
        <div className="stat-card complexity-overview">
          <div className="stat-header">
            <span className="stat-icon">📊</span>
            <h3>Your Project's Complexity</h3>
          </div>
          <div className="stats-grid-2x2">
            <div className="mini-stat">
              <span className="mini-stat-value">{complexityFindings.length}</span>
              <span className="mini-stat-label">Complexity Issues</span>
            </div>
            <div className="mini-stat">
              <span className="mini-stat-value">{Object.keys(complexityByFile).length}</span>
              <span className="mini-stat-label">Files Affected</span>
            </div>
            <div className="mini-stat">
              <span className="mini-stat-value">{complexMethods.length}</span>
              <span className="mini-stat-label">Complex Methods</span>
            </div>
            <div className="mini-stat">
              <span className="mini-stat-value">
                {complexityFindings.filter(f => f.severity === 'CRITICAL').length}
              </span>
              <span className="mini-stat-label">Critical</span>
            </div>
          </div>
        </div>
      </div>

      {/* Complexity Scale (Educational) */}
      <div className="complexity-card">
        <h3>📊 Complexity Scale Reference</h3>
        <div className="complexity-scale">
          <div className="scale-item low">
            <span className="range">1-10</span>
            <span className="label">Low (Good)</span>
            <p>Easy to understand and test</p>
          </div>
          <div className="scale-item medium">
            <span className="range">11-20</span>
            <span className="label">Medium (Review)</span>
            <p>Consider refactoring</p>
          </div>
          <div className="scale-item high">
            <span className="range">21-50</span>
            <span className="label">High (Refactor)</span>
            <p>Difficult to test, should refactor</p>
          </div>
          <div className="scale-item extreme">
            <span className="range">50+</span>
            <span className="label">Extreme (Critical)</span>
            <p>Very hard to maintain, urgent refactor needed</p>
          </div>
        </div>
      </div>

      {/* Your Complex Methods */}
      {complexMethods.length > 0 && (
        <div className="complexity-card">
          <h3>⚠️ Most Complex Methods in YOUR Code</h3>
          <p className="card-description">
            These methods have high cyclomatic complexity and should be refactored.
          </p>
          <div className="complex-methods-list">
            {complexMethods.map((method, idx) => (
              <div key={idx} className={`complex-method-item severity-${method.severity?.toLowerCase()}`}>
                <div className="method-header">
                  <span className="method-rank">#{idx + 1}</span>
                  <span className="method-name">{method.name}</span>
                  <span className={`method-severity severity-${method.severity?.toLowerCase()}`}>
                    {method.severity}
                  </span>
                </div>
                <div className="method-location">
                  <span>📁 {shortName(method.file)}</span>
                  <span>📍 Line {method.line || '?'}</span>
                </div>
                <p className="method-message">{method.message}</p>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Files by Complexity */}
      {sortedFiles.length > 0 && (
        <div className="complexity-card">
          <h3>📁 Files with Most Complexity Issues</h3>
          <p className="card-description">
            Focus refactoring efforts on these files first.
          </p>
          <div className="files-complexity-list">
            {sortedFiles.slice(0, 10).map(([filePath, fileFindings], idx) => (
              <div key={filePath} className="file-complexity-item">
                <span className="file-rank">#{idx + 1}</span>
                <span className="file-name" title={filePath}>{shortName(filePath)}</span>
                <span className={`file-issue-count issues-${getSeverityClass(fileFindings.length)}`}>
                  {fileFindings.length} issues
                </span>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* What Increases Complexity (Educational) */}
      <div className="complexity-card">
        <h3>🔍 What Increases Complexity?</h3>
        <ul className="complexity-factors">
          <li><strong>if/else</strong> statements - Each adds 1 to complexity</li>
          <li><strong>switch/case</strong> - Each case adds 1</li>
          <li><strong>loops</strong> (for, while) - Each adds 1</li>
          <li><strong>catch</strong> blocks - Each adds 1</li>
          <li><strong>ternary operators</strong> (?:) - Each adds 1</li>
          <li><strong>logical operators</strong> (&&, ||) - Each adds 1</li>
        </ul>
      </div>

      {/* How to Reduce Complexity (Educational) */}
      <div className="complexity-card">
        <h3>💡 How to Reduce Complexity</h3>
        <div className="tips-grid">
          <div className="tip-card">
            <h4>Extract Methods</h4>
            <p>Break large methods into smaller, focused ones.</p>
          </div>
          <div className="tip-card">
            <h4>Early Returns</h4>
            <p>Use guard clauses to reduce nesting.</p>
          </div>
          <div className="tip-card">
            <h4>Polymorphism</h4>
            <p>Replace complex conditionals with polymorphic dispatch.</p>
          </div>
          <div className="tip-card">
            <h4>Strategy Pattern</h4>
            <p>Encapsulate algorithms in separate classes.</p>
          </div>
        </div>
      </div>
    </div>
  );
}

function ExamplesGallery({ findings, files }) {
  return (
    <div className="examples-gallery">
      <div className="guide-header">
        <h2>💡 Real Examples from YOUR Codebase</h2>
        <p>
          These are actual issues found in your project with exact locations.
          <strong>Highlighted lines</strong> show the problematic code.
        </p>
      </div>

      {findings.length === 0 ? (
        <div className="no-examples-message">
          <h3>✅ No Issues to Show!</h3>
          <p>Your code follows best practices. No examples of problems found!</p>
        </div>
      ) : (
        <div className="examples-list">
          {findings.slice(0, 15).map((finding, idx) => {
            const file = files.find(f => f.path === finding.filePath);
            
            return (
              <div key={finding.id || idx} className="example-card project-specific">
                <div className="example-header">
                  <span className="example-rule">{finding.ruleName || 'Code Issue'}</span>
                  <span className={`example-severity severity-${finding.severity?.toLowerCase() || 'minor'}`}>
                    {finding.severity || 'INFO'}
                  </span>
                </div>
                <p className="example-location">
                  📁 {finding.filePath} | 📍 Line {finding.startLine || '?'}-{finding.endLine || '?'}
                </p>
                <p className="example-message">{finding.message}</p>
                
                {file?.codeContent && finding.startLine && (
                  <div className="example-code-highlighted">
                    <h4>📄 Your Code (Highlighted)</h4>
                    <CodeHighlighter 
                      code={file.codeContent}
                      startLine={finding.startLine}
                      endLine={finding.endLine}
                    />
                  </div>
                )}
                
                {finding.description && (
                  <div className="example-suggestion">
                    <h4>💡 How to Improve</h4>
                    <p>{finding.description}</p>
                    {finding.suggestion && (
                      <p className="suggestion-text"><strong>Suggestion:</strong> {finding.suggestion}</p>
                    )}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}

// Component to highlight specific lines with line numbers
function CodeHighlighter({ code, startLine, endLine }) {
  const lines = code.split('\n');
  const start = Math.max(0, startLine - 3); // Show 2 lines before
  const end = Math.min(lines.length, (endLine || startLine) + 2); // Show 2 lines after
  
  return (
    <div className="code-highlighted-container">
      <div className="code-lines">
        {lines.slice(start, end).map((line, idx) => {
          const lineNumber = start + idx + 1;
          const isHighlighted = lineNumber >= startLine && lineNumber <= (endLine || startLine);
          
          return (
            <div 
              key={idx} 
              className={`code-line ${isHighlighted ? 'highlighted' : ''}`}
            >
              <span className="line-number">{lineNumber}</span>
              <span className="line-content">{line || ' '}</span>
            </div>
          );
        })}
      </div>
      {startLine && endLine && (
        <div className="highlight-legend">
          <span className="legend-marker"></span>
          <span>Lines {startLine}-{endLine} contain the issue</span>
        </div>
      )}
    </div>
  );
}

// Helper Components
function StatCard({ value, label, color = 'default' }) {
  return (
    <div className={`stat-card ${color}`}>
      <div className="stat-value">{value}</div>
      <div className="stat-label">{label}</div>
    </div>
  );
}

function BarChart({ data }) {
  return (
    <div className="bar-chart">
      {data.filter(d => d.value > 0).map(item => (
        <div key={item.label} className="bar-row">
          <span className="bar-label">{item.label}</span>
          <div className="bar">
            <div 
              className={`bar-fill ${item.color}`}
              style={{ width: `${Math.min(item.value * 10, 100)}%` }}
            >
              {item.value}
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}

function LanguageList({ files }) {
  const byLanguage = files.reduce((acc, f) => {
    acc[f.language] = (acc[f.language] || 0) + 1;
    return acc;
  }, {});

  return (
    <div className="language-list">
      {Object.entries(byLanguage).map(([lang, count]) => (
        <div key={lang} className="language-item">
          <span className="language-name">{lang}</span>
          <span className="language-count">{count} files</span>
        </div>
      ))}
    </div>
  );
}

function IssuesSection({ title, severity, findings }) {
  return (
    <div className="issues-section">
      <h3 className="severity-title">{title} ({findings.length})</h3>
      <div className="issues-list">
        {findings.map(finding => (
          <div key={finding.id} className={`finding-card ${severity}`}>
            <div className="finding-header">
              <span className="finding-rule">{finding.ruleName}</span>
              <span className={`finding-severity severity-${severity}`}>{severity.toUpperCase()}</span>
            </div>
            <p className="finding-message">{finding.message}</p>
            <div className="finding-meta">
              <span>📁 {shortName(finding.filePath)}</span>
              <span>📍 Line {finding.startLine || '?'}</span>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

// Cleanup Tab Component
function CleanupTab({ files, findings }) {
  const unusedFiles = detectUnusedFiles(files);
  
  // Group by category
  const byCategory = unusedFiles.reduce((acc, file) => {
    if (!acc[file.category]) acc[file.category] = [];
    acc[file.category].push(file);
    return acc;
  }, {});

  const totalCleanup = unusedFiles.length;
  const spaceSaved = unusedFiles.reduce((sum, f) => sum + (f.size || 0), 0);

  return (
    <div className="cleanup-tab">
      <div className="cleanup-header">
        <h2>🗑️ Cleanup Candidates</h2>
        <p>
          Files that appear to be temporary, unused, or agent-created.
          <strong> Safe to delete</strong> after reviewing.
        </p>
        <div className="cleanup-stats">
          <div className="cleanup-stat">
            <span className="stat-number">{totalCleanup}</span>
            <span className="stat-label">Files to Review</span>
          </div>
          <div className="cleanup-stat">
            <span className="stat-number">{Math.round(spaceSaved / 1024)}</span>
            <span className="stat-label">KB to Free</span>
          </div>
        </div>
      </div>

      {totalCleanup === 0 ? (
        <div className="cleanup-empty">
          <h3>✅ Clean Codebase!</h3>
          <p>No temporary or unused files detected. Great job keeping things tidy!</p>
        </div>
      ) : (
        <div className="cleanup-content">
          {/* Quick Actions */}
          <div className="cleanup-actions">
            <h3>🔧 Quick Actions</h3>
            <div className="action-buttons">
              <button className="action-btn" onClick={() => {
                const list = unusedFiles.map(f => f.path).join('\n');
                navigator.clipboard.writeText(list);
                alert('Copied file list to clipboard!');
              }}>
                📋 Copy File List
              </button>
              <button className="action-btn" onClick={() => {
                const commands = unusedFiles.map(f => `rm "${f.path}"`).join('\n');
                navigator.clipboard.writeText(commands);
                alert('Copied deletion commands to clipboard!');
              }}>
                ❌ Copy Delete Commands
              </button>
            </div>
          </div>

          {/* Temporary Files */}
          {byCategory.temporary && (
            <div className="cleanup-section">
              <h3 className="section-title temporary">
                🗑️ Temporary & Agent-Created Files ({byCategory.temporary.length})
              </h3>
              <p className="section-desc">
                These files were likely created by AI agents for temporary tasks.
                <strong> Safe to delete</strong> if no longer needed.
              </p>
              <div className="cleanup-file-list">
                {byCategory.temporary.map(file => (
                  <CleanupFileCard key={file.id} file={file} />
                ))}
              </div>
            </div>
          )}

          {/* Empty Files */}
          {byCategory.empty && (
            <div className="cleanup-section">
              <h3 className="section-title empty">
                📄 Empty Files ({byCategory.empty.length})
              </h3>
              <p className="section-desc">
                Files with no or very little content. Often created by mistake or left over from refactoring.
              </p>
              <div className="cleanup-file-list">
                {byCategory.empty.map(file => (
                  <CleanupFileCard key={file.id} file={file} />
                ))}
              </div>
            </div>
          )}

          {/* Deletion Guide */}
          <div className="cleanup-guide">
            <h3>📖 How to Clean Up</h3>
            <div className="guide-steps">
              <div className="guide-step">
                <span className="step-num">1</span>
                <div className="step-content">
                  <h4>Review the files</h4>
                  <p>Make sure they're not being used. Check for imports or references.</p>
                </div>
              </div>
              <div className="guide-step">
                <span className="step-num">2</span>
                <div className="step-content">
                  <h4>Backup if unsure</h4>
                  <p>Move to a backup folder instead of deleting immediately.</p>
                  <code>mkdir .backup && mv path/to/file .backup/</code>
                </div>
              </div>
              <div className="guide-step">
                <span className="step-num">3</span>
                <div className="step-content">
                  <h4>Delete confirmed unused files</h4>
                  <p>Remove files you're sure aren't needed.</p>
                  <code>rm path/to/file</code>
                </div>
              </div>
              <div className="guide-step">
                <span className="step-num">4</span>
                <div className="step-content">
                  <h4>Run tests</h4>
                  <p>Make sure nothing broke after cleanup.</p>
                  <code>./gradlew test</code>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

// Component for individual cleanup file cards
function CleanupFileCard({ file }) {
  return (
    <div className="cleanup-file-card">
      <div className="file-card-header">
        <span className="file-icon">{file.icon}</span>
        <div className="file-info">
          <span className="file-name" title={file.path}>{shortName(file.path)}</span>
          <span className="file-reason">{file.reason}</span>
        </div>
        <span className={`confidence-badge ${file.confidence}`}>
          {file.confidence === 'high' ? '✅ Safe' : '⚠️ Review'}
        </span>
      </div>
      <div className="file-card-footer">
        <span className="file-path">{file.path}</span>
        {file.size > 0 && (
          <span className="file-size">{Math.round(file.size / 1024)} KB</span>
        )}
        <button 
          className="delete-btn"
          onClick={() => {
            navigator.clipboard.writeText(`rm "${file.path}"`);
            alert('Delete command copied to clipboard!');
          }}
        >
          📋 Copy Delete Command
        </button>
      </div>
    </div>
  );
}

// Helper Functions
function shortName(path) {
  return path?.split(/[\\/]/).pop() || 'Unknown';
}

function getSeverityClass(count) {
  if (count >= 10) return 'critical';
  if (count >= 5) return 'major';
  return 'minor';
}

// Detect unused/temporary files
function detectUnusedFiles(files) {
  const unusedFiles = [];
  
  // Patterns for temporary/agent-created files
  const tempPatterns = [
    { pattern: /\.tmp$/i, reason: 'Temporary file', icon: '🗑️' },
    { pattern: /\.bak$/i, reason: 'Backup file', icon: '💾' },
    { pattern: /\.old$/i, reason: 'Old version', icon: '📦' },
    { pattern: /\.orig$/i, reason: 'Original file', icon: '📄' },
    { pattern: /\.backup$/i, reason: 'Backup file', icon: '💾' },
    { pattern: /^temp_/i, reason: 'Temporary file (prefix)', icon: '🗑️' },
    { pattern: /^tmp_/i, reason: 'Temp file (prefix)', icon: '🗑️' },
    { pattern: /^backup_/i, reason: 'Backup file (prefix)', icon: '💾' },
    { pattern: /^run_/i, reason: 'Agent-created runner script', icon: '▶️' },
    { pattern: /^cleanup_/i, reason: 'Agent-created cleanup script', icon: '🧹' },
    { pattern: /^setup_temp/i, reason: 'Temporary setup script', icon: '⚙️' },
    { pattern: /^fix_/i, reason: 'Agent-created fix script', icon: '🔧' },
    { pattern: /^test_agent/i, reason: 'Agent test file', icon: '🤖' },
    { pattern: /^agent_/i, reason: 'Agent-created file', icon: '🤖' },
  ];

  files.forEach(file => {
    const fileName = shortName(file.path).toLowerCase();
    const filePath = file.path.toLowerCase();
    
    // Check for temporary/agent patterns
    for (const { pattern, reason, icon } of tempPatterns) {
      if (pattern.test(fileName) || pattern.test(filePath)) {
        unusedFiles.push({
          ...file,
          reason,
          icon,
          category: 'temporary',
          confidence: 'high'
        });
        return;
      }
    }
    
    // Check for empty or near-empty files
    if ((file.codeContent?.length || 0) < 50) {
      unusedFiles.push({
        ...file,
        reason: 'Empty or near-empty file',
        icon: '📄',
        category: 'empty',
        confidence: 'medium'
      });
      return;
    }
    
    // Check for files with no code content
    if (!file.codeContent || file.codeContent.trim().length === 0) {
      unusedFiles.push({
        ...file,
        reason: 'File has no content',
        icon: '❌',
        category: 'empty',
        confidence: 'high'
      });
      return;
    }
  });

  return unusedFiles;
}

export default Results;
