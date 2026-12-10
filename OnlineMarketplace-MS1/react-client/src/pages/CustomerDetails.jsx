/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

import { useEffect, useState } from "react";
import { Link, useLocation, useParams } from "react-router-dom";
import axiosClient, { getApiError } from "../api/axiosClient";

export default function CustomerDetails() {
  const { id } = useParams();
  const location = useLocation();

  const [customer, setCustomer] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  // Retrieves one customer through the MS2 gateway.
  useEffect(() => {
    let active = true;

    setLoading(true);
    setError("");

    axiosClient.get(`/customers/${id}`)
      .then((response) => {
        if (active) setCustomer(response.data);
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

  if (loading) {
    return <div className="panel">Loading customer...</div>;
  }

  if (error || !customer) {
    return (
      <>
        <div className="alert alert-error" role="alert">
          {error || "Customer not found."}
        </div>

        <Link className="btn btn-secondary" to="/customers">
          Back to customers
        </Link>
      </>
    );
  }

  const fullName = `${customer.firstName} ${customer.lastName}`;

  const initials =
    customer.firstName.charAt(0).toUpperCase() +
    customer.lastName.charAt(0).toUpperCase();

  return (
    <>
      <div className="breadcrumb">
        <Link to="/customers">Customer profiles</Link>
        {" / "}
        {fullName}
      </div>

      <header className="page-header">
        <div>
          <h1>{fullName}</h1>
          <p>Customer profile and shipping information.</p>
        </div>

        <div className="actions">
          <Link
            className="btn btn-primary"
            to={`/customers/edit/${id}`}
          >
            Edit customer
          </Link>

          <Link className="btn btn-secondary" to="/customers">
            Back to customers
          </Link>
        </div>
      </header>

      {location.state?.successMessage && (
        <div className="alert alert-success" role="status">
          {location.state.successMessage}
        </div>
      )}

      <div className="detail-grid">
        <section className="panel">
          <div className="product-hero">
            <div className="product-image product-image-empty">
              {initials}
            </div>

            <div>
              <h2>{fullName}</h2>
              <span className="badge badge-Active">
                Registered customer
              </span>
            </div>
          </div>

          <dl className="facts">
            <dt>Customer ID</dt>
            <dd>{customer.id}</dd>

            <dt>First name</dt>
            <dd>{customer.firstName}</dd>

            <dt>Last name</dt>
            <dd>{customer.lastName}</dd>

            <dt>Email address</dt>
            <dd>{customer.email}</dd>

            <dt>Phone number</dt>
            <dd>{customer.phone}</dd>
          </dl>
        </section>

        <aside className="panel">
          <h2>Shipping information</h2>

          <dl className="facts">
            <dt>Address</dt>
            <dd>{customer.shippingAddress}</dd>

            <dt>City</dt>
            <dd>{customer.city}</dd>

            <dt>Country</dt>
            <dd>{customer.country || "Not specified"}</dd>
          </dl>
        </aside>
      </div>
    </>
  );
}