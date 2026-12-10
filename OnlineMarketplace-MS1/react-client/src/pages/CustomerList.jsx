/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";

export default function CustomerList() {
  const [customers, setCustomers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  // Retrieves customers through the MS2 gateway.
  useEffect(() => {
    let active = true;

    axiosClient.get("/customers")
      .then((response) => {
        if (active) setCustomers(response.data);
      })
      .catch((err) => {
        if (active) setError(getApiError(err));
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, []);

  return (
    <>
      <header className="page-header">
        <div>
          <h1>Customer profiles</h1>
          <p>
            Register customers and manage their contact
            and shipping information.
          </p>
        </div>

        <Link className="btn btn-primary" to="/customers/new">
          Register customer
        </Link>
      </header>

      {error && (
        <div className="alert alert-error" role="alert">
          {error}
        </div>
      )}

      {loading && (
        <div className="panel">Loading customers...</div>
      )}

      {!loading && !error && (
        <>
          <section className="panel">
            <h2>Total registered customers</h2>
            <div className="price">{customers.length}</div>
          </section>

          <section className="panel panel-flush">
            {customers.length === 0 ? (
              <div className="empty">
                <h3>No customers registered</h3>
                <p>Register your first customer to get started.</p>

                <Link
                  className="btn btn-primary"
                  to="/customers/new"
                >
                  Register customer
                </Link>
              </div>
            ) : (
              <div className="table-wrap">
                <table className="data">
                  <thead>
                    <tr>
                      <th>Customer</th>
                      <th>Email address</th>
                      <th>Phone</th>
                      <th>City</th>
                      <th>Country</th>
                      <th>Actions</th>
                    </tr>
                  </thead>

                  <tbody>
                    {customers.map((customer) => (
                      <tr key={customer.id}>
                        <td>
                          <Link
                            className="cell-strong"
                            to={`/customers/${customer.id}`}
                          >
                            {customer.firstName} {customer.lastName}
                          </Link>
                        </td>

                        <td>{customer.email}</td>
                        <td>{customer.phone}</td>
                        <td>{customer.city}</td>
                        <td>{customer.country || "—"}</td>

                        <td>
                          <div className="actions">
                            <Link
                              className="btn btn-secondary btn-sm"
                              to={`/customers/${customer.id}`}
                            >
                              View
                            </Link>

                            <Link
                              className="btn btn-secondary btn-sm"
                              to={`/customers/edit/${customer.id}`}
                            >
                              Edit
                            </Link>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </section>
        </>
      )}
    </>
  );
}