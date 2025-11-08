import React from 'react';
import { Link, useLocation } from 'react-router-dom';

/**
 * Navigation Component
 */
function Navigation() {
  const location = useLocation();

  const isActive = (path: string) => location.pathname === path;

  return (
    <nav className="bg-white shadow-lg">
      <div className="max-w-7xl mx-auto px-4">
        <div className="flex justify-between items-center h-16">
          {/* Logo */}
          <div className="flex items-center space-x-2">
            <div className="text-2xl font-bold text-blue-600">💳</div>
            <span className="text-xl font-bold text-gray-800">Payment Gateway</span>
          </div>

          {/* Navigation Links */}
          <div className="hidden md:flex space-x-8">
            <NavLink
              to="/"
              label="Dashboard"
              active={isActive('/')}
            />
            <NavLink
              to="/virtual-terminal"
              label="Virtual Terminal"
              active={isActive('/virtual-terminal')}
            />
            <NavLink
              to="/batch-upload"
              label="Batch Upload"
              active={isActive('/batch-upload')}
            />
            <NavLink
              to="/transactions"
              label="Transactions"
              active={isActive('/transactions')}
            />
          </div>

          {/* User Menu */}
          <div className="flex items-center space-x-4">
            <div className="text-sm text-gray-600">
              <p className="font-semibold">Merchant User</p>
              <p className="text-gray-500">merchant@example.com</p>
            </div>
            <button className="px-4 py-2 bg-red-600 text-white rounded-lg hover:bg-red-700 transition">
              Logout
            </button>
          </div>
        </div>
      </div>
    </nav>
  );
}

/**
 * NavLink Component
 */
function NavLink({ to, label, active }: any) {
  return (
    <Link
      to={to}
      className={`font-medium transition ${
        active
          ? 'text-blue-600 border-b-2 border-blue-600'
          : 'text-gray-600 hover:text-blue-600'
      }`}
    >
      {label}
    </Link>
  );
}

export default Navigation;
