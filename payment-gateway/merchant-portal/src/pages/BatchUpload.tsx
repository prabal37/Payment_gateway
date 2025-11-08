import React, { useState } from 'react';
import axios from 'axios';

/**
 * Batch Upload - Allow merchants to upload bulk transactions via CSV
 */
function BatchUpload() {
  const [file, setFile] = useState<File | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [response, setResponse] = useState(null);
  const [errorMsg, setErrorMsg] = useState('');
  const [dragActive, setDragActive] = useState(false);

  const handleFileSelect = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files) {
      setFile(e.target.files[0]);
      setErrorMsg('');
    }
  };

  const handleDrag = (e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    if (e.type === 'dragenter' || e.type === 'dragover') {
      setDragActive(true);
    } else if (e.type === 'dragleave') {
      setDragActive(false);
    }
  };

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);
    if (e.dataTransfer.files) {
      setFile(e.dataTransfer.files[0]);
    }
  };

  const handleUpload = async () => {
    if (!file) {
      setErrorMsg('Please select a file');
      return;
    }

    setIsLoading(true);
    setErrorMsg('');
    setResponse(null);

    try {
      const formData = new FormData();
      formData.append('file', file);
      formData.append('merchant_id', 'MER001');

      const res = await axios.post(
        'http://localhost:8081/api/v1/batch/upload',
        formData,
        {
          headers: {
            'Content-Type': 'multipart/form-data',
          },
        }
      );

      setResponse(res.data);
      setFile(null);
    } catch (err: any) {
      setErrorMsg(err.response?.data?.error || 'Batch upload failed');
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="max-w-4xl mx-auto p-6">
      <h1 className="text-3xl font-bold text-gray-800 mb-6">Batch Upload</h1>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Upload Area */}
        <div className="bg-white rounded-lg shadow-lg p-6">
          <h2 className="text-xl font-semibold text-gray-800 mb-4">Upload CSV File</h2>

          <div
            onDragEnter={handleDrag}
            onDragLeave={handleDrag}
            onDragOver={handleDrag}
            onDrop={handleDrop}
            className={`border-2 border-dashed rounded-lg p-8 text-center transition ${
              dragActive ? 'border-blue-500 bg-blue-50' : 'border-gray-300 bg-gray-50'
            }`}
          >
            <input
              type="file"
              id="csvFile"
              accept=".csv"
              onChange={handleFileSelect}
              className="hidden"
            />
            <label htmlFor="csvFile" className="cursor-pointer">
              <div className="text-4xl mb-2">📁</div>
              <p className="text-gray-700 font-medium">
                {file ? file.name : 'Drag and drop your CSV file here'}
              </p>
              <p className="text-gray-500 text-sm mt-1">or click to select</p>
            </label>
          </div>

          <div className="mt-6">
            <h3 className="font-semibold text-gray-700 mb-2">CSV Format:</h3>
            <pre className="bg-gray-100 p-3 rounded-lg text-xs overflow-x-auto">
{`card_number,expiry_month,expiry_year,cvv,cardholder_name,amount,currency,description,customer_email
4111111111111111,12,2025,123,John Doe,100.00,USD,Test transaction,john@example.com
5555555555554444,06,2026,456,Jane Smith,50.50,USD,Another test,jane@example.com`}
            </pre>
          </div>

          <button
            onClick={handleUpload}
            disabled={!file || isLoading}
            className="w-full mt-6 bg-blue-600 text-white font-semibold py-2 rounded-lg hover:bg-blue-700 disabled:bg-gray-400 transition"
          >
            {isLoading ? 'Uploading...' : 'Upload Batch'}
          </button>

          {errorMsg && (
            <div className="mt-4 p-3 bg-red-100 border border-red-400 text-red-700 rounded">
              {errorMsg}
            </div>
          )}
        </div>

        {/* Response Display */}
        <div className="bg-white rounded-lg shadow-lg p-6">
          <h2 className="text-xl font-semibold text-gray-800 mb-4">Batch Status</h2>

          {response && (
            <div className="space-y-4">
              <div className="p-4 bg-green-100 border border-green-400 rounded-lg">
                <p className="font-semibold text-lg text-green-700">
                  {response.status === 'ACCEPTED' ? '✓ Batch Accepted' : 'Status: ' + response.status}
                </p>
              </div>

              <div className="space-y-2 text-sm">
                <p><strong>Batch ID:</strong> {response.batch_id}</p>
                <p><strong>Message:</strong> {response.message}</p>
                <p><strong>Status:</strong> {response.status}</p>
              </div>

              <div className="mt-4 p-3 bg-blue-50 border border-blue-200 rounded-lg">
                <p className="text-sm text-blue-700">
                  ℹ️ Your batch has been queued for processing. Check the status using the batch ID above.
                </p>
              </div>
            </div>
          )}

          {!response && (
            <div className="text-center text-gray-500 py-8">
              <p>Upload a CSV file to process batch transactions</p>
            </div>
          )}

          {/* Batch History */}
          <div className="mt-6 border-t pt-4">
            <h3 className="font-semibold text-gray-700 mb-3">Recent Batches</h3>
            <div className="space-y-2 text-sm">
              <div className="p-3 bg-gray-50 rounded border border-gray-200">
                <p><strong>BATCH-123456789</strong> - 100 transactions - Processing</p>
                <p className="text-gray-500 text-xs">Submitted 2 hours ago</p>
              </div>
              <div className="p-3 bg-gray-50 rounded border border-gray-200">
                <p><strong>BATCH-987654321</strong> - 50 transactions - Completed</p>
                <p className="text-gray-500 text-xs">Submitted yesterday</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

export default BatchUpload;
