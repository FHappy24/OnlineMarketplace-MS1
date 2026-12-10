/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

import { useCallback, useEffect, useState } from "react";
import axiosClient, { getApiError } from "../api/axiosClient";
import "./ApiActivity.css";

export default function ApiActivity() {
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [method, setMethod] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [lastUpdated, setLastUpdated] = useState(null);

  // Retrieves the latest API activity from MS2.
  const loadLogs = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const response = await axiosClient.get("/activity-logs");
      setLogs(response.data);
      setLastUpdated(new Date());
    } catch (err) {
      setError(
        err.response?.status === 403
          ? "Only administrators can view API activity."
          : getApiError(err)
      );
      setLogs([]);
    } finally {
      setLoading(false);
    }
  }, []);

  // Loads activity when the page opens.
  useEffect(() => {
    loadLogs();
  }, [loadLogs]);

  // Calculates statistics from the latest 100 requests.
  const total = logs.length;

  const successful = logs.filter(
    (log) => log.status >= 200 && log.status < 300
  ).length;

  const failed = logs.filter(
    (log) => log.status >= 400
  ).length;

  const successRate = total
    ? ((successful / total) * 100).toFixed(1)
    : "0.0";

  const averageTime = total
    ? Math.round(
        logs.reduce(
          (sum, log) => sum + log.responseTimeMs, 0
        ) / total
      )
    : 0;

  // Filters the activity table by method and status.
  const filteredLogs = logs.filter((log) => {
    const matchesMethod = !method || log.method === method;

    let matchesStatus = true;

    if (statusFilter === "success") {
      matchesStatus = log.status >= 200 && log.status < 300;
    }

    if (statusFilter === "client") {
      matchesStatus = log.status >= 400 && log.status < 500;
    }

    if (statusFilter === "server") {
      matchesStatus = log.status >= 500;
    }

    return matchesMethod && matchesStatus;
  });

  // Returns a suitable CSS class for each HTTP status.
  function getStatusClass(status) {
    if (status >= 500) return "activity-status-server";
    if (status >= 400) return "activity-status-error";
    if (status >= 200 && status < 300) {
      return "activity-status-success";
    }
    return "activity-status-neutral";
  }

  return (
    <>
      <header className="page-header">
        <div>
          <h1>API Activity</h1>
          <p>
            Monitor marketplace API requests, errors
            and response performance.
          </p>
        </div>

        <button
          className="btn btn-primary"
          onClick={loadLogs}
          disabled={loading}
        >
          {loading ? "Refreshing..." : "Refresh activity"}
        </button>
      </header>

      {error && (
        <div className="alert alert-error" role="alert">
          {error}
        </div>
      )}

      {!error && (
        <>
          <div className="activity-summary">

            <section className="panel activity-stat">
              <h2>Total requests</h2>
              <div className="activity-value">{total}</div>
              <span>Latest recorded requests</span>
            </section>

            <section className="panel activity-stat">
              <h2>Success rate</h2>
              <div className="activity-value activity-green">
                {total ? `${successRate}%` : "—"}
              </div>
              <span>{successful} successful requests</span>
            </section>

            <section className="panel activity-stat">
              <h2>Failed requests</h2>
              <div className="activity-value activity-red">
                {failed}
              </div>
              <span>Client and server errors</span>
            </section>

            <section className="panel activity-stat">
              <h2>Average response time</h2>
              <div className="activity-value">
                {total ? `${averageTime} ms` : "—"}
              </div>
              <span>Average API processing time</span>
            </section>

          </div>

          <section className="panel">
            <h2>Request success rate</h2>

            <div className="activity-progress">
              <div
                className="activity-progress-fill"
                style={{ width: `${successRate}%` }}
              />
            </div>

            <div className="activity-progress-label">
              <span>{successful} successful</span>
              <span>{total} recorded requests</span>
            </div>
          </section>

          <div className="toolbar">

            <div className="actions">

              <div className="field">
                <label htmlFor="method">HTTP method</label>

                <select
                  id="method"
                  value={method}
                  onChange={(e) => setMethod(e.target.value)}
                >
                  <option value="">All methods</option>
                  <option value="GET">GET</option>
                  <option value="POST">POST</option>
                  <option value="PUT">PUT</option>
                  <option value="PATCH">PATCH</option>
                  <option value="DELETE">DELETE</option>
                </select>
              </div>

              <div className="field">
                <label htmlFor="status">Response status</label>

                <select
                  id="status"
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value)}
                >
                  <option value="">All statuses</option>
                  <option value="success">Success (2xx)</option>
                  <option value="client">Client errors (4xx)</option>
                  <option value="server">Server errors (5xx)</option>
                </select>
              </div>

              <button
                className="btn btn-secondary activity-clear"
                onClick={() => {
                  setMethod("");
                  setStatusFilter("");
                }}
              >
                Clear filters
              </button>

            </div>

            <span className="activity-muted">
              {filteredLogs.length} of {total} requests
            </span>

          </div>

          <section className="panel panel-flush">

            {loading ? (
              <div className="empty">
                <h3>Loading API activity...</h3>
              </div>
            ) : filteredLogs.length === 0 ? (
              <div className="empty">
                <h3>No matching requests</h3>
                <p>
                  Generate API activity or change your filters.
                </p>
              </div>
            ) : (
              <div className="table-wrap">
                <table className="data">
                  <thead>
                    <tr>
                      <th>Method</th>
                      <th>Endpoint</th>
                      <th>Status</th>
                      <th className="num">Response time</th>
                      <th>Timestamp</th>
                    </tr>
                  </thead>

                  <tbody>
                    {filteredLogs.map((log) => (
                      <tr key={log.id}>
                        <td>
                          <span className="activity-method">
                            {log.method}
                          </span>
                        </td>

                        <td className="activity-endpoint">
                          {log.endpoint}
                        </td>

                        <td>
                          <span
                            className={`badge ${getStatusClass(log.status)}`}
                          >
                            {log.status}
                          </span>
                        </td>

                        <td className="num">
                          {log.responseTimeMs} ms
                        </td>

                        <td>
                          {new Date(log.timestamp).toLocaleString()}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>

          <p className="activity-muted">
            Showing up to the latest 100 requests.
            Authentication details and personal data are not recorded.
            {lastUpdated && (
              <> Last refreshed: {lastUpdated.toLocaleTimeString()}.</>
            )}
          </p>
        </>
      )}
    </>
  );
}