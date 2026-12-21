import axios from "axios";

const TOKEN_STORAGE_KEY = "uemssrs_auth_token";
const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || "http://localhost:8080/api";

const SAFE_HTTP_METHODS = new Set(["GET", "HEAD", "OPTIONS", "TRACE"]);

let cachedCsrf = null;
let csrfPromise = null;

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    "Content-Type": "application/json",
  },
  withCredentials: true,
  timeout: 15000,
});

export function clearCsrfToken() {
  cachedCsrf = null;
  csrfPromise = null;
}

export async function fetchCsrfToken(forceRefresh = false) {
  if (!forceRefresh && cachedCsrf?.token) {
    return cachedCsrf;
  }

  if (!forceRefresh && csrfPromise) {
    return csrfPromise;
  }

  csrfPromise = axios
    .get(`${API_BASE_URL}/auth/csrf`, {
      withCredentials: true,
      timeout: 15000,
      headers: {
        Accept: "application/json",
      },
    })
    .then((response) => {
      const data = response.data || {};
      if (data.token) {
        cachedCsrf = {
          token: data.token,
          headerName: data.headerName || "X-CSRF-TOKEN",
          parameterName: data.parameterName || "_csrf",
        };
      } else {
        cachedCsrf = null;
      }
      return cachedCsrf;
    })
    .catch((error) => {
      cachedCsrf = null;
      throw error;
    })
    .finally(() => {
      csrfPromise = null;
    });

  return csrfPromise;
}

api.interceptors.request.use(
  async (config) => {
    const token = sessionStorage.getItem(TOKEN_STORAGE_KEY);
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }

    // Let browser set multipart boundary automatically for FormData uploads
    if (config.data instanceof FormData) {
      delete config.headers["Content-Type"];
    }

    const method = String(config.method || "GET").toUpperCase();
    if (!SAFE_HTTP_METHODS.has(method)) {
      try {
        const csrf = await fetchCsrfToken();
        if (csrf?.token) {
          config.headers[csrf.headerName || "X-CSRF-TOKEN"] = csrf.token;
        }
      } catch {
        // Allow request to proceed so caller receives the real network/server error
      }
    }

    return config;
  },
  (error) => Promise.reject(error)
);

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const status = error.response?.status;
    const originalRequest = error.config || {};
    const method = String(originalRequest.method || "GET").toUpperCase();
    const requestUrl = String(originalRequest.url || "");

    if (status === 401) {
      sessionStorage.removeItem(TOKEN_STORAGE_KEY);
      clearCsrfToken();
      if (!requestUrl.includes("/auth/me") && !requestUrl.includes("/auth/login")) {
        window.dispatchEvent(new CustomEvent("uemssrs:unauthorized"));
      }
      return Promise.reject(error);
    }

    const isApiAccessDenied =
      error.response?.data?.message ===
      "You do not have permission to perform this action.";

    if (
      status === 403 &&
      !originalRequest._csrfRetried &&
      !SAFE_HTTP_METHODS.has(method) &&
      !requestUrl.includes("/auth/csrf") &&
      !isApiAccessDenied
    ) {
      originalRequest._csrfRetried = true;
      clearCsrfToken();
      try {
        const csrf = await fetchCsrfToken(true);
        if (csrf?.token) {
          originalRequest.headers = originalRequest.headers || {};
          originalRequest.headers[csrf.headerName || "X-CSRF-TOKEN"] =
            csrf.token;
          return api(originalRequest);
        }
      } catch {
        // Fall through and reject original error
      }
    }

    return Promise.reject(error);
  }
);

/**
 * Extracts a human-readable message and fieldErrors map from Spring Boot ApiErrorResponse.
 */
export function extractApiError(error, fallbackMessage = "Request failed. Please try again.") {
  const data = error?.response?.data;
  const fieldErrors =
    data?.fieldErrors && typeof data.fieldErrors === "object"
      ? data.fieldErrors
      : {};

  const firstFieldError = Object.values(fieldErrors).find(Boolean);
  const message = firstFieldError || data?.message || data?.error || fallbackMessage;

  return {
    message,
    fieldErrors,
    status: error?.response?.status || null,
  };
}

export { API_BASE_URL, TOKEN_STORAGE_KEY };
export default api;
