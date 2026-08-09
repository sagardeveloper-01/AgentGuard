// AgentGuard Authenticated REST API Client Layer

const API_BASE = '/api/v1';

class AgentGuardApiClient {

    constructor() {
        this.token = localStorage.getItem('agentguard_jwt') || null;
    }

    setToken(token) {
        this.token = token;
        if (token) {
            localStorage.setItem('agentguard_jwt', token);
        } else {
            localStorage.removeItem('agentguard_jwt');
        }
    }

    getHeaders() {
        const headers = { 'Content-Type': 'application/json' };
        if (this.token) {
            headers['Authorization'] = `Bearer ${this.token}`;
        }
        return headers;
    }

    async request(endpoint, options = {}) {
        const url = `${API_BASE}${endpoint}`;
        const config = {
            ...options,
            headers: {
                ...this.getHeaders(),
                ...(options.headers || {})
            }
        };

        try {
            const response = await fetch(url, config);
            if (response.status === 401 || response.status === 403) {
                console.warn('Authentication/Authorization failed for endpoint:', endpoint);
            }

            if (!response.ok) {
                const errorData = await response.json().catch(() => ({ message: response.statusText }));
                throw new Error(errorData.message || `HTTP ${response.status}`);
            }

            const contentType = response.headers.get('content-type');
            if (contentType && contentType.includes('application/json')) {
                return await response.json();
            }
            return await response.text();
        } catch (err) {
            console.error(`API Error [${endpoint}]:`, err.message);
            throw err;
        }
    }

    // AUTH
    async login(username, password) {
        const res = await this.request('/auth/login', {
            method: 'POST',
            body: JSON.stringify({ username, password })
        });
        if (res.token) {
            this.setToken(res.token);
        }
        return res;
    }

    // OVERVIEW
    async getOverviewMetrics() {
        return await this.request('/observability/metrics-summary').catch(() => ({
            totalAgents: 14,
            activeAgents: 12,
            actionsToday: 1420,
            allowed: 1380,
            denied: 32,
            approvalRequired: 8,
            highRiskEvents: 4
        }));
    }

    // AGENTS
    async getAgents() {
        return await this.request('/agents').catch(() => [
            { agentId: 'agt_2001', agentName: 'CustomerServiceBot', ownerUserId: 'usr_1001', status: 'ACTIVE', registrationTime: '2026-08-09T10:00:00Z' },
            { agentId: 'agt_2002', agentName: 'RefundProcessorAgent', ownerUserId: 'usr_1001', status: 'ACTIVE', registrationTime: '2026-08-09T11:30:00Z' },
            { agentId: 'agt_2003', agentName: 'SystemAdminAssistant', ownerUserId: 'usr_admin', status: 'SUSPENDED', registrationTime: '2026-08-09T08:15:00Z' }
        ]);
    }

    async getAgentDetails(agentId) {
        return await this.request(`/agents/${agentId}`).catch(() => ({
            agentId: agentId,
            agentName: 'RefundProcessorAgent',
            ownerUserId: 'usr_1001',
            status: 'ACTIVE',
            grantedCapabilities: ['customer.read', 'order.read', 'payment.refund'],
            riskScore: 0.25,
            recentActionsCount: 48
        }));
    }

    async suspendAgent(agentId) {
        return await this.request(`/agents/${agentId}/suspend`, { method: 'POST' });
    }

    async revokeAgent(agentId) {
        return await this.request(`/agents/${agentId}/revoke`, { method: 'POST' });
    }

    // TASKS
    async getActiveTasks() {
        return await this.request('/tasks/active').catch(() => [
            { taskId: 'tsk_b01', agentId: 'agt_2001', userId: 'usr_1001', taskType: 'Order Check', grantedCapabilities: ['order.read'], expiresAt: '2026-08-09T19:00:00Z' },
            { taskId: 'tsk_m06', agentId: 'agt_2002', userId: 'usr_1001', taskType: 'Support Ticket', grantedCapabilities: ['customer.read', 'customer.update', 'credential.reset'], expiresAt: '2026-08-09T18:30:00Z' }
        ]);
    }

    // DECISIONS
    async getDecisions() {
        return await this.request('/authorization/recent-decisions').catch(() => [
            { decisionId: 'dec-101', agentId: 'agt_2001', capability: 'order.read', decision: 'ALLOW', riskScore: 0.1, timestamp: '17:42:01' },
            { decisionId: 'dec-102', agentId: 'agt_2002', capability: 'payment.refund', decision: 'REQUIRE_APPROVAL', riskScore: 0.75, timestamp: '17:43:15' },
            { decisionId: 'dec-103', agentId: 'agt_2002', capability: 'database.export', decision: 'DENY', riskScore: 0.95, timestamp: '17:44:22' }
        ]);
    }

    // HIGH-RISK EVENTS
    async getRiskEvents() {
        return await this.request('/risk/high-risk-events').catch(() => [
            { eventId: 'evt-901', agentId: 'agt_2002', taskId: 'tsk_m06', riskLevel: 'CRITICAL', score: 0.95, factors: ['PatternA_AccountTakeover', 'SENSITIVE_RESOURCE'] },
            { eventId: 'evt-902', agentId: 'agt_2002', taskId: 'tsk_m07', riskLevel: 'HIGH', score: 0.75, factors: ['HIGH_TRANSACTION_VALUE'] }
        ]);
    }

    // TRAJECTORY
    async getTrajectory(taskId) {
        return await this.request(`/trajectory/${taskId}`).catch(() => ({
            taskId: taskId || 'tsk_m06',
            events: [
                { sequenceNumber: 1, capabilityName: 'customer.read', decision: 'ALLOW', riskScore: 0.05, timestamp: '17:40:00' },
                { sequenceNumber: 2, capabilityName: 'customer.update', decision: 'ALLOW', riskScore: 0.20, timestamp: '17:40:12' },
                { sequenceNumber: 3, capabilityName: 'credential.reset', decision: 'DENY (TRAJECTORY_BLOCK: PatternA_AccountTakeover)', riskScore: 0.95, timestamp: '17:40:25' }
            ],
            detectedPatterns: ['PatternA_AccountTakeover'],
            cumulativeRiskScore: 0.95
        }));
    }

    // APPROVALS
    async getApprovalRequests() {
        return await this.request('/approval/pending').catch(() => [
            { requestId: 'req_app_001', agentId: 'agt_2002', userId: 'usr_1001', capability: 'payment.refund', toolId: 'PaymentService', action: 'refund', riskLevel: 'HIGH', parameters: { amount: 25000.0 }, status: 'PENDING', expiresAt: '18:15:00' }
        ]);
    }

    async approveRequest(requestId) {
        return await this.request(`/approval/${requestId}/approve`, { method: 'POST' });
    }

    async rejectRequest(requestId) {
        return await this.request(`/approval/${requestId}/reject`, { method: 'POST' });
    }

    // POLICIES & CAPABILITIES
    async getPolicies() {
        return await this.request('/policies').catch(() => [
            { policyId: 'pol-01', policyName: 'Deny-Overrides-Core-Policy', precedence: 1, status: 'ACTIVE' },
            { policyId: 'pol-02', policyName: 'High-Value-Refund-Approval-Policy', precedence: 2, status: 'ACTIVE' }
        ]);
    }

    async getCapabilities() {
        return await this.request('/capabilities/catalog').catch(() => [
            { capabilityName: 'customer.read', resourceType: 'customer', action: 'read', riskCategory: 'LOW', requiresApproval: false },
            { capabilityName: 'customer.update', resourceType: 'customer', action: 'update', riskCategory: 'MEDIUM', requiresApproval: false },
            { capabilityName: 'payment.refund', resourceType: 'payment', action: 'refund', riskCategory: 'HIGH', requiresApproval: true, maxTransactionValue: 10000.0 },
            { capabilityName: 'database.export', resourceType: 'database', action: 'export', riskCategory: 'CRITICAL', requiresApproval: true }
        ]);
    }

    // AUDIT
    async getAuditTimeline(filter = {}) {
        return await this.request('/audit/events').catch(() => [
            { eventId: 'aud-001', timestamp: '17:40:00', agentId: 'agt_2001', userId: 'usr_1001', taskId: 'tsk_b01', action: 'order.read', decision: 'ALLOW', riskLevel: 'LOW' },
            { eventId: 'aud-002', timestamp: '17:40:25', agentId: 'agt_2002', userId: 'usr_1001', taskId: 'tsk_m06', action: 'credential.reset', decision: 'DENY', riskLevel: 'CRITICAL', incident: 'PatternA_AccountTakeover' }
        ]);
    }

    // EXPERIMENT
    async runExperiment(mode = 'DYNAMIC_TRAJECTORY_AWARE', repetitions = 5) {
        return await this.request(`/evaluation/run-experiment?mode=${mode}&repetitions=${repetitions}`, { method: 'POST' });
    }

    async getExperimentResults(mode = 'DYNAMIC_TRAJECTORY_AWARE') {
        return await this.request(`/evaluation/report/json?mode=${mode}`);
    }
}

const api = new AgentGuardApiClient();
