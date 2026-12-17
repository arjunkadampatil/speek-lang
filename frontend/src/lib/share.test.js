import { describe, expect, it } from 'vitest';
import { decodeHash, encodeCode, shareUrl } from './share';

describe('share links', () => {
  it('round-trips code through the URL hash', () => {
    const code = 'let x be 10\nsay "héllo " + x\n';
    expect(decodeHash(encodeCode(code))).toBe(code);
  });

  it('ignores hashes that are not share links', () => {
    expect(decodeHash('')).toBeNull();
    expect(decodeHash('#other')).toBeNull();
    expect(decodeHash('#code=')).toBeNull();
  });

  it('builds a full URL from the current location', () => {
    const url = shareUrl('say 1', { origin: 'https://x.dev', pathname: '/' });
    expect(url.startsWith('https://x.dev/#code=')).toBe(true);
    expect(decodeHash(url.slice(url.indexOf('#')))).toBe('say 1');
  });
});
