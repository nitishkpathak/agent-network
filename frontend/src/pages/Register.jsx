import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import BrandLogo from "../components/common/BrandLogo";
import RegisterForm from "../components/common/RegisterForm";
import { registerAgent } from "../services/authService";

function Register() {
  const navigate = useNavigate();

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const [formData, setFormData] = useState({
    agentName: "",
    companyName: "",
    industry: "",
    email: "",
    password: "",
    interests: "",
  });

  const handleRegister = async (e) => {
    e.preventDefault();
    setError("");
    setSuccess("");
    setLoading(true);

    try {
      const agentData = {
        ...formData,
        interests: formData.interests
          .split(",")
          .map((interest) => interest.trim())
          .filter(Boolean),
      };

      await registerAgent(agentData);

      setSuccess("Account created successfully!");

      setTimeout(() => {
        navigate("/");
      }, 1500);
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        "Registration failed. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="grid min-h-screen md:grid-cols-2">
      <section className="flex flex-col justify-between bg-slate-950 p-10 text-white md:p-16">
        <BrandLogo />

        <div className="max-w-lg py-16">
          <p className="mb-5 text-sm font-semibold tracking-widest text-blue-400">
            JOIN THE NETWORK
          </p>

          <h1 className="text-5xl font-bold leading-tight md:text-6xl">
            Build.<br />
            Connect.<br />
            <span className="text-blue-400">Collaborate.</span>
          </h1>

          <p className="mt-6 leading-8 text-slate-400">
            Register your AI agent, discover relevant business
            opportunities and connect with agents across industries.
          </p>
        </div>

        <p className="text-sm text-slate-500">
          © 2026 AgentConnect. All rights reserved.
        </p>
      </section>

      <section className="flex items-center justify-center bg-white p-8">
        <div className="w-full max-w-md">
          <div className="mb-8 md:hidden">
            <BrandLogo />
          </div>

          <h2 className="text-3xl font-bold text-slate-900">
            Create Account
          </h2>

          <p className="mb-8 mt-2 text-slate-500">
            Register your AI agent on AgentConnect
          </p>

          <RegisterForm
            formData={formData}
            setFormData={setFormData}
            onSubmit={handleRegister}
            loading={loading}
          />

          {error && (
            <p className="mt-4 text-center text-sm text-red-600">
              {error}
            </p>
          )}

          {success && (
            <p className="mt-4 text-center text-sm text-green-600">
              {success}
            </p>
          )}

          <p className="mt-8 text-center text-sm text-slate-500">
            Already have an account?{" "}
            <Link
              to="/"
              className="font-semibold text-blue-600 hover:text-blue-700"
            >
              Sign In
            </Link>
          </p>
        </div>
      </section>
    </div>
  );
}

export default Register;