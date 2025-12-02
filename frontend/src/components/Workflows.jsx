import React, { useEffect, useState } from 'react';
import api from '../services/api.js';
import { useAuth } from '../contexts/AuthContext.jsx';
import { motion } from 'framer-motion';

const TRIGGER_TYPES = ['EVENT', 'SCHEDULED'];
const EVENT_TYPES = [
  'LEAD_CREATED',
  'LEAD_UPDATED',
  'DEAL_STAGE_CHANGED',
  'ACTIVITY_LOGGED',
  'TICKET_CREATED',
  'CONTACT_UPDATED',
];
const CONDITION_OPERATORS = [
  'EQUALS',
  'NOT_EQUALS',
  'GREATER_THAN',
  'LESS_THAN',
  'GREATER_OR_EQUAL',
  'LESS_OR_EQUAL',
  'CONTAINS',
  'IS_TRUE',
  'IS_FALSE',
];
const ACTION_TYPES = [
  'CREATE_TASK',
  'SEND_EMAIL',
  'UPDATE_LEAD_FIELD',
  'ASSIGN_MEMBER',
  'CHANGE_DEAL_STAGE',
  'LOG_ACTIVITY',
  'TRIGGER_WEBHOOK',
];

export default function Workflows() {
  const { user } = useAuth();
  const [workflows, setWorkflows] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [showModal, setShowModal] = useState(false);
  const [saving, setSaving] = useState(false);

  const [form, setForm] = useState({
    name: '',
    description: '',
    triggerType: 'EVENT',
    eventType: 'LEAD_CREATED',
    scheduleCron: '',
    enabled: true,
    conditions: [
      { fieldPath: 'leadScore', operator: 'GREATER_OR_EQUAL', comparisonValue: '50' },
    ],
    actions: [
      {
        actionType: 'CREATE_TASK',
        configJson: 'subject:Follow up lead;description:Lead created with high score',
      },
    ],
  });

  const loadWorkflows = async () => {
    try {
      setLoading(true);
      const res = await api.get('/workflows');
      setWorkflows(res.data || []);
    } catch (e) {
      console.error('Failed to load workflows', e);
      setError('Failed to load workflows');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadWorkflows();
  }, []);

  const handleCreate = async (e) => {
    e.preventDefault();
    try {
      setSaving(true);
      const payload = {
        name: form.name,
        description: form.description,
        triggerType: form.triggerType,
        eventType: form.triggerType === 'EVENT' ? form.eventType : null,
        scheduleCron: form.triggerType === 'SCHEDULED' ? form.scheduleCron : null,
        enabled: form.enabled,
        conditions: form.conditions,
        actions: form.actions,
      };
      await api.post('/workflows', payload);
      setShowModal(false);
      setForm({
        ...form,
        name: '',
        description: '',
      });
      await loadWorkflows();
    } catch (e) {
      console.error('Failed to create workflow', e);
      setError('Failed to create workflow');
    } finally {
      setSaving(false);
    }
  };

  const toggleWorkflow = async (workflowId, enabled) => {
    try {
      await api.post(`/workflows/${workflowId}/toggle?enabled=${!enabled}`);
      await loadWorkflows();
    } catch (e) {
      console.error('Failed to toggle workflow', e);
    }
  };

  const triggerTest = async (workflowId) => {
    try {
      await api.post(`/workflows/${workflowId}/test`, { sample: true });
      // no-op, maybe show toast later
    } catch (e) {
      console.error('Failed to test workflow', e);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-text">Workflow Automation</h1>
          <p className="text-sm text-gray-600">
            Define automation rules that react to CRM events and perform actions automatically.
          </p>
        </div>
        <button
          className="btn btn-primary btn-sm"
          onClick={() => setShowModal(true)}
        >
          New Workflow
        </button>
      </div>

      {error && <div className="text-sm text-red-600">{error}</div>}

      {loading ? (
        <div className="flex items-center justify-center h-40">
          <div className="spinner spinner-lg" />
        </div>
      ) : (
        <div className="card">
          <div className="card-content">
            {workflows.length === 0 ? (
              <p className="text-sm text-gray-500">No workflows defined yet.</p>
            ) : (
              <div className="overflow-x-auto">
                <table className="min-w-full text-sm">
                  <thead>
                    <tr className="text-left text-gray-500 border-b">
                      <th className="py-2 pr-4">Name</th>
                      <th className="py-2 pr-4">Trigger</th>
                      <th className="py-2 pr-4">Event</th>
                      <th className="py-2 pr-4">Enabled</th>
                      <th className="py-2 pr-4">Created By</th>
                      <th className="py-2 pr-4">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {workflows.map((wf) => (
                      <tr key={wf.workflowId} className="border-b last:border-b-0">
                        <td className="py-2 pr-4">
                          <div className="font-medium text-text">{wf.name}</div>
                          <div className="text-xs text-gray-500 line-clamp-2">{wf.description}</div>
                        </td>
                        <td className="py-2 pr-4 text-xs text-gray-700">{wf.triggerType}</td>
                        <td className="py-2 pr-4 text-xs text-gray-700">{wf.eventType || '-'}</td>
                        <td className="py-2 pr-4">
                          <button
                            className={`px-2 py-0.5 text-xs rounded-full border ${
                              wf.enabled
                                ? 'bg-green-50 text-green-700 border-green-200'
                                : 'bg-gray-50 text-gray-600 border-gray-200'
                            }`}
                            onClick={() => toggleWorkflow(wf.workflowId, wf.enabled)}
                          >
                            {wf.enabled ? 'Enabled' : 'Disabled'}
                          </button>
                        </td>
                        <td className="py-2 pr-4 text-xs text-gray-700">
                          {wf.createdByName}
                        </td>
                        <td className="py-2 pr-4 space-x-2 text-xs">
                          <button
                            className="px-2 py-0.5 border rounded hover:bg-gray-50"
                            onClick={() => triggerTest(wf.workflowId)}
                          >
                            Test
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}

      {showModal && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50 p-4">
          <motion.div
            initial={{ scale: 0.9, opacity: 0 }}
            animate={{ scale: 1, opacity: 1 }}
            className="bg-white rounded-2xl p-6 w-full max-w-2xl shadow-2xl max-h-[90vh] overflow-y-auto"
          >
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-semibold text-text">New Workflow</h2>
              <button
                className="text-gray-500 hover:text-gray-700"
                onClick={() => setShowModal(false)}
              >
                ✕
              </button>
            </div>

            <form onSubmit={handleCreate} className="space-y-4">
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-medium text-gray-600 mb-1">Name</label>
                  <input
                    className="input w-full"
                    value={form.name}
                    onChange={(e) => setForm({ ...form, name: e.target.value })}
                    required
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-gray-600 mb-1">Trigger Type</label>
                  <select
                    className="input w-full"
                    value={form.triggerType}
                    onChange={(e) => setForm({ ...form, triggerType: e.target.value })}
                  >
                    {TRIGGER_TYPES.map((t) => (
                      <option key={t} value={t}>
                        {t}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-medium text-gray-600 mb-1">Description</label>
                <textarea
                  className="input w-full"
                  rows={3}
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                />
              </div>

              {form.triggerType === 'EVENT' && (
                <div>
                  <label className="block text-xs font-medium text-gray-600 mb-1">Event Type</label>
                  <select
                    className="input w-full"
                    value={form.eventType}
                    onChange={(e) => setForm({ ...form, eventType: e.target.value })}
                  >
                    {EVENT_TYPES.map((t) => (
                      <option key={t} value={t}>
                        {t}
                      </option>
                    ))}
                  </select>
                </div>
              )}

              {form.triggerType === 'SCHEDULED' && (
                <div>
                  <label className="block text-xs font-medium text-gray-600 mb-1">Cron Expression</label>
                  <input
                    className="input w-full"
                    placeholder="0 */5 * * * * (every 5 minutes)"
                    value={form.scheduleCron}
                    onChange={(e) => setForm({ ...form, scheduleCron: e.target.value })}
                  />
                </div>
              )}

              <div className="flex items-center space-x-2">
                <input
                  id="wf-enabled"
                  type="checkbox"
                  checked={form.enabled}
                  onChange={(e) => setForm({ ...form, enabled: e.target.checked })}
                  className="h-4 w-4 text-primary border-gray-300 rounded"
                />
                <label htmlFor="wf-enabled" className="text-xs text-gray-700">
                  Enabled
                </label>
              </div>

              <div className="border rounded-xl p-3">
                <div className="text-xs font-semibold text-gray-700 mb-2">Condition (all must match)</div>
                {form.conditions.map((c, idx) => (
                  <div key={idx} className="grid grid-cols-1 md:grid-cols-3 gap-2 mb-2">
                    <input
                      className="input w-full"
                      placeholder="fieldPath (e.g. leadScore)"
                      value={c.fieldPath}
                      onChange={(e) => {
                        const next = [...form.conditions];
                        next[idx] = { ...next[idx], fieldPath: e.target.value };
                        setForm({ ...form, conditions: next });
                      }}
                    />
                    <select
                      className="input w-full"
                      value={c.operator}
                      onChange={(e) => {
                        const next = [...form.conditions];
                        next[idx] = { ...next[idx], operator: e.target.value };
                        setForm({ ...form, conditions: next });
                      }}
                    >
                      {CONDITION_OPERATORS.map((op) => (
                        <option key={op} value={op}>
                          {op}
                        </option>
                      ))}
                    </select>
                    <input
                      className="input w-full"
                      placeholder="Comparison value"
                      value={c.comparisonValue}
                      onChange={(e) => {
                        const next = [...form.conditions];
                        next[idx] = { ...next[idx], comparisonValue: e.target.value };
                        setForm({ ...form, conditions: next });
                      }}
                    />
                  </div>
                ))}
              </div>

              <div className="border rounded-xl p-3">
                <div className="text-xs font-semibold text-gray-700 mb-2">Actions (executed in order)</div>
                {form.actions.map((a, idx) => (
                  <div key={idx} className="grid grid-cols-1 md:grid-cols-3 gap-2 mb-2">
                    <select
                      className="input w-full"
                      value={a.actionType}
                      onChange={(e) => {
                        const next = [...form.actions];
                        next[idx] = { ...next[idx], actionType: e.target.value };
                        setForm({ ...form, actions: next });
                      }}
                    >
                      {ACTION_TYPES.map((t) => (
                        <option key={t} value={t}>
                          {t}
                        </option>
                      ))}
                    </select>
                    <textarea
                      className="input w-full md:col-span-2"
                      rows={2}
                      placeholder={
                        a.actionType === 'UPDATE_LEAD_FIELD'
                          ? 'Config (e.g. field:isVerified;value:true)'
                          : a.actionType === 'ASSIGN_MEMBER'
                          ? 'Config (e.g. memberId:123) — defaults to actor when omitted'
                          : a.actionType === 'CHANGE_DEAL_STAGE'
                          ? 'Config (e.g. stage:Closed Won)'
                          : 'Config (e.g. subject:New lead;description:Lead created)'
                      }
                      value={a.configJson}
                      onChange={(e) => {
                        const next = [...form.actions];
                        next[idx] = { ...next[idx], configJson: e.target.value };
                        setForm({ ...form, actions: next });
                      }}
                    />
                  </div>
                ))}
              </div>

              <div className="flex justify-end space-x-2 pt-2">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => setShowModal(false)}
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={saving}
                  className="btn btn-primary btn-sm"
                >
                  {saving ? 'Saving…' : 'Create Workflow'}
                </button>
              </div>
            </form>
          </motion.div>
        </div>
      )}
    </div>
  );
}