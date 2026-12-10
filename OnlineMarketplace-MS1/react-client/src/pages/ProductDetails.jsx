/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * Product details, with quick stock and status updates (PATCH through
 * MS2) and delete.
 */

import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate, useParams } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import { label, money, isLowStock, loadSellers, sellerName } from "../api/products";

export default function ProductDetails() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();

  const [product, setProduct] = useState(null);
  const [sellers, setSellers] = useState([]);
  const [quantity, setQuantity] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [actionError, setActionError] = useState("");
  const [message, setMessage] = useState(location.state?.successMessage || "");

  useEffect(() => {
    loadSellers().then(setSellers);
  }, []);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError("");

    axiosClient.get(`/products/${id}`)
      .then((response) => {
        if (!active) return;
        setProduct(response.data);
        setQuantity(String(response.data.quantity ?? 0));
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

  async function runAction(request, successText) {
    setActionError("");
    setMessage("");
    try {
      const response = await request();
      setProduct(response.data);
      setQuantity(String(response.data.quantity ?? 0));
      setMessage(successText);
    } catch (err) {
      setActionError(getApiError(err));
    }
  }

  function handleQuantity(event) {
    event.preventDefault();
    runAction(
      () => axiosClient.patch(`/products/${id}/quantity`, null, {
        params: { quantity: Number(quantity) },
      }),
      "Stock updated.",
    );
  }

  function handleStatus(status) {
    runAction(
      () => axiosClient.patch(`/products/${id}/status`, null, {
        params: { status },
      }),
      status === "DISCONTINUED" ? "Product discontinued." : "Product is back on sale.",
    );
  }

  async function handleDelete() {
    if (!window.confirm(`Delete "${product.name}"? This can't be undone.`)) {
      return;
    }
    try {
      await axiosClient.delete(`/products/${id}`);
      navigate("/products", {
        state: { successMessage: `"${product.name}" was deleted.` },
      });
    } catch (err) {
      setActionError(getApiError(err));
    }
  }

  if (loading) {
    return <div className="panel">Loading product...</div>;
  }

  if (error || !product) {
    return (
      <>
        <div className="alert alert-error" role="alert">
          {error || "Product not found."}
        </div>
        <Link className="btn btn-secondary" to="/products">Back to products</Link>
      </>
    );
  }

  const discontinued = product.status === "DISCONTINUED";

  return (
    <>
      <div className="breadcrumb">
        <Link to="/products">Products</Link>
        {" / "}
        {product.name}
      </div>

      <header className="page-header">
        <div>
          <h1>{product.name}</h1>
          <p>{product.description}</p>
        </div>

        <div className="actions">
          <Link className="btn btn-secondary" to={`/products/edit/${id}`}>
            Edit product
          </Link>
          <button type="button" className="btn btn-danger" onClick={handleDelete}>
            Delete
          </button>
        </div>
      </header>

      {message && (
        <div className="alert alert-success" role="status">{message}</div>
      )}

      {actionError && (
        <div className="alert alert-error" role="alert">{actionError}</div>
      )}

      <div className="detail-grid">
        <section className="panel">
          <div className="product-hero">
            {product.imageUrl ? (
              <img className="product-image" src={product.imageUrl} alt={product.name} />
            ) : (
              <div className="product-image product-image-empty" aria-hidden="true">
                {product.name.charAt(0).toUpperCase()}
              </div>
            )}

            <div>
              <div className="price">{money(product.price)}</div>
              <span className={`badge badge-${product.status}`}>
                {label(product.status)}
              </span>{" "}
              {isLowStock(product) && product.quantity > 0 && (
                <span className="tag-chip">Only {product.quantity} left</span>
              )}
            </div>
          </div>

          <dl className="facts">
            <dt>Product ID</dt>
            <dd>{product.id}</dd>

            <dt>Category</dt>
            <dd>{label(product.category)}</dd>

            <dt>In stock</dt>
            <dd>{product.quantity}</dd>

            <dt>Seller</dt>
            <dd>
              <Link to={`/products-by-seller?sellerId=${product.sellerId}`}>
                {sellerName(sellers, product.sellerId)}
              </Link>
            </dd>
          </dl>
        </section>

        <aside className="panel">
          <form className="side-form" onSubmit={handleQuantity}>
            <h2>Update stock</h2>
            <p className="hint">The status changes with the quantity.</p>
            <div className="row">
              <input
                type="number"
                min="0"
                step="1"
                aria-label="Quantity in stock"
                value={quantity}
                onChange={(e) => setQuantity(e.target.value)}
              />
              <button type="submit" className="btn btn-primary">Save</button>
            </div>
          </form>

          <div className="side-form">
            <h2>Status</h2>
            {discontinued ? (
              <button type="button" className="btn btn-secondary"
                onClick={() => handleStatus(product.quantity > 0 ? "AVAILABLE" : "OUT_OF_STOCK")}>
                Put back on sale
              </button>
            ) : (
              <button type="button" className="btn btn-danger"
                onClick={() => handleStatus("DISCONTINUED")}>
                Discontinue product
              </button>
            )}
          </div>
        </aside>
      </div>
    </>
  );
}
