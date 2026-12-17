import { compressToEncodedURIComponent, decompressFromEncodedURIComponent } from 'lz-string';

const PREFIX = '#code=';

export function encodeCode(code) {
  return PREFIX + compressToEncodedURIComponent(code);
}

export function decodeHash(hash) {
  if (!hash || !hash.startsWith(PREFIX)) return null;
  const code = decompressFromEncodedURIComponent(hash.slice(PREFIX.length));
  return typeof code === 'string' && code.length > 0 ? code : null;
}

export function shareUrl(code, location = window.location) {
  return `${location.origin}${location.pathname}${encodeCode(code)}`;
}
