import React, { useEffect, useState } from 'react';
import { LineChart, Line, BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';

/**
 * Dashboard - Display transaction metrics and analytics
 */
function Dashboard() {
  const [metrics, setMetrics] = useState({
    totalTransactions: 1250,
    approvedTransactions: 1150,
    declinedTransactions: 80,
    failedTransactions: 20,
    totalVolume: 125400.50,
    averageAmount: 100.32,
  });

  const [chartData] = useState([
    { time: '00:00', approved: 120, declined: 10 },
    { time: '04:00', approved: 150, declined: 15 },
    { time: '08:00', approved: 200, declined: 20 },
    { time: '12:00', approved: 250, declined: 25 },
    { time: '16:00', approved: 280, declined: 28 },
    { time: '20:00', approved: 300, declined: 30 },
    { time: '23:59', approved: 250, declined: 25 },
  ]);

  return (
    <div className="p-6">
      <h1 className="text-3xl font-bold text-gray-800 mb-8">Dashboard</h1>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6 mb-8">
        <KPICard
          title="Total Transactions"
          value={metrics.totalTransactions}
          change="+12.5%"
          positive
        />
        <KPICard
          title="Approved"
          value={metrics.approvedTransactions}
          change="+8.2%"
          positive
          color="green"
        />
        <KPICard
          title="Total Volume"
          value={`$${metrics.totalVolume.toLocaleString('en-US', { maximumFractionDigits: 2 })}`}
          change="+15.3%"
          positive
          color="blue"
        />
        <KPICard
          title="Declined"
          value={metrics.declinedTransactions}
          change="-2.1%"
          positive
          color="red"
        />
        <KPICard
          title="Failed"
          value={metrics.failedTransactions}
          change="-0.8%"
          positive
          color="yellow"
        />
        <KPICard
          title="Avg Amount"
          value={`$${metrics.averageAmount.toFixed(2)}`}
          change="+5.2%"
          positive
        />
      </div>

      {/* Charts */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Transaction Trend */}
        <div className="bg-white rounded-lg shadow-lg p-6">
          <h2 className="text-xl font-semibold text-gray-800 mb-4">Transaction Trend (24h)</h2>
          <ResponsiveContainer width="100%" height={300}>
            <LineChart data={chartData}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey="time" />
              <YAxis />
              <Tooltip />
              <Legend />
              <Line type="monotone" dataKey="approved" stroke="#10b981" />
              <Line type="monotone" dataKey="declined" stroke="#ef4444" />
            </LineChart>
          </ResponsiveContainer>
        </div>

        {/* Status Distribution */}
        <div className="bg-white rounded-lg shadow-lg p-6">
          <h2 className="text-xl font-semibold text-gray-800 mb-4">Status Distribution</h2>
          <ResponsiveContainer width="100%" height={300}>
            <BarChart data={[
              { status: 'Approved', count: metrics.approvedTransactions },
              { status: 'Declined', count: metrics.declinedTransactions },
              { status: 'Failed', count: metrics.failedTransactions },
            ]}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey="status" />
              <YAxis />
              <Tooltip />
              <Bar dataKey="count" fill="#3b82f6" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      {/* Quick Stats */}
      <div className="mt-8 grid grid-cols-1 md:grid-cols-2 gap-6">
        <div className="bg-white rounded-lg shadow-lg p-6">
          <h2 className="text-xl font-semibold text-gray-800 mb-4">Success Rate</h2>
          <div className="mb-4">
            <p className="text-4xl font-bold text-green-600">
              {((metrics.approvedTransactions / metrics.totalTransactions) * 100).toFixed(1)}%
            </p>
          </div>
          <div className="w-full bg-gray-200 rounded-full h-2">
            <div
              className="bg-green-600 h-2 rounded-full"
              style={{ width: `${(metrics.approvedTransactions / metrics.totalTransactions) * 100}%` }}
            ></div>
          </div>
        </div>

        <div className="bg-white rounded-lg shadow-lg p-6">
          <h2 className="text-xl font-semibold text-gray-800 mb-4">Processing Status</h2>
          <div className="space-y-2">
            <div className="flex justify-between text-sm">
              <span>Real-time API</span>
              <span className="text-green-600 font-semibold">Operational</span>
            </div>
            <div className="flex justify-between text-sm">
              <span>Batch Processing</span>
              <span className="text-green-600 font-semibold">Operational</span>
            </div>
            <div className="flex justify-between text-sm">
              <span>Fraud Detection</span>
              <span className="text-green-600 font-semibold">Operational</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

/**
 * KPI Card Component
 */
function KPICard({ title, value, change, positive, color = 'gray' }: any) {
  const colorClasses = {
    green: 'bg-green-50 border-green-200 text-green-700',
    red: 'bg-red-50 border-red-200 text-red-700',
    blue: 'bg-blue-50 border-blue-200 text-blue-700',
    yellow: 'bg-yellow-50 border-yellow-200 text-yellow-700',
    gray: 'bg-gray-50 border-gray-200 text-gray-700',
  };

  return (
    <div className={`${colorClasses[color]} border rounded-lg shadow-lg p-6`}>
      <h3 className="text-sm font-medium text-gray-600 mb-2">{title}</h3>
      <p className="text-3xl font-bold mb-2">{value}</p>
      <p className={`text-sm ${positive ? 'text-green-600' : 'text-red-600'}`}>
        {change} from yesterday
      </p>
    </div>
  );
}

export default Dashboard;
