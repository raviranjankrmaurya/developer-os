/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,
  // The dashboard talks to the Spring Boot API. Locally that is the Node server on :8080;
  // on Vercel the /api rewrite in vercel.json does the same job.
  async rewrites() {
    const target = process.env.API_PROXY_TARGET;
    if (!target) return [];
    return [{ source: '/api/:path*', destination: `${target}/api/:path*` }];
  },
  eslint: { ignoreDuringBuilds: true }
};

export default nextConfig;
