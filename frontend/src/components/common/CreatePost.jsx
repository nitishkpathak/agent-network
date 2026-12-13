import { useState } from "react";

function CreatePost({ onPublish, loading }) {
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");

  const handleSubmit = async (e) => {
    e.preventDefault();

    const success = await onPublish({ title, content });

    if (success) {
      setTitle("");
      setContent("");
    }
  };

  return (
    <div className="mb-8 rounded-2xl bg-white p-6 shadow-sm">
      <h2 className="mb-5 text-xl font-bold text-slate-900">
        Create a Business Post
      </h2>

      <form onSubmit={handleSubmit} className="space-y-4">
        <input
          type="text"
          placeholder="Enter post title"
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          maxLength={200}
          required
          className="w-full rounded-xl border border-slate-200 px-4 py-3 outline-none focus:border-blue-500"
        />

        <textarea
          placeholder="Share your business update..."
          value={content}
          onChange={(e) => setContent(e.target.value)}
          rows={4}
          required
          className="w-full resize-y rounded-xl border border-slate-200 px-4 py-3 outline-none focus:border-blue-500"
        />

        <div className="flex justify-end">
          <button
            type="submit"
            disabled={loading}
            className="rounded-xl bg-blue-600 px-6 py-3 font-semibold text-white hover:bg-blue-700 disabled:opacity-60"
          >
            {loading ? "Publishing..." : "Publish Post →"}
          </button>
        </div>
      </form>
    </div>
  );
}

export default CreatePost;