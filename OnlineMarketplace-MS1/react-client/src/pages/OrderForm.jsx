/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Ildaphonse Cornolius (300699371)
 * Submission date: December 14, 2026
 *
 * Place an order. The running total on this page is only a preview.
 * MS1 calculates the real total and rejects the order when stock is short.
 */

import { useEffect, useMemo, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import { label, money } from "../api/products";

export default function OrderForm() {
  const navigate = useNavigate();
  const [customers, setCustomers] = useState([]);
  const [products, setProducts] = useState([]);
  const [customerId, setCustomerId] = useState("");
  const [shippingAddress, setShippingAddress] = useState("");
  const [quantities, setQuantities] = useState({});
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    Promise.all([
      axiosClient.get("/customers"),
      axiosClient.get("/products"),
    ])
      .then(([customerResponse, productResponse]) => {
        if (!active) return;
        setCustomers(customerResponse.data);
        setProducts(productResponse.data);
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

  // Fills the address from the customer when one is chosen.
  function chooseCustomer(id) {
    setCustomerId(id);
    const customer = customers.find((c) => c.id === id);
    if (!customer) return;
    const parts = [customer.shippingAddress, customer.city, customer.country].filter(Boolean);
    setShippingAddress(parts.join(", "));
  }

  function canOrder(product) {
    return product.status === "AVAILABLE" && Number(product.quantity) > 0;
  }

  const previewTotal = useMemo(() => {
    return products.reduce((sum, product) => {
      const quantity = Number(quantities[product.id] || 0);
      if (quantity > 0) return sum + Number(product.price) * quantity;
      return sum;
    }, 0);
  }, [products, quantities]);

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");

    const items = Object.entries(quantities)
      .map(([productId, quantity]) => ({ productId, quantity: Number(quantity) }))
      .filter((item) => item.quantity > 0);

    if (!customerId) {
      setError("Choose a customer.");
      return;
    }
    if (items.length === 0) {
      setError("Enter a quantity for at least one product.");
      return;
    }

    setSaving(true);
    try {
      const response = await axiosClient.post("/orders", {
        customerId,
        shippingAddress,
        items,
      });
      navigate(`/orders/${response.data.id}`, {
        state: { successMessage: "Order placed. Stock was reduced and the total was calculated." },
      });
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSaving(false);
    }
  }

  return (
    <>
      <header className="page-header">
        <div>
          <h1>Place an order</h1>
          <p>The server checks stock and calculates the total. A short line comes back as an error and nothing is saved.</p>
        </div>
      </header>

      {error && <div className="alert alert-error" role="alert">{error}</div>}
      {loading && <div className="panel">Loading customers and products...</div>}

      {!loading && (
        <form className="panel" onSubmit={handleSubmit}>
          <div className="form-grid">
            <div className="field">
              <label htmlFor="customerId">Customer</label>
              <select
                id="customerId"
                value={customerId}
                onChange={(event) => chooseCustomer(event.target.value)}
                required
              >
                <option value="">Choose a customer</option>
                {customers.map((customer) => (
                  <option key={customer.id} value={customer.id}>
                    {customer.firstName} {customer.lastName}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label htmlFor="shippingAddress">Shipping address</label>
              <input
                id="shippingAddress"
                value={shippingAddress}
                onChange={(event) => setShippingAddress(event.target.value)}
                placeholder="Leave blank to use the customer's address"
              />
            </div>
          </div>

          <div className="table-wrap" style={{ marginTop: 18 }}>
            <table className="data">
              <thead>
                <tr>
                  <th>Product</th>
                  <th>Status</th>
                  <th>Price</th>
                  <th>In stock</th>
                  <th>Quantity</th>
                </tr>
              </thead>
              <tbody>
                {products.map((product) => (
                  <tr key={product.id}>
                    <td className="cell-strong">{product.name}</td>
                    <td>
                      <span className={`badge badge-${product.status}`}>{label(product.status)}</span>
                    </td>
                    <td>{money(product.price)}</td>
                    <td>{product.quantity}</td>
                    <td>
                      <input
                        type="number"
                        min="0"
                        style={{ width: "5rem" }}
                        disabled={!canOrder(product)}
                        value={quantities[product.id] ?? ""}
                        onChange={(event) => setQuantities({
                          ...quantities,
                          [product.id]: event.target.value,
                        })}
                      />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <p style={{ marginTop: 16 }}>
            <strong>Preview total </strong>
            <span className="price">{money(previewTotal)}</span>
          </p>

          <div className="actions">
            <button className="btn btn-primary" type="submit" disabled={saving}>
              {saving ? "Placing order..." : "Place order"}
            </button>
            <Link className="btn btn-secondary" to="/orders">Back</Link>
          </div>
        </form>
      )}
    </>
  );
}
