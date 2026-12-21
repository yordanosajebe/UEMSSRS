import api, {
  TOKEN_STORAGE_KEY,
  clearCsrfToken,
  fetchCsrfToken,
} from "./api";

const authService = {
  getCsrfToken: async (forceRefresh = false) => {
    return fetchCsrfToken(forceRefresh);
  },

  login: async (credentials) => {
    const usernameOrEmail = String(
      credentials?.usernameOrEmail ||
        credentials?.identifier ||
        credentials?.email ||
        credentials?.username ||
        ""
    ).trim();

    clearCsrfToken();
    const response = await api.post("/auth/login", {
      usernameOrEmail,
      password: credentials?.password || "",
    });
    const data = response.data;
    const token = data?.token || data?.accessToken || data?.jwt;

    if (token) {
      sessionStorage.setItem(TOKEN_STORAGE_KEY, token);
    }

    // Backend clears/rotates CSRF token on session authentication
    clearCsrfToken();
    return data;
  },

  register: async (payload) => {
    const response = await api.post("/auth/register", {
      username: String(payload?.username || "").trim(),
      firstName: String(payload?.firstName || "").trim(),
      lastName: String(payload?.lastName || "").trim(),
      email: String(payload?.email || "").trim(),
      password: payload?.password || "",
    });
    return response.data;
  },

  logout: async () => {
    try {
      await api.post("/auth/logout");
    } finally {
      sessionStorage.removeItem(TOKEN_STORAGE_KEY);
      clearCsrfToken();
    }
  },

  getCurrentUser: async () => {
    const response = await api.get("/auth/me");
    return response.data;
  },

  getStoredToken: () => sessionStorage.getItem(TOKEN_STORAGE_KEY),
};

export default authService;
