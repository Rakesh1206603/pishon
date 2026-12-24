/**
 * Cloudflare Pages Function: proxies /api/* to the backend.
 *
 * Why a proxy rather than calling the API host directly from the browser:
 * the shop and the API stay same-origin, so there is no CORS to configure,
 * no preflight on every request, and the API hostname can change without
 * rebuilding the Angular bundle.
 *
 * Set API_ORIGIN in the Pages dashboard, e.g. https://pishon-api.onrender.com
 * (no trailing slash).
 */
export async function onRequest(context) {
  const { request, env } = context;

  const origin = (env.API_ORIGIN || '').replace(/\/+$/, '');
  if (!origin) {
    return new Response(
      JSON.stringify({ message: 'API_ORIGIN is not set on this Pages project.' }),
      { status: 503, headers: { 'content-type': 'application/json' } });
  }

  const incoming = new URL(request.url);
  const target = origin + incoming.pathname + incoming.search;

  const headers = new Headers(request.headers);
  // Let the origin see its own host, and pass the real client IP through so
  // the backend logs something more useful than Cloudflare's address.
  headers.delete('host');
  headers.set('X-Forwarded-Host', incoming.host);
  headers.set('X-Forwarded-Proto', 'https');

  const init = {
    method: request.method,
    headers,
    redirect: 'manual',
  };
  if (!['GET', 'HEAD'].includes(request.method)) {
    init.body = request.body;
  }

  try {
    return await fetch(target, init);
  } catch (err) {
    // Render's free tier sleeps and can take ~50s to wake. A plain 502 looks
    // like a dead site, so say what is actually happening.
    return new Response(
      JSON.stringify({
        message: 'The server is waking up. Please try again in a moment.',
        detail: String(err),
      }),
      { status: 503, headers: { 'content-type': 'application/json' } });
  }
}
