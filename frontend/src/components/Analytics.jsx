import React, { useEffect, useState } from 'react';
import api from '../services/api.js';
import { motion } from 'framer-motion';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
} from 'recharts';

function formatCurrency(amount) {
  if (amount == null) return '₹0';
  try {
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      maximumFractionDigits: 0,
    }).format(Number(amount));
  } catch {
    return `₹${amount}`;
  }
}

const STAGE_COLORS = [
  '#2563EB',
  '#16A34A',
  '#F97316',
  '#DC2626',
  '#9333EA',
  '#0891B2',
];

export default function Analytics() {
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [leadSummary, setLeadSummary] = useState([]);
  const [dealSummary, setDealSummary] = useState([]);
  const [stageDist, setStageDist] = useState([]);
  const [forecast, setForecast] = useState(null);

  useEffect(() => {
    const load = async () => {
      try {
        setLoading(true);
        setError(null);

        const [leadRes, dealRes, stageRes, forecastRes] = await Promise.all([
          api.get('/leads/summary').catch(() => ({ data: [] })),
          api.get('/deals/summary').catch(() => ({ data: [] })),
          api.get('/deals/stages').catch(() => ({ data: [] })),
          api.get('/forecast').catch(() => ({ data: null })),
        ]);

        setLeadSummary(Array.isArray(leadRes.data) ? leadRes.data : []);
        setDealSummary(Array.isArray(dealRes.data) ? dealRes.data : []);
        setStageDist(Array.isArray(stageRes.data) ? stageRes.data : []);
        setForecast(forecastRes.data || null);
      } catch (e) {
        console.error('Failed to load analytics', e);
        setError('Failed to load analytics');
      } finally {
        setLoading(false);
      }
    };

    load();
  }, []);

  const monthlyPipelineData = (() => {
    const map = new Map();
    (dealSummary || []).forEach((d) => {
      const key = `${d.year}-${String(d.month).padStart(2, '0')}`;
      const row = map.get(key) || { name: key, deals: 0, leads: 0 };
      row.deals = d.dealCount;
      map.set(key, row);
    });
    (leadSummary || []).forEach((l) => {
      const key = `${l.year}-${String(l.month).padStart(2, '0')}`;
      const row = map.get(key) || { name: key, deals: 0, leads: 0 };
      row.leads = l.leadCount;
      map.set(key, row);
    });
    return Array.from(map.values()).sort((a, b) => a.name.localeCompare(b.name));
  })();

  const stagePieData = (stageDist || []).map((s, idx) => ({
    name: s.stage || 'Unknown',
    value: s.count,
    color: STAGE_COLORS[idx % STAGE_COLORS.length],
  }));

  const monthlyForecastData = (forecast?.monthly || []).map((m) => ({
    name: m.month,
    weighted: Number(m.weightedAmount),
  }));

  const ownerForecastData = (forecast?.byOwner || []).map((o) => ({
    name: o.memberName || `User ${o.memberId}`,
    open: Number(o.openAmount || 0),
    weighted: Number(o.weightedPipeline || 0),
  }));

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
        <div>
          <h1 className="text-3xl font-bold text-text">Analytics & Forecast</h1>
          <p className="text-gray-600 mt-1">
            Understand your pipeline health, lead conversion, and team performance.
          </p>
        </div>
      </motion.div>

      {error && <div className="text-sm text-red-600">{error}</div>}

      {/* Forecast summary cards */}
      {forecast && (
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.1 }}
          className="grid grid-cols-1 md:grid-cols-4 gap-6"
        >
          <div className="card">
            <div className="card-content">
              <p className="text-sm text-gray-600">Open Pipeline</p>
              <p className="text-2xl font-bold text-text mt-1">{formatCurrency(forecast.totalOpenAmount)}</p>
            </div>
          </div>
          <div className="card">
            <div className="card-content">
              <p className="text-sm text-gray-600">Weighted Pipeline</p>
              <p className="text-2xl font-bold text-text mt-1">{formatCurrency(forecast.weightedPipeline)}</p>
            </div>
          </div>
          <div className="card">
            <div className="card-content">
              <p className="text-sm text-gray-600">Best Case</p>
              <p className="text-2xl font-bold text-text mt-1">{formatCurrency(forecast.bestCase)}</p>
            </div>
          </div>
          <div className="card">
            <div className="card-content">
              <p className="text-sm text-gray-600">Worst Case</p>
              <p className="text-2xl font-bold text-text mt-1">{formatCurrency(forecast.worstCase)}</p>
            </div>
          </div>
        </motion.div>
      )}

      {/* Charts row 1: Leads/Deals + Stage distribution */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.2 }}
          className="card"
        >
          <div className="card-header">
            <h3 className="card-title">Lead & Deal Volume</h3>
            <p className="card-description">Monthly created leads and deals</p>
          </div>
          <div className="card-content">
            <div className="h-80">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={monthlyPipelineData}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                  <XAxis dataKey="name" stroke="#6b7280" />
                  <YAxis stroke="#6b7280" />
                  <Tooltip
                    contentStyle={{
                      backgroundColor: 'white',
                      border: '1px solid #e5e7eb',
                      borderRadius: '12px',
                      boxShadow: '0 10px 15px -3px rgba(0, 0, 0, 0.1)',
                    }}
                  />
                  <Legend />
                  <Bar dataKey="leads" name="Leads" fill="#4DA3FF" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="deals" name="Deals" fill="#4FE0C1" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
        </motion.div>

        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ delay: 0.25 }}
          className="card"
        >
          <div className="card-header">
            <h3 className="card-title">Deal Stage Distribution</h3>
            <p className="card-description">Current pipeline by stage</p>
          </div>
          <div className="card-content">
            <div className="h-80">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={stagePieData}
                    cx="50%"
                    cy="50%"
                    innerRadius={60}
                    outerRadius={100}
                    paddingAngle={5}
                    dataKey="value"
                  >
                    {stagePieData.map((entry, index) => (
                      <Cell key={`cell-${index}`} fill={entry.color} />
                    ))}
                  </Pie>
                  <Tooltip
                    contentStyle={{
                      backgroundColor: 'white',
                      border: '1px solid #e5e7eb',
                      borderRadius: '12px',
                      boxShadow: '0 10px 15px -3px rgba(0, 0, 0, 0.1)',
                    }}
                  />
                </PieChart>
              </ResponsiveContainer>
            </div>
            <div className="grid grid-cols-2 gap-4 mt-4">
              {stagePieData.map((item, idx) => (
                <div key={idx} className="flex items-center">
                  <span
                    className="w-3 h-3 rounded-full mr-2 shadow-sm"
                    style={{ backgroundColor: item.color }}
                  />
                  <span className="text-sm text-gray-600">
                    {item.name} ({item.value})
                  </span>
                </div>
              ))}
            </div>
          </div>
        </motion.div>
      </div>

      {/* Charts row 2: Forecast over time + by owner */}
      {forecast && (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.3 }}
            className="card"
          >
            <div className="card-header">
              <h3 className="card-title">Monthly Weighted Forecast</h3>
              <p className="card-description">Expected revenue by month (weighted)</p>
            </div>
            <div className="card-content">
              <div className="h-80">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={monthlyForecastData}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                    <XAxis dataKey="name" stroke="#6b7280" />
                    <YAxis stroke="#6b7280" />
                    <Tooltip
                      formatter={(value) => formatCurrency(value)}
                      contentStyle={{
                        backgroundColor: 'white',
                        border: '1px solid #e5e7eb',
                        borderRadius: '12px',
                        boxShadow: '0 10px 15px -3px rgba(0, 0, 0, 0.1)',
                      }}
                    />
                    <Bar dataKey="weighted" name="Weighted" fill="#6366F1" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </motion.div>

          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ delay: 0.35 }}
            className="card"
          >
            <div className="card-header">
              <h3 className="card-title">Team Performance</h3>
              <p className="card-description">Pipeline by owner (open vs weighted)</p>
            </div>
            <div className="card-content">
              <div className="h-80">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={ownerForecastData} margin={{ left: -20 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
                    <XAxis dataKey="name" stroke="#6b7280" interval={0} angle={-30} textAnchor="end" height={60} />
                    <YAxis stroke="#6b7280" />
                    <Tooltip
                      formatter={(value) => formatCurrency(value)}
                      contentStyle={{
                        backgroundColor: 'white',
                        border: '1px solid #e5e7eb',
                        borderRadius: '12px',
                        boxShadow: '0 10px 15px -3px rgba(0, 0, 0, 0.1)',
                      }}
                    />
                    <Legend />
                    <Bar dataKey="open" name="Open" fill="#10B981" radius={[4, 4, 0, 0]} />
                    <Bar dataKey="weighted" name="Weighted" fill="#3B82F6" radius={[4, 4, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
          </motion.div>
        </div>
      )}
    </div>
  );
}