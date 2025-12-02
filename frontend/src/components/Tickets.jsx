import React, { useEffect, useState } from 'react';
import { useAuth } from '../contexts/AuthContext.jsx';
import api from '../services/api.js';
import { motion } from 'framer-motion';
import { Ticket, AlertTriangle, CheckCircle2, Clock, Filter, Plus, MessageCircle, User, Calendar, ArrowRight, X } from 'lucide-react';
import toast from 'react-hot-toast';

function formatDateTime(value) {
  if (!value) return '';
  try {
    return new Date(value).toLocaleString();
  } catch {
    return '';
  }
}

export default function Tickets() {
  const { user } = useAuth();
  const [tickets, setTickets] = useState([]);
  const [priorities, setPriorities] = useState([]);
  const [statuses, setStatuses] = useState([]);
  const [categories, setCategories] = useState([]);
  const [members, setMembers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [showModal, setShowModal] = useState(false);
  const [selectedTicket, setSelectedTicket] = useState(null);
  const [commentText, setCommentText] = useState('');
  const [filterStatus, setFilterStatus] = useState('');
  const [filterPriority, setFilterPriority] = useState('');

  const [form, setForm] = useState({
    title: '',
    description: '',
    categoryId: '',
    priorityId: '',
    statusId: '',
    dueAt: '',
  });

  useEffect(() => {
    const load = async () => {
      try {
        setLoading(true);
        setError(null);
        const [ticketsRes, prioritiesRes, statusesRes, categoriesRes, membersRes] = await Promise.all([
          api.get('/tickets'),
          api.get('/tickets/priorities'),
          api.get('/tickets/statuses'),
          api.get('/tickets/categories'),
          api.get('/members'),
        ]);
        setTickets(ticketsRes.data || []);
        setPriorities(prioritiesRes.data || []);
        setStatuses(statusesRes.data || []);
        setCategories(categoriesRes.data || []);
        setMembers(membersRes.data || []);
      } catch (e) {
        console.error('Failed to load tickets', e);
        setError('Failed to load tickets');
      } finally {
        setLoading(false);
      }
    };
    load();
  }, []);

  const filteredTickets = tickets.filter((t) => {
    const statusOk = !filterStatus || t.statusName === filterStatus;
    const priorityOk = !filterPriority || t.priorityName === filterPriority;
    return statusOk && priorityOk;
  });

  const openModal = () => {
    setForm({ title: '', description: '', categoryId: '', priorityId: '', statusId: '', dueAt: '' });
    setSelectedTicket(null);
    setShowModal(true);
  };

  const submitTicket = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        title: form.title,
        description: form.description,
        categoryId: form.categoryId || null,
        priorityId: form.priorityId || null,
        statusId: form.statusId || null,
        dueAt: form.dueAt ? new Date(form.dueAt).toISOString() : null,
      };
      await api.post('/tickets', payload);
      toast.success('Ticket created');
      setShowModal(false);
      const res = await api.get('/tickets');
      setTickets(res.data || []);
    } catch (e) {
      console.error('Failed to create ticket', e);
      toast.error('Failed to create ticket');
    }
  };

  const loadTicket = async (ticketId) => {
    try {
      const res = await api.get(`/tickets/${ticketId}`);
      setSelectedTicket(res.data);
      setCommentText('');
    } catch (e) {
      console.error('Failed to load ticket', e);
      toast.error('Failed to load ticket');
    }
  };

  const submitComment = async (e) => {
    e.preventDefault();
    if (!selectedTicket || !commentText.trim()) return;
    try {
      const payload = { body: commentText, internal: false };
      await api.post(`/tickets/${selectedTicket.ticketId}/comments`, payload);
      toast.success('Comment added');
      await loadTicket(selectedTicket.ticketId);
    } catch (e) {
      console.error('Failed to add comment', e);
      toast.error('Failed to add comment');
    }
  };

  const assignTicket = async (ticketId, assigneeId) => {
    try {
      await api.post(`/tickets/${ticketId}/assign?assigneeId=${assigneeId}`);
      toast.success('Ticket assigned');
      const res = await api.get('/tickets');
      setTickets(res.data || []);
      if (selectedTicket && selectedTicket.ticketId === ticketId) {
        await loadTicket(ticketId);
      }
    } catch (e) {
      console.error('Failed to assign ticket', e);
      toast.error('Failed to assign ticket');
    }
  };

  const changeStatus = async (ticketId, statusName) => {
    try {
      await api.post(`/tickets/${ticketId}/status?status=${encodeURIComponent(statusName)}`);
      toast.success('Status updated');
      const res = await api.get('/tickets');
      setTickets(res.data || []);
      if (selectedTicket && selectedTicket.ticketId === ticketId) {
        await loadTicket(ticketId);
      }
    } catch (e) {
      console.error('Failed to update status', e);
      toast.error('Failed to update status');
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="spinner spinner-lg" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <motion.div
        initial={{ opacity: 0, y: -20 }}
        animate={{ opacity: 1, y: 0 }}
        className="flex flex-col sm:flex-row sm:items-center sm:justify-between"
      >
        <div className="flex items-center space-x-3">
          <div className="p-3 bg-gradient-to-br from-primary-100 to-primary-200 rounded-xl shadow-lg">
            <Ticket className="h-6 w-6 text-primary-600" />
          </div>
          <div>
            <h1 className="text-3xl font-bold text-text">Support Tickets</h1>
            <p className="text-gray-600">Track and resolve customer issues</p>
          </div>
        </div>
        <button
          onClick={openModal}
          className="btn btn-primary mt-4 sm:mt-0 flex items-center"
        >
          <Plus className="h-4 w-4 mr-2" />
          New Ticket
        </button>
      </motion.div>

      {error && <div className="text-sm text-red-600">{error}</div>}

      {/* Filters */}
      <div className="card">
        <div className="card-content flex flex-col sm:flex-row gap-4">
          <div className="flex items-center space-x-2">
            <Filter className="h-4 w-4 text-gray-400" />
            <select
              className="input"
              value={filterStatus}
              onChange={(e) => setFilterStatus(e.target.value)}
            >
              <option value="">All Statuses</option>
              {statuses.map((s) => (
                <option key={s.statusId} value={s.name}>{s.name}</option>
              ))}
            </select>
          </div>
          <div className="flex items-center space-x-2">
            <Filter className="h-4 w-4 text-gray-400" />
            <select
              className="input"
              value={filterPriority}
              onChange={(e) => setFilterPriority(e.target.value)}
            >
              <option value="">All Priorities</option>
              {priorities.map((p) => (
                <option key={p.priorityId} value={p.name}>{p.name}</option>
              ))}
            </select>
          </div>
        </div>
      </div>

      {/* Tickets list + detail */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* List */}
        <div className="lg:col-span-2 card">
          <div className="card-content space-y-3">
            {filteredTickets.length === 0 ? (
              <p className="text-sm text-gray-500">No tickets found.</p>
            ) : (
              filteredTickets.map((t) => {
                const overdue = t.dueAt && !t.closedState && new Date(t.dueAt) < new Date();
                return (
                  <button
                    key={t.ticketId}
                    onClick={() => loadTicket(t.ticketId)}
                    className={`w-full text-left border rounded-xl px-4 py-3 flex items-start justify-between hover:bg-gray-50 ${
                      selectedTicket && selectedTicket.ticketId === t.ticketId ? 'border-primary-400 bg-primary-50' : 'border-gray-200'
                    }`}
                  >
                    <div>
                      <div className="flex items-center space-x-2 mb-1">
                        <span className="font-medium text-text">{t.title}</span>
                        {overdue && (
                          <span className="inline-flex items-center text-xs text-red-600">
                            <AlertTriangle className="h-3 w-3 mr-1" /> Overdue
                          </span>
                        )}
                      </div>
                      <div className="flex flex-wrap items-center gap-2 text-xs text-gray-600">
                        <span className="inline-flex items-center px-2 py-0.5 rounded-full bg-gray-100">
                          <Clock className="h-3 w-3 mr-1" />
                          {t.statusName}
                        </span>
                        {t.priorityName && (
                          <span className="inline-flex items-center px-2 py-0.5 rounded-full bg-indigo-50 text-indigo-700">
                            {t.priorityName}
                          </span>
                        )}
                        {t.assigneeName && (
                          <span className="inline-flex items-center px-2 py-0.5 rounded-full bg-gray-100">
                            <User className="h-3 w-3 mr-1" />
                            {t.assigneeName}
                          </span>
                        )}
                      </div>
                    </div>
                    <div className="text-xs text-gray-500 flex flex-col items-end">
                      {t.dueAt && (
                        <span>
                          SLA: {formatDateTime(t.dueAt)}
                        </span>
                      )}
                      <span>Created: {formatDateTime(t.createdAt)}</span>
                    </div>
                  </button>
                );
              })
            )}
          </div>
        </div>

        {/* Detail */}
        <div className="card">
          <div className="card-content space-y-4">
            {!selectedTicket ? (
              <div className="text-sm text-gray-500">Select a ticket to view details.</div>
            ) : (
              <>
                <div className="flex items-start justify-between">
                  <div>
                    <h2 className="text-lg font-semibold text-text mb-1">{selectedTicket.title}</h2>
                    <div className="flex flex-wrap items-center gap-2 text-xs text-gray-600">
                      <span className="inline-flex items-center px-2 py-0.5 rounded-full bg-gray-100">
                        <Clock className="h-3 w-3 mr-1" />
                        {selectedTicket.statusName}
                      </span>
                      {selectedTicket.priorityName && (
                        <span className="inline-flex items-center px-2 py-0.5 rounded-full bg-indigo-50 text-indigo-700">
                          {selectedTicket.priorityName}
                        </span>
                      )}
                      {selectedTicket.categoryName && (
                        <span className="inline-flex items-center px-2 py-0.5 rounded-full bg-gray-100">
                          {selectedTicket.categoryName}
                        </span>
                      )}
                    </div>
                  </div>
                </div>
                {selectedTicket.description && (
                  <p className="text-sm text-gray-700">{selectedTicket.description}</p>
                )}

                <div className="text-xs text-gray-500 space-y-1">
                  <div className="flex items-center">
                    <User className="h-3 w-3 mr-1" />
                    <span>Requester: {selectedTicket.requesterName}</span>
                  </div>
                  {selectedTicket.assigneeName && (
                    <div className="flex items-center">
                      <User className="h-3 w-3 mr-1" />
                      <span>Assignee: {selectedTicket.assigneeName}</span>
                    </div>
                  )}
                  {selectedTicket.dueAt && (
                    <div className="flex items-center">
                      <Calendar className="h-3 w-3 mr-1" />
                      <span>SLA Due: {formatDateTime(selectedTicket.dueAt)}</span>
                    </div>
                  )}
                </div>

                {/* Assignee & status controls (for internal users) */}
                {(user?.role === 'Admin' || user?.role === 'Manager' || user?.role === 'Sales Rep') && (
                  <div className="space-y-2">
                    <div className="flex items-center space-x-2">
                      <span className="text-xs text-gray-500">Assign to:</span>
                      <select
                        className="input text-xs"
                        value={selectedTicket.assigneeId || ''}
                        onChange={(e) => assignTicket(selectedTicket.ticketId, e.target.value)}
                      >
                        <option value="">Unassigned</option>
                        {members.map((m) => (
                          <option key={m.memberId} value={m.memberId}>{m.name}</option>
                        ))}
                      </select>
                    </div>
                    <div className="flex items-center space-x-2">
                      <span className="text-xs text-gray-500">Change status:</span>
                      <select
                        className="input text-xs"
                        value={selectedTicket.statusName || ''}
                        onChange={(e) => changeStatus(selectedTicket.ticketId, e.target.value)}
                      >
                        {statuses.map((s) => (
                          <option key={s.statusId} value={s.name}>{s.name}</option>
                        ))}
                      </select>
                    </div>
                  </div>
                )}

                {/* Comments */}
                <div className="border-t pt-3 space-y-2">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center space-x-2">
                      <MessageCircle className="h-4 w-4 text-gray-500" />
                      <span className="text-sm font-medium text-gray-700">Comments</span>
                    </div>
                  </div>
                  <div className="space-y-2 max-h-40 overflow-y-auto">
                    {(!selectedTicket.comments || selectedTicket.comments.length === 0) && (
                      <p className="text-xs text-gray-500">No comments yet.</p>
                    )}
                    {selectedTicket.comments && selectedTicket.comments.map((c) => (
                      <div key={c.commentId} className="border rounded-lg px-2 py-1 text-xs">
                        <div className="flex items-center justify-between mb-1">
                          <span className="font-medium text-gray-700">{c.authorName}</span>
                          <span className="text-gray-400">{formatDateTime(c.createdAt)}</span>
                        </div>
                        <p className="text-gray-700">{c.body}</p>
                      </div>
                    ))}
                  </div>
                  <form onSubmit={submitComment} className="flex items-center space-x-2 pt-1">
                    <input
                      className="input text-xs flex-1"
                      placeholder="Add a comment..."
                      value={commentText}
                      onChange={(e) => setCommentText(e.target.value)}
                    />
                    <button type="submit" className="btn btn-primary btn-sm">
                      Send
                    </button>
                  </form>
                </div>
              </>
            )}
          </div>
        </div>
      </div>

      {/* Create ticket modal */}
      {showModal && (
        <div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
          <div className="bg-white rounded-2xl p-6 w-full max-w-xl max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-semibold text-text">New Ticket</h2>
              <button
                className="text-gray-500 hover:text-gray-700"
                onClick={() => setShowModal(false)}
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <form onSubmit={submitTicket} className="space-y-4">
              <div>
                <label className="label">Title</label>
                <input
                  className="input"
                  value={form.title}
                  onChange={(e) => setForm({ ...form, title: e.target.value })}
                  required
                />
              </div>
              <div>
                <label className="label">Description</label>
                <textarea
                  className="input"
                  rows={3}
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                />
              </div>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label className="label">Category</label>
                  <select
                    className="input"
                    value={form.categoryId}
                    onChange={(e) => setForm({ ...form, categoryId: e.target.value })}
                  >
                    <option value="">Default (General)</option>
                    {categories.map((c) => (
                      <option key={c.categoryId} value={c.categoryId}>{c.name}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="label">Priority</label>
                  <select
                    className="input"
                    value={form.priorityId}
                    onChange={(e) => setForm({ ...form, priorityId: e.target.value })}
                  >
                    <option value="">Default (Medium)</option>
                    {priorities.map((p) => (
                      <option key={p.priorityId} value={p.priorityId}>{p.name}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="label">Status</label>
                  <select
                    className="input"
                    value={form.statusId}
                    onChange={(e) => setForm({ ...form, statusId: e.target.value })}
                  >
                    <option value="">Default (Open)</option>
                    {statuses.map((s) => (
                      <option key={s.statusId} value={s.statusId}>{s.name}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="label">Due At (optional)</label>
                  <input
                    type="datetime-local"
                    className="input"
                    value={form.dueAt}
                    onChange={(e) => setForm({ ...form, dueAt: e.target.value })}
                  />
                </div>
              </div>
              <div className="flex justify-end space-x-2 pt-2">
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => setShowModal(false)}
                >
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary btn-sm">
                  Create Ticket
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}