import React, { useState, useEffect } from 'react';
import axios from 'axios';

/**
 * Transaction Search - Allow merchants to search and view transaction history
 */
function TransactionSearch() {
  const [transactions, setTransactions] = useState([]);
  const [filteredTransactions, setFilteredTransactions] = useState([]);
  const [isLoading, setIsLoading] = useState(false);
  const [searchId, setSearchId] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [errorMsg, setErrorMsg] = useState('');

  useEffect(() => {
    fetchTransactions();
  }, []);

  const fetchTransactions = async () => {
    setIsLoading(true);
    setErrorMsg('');

    try {
      const res = await axios.get(
        'http://localhost:8080/api/v1/transactions',
        {
          params: {
            merchant_id: 'MER001',
            page: 0,
            size: 50,
          },
        }
      );

      setTransactions(res.data.content || []);
      setFilteredTransactions(res.data.content || []);
    } catch (err: any) {
      setErrorMsg('Failed to fetch transactions');
    } finally {
      setIsLoading(false);
    }
  };

  const handleSearch = () => {
    let filtered = transactions;

    if (searchId) {
      filtered = filtered.filter(
        (txn: any) =>
          txn.transaction_id?.toLowerCase().includes(searchId.toLowerCase()) ||
          txn.processor_reference?.toLowerCase().includes(searchId.toLowerCase())
      );
    }

    if (statusFilter) {
      filtered = filtered.filter((txn: any) => txn.status === statusFilter);
    }

    setFilteredTransactions(filtered);
  };

  const handleReset = () => {
    setSearchId('');
    setStatusFilter('');
    setFilteredTransactions(transactions);
  };

  return (
    <div className="max-w-6xl mx-auto p-6">
      <h1 className="text-3xl font-bold text-gray-800 mb-6">Transaction Search</h1>

      {/* Search Filters */}
      <div className="bg-white rounded-lg shadow-lg p-6 mb-6">
        <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              Transaction ID or Reference
            </label>
            <input
              type="text"
              value={searchId}
              onChange={(e) => setSearchId(e.target.value)}
              className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
              placeholder="Search by transaction ID..."
            />
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              Status
            </label>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
            >
              <option value="">All Statuses</option>
              <option value="APPROVED">Approved</option>
              <option value="DECLINED">Declined</option>
              <option value="FAILED">Failed</option>
              <option value="PROCESSING">Processing</option>
            </select>
          </div>

          <div className="flex items-end gap-2">
            <button
              onClick={handleSearch}
              className="flex-1 bg-blue-600 text-white font-semibold py-2 rounded-lg hover:bg-blue-700 transition"
            >
              Search
            </button>
            <button
              onClick={handleReset}
              className="flex-1 bg-gray-400 text-white font-semibold py-2 rounded-lg hover:bg-gray-500 transition"
            >
              Reset
            </button>
          </div>
        </div>

        {errorMsg && (
          <div className="p-3 bg-red-100 border border-red-400 text-red-700 rounded">
            {errorMsg}
          </div>
        )}
      </div>

      {/* Transactions Table */}
      <div className="bg-white rounded-lg shadow-lg overflow-hidden">
        {isLoading ? (
          <div className="p-8 text-center text-gray-500">
            Loading transactions...
          </div>
        ) : filteredTransactions.length === 0 ? (
          <div className="p-8 text-center text-gray-500">
            No transactions found
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full">
              <thead className="bg-gray-100 border-b-2 border-gray-300">
                <tr>
                  <th className="px-6 py-3 text-left text-sm font-semibold text-gray-700">
                    Transaction ID
                  </th>
                  <th className="px-6 py-3 text-left text-sm font-semibold text-gray-700">
                    Date/Time
                  </th>
                  <th className="px-6 py-3 text-right text-sm font-semibold text-gray-700">
                    Amount
                  </th>
                  <th className="px-6 py-3 text-left text-sm font-semibold text-gray-700">
                    Status
                  </th>
                  <th className="px-6 py-3 text-left text-sm font-semibold text-gray-700">
                    Processor
                  </th>
                  <th className="px-6 py-3 text-left text-sm font-semibold text-gray-700">
                    Card
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-200">
                {filteredTransactions.map((txn: any, index: number) => (
                  <tr key={index} className="hover:bg-gray-50">
                    <td className="px-6 py-4 text-sm text-blue-600 font-medium">
                      {txn.transaction_id}
                    </td>
                    <td className="px-6 py-4 text-sm text-gray-700">
                      {new Date(txn.created_at).toLocaleString()}
                    </td>
                    <td className="px-6 py-4 text-sm text-right font-medium text-gray-700">
                      {txn.currency} {txn.amount.toFixed(2)}
                    </td>
                    <td className="px-6 py-4 text-sm">
                      <span
                        className={`px-3 py-1 rounded-full text-xs font-semibold ${
                          txn.status === 'APPROVED'
                            ? 'bg-green-100 text-green-800'
                            : txn.status === 'DECLINED'
                            ? 'bg-red-100 text-red-800'
                            : 'bg-yellow-100 text-yellow-800'
                        }`}
                      >
                        {txn.status}
                      </span>
                    </td>
                    <td className="px-6 py-4 text-sm text-gray-700">
                      {txn.processor_name}
                    </td>
                    <td className="px-6 py-4 text-sm text-gray-700">
                      ****{txn.card_last_four}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

export default TransactionSearch;
