/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * Products by seller: pick a seller and see every product they've listed,
 * with their stock value. Uses GET /api/products/seller/{sellerId}.
 */

import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import { label, money, isLowStock, loadSellers, sellerName } from "../api/products";

export default function ProductsBySeller() {
  const [searchParams, setSearchParams] = useSearchParams();
  const sellerId = searchParams.get("sellerId") || "";

  const [sellers, setSellers] = useState([]);
  const [choice, setChoice] = useState(sellerId);
  const [products, setProducts] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    loadSellers().then(setSellers);
  }, []);

  useEffect(() => {
    setChoice(sellerId);
    if (!sellerId) {
      setProducts([]);
      return;
    }

    let active = true;
    setLoading(true);
    setError("");

    axiosClient.get(`/products/seller/${encodeURIComponent(sellerId)}`)
      .then((response) => {
        if (active) setProducts(response.data);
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
  }, [sellerId]);

  function handleSubmit(event) {
    event.preventDefault();
    setSearchParams(choice.trim() ? { sellerId: choice.trim() } : {});
  }

  const stockValue = products.reduce(
    (sum, p) => sum + (p.price ?? 0) * (p.quantity ?? 0), 0,
  );

  return (
    <>
      <div className="breadcrumb">
        <Link to="/products">Products</Link>
        {" / "}
        By seller
      </div>

      <header className="page-header">
        <div>
          <h1>
            {sellerId ? sellerName(sellers, sellerId) : "Products by seller"}
          </h1>
          <p>See everything one seller has listed, and how much stock they hold.</p>
        </div>

        {sellerId && (
          <Link className="btn btn-primary" to={`/products/new?sellerId=${sellerId}`}>
            Add product for this seller
          </Link>
        )}
      </header>

      <div className="toolbar">
        <form onSubmit={handleSubmit}>
          <div className="field">
            <label htmlFor="sellerId">Seller</label>
            {sellers.length > 0 ? (
              <select id="sellerId" value={choice} onChange={(e) => setChoice(e.target.value)}>
                <option value="">Choose a seller</option>
                {sellers.map((s) => (
                  <option key={s.id} value={s.id}>{s.businessName || s.name}</option>
                ))}
              </select>
            ) : (
              <input id="sellerId" type="text" placeholder="Seller ID"
                value={choice} onChange={(e) => setChoice(e.target.value)} />
            )}
          </div>
          <button type="submit" className="btn btn-secondary">Show products</button>
        </form>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">{error}</div>
      )}

      {!sellerId && (
        <div className="panel empty">
          <h3>Choose a seller</h3>
          <p>Pick a seller above to see the products they've listed.</p>
        </div>
      )}

      {sellerId && loading && <div className="panel">Loading products...</div>}

      {sellerId && !loading && !error && (
        <>
          <section className="panel">
            <h2>{products.length} product{products.length === 1 ? "" : "s"} listed</h2>
            <div className="price">{money(stockValue)}</div>
            <p className="hint">Total value of stock on hand</p>
          </section>

          <section className="panel panel-flush">
            {products.length === 0 ? (
              <div className="empty">
                <h3>No products yet</h3>
                <p>This seller hasn't listed anything.</p>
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
                    </tr>
                  </thead>
                  <tbody>
                    {products.map((product) => (
                      <tr key={product.id}
                        className={isLowStock(product) ? "row-low" : undefined}>
                        <td>
                          <Link className="cell-strong" to={`/products/${product.id}`}>
                            {product.name}
                          </Link>
                        </td>
                        <td>
                          <span className="badge badge-cat">{label(product.category)}</span>
                        </td>
                        <td className="num">{money(product.price)}</td>
                        <td className="num">{product.quantity}</td>
                        <td>
                          <span className={`badge badge-${product.status}`}>
                            {label(product.status)}
                          </span>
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
