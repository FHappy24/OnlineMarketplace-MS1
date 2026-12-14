/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * One order: lines, total, status changes and the status timeline.
 * Status rules match MS1: Placed, Processing, Shipped, Delivered, or Cancel.
 */

import { useEffect, useState } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import { label, money } from "../api/products";

// Same path OrderStatus.canMoveTo uses in MS1. MS1 still rejects a bad jump.
function nextStatuses(status) {
  if (status === "PLACED") return ["PROCESSING"];
  if (status === "PROCESSING") return ["SHIPPED"];
  if (status === "SHIPPED") return ["DELIVERED"];
  return [];
}

function canCancel(status) {
  return status === "PLACED" || status === "PROCESSING" || status === "SHIPPED";
}

export default function OrderDetails() {
  const { id } = useParams();
  const location = useLocation();
  const [order, setOrder] = useState(null);
  const [customerName, setCustomerName] = useState("");
  const [shippingAddress, setShippingAddress] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [message, setMessage] = useState(location.state?.successMessage || "");

  function applyOrder(next) {
    setOrder(next);
    setShippingAddress(next.shippingAddress || "");
  }

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError("");

    axiosClient.get(`/orders/${id}`)
      .then((response) => {
        if (!active) return;
        applyOrder(response.data);
        return axiosClient.get(`/customers/${response.data.customerId}`)
          .then((customerResponse) => {
            if (!active) return;
            const customer = customerResponse.data;
            setCustomerName(`${customer.firstName} ${customer.lastName}`);
          })
          .catch(() => {
            if (active) setCustomerName("Customer");
          });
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
  }, [id]);

  async function changeStatus(status) {
    setError("");
    setMessage("");
    try {
      const response = await axiosClient.patch(`/orders/${id}/status`, null, {
        params: { status },
      });
      applyOrder(response.data);
      setMessage(`Status is now ${label(status)}.`);
    } catch (err) {
      setError(getApiError(err));
    }
  }

  async function cancelOrder() {
    if (!window.confirm("Cancel this order and put the items back in stock?")) {
      return;
    }
    setError("");
    setMessage("");
    try {
      const response = await axiosClient.post(`/orders/${id}/cancel`);
      applyOrder(response.data);
      setMessage("Order cancelled. The items were put back in stock.");
    } catch (err) {
      setError(getApiError(err));
    }
  }

  async function saveAddress(event) {
    event.preventDefault();
    setError("");
    setMessage("");
    try {
      const response = await axiosClient.put(`/orders/${id}`, { shippingAddress });
      applyOrder(response.data);
      setMessage("Shipping address updated.");
    } catch (err) {
      setError(getApiError(err));
    }
  }

  if (loading) return <div className="panel">Loading order...</div>;
  if (error && !order) return <div className="alert alert-error">{error}</div>;
  if (!order) return null;

  const forward = nextStatuses(order.status);

  return (
    <>
      <header className="page-header">
        <div>
          <h1>{customerName}'s order</h1>
          <p>{order.orderDate ? new Date(order.orderDate).toLocaleString() : ""}</p>
        </div>
        <span className={`badge badge-${order.status}`}>{label(order.status)}</span>
      </header>

      {message && <div className="alert alert-success" role="status">{message}</div>}
      {error && <div className="alert alert-error" role="alert">{error}</div>}

      <section className="panel">
        <h2>Items</h2>
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <th>Product</th>
                <th>Qty</th>
                <th>Price</th>
                <th>Line total</th>
              </tr>
            </thead>
            <tbody>
              {(order.items || []).map((item) => (
                <tr key={item.productId}>
                  <td>
                    <Link className="cell-strong" to={`/products/${item.productId}`}>
                      {item.productName || item.productId}
                    </Link>
                  </td>
                  <td>{item.quantity}</td>
                  <td>{money(item.unitPrice)}</td>
                  <td>{money(item.lineTotal)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <p style={{ marginTop: 14 }}>
          <strong>Total </strong>
          <span className="price">{money(order.totalAmount)}</span>
        </p>
        <p><strong>Ship to </strong>{order.shippingAddress}</p>
      </section>

      {canCancel(order.status) && (
        <section className="panel">
          <h2>Update this order</h2>
          <div className="actions">
            {forward.map((status) => (
              <button
                key={status}
                type="button"
                className="btn btn-primary"
                onClick={() => changeStatus(status)}
              >
                Mark {label(status)}
              </button>
            ))}
            <button type="button" className="btn btn-danger" onClick={cancelOrder}>
              Cancel order
            </button>
          </div>

          <form className="toolbar" onSubmit={saveAddress}>
            <div className="field" style={{ minWidth: "16rem" }}>
              <label htmlFor="shippingAddress">Shipping address</label>
              <input
                id="shippingAddress"
                value={shippingAddress}
                onChange={(event) => setShippingAddress(event.target.value)}
                required
              />
            </div>
            <button className="btn btn-secondary" type="submit">Save address</button>
          </form>
        </section>
      )}

      <section className="panel">
        <h2>Status timeline</h2>
        <p>Each change is kept, from the moment the order was placed.</p>
        <ol className="timeline">
          {(order.timeline || []).map((step, index) => (
            <li key={`${step.status}-${index}`}>
              <span className={`badge badge-${step.status}`}>{label(step.status)}</span>
              <span>{step.changedAt ? new Date(step.changedAt).toLocaleString() : ""}</span>
            </li>
          ))}
        </ol>
      </section>

      <p><Link to="/orders">Back to order history</Link></p>
    </>
  );
}
