import { describe, expect, it } from 'vitest';
import { examples, titleFromFile } from './examples';

describe('examples', () => {
  it('loads every example from the repository', () => {
    expect(examples.length).toBeGreaterThanOrEqual(12);
    expect(examples[0].id).toBe('01-arithmetic');
    examples.forEach((e) => expect(e.code.trim().length).toBeGreaterThan(0));
  });

  it('turns file names into titles', () => {
    expect(titleFromFile('../examples/10-nested-blocks.speek')).toBe('Nested blocks');
  });
});
