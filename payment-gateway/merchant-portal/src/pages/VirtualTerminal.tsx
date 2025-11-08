import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import axios from 'axios';

/**
 * Virtual Terminal - Allow merchants to submit single payment transactions
 */
function VirtualTerminal() {
  const { register, handleSubmit, formState: { errors } } = useForm();
  const [isLoading, setIsLoading] = useState(false);
  const [response, setResponse] = useState(null);
  const [errorMsg, setErrorMsg] = useState('');

  const onSubmit = async (data: any) => {
    setIsLoading(true);
    setErrorMsg('');
    setResponse(null);

    try {
      const paymentRequest = {
        merchant_id: 'MER001',
        card_number: data.cardNumber.replace(/\s/g, ''),
        cardholder_name: data.cardholderName,
        expiry_month: data.expiryMonth,
        expiry_year: data.expiryYear,
        cvv: data.cvv,
        amount: parseFloat(data.amount),
        currency: data.currency,
        description: data.description,
        customer_email: data.customerEmail,
        customer_phone: data.customerPhone,
      };

      const res = await axios.post(
        'http://localhost:8080/api/v1/transactions',
        paymentRequest,
        {
          headers: {
            'Content-Type': 'application/json',
          },
        }
      );

      setResponse(res.data);
    } catch (err: any) {
      setErrorMsg(err.response?.data?.error_message || 'Payment processing failed');
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="max-w-4xl mx-auto p-6">
      <h1 className="text-3xl font-bold text-gray-800 mb-6">Virtual Terminal</h1>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Payment Form */}
        <div className="bg-white rounded-lg shadow-lg p-6">
          <h2 className="text-xl font-semibold text-gray-800 mb-4">Process Payment</h2>

          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            {/* Card Information */}
            <div className="border-t-2 border-gray-200 pt-4">
              <h3 className="font-semibold text-gray-700 mb-3">Card Information</h3>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Card Number
                </label>
                <input
                  {...register('cardNumber', {
                    required: 'Card number is required',
                    pattern: {
                      value: /^[0-9]{13,19}$/,
                      message: 'Invalid card number',
                    },
                  })}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                  placeholder="1234 5678 9012 3456"
                />
                {errors.cardNumber && (
                  <p className="text-red-500 text-sm mt-1">{errors.cardNumber.message as string}</p>
                )}
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Cardholder Name
                </label>
                <input
                  {...register('cardholderName', {
                    required: 'Cardholder name is required',
                  })}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                  placeholder="John Doe"
                />
                {errors.cardholderName && (
                  <p className="text-red-500 text-sm mt-1">{errors.cardholderName.message as string}</p>
                )}
              </div>

              <div className="grid grid-cols-3 gap-4">
                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">
                    Month
                  </label>
                  <input
                    {...register('expiryMonth', {
                      required: 'Month is required',
                      pattern: {
                        value: /^(0[1-9]|1[0-2])$/,
                        message: 'Invalid month',
                      },
                    })}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                    placeholder="MM"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">
                    Year
                  </label>
                  <input
                    {...register('expiryYear', {
                      required: 'Year is required',
                      pattern: {
                        value: /^20[0-9]{2}$/,
                        message: 'Invalid year',
                      },
                    })}
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                    placeholder="YYYY"
                  />
                </div>

                <div>
                  <label className="block text-sm font-medium text-gray-700 mb-1">
                    CVV
                  </label>
                  <input
                    {...register('cvv', {
                      required: 'CVV is required',
                      pattern: {
                        value: /^[0-9]{3,4}$/,
                        message: 'Invalid CVV',
                      },
                    })}
                    type="password"
                    className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                    placeholder="123"
                  />
                </div>
              </div>
            </div>

            {/* Transaction Information */}
            <div className="border-t-2 border-gray-200 pt-4">
              <h3 className="font-semibold text-gray-700 mb-3">Transaction Details</h3>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Amount
                </label>
                <div className="flex gap-2">
                  <input
                    {...register('amount', {
                      required: 'Amount is required',
                      min: { value: 0.01, message: 'Amount must be greater than 0' },
                    })}
                    type="number"
                    step="0.01"
                    className="flex-1 px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                    placeholder="0.00"
                  />
                  <select
                    {...register('currency')}
                    className="px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                  >
                    <option value="USD">USD</option>
                    <option value="EUR">EUR</option>
                    <option value="GBP">GBP</option>
                  </select>
                </div>
                {errors.amount && (
                  <p className="text-red-500 text-sm mt-1">{errors.amount.message as string}</p>
                )}
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Description
                </label>
                <input
                  {...register('description', { required: 'Description is required' })}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                  placeholder="Purchase description"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Customer Email
                </label>
                <input
                  {...register('customerEmail', {
                    required: 'Email is required',
                    pattern: {
                      value: /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
                      message: 'Invalid email',
                    },
                  })}
                  type="email"
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                  placeholder="customer@example.com"
                />
              </div>

              <div>
                <label className="block text-sm font-medium text-gray-700 mb-1">
                  Customer Phone
                </label>
                <input
                  {...register('customerPhone')}
                  className="w-full px-3 py-2 border border-gray-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-blue-500"
                  placeholder="+1234567890"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={isLoading}
              className="w-full bg-blue-600 text-white font-semibold py-2 rounded-lg hover:bg-blue-700 disabled:bg-gray-400 transition"
            >
              {isLoading ? 'Processing...' : 'Process Payment'}
            </button>
          </form>
        </div>

        {/* Response Display */}
        <div className="bg-white rounded-lg shadow-lg p-6">
          <h2 className="text-xl font-semibold text-gray-800 mb-4">Transaction Response</h2>

          {errorMsg && (
            <div className="p-4 bg-red-100 border border-red-400 text-red-700 rounded-lg mb-4">
              <p className="font-semibold">Error</p>
              <p>{errorMsg}</p>
            </div>
          )}

          {response && (
            <div className="space-y-4">
              <div className={`p-4 rounded-lg ${response.status === 'APPROVED' ? 'bg-green-100 border border-green-400' : 'bg-red-100 border border-red-400'}`}>
                <p className="font-semibold text-lg">
                  Status: <span className={response.status === 'APPROVED' ? 'text-green-700' : 'text-red-700'}>
                    {response.status}
                  </span>
                </p>
              </div>

              <div className="space-y-2 text-sm">
                <p><strong>Transaction ID:</strong> {response.transaction_id}</p>
                <p><strong>Processor:</strong> {response.processor_name}</p>
                <p><strong>Auth Code:</strong> {response.auth_code}</p>
                <p><strong>Amount:</strong> {response.amount} {response.currency}</p>
                <p><strong>Card:</strong> ****{response.card_last_four}</p>
                <p><strong>Fraud Score:</strong> {response.fraud_score?.toFixed(2) || 'N/A'}</p>
                <p><strong>Message:</strong> {response.response_message}</p>
                <p><strong>Timestamp:</strong> {new Date(response.processed_at).toLocaleString()}</p>
              </div>
            </div>
          )}

          {!response && !errorMsg && (
            <div className="text-center text-gray-500 py-8">
              <p>Submit a payment to see results here</p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export default VirtualTerminal;
