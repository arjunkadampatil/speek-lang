export class ApiError extends Error {}

export async function runCode(code, { signal, fetchImpl = fetch } = {}) {
  let response;
  try {
    response = await fetchImpl('/api/run', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ code }),
      signal,
    });
  } catch (e) {
    if (e.name === 'AbortError') throw e;
    throw new ApiError(
      "Can't reach the SPEEK server. The free server sleeps when idle, so the first run can take up to a minute. Try again.",
    );
  }
  let body;
  try {
    body = await response.json();
  } catch {
    body = null;
  }
  if (!response.ok) {
    const fallback = response.status === 429 ? 'Too many runs. Wait a few seconds.' : `Server error (${response.status}).`;
    throw new ApiError(body?.error || fallback);
  }
  if (!body) throw new ApiError('The server sent an unexpected response.');
  return body;
}
