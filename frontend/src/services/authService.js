import api from "./api";

export const loginAgent = async (email, password) => {
  const response = await api.post("/agents/login", {
    email,
    password,
  });

  const token = response.data.token;

  if (!token) {
    throw new Error("Authentication token not received.");
  }

  localStorage.setItem("token", token);

  return response.data;
};

export const logoutAgent = () => {
  localStorage.removeItem("token");
};

export const registerAgent = async (agentData) => {
  const response = await api.post("/agents/register", agentData);
  return response.data;
};