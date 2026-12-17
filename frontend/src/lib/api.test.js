import { describe, expect, it, vi } from 'vitest';
import { ApiError, runCode } from './api';

const json = (status, body) => vi.fn().mockResolvedValue({ ok: status < 400, status, json: () => Promise.resolve(body) });

describe('runCode', () => {
  it('posts the code and returns the result', async () => {
    const fetchImpl = json(200, { output: '1' });
    await expect(runCode('say 1', { fetchImpl })).resolves.toEqual({ output: '1' });
    expect(fetchImpl).toHaveBeenCalledWith('/api/run', expect.objectContaining({ method: 'POST', body: '{"code":"say 1"}' }));
  });

  it('surfaces the server error message', async () => {
    await expect(runCode('x', { fetchImpl: json(400, { error: 'code is required' }) })).rejects.toThrow('code is required');
  });

  it('explains rate limiting when the body is empty', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({ ok: false, status: 429, json: () => Promise.reject(new Error()) });
    await expect(runCode('x', { fetchImpl })).rejects.toThrow('Too many runs');
    const other = vi.fn().mockResolvedValue({ ok: false, status: 502, json: () => Promise.reject(new Error()) });
    await expect(runCode('x', { fetchImpl: other })).rejects.toThrow('Server error (502)');
  });

  it('rejects an OK response without JSON', async () => {
    const fetchImpl = vi.fn().mockResolvedValue({ ok: true, status: 200, json: () => Promise.reject(new Error()) });
    await expect(runCode('x', { fetchImpl })).rejects.toBeInstanceOf(ApiError);
  });

  it('explains network failures and passes aborts through', async () => {
    await expect(runCode('x', { fetchImpl: vi.fn().mockRejectedValue(new TypeError('fail')) })).rejects.toThrow('sleeps when idle');
    const abort = Object.assign(new Error('aborted'), { name: 'AbortError' });
    await expect(runCode('x', { fetchImpl: vi.fn().mockRejectedValue(abort) })).rejects.toBe(abort);
  });
});
