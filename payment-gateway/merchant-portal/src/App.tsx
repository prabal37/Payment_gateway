import React, { useState } from 'react';
import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import Navigation from './components/Navigation';
import Dashboard from './pages/Dashboard';
import VirtualTerminal from './pages/VirtualTerminal';
import BatchUpload from './pages/BatchUpload';
import TransactionSearch from './pages/TransactionSearch';
import './App.css';

/**
 * Payment Gateway Merchant Portal
 *
 * Main application component providing:
 * - Virtual Terminal for single transactions
 * - Batch Upload for bulk transactions
 * - Transaction Search and reporting
 * - Dashboard with transaction metrics
 */
function App() {
  const [isLoggedIn, setIsLoggedIn] = useState(false);

  return (
    <Router>
      <div className="min-h-screen bg-gray-50">
        {isLoggedIn ? (
          <>
            <Navigation />
            <Routes>
              <Route path="/" element={<Dashboard />} />
              <Route path="/virtual-terminal" element={<VirtualTerminal />} />
              <Route path="/batch-upload" element={<BatchUpload />} />
              <Route path="/transactions" element={<TransactionSearch />} />
            </Routes>
          </>
        ) : (
          <Routes>
            <Route path="/" element={<LoginPage setIsLoggedIn={setIsLoggedIn} />} />
          </Routes>
        )}
      </div>
    </Router>
  );
}

/**
 * Login page component
 */
function LoginPage({ setIsLoggedIn }: { setIsLoggedIn: (value: boolean) => void }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();

    try {
      // Simulate authentication
      if (email && password) {
        setIsLoggedIn(true);
      } else {
        setError('Please enter email and password');
      }
    } catch (err) {
      setError('Login failed. Please try again.');
    }
  };

  return (
    <div className="flex justify-center items-center min-h-screen bg-gradient-to-r from-blue-500 to-blue-700">
      <div className="bg-white rounded-lg shadow-lg p-8 w-full max-w-md">
        <h1 className="text-3xl font-bold text-center text-gray-800 mb-8">
          Payment Gateway Portal
        </h1>

        <form onSubmit={handleLogin}>
          <div className="mb-4">
            <label className="block text-gray-700 font-semibold mb-2">
              Email
            </label>
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
              placeholder="merchant@example.com"
            />
          </div>

          <div className="mb-6">
            <label className="block text-gray-700 font-semibold mb-2">
              Password
            </label>
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full px-4 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
              placeholder="Your password"
            />
          </div>

          {error && (
            <div className="mb-4 p-3 bg-red-100 border border-red-400 text-red-700 rounded">
              {error}
            </div>
          )}

          <button
            type="submit"
            className="w-full bg-blue-600 text-white font-semibold py-2 rounded-lg hover:bg-blue-700 transition"
          >
            Sign In
          </button>
        </form>

        <p className="text-center text-gray-600 text-sm mt-6">
          Demo Credentials: Use any email/password to login
        </p>
      </div>
    </div>
  );
}

export default App;
