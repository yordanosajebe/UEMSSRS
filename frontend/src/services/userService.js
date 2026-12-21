import api from "./api";

const userService = {
  getProfile: async () => {
    const response = await api.get("/users/me");
    return response.data;
  },

  changePassword: async ({
    currentPassword,
    newPassword,
    confirmNewPassword,
  }) => {
    const response = await api.post("/users/me/password", {
      currentPassword,
      newPassword,
      confirmNewPassword,
    });
    return response.data;
  },
};

export default userService;
