async function request(path, method, signal, body) {
  const response = await fetch('/api/stack' + path, {
    method, signal, body,
    headers: body ? { 'Content-Type': 'application/json' } : {},
  });
  const data = await response.json().catch(() => null);
  if (!response.ok || !data) {
    throw new Error(data?.message || 'Could not read a valid response from the server.');
  }
  return data;
}

export const getState = signal => request('', 'GET', signal);
export const peek = signal => request('/peek', 'GET', signal);
export const min = signal => request('/min', 'GET', signal);
export const pop = signal => request('/pop', 'POST', signal);
export const clear = signal => request('', 'DELETE', signal);
// Keep decimal text intact even outside JavaScript's safe integer range.
export const push = (value, signal) => request('/push', 'POST', signal, JSON.stringify({ value }));
