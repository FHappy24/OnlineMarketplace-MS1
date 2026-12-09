/*
 * Author: Shusant Tamang
 * Student Number: 301195706
 * Submission Date: December 14, 2026
 * COMP303 - Group 3 Project
 */

import axios from "axios";

// Shared Axios client for communicating with MS2.
const axiosClient = axios.create({
  baseURL: "http://localhost:8082/api",
  timeout: 10000,
  headers: {
    "Content-Type": "application/json",
  },
});

// Attach authentication credentials to outgoing requests.
export function setApiCredentials(email, password) {
  axiosClient.defaults.auth = {
    username: email,
    password: password,
  };
}

// Remove authentication credentials when logging out.
export function clearApiCredentials() {
  delete axiosClient.defaults.auth;
}

// Extract a readable error message from API responses.
export function getApiError(error) {
  const data = error.response?.data;

  if (typeof data === "string" && data.trim()) {
    return data;
  }

  if (data?.error) {
    return data.error;
  }

  if (data && typeof data === "object") {
    return Object.values(data).join(", ");
  }

  return error.message || "Something went wrong.";
}

export default axiosClient;