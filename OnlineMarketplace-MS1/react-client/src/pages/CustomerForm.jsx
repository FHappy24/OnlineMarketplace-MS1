/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

import { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";

const emptyCustomer = {
  firstName: "",
  lastName: "",
  email: "",
  phone: "",
  shippingAddress: "",
  city: "",
  country: "",
};

export default function CustomerForm() {
  const { id } = useParams();
  const navigate = useNavigate();
  const isEditing = Boolean(id);

  const [customer, setCustomer] = useState(emptyCustomer);
  const [loading, setLoading] = useState(isEditing);
  const [saving, setSaving] = useState(false);
  const [loadError, setLoadError] = useState("");
  const [error, setError] = useState("");

  // Loads existing customer information when editing.
  useEffect(() => {
    let active = true;

    setLoadError("");
    setError("");
    setCustomer({ ...emptyCustomer });

    if (!id) {
      setLoading(false);
      return;
    }

    setLoading(true);

    axiosClient.get(`/customers/${id}`)
      .then((response) => {
        if (active) {
          setCustomer({
            ...emptyCustomer,
            ...response.data,
          });
        }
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

  // Updates the form when a field changes.
  function handleChange(event) {
    const { name, value } = event.target;

    setCustomer((previous) => ({
      ...previous,
      [name]: value,
    }));
  }

  // Registers or updates a customer through MS2.
  async function handleSubmit(event) {
    event.preventDefault();
    setError("");
    setSaving(true);

    try {
      const response = isEditing
        ? await axiosClient.put(`/customers/${id}`, customer)
        : await axiosClient.post("/customers", customer);

      navigate(`/customers/${response.data.id}`, {
        state: {
          successMessage: isEditing
            ? "Customer updated successfully."
            : "Customer registered successfully.",
        },
      });
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSaving(false);
    }
  }

  return (
    <>
      <div className="breadcrumb">
        <Link to="/customers">Customer profiles</Link>
        {" / "}
        {isEditing ? "Edit" : "Register"}
      </div>

      <header className="page-header">
        <div>
          <h1>
            {isEditing ? "Edit customer" : "Register customer"}
          </h1>
          <p>Enter the customer's personal and shipping information.</p>
        </div>
      </header>

      {loading && (
        <div className="panel">Loading customer...</div>
      )}

      {loadError && (
        <div className="alert alert-error" role="alert">
          {loadError}
        </div>
      )}

      {error && (
        <div className="alert alert-error" role="alert">
          {error}
        </div>
      )}

      {!loading && !loadError && (
        <form className="panel" onSubmit={handleSubmit}>
          <h2>Personal information</h2>

          <div className="form-grid">
            <div className="field">
              <label htmlFor="firstName">First name</label>
              <input
                id="firstName"
                name="firstName"
                type="text"
                value={customer.firstName ?? ""}
                onChange={handleChange}
                required
              />
            </div>

            <div className="field">
              <label htmlFor="lastName">Last name</label>
              <input
                id="lastName"
                name="lastName"
                type="text"
                value={customer.lastName ?? ""}
                onChange={handleChange}
                required
              />
            </div>

            <div className="field">
              <label htmlFor="email">Email address</label>
              <input
                id="email"
                name="email"
                type="email"
                value={customer.email ?? ""}
                onChange={handleChange}
                required
              />
            </div>

            <div className="field">
              <label htmlFor="phone">Phone number</label>
              <input
                id="phone"
                name="phone"
                type="text"
                value={customer.phone ?? ""}
                onChange={handleChange}
                placeholder="416-555-0101"
                required
              />
            </div>

            <div className="field span-2">
              <h2>Shipping information</h2>
            </div>

            <div className="field span-2">
              <label htmlFor="shippingAddress">
                Shipping address
              </label>

              <textarea
                id="shippingAddress"
                name="shippingAddress"
                value={customer.shippingAddress ?? ""}
                onChange={handleChange}
                required
              />
            </div>

            <div className="field">
              <label htmlFor="city">City</label>
              <input
                id="city"
                name="city"
                type="text"
                value={customer.city ?? ""}
                onChange={handleChange}
                required
              />
            </div>

            <div className="field">
              <label htmlFor="country">
                Country <span className="hint">(optional)</span>
              </label>

              <input
                id="country"
                name="country"
                type="text"
                value={customer.country ?? ""}
                onChange={handleChange}
              />
            </div>
          </div>

          <div className="form-actions">
            <button
              className="btn btn-primary"
              type="submit"
              disabled={saving}
            >
              {saving
                ? "Saving..."
                : isEditing
                  ? "Save changes"
                  : "Register customer"}
            </button>

            <Link className="btn btn-secondary" to="/customers">
              Cancel
            </Link>
          </div>
        </form>
      )}
    </>
  );
}