const files = import.meta.glob('../../../examples/*.speek', { query: '?raw', import: 'default', eager: true });

export function titleFromFile(path) {
  const name = path.split('/').pop().replace(/\.speek$/, '').replace(/^\d+-/, '');
  const words = name.split('-').join(' ');
  return words.charAt(0).toUpperCase() + words.slice(1);
}

export const examples = Object.keys(files)
  .sort()
  .map((path) => ({
    id: path.split('/').pop().replace(/\.speek$/, ''),
    title: titleFromFile(path),
    code: files[path].replace(/\r\n/g, '\n').trimEnd() + '\n',
  }));
