/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

import { useState } from "react";
import axiosClient, {
  setApiCredentials,
  clearApiCredentials,
  getApiError,
} from "../api/axiosClient";

// Authenticates users through the MS2 gateway.
export default function Login({ onLogin }) {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function handleLogin(event) {
    event.preventDefault();
    setError("");
    setLoading(true);

    try {
      setApiCredentials(email, password);
      await axiosClient.get("/auth/check");
      setPassword("");
      onLogin(email);
    } catch (err) {
      clearApiCredentials();

      setError(
        err.response?.status === 401
          ? "Invalid email or password."
          : getApiError(err)
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <div className="auth">
      <section className="auth-side">
        <div className="brand">
          <span className="brand-mark"></span>
          <span>Group 3 Market</span>
        </div>

        <div>
          <h1>Your marketplace, all in one place.</h1>
          <p>
            Manage sellers, products, customers and orders
            through our connected marketplace system.
          </p>
        </div>

        <div className="auth-tags">
          <span className="tag-chip">Spring Boot</span>
          <span className="tag-chip">React</span>
          <span className="tag-chip">MongoDB</span>
        </div>
      </section>

      <section className="auth-form-wrap">
        <form className="auth-form" onSubmit={handleLogin}>
          <h2>Welcome back</h2>
          <p>Sign in to your marketplace account.</p>

          {error && (
            <div className="alert alert-error" role="alert">
              {error}
            </div>
          )}

          <div className="field">
            <label htmlFor="email">Email address</label>
            <input
              id="email"
              type="email"
              autoComplete="username"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
            />
          </div>

          <div className="field">
            <label htmlFor="password">Password</label>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </div>

          <button
            className="btn btn-primary"
            type="submit"
            disabled={loading}
          >
            {loading ? "Signing in..." : "Sign in"}
          </button>
        </form>
      </section>
    </div>
  );
}