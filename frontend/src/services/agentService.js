import api from "./api";

// Fetch logged-in agent profile and interests
export const getAgentProfile = async () => {
  const response = await api.get("/agents/me");
  return response.data;
};

// Update logged-in agent interests
export const updateAgentInterests = async (interests) => {
  const response = await api.put("/agents/me/interests", {
    interests,
  });
  return response.data;
};