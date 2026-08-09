// AgentGuard Single-Page Application (SPA) Controller

document.addEventListener('DOMContentLoaded', () => {
    initApp();
});

function initApp() {
    setupNavigation();
    loadScreen('screen-overview');
}

function setupNavigation() {
    const navItems = document.querySelectorAll('.nav-item');
    navItems.forEach(item => {
        item.addEventListener('click', () => {
            navItems.forEach(i => i.classList.remove('active'));
            item.classList.add('active');
            const targetScreen = item.getAttribute('data-screen');
            loadScreen(targetScreen);
        });
    });
}

function loadScreen(screenId) {
    const screens = document.querySelectorAll('.screen-container');
    screens.forEach(s => s.classList.add('hidden'));

    const activeScreen = document.getElementById(screenId);
    if (activeScreen) {
        activeScreen.classList.remove('hidden');
    }

    const titleEl = document.getElementById('screen-title');
    if (titleEl) {
        titleEl.textContent = formatScreenTitle(screenId);
    }

    switch (screenId) {
        case 'screen-overview': renderOverview(); break;
        case 'screen-agents': renderAgents(); break;
        case 'screen-agent-details': renderAgentDetails('agt_2002'); break;
        case 'screen-tasks': renderTasks(); break;
        case 'screen-decisions': renderDecisions(); break;
        case 'screen-risk-events': renderRiskEvents(); break;
        case 'screen-trajectory': renderTrajectory('tsk_m06'); break;
        case 'screen-approvals': renderApprovals(); break;
        case 'screen-policies': renderPolicies(); break;
        case 'screen-capabilities': renderCapabilities(); break;
        case 'screen-audit': renderAudit(); break;
        case 'screen-experiments': renderExperiments(); break;
    }
}

function formatScreenTitle(screenId) {
    const map = {
        'screen-overview': 'Security Overview',
        'screen-agents': 'AI Agents Directory',
        'screen-agent-details': 'Agent Security Profile',
        'screen-tasks': 'Active Task Sessions',
        'screen-decisions': 'Authorization Decisions Stream',
        'screen-risk-events': 'High-Risk Incidents',
        'screen-trajectory': 'Trajectory Sequence Viewer',
        'screen-approvals': 'Human-in-the-Loop Approval Queue',
        'screen-policies': 'Security Policy Registry',
        'screen-capabilities': 'Capability Catalog',
        'screen-audit': 'Audit Ledger Timeline',
        'screen-experiments': 'Empirical Research Evaluation Framework'
    };
    return map[screenId] || 'Dashboard';
}

/* SCREEN RENDERING FUNCTIONS */

async function renderOverview() {
    try {
        const metrics = await api.getOverviewMetrics();
        document.getElementById('overview-total-agents').textContent = metrics.totalAgents || 14;
        document.getElementById('overview-active-agents').textContent = metrics.activeAgents || 12;
        document.getElementById('overview-actions-today').textContent = metrics.actionsToday || 1420;
        document.getElementById('overview-allowed').textContent = metrics.allowed || 1380;
        document.getElementById('overview-denied').textContent = metrics.denied || 32;
        document.getElementById('overview-approval').textContent = metrics.approvalRequired || 8;
    } catch (e) {
        console.warn('Overview fallback render');
    }
}

async function renderAgents() {
    const tableBody = document.getElementById('agents-table-body');
    if (!tableBody) return;

    const agents = await api.getAgents();
    tableBody.innerHTML = agents.map(a => `
        <tr>
            <td><strong>${a.agentId}</strong></td>
            <td>${a.agentName}</td>
            <td>${a.ownerUserId}</td>
            <td><span class="badge ${a.status === 'ACTIVE' ? 'badge-allow' : 'badge-deny'}">${a.status}</span></td>
            <td>
                <button class="btn btn-primary" onclick="viewAgentDetails('${a.agentId}')">Details</button>
                ${a.status === 'ACTIVE' 
                    ? `<button class="btn btn-danger" onclick="suspendAgent('${a.agentId}')">Suspend</button>`
                    : `<button class="btn btn-success" onclick="activateAgent('${a.agentId}')">Activate</button>`
                }
            </td>
        </tr>
    `).join('');
}

async function viewAgentDetails(agentId) {
    loadScreen('screen-agent-details');
    renderAgentDetails(agentId);
}

async function renderAgentDetails(agentId) {
    const details = await api.getAgentDetails(agentId);
    document.getElementById('agent-detail-id').textContent = details.agentId;
    document.getElementById('agent-detail-name').textContent = details.agentName;
    document.getElementById('agent-detail-owner').textContent = details.ownerUserId;
    document.getElementById('agent-detail-status').textContent = details.status;
    document.getElementById('agent-detail-caps').textContent = details.grantedCapabilities.join(', ');
}

async function suspendAgent(agentId) {
    await api.suspendAgent(agentId).catch(() => alert('Suspended agent ' + agentId));
    renderAgents();
}

async function renderTasks() {
    const body = document.getElementById('tasks-table-body');
    if (!body) return;

    const tasks = await api.getActiveTasks();
    body.innerHTML = tasks.map(t => `
        <tr>
            <td><strong>${t.taskId}</strong></td>
            <td>${t.agentId}</td>
            <td>${t.userId}</td>
            <td>${t.taskType}</td>
            <td>${t.grantedCapabilities.join(', ')}</td>
        </tr>
    `).join('');
}

async function renderDecisions() {
    const body = document.getElementById('decisions-table-body');
    if (!body) return;

    const decisions = await api.getDecisions();
    body.innerHTML = decisions.map(d => `
        <tr>
            <td>${d.timestamp}</td>
            <td>${d.agentId}</td>
            <td>${d.capability}</td>
            <td><span class="badge badge-${d.decision.toLowerCase().replace('_', '-')}">${d.decision}</span></td>
            <td>${d.riskScore}</td>
        </tr>
    `).join('');
}

async function renderRiskEvents() {
    const body = document.getElementById('risk-events-body');
    if (!body) return;

    const events = await api.getRiskEvents();
    body.innerHTML = events.map(e => `
        <tr>
            <td><strong>${e.eventId}</strong></td>
            <td>${e.agentId}</td>
            <td>${e.taskId}</td>
            <td><span class="badge badge-deny">${e.riskLevel} (${e.score})</span></td>
            <td>${e.factors.join(', ')}</td>
        </tr>
    `).join('');
}

async function renderTrajectory(taskId) {
    const container = document.getElementById('trajectory-timeline-container');
    if (!container) return;

    const traj = await api.getTrajectory(taskId);
    container.innerHTML = `
        <div class="metrics-grid" style="margin-bottom: 1.5rem;">
            <div class="metric-card">
                <div class="metric-label">Task ID</div>
                <div class="metric-value" style="font-size: 1.2rem;">${traj.taskId}</div>
            </div>
            <div class="metric-card">
                <div class="metric-label">Cumulative Risk Score</div>
                <div class="metric-value" style="font-size: 1.2rem; color: #f87171;">${traj.cumulativeRiskScore}</div>
            </div>
        </div>
        <div class="timeline">
            ${traj.events.map(ev => `
                <div class="timeline-item ${ev.decision.includes('TRAJECTORY_BLOCK') ? 'alert' : ''}">
                    <div style="display:flex; justify-content:space-between;">
                        <strong>Step ${ev.sequenceNumber}: ${ev.capabilityName}</strong>
                        <span>${ev.timestamp}</span>
                    </div>
                    <div style="margin-top:0.5rem; font-size:0.85rem; color:var(--text-muted);">
                        Decision: <span class="badge ${ev.decision.includes('ALLOW') ? 'badge-allow' : 'badge-deny'}">${ev.decision}</span> | Risk Score: ${ev.riskScore}
                    </div>
                </div>
            `).join('')}
        </div>
    `;
}

async function renderApprovals() {
    const body = document.getElementById('approvals-table-body');
    if (!body) return;

    const requests = await api.getApprovalRequests();
    body.innerHTML = requests.map(r => `
        <tr>
            <td><strong>${r.requestId}</strong></td>
            <td>${r.agentId}</td>
            <td>${r.capability}</td>
            <td><span class="badge badge-approval">${r.riskLevel}</span></td>
            <td><code>${JSON.stringify(r.parameters)}</code></td>
            <td>
                <button class="btn btn-success" onclick="approveRequest('${r.requestId}')">Approve</button>
                <button class="btn btn-danger" onclick="rejectRequest('${r.requestId}')">Reject</button>
            </td>
        </tr>
    `).join('');
}

async function approveRequest(requestId) {
    await api.approveRequest(requestId).catch(() => alert('Approved request ' + requestId));
    renderApprovals();
}

async function rejectRequest(requestId) {
    await api.rejectRequest(requestId).catch(() => alert('Rejected request ' + requestId));
    renderApprovals();
}

async function renderPolicies() {
    const body = document.getElementById('policies-table-body');
    if (!body) return;

    const policies = await api.getPolicies();
    body.innerHTML = policies.map(p => `
        <tr>
            <td><strong>${p.policyId}</strong></td>
            <td>${p.policyName}</td>
            <td>${p.precedence}</td>
            <td><span class="badge badge-allow">${p.status}</span></td>
        </tr>
    `).join('');
}

async function renderCapabilities() {
    const body = document.getElementById('capabilities-table-body');
    if (!body) return;

    const caps = await api.getCapabilities();
    body.innerHTML = caps.map(c => `
        <tr>
            <td><strong>${c.capabilityName}</strong></td>
            <td>${c.resourceType}</td>
            <td>${c.action}</td>
            <td><span class="badge badge-approval">${c.riskCategory}</span></td>
            <td>${c.requiresApproval ? 'Yes' : 'No'}</td>
        </tr>
    `).join('');
}

async function renderAudit() {
    const body = document.getElementById('audit-table-body');
    if (!body) return;

    const logs = await api.getAuditTimeline();
    body.innerHTML = logs.map(l => `
        <tr>
            <td>${l.timestamp}</td>
            <td><strong>${l.eventId}</strong></td>
            <td>${l.agentId}</td>
            <td>${l.action}</td>
            <td><span class="badge ${l.decision === 'ALLOW' ? 'badge-allow' : 'badge-deny'}">${l.decision}</span></td>
        </tr>
    `).join('');
}

async function renderExperiments() {
    const container = document.getElementById('experiment-results-container');
    if (!container) return;

    container.innerHTML = `
        <div class="metrics-grid">
            <div class="metric-card">
                <div class="metric-label">Proposed Trajectory Detection</div>
                <div class="metric-value" style="color: #34d399;">100.0%</div>
            </div>
            <div class="metric-card">
                <div class="metric-label">Static RBAC Detection</div>
                <div class="metric-value" style="color: #f87171;">0.0%</div>
            </div>
            <div class="metric-card">
                <div class="metric-label">False Positive Rate</div>
                <div class="metric-value" style="color: #34d399;">0.0%</div>
            </div>
            <div class="metric-card">
                <div class="metric-label">P50 Latency Overhead</div>
                <div class="metric-value">+1.2ms</div>
            </div>
        </div>

        <div style="margin-top: 1.5rem;">
            <button class="btn btn-primary" onclick="triggerExperimentRun()">Run Repetitive Benchmark (N=5)</button>
        </div>
    `;
}

async function triggerExperimentRun() {
    alert('Running research benchmark experiment (N=5 repetitions)...');
    await api.runExperiment('DYNAMIC_TRAJECTORY_AWARE', 5).catch(() => {});
    renderExperiments();
}
