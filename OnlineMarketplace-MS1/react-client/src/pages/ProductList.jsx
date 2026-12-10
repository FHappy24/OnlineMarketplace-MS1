/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * Product list: search by name, filter by category, low-stock alert
 * strip (innovation feature), and edit / delete for each product.
 */

import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import {
  CATEGORIES, label, money, isLowStock, loadSellers, sellerName,
} from "../api/products";

export default function ProductList() {
  const location = useLocation();

  const [products, setProducts] = useState([]);
  const [lowStock, setLowStock] = useState([]);
  const [sellers, setSellers] = useState([]);
  const [name, setName] = useState("");
  const [category, setCategory] = useState("");
  const [filters, setFilters] = useState({ name: "", category: "" });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [message, setMessage] = useState(location.state?.successMessage || "");
  const [refresh, setRefresh] = useState(0);

  // Seller names only need loading once.
  useEffect(() => {
    loadSellers().then(setSellers);
  }, []);

  // Loads products (all, or filtered) and the low-stock alert through MS2.
  useEffect(() => {
    let active = true;
    const searching = filters.name || filters.category;

    setLoading(true);
    setError("");

    const productRequest = searching
      ? axiosClient.get("/products/search", {
          params: {
            name: filters.name || undefined,
            category: filters.category || undefined,
          },
        })
      : axiosClient.get("/products");

    Promise.all([productRequest, axiosClient.get("/products/low-stock")])
      .then(([productResponse, lowResponse]) => {
        if (!active) return;
        setProducts(productResponse.data);
        setLowStock(lowResponse.data);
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
  }, [filters, refresh]);

  function handleSearch(event) {
    event.preventDefault();
    setFilters({ name: name.trim(), category });
  }

  function handleClear() {
    setName("");
    setCategory("");
    setFilters({ name: "", category: "" });
  }

  async function handleDelete(product) {
    if (!window.confirm(`Delete "${product.name}"? This can't be undone.`)) {
      return;
    }
    setError("");
    setMessage("");
    try {
      await axiosClient.delete(`/products/${product.id}`);
      setMessage(`"${product.name}" was deleted.`);
      setRefresh((n) => n + 1);
    } catch (err) {
      setError(getApiError(err));
    }
  }

  const filtered = filters.name || filters.category;

  return (
    <>
      <header className="page-header">
        <div>
          <h1>Products</h1>
          <p>
            Search the catalogue, keep stock up to date and see what
            each seller has listed.
          </p>
        </div>

        <Link className="btn btn-primary" to="/products/new">
          Add product
        </Link>
      </header>

      {message && (
        <div className="alert alert-success" role="status">{message}</div>
      )}

      {error && (
        <div className="alert alert-error" role="alert">{error}</div>
      )}

      {/* Low-stock alert (innovation feature) */}
      {lowStock.length > 0 && (
        <section className="stock-strip">
          <strong>{lowStock.length} running low</strong>
          <div className="stock-tags">
            {lowStock.map((low) => (
              <Link
                key={low.id}
                className="tag-chip"
                to={`/products/${low.id}`}
              >
                {low.name}
                <span>{low.quantity} left</span>
              </Link>
            ))}
          </div>
        </section>
      )}

      <div className="toolbar">
        <form onSubmit={handleSearch} role="search">
          <div className="field">
            <label htmlFor="name">Name</label>
            <input
              id="name"
              type="search"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. headphones"
            />
          </div>

          <div className="field">
            <label htmlFor="category">Category</label>
            <select
              id="category"
              value={category}
              onChange={(e) => setCategory(e.target.value)}
            >
              <option value="">All categories</option>
              {CATEGORIES.map((c) => (
                <option key={c} value={c}>{label(c)}</option>
              ))}
            </select>
          </div>

          <button type="submit" className="btn btn-secondary">Search</button>

          {filtered && (
            <button type="button" className="btn btn-secondary" onClick={handleClear}>
              Clear
            </button>
          )}
        </form>

        <Link className="btn btn-secondary" to="/products-by-seller">
          View by seller
        </Link>
      </div>

      {loading ? (
        <div className="panel">Loading products...</div>
      ) : (
        <section className="panel panel-flush">
          {products.length === 0 ? (
            <div className="empty">
              <h3>No products found</h3>
              <p>Try a different name or category, or add a new product.</p>
              <Link className="btn btn-primary" to="/products/new">
                Add product
              </Link>
            </div>
          ) : (
            <div className="table-wrap">
              <table className="data">
                <thead>
                  <tr>
                    <th>Product</th>
                    <th>Category</th>
                    <th className="num">Price</th>
                    <th className="num">In stock</th>
                    <th>Status</th>
                    <th>Seller</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {products.map((product) => (
                    <tr
                      key={product.id}
                      className={isLowStock(product) ? "row-low" : undefined}
                    >
                      <td>
                        <Link className="cell-strong" to={`/products/${product.id}`}>
                          {product.name}
                        </Link>
                        <span className="cell-sub">
                          {product.description?.length > 60
                            ? `${product.description.slice(0, 57)}...`
                            : product.description}
                        </span>
                      </td>
                      <td>
                        {product.category && (
                          <span className="badge badge-cat">{label(product.category)}</span>
                        )}
                      </td>
                      <td className="num">{money(product.price)}</td>
                      <td className="num">{product.quantity}</td>
                      <td>
                        {product.status && (
                          <span className={`badge badge-${product.status}`}>
                            {label(product.status)}
                          </span>
                        )}
                      </td>
                      <td>
                        <Link to={`/products-by-seller?sellerId=${product.sellerId}`}>
                          {sellerName(sellers, product.sellerId)}
                        </Link>
                      </td>
                      <td>
                        <div className="actions">
                          <Link
                            className="btn btn-secondary btn-sm"
                            to={`/products/edit/${product.id}`}
                          >
                            Edit
                          </Link>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => handleDelete(product)}
                          >
                            Delete
                          </button>
                        </div>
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
