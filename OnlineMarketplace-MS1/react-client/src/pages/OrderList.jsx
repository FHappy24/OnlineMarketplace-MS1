/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * Order history. Talks to MS2 only. Filter by customer to show
 * that customer's orders.
 */

import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import { label, money } from "../api/products";

export default function OrderList() {
  const [orders, setOrders] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [customerId, setCustomerId] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    axiosClient.get("/customers")
      .then((response) => setCustomers(response.data))
      .catch(() => setCustomers([]));
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError("");

    const request = customerId
      ? axiosClient.get(`/orders/customer/${customerId}`)
      : axiosClient.get("/orders");

    request
      .then((response) => {
        if (active) setOrders(response.data);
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
  }, [customerId]);

  function customerName(id) {
    const customer = customers.find((c) => c.id === id);
    return customer ? `${customer.firstName} ${customer.lastName}` : "Customer";
  }

  return (
    <>
      <header className="page-header">
        <div>
          <h1>Order history</h1>
          <p>Orders placed through the gateway, newest first.</p>
        </div>
        <Link className="btn btn-primary" to="/orders/new">Place an order</Link>
      </header>

      <form className="toolbar" onSubmit={(event) => event.preventDefault()}>
        <div className="field">
          <label htmlFor="customerId">Customer</label>
          <select
            id="customerId"
            value={customerId}
            onChange={(event) => setCustomerId(event.target.value)}
          >
            <option value="">All customers</option>
            {customers.map((customer) => (
              <option key={customer.id} value={customer.id}>
                {customer.firstName} {customer.lastName}
              </option>
            ))}
          </select>
        </div>
      </form>

      {error && <div className="alert alert-error" role="alert">{error}</div>}
      {loading && <div className="panel">Loading orders...</div>}

      {!loading && !error && (
        <section className="panel panel-flush">
          {orders.length === 0 ? (
            <div className="empty">
              <h3>No orders yet</h3>
              <p>Place an order to see the total and the status timeline.</p>
              <Link className="btn btn-primary" to="/orders/new">Place an order</Link>
            </div>
          ) : (
            <div className="table-wrap">
              <table className="data">
                <thead>
                  <tr>
                    <th>Placed</th>
                    <th>Customer</th>
                    <th>Items</th>
                    <th>Total</th>
                    <th>Status</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {orders.map((order) => (
                    <tr key={order.id}>
                      <td>{order.orderDate ? new Date(order.orderDate).toLocaleString() : ""}</td>
                      <td>{customerName(order.customerId)}</td>
                      <td>{order.items?.length ?? 0}</td>
                      <td>{money(order.totalAmount)}</td>
                      <td>
                        <span className={`badge badge-${order.status}`}>{label(order.status)}</span>
                      </td>
                      <td>
                        <Link className="btn btn-secondary btn-sm" to={`/orders/${order.id}`}>View</Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      )}
    </>
  );
}
