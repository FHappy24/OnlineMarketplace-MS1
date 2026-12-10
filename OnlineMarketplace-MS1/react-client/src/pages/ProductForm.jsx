/*
 * COMP303 Group Project - Online Marketplace Management System (Group 3)
 * Author: Fatima Dabbous (301368242)
 * Submission date: December 14, 2026
 *
 * Add / edit product form. Sends the product to MS2, which forwards it
 * to MS1. MS1's validation messages are shown under each field.
 */

import { useEffect, useState } from "react";
import { Link, useNavigate, useParams, useSearchParams } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";
import { CATEGORIES, label, loadSellers } from "../api/products";

const emptyProduct = {
  name: "",
  description: "",
  category: "",
  price: "",
  quantity: "",
  imageUrl: "",
  sellerId: "",
  status: "",
};

export default function ProductForm() {
  const { id } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const isEditing = Boolean(id);

  const [product, setProduct] = useState({
    ...emptyProduct,
    sellerId: searchParams.get("sellerId") || "",
  });
  const [sellers, setSellers] = useState([]);
  const [loading, setLoading] = useState(isEditing);
  const [saving, setSaving] = useState(false);
  const [loadError, setLoadError] = useState("");
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});

  useEffect(() => {
    loadSellers().then(setSellers);
  }, []);

  // Loads the product when editing.
  useEffect(() => {
    let active = true;
    setLoadError("");
    setError("");
    setFieldErrors({});

    if (!id) {
      setLoading(false);
      return;
    }

    setLoading(true);
    axiosClient.get(`/products/${id}`)
      .then((response) => {
        if (active) setProduct({ ...emptyProduct, ...response.data });
      })
      .catch((err) => {
        if (active) setLoadError(getApiError(err));
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id]);

  function handleChange(event) {
    const { name, value } = event.target;
    setProduct((previous) => ({ ...previous, [name]: value }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setFieldErrors({});
    setSaving(true);

    const payload = {
      ...product,
      price: product.price === "" ? null : Number(product.price),
      quantity: product.quantity === "" ? null : Number(product.quantity),
      category: product.category || null,
      imageUrl: product.imageUrl || null,
      // MS1 works out Available / Out of stock from the quantity. Sending
      // AVAILABLE when editing lets a discontinued product come back.
      status: product.status === "DISCONTINUED"
        ? "DISCONTINUED"
        : isEditing ? "AVAILABLE" : null,
    };

    try {
      const response = isEditing
        ? await axiosClient.put(`/products/${id}`, payload)
        : await axiosClient.post("/products", payload);

      navigate(`/products/${response.data.id}`, {
        state: {
          successMessage: isEditing
            ? "Product updated successfully."
            : "Product added successfully.",
        },
      });
    } catch (err) {
      const data = err.response?.data;
      // Validation errors come back as { field: message }.
      if (err.response?.status === 400 && data && typeof data === "object" && !data.error) {
        setFieldErrors(data);
        setError("Please fix the highlighted fields.");
      } else {
        setError(getApiError(err));
      }
    } finally {
      setSaving(false);
    }
  }

  function fieldClass(name, extra = "") {
    return `field ${extra} ${fieldErrors[name] ? "has-error" : ""}`.trim();
  }

  function FieldError({ name }) {
    return fieldErrors[name]
      ? <span className="field-error">{fieldErrors[name]}</span>
      : null;
  }

  return (
    <>
      <div className="breadcrumb">
        <Link to="/products">Products</Link>
        {" / "}
        {isEditing ? "Edit" : "Add"}
      </div>

      <header className="page-header">
        <div>
          <h1>{isEditing ? "Edit product" : "Add product"}</h1>
          <p>
            Stock status updates itself from the quantity. Only
            Discontinued is set by hand.
          </p>
        </div>
      </header>

      {loading && <div className="panel">Loading product...</div>}

      {loadError && (
        <div className="alert alert-error" role="alert">{loadError}</div>
      )}

      {error && (
        <div className="alert alert-error" role="alert">{error}</div>
      )}

      {!loading && !loadError && (
        <form className="panel" onSubmit={handleSubmit} noValidate>
          <div className="form-grid">
            <div className={fieldClass("name", "span-2")}>
              <label htmlFor="name">Product name</label>
              <input id="name" name="name" type="text"
                value={product.name ?? ""} onChange={handleChange} required />
              <FieldError name="name" />
            </div>

            <div className={fieldClass("description", "span-2")}>
              <label htmlFor="description">Description</label>
              <textarea id="description" name="description"
                value={product.description ?? ""} onChange={handleChange} required />
              <FieldError name="description" />
            </div>

            <div className={fieldClass("category")}>
              <label htmlFor="category">Category</label>
              <select id="category" name="category"
                value={product.category ?? ""} onChange={handleChange} required>
                <option value="">Choose a category</option>
                {CATEGORIES.map((c) => (
                  <option key={c} value={c}>{label(c)}</option>
                ))}
              </select>
              <FieldError name="category" />
            </div>

            <div className={fieldClass("sellerId")}>
              <label htmlFor="sellerId">Seller</label>
              {sellers.length > 0 ? (
                <select id="sellerId" name="sellerId"
                  value={product.sellerId ?? ""} onChange={handleChange} required>
                  <option value="">Choose a seller</option>
                  {sellers.map((s) => (
                    <option key={s.id} value={s.id}>{s.businessName || s.name}</option>
                  ))}
                </select>
              ) : (
                <input id="sellerId" name="sellerId" type="text"
                  value={product.sellerId ?? ""} onChange={handleChange}
                  placeholder="Seller ID" required />
              )}
              <FieldError name="sellerId" />
            </div>

            <div className={fieldClass("price")}>
              <label htmlFor="price">Price (CAD)</label>
              <input id="price" name="price" type="number" step="0.01" min="0.01"
                value={product.price ?? ""} onChange={handleChange} required />
              <FieldError name="price" />
            </div>

            <div className={fieldClass("quantity")}>
              <label htmlFor="quantity">Quantity in stock</label>
              <input id="quantity" name="quantity" type="number" step="1" min="0"
                value={product.quantity ?? ""} onChange={handleChange} required />
              <FieldError name="quantity" />
            </div>

            <div className={fieldClass("imageUrl")}>
              <label htmlFor="imageUrl">
                Image URL <span className="hint">(optional)</span>
              </label>
              <input id="imageUrl" name="imageUrl" type="url"
                value={product.imageUrl ?? ""} onChange={handleChange} />
              <FieldError name="imageUrl" />
            </div>

            {isEditing && (
              <div className="field">
                <label htmlFor="status">Status</label>
                <select id="status" name="status"
                  value={product.status === "DISCONTINUED" ? "DISCONTINUED" : ""}
                  onChange={handleChange}>
                  <option value="">Set from stock</option>
                  <option value="DISCONTINUED">Discontinued</option>
                </select>
              </div>
            )}
          </div>

          <div className="form-actions">
            <button className="btn btn-primary" type="submit" disabled={saving}>
              {saving ? "Saving..." : isEditing ? "Save changes" : "Add product"}
            </button>
            <Link className="btn btn-secondary"
              to={isEditing ? `/products/${id}` : "/products"}>
              Cancel
            </Link>
          </div>
        </form>
      )}
    </>
  );
}
