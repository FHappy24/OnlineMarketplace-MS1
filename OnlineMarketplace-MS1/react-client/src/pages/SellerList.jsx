
import { useEffect, useState } from "react";
import axiosClient, { getApiError } from "../api/axiosClient";

const emptySeller = {
  name: "",
  businessName: "",
  email: "",
  phone: "",
  businessAddress: "",
  status: "Active",
};

function SellerList() {
  const [sellers, setSellers] = useState([]);
  const [form, setForm] = useState(emptySeller);
  const [editingId, setEditingId] = useState(null);
  const [selectedSeller, setSelectedSeller] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");

  // Load sellers from MS2.
  async function loadSellers() {
    try {
      setLoading(true);
      setError("");
      const response = await axiosClient.get("/sellers");
      setSellers(response.data);
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadSellers();
  }, []);

  function handleChange(event) {
    const { name, value } = event.target;
    setForm((previous) => ({
      ...previous,
      [name]: value,
    }));
  }

  function resetForm() {
    setForm(emptySeller);
    setEditingId(null);
    setMessage("");
    setError("");
  }

  // Save a new seller or update an existing seller.
  async function handleSubmit(event) {
    event.preventDefault();

    try {
      setSaving(true);
      setError("");
      setMessage("");

      if (editingId) {
        await axiosClient.put(`/sellers/${editingId}`, form);
        setMessage("Seller updated successfully.");
      } else {
        await axiosClient.post("/sellers", form);
        setMessage("Seller created successfully.");
      }

      resetForm();
      setSelectedSeller(null);
      await loadSellers();
    } catch (err) {
      setError(getApiError(err));
    } finally {
      setSaving(false);
    }
  }

  // Load selected seller into the form.
  function handleEdit(seller) {
    setEditingId(seller.id);
    setSelectedSeller(null);

    setForm({
      name: seller.name || "",
      businessName: seller.businessName || "",
      email: seller.email || "",
      phone: seller.phone || "",
      businessAddress: seller.businessAddress || "",
      status: seller.status || "Active",
    });

    setMessage("");
    setError("");
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  // Show seller details.
  function handleViewDetails(seller) {
    setSelectedSeller(seller);
    setMessage("");
    setError("");
  }

  // Delete a seller.
  async function handleDelete(seller) {
    const confirmed = window.confirm(
      `Are you sure you want to delete ${seller.name}?`
    );

    if (!confirmed) return;

    try {
      setError("");
      setMessage("");

      await axiosClient.delete(`/sellers/${seller.id}`);

      setMessage("Seller deleted successfully.");
      setSelectedSeller(null);
      await loadSellers();
    } catch (err) {
      setError(getApiError(err));
    }
  }

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Seller Management</h1>
          <p>Register, view, update and manage marketplace sellers.</p>
        </div>
      </div>

      {error && (
        <div className="panel" role="alert">
          <p style={{ color: "red" }}>{error}</p>
        </div>
      )}

      {message && (
        <div className="panel" role="status">
          <p style={{ color: "green" }}>{message}</p>
        </div>
      )}

      {/* Seller details panel */}
      {selectedSeller && (
        <div className="panel">
          <h2>Seller Details</h2>

          <p><strong>Seller ID:</strong> {selectedSeller.id}</p>
          <p><strong>Seller Name:</strong> {selectedSeller.name}</p>
          <p><strong>Business Name:</strong> {selectedSeller.businessName}</p>
          <p><strong>Email:</strong> {selectedSeller.email}</p>
          <p><strong>Phone:</strong> {selectedSeller.phone}</p>
          <p><strong>Business Address:</strong> {selectedSeller.businessAddress}</p>
          <p>
            <strong>Registration Date:</strong>{" "}
            {selectedSeller.registrationDate || "Not available"}
          </p>
          <p><strong>Status:</strong> {selectedSeller.status}</p>

          <button
            className="btn"
            type="button"
            onClick={() => setSelectedSeller(null)}
          >
            Close Details
          </button>
        </div>
      )}

      {/* Add and Edit form */}
      <div className="panel">
        <h2>{editingId ? "Update Seller" : "Register New Seller"}</h2>

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <label>
              Seller Name
              <input
                name="name"
                value={form.name}
                onChange={handleChange}
                required
              />
            </label>

            <label>
              Business Name
              <input
                name="businessName"
                value={form.businessName}
                onChange={handleChange}
                required
              />
            </label>

            <label>
              Email
              <input
                type="email"
                name="email"
                value={form.email}
                onChange={handleChange}
                required
              />
            </label>

            <label>
              Phone
              <input
                name="phone"
                value={form.phone}
                onChange={handleChange}
                required
              />
            </label>

            <label>
              Business Address
              <input
                name="businessAddress"
                value={form.businessAddress}
                onChange={handleChange}
                required
              />
            </label>

            <label>
              Status
              <select
                name="status"
                value={form.status}
                onChange={handleChange}
                required
              >
                <option value="Active">Active</option>
                <option value="Inactive">Inactive</option>
              </select>
            </label>
          </div>

          <div style={{ marginTop: "16px", display: "flex", gap: "10px" }}>
            <button
              className="btn btn-primary"
              type="submit"
              disabled={saving}
            >
              {saving
                ? "Saving..."
                : editingId
                  ? "Update Seller"
                  : "Add Seller"}
            </button>

            {editingId && (
              <button
                className="btn"
                type="button"
                onClick={resetForm}
              >
                Cancel
              </button>
            )}
          </div>
        </form>
      </div>

      {/* Seller list */}
      <div className="panel">
        <h2>Registered Sellers ({sellers.length})</h2>

        {loading ? (
          <p>Loading sellers...</p>
        ) : sellers.length === 0 ? (
          <p>No sellers found.</p>
        ) : (
          <div style={{ overflowX: "auto" }}>
            <table>
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Business</th>
                  <th>Email</th>
                  <th>Phone</th>
                  <th>Address</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>

              <tbody>
                {sellers.map((seller) => (
                  <tr key={seller.id}>
                    <td>{seller.name}</td>
                    <td>{seller.businessName}</td>
                    <td>{seller.email}</td>
                    <td>{seller.phone}</td>
                    <td>{seller.businessAddress}</td>
                    <td>{seller.status}</td>
                    <td>
                      <div style={{ display: "flex", gap: "6px" }}>
                        <button
                          className="btn"
                          type="button"
                          onClick={() => handleViewDetails(seller)}
                        >
                          View Details
                        </button>

                        <button
                          className="btn"
                          type="button"
                          onClick={() => handleEdit(seller)}
                        >
                          Edit
                        </button>

                        <button
                          className="btn"
                          type="button"
                          onClick={() => handleDelete(seller)}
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
      </div>
    </>
  );
}

export default SellerList;
