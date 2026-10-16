import { useCallback, useState } from 'react';
import ReactFlow, { 
  Background, 
  Controls, 
  MiniMap,
  useNodesState,
  useEdgesState,
  MarkerType 
} from 'reactflow';
import 'reactflow/dist/style.css';
import './GraphViewer.css';

function GraphViewer({ nodes = [], edges = [], emptyMessage = 'No graph data available. Run an analysis to see dependencies.' }) {
  const [selectedNode, setSelectedNode] = useState(null);

  // Format nodes for ReactFlow
  const formattedNodes = nodes.map(node => ({
    id: node.id,
    position: node.position || { x: 0, y: 0 },
    data: { 
      label: node.label || node.id,
      type: node.type || 'default',
      language: node.language,
      issues: node.issues
    },
    type: node.type || 'default',
    style: getNodeStyle(node.type)
  }));

  // Format edges for ReactFlow
  const formattedEdges = edges.map(edge => ({
    id: edge.id || `${edge.source}-${edge.target}`,
    source: edge.source,
    target: edge.target,
    label: edge.label || 'uses',
    type: edge.type || 'default',
    markerEnd: { type: MarkerType.ArrowClosed }
  }));

  const [nodesState, setNodes, onNodesChange] = useNodesState(formattedNodes);
  const [edgesState, setEdges, onEdgesChange] = useEdgesState(formattedEdges);

  const onNodeClick = useCallback((event, node) => {
    setSelectedNode(node);
  }, []);

  if (nodes.length === 0) {
    return (
      <div className="graph-viewer-empty">
        <p>{emptyMessage}</p>
      </div>
    );
  }

  return (
    <div className="graph-viewer">
      <div className="graph-container">
        <ReactFlow
          nodes={nodesState}
          edges={edgesState}
          onNodesChange={onNodesChange}
          onEdgesChange={onEdgesChange}
          onNodeClick={onNodeClick}
          fitView
          snapToGrid
          snapGrid={[15, 15]}
          minZoom={0.1}
          maxZoom={2}
        >
          <Background color="#aaa" gap={16} />
          <Controls />
          <MiniMap 
            nodeColor={(node) => {
              switch (node.type) {
                case 'file': return '#3b82f6';
                case 'class': return '#8b5cf6';
                case 'function': return '#10b981';
                default: return '#64748b';
              }
            }}
            maskColor="rgb(240, 240, 240, 0.6)"
          />
        </ReactFlow>
      </div>

      {selectedNode && (
        <div className="node-details">
          <div className="node-details-header">
            <h4>{selectedNode.data.label}</h4>
            <button onClick={() => setSelectedNode(null)}>×</button>
          </div>
          <div className="node-details-content">
            <p><strong>Type:</strong> {selectedNode.type}</p>
            {selectedNode.data.language && (
              <p><strong>Language:</strong> {selectedNode.data.language}</p>
            )}
            {selectedNode.data.issues > 0 && (
              <p><strong>Issues:</strong> {selectedNode.data.issues}</p>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

function getNodeStyle(type) {
  const baseStyle = {
    padding: '10px 15px',
    borderRadius: '8px',
    border: '2px solid',
    fontSize: '12px',
    fontWeight: '600',
    maxWidth: '200px',
    textAlign: 'center'
  };

  switch (type) {
    case 'file':
      return { ...baseStyle, borderColor: '#3b82f6', background: '#eff6ff' };
    case 'class':
      return { ...baseStyle, borderColor: '#8b5cf6', background: '#f5f3ff' };
    case 'function':
      return { ...baseStyle, borderColor: '#10b981', background: '#ecfdf5' };
    default:
      return { ...baseStyle, borderColor: '#64748b', background: '#f8fafc' };
  }
}

export default GraphViewer;
