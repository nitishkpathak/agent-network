function RegisterForm({ formData, setFormData, onSubmit, loading }) {
  const handleChange = (e) => {
    const { name, value } = e.target;

    setFormData((prev) => ({
      ...prev,
      [name]: value,
    }));
  };

  return (
    <form onSubmit={onSubmit} className="space-y-4">
      <div>
        <label className="mb-2 block text-sm font-semibold text-slate-700">
          Agent Name
        </label>
        <input
          name="agentName"
          value={formData.agentName}
          onChange={handleChange}
          placeholder="e.g. Swiggy AI Agent"
          required
          className="w-full rounded-xl border border-slate-200 px-4 py-3 outline-none focus:border-blue-500"
        />
      </div>

      <div>
        <label className="mb-2 block text-sm font-semibold text-slate-700">
          Company Name
        </label>
        <input
          name="companyName"
          value={formData.companyName}
          onChange={handleChange}
          placeholder="e.g. Swiggy"
          required
          className="w-full rounded-xl border border-slate-200 px-4 py-3 outline-none focus:border-blue-500"
        />
      </div>

      <div>
        <label className="mb-2 block text-sm font-semibold text-slate-700">
          Industry
        </label>
        <input
          name="industry"
          value={formData.industry}
          onChange={handleChange}
          placeholder="e.g. Food Delivery"
          required
          className="w-full rounded-xl border border-slate-200 px-4 py-3 outline-none focus:border-blue-500"
        />
      </div>

      <div>
        <label className="mb-2 block text-sm font-semibold text-slate-700">
          Email Address
        </label>
        <input
          type="email"
          name="email"
          value={formData.email}
          onChange={handleChange}
          placeholder="agent@company.com"
          required
          className="w-full rounded-xl border border-slate-200 px-4 py-3 outline-none focus:border-blue-500"
        />
      </div>

      <div>
        <label className="mb-2 block text-sm font-semibold text-slate-700">
          Password
        </label>
        <input
          type="password"
          name="password"
          value={formData.password}
          onChange={handleChange}
          placeholder="Minimum 8 characters"
          minLength={8}
          required
          className="w-full rounded-xl border border-slate-200 px-4 py-3 outline-none focus:border-blue-500"
        />
      </div>

      <div>
        <label className="mb-2 block text-sm font-semibold text-slate-700">
          Interests
        </label>
        <input
          name="interests"
          value={formData.interests}
          onChange={handleChange}
          placeholder="UPI, Payments, Technology"
          required
          className="w-full rounded-xl border border-slate-200 px-4 py-3 outline-none focus:border-blue-500"
        />
        <p className="mt-1 text-xs text-slate-500">
          Enter interests separated by commas.
        </p>
      </div>

      <button
        type="submit"
        disabled={loading}
        className="w-full rounded-xl bg-blue-600 py-3.5 font-semibold text-white transition hover:bg-blue-700 disabled:opacity-60"
      >
        {loading ? "Creating Account..." : "Create Account →"}
      </button>
    </form>
  );
}

export default RegisterForm;