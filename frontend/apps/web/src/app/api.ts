import { client } from '@swapverse/api';

const csrfToken = () => /(?:^|; )XSRF-TOKEN=([^;]+)/.exec(document.cookie)?.[1];

// Spring Security puts the CSRF token in a cookie and expects it back in a header.
client.interceptors.request.use(async (request) => {
  if (request.method === 'GET') return request;
  // Any answer brings the cookie. It is missing when somebody opens the sign-in page directly.
  if (!csrfToken()) await fetch('/api/me');
  const token = csrfToken();
  if (token) request.headers.set('X-XSRF-TOKEN', decodeURIComponent(token));
  return request;
});
